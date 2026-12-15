# 架构说明 · v0.4

> 这份文档记录的是**已经定下来的东西**和**已经搭好的骨架**。
> 还没定的事写在最后一节，不作为结论。

## 1. 产品是什么

一个「想法收敛器」。

用户带着一个模糊的念头进来（"我想设计一个插排，但我没什么好想法"），
产品通过持续追问，把念头里的空白一块块补上，同时把模糊的东西**先变成看得见的东西**，
直到用户心里那个东西被做出来。

它不是问答助手。问答助手给你一堆选项让你挑；这里的产品是**主动判断你还缺什么，然后去问你**。

## 2. 界面结构（参考 Claude App）

```
┌──┬──────────────┬───────────────────┬──────────────────┐
│  │  历史对话    │      聊天          │     AI 空间      │
│＋ │  搜索/列表   │  AI 提问 + 选项卡  │   画布 + 工具栏  │
│≡ │  切换/删除    │  输入框            │   选 移 字 形     │
│设 │               │                   │   签 笔 圈 AI    │
└──┴──────────────┴───────────────────┴──────────────────┘
```

- 宽屏（≥720dp）：图标栏 + 历史对话列 + 聊天 + AI 空间，同屏四栏
- 窄屏：图标栏 + 单栏，聊天/AI 空间用页签切换，≡ 拉出历史对话抽屉
- 横屏：聊天与 AI 空间左右分栏，中间分隔条可拖

**历史对话和聊天在同一条导航流里**——不像早期版本那样把聊天和画布当成两个独立世界。

## 3. 画布工具（底部工具栏）

| 工具 | 作用 |
|---|---|
| 选 | 拖动内容块改位置 |
| 移 | 拖动空白处平移画布 |
| 字 | 点一下放一个文字块 |
| 形 | 点一下放一个形状块 |
| 签 | 点一下贴一张便签 |
| 笔 | 按住拖动自由画（朱砂色笔迹） |
| 圈 | 在块上拖框圈出想改的地方 → 写批注 |
| AI | 跳回聊天 |

## 4. 数据模型

### 4.1 内容块（Canvas Block）

```kotlin
sealed interface Block {
    val id: String
    val label: String
    val frame: Frame     // 画布坐标（dp），自由摆放
}
// TextBlock | ImageBlock | SketchBlock | PaletteBlock | BulletsBlock | ShapeBlock
```

### 4.2 批注（Annotation）

```kotlin
data class Annotation(
    val blockId: String,      // 属于哪个块
    val rect: NormRect,       // 归一化到 0..1，缩放后不错位
    val note: String          // 想让 AI 怎么改
)
```

## 5. 交互协议：圈圈点点怎么变成指令

1. 切到「圈」工具，在某个块上拖一个框 → 弹出批注框（4 个快捷说法 + 自由输入）
2. 产生一条 Annotation，同时把 **blockId + 画布坐标 + 说法** 一起发给 Agent
3. Agent 只针对这一块返回修改，其余块原样保留 —— **增量修改，不是整篇重写**

### 5.1 圈注载荷：坐标文字 + 裁剪图（双通道）

参考 ChatGPT 的做法：**把用户圈的位置以坐标文字的形式传给模型**，而不是让模型去猜「用户圈了什么」。

```
用户在画布上圈了 1 处，请按下面坐标修改：

标注 1：
- 目标块：草稿（id=sk-1）
- 块在画布的位置（dp）：x=24.0 y=24.0 w=358.0 h=250.0
- 圈选区域（块内相对 0..1）：左=0.1 上=0.2 右=0.5 下=0.6
- 圈选区域（画布绝对 dp）：x=59.8 y=74.0 右=203.0 下=174.0
- 圈选区域（像素 px，密度 2.0）：x=119.6 y=148.0 宽=286.4 高=200.0
- 用户说明：这里太空了
```

裁剪图通道（多模态模型更直观）还没做：把圈选区域渲染成图，和坐标文字一起发。
两条通道互补：**坐标保证模型知道是哪一块的哪个区域，裁剪图让模型看得见**。
实现见 `core/agent/AnnotationPayload.kt`。

## 6. Agent 协议

```kotlin
interface IdeationAgent {
    suspend fun handle(request: AgentRequest, onDelta: (String) -> Unit = {}): AgentTurn
}
```

请求带：完整对话、当前全部画布块、已有批注、这次的用户动作（文本 / 选项 / 圈注）、设备像素密度。
返回带：一段话 + 可选项 + 新增块 + 需要替换的块。

两种实现：

