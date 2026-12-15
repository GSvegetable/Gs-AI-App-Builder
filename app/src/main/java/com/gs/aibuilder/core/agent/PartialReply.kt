package com.gs.aibuilder.core.agent

/**
 * 模型是按 JSON 输出的，流式过程中先把已经写出来的 reply 字段抠出来，
 * 这样聊天气泡能像打字一样出字，而不是先甩一段 JSON。
 */
object PartialReply {

    fun extract(raw: String): String {
        val marker = "\"reply\""
        val idx = raw.indexOf(marker)
        if (idx < 0) return ""
        val colon = raw.indexOf(':', idx)
        if (colon < 0) return ""
        var i = colon + 1
        while (i < raw.length && raw[i].isWhitespace()) i++
        if (i >= raw.length || raw[i] != '"') return ""
        val sb = StringBuilder()
        i++
        while (i < raw.length) {
            val c = raw[i]
            if (c == '\\') {
                i++
                if (i < raw.length) {
                    sb.append(raw[i])
                    i++
                }
                continue
            }
            if (c == '"') break
            sb.append(c)
            i++
        }
        return sb.toString()
    }
}