package com.gs.aibuilder.core.store

import android.content.Context
import com.gs.aibuilder.core.model.Annotation
import com.gs.aibuilder.core.model.Block
import com.gs.aibuilder.core.model.Message
import com.gs.aibuilder.core.model.ModelJson
import com.gs.aibuilder.core.model.Role
import com.gs.aibuilder.core.model.Session
import com.gs.aibuilder.core.model.SessionSummary
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * 会话存本地 JSON 文件，一个会话一个文件。
 * 数据量上来之后再换 Room，现在这样零依赖、可直接读可导出。
 */
class SessionStore(context: Context) {

    private val dir = File(context.filesDir, "sessions").apply { mkdirs() }

    fun list(): List<SessionSummary> {
        val files = dir.listFiles { f -> f.name.endsWith(".json") } ?: return emptyList()
        return files.mapNotNull { file ->
            runCatching {
                val obj = JSONObject(file.readText())
                SessionSummary(
                    id = obj.optString("id"),
                    title = obj.optString("title", "未命名"),
                    updatedAt = obj.optLong("updatedAt"),
                    messageCount = obj.optJSONArray("messages")?.length() ?: 0
                )
            }.getOrNull()
        }.sortedByDescending { it.updatedAt }
    }

    fun load(id: String): Session? {
        val file = File(dir, id + ".json")
        if (!file.exists()) return null
        return runCatching {
            val obj = JSONObject(file.readText())
            Session(
                id = obj.optString("id"),
                title = obj.optString("title", "未命名"),
                createdAt = obj.optLong("createdAt"),
                updatedAt = obj.optLong("updatedAt"),
                messages = messagesFrom(obj.optJSONArray("messages")),
                blocks = blocksFrom(obj.optJSONArray("blocks")),
                annotations = annotationsFrom(obj.optJSONArray("annotations")),
                spec = specFrom(obj.optJSONArray("spec")),
                pinned = stringsFrom(obj.optJSONArray("pinned"))
            )
        }.getOrNull()
    }

    fun save(session: Session) {
        val obj = JSONObject()
            .put("id", session.id)
            .put("title", session.title)
            .put("createdAt", session.createdAt)
            .put("updatedAt", session.updatedAt)
            .put("messages", messagesTo(session.messages))
            .put("blocks", blocksTo(session.blocks))
            .put("annotations", annotationsTo(session.annotations))
            .put("spec", specTo(session.spec))
            .put("pinned", JSONArray(session.pinned))
        File(dir, session.id + ".json").writeText(obj.toString())
    }

    fun delete(id: String) {
        File(dir, id + ".json").delete()
    }

    private fun messagesTo(list: List<Message>): JSONArray {
        val arr = JSONArray()
        list.forEach { m ->
            arr.put(
                JSONObject()
                    .put("id", m.id)
                    .put("role", m.role.name)
                    .put("text", m.text)
                    .put("choiceMode", m.choiceMode.name)
                    .put("picked", JSONArray(m.picked))
                    .put("canvasNote", m.canvasNote ?: "")
                    .put("time", m.time)
            )
        }
        return arr
    }

    private fun messagesFrom(array: JSONArray?): List<Message> {
        if (array == null) return emptyList()
        val out = ArrayList<Message>()
        for (i in 0 until array.length()) {
            val o = array.optJSONObject(i) ?: continue
            val picked = ArrayList<String>()
            o.optJSONArray("picked")?.let { arr ->
                for (k in 0 until arr.length()) picked.add(arr.optString(k))
            }
            out.add(
                Message(
                    id = o.optString("id"),
                    role = if (o.optString("role") == Role.USER.name) Role.USER else Role.AGENT,
                    text = o.optString("text"),
                    choiceMode = runCatching { com.gs.aibuilder.core.model.ChoiceMode.valueOf(o.optString("choiceMode")) }
                        .getOrDefault(com.gs.aibuilder.core.model.ChoiceMode.SINGLE),
                    picked = picked,
                    canvasNote = o.optString("canvasNote").ifBlank { null },
                    time = o.optLong("time")
                )
            )
        }
        return out
    }

    private fun blocksTo(list: List<Block>): JSONArray {
        val arr = JSONArray()
        list.forEach { arr.put(ModelJson.blockToJson(it)) }
        return arr
    }

    private fun blocksFrom(array: JSONArray?): List<Block> {
        if (array == null) return emptyList()
        val out = ArrayList<Block>()
        for (i in 0 until array.length()) {
            val o = array.optJSONObject(i) ?: continue
            ModelJson.blockFromJson(o)?.let { out.add(it) }
        }
        return out
    }

    private fun annotationsTo(list: List<Annotation>): JSONArray {
        val arr = JSONArray()
        list.forEach { arr.put(ModelJson.annotationToJson(it)) }
        return arr
    }

    private fun specTo(list: List<com.gs.aibuilder.core.model.SpecItem>): JSONArray {
        val arr = JSONArray()
        list.forEach { item ->
            arr.put(
                JSONObject()
                    .put("id", item.id)
                    .put("text", item.text)
                    .put("status", item.status.name)
                    .put("blockId", item.blockId ?: "")
                    .put("parent", item.parent ?: "")
            )
        }
        return arr
    }

    private fun specFrom(array: JSONArray?): List<com.gs.aibuilder.core.model.SpecItem> {
        if (array == null) return emptyList()
        val out = ArrayList<com.gs.aibuilder.core.model.SpecItem>()
        for (i in 0 until array.length()) {
            val o = array.optJSONObject(i) ?: continue
            out.add(
                com.gs.aibuilder.core.model.SpecItem(
                    id = o.optString("id"),
                    text = o.optString("text"),
                    status = runCatching {
                        com.gs.aibuilder.core.model.SpecStatus.valueOf(o.optString("status"))
                    }.getOrDefault(com.gs.aibuilder.core.model.SpecStatus.PENDING),
                    blockId = o.optString("blockId").ifBlank { null },
                    parent = o.optString("parent").ifBlank { null }
                )
            )
        }
        return out
    }

    private fun stringsFrom(array: JSONArray?): List<String> {
        if (array == null) return emptyList()
        val out = ArrayList<String>()
        for (i in 0 until array.length()) {
            val v = array.optString(i)
            if (v.isNotBlank()) out.add(v)
        }
        return out
    }

    private fun annotationsFrom(array: JSONArray?): List<Annotation> {
        if (array == null) return emptyList()
        val out = ArrayList<Annotation>()
        for (i in 0 until array.length()) {
            val o = array.optJSONObject(i) ?: continue
            out.add(ModelJson.annotationFromJson(o))
        }
        return out
    }
}