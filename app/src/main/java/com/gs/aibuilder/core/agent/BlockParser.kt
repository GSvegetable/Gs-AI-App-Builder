package com.gs.aibuilder.core.agent

import com.gs.aibuilder.core.model.Choice
import com.gs.aibuilder.core.model.ChoiceMode
import com.gs.aibuilder.core.model.ModelJson
import org.json.JSONObject

/** 把模型返回的 JSON 还原成 AgentTurn；解析不了就当纯文本回复。 */
object BlockParser {

    fun parseTurn(raw: String): AgentTurn {
        val text = raw.trim()
        val json = extractJson(text) ?: return AgentTurn(text = text)
        return try {
            val obj = JSONObject(json)
            val choices = ArrayList<Choice>()
            obj.optJSONArray("choices")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val c = arr.optJSONObject(i) ?: continue
                    val label = c.optString("label").trim()
                    if (label.isEmpty()) continue
                    choices.add(
                        Choice(
                            id = c.optString("id", "c" + i),
                            label = label,
                            detail = c.optString("detail").trim().ifBlank { null }
                        )
                    )
                }
            }
            val blocks = ArrayList<com.gs.aibuilder.core.model.Block>()
            obj.optJSONArray("blocks")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val b = arr.optJSONObject(i) ?: continue
                    ModelJson.blockFromJson(b)?.let { blocks.add(it) }
                }
            }
            val mode = if (obj.optString("choiceMode", "single").equals("multi", true)) {
                ChoiceMode.MULTI
            } else {
                ChoiceMode.SINGLE
            }
            AgentTurn(
                text = obj.optString("reply").ifBlank { text },
                choices = choices,
                choiceMode = mode,
                newBlocks = blocks,
                canvasNote = obj.optString("canvasNote").trim().ifBlank { null }
            )
        } catch (e: Exception) {
            AgentTurn(text = text)
        }
    }

    private fun extractJson(text: String): String? {
        val start = text.indexOf('{')
        val end = text.lastIndexOf('}')
        if (start < 0 || end <= start) return null
        return text.substring(start, end + 1)
    }
}