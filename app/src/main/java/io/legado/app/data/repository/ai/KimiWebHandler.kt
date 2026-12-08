package io.legado.app.data.repository.ai

import com.google.gson.JsonObject
import io.legado.app.domain.gateway.AiStreamEvent
import io.legado.app.domain.model.AiAvailableModel
import io.legado.app.domain.model.AiGenerateRequest
import io.legado.app.domain.model.AiGenerateResponse
import io.legado.app.domain.model.AiMessageRole
import io.legado.app.domain.model.AiProtocol
import io.legado.app.domain.model.AiProviderConfig
import io.legado.app.domain.model.UpstreamAccount
import io.legado.app.help.http.addHeaders
import io.legado.app.help.http.newCallResponse
import io.legado.app.help.http.okHttpClient
import io.legado.app.utils.CookieJsonParser
import io.legado.app.utils.GSON
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody

/**
 * Protocol handler for Moonshot Kimi AI Web (kimi.moonshot.cn).
 * Supports 200k context windows for massive story dossiers, SSE streaming,
 * and multi-account pool rotation.
 */
class KimiWebHandler : AiProtocolHandler {

    override val protocols: Set<String> = setOf(AiProtocol.KIMI_WEB)

    override suspend fun generate(request: AiGenerateRequest): Result<AiGenerateResponse> =
        withContext(Dispatchers.IO) {
            runCatching {
                val fullText = StringBuilder()
                streamInternal(request) { event ->
                    if (event is AiStreamEvent.Content) {
                        fullText.append(event.text)
                    }
                }
                val text = fullText.toString().trim()
                if (text.isBlank()) {
                    throw Exception("Kimi Web returned empty response")
                }
                AiGenerateResponse(text = text, rawBody = text)
            }
        }

    override suspend fun stream(
        request: AiGenerateRequest,
        emitEvent: suspend (AiStreamEvent) -> Unit
    ) {
        streamInternal(request, emitEvent)
    }

    override suspend fun fetchModels(provider: AiProviderConfig): Result<List<AiAvailableModel>> =
        withContext(Dispatchers.IO) {
            runCatching {
                listOf(
                    AiAvailableModel(
                        id = "moonshot-v1-auto",
                        name = "Kimi Auto (Tự động thích ứng ngữ cảnh)",
                        contextWindow = 200_000,
                        maxOutputTokens = 8_192,
                    ),
                    AiAvailableModel(
                        id = "moonshot-v1-200k",
                        name = "Kimi 200k (Ngữ cảnh siêu dài, nạp trọn bộ Story Wiki)",
                        contextWindow = 200_000,
                        maxOutputTokens = 8_192,
                    ),
                    AiAvailableModel(
                        id = "moonshot-v1-128k",
                        name = "Kimi 128k (Cân bằng tốc độ & tài nguyên)",
                        contextWindow = 128_000,
                        maxOutputTokens = 8_192,
                    ),
                    AiAvailableModel(
                        id = "moonshot-v1-32k",
                        name = "Kimi 32k (Phản hồi nhanh)",
                        contextWindow = 32_768,
                        maxOutputTokens = 8_192,
                    )
                )
            }
        }

    private suspend fun streamInternal(
        request: AiGenerateRequest,
        emitEvent: suspend (AiStreamEvent) -> Unit
    ) {
        val pool = AiAccountPoolManager.getPool(AiProtocol.KIMI_WEB)
        val explicitCred = request.model.provider.apiKey.trim()

        if (pool.accounts.isEmpty() && explicitCred.isNotBlank()) {
            AiAccountPoolManager.upsertAccount(
                AiProtocol.KIMI_WEB,
                UpstreamAccount(
                    providerId = AiProtocol.KIMI_WEB,
                    label = "Mặc định",
                    credential = explicitCred,
                )
            )
        }

        val activePool = AiAccountPoolManager.getPool(AiProtocol.KIMI_WEB)
        if (activePool.accounts.isNotEmpty()) {
            AiAccountPoolManager.executeWithFailover(
                providerId = AiProtocol.KIMI_WEB,
                stickyKey = request.model.modelId,
            ) { account ->
                streamWithCredential(account.credential, request, emitEvent)
            }
        } else {
            streamWithCredential(explicitCred, request, emitEvent)
        }
    }

