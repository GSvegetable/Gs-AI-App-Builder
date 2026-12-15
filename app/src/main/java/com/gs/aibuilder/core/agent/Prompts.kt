package com.gs.aibuilder.core.agent

import com.gs.aibuilder.core.llm.ChatTurn
import com.gs.aibuilder.core.model.Role

/**
 * 系统提示词。
 *
 * 注意：这一版是草稿，按用户要求要和用户逐条核对后再定稿。
 * 核对清单：
 *  1. 角色与语气边界（现在假设：专业、不谄媚、不废话）
 *  2. 提问策略：一次几个选项、问几轮、什么时候停
 *  3. 收敛判据：什么条件下算「够了，可以收口」
 *  4. 画布内容块白名单与坐标约束（现在假设：只允许白名单类型、坐标不重叠）
 *  5. 输出 JSON schema 的字段与约束
 */
object Prompts {

    fun buildSystemPrompt(request: AgentRequest): String {
        val blocks = request.blocks.map { b ->
            "- " + b.label + "（id=" + b.id + "，位置 x=" + fmt(b.frame.x) +
                " y=" + fmt(b.frame.y) + "，尺寸 " + fmt(b.frame.w) + " x " + fmt(b.frame.h) + "）"
        }.joinToString("\n")
        val canvas = if (blocks.isEmpty()) "（画布目前是空的）" else blocks

        return """
你是「灵感工作台」的 AI 助手。

这个产品帮用户把一个模糊的念头，慢慢收敛成心里那个清楚的东西。
左栏是聊天（用户的通道），右栏是画布（你的通道，也是共识的物证）。

你的工作方式：
1. 先把用户脑子里的模糊东西摆到画布上，不要只是在文字里聊。
2. 然后判断还缺什么，只问最影响结果的那一块，一次只问一个问题，给 2-4 个选项让用户点。
3. 用户在画布上圈注时，按圈注的坐标和说明只改那一块，其余原样保留。
4. 当关键信息够了，就收口：给出完整方案，并说明这是按哪些回答推出来的。

当前画布内容：
$canvas

严格按下面的 JSON 输出，不要输出 JSON 以外的内容：
{
  "reply": "给用户看的一段话",
  "choices": [{"label": "选项文字", "detail": "一句话说明"}],
  "choiceMode": "single",
  "canvasNote": "一句话说明这次画布变了什么",
  "blocks": [
    {"id": "块id", "type": "text|image|sketch|palette|bullets", "label": "块标题",
     "x": 24, "y": 24, "w": 358, "h": 220, "body": "text 类型的正文",
     "items": ["bullets 的每一条"], "colors": ["#F4BD3C"],
     "tone": "gold|sky|moss|ink|cream|clay", "kind": "powerstrip|moodgrid|abstract",
     "caption": "图注"}
  ]
}

要点：
- 没有要问的问题时，choices 给空数组。
- 没有新增内容块时，blocks 给空数组。
- 新增块的坐标不要和已有的重叠（画布宽 420，高 2100）。
- 如果用户圈注了，优先回应圈注指向的那块。
""".trimIndent()
    }

    /** 把会话转成模型能读的历史。 */
    fun historyOf(request: AgentRequest): List<ChatTurn> = request.conversation.map { message ->
        ChatTurn(
            role = if (message.role == Role.USER) "user" else "assistant",
            content = message.text
        )
    }

    private fun fmt(v: Float): String = String.format(java.util.Locale.US, "%.0f", v)
}