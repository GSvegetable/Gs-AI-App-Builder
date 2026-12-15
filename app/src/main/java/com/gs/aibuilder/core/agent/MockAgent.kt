package com.gs.aibuilder.core.agent

import com.gs.aibuilder.core.model.Annotation
import com.gs.aibuilder.core.model.Block
import com.gs.aibuilder.core.model.BulletsBlock
import com.gs.aibuilder.core.model.Choice
import com.gs.aibuilder.core.model.ChoiceMode
import com.gs.aibuilder.core.model.Frame
import com.gs.aibuilder.core.model.ImageBlock
import com.gs.aibuilder.core.model.PaletteBlock
import com.gs.aibuilder.core.model.SketchBlock
import com.gs.aibuilder.core.model.SketchKind
import com.gs.aibuilder.core.model.TextBlock
import com.gs.aibuilder.core.model.Tone

/**
 * 空壳阶段的本地 Agent：按规则把"模糊想法"推向收敛。
 * 之后接入真实模型时，只要换一个 IdeationAgent 实现，UI 层完全不动。
 */
class MockAgent : IdeationAgent {

    private var seq = 0
    private var stage = 0
    private var concept: String = "这个想法"
    private val picks: MutableList<String> = mutableListOf()

    override suspend fun handle(request: AgentRequest, onDelta: (String) -> Unit): AgentTurn {
        // 代码追加了收口句 -> 这一轮不出问题，直接给想法摘要
        if (request.extraSystem.isNotBlank()) {
            val known = picks.joinToString("、").ifBlank { "你最初说的那句话" }
            return AgentTurn(
                text = "这是最后一轮。不再提问，一页想法摘要：" +
                    "\n结论：" + concept + "，方向是" + (picks.getOrNull(0) ?: "还没定") + "。" +
                    "\n由这几点推出：" + known + "。" +
                    "\n接下来要查的：尺寸与安全标准、摆放场景、预算。",
                choices = emptyList(),
                canvasNote = "收口：出了一页想法摘要"
            )
        }
        return when (val input = request.input) {
            is UserInput.Annotated -> onAnnotated(input.annotation, request)
            is UserInput.ChoicePicked -> onPicked(input.labels)
            is UserInput.Text -> onText(input.text)
        }
    }

    private fun nextId(prefix: String): String = prefix + "-" + (++seq)

    private fun pickAt(index: Int): String = picks.getOrNull(index).orEmpty()

    private fun conceptOf(text: String): String {
        val t = text.trim()
        val specific = Regex("(?:设计|做|画)(?:一)?(?:个|款|台|把|种)?([^，。,.!！?？、]{1,12})").find(t)
        if (specific != null) {
            val c = specific.groupValues[1].trim()
            if (c.isNotEmpty()) return c
        }
        val loose = Regex("([^，。,.!！?？、]{2,10})").find(t)
        val l = loose?.groupValues?.get(1)?.trim().orEmpty()
        return if (l.isNotEmpty()) l else t.take(8)
    }

    private fun onText(text: String): AgentTurn {
        if (stage == 0) {
            concept = conceptOf(text)
            stage = 1
            return AgentTurn(
                text = "先把感觉摊开再说。我给你抛了 3 个方向和一张最直白的草稿，" +
                    "你看哪个更接近脑子里的那个东西——不对就直接圈出来让我改。",
                choices = listOf(
                    Choice("d1", "更像一件工业产品", "规整、耐看、能批量"),
                    Choice("d2", "更像一个玩具 / 摆件", "有情绪、想拍照"),
                    Choice("d3", "像家具的一部分", "要融进家里，不突兀"),
                    Choice("d4", "我也不知道，先给我看别的", "换个角度刺激一下")
                ),
                newBlocks = listOf(
                    SketchBlock(
                        id = nextId("sk"), label = "草稿", kind = SketchKind.POWER_STRIP,
                        frame = Frame(24f, 24f, 358f, 250f), caption = "最直接的形态：" + concept, variant = 0
                    ),
                    ImageBlock(
                        id = nextId("im"), label = "方向 A", tone = Tone.GOLD,
                        frame = Frame(24f, 300f, 168f, 180f), caption = "工业感：规整、克制"
                    ),
                    ImageBlock(
                        id = nextId("im"), label = "方向 B", tone = Tone.SKY,
                        frame = Frame(210f, 300f, 168f, 180f), caption = "玩具感：圆润、有脾气"
                    ),
                    ImageBlock(
                        id = nextId("im"), label = "方向 C", tone = Tone.MOSS,
                        frame = Frame(24f, 500f, 354f, 170f), caption = "家居感：安静、能被忽略"
                    )
                ),
                canvasNote = "画布上放了 1 张草稿 + 3 个方向"
            )
        }

        picks.add(text.take(12))
        stage += 1
        return AgentTurn(
            text = "记下了。我顺着这个方向又推了一步，你看看是不是更接近了。" +
                "还有哪里不对，直接在画布上圈出来告诉我。",
            choices = listOf(
                Choice("s1", "差不多，继续往下", "锁定这个方向"),
                Choice("s2", "还差一点", "我再调"),
                Choice("s3", "完全不对", "换个思路重来")
            ),
            newBlocks = listOf(
                BulletsBlock(
                    id = nextId("bl"), label = "目前的共识",
                    frame = Frame(24f, 700f, 354f, 190f),
                    items = listOf("主题：" + concept, "你的感觉：" + text.take(24))
                )
            ),
            canvasNote = "加了一块「目前的共识」"
        )
    }

