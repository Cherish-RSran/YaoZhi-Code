package com.hypercode.api

/**
 * AI 模型提供者接口 — 所有模型实现的统一契约
 *
 * 设计原则：
 * - 补全和对话通过同一接口暴露，上层无需关心具体模型
 * - 所有方法都是 suspend 函数，由调用方管理协程上下文
 * - 自定义模型通过 CustomProvider 适配，支持 OpenAI/Anthropic 两种 API 格式
 */
interface AIProvider {

    /**
     * 代码补全（FIM — Fill-in-the-Middle）
     *
     * @param prefix   光标前的代码
     * @param suffix   光标后的代码
     * @param language 编程语言（用于 prompt 优化）
     * @param maxTokens 最大生成 token 数
     * @return 补全文本（空列表表示无有效补全）
     */
    suspend fun complete(
        prefix: String,
        suffix: String,
        language: String,
        maxTokens: Int = 256
    ): String

    /**
     * 聊天对话（非流式）
     *
     * @param messages     对话历史
     * @param systemPrompt  系统提示词（可为 null）
     * @return AI 回复文本
     */
    suspend fun chat(
        messages: List<ChatMessage>,
        systemPrompt: String? = null
    ): String

    /**
     * 聊天对话（流式，SSE）
     *
     * @param messages     对话历史
     * @param systemPrompt  系统提示词
     * @param onToken      每个文本 token 的回调（在主线程调用）
     */
    suspend fun chatStream(
        messages: List<ChatMessage>,
        systemPrompt: String? = null,
        onToken: (String) -> Unit
    )
}

/**
 * 聊天消息
 */
data class ChatMessage(
    val role: String,    // "user" | "assistant"
    val content: String
)