- `MockAgent`：本地规则，按「提问 → 补块 → 再提问 → 收口」推进，没接模型时用
- `LlmAgent`：OpenAI 兼容接口（DeepSeek），流式，模型按 JSON schema 回，解析成结构化一轮

### 6.1 模型输出的 JSON schema

```json
{
  "reply": "给用户看的一段话",
  "choices": [{"label": "选项文字", "detail": "一句话说明"}],
  "choiceMode": "single",
  "canvasNote": "一句话说明这次画布变了什么",
  "blocks": [{"id": "块id", "type": "text|image|sketch|palette|bullets", "label": "标题",
              "x": 24, "y": 24, "w": 358, "h": 220, "body": "", "items": [],
              "colors": ["#F4BD3C"], "tone": "gold", "kind": "powerstrip", "caption": ""}]
}
```

### 6.2 条目（spec）：模型提增量，代码合并

条目不预设字段。模型自由命名，每轮只报**新增项和状态变化**，代码合并进存量：

```json
"spec": [{"blockId": "可选，指向画布上的块", "text": "自由命名",
           "status": "fixed|pending|rejected"}]
```

- 带了 `blockId`：更新那个块的状态
- 没带 `blockId`：代码新建一个**待定节点**（虚线灰）挂到白板上

白板上的三态：

| 状态 | 样子 |
|---|---|
| 已定 fixed | 实心（黑边 + 硬投影） |
| 待定 pending | 虚线灰节点 |
| 已否决 rejected | 枯萎（灰褐底 + 斜纹） |

### 6.3 第 N 轮强制收口

N=6，**只数用户的回复**。到第 6 轮时，代码在系统提示词后面追加一句收口句
（收口句不进主提示词）：

```
这是最后一轮。不再提问，给一页想法摘要：结论，由我的哪几条回答推出，接下来要查什么。
```

到 6 只是出摘要；用户继续说就接着聊（不重复强制）。

### 6.4 解析失败重试

模型输出解析不成 JSON 时，带上一条格式纠正消息重试一次；
再失败才把原文当纯文本回给用户，不把原始 JSON 甩出去。

### 6.5 推理模型的坑

DeepSeek 的 flash / v4-pro 都是**推理模型**，默认先吐 reasoning_content。
思考太长会把 token 预算吃光、正文变空，所以默认关思考（`thinking: {type: disabled}`），
设置里可以打开。

## 6.6 两条模型通道

```kotlin
enum class LlmProvider { DEEPSEEK, LOCAL }
```

- 地址、模型名、key **按来源分开存**（`p_<provider>_api/base/model`），
  一键切换只换当前来源，不动另一条通道存的东西
- `LlmClient.endpoint()`：DeepSeek 直接 `base + /chat/completions`；
  本地模型走 Ollama 的 OpenAI 兼容端点，base 不带 `/v1` 时自动补
- `thinking: {type: disabled}` 只对 DeepSeek 传，本地模型不认这个字段
- Manifest 开 `usesCleartextTraffic`，本地模型的 http 明文才连得上
- 真机调试本地模型：`adb reverse tcp:11434 tcp:11434`，手机上的 127.0.0.1 才指得到电脑

## 7. 还没定的事

- **启用定稿提示词**：定稿在 `docs/prompt-draft.md`，按约定先不动生效中的 `core/agent/Prompts.kt`；
  你点头后再换。
- **收敛机制**：AI 什么时候判定「够了可以收口」、怎么衡量还缺什么。
- **裁剪图通道**：把圈选区域渲染成图一起发给多模态模型。
- **批注校验**：圈注必须带文字才能发出，没有文字时不允许发送并提醒用户。
- **数据存储**：现在是 JSON 文件，数据量上来再换 Room。
- **多端**：Web 渲染还没做。

## 8. 技术栈

Kotlin + Jetpack Compose（Material3），AGP 8.7.3 / Kotlin 2.0.21 / minSdk 26 / compileSdk 35。
状态层用 `StateFlow` + `ViewModel`，HTTP 用 OkHttp，无第三方 UI 库——图标和视觉都是手写的。

视觉语言（照 Claude App 重做）：暖调深灰底 `#1B1A19` / 面板 `#232220`、
发丝线 `#3C3A36`、文字 `#EDE9E3`、次级文字 `#9A958D`、
强调色陶土 `#D97757`（只用于强调和圈注）、苔绿 `#8A9A7B`（完成态）。
圆角 10–20px，1px 描边分层，不做渐变、不做玻璃拟态。
图标是 `ui/theme/Icons.kt` 里用 Canvas 画的线性图标（1.8dp 笔画、圆头），不用 emoji、不引图标库。
