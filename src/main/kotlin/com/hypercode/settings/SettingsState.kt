package com.hypercode.settings

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.PersistentStateComponent
import com.intellij.openapi.components.State
import com.intellij.openapi.components.Storage
import com.intellij.util.xmlb.XmlSerializerUtil
import com.intellij.util.xmlb.annotations.Tag
import com.intellij.util.xmlb.annotations.XCollection
import java.util.UUID

@State(name = "HyperCodeSettings", storages = [Storage("HyperCodeSettings.xml")])
class SettingsState : PersistentStateComponent<SettingsState> {

    @Tag var displayLanguage: String = "中文"
    @Tag var commentLanguage: String = "中文"

    @XCollection(elementTypes = [ChatModelConfig::class])
    var chatModels: MutableList<ChatModelConfig> = mutableListOf(
        ChatModelConfig(UUID.randomUUID().toString(), "DeepSeek V3", "openai", "", "https://api.deepseek.com", "deepseek-chat"),
        ChatModelConfig(UUID.randomUUID().toString(), "Anthropic Claude", "anthropic", "", "https://api.anthropic.com", "claude-sonnet-4-20250514"),
        ChatModelConfig(UUID.randomUUID().toString(), "OpenAI GPT-4o", "openai", "", "https://api.openai.com", "gpt-4o")
    )
    @Tag var activeChatModelId: String = ""
    @Tag var systemPrompt: String = "你是 YaoZhi AI 编程助手。用中文回答。代码使用标准 Markdown 代码块。回答简洁专业。"
    @Tag var quickPhrases: MutableList<String> = mutableListOf("请解释这段代码", "请帮我优化这段代码", "请为这个函数生成单元测试", "请查找这段代码中的bug", "请为这段代码添加注释")

    override fun getState() = this
    override fun loadState(state: SettingsState) {
        XmlSerializerUtil.copyBean(state, this)
        if (chatModels.isEmpty()) chatModels.add(ChatModelConfig(UUID.randomUUID().toString(), "DeepSeek V3", "openai", "", "https://api.deepseek.com", "deepseek-chat"))
    }
    fun getActiveChatModel() = chatModels.find { it.id == activeChatModelId } ?: chatModels.firstOrNull()
        ?: ChatModelConfig(name = "默认", provider = "openai", baseUrl = "https://api.openai.com", model = "gpt-4o")

    companion object { val instance: SettingsState get() = ApplicationManager.getApplication().getService(SettingsState::class.java) }
}
