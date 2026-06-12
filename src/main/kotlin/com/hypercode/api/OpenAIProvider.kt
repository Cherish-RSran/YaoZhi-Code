package com.hypercode.api

import kotlinx.serialization.json.*
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

class OpenAIProvider(
    private val apiKey: String,
    private val baseUrl: String = "https://api.openai.com",
    private val completionModel: String = "gpt-4o",
    private val chatModel: String = "gpt-4o"
) : AIProvider {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val mediaType = "application/json; charset=utf-8".toMediaType()

    // 对话用长超时，补全用短超时
    private val chatClient = OkHttpClient.Builder().connectTimeout(15, TimeUnit.SECONDS).readTimeout(120, TimeUnit.SECONDS).build()
    private val completionClient = OkHttpClient.Builder().connectTimeout(15, TimeUnit.SECONDS).readTimeout(60, TimeUnit.SECONDS).build()

    override suspend fun complete(prefix: String, suffix: String, language: String, maxTokens: Int): String {
        // 精简FIM prompt — 尽量减少token消耗加速响应
        val prompt = buildString {
            append("Complete the following $language code. Return ONLY the missing code, no explanations.\n\n")
            if (prefix.isNotBlank()) { append("<PRE>\n${prefix.takeLast(1500)}\n</PRE>\n") }
            if (suffix.isNotBlank()) { append("<SUF>\n${suffix.take(400)}\n</SUF>\n") }
            append("<MID>")
        }

        val body = buildJsonObject {
            put("model", completionModel)
            put("messages", buildJsonArray { addJsonObject { put("role", "user"); put("content", prompt) } })
            put("max_tokens", maxTokens.coerceAtMost(150))
            put("temperature", 0.0)
            put("stop", buildJsonArray { add(JsonPrimitive("\n\n")); add(JsonPrimitive("```")) })
        }

        val req = Request.Builder().url(normalizeUrl(baseUrl) + "/v1/chat/completions")
            .header("Authorization", "Bearer $apiKey")
            .post(body.toString().toRequestBody(mediaType)).build()

        val resp = completionClient.newCall(req).execute()
        val bodyStr = resp.body?.string() ?: return ""
        if (!resp.isSuccessful) throw AIException("补全API [${resp.code}]: ${bodyStr.take(200)}")
        return extractCodeBlock(parseChatContent(bodyStr))
    }

    override suspend fun chat(messages: List<ChatMessage>, systemPrompt: String?): String {
        val body = buildChatBody(messages, systemPrompt, chatModel, false)
        val req = Request.Builder().url(normalizeUrl(baseUrl) + "/v1/chat/completions")
            .header("Authorization", "Bearer $apiKey").post(body.toString().toRequestBody(mediaType)).build()
        val resp = chatClient.newCall(req).execute()
        val bodyStr = resp.body?.string() ?: return ""
        if (!resp.isSuccessful) throw AIException("API [${resp.code}]: ${bodyStr.take(200)}")
        return parseChatContent(bodyStr)
    }

    override suspend fun chatStream(messages: List<ChatMessage>, systemPrompt: String?, onToken: (String) -> Unit) {
        val body = buildChatBody(messages, systemPrompt, chatModel, true)
        val req = Request.Builder().url(normalizeUrl(baseUrl) + "/v1/chat/completions")
            .header("Authorization", "Bearer $apiKey").post(body.toString().toRequestBody(mediaType)).build()
        val resp = chatClient.newCall(req).execute()
        if (!resp.isSuccessful) { val eb = resp.body?.string() ?: ""; throw AIException("流式API [${resp.code}]: ${eb.take(200)}") }
        val src = resp.body?.source() ?: throw AIException("空响应")
        try {
            while (!src.exhausted()) {
                val line = src.readUtf8Line() ?: break
                if (line.isBlank() || !line.startsWith("data: ")) continue
                val data = line.removePrefix("data: ").trim(); if (data == "[DONE]") break
                try {
                    val delta = json.parseToJsonElement(data).jsonObject["choices"]?.jsonArray?.firstOrNull()?.jsonObject?.get("delta")?.jsonObject
                    delta?.get("content")?.jsonPrimitive?.contentOrNull?.let { onToken(it) }
                } catch (_: Exception) {}
            }
        } finally { resp.close() }
    }

    private fun buildChatBody(msgs: List<ChatMessage>, sys: String?, model: String, stream: Boolean) = buildJsonObject {
        put("model", model); put("max_tokens", 4096); put("temperature", 0.7)
        put("messages", buildJsonArray {
            sys?.let { addJsonObject { put("role", "system"); put("content", it) } }
            msgs.forEach { addJsonObject { put("role", it.role); put("content", it.content) } }
        })
        if (stream) put("stream", true)
    }

    private fun parseChatContent(body: String): String = try {
        json.parseToJsonElement(body).jsonObject["choices"]?.jsonArray?.firstOrNull()?.jsonObject?.get("message")?.jsonObject?.get("content")?.jsonPrimitive?.content ?: ""
    } catch (_: Exception) { "" }

    private fun normalizeUrl(url: String) = url.trimEnd('/')
}

internal fun extractCodeBlock(raw: String): String {
    var t = raw.trim()
    Regex("```[\\w]*\\s*\\n?(.*?)```", setOf(RegexOption.DOT_MATCHES_ALL)).find(t)?.let { t = it.groupValues[1].trim() }
    t = Regex("^```[\\w]*\\s*|```$").replace(t, "").trim()
    t = t.trimStart('\n', '\r')
    // 如果补全结果只有一个换行符或空白，返回空
    if (t.isBlank()) return ""
    return t
}