    private suspend fun streamWithCredential(
        credential: String,
        request: AiGenerateRequest,
        emitEvent: suspend (AiStreamEvent) -> Unit
    ) {
        val model = request.model.modelId.ifBlank { "moonshot-v1-auto" }
        val token = resolveToken(credential)

        val systemPrompt = request.messages
            .filter { it.role == AiMessageRole.SYSTEM }
            .joinToString("\n\n") { it.content }
            .takeIf { it.isNotBlank() }

        val messages = mutableListOf<Map<String, String>>()
        if (systemPrompt != null) {
            messages.add(mapOf("role" to "system", "content" to systemPrompt))
        }
        for (msg in request.messages.filter { it.role != AiMessageRole.SYSTEM }) {
            val role = when (msg.role) {
                AiMessageRole.USER -> "user"
                AiMessageRole.ASSISTANT -> "assistant"
                else -> "user"
            }
            messages.add(mapOf("role" to role, "content" to msg.content))
        }

        val url = if (request.model.provider.baseUrl.isNotBlank()) {
            request.model.provider.baseUrl.trimEnd('/') + request.model.provider.chatPath.ifEmpty { "/api/chat" }
        } else {
            "https://kimi.moonshot.cn/api/chat"
        }

        val bodyMap = mapOf(
            "model" to model,
            "messages" to messages,
            "stream" to true,
            "use_search" to false
        )

        val jsonBody = GSON.toJson(bodyMap)
        val requestBody = jsonBody.toRequestBody("application/json;charset=utf-8".toMediaType())

        val headers = mutableMapOf(
            "Content-Type" to "application/json",
            "Accept" to "text/event-stream",
            "Origin" to "https://kimi.moonshot.cn",
            "Referer" to "https://kimi.moonshot.cn/chat",
            "User-Agent" to "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/133.0.0.0 Safari/537.36",
        )

        if (token.isNotBlank()) {
            headers["Authorization"] = "Bearer $token"
        }
        if (credential.contains("=") && (credential.contains("kimi") || credential.contains(";"))) {
            headers["Cookie"] = credential
        }

        val response = okHttpClient.newCallResponse {
            url(url)
            post(requestBody)
            addHeaders(headers)
        }

        if (!response.isSuccessful) {
            val errorBody = runCatching { response.body.string() }.getOrNull().orEmpty()
            if (response.code == 429) {
                val retryAfter = response.header("Retry-After")?.toLongOrNull()?.times(1000L)
                throw AiAccountRateLimitException("Kimi Web Rate Limit (HTTP 429): $errorBody", retryAfter)
            }
            if (response.code == 401 || response.code == 403) {
                throw AiAccountExpiredException("Kimi Web Token hết hạn hoặc không hợp lệ (HTTP ${response.code}): $errorBody")
            }
            throw Exception("Kimi Web HTTP ${response.code}: ${response.message.ifBlank { errorBody }}")
        }

        response.body.byteStream().bufferedReader().useLines { lines ->
            for (line in lines) {
                val trimmed = line.trim()
                if (trimmed.isEmpty() || trimmed.startsWith(":") || trimmed == "data: [DONE]") {
                    continue
                }
                if (trimmed.startsWith("data:")) {
                    val data = trimmed.removePrefix("data:").trim()
                    if (data.isEmpty() || data == "[DONE]") continue

                    val deltaText = parseKimiChunk(data) ?: continue
                    if (deltaText.isNotEmpty()) {
                        emitEvent(AiStreamEvent.Content(deltaText))
                    }
                }
            }
        }
    }

    internal fun parseKimiChunk(jsonStr: String): String? {
        val root = runCatching { GSON.fromJson(jsonStr, JsonObject::class.java) }.getOrNull() ?: return null

        // Standard OpenAI compatible format
        val choices = root.getAsJsonArray("choices")
        if (choices != null && choices.size() > 0) {
            val choice = choices[0].asJsonObject
            val delta = choice.getAsJsonObject("delta")
            if (delta != null && delta.has("content")) {
                return delta.get("content").asString
            }
            val message = choice.getAsJsonObject("message")
            if (message != null && message.has("content")) {
                return message.get("content").asString
            }
        }

        // Kimi native SSE format: { "text": "..." } or { "event": "cmpl", "text": "..." }
        if (root.has("text")) {
            return root.get("text").asString
        }
        if (root.has("content")) {
            return root.get("content").asString
        }

        return null
    }

    private fun resolveToken(credential: String): String {
        val cred = credential.trim()
        val parsed = CookieJsonParser.parse(cred)
        if (parsed != null) {
            val token = parsed.tokensMap["access_token"]
                ?: parsed.tokensMap["token"]
                ?: parsed.token
            if (!token.isNullOrBlank()) return token.trim()
            if (parsed.cookieHeader.isNotBlank()) return parsed.cookieHeader
        }
        if (cred.startsWith("{") && cred.endsWith("}")) {
            val json = runCatching { GSON.fromJson(cred, JsonObject::class.java) }.getOrNull()
            val token = json?.get("token")?.asString
                ?: json?.get("access_token")?.asString
                ?: json?.get("refresh_token")?.asString
            if (!token.isNullOrBlank()) return token
        }
        if (cred.startsWith("Bearer ")) {
            return cred.removePrefix("Bearer ").trim()
        }
        return cred
    }
}
