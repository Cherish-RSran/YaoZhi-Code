package com.hypercode.api

import com.hypercode.settings.ChatModelConfig
import com.hypercode.settings.SettingsState

object ProviderFactory {

    fun createChatProvider(config: ChatModelConfig): AIProvider {
        val s = SettingsState.instance
        val key = config.apiKey
        requireKey(key, config.name)
        return when (config.provider) {
            "anthropic" -> AnthropicProvider(apiKey = key, baseUrl = config.baseUrl.ifBlank { "https://api.anthropic.com" }, model = config.model)
            else -> OpenAIProvider(apiKey = key, baseUrl = config.baseUrl.ifBlank { "https://api.openai.com" }, completionModel = config.model, chatModel = config.model)
        }
    }

    suspend fun testConnection(config: ChatModelConfig): String? {
        return try {
            val provider = createChatProvider(config)
            val msgs = listOf(ChatMessage("user", "Hi, reply with just the word 'OK' and nothing else."))
            val response = provider.chat(msgs)
            if (response.isBlank()) "无响应" else null
        } catch (e: NoApiKeyException) { "API Key 未配置" }
        catch (e: AIException) { e.message ?: "请求失败" }
        catch (e: Exception) { e.message ?: "未知错误" }
    }

    fun currentChatModelName() = SettingsState.instance.getActiveChatModel().name
    fun currentProviderName(): String = with(SettingsState.instance.getActiveChatModel()) { when (provider) { "anthropic" -> "Anthropic"; else -> "OpenAI" } }

    private fun requireKey(key: String, name: String): String { if (key.isBlank()) throw NoApiKeyException(); return key }
}
