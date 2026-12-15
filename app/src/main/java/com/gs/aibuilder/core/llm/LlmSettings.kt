package com.gs.aibuilder.core.llm

import android.content.Context

/**
 * 模型接入设置。key 存在本机 SharedPreferences，不进代码库、不进发布包。
 */
class LlmSettings(context: Context) {

    private val prefs = context.getSharedPreferences("llm_settings", Context.MODE_PRIVATE)

    var apiKey: String
        get() = prefs.getString(KEY_API, "").orEmpty()
        set(value) = prefs.edit().putString(KEY_API, value.trim()).apply()

    var baseUrl: String
        get() = prefs.getString(KEY_BASE, DEFAULT_BASE).orEmpty()
        set(value) = prefs.edit().putString(KEY_BASE, value.trim().ifEmpty { DEFAULT_BASE }).apply()

    var model: String
        get() = prefs.getString(KEY_MODEL, DEFAULT_MODEL).orEmpty()
        set(value) = prefs.edit().putString(KEY_MODEL, value.trim().ifEmpty { DEFAULT_MODEL }).apply()

    var thinking: Boolean
        get() = prefs.getBoolean(KEY_THINKING, false)
        set(value) = prefs.edit().putBoolean(KEY_THINKING, value).apply()

    val configured: Boolean get() = apiKey.isNotBlank()

    private var cachedConfig: String = ""
    private var cachedClient: LlmClient? = null

    fun client(): LlmClient {
        val key = apiKey + "|" + baseUrl + "|" + model + "|" + thinking
        if (key != cachedConfig || cachedClient == null) {
            cachedConfig = key
            cachedClient = LlmClient(baseUrl, apiKey, model, thinking)
        }
        return cachedClient!!
    }

    companion object {
        const val DEFAULT_BASE = "https://api.deepseek.com"
        const val DEFAULT_MODEL = "deepseek-flash"
        private const val KEY_API = "api_key"
        private const val KEY_BASE = "base_url"
        private const val KEY_MODEL = "model"
        private const val KEY_THINKING = "thinking"
    }
}