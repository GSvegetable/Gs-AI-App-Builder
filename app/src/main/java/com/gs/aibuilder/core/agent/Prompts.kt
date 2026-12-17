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
直接说你认为我要的是什么，具体到我会怎么用它，别讲概念；再问一个问题。
要我选择时，给两个故意相反的做法。
我说出第三种想法，就围绕它再给一组对照。我说“你来定”或让你直接动手，就给个粗糙草图，标为待定，不再问。
这个答案如果不改变最终方案，就别问，直接定下来，说明你定了什么。
我指的东西不清楚时（“那个圆”“这里”），请我在白板上圈出来，别猜着改。
"""

    /** 输出契约与坐标约定：格式由代码和 schema 兜住，不塞进定稿正文。 */
    private const val CONTRACT = """
【输出格式】
每轮只输出一个 JSON 对象，不要输出 JSON 以外的内容：
{
  "reply": "给用户看的一段话",
  "choices": ["做法A", "做法B"],
  "spec": [{"blockId": "可选，指向画布上的块", "parent": "可选，这条从哪一条长出来（填另一条的 blockId）",
             "text": "自由命名", "status": "fixed|pending|rejected"}],
  "blocks": [
    {"id": "块id", "type": "text|image|palette|bullets|shape", "label": "块标题",
     "w": 320, "h": 220, "body": "text 的正文",
     "items": ["bullets 的每一条"], "colors": ["#3C5A96"],
     "tone": "gold|sky|moss|ink|cream|clay", "caption": "图注",
     "prims": [{"kind": "rect|roundrect|circle|line|poly|text", "x": 0.1, "y": 0.1, "w": 0.6, "h": 0.3, "r": 0.05,
                "points": [[0.1, 0.2], [0.4, 0.5], [0.7, 0.2]], "text": "text 的文字"}]}
  ],
  "canvasNote": "一句话说明这次画布变了什么"
}

- choices：0 个或 2 个。0 个表示这轮没有要问的，直接往下做；2 个必须故意相反。没有要问的问题时给空数组。
- spec：只返回新增的条目和状态变化的条目，状态没变的不要重复返回。blockId 缺省表示这是一条新的待定条目；parent 填另一条的 blockId，表示这条从它长出来；我否掉的方向标 rejected。
- blocks：只放这一轮新增或替换的块，type 只能是 text|image|palette|bullets|shape。没有新增块时给空数组。
- 草图用 shape 画：prims 里放简单图元（矩形 rect、圆角矩形 roundrect、圆 circle、线 line、折线 poly、文字 text），最多 24 个，坐标是块内 0..1：rect/circle 用 x,y,w,h，圆角矩形多给一个 r 当圆角，线从 (x,y) 画到 (x+w,y+h)，折线用 points 给一串 [[x,y],…] 拐点，text 在 (x,y) 写文字。图上每个部件旁边用 TEXT 写上名字。回复里说画了什么，图上就必须有什么。没有 prims 的 shape 按文字卡显示。spec 条目已经生成卡片的事，不要另发一块。

【坐标约定】
画布是四向无限的，没有边界也没有固定尺寸。块不用写坐标（别输出 x、y），代码会把新块排到它来源块的旁边，并避开已有块。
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
            val par = item.parent?.let { "（parent=" + it + "）" } ?: ""
            "- [" + tag + "] " + item.text + ref + par
        }
        return "【当前条目状态】\n" + lines.joinToString("\n")
    }

    /**
     * 把会话转成模型能读的历史。
     *
     * 点选项不会有新的 Message 进会话（只在那条回复上打了个 picked 标记），
     * 所以这里补一条 user 消息把「我选了谁、没选谁」说给模型听；选项用原文。
     */
    fun historyOf(request: AgentRequest): List<ChatTurn> {
        val turns = request.conversation.map { message ->
            ChatTurn(
                role = if (message.role == Role.USER) "user" else "assistant",
                content = message.text
            )
        }.toMutableList()
        val input = request.input
        if (input is UserInput.ChoicePicked) {
            val picked = input.labels.filter { it.isNotBlank() }
            val offered = request.conversation.firstOrNull { it.id == input.messageId }
                ?.choices?.map { it.label }.orEmpty()
            val notPicked = offered.filterNot { it in picked }
            val text = buildString {
                append("我选了：").append(picked.joinToString("、"))
                if (notPicked.isNotEmpty()) {
                    append("（没选：").append(notPicked.joinToString("、")).append("）")
                }
            }
            turns.add(ChatTurn("user", text))
        }
        return turns
    }

    private fun fmt(v: Float): String = String.format(java.util.Locale.US, "%.0f", v)
}