    private fun onPicked(labels: List<String>): AgentTurn {
        val picked = labels.firstOrNull().orEmpty()
        picks.add(picked)
        stage += 1

        return when (stage) {
            2 -> AgentTurn(
                text = "好，方向定下来了。现在得知道它在什么场合出现，" +
                    "这决定尺度、细节和要不要留手。",
                choices = listOf(
                    Choice("c1", "书桌 / 办公桌上", "天天看，用得久"),
                    Choice("c2", "随身带、路上用", "要小、要稳"),
                    Choice("c3", "送人 / 摆在明面上", "要拿得出手"),
                    Choice("c4", "还没想好，先按通用做", "别过度设计")
                ),
                newBlocks = listOf(
                    PaletteBlock(
                        id = nextId("pa"), label = "配色方向",
                        frame = Frame(24f, 920f, 354f, 140f),
                        colors = listOf("#F4BD3C", "#211D15", "#F4ECD9", "#5C7A54"),
                        caption = "按「" + picked + "」调的初版色"
                    )
                ),
                canvasNote = "加了一块「配色方向」"
            )

            3 -> AgentTurn(
                text = "最后一块拼图：这东西最终要长成什么样。" +
                    "选完我就把整套东西收口给你。",
                choices = listOf(
                    Choice("f1", "极简，功能优先", "去掉一切多余"),
                    Choice("f2", "有点玩心，带点小机关", "让人想多看一眼"),
                    Choice("f3", "厚实、笨重、很稳", "安全感优先"),
                    Choice("f4", "你决定", "我来收口")
                ),
                newBlocks = listOf(
                    BulletsBlock(
                        id = nextId("bl"), label = "目前的共识",
                        frame = Frame(24f, 1090f, 354f, 190f),
                        items = listOf(
                            "主题：" + concept,
                            "方向：" + pickAt(0),
                            "场合：" + pickAt(1)
                        )
                    )
                ),
                canvasNote = "更新了「目前的共识」"
            )

            else -> AgentTurn(
                text = "明白了，收口给你。这是按我们一路聊下来的东西做出来的版本——" +
                    "不满意就在画布上圈，我继续改。",
                choices = listOf(
                    Choice("n1", "整体再来一版", "换个方向"),
                    Choice("n2", "就这个方向，再细一点", "继续打磨")
                ),
                newBlocks = listOf(
                    SketchBlock(
                        id = nextId("sk"), label = "成品草图", kind = SketchKind.POWER_STRIP,
                        frame = Frame(24f, 1310f, 354f, 240f),
                        caption = concept + " · " + pickAt(2), variant = 2
                    ),
                    TextBlock(
                        id = nextId("tx"), label = "一句话概念",
                        frame = Frame(24f, 1580f, 354f, 130f),
                        body = "一个" + pickAt(0) + "取向的 " + concept + "，" +
                            "在" + pickAt(1) + "的场景里用。"
                    )
                ),
                canvasNote = "画布上补齐了成品草图和一句话概念"
            )
        }
    }

    private fun onAnnotated(annotation: Annotation, request: AgentRequest): AgentTurn {
        val note = annotation.note.ifBlank { "这里再改改" }
        val coords = AnnotationPayload.compact(annotation, request.blocks)
        val id = annotation.blockId
        val revised: Block = when {
            id.startsWith("pa") -> PaletteBlock(
                id = id, label = annotation.blockLabel,
                frame = Frame(24f, 920f, 354f, 140f),
                colors = listOf("#B5402A", "#211D15", "#EFE4C8", "#6FA8C7"),
                caption = "按你的圈注改过了：" + note
            )
            id.startsWith("im") -> ImageBlock(
                id = id, label = annotation.blockLabel,
                frame = Frame(24f, 300f, 168f, 180f), tone = Tone.CLAY,
                caption = "按你的圈注改过了：" + note, hint = "AI 图 · 占位"
            )
            id.startsWith("sk") -> SketchBlock(
                id = id, label = annotation.blockLabel,
                frame = Frame(24f, 24f, 358f, 250f), kind = SketchKind.POWER_STRIP,
                caption = "按你的圈注改过了：" + note, variant = 1
            )
            else -> TextBlock(
                id = id, label = annotation.blockLabel,
                frame = Frame(24f, 1090f, 354f, 190f),
                body = "按你的圈注改过了：" + note
            )
        }
        return AgentTurn(
            text = "圈到了 —— 「" + annotation.blockLabel + "」的这里" +
                (if (coords.isEmpty()) "" else "（" + coords + "）") +
                "。我按你说的改了，不满意就再圈一次。",
            choices = listOf(
                Choice("a1", "对了", "继续往下"),
                Choice("a2", "方向对但还差点", "再调一版"),
                Choice("a3", "不对", "这块整个换掉")
            ),
            replacedBlocks = listOf(revised),
            canvasNote = "已按圈注修改「" + annotation.blockLabel + "」"
        )
    }
}
