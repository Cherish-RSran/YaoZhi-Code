package com.hypercode.settings

import com.intellij.util.xmlb.annotations.Tag
import java.util.UUID

/**
 * 对话模型配置 — 用户可添加多个，在对话界面自由切换
 */
class ChatModelConfig {
    @Tag
    var id: String = UUID.randomUUID().toString()

    @Tag
    var name: String = ""           // 显示名称，如 "GPT-4o", "DeepSeek V3"

    @Tag
    var provider: String = "openai" // openai | anthropic

    @Tag
    var apiKey: String = ""         // 留空则使用补全的 key

    @Tag
    var baseUrl: String = ""

    @Tag
    var model: String = ""

    constructor()

    constructor(
        id: String = UUID.randomUUID().toString(),
        name: String,
        provider: String = "openai",
        apiKey: String = "",
        baseUrl: String = "",
        model: String = ""
    ) {
        this.id = id
        this.name = name
        this.provider = provider
        this.apiKey = apiKey
        this.baseUrl = baseUrl
        this.model = model
    }
}
