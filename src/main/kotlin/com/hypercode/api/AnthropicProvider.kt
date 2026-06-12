package com.hypercode.api

import kotlinx.serialization.json.*
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

/**
 * Anthropic Claude API 提供者
 *
 * 支持：Claude Opus 4, Sonnet 4, Haiku 3.5 等
 * 接口文档：https://docs.anthropic.com/en/api/messages
 */
class AnthropicProvider(
    private val apiKey: String,
    private val baseUrl: String = "https://api.anthropic.com",
    private val model: String = "claude-sonnet-4-20250514"
) : AIProvider {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val mediaType = "application/json; charset=utf-8".toMediaType()

    override suspend fun complete(
        prefix: String, suffix: String, language: String, maxTokens: Int
    ): String {
        val prompt = buildString {
            append("Complete the following $language code. Return ONLY the missing code, no explanations.\n\n")
            if (prefix.isNotBlank()) { append("<PRE>\n${prefix.takeLast(1500)}\n</PRE>\n") }
            if (suffix.isNotBlank()) { append("<SUF>\n${suffix.take(400)}\n</SUF>\n") }
            append("<MID>")
        }

        val body = buildJsonObject {
            put("model", model)
            put("max_tokens", maxTokens.coerceAtMost(150))
            put("temperature", 0.1)
            put("system", "你是一个代码补全助手。只返回补全的代码，不要任何解释、标记或代码块包装。")
            put("messages", buildJsonArray {
                addJsonObject {
                    put("role", "user")
                    put("content", prompt)
                }
            })
        }

        val request = Request.Builder()
            .url(normalizeUrl(baseUrl) + "/v1/messages")
            .header("x-api-key", apiKey)
            .header("anthropic-version", "2023-06-01")
            .post(body.toString().toRequestBody(mediaType))
            .build()

        val response = client.newCall(request).execute()
        val responseBody = response.body?.string() ?: return ""

        if (!response.isSuccessful) {
            throw AIException("Anthropic 补全失败 [${response.code}]: ${responseBody.take(500)}")
        }

        val content = parseContent(responseBody)
        return extractCodeBlock(content)
    }

    override suspend fun chat(
        messages: List<ChatMessage>, systemPrompt: String?
    ): String {
        val body = buildMessagesBody(messages, systemPrompt, model)

        val request = Request.Builder()
            .url(normalizeUrl(baseUrl) + "/v1/messages")
            .header("x-api-key", apiKey)
            .header("anthropic-version", "2023-06-01")
            .post(body.toString().toRequestBody(mediaType))
            .build()

        val response = client.newCall(request).execute()
        val responseBody = response.body?.string() ?: return ""

        if (!response.isSuccessful) {
            throw AIException("Anthropic 请求失败 [${response.code}]: ${responseBody.take(500)}")
        }

        return parseContent(responseBody)
    }

    override suspend fun chatStream(
        messages: List<ChatMessage>, systemPrompt: String?, onToken: (String) -> Unit
    ) {
        val body = buildMessagesBody(messages, systemPrompt, model).let { obj ->
            buildJsonObject {
                obj.forEach { (k, v) -> put(k, v) }
                put("stream", true)
            }
        }

        val request = Request.Builder()
            .url(normalizeUrl(baseUrl) + "/v1/messages")
            .header("x-api-key", apiKey)
            .header("anthropic-version", "2023-06-01")
            .post(body.toString().toRequestBody(mediaType))
            .build()

        val response = client.newCall(request).execute()
        if (!response.isSuccessful) {
            val errorBody = response.body?.string() ?: "Unknown error"
            throw AIException("Anthropic 流式请求失败 [${response.code}]: $errorBody")
        }

        val source = response.body?.source() ?: throw AIException("响应体为空")

        try {
            while (!source.exhausted()) {
                val line = source.readUtf8Line() ?: break
                if (line.isBlank()) continue
                if (!line.startsWith("data: ")) continue

                val data = line.removePrefix("data: ").trim()

                try {
                    val event = json.parseToJsonElement(data).jsonObject
                    val type = event["type"]?.jsonPrimitive?.contentOrNull

                    when (type) {
                        "content_block_delta" -> {
                            val text = event["delta"]
                                ?.jsonObject
                                ?.get("text")?.jsonPrimitive?.contentOrNull
                            if (text != null) onToken(text)
                        }
                        "message_stop" -> break
                        "error" -> {
                            val msg = event["error"]?.jsonObject
                                ?.get("message")?.jsonPrimitive?.contentOrNull
                                ?: "Unknown"
                            throw AIException("Anthropic 流式错误: $msg")
                        }
                    }
                } catch (e: AIException) {
                    throw e
                } catch (_: Exception) {
                    // 跳过解析错误的行
                }
            }
        } finally {
            response.close()
        }
    }

    // ---- 私有辅助 ----

    private fun buildMessagesBody(
        messages: List<ChatMessage>, systemPrompt: String?, model: String
    ): JsonObject = buildJsonObject {
        put("model", model)
        put("max_tokens", 4096)
        put("temperature", 0.7)
        systemPrompt?.let { put("system", it) }
        put("messages", buildJsonArray {
            messages.forEach { msg ->
                addJsonObject {
                    put("role", msg.role)
                    put("content", msg.content)
                }
            }
        })
    }

    private fun parseContent(body: String): String {
        val obj = json.parseToJsonElement(body).jsonObject
        // Anthropic 返回 content 数组，取第一个 text block
        val contentArray = obj["content"]?.jsonArray ?: return ""
        for (block in contentArray) {
            val type = block.jsonObject["type"]?.jsonPrimitive?.contentOrNull
            if (type == "text") {
                return block.jsonObject["text"]?.jsonPrimitive?.content ?: ""
            }
        }
        return ""
    }

    private fun normalizeUrl(url: String): String = url.trimEnd('/')
}
