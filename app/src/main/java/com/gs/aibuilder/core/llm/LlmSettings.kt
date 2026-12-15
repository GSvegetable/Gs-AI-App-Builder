package com.gs.aibuilder.core.llm

import android.content.Context

/**
 * 模型来源。两条通道都是 OpenAI 兼容的 chat completions，差别只在地址和参数。
 *
 *  - DeepSeek：官方云端，需要 key。
 *  - 本地模型：Ollama 之类自己跑的，OpenAI 兼容端点在 baseUrl 后面挂 /v1。
 */
enum class LlmProvider(
    val id: String,
    val label: String,
    val defaultBase: String,
    val defaultModel: String,
    val defaultKey: String,
    val local: Boolean
) {
    DEEPSEEK(
        id = "deepseek",
        label = "DeepSeek",
        defaultBase = "https://api.deepseek.com",
        defaultModel = "deepseek-flash",
        defaultKey = "",
        local = false
    ),
    LOCAL(
        id = "local",
        label = "本地模型",
        defaultBase = "http://127.0.0.1:11434",
        defaultModel = "gemma-4-E2B-it",
        defaultKey = "local",
        local = true
    );

    companion object {
        fun of(id: String?): LlmProvider = values().firstOrNull { it.id == id } ?: DEEPSEEK
    }
}

/**
 * 模型接入设置。key 存在本机 SharedPreferences，不进代码库、不进发布包。
 *
 * 每个来源各存一份配置，来回切的时候不会把上一条通道的地址和 key 冲掉。
 */
class LlmSettings(context: Context) {

    private val prefs = context.getSharedPreferences("llm_settings", Context.MODE_PRIVATE)

    init {
        // v0.3 之前的 key 存在 api_key，升级后搬进 deepseek 通道，别让人重填一遍
        val legacy = prefs.getString(KEY_API, null)
        if (!legacy.isNullOrBlank() && !prefs.contains(keyOf(LlmProvider.DEEPSEEK, "api"))) {
            prefs.edit().putString(keyOf(LlmProvider.DEEPSEEK, "api"), legacy).apply()
        }
    }

    var provider: LlmProvider
        get() = LlmProvider.of(prefs.getString(KEY_PROVIDER, LlmProvider.DEEPSEEK.id))
        set(value) = prefs.edit().putString(KEY_PROVIDER, value.id).apply()

    fun apiKeyOf(p: LlmProvider): String =
        prefs.getString(keyOf(p, "api"), p.defaultKey).orEmpty()

    fun baseUrlOf(p: LlmProvider): String =
        prefs.getString(keyOf(p, "base"), p.defaultBase).orEmpty()

    fun modelOf(p: LlmProvider): String =
        prefs.getString(keyOf(p, "model"), p.defaultModel).orEmpty()

    fun setApiKey(p: LlmProvider, value: String) =
        prefs.edit().putString(keyOf(p, "api"), value.trim()).apply()

    fun setBaseUrl(p: LlmProvider, value: String) =
        prefs.edit().putString(keyOf(p, "base"), value.trim().ifEmpty { p.defaultBase }).apply()

    fun setModel(p: LlmProvider, value: String) =
        prefs.edit().putString(keyOf(p, "model"), value.trim().ifEmpty { p.defaultModel }).apply()

    var thinking: Boolean
        get() = prefs.getBoolean(KEY_THINKING, false)
        set(value) = prefs.edit().putBoolean(KEY_THINKING, value).apply()

    /** 本地模型不需要真 key，默认就给 "local"，所以只有 DeepSeek 才需要用户配好。 */
    val configured: Boolean
        get() = provider.local || apiKeyOf(provider).isNotBlank()

    private var cachedConfig: String = ""
    private var cachedClient: LlmClient? = null

    fun client(): LlmClient {
        val p = provider
        val key = p.id + "|" + apiKeyOf(p) + "|" + baseUrlOf(p) + "|" + modelOf(p) + "|" + thinking
        if (key != cachedConfig || cachedClient == null) {
            cachedConfig = key
            cachedClient = LlmClient(
                baseUrl = baseUrlOf(p),
                apiKey = apiKeyOf(p),
                model = modelOf(p),
                thinking = thinking,
                provider = p
            )
        }
        return cachedClient!!
    }

    private fun keyOf(p: LlmProvider, field: String) = "p_${p.id}_$field"

    companion object {
        val DEFAULT_BASE = LlmProvider.DEEPSEEK.defaultBase
        val DEFAULT_MODEL = LlmProvider.DEEPSEEK.defaultModel
        private const val KEY_API = "api_key"
        private const val KEY_PROVIDER = "provider"
        private const val KEY_THINKING = "thinking"
    }
}
