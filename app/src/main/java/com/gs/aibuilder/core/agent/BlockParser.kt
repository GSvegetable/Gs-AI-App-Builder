package com.gs.aibuilder.core.agent

import com.gs.aibuilder.core.model.Choice
import com.gs.aibuilder.core.model.ChoiceMode
import com.gs.aibuilder.core.model.ModelJson
import com.gs.aibuilder.core.model.SpecDelta
import com.gs.aibuilder.core.model.SpecStatus
import org.json.JSONObject

/** 把模型返回的 JSON 还原成 AgentTurn；解析不了就当纯文本回复。 */
object BlockParser {

    fun parseTurn(raw: String): AgentTurn {
        val text = raw.trim()
        val json = extractJson(text)
            ?: return AgentTurn(text = text, parsed = false, parseError = "输出里没有找到 JSON 对象")
        return try {
            val obj = JSONObject(json)
            val choices = ArrayList<Choice>()
            obj.optJSONArray("choices")?.let { arr ->
                for (i in 0 until arr.length()) {
                    choiceOf(arr.opt(i), i)?.let { choices.add(it) }
                }
            }
            val blocks = ArrayList<com.gs.aibuilder.core.model.Block>()
            obj.optJSONArray("blocks")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val b = arr.optJSONObject(i) ?: continue
                    ModelJson.blockFromJson(b)?.let { blocks.add(it) }
                }
            }
            val deltas = ArrayList<SpecDelta>()
            obj.optJSONArray("spec")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val s = arr.optJSONObject(i) ?: continue
                    val txt = s.optString("text").trim()
                    val bid = s.optString("blockId").trim().ifBlank { null }
                    val parent = s.optString("parent").trim().ifBlank { null }
                    if (txt.isEmpty() && bid == null) continue
                    deltas.add(
                        SpecDelta(
                            blockId = bid,
                            // 空 text 保持空：只改状态的增量不要拿 blockId 当文字
                            text = txt,
                            status = statusOf(s.optString("status")),
                            parent = parent
                        )
                    )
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
                canvasNote = obj.optString("canvasNote").trim().ifBlank { null },
                specDeltas = deltas
            )
        } catch (e: Exception) {
            AgentTurn(
                text = text,
                parsed = false,
                parseError = e.message ?: e.javaClass.simpleName
            )
        }
    }

    /**
     * 选项两种写法都认：
     * - 字符串："choices": ["做法A", "做法B"]（定稿提示词要求的就是这个）
     * - 对象："choices": [{"label": "做法A", "detail": "一句话"}]（旧契约）
     */
    private fun choiceOf(raw: Any?, index: Int): Choice? = when (raw) {
        is String -> raw.trim().takeIf { it.isNotEmpty() }
            ?.let { Choice(id = "c" + index, label = it, detail = null) }
        is JSONObject -> raw.optString("label").trim().takeIf { it.isNotEmpty() }?.let { label ->
            Choice(
                id = raw.optString("id", "c" + index),
                label = label,
                detail = raw.optString("detail").trim().ifBlank { null }
            )
        }
        else -> null
    }

    private fun statusOf(name: String): SpecStatus = runCatching {
        SpecStatus.valueOf(name.trim().uppercase())
    }.getOrDefault(SpecStatus.PENDING)

    private fun extractJson(text: String): String? {
        val start = text.indexOf('{')
        val end = text.lastIndexOf('}')
        if (start < 0 || end <= start) return null
        return text.substring(start, end + 1)
    }
}