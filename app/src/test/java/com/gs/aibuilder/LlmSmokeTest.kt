package com.gs.aibuilder

import com.gs.aibuilder.core.agent.AgentRequest
import com.gs.aibuilder.core.agent.LlmAgent
import com.gs.aibuilder.core.agent.Prompts
import com.gs.aibuilder.core.agent.UserInput
import com.gs.aibuilder.core.llm.LlmClient
import com.gs.aibuilder.core.model.Block
import com.gs.aibuilder.core.model.Choice
import com.gs.aibuilder.core.model.Frame
import com.gs.aibuilder.core.model.Message
import com.gs.aibuilder.core.model.Role
import com.gs.aibuilder.core.model.SpecDelta
import com.gs.aibuilder.core.model.SpecItem
import com.gs.aibuilder.core.model.SpecStatus
import com.gs.aibuilder.core.model.TextBlock
import com.gs.aibuilder.core.store.StudioViewModel
import com.gs.aibuilder.core.store.applyTurn
import com.gs.aibuilder.core.store.closingSystemFor
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * 真实模型冒烟测试：没有设置 DEEPSEEK_API_KEY 时自动跳过（公开仓库 CI 不受影响）。
 *
 * 这里只验「通路」：流式、解析、spec 合并、第 6 轮收口。
 * 提示词好不好用由人判断，测试不去替提示词打分。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class LlmSmokeTest {

    private fun key(): String? {
        val k = System.getenv("DEEPSEEK_API_KEY")
        return if (k.isNullOrBlank()) null else k
    }

    private fun agent(key: String) =
        LlmAgent(LlmClient("https://api.deepseek.com", key, "deepseek-flash"))

    @Test
    fun realModelStreamsParsesAndFillsCanvas() {
        val key = key()
        if (key == null) {
            println("SKIP: 没有 DEEPSEEK_API_KEY")
            return
        }
        val idea = "我想设计一个插排，但没什么好想法"
        val request = AgentRequest(
            conversation = listOf(Message("m1", Role.USER, idea)),
            blocks = emptyList(),
            annotations = emptyList(),
            input = UserInput.Text(idea)
        )
        val chunks = ArrayList<String>()
        val turn = runBlocking { agent(key).handle(request) { chunks.add(it) } }

        println("SMOKE_CHUNKS=" + chunks.size)
        println("SMOKE_RAW_LEN=" + chunks.joinToString("").length)
        println("SMOKE_TEXT=" + turn.text)
        println("SMOKE_CHOICES=" + turn.choices.map { it.label })
        println("SMOKE_BLOCKS=" + turn.newBlocks.size)
        println("SMOKE_SPEC_DELTAS=" + turn.specDeltas.size)

        assertTrue("流式应该分多段吐出来", chunks.size > 1)
        assertTrue("输出应该能解析成 JSON", turn.parsed)
        assertTrue("应该有回复", turn.text.isNotBlank())
        // 选项个数是提示词行为，这里只记录，不当成通路故障
        println("SMOKE_CHOICES_COUNT=" + turn.choices.size)
    }

    @Test
    fun closingTurnProducesSummary() {
        val key = key()
        if (key == null) {
            println("SKIP: 没有 DEEPSEEK_API_KEY")
            return
        }
        val talk = listOf(
            Message("m1", Role.USER, "我想设计一个插排"),
            Message("m2", Role.AGENT, "你更想要哪种感觉？"),
            Message("m3", Role.USER, "工业感"),
            Message("m4", Role.AGENT, "用在哪？"),
            Message("m5", Role.USER, "书桌上"),
            Message("m6", Role.AGENT, "最后确认形态？"),
            Message("m7", Role.USER, "极简一点")
        )
        val request = AgentRequest(
            conversation = talk,
            blocks = emptyList(),
            annotations = emptyList(),
            input = UserInput.Text("就按这个来"),
            extraSystem = StudioViewModel.CLOSING_SENTENCE
        )
        val turn = runBlocking { agent(key).handle(request) }
        println("SMOKE_CLOSING_TEXT=" + turn.text)
        println("SMOKE_CLOSING_CHOICES=" + turn.choices.map { it.label })
        assertTrue("收口那轮也要能解析", turn.parsed)
        assertTrue("收口那轮要有摘要", turn.text.isNotBlank())
    }

    @Test
    fun specMergeAppliesOnlyDeltas() {
        val existing = listOf(SpecItem("s1", "形态：工业感", SpecStatus.FIXED, "bl-1"))
        val blocks: List<Block> = listOf(
            TextBlock("bl-1", "草稿", Frame(24f, 24f, 300f, 120f), "草稿")
        )
        val deltas = listOf(
            SpecDelta("bl-1", "形态：工业感，已定", SpecStatus.FIXED),
            SpecDelta(null, "尺寸还没定", SpecStatus.PENDING)
        )
        val (spec, newBlocks) = applyTurn(existing, blocks, deltas, emptyList())

        assertEquals("两条增量合并后应该有两条条目", 2, spec.size)
        assertEquals("已有条目只更新内容", "形态：工业感，已定", spec[0].text)
        assertEquals(SpecStatus.FIXED, spec[0].status)
        assertEquals(SpecStatus.PENDING, spec[1].status)
        assertNotNull("没带 blockId 的增量要落到一个待定节点上", spec[1].blockId)
        assertEquals("只给新条目生成待定节点", 2, newBlocks.size)
        assertTrue(newBlocks.any { it.id == spec[1].blockId })

        // 没有增量时，存量原样返回
        val (sameSpec, sameBlocks) = applyTurn(existing, blocks, emptyList(), emptyList())
        assertEquals(existing, sameSpec)
        assertEquals(blocks, sameBlocks)
    }

    @Test
    fun closingOnlyTriggersAtSixUserReplies() {
        assertEquals("第 5 轮不收口", "", closingSystemFor(5))
        assertTrue(
            "第 6 轮要带上收口句",
            closingSystemFor(6).contains(StudioViewModel.CLOSING_SENTENCE)
        )
        assertEquals("第 7 轮不收口", "", closingSystemFor(7))
    }

    @Test
    fun pickedChoiceBecomesLastUserTurnInHistory() {
        val user = Message("m1", Role.USER, "我想设计一个机械摆件")
        val reply = Message(
            "m2", Role.AGENT, "你先选一个方向",
            choices = listOf(Choice("c0", "先出一版设计草图"), Choice("c1", "手感优先"))
        )
        val request = AgentRequest(
            conversation = listOf(user, reply),
            blocks = emptyList(),
            annotations = emptyList(),
            input = UserInput.ChoicePicked("m2", listOf("先出一版设计草图"))
        )
        val history = Prompts.historyOf(request)
        assertEquals("点选项后历史最后一条必须是 user 消息", "user", history.last().role)
        assertEquals("我选了：先出一版设计草图（没选：手感优先）", history.last().content)
        assertEquals("上一轮 assistant 的回复要在", "assistant", history[1].role)
        assertEquals("你先选一个方向", history[1].content)
    }

    @Test
    fun promptKeepsFinalizedTextAndCarriesContext() {
        val request = AgentRequest(
            conversation = emptyList(),
            blocks = emptyList(),
            annotations = emptyList(),
            input = UserInput.Text("x"),
            spec = listOf(SpecItem("s1", "尺寸还没定", SpecStatus.PENDING, "bl-9"))
        )
        val prompt = Prompts.buildSystemPrompt(request)
        val draft = readFinalizedPrompt()

        assertTrue("主提示词必须与定稿逐字一致", prompt.startsWith(draft))
        assertTrue("条目状态必须进上下文", prompt.contains("尺寸还没定"))
        assertTrue("条目状态要带 pending", prompt.contains("pending"))
        assertFalse("不能再写死画布宽高", prompt.contains("420") || prompt.contains("2100"))
        assertTrue("块白名单要含 shape", prompt.contains("shape"))
    }

    /** 从 docs/prompt-draft.md 里读出定稿正文，防止提示词被手滑改掉。 */
    private fun readFinalizedPrompt(): String {
        val candidates = listOf(
            File("docs/prompt-draft.md"),
            File("../docs/prompt-draft.md")
        )
        val file = candidates.firstOrNull { it.exists() }
            ?: error("找不到 docs/prompt-draft.md（cwd=" + File(".").absolutePath + "）")
        val text = file.readText()
        val first = Regex("```\n(.*?)```", RegexOption.DOT_MATCHES_ALL)
            .find(text)?.groupValues?.get(1)
            ?: error("定稿文件里没有代码块")
        return first.trim()
    }
}
