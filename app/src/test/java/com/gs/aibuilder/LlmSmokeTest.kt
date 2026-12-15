package com.gs.aibuilder

import com.gs.aibuilder.core.agent.AgentRequest
import com.gs.aibuilder.core.agent.LlmAgent
import com.gs.aibuilder.core.agent.UserInput
import com.gs.aibuilder.core.llm.LlmClient
import com.gs.aibuilder.core.model.Message
import com.gs.aibuilder.core.model.Role
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * 真实模型冒烟测试：没有设置 DEEPSEEK_API_KEY 时自动跳过（公开仓库 CI 不受影响）。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class LlmSmokeTest {

    @Test
    fun realModelTurnsIdeaIntoQuestionAndBlocks() {
        val key = System.getenv("DEEPSEEK_API_KEY")
        if (key.isNullOrBlank()) {
            println("SKIP: 没有 DEEPSEEK_API_KEY")
            return
        }
        val agent = LlmAgent(LlmClient("https://api.deepseek.com", key, "deepseek-flash"))
        val idea = "我想设计一个插排，但没什么好想法"
        val request = AgentRequest(
            conversation = listOf(Message("m1", Role.USER, idea)),
            blocks = emptyList(),
            annotations = emptyList(),
            input = UserInput.Text(idea)
        )
        val turn = runBlocking { agent.handle(request) }
        println("TURN_TEXT=" + turn.text)
        println("TURN_CHOICES=" + turn.choices.map { it.label })
        println("TURN_BLOCKS=" + turn.newBlocks.size)
        println("TURN_NOTE=" + turn.canvasNote)
        assertTrue("模型应该回话", turn.text.isNotBlank())
        assertTrue("模型应该给选项", turn.choices.isNotEmpty())
        assertTrue("模型应该往画布放东西", turn.newBlocks.isNotEmpty())
    }
}