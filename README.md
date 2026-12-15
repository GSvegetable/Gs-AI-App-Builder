# Gs-AI-App-Builder

> 人 + AI 协作的灵感工作台。AI 负责把模糊的东西变成看得见的东西，人负责指正。

[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

## 这个产品要解决什么

做东西最难的不是动手，是**想清楚要什么**。

这个产品换个位置：**人用自然语言说出一个模糊的念头，
AI 一边追问一边把念头往画布上具象化，人直接在画布上圈圈点点告诉它哪儿不对。**

不是纯文本聊天到底——那样只会越聊越糊。右边的画布是「把模糊的东西先呈现出来」的地方。

## 界面

参考 Claude App 的结构：

- **最左图标栏**：新会话 / 历史对话 / 设置
- **历史对话列**：搜索、切换、删除，和聊天区在同一条导航流里
- **聊天区**：AI 的提问带选项卡片，点选即答，也能自己写
- **AI 空间**：AI 往上面投放内容块（草稿、氛围图、配色、共识清单、形状、便签）
  - 底部工具栏参考 Claude 的画布工具：选择 / 平移 / 文字 / 形状 / 便签 / 画笔 / 圈选 / 问 AI
  - 圈选：在块上拖一个框，写下批注，**连同画布坐标一起发给模型**，模型只改你圈的那一块

手机竖屏用页签在「聊天 / AI 空间」之间切换，横屏自动左右分栏，图标栏的 ≡ 拉出历史对话。

## 接模型

支持任何 OpenAI 兼容接口（默认 DeepSeek）。

1. 点左侧图标栏的「设」
2. 粘贴 API Key，选模型（deepseek-flash 快 / deepseek-v4-pro 更聪明）
3. 保存

**key 只存在你手机本地**（SharedPreferences），不上传、不进代码库、也不打进安装包。
没填 key 时 App 仍然能用——跑的是本地规则模拟的 MockAgent。

## 自己跑起来

```bash
# 需要 JDK 17 + Android SDK (compileSdk 35)
./gradlew :app:installDebug
```

Gradle Wrapper 已经指向国内镜像（腾讯云），要换回官方源就改
`gradle/wrapper/gradle-wrapper.properties` 里的 `distributionUrl`。

无头环境跑 UI 流程测试并出界面截图：

```bash
./gradlew :app:testDebugUnitTest
```

（截图输出到 `/workspace/output/`，用 Robolectric + NATIVE 图形模式渲染真实界面。）

真实模型冒烟测试需要环境变量 `DEEPSEEK_API_KEY`，没有就自动跳过：

```bash
DEEPSEEK_API_KEY=sk-xxx ./gradlew :app:testDebugUnitTest
```

## 架构

```
core/model      数据模型（对话、画布内容块、批注、会话）
core/agent      Agent 协议 + 两种实现：MockAgent（本地规则）/ LlmAgent（真模型）
core/llm        OpenAI 兼容的流式客户端 + 本地设置
core/store      状态层（StateFlow）+ 会话本地存储（JSON 文件）
ui              Claude 式布局：图标栏 / 历史对话 / 聊天 / AI 空间
```

Agent 协议与画布载荷格式见 [ARCHITECTURE.md](ARCHITECTURE.md)。

## 当前状态

🚧 **v0.2** — 真实模型已接通，Claude 式界面已落地，圈注用坐标文本载荷。

| 模块 | 状态 |
|---|---|
| Claude 式布局（图标栏 / 历史对话 / 聊天 / AI 空间） | ✅ |
| 会话本地存储、搜索、删除 | ✅ |
| 画布底部工具栏（选/移/字/形/签/笔/圈/AI） | ✅ |
| 圈注 → 坐标文本载荷 → 增量修改 | ✅ |
| 真实模型接入（OpenAI 兼容 / DeepSeek） | ✅ |
| 流式输出 | ✅ |
| 裁剪图通道（把圈选区域渲染成图一起发） | ⏳ |
| 收敛机制（AI 何时收口） | ⏳ |
| 提示词定稿 | ⏳ 逐条核对中 |

## License

MIT
