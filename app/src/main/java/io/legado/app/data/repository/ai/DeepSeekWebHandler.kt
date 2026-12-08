package io.legado.app.data.repository.ai

import com.google.gson.JsonObject
import io.legado.app.constant.AppLog
import io.legado.app.domain.gateway.AiStreamEvent
import io.legado.app.domain.model.AiAvailableModel
import io.legado.app.domain.model.AiGenerateRequest
import io.legado.app.domain.model.AiGenerateResponse
import io.legado.app.domain.model.AiMessageRole
import io.legado.app.domain.model.AiProtocol
import io.legado.app.domain.model.AiProviderConfig
import io.legado.app.domain.model.AiTaskType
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
import java.util.concurrent.ConcurrentHashMap

/**
 * Protocol handler for DeepSeek Web (chat.deepseek.com) & DeepSeek API (api.deepseek.com).
 * Features CoT (<think>) reasoning filtering, reasoning_content streaming,
 * smart sk-... key routing, Proof-of-Work (PoW) DeepSeekHashV1 solver, task-aware session isolation,
 * and multi-account pool failover.
 */
class DeepSeekWebHandler : AiProtocolHandler {

    private val sessionCache = ConcurrentHashMap<String, String>()

    override val protocols: Set<String> = setOf(AiProtocol.DEEPSEEK_WEB)

