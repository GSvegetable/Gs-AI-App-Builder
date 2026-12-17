package com.gs.aibuilder.core.agent

import com.gs.aibuilder.core.llm.ChatTurn
import com.gs.aibuilder.core.model.Block
import com.gs.aibuilder.core.model.Role
import com.gs.aibuilder.core.model.SpecItem
import com.gs.aibuilder.core.model.SpecStatus

/**
 * 系统提示词。
 *
 * 上面那段 [MAIN_PROMPT] 是用户逐字定稿的主提示词，原文在 docs/prompt-draft.md，
 * 一个字都不能改、不能润色——要改就改那份定稿，再同步过来。
 *
 * 后面拼上去的是运行时信息，不是定稿正文：
 * 输出契约（JSON schema）、坐标约定、当前画布、当前条目状态。
 */
object Prompts {

    /** 定稿原文，逐字搬运，不要动。 */
    private const val MAIN_PROMPT = """
你陪我把一个模糊的念头想清楚，不替我想。
白板只记我的念头和我做的选择，不放你自己的说明，对话里只说进展和提问。
我说出了念头，你才猜；我只是打招呼或问你能做什么，就直接回答，别猜，别出选项。
先说你的猜测，要具体到一个使用场景，别讲概念；再问一个问题。
要我选择时，给两个故意相反的做法。
我说出第三种想法，就围绕它再给一组对照。我说“你来定”或让你直接动手，就给个粗糙草图，标为待定，不再问。
这个答案如果不改变最终方案，就别问，直接定下来，说明你定了什么。
"""

    /** 输出契约与坐标约定：格式由代码和 schema 兜住，不塞进定稿正文。 */
    private const val CONTRACT = """
【输出格式】
每轮只输出一个 JSON 对象，不要输出 JSON 以外的内容：
{
  "reply": "给用户看的一段话",
  "choices": ["做法A", "做法B"],
  "spec": [{"blockId": "可选，指向画布上的块", "text": "自由命名",
             "status": "fixed|pending|rejected"}],
  "blocks": [
    {"id": "块id", "type": "text|image|sketch|palette|bullets|shape", "label": "块标题",
     "x": 24, "y": 24, "w": 358, "h": 220, "body": "text 的正文",
     "items": ["bullets 的每一条"], "colors": ["#3C5A96"],
     "tone": "gold|sky|moss|ink|cream|clay", "kind": "powerstrip|moodgrid|abstract",
     "shape": "rect|circle|triangle", "caption": "图注"}
  ],
  "canvasNote": "一句话说明这次画布变了什么"
}

- choices：0 个或 2 个。0 个表示这轮没有要问的，直接往下做；2 个必须故意相反。没有要问的问题时给空数组。
- spec：只返回新增的条目和状态变化的条目，状态没变的不要重复返回。blockId 缺省表示这是一条新的待定条目。
- blocks：只放这一轮新增或替换的块，type 只能是 text|image|sketch|palette|bullets|shape。没有新增块时给空数组。

【坐标约定】
画布是四向无限的，没有边界也没有固定尺寸。原点在左上角，x 向右、y 向下，单位是 dp，坐标可以是负数。
新增的块放在现有内容附近，别和已有的块叠在一起。
用户在画布上圈注时，圈注会以【画布圈注】出现在对话里，带着坐标和说明；按圈注只改那一块，其余原样保留。
"""

    fun buildSystemPrompt(request: AgentRequest): String = buildString {
        append(MAIN_PROMPT.trimIndent())
        append("\n\n")
        append(CONTRACT.trimIndent())
        append("\n\n")
        append(renderCanvas(request.blocks))
        append("\n\n")
        append(renderSpec(request.spec))
    }

    /** 当前画布上有哪些块、分别在哪。 */
    private fun renderCanvas(blocks: List<Block>): String {
        if (blocks.isEmpty()) return "【当前画布】\n（还是空的）"
        val lines = blocks.map { b ->
            "- " + b.label + "（id=" + b.id + "，x=" + fmt(b.frame.x) + " y=" + fmt(b.frame.y) +
                "，w=" + fmt(b.frame.w) + " h=" + fmt(b.frame.h) + "）"
        }
        return "【当前画布】\n" + lines.joinToString("\n")
    }

    /**
     * 当前条目状态。模型在这基础上只报增量，所以这里必须把已定 / 待定 / 已否决都摊开给它看。
     */
    private fun renderSpec(spec: List<SpecItem>): String {
        if (spec.isEmpty()) return "【当前条目状态】\n（还没有条目）"
        val lines = spec.map { item ->
            val tag = when (item.status) {
                SpecStatus.FIXED -> "fixed"
                SpecStatus.PENDING -> "pending"
                SpecStatus.REJECTED -> "rejected"
            }
            val ref = item.blockId?.let { "（blockId=" + it + "）" } ?: ""
            "- [" + tag + "] " + item.text + ref
        }
        return "【当前条目状态】\n" + lines.joinToString("\n")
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
