package com.hypercode.api

/**
 * AI API 调用异常
 */
open class AIException : RuntimeException {
    constructor(message: String) : super(message)
    constructor(message: String, cause: Throwable?) : super(message, cause)
}

/**
 * API Key 未配置异常
 */
class NoApiKeyException : AIException {
    constructor() : super("AI API Key 未配置，请在 设置 → 工具 → HyperCode 中配置")
}