    override suspend fun generate(request: AiGenerateRequest): Result<AiGenerateResponse> =
        withContext(Dispatchers.IO) {
            runCatching {
                val fullText = StringBuilder()
                val fullReasoning = StringBuilder()
                streamInternal(request) { event ->
                    when (event) {
                        is AiStreamEvent.Content -> fullText.append(event.text)
                        is AiStreamEvent.Reasoning -> fullReasoning.append(event.text)
                        else -> Unit
                    }
                }
                var text = fullText.toString().trim()
                if (text.isBlank() && fullReasoning.isNotBlank()) {
                    text = fullReasoning.toString().trim()
                }
                if (text.isBlank()) {
                    throw Exception("DeepSeek Web không trả về nội dung phản hồi")
                }
                val (cleanText, _) = AiReasoningFilter.stripReasoning(text)
                var finalText = cleanText.ifBlank { text }
                if (request.taskType == AiTaskType.EXTRACT_STORY_MEMORY ||
                    request.taskType == AiTaskType.CLEAN_SELECTION
                ) {
                    finalText = sanitizeJsonResponse(finalText)
                }
                AiGenerateResponse(text = finalText, rawBody = text)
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
                        id = "deepseek-chat",
                        name = "DeepSeek V3 Web (Trò chuyện & Dịch thuật thông minh)",
                        contextWindow = 65_536,
                        maxOutputTokens = 8_192,
                    ),
                    AiAvailableModel(
                        id = "deepseek-reasoner",
                        name = "DeepSeek R1 Web (Tư duy sâu & Bóc tách CoT <think>)",
                        contextWindow = 65_536,
                        maxOutputTokens = 8_192,
                    )
                )
            }
        }

    private suspend fun streamInternal(
        request: AiGenerateRequest,
        emitEvent: suspend (AiStreamEvent) -> Unit
    ) {
        val providerId = request.model.provider.id.ifBlank { AiProtocol.DEEPSEEK_WEB }
        val pool = AiAccountPoolManager.getPool(providerId)
        val protoPool = AiAccountPoolManager.getPool(AiProtocol.DEEPSEEK_WEB)
        val explicitCred = request.model.provider.apiKey.trim()

        if (pool.accounts.isEmpty() && protoPool.accounts.isEmpty() && explicitCred.isNotBlank()) {
            val defaultAcc = UpstreamAccount(
                providerId = providerId,
                label = "Mặc định",
                credential = explicitCred,
                status = io.legado.app.domain.model.AccountStatus.ACTIVE,
            )
            AiAccountPoolManager.upsertAccount(providerId, defaultAcc)
        }

        val activePool = if (pool.accounts.isNotEmpty()) pool else protoPool
        if (activePool.accounts.isNotEmpty()) {
            try {
                AiAccountPoolManager.executeWithFailover(
                    providerId = activePool.providerId,
                    stickyKey = request.model.modelId,
                ) { account ->
                    streamWithCredential(account.credential, request, emitEvent)
                }
            } catch (noAcc: AiNoAvailableAccountException) {
                if (explicitCred.isNotBlank()) {
                    runCatching { AppLog.put("DeepSeekWebHandler [${activePool.providerId}] Failover pool depleted (${noAcc.message}); falling back to explicit apiKey") }
                    streamWithCredential(explicitCred, request, emitEvent)
                } else {
                    throw noAcc
                }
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
        val model = request.model.modelId.ifBlank { "deepseek-chat" }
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

        // Smart endpoint detection: If token is an official sk-... API Key, automatically route to api.deepseek.com
        val effectiveUrl = when {
            token.startsWith("sk-") && (request.model.provider.baseUrl.isBlank() || request.model.provider.baseUrl.contains("chat.deepseek.com")) -> {
                "https://api.deepseek.com/chat/completions"
            }
            request.model.provider.baseUrl.isNotBlank() -> {
                val base = request.model.provider.baseUrl.trimEnd('/')
                val defaultPath = if (base.contains("api.deepseek.com")) "/chat/completions" else "/api/v0/chat/completion"
                val path = request.model.provider.chatPath.ifEmpty { defaultPath }
                base + if (path.startsWith("/")) path else "/$path"
            }
            else -> {
                "https://chat.deepseek.com/api/v0/chat/completion"
            }
        }

        val isWebEndpoint = effectiveUrl.contains("chat.deepseek.com")
        val cookie = if (credential.contains("=") && (credential.contains("ds_") || credential.contains(";") || credential.contains("HWWAF"))) credential else null
        val baseUrl = request.model.provider.baseUrl.ifBlank { "https://chat.deepseek.com" }

        // Each Web AI request requires its own fresh session on DeepSeek Web because:
        // 1) DeepSeek Web requires parent_message_id for multi-turn messages within the same session.
        //    Passing parent_message_id = null to an existing session violates DeepSeek's conversation tree.
        // 2) Legado's buildWebPrompt already embeds the complete conversation history into prompt.
        // 3) Starting a fresh session per prompt with parent_message_id = null guarantees 100% reliability
        //    across all chat turns, retries, edits, and prevents message tree conflicts.
        val sessionScopeKey = "${request.taskType}:${java.util.UUID.randomUUID()}"
        val sessionCacheKey = "$baseUrl:$token:$sessionScopeKey"

        val headers = mutableMapOf(
            "Content-Type" to "application/json",
            "Accept" to "text/event-stream, application/json",
            "User-Agent" to "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/133.0.0.0 Safari/537.36",
        )

        if (token.isNotBlank()) {
            headers["Authorization"] = "Bearer $token"
        }
        if (cookie != null) {
            headers["Cookie"] = cookie
        }

        if (isWebEndpoint) {
            headers["Origin"] = "https://chat.deepseek.com"
            headers["Referer"] = "https://chat.deepseek.com/"
            headers["x-client-platform"] = "web"
            headers["x-app-version"] = "20241129.0"
            val powResponse = acquirePowResponse(baseUrl, token, cookie)
            headers["x-ds-pow-response"] = powResponse
            headers["X-DS-PoW-Response"] = powResponse
        }

        suspend fun createRequestBody(targetSessionId: String? = null): okhttp3.RequestBody {
            val jsonBody = if (isWebEndpoint) {
                val sessId = targetSessionId ?: getOrCreateChatSession(baseUrl, token, cookie, sessionScopeKey)
                val isThinking = model.contains("reasoner", ignoreCase = true) || model.contains("r1", ignoreCase = true)
                val webPrompt = buildWebPrompt(request)
                val webBodyMap = mapOf(
                    "chat_session_id" to sessId,
                    "parent_message_id" to null,
                    "prompt" to webPrompt,
                    "ref_file_ids" to emptyList<String>(),
                    "thinking_enabled" to isThinking,
                    "search_enabled" to false
                )
                GSON.toJson(webBodyMap)
            } else {
                val apiBodyMap = mapOf(
                    "model" to model,
                    "messages" to messages,
                    "stream" to true
                )
                GSON.toJson(apiBodyMap)
            }
            return jsonBody.toRequestBody("application/json;charset=utf-8".toMediaType())
        }

        var currentRequestBody = createRequestBody()
        var response = okHttpClient.newCallResponse {
            url(effectiveUrl)
            post(currentRequestBody)
            addHeaders(headers)
        }

        if (!response.isSuccessful && isWebEndpoint && (response.code == 422 || response.code == 400 || response.code == 404)) {
            val errBody = runCatching { response.body.string() }.getOrNull().orEmpty()
            val isSessionError = errBody.contains("chat_session_id") || errBody.contains("session") || response.code == 404
            val isPowError = errBody.contains("pow") || errBody.contains("challenge") || response.code == 422 || response.code == 400

            if (isSessionError || isPowError) {
                if (isSessionError) {
                    sessionCache.remove(sessionCacheKey)
                }
                if (isPowError) {
                    val freshPow = acquirePowResponse(baseUrl, token, cookie)
                    headers["x-ds-pow-response"] = freshPow
                    headers["X-DS-PoW-Response"] = freshPow
                }
                val freshSessionId = getOrCreateChatSession(baseUrl, token, cookie, sessionScopeKey)
                val retryRequestBody = createRequestBody(freshSessionId)
                response = okHttpClient.newCallResponse {
                    url(effectiveUrl)
                    post(retryRequestBody)
                    addHeaders(headers)
                }
            }
        }

        if (!response.isSuccessful) {
            val errorBody = runCatching { response.body.string() }.getOrNull().orEmpty()
            if (isWebEndpoint) {
                sessionCache.remove(sessionCacheKey)
            }
            if (response.code == 429) {
                val retryAfter = response.header("Retry-After")?.toLongOrNull()?.times(1000L)
                throw AiAccountRateLimitException("DeepSeek Rate Limit (HTTP 429): $errorBody", retryAfter)
            }
            if (response.code == 401 || response.code == 403) {
                throw AiAccountExpiredException("DeepSeek Token/Key hết hạn hoặc không hợp lệ (HTTP ${response.code}): $errorBody")
            }
            throw Exception("DeepSeek HTTP ${response.code}: ${response.message.ifBlank { errorBody }}")
        }

        val contentType = response.header("Content-Type").orEmpty().lowercase()
        // If server returns application/json instead of SSE stream, inspect for business error
        if (contentType.contains("application/json")) {
            val bodyStr = response.body.string()
            val json = runCatching { GSON.fromJson(bodyStr, JsonObject::class.java) }.getOrNull()
            if (json != null) {
                checkDeepSeekJsonError(json)
            }
            throw Exception("DeepSeek Web trả về JSON thay vì SSE stream: $bodyStr")
        }

        val reasoningFilter = AiReasoningFilter()
        var hasEmittedAnyContent = false
        var hasEmittedAnyReasoning = false
        val accumulatedReasoning = StringBuilder()
        var currentEvent: String? = null
        var lastServerErrorMessage: String? = null

        try {
            response.body.byteStream().bufferedReader().useLines { lines ->
                for (line in lines) {
                    val trimmed = line.trim()
                    if (trimmed.isEmpty() || trimmed.startsWith(":") || trimmed == "data: [DONE]") {
                        if (trimmed.isEmpty()) currentEvent = null
                        continue
                    }

                    if (trimmed.startsWith("event:", ignoreCase = true)) {
                        currentEvent = trimmed.substring(6).trim()
                        continue
                    }

                    // If the stream opened with a JSON error payload (e.g. {"code": 40003, ...})
                    if (trimmed.startsWith("{") && (trimmed.contains("\"code\"") || trimmed.contains("\"error\"") || trimmed.contains("\"msg\""))) {
                        val json = runCatching { GSON.fromJson(trimmed, JsonObject::class.java) }.getOrNull()
                        if (json != null) {
                            checkDeepSeekJsonError(json)
                        }
                    }

                    if (trimmed.startsWith("data:")) {
                        val data = trimmed.removePrefix("data:").trim()
                        if (data.isEmpty() || data == "[DONE]") continue
                        if (currentEvent == "title" || currentEvent == "ping" || currentEvent == "heartbeat") continue

                        // Check for error or hint in data payload
                        val jsonElem = runCatching { GSON.fromJson(data, JsonObject::class.java) }.getOrNull()
                        if (jsonElem != null) {
                            checkDeepSeekJsonError(jsonElem)
                            if (currentEvent == "error" || currentEvent == "hint") {
                                val msg = jsonElem.get("msg").stringOrNull()
                                    ?: jsonElem.get("message").stringOrNull()
                                    ?: jsonElem.get("error").stringOrNull()
                                if (!msg.isNullOrBlank()) {
                                    lastServerErrorMessage = msg
                                    throw Exception("DeepSeek stream $currentEvent: $msg")
                                }
                            }
                        }

                        val delta = parseDeepSeekChunk(data) ?: continue

                        // 1. Emit native reasoning_content (DeepSeek R1 / Reasoner)
                        if (!delta.reasoning.isNullOrEmpty()) {
                            hasEmittedAnyReasoning = true
                            accumulatedReasoning.append(delta.reasoning)
                            emitEvent(AiStreamEvent.Reasoning(delta.reasoning))
                        }

                        // 2. Process content through CoT filter (for <think>...</think> tags)
                        if (!delta.content.isNullOrEmpty()) {
                            val filterResult = reasoningFilter.processChunk(delta.content)
                            if (filterResult.reasoningDelta.isNotEmpty()) {
                                hasEmittedAnyReasoning = true
                                accumulatedReasoning.append(filterResult.reasoningDelta)
                                emitEvent(AiStreamEvent.Reasoning(filterResult.reasoningDelta))
                            }
                            if (filterResult.cleanText.isNotEmpty()) {
                                hasEmittedAnyContent = true
                                emitEvent(AiStreamEvent.Content(filterResult.cleanText))
                            }
                        }
                    }
                }
            }

            val flushed = reasoningFilter.flush()
            if (flushed.reasoningDelta.isNotEmpty()) {
                hasEmittedAnyReasoning = true
                accumulatedReasoning.append(flushed.reasoningDelta)
                emitEvent(AiStreamEvent.Reasoning(flushed.reasoningDelta))
            }
            if (flushed.cleanText.isNotEmpty()) {
                hasEmittedAnyContent = true
                emitEvent(AiStreamEvent.Content(flushed.cleanText))
            }

            // Fallback: If AI only produced reasoning and no clean content was emitted,
            // emit accumulated reasoning as content so user receives the answer
            if (!hasEmittedAnyContent && hasEmittedAnyReasoning && accumulatedReasoning.isNotEmpty()) {
                emitEvent(AiStreamEvent.Content(accumulatedReasoning.toString()))
                hasEmittedAnyContent = true
            }

            if (!hasEmittedAnyContent && !hasEmittedAnyReasoning) {
                val detail = lastServerErrorMessage?.let { ": $it" } ?: ". Vui lòng kiểm tra lại Token hoặc kết nối mạng."
                throw Exception("DeepSeek không trả về dữ liệu phản hồi$detail")
            }
        } finally {
            if (isWebEndpoint) {
                sessionCache.remove(sessionCacheKey)
            }
        }
    }

    private fun com.google.gson.JsonElement?.stringOrNull(): String? {
        return if (this != null && !this.isJsonNull && this.isJsonPrimitive) {
            runCatching { asString }.getOrNull()?.takeIf { it != "null" }
        } else null
    }

    private fun com.google.gson.JsonElement?.intOrDefault(default: Int = 0): Int {
        return if (this != null && !this.isJsonNull && this.isJsonPrimitive) {
            runCatching { asInt }.getOrDefault(default)
        } else default
    }

    private fun com.google.gson.JsonElement?.longOrDefault(default: Long = 0L): Long {
        return if (this != null && !this.isJsonNull && this.isJsonPrimitive) {
            runCatching { asLong }.getOrDefault(default)
        } else default
    }

    private fun com.google.gson.JsonObject?.optObj(key: String): JsonObject? {
        val elem = this?.get(key)
        return if (elem != null && !elem.isJsonNull && elem.isJsonObject) elem.asJsonObject else null
    }

    private fun com.google.gson.JsonObject?.optArr(key: String): com.google.gson.JsonArray? {
        val elem = this?.get(key)
        return if (elem != null && !elem.isJsonNull && elem.isJsonArray) elem.asJsonArray else null
    }

    private fun checkDeepSeekJsonError(json: JsonObject) {
        val codeElem = json.get("code")
        if (codeElem != null && !codeElem.isJsonNull && codeElem.isJsonPrimitive) {
            val code = codeElem.intOrDefault(0)
            if (code != 0) {
                val msg = json.get("msg").stringOrNull().orEmpty()
                if (code == 40002 || code == 40003 || code == 40004) {
                    throw AiAccountExpiredException("DeepSeek Token/Key không hợp lệ hoặc đã hết hạn ($msg - Mã lỗi $code). Vui lòng đăng nhập lại.")
                }
                throw Exception("DeepSeek lỗi [$code]: $msg")
            }
        }
        val errorElem = json.get("error")
        if (errorElem != null && !errorElem.isJsonNull) {
            val msg = if (errorElem.isJsonObject) {
                val obj = errorElem.asJsonObject
                obj.get("message").stringOrNull()
                    ?: obj.get("detail").stringOrNull()
                    ?: obj.toString()
            } else if (errorElem.isJsonPrimitive) {
                errorElem.stringOrNull().orEmpty()
            } else {
                errorElem.toString()
            }
            if (msg.isNotBlank()) {
                throw Exception("DeepSeek: $msg")
            }
        }
    }

    internal data class DeepSeekDelta(
        val content: String? = null,
        val reasoning: String? = null,
    )

    internal fun parseDeepSeekChunk(jsonStr: String): DeepSeekDelta? {
        val root = runCatching { GSON.fromJson(jsonStr, JsonObject::class.java) }.getOrNull() ?: return null

        val errorElem = root.get("error")
        if (errorElem != null && !errorElem.isJsonNull) {
            val msg = if (errorElem.isJsonObject) {
                val obj = errorElem.asJsonObject
                obj.get("message").stringOrNull()
                    ?: obj.get("detail").stringOrNull()
                    ?: obj.toString()
            } else if (errorElem.isJsonPrimitive) {
                errorElem.stringOrNull().orEmpty()
            } else {
                errorElem.toString()
            }
            if (msg.isNotBlank()) {
                throw Exception("DeepSeek stream error: $msg")
            }
        }

        val codeElem = root.get("code")
        if (codeElem != null && !codeElem.isJsonNull && codeElem.isJsonPrimitive) {
            val code = codeElem.intOrDefault(0)
            if (code != 0) {
                val msg = root.get("msg").stringOrNull().orEmpty()
                if (code == 40002 || code == 40003 || code == 40004) {
                    throw AiAccountExpiredException("DeepSeek Token không hợp lệ hoặc hết hạn ($msg - Mã lỗi $code)")
                }
                throw Exception("DeepSeek stream error [$code]: $msg")
            }
        }

        // 1. Filter out stream metadata / lifecycle events
        val p = root.get("p").stringOrNull()
        if (p != null) {
            if (p == "response/status" ||
                p == "session/title" ||
                p == "title" ||
                p.startsWith("session/") ||
                p.contains("token_usage") ||
                p.contains("search_results") ||
                p == "response/model"
            ) {
                return null
            }
        }

        val vStr = root.get("v").stringOrNull()
        if (vStr == "FINISHED" || vStr == "WIP") {
            return null
        }

        // 2. Standard OpenAI-compatible format
        val choices = root.getAsJsonArray("choices")
        if (choices != null && choices.size() > 0 && choices[0].isJsonObject) {
            val choice = choices[0].asJsonObject
            val delta = choice.optObj("delta")
            if (delta != null) {
                val content = delta.get("content").stringOrNull()
                val reasoning = delta.get("reasoning_content").stringOrNull()
                if (content != null || reasoning != null) {
                    return DeepSeekDelta(content = content, reasoning = reasoning)
                }
            }
            val message = choice.optObj("message")
            if (message != null) {
                val content = message.get("content").stringOrNull()
                val reasoning = message.get("reasoning_content").stringOrNull()
                if (content != null || reasoning != null) {
                    return DeepSeekDelta(content = content, reasoning = reasoning)
                }
            }
        }

        // 3. DeepSeek Web fragment array (e.g. p="response/fragments", v=[{"type":"RESPONSE","content":"Ch"}])
        val vArr = root.optArr("v")
        if (vArr != null && vArr.size() > 0) {
            val contentSb = StringBuilder()
            val reasoningSb = StringBuilder()
            for (elem in vArr) {
                if (elem.isJsonObject) {
                    val item = elem.asJsonObject
                    val type = item.get("type").stringOrNull().orEmpty().uppercase()
                    val text = item.get("content").stringOrNull()
                        ?: item.get("text").stringOrNull()
                    if (!text.isNullOrEmpty()) {
                        if (type == "THINK" || type == "REASONING") {
                            reasoningSb.append(text)
                        } else {
                            contentSb.append(text)
                        }
                    }
                } else if (elem.isJsonPrimitive) {
                    val text = elem.stringOrNull()
                    if (!text.isNullOrEmpty()) {
                        contentSb.append(text)
                    }
                }
            }
            val c = contentSb.toString().takeIf { it.isNotEmpty() }
            val r = reasoningSb.toString().takeIf { it.isNotEmpty() }
            if (c != null || r != null) {
                return DeepSeekDelta(content = c, reasoning = r)
            }
        }

        // 4. DeepSeek Web fragment object
        val vObj = root.optObj("v")
        if (vObj != null) {
            val type = vObj.get("type").stringOrNull().orEmpty().uppercase()
            val vResp = vObj.optObj("response")
            val vContent = vResp?.get("content").stringOrNull()
                ?: vObj.get("content").stringOrNull()
                ?: vObj.get("text").stringOrNull()
            val vReasoning = vResp?.get("reasoning_content").stringOrNull()
                ?: vObj.get("reasoning_content").stringOrNull()
            if (type == "THINK" || type == "REASONING") {
                val thinkText = vReasoning ?: vContent
                if (thinkText != null) return DeepSeekDelta(reasoning = thinkText)
            } else {
                if (vContent != null || vReasoning != null) {
                    return DeepSeekDelta(content = vContent, reasoning = vReasoning)
                }
            }
        }

        // 5. Explicit path differentiation for thinking vs content
        if (p != null) {
            if (p.endsWith("/thinking_content") || p.endsWith("/thinking") || p.contains("fragments/-1/thinking")) {
                if (vStr != null) return DeepSeekDelta(reasoning = vStr)
            }
            if (p.endsWith("/content") || p.contains("fragments/-1/content") || p.endsWith("/text")) {
                if (vStr != null) return DeepSeekDelta(content = vStr)
            }
        }

        // 6. Direct v primitive fallback
        if (vStr != null) {
            return DeepSeekDelta(content = vStr)
        }

        // 7. Generic root fields
        root.get("content").stringOrNull()?.let { return DeepSeekDelta(content = it) }
        root.get("text").stringOrNull()?.let { return DeepSeekDelta(content = it) }
        root.get("response").stringOrNull()?.let { return DeepSeekDelta(content = it) }
        return null
    }

    internal fun buildWebPrompt(request: AiGenerateRequest): String {
        val systemPrompt = request.messages
            .filter { it.role == AiMessageRole.SYSTEM }
            .joinToString("\n\n") { it.content.trim() }
            .takeIf { it.isNotBlank() }

        val userMessages = request.messages.filter { it.role != AiMessageRole.SYSTEM }
        if (userMessages.isEmpty()) {
            return systemPrompt.orEmpty()
        }

        if (userMessages.size == 1 && userMessages[0].role == AiMessageRole.USER) {
            val userContent = userMessages[0].content.trim()
            return if (systemPrompt != null) "$systemPrompt\n\n$userContent" else userContent
        }

        val sb = StringBuilder()
        if (systemPrompt != null) {
            sb.append("System: ").append(systemPrompt).append("\n\n")
        }
        for (msg in userMessages) {
            val roleName = when (msg.role) {
                AiMessageRole.USER -> "User"
                AiMessageRole.ASSISTANT -> "Assistant"
                else -> "User"
            }
            sb.append(roleName).append(": ").append(msg.content.trim()).append("\n\n")
        }
        return sb.toString().trim()
    }

    internal suspend fun getOrCreateChatSession(
        baseUrl: String,
        token: String,
        cookie: String?,
        sessionScopeKey: String = "default"
    ): String {
        val base = baseUrl.ifBlank { "https://chat.deepseek.com" }.trimEnd('/')
        val cacheKey = "$base:$token:$sessionScopeKey"
        sessionCache[cacheKey]?.let { return it }

        val sessionUrl = "$base/api/v0/chat_session/create"
        val requestBody = "{\"agent\":\"chat\"}".toRequestBody("application/json;charset=utf-8".toMediaType())
        val headers = mutableMapOf(
            "Content-Type" to "application/json",
            "Accept" to "application/json",
            "User-Agent" to "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/133.0.0.0 Safari/537.36",
            "Origin" to "https://chat.deepseek.com",
            "Referer" to "https://chat.deepseek.com/",
            "x-client-platform" to "web",
            "x-app-version" to "20241129.0",
        )
        if (token.isNotBlank()) {
            headers["Authorization"] = "Bearer $token"
        }
        if (!cookie.isNullOrBlank()) {
            headers["Cookie"] = cookie
        }

        val response = okHttpClient.newCallResponse {
            url(sessionUrl)
            post(requestBody)
            addHeaders(headers)
        }
        val bodyStr = response.body.string()
        if (!response.isSuccessful) {
            if (response.code == 401 || response.code == 403) {
                throw AiAccountExpiredException("DeepSeek Token/Session hết hạn (HTTP ${response.code}): $bodyStr")
            }
            throw Exception("DeepSeek tạo phiên chat thất bại (HTTP ${response.code}): $bodyStr")
        }
        val json = runCatching { GSON.fromJson(bodyStr, JsonObject::class.java) }.getOrNull()
            ?: throw Exception("DeepSeek phản hồi tạo session không hợp lệ: $bodyStr")
        checkDeepSeekJsonError(json)
        val dataObj = json.optObj("data")
        val bizData = dataObj?.optObj("biz_data")
        val chatSession = bizData?.optObj("chat_session") ?: dataObj?.optObj("chat_session")
        val sessionId = chatSession?.get("id").stringOrNull()
            ?: chatSession?.get("chat_session_id").stringOrNull()
            ?: bizData?.get("id").stringOrNull()
            ?: bizData?.get("chat_session_id").stringOrNull()
            ?: dataObj?.get("id").stringOrNull()
            ?: dataObj?.get("chat_session_id").stringOrNull()
        if (sessionId.isNullOrBlank()) {
            throw Exception("DeepSeek không trả về chat_session_id: $bodyStr")
        }
        sessionCache[cacheKey] = sessionId
        return sessionId
    }

    internal suspend fun acquirePowResponse(
        baseUrl: String,
        token: String,
        cookie: String?,
    ): String {
        val base = baseUrl.ifBlank { "https://chat.deepseek.com" }.trimEnd('/')
        val challengeUrl = "$base/api/v0/chat/create_pow_challenge"
        val bodyJson = "{\"target_path\":\"/api/v0/chat/completion\"}"
        val requestBody = bodyJson.toRequestBody("application/json;charset=utf-8".toMediaType())
        val headers = mutableMapOf(
            "Content-Type" to "application/json",
            "Accept" to "application/json",
            "User-Agent" to "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/133.0.0.0 Safari/537.36",
            "Origin" to "https://chat.deepseek.com",
            "Referer" to "https://chat.deepseek.com/",
            "x-client-platform" to "web",
            "x-app-version" to "20241129.0",
        )
        if (token.isNotBlank()) {
            headers["Authorization"] = "Bearer $token"
        }
        if (!cookie.isNullOrBlank()) {
            headers["Cookie"] = cookie
        }

        val response = okHttpClient.newCallResponse {
            url(challengeUrl)
            post(requestBody)
            addHeaders(headers)
        }
        val bodyStr = response.body.string()
        if (!response.isSuccessful) {
            if (response.code == 401 || response.code == 403) {
                throw AiAccountExpiredException("DeepSeek Token/Session hết hạn khi lấy PoW challenge (HTTP ${response.code}): $bodyStr")
            }
            throw Exception("DeepSeek tạo PoW challenge thất bại (HTTP ${response.code}): $bodyStr")
        }

        val json = runCatching { GSON.fromJson(bodyStr, JsonObject::class.java) }.getOrNull()
            ?: throw Exception("DeepSeek phản hồi PoW challenge không hợp lệ: $bodyStr")
        checkDeepSeekJsonError(json)

        val dataObj = json.optObj("data")
        val bizData = dataObj?.optObj("biz_data")
        val chalObj = bizData?.optObj("challenge")
            ?: bizData
            ?: dataObj?.optObj("challenge")
            ?: dataObj
            ?: throw Exception("Không tìm thấy cấu trúc challenge trong phản hồi: $bodyStr")

        val algorithm = chalObj.get("algorithm").stringOrNull() ?: "DeepSeekHashV1"
        val challengeHex = chalObj.get("challenge").stringOrNull().orEmpty()
        val salt = chalObj.get("salt").stringOrNull().orEmpty()
        val difficulty = chalObj.get("difficulty").intOrDefault(144000)
        val now = System.currentTimeMillis()
        val rawExpireAt = chalObj.get("expire_at").longOrDefault(now + 300_000L)
        val signature = chalObj.get("signature").stringOrNull().orEmpty()
        val targetPath = chalObj.get("target_path").stringOrNull() ?: "/api/v0/chat/completion"

        if (challengeHex.isBlank() || salt.isBlank()) {
            throw Exception("DeepSeek PoW challenge thiếu challenge hoặc salt: $bodyStr")
        }

        val powChallenge = DeepSeekPowChallenge(
            algorithm = algorithm,
            challenge = challengeHex,
            salt = salt,
            difficulty = difficulty,
            expireAt = rawExpireAt,
            signature = signature,
            targetPath = targetPath,
        )

        return DeepSeekPowSolver.solveAndEncode(powChallenge)
    }

    internal fun sanitizeJsonResponse(rawText: String): String {
        val trimmed = rawText.trim()
        val fenced = if (trimmed.contains("```")) {
            val startIndex = when {
                trimmed.contains("```json", ignoreCase = true) -> {
                    trimmed.indexOf("```json", ignoreCase = true) + 7
                }
                else -> {
                    trimmed.indexOf("```") + 3
                }
            }
            val afterOpen = trimmed.substring(startIndex)
            if (afterOpen.contains("```")) {
                afterOpen.substringBefore("```").trim()
            } else {
                afterOpen.trim()
            }
        } else {
            trimmed
        }

        val firstBrace = fenced.indexOf('{')
        val firstBracket = fenced.indexOf('[')
        if (firstBrace != -1 && (firstBracket == -1 || firstBrace < firstBracket)) {
            val lastBrace = fenced.lastIndexOf('}')
            if (lastBrace > firstBrace) {
                return fenced.substring(firstBrace, lastBrace + 1).trim()
            }
        } else if (firstBracket != -1) {
            val lastBracket = fenced.lastIndexOf(']')
            if (lastBracket > firstBracket) {
                return fenced.substring(firstBracket, lastBracket + 1).trim()
            }
        }
        return fenced
    }

    private fun resolveToken(credential: String): String {
        val cred = credential.trim()
        val parsed = CookieJsonParser.parse(cred)
        if (parsed != null) {
            val userToken = parsed.tokensMap["ds_user_token"]
                ?: parsed.tokensMap["userToken"]
                ?: parsed.tokensMap["token"]
                ?: parsed.tokensMap["auth_token"]
                ?: parsed.tokensMap["d_token"]
                ?: parsed.token
            if (!userToken.isNullOrBlank()) {
                val clean = unwrapTokenString(userToken)
                if (clean.isNotBlank()) return clean
            }
        }

        // Direct cookie regex extraction
        val cookieMatch = Regex("""(?:^|;\s*)(?:ds_user_token|userToken)=([^;]+)""").find(cred)
        if (cookieMatch != null) {
            val rawVal = cookieMatch.groupValues[1].trim()
            val clean = unwrapTokenString(rawVal)
            if (clean.isNotBlank()) return clean
        }

        if (cred.startsWith("{") && cred.endsWith("}")) {
            val clean = extractTokenFromJson(cred)
            if (clean.isNotBlank()) return clean
        }
        if (cred.startsWith("Bearer ", ignoreCase = true)) {
            return unwrapTokenString(cred.substring(7))
        }
        return unwrapTokenString(cred)
    }

    private fun extractTokenFromJson(jsonStr: String): String {
        val json = runCatching { GSON.fromJson(jsonStr, JsonObject::class.java) }.getOrNull() ?: return ""
        val candidate = json.get("value").stringOrNull()
            ?: json.get("token").stringOrNull()
            ?: json.get("userToken").stringOrNull()
            ?: json.get("ds_user_token").stringOrNull()
            ?: json.get("accessToken").stringOrNull()
            ?: json.get("key").stringOrNull()
            ?: json.get("apiKey").stringOrNull()
        if (!candidate.isNullOrBlank()) {
            if (candidate.startsWith("{") && candidate.endsWith("}")) {
                return extractTokenFromJson(candidate)
            }
            return unwrapTokenString(candidate)
        }
        return ""
    }

    private fun unwrapTokenString(raw: String): String {
        var str = raw.trim().removeSurrounding("\"").removeSurrounding("'")
        if (str.startsWith("Bearer ", ignoreCase = true)) {
            str = str.substring(7).trim()
        }
        if (str.contains("ds_user_token=")) {
            str = str.substringAfter("ds_user_token=").substringBefore(";").trim()
        } else if (str.contains("userToken=")) {
            str = str.substringAfter("userToken=").substringBefore(";").trim()
        }
        return str
    }
}
