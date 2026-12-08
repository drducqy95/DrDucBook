package io.legado.app.data.repository.ai

import android.webkit.CookieManager
import android.webkit.WebSettings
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
import io.legado.app.utils.GSON
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import splitties.init.appCtx
import java.util.UUID

/**
 * Protocol handler for Alibaba Tongyi Qianwen Web (Qwen Web).
 * Implements cumulative-to-delta stream conversion and multi-account pool failover.
 */
class QwenWebHandler : AiProtocolHandler {

    companion object {
        @Volatile
        var lastPunishUrl: String? = null

        fun resolveUserAgent(): String {
            return runCatching {
                WebSettings.getDefaultUserAgent(appCtx)
                    .replace("; wv", "")
                    .replace("Version/4.0 ", "")
            }.getOrNull() ?: "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/133.0.0.0 Mobile Safari/537.36"
        }

        fun resolveHeaders(
            baseUrl: String,
            chatId: String? = null,
            token: String = "",
            cookie: String = "",
            accept: String = "text/event-stream"
        ): MutableMap<String, String> {
            val ua = resolveUserAgent()
            val headers = mutableMapOf(
                "Content-Type" to "application/json",
                "Accept" to accept,
                "source" to "web",
                "Version" to "0.3.20",
                "timezone" to "Asia/Shanghai",
                "x-request-origin" to baseUrl,
                "x-request-id" to UUID.randomUUID().toString(),
                "Origin" to baseUrl,
                "Referer" to if (chatId != null) "$baseUrl/c/$chatId" else "$baseUrl/",
                "User-Agent" to ua,
                "sec-ch-ua" to "\"Chromium\";v=\"133\", \"Not(A:Brand\";v=\"99\", \"Google Chrome\";v=\"133\"",
                "sec-ch-ua-mobile" to "?1",
                "sec-ch-ua-platform" to "\"Android\"",
                "sec-fetch-dest" to "empty",
                "sec-fetch-mode" to "cors",
                "sec-fetch-site" to "same-origin"
            )
            if (token.isNotBlank()) {
                headers["Authorization"] = "Bearer $token"
            }
            if (cookie.isNotBlank()) {
                headers["Cookie"] = cookie
            }
            return headers
        }

        fun deduplicateCookies(raw: String): Map<String, String> {
            if (raw.isBlank()) return emptyMap()
            val map = linkedMapOf<String, String>()
            raw.split(';').forEach { part ->
                val trimmed = part.trim()
                if (trimmed.isNotEmpty()) {
                    val eqIdx = trimmed.indexOf('=')
                    if (eqIdx > 0) {
                        val key = trimmed.substring(0, eqIdx).trim()
                        val value = trimmed.substring(eqIdx + 1).trim()
                        if (key.isNotEmpty() && !key.startsWith("ssxmod_itna", ignoreCase = true)) {
                            map[key] = value
                        }
                    }
                }
            }
            return map
        }

        fun parseToken(credential: String): String {
            val cred = credential.trim()
            if (cred.startsWith("{") && cred.endsWith("}")) {
                val json = runCatching { GSON.fromJson(cred, JsonObject::class.java) }.getOrNull()
                val token = json?.get("token")?.asString
                    ?: json?.get("value")?.asString
                    ?: json?.get("accessToken")?.asString
                    ?: json?.get("userToken")?.asString
                    ?: json?.get("apiKey")?.asString
                if (!token.isNullOrBlank()) return token.trim()
            }
            if (cred.startsWith("Bearer ", ignoreCase = true)) {
                return cred.substring(7).trim()
            }
            if (cred.startsWith("sk-")) {
                return cred
            }
            val match = Regex("""(?:^|;\s*)token=([^;]+)""").find(cred)
            if (match != null) {
                return match.groupValues[1].trim()
            }
            return cred
        }

        fun parseCookie(credential: String): String {
            val cred = credential.trim()
            val explicitCookie = if (cred.startsWith("{") && cred.endsWith("}")) {
                val json = runCatching { GSON.fromJson(cred, JsonObject::class.java) }.getOrNull()
                json?.get("cookie")?.asString.orEmpty()
            } else if (cred.contains("=") || cred.contains(";")) {
                cred
            } else ""

            val cmCookies = runCatching {
                val cm = CookieManager.getInstance()
                listOfNotNull(
                    cm.getCookie("https://chat.qwen.ai"),
                    cm.getCookie("https://auth.qwen.ai"),
                    cm.getCookie("https://qwen.ai")
                ).filter { it.isNotBlank() }.joinToString("; ")
            }.getOrNull().orEmpty()

            val combined = buildString {
                if (explicitCookie.isNotBlank()) append(explicitCookie)
                if (cmCookies.isNotBlank()) {
                    if (isNotEmpty()) append("; ")
                    append(cmCookies)
                }
            }

            val map = deduplicateCookies(combined)
            return map.entries.joinToString("; ") { "${it.key}=${it.value}" }
        }

        fun buildCookieHeader(cookie: String, token: String): String {
            val map = deduplicateCookies(cookie).toMutableMap()
            if (token.isNotBlank()) {
                map["token"] = token
            }
            // Only generate synthetic ssxmod cookies if neither tfstk nor isg exists (i.e. headless without browser session)
            val hasBrowserCookies = map.containsKey("tfstk") || map.containsKey("isg") || map.containsKey("cna")
            if (!hasBrowserCookies && !map.containsKey("ssxmod_itna")) {
                val ssx = QwenSsxmodGenerator.generate()
                map["ssxmod_itna"] = ssx.ssxmodItna
                map["ssxmod_itna2"] = ssx.ssxmodItna2
            }
            return map.entries.joinToString("; ") { "${it.key}=${it.value}" }
        }

        fun extractPunishUrl(body: String): String? {
            if (body.isBlank()) return null
            val json = runCatching { GSON.fromJson(body, JsonObject::class.java) }.getOrNull()
            if (json != null) {
                val dataObj = json.getAsJsonObject("data")
                val url = dataObj?.get("url")?.asString
                if (!url.isNullOrBlank() && url.contains("punish")) {
                    return url
                }
            }
            val match = Regex("""https?://[^\s"'<>]+_____tmd_____/punish[^\s"'<>]*""").find(body)
                ?: Regex("""https?://[^\s"'<>]+punish\?x5secdata=[^\s"'<>]*""").find(body)
                ?: Regex("""/[^\s"'<>]*_____tmd_____/punish[^\s"'<>]*""").find(body)
            if (match != null) {
                val found = match.value
                return if (found.startsWith("http")) found else "https://chat.qwen.ai$found"
            }
            return null
        }

        fun isWafChallenge(text: String): Boolean {
            if (text.isBlank()) return false
            val indicators = listOf(
                "aliyun_waf_",
                "CF_APP_WAF",
                "AliyunCaptcha",
                "FAIL_SYS_USER_VALIDATE",
                "_waf_is_mobile",
                "RGV587",
                "captcha-element",
                "<title>Verification</title>",
                "Please complete the operation to verify",
                "x-baxia-punish"
            )
            return indicators.any { text.contains(it, ignoreCase = true) }
        }

        suspend fun obtainFreshPunishUrl(credential: String? = null): String? = withContext(Dispatchers.IO) {
            runCatching {
                val targetCred = credential?.takeIf { it.isNotBlank() }
                    ?: AiAccountPoolManager.getPool(AiProtocol.QWEN_WEB).accounts.lastOrNull()?.credential
                    ?: ""
                val token = parseToken(targetCred)
                val rawCookie = parseCookie(targetCred)
                val cookieHeader = buildCookieHeader(rawCookie, token)
                val chatId = UUID.randomUUID().toString()
                val url = "https://chat.qwen.ai/api/v2/chat/completions?chat_id=$chatId"
                val payload = mapOf(
                    "stream" to true,
                    "chat_id" to chatId,
                    "chatId" to chatId,
                    "model" to "qwen3.7-plus",
                    "parent_id" to null,
                    "parentId" to null,
                    "messages" to listOf(
                        mapOf(
                            "role" to "user",
                            "content" to "hi",
                            "chat_type" to "t2t",
                            "parent_id" to null,
                            "parentId" to null,
                            "feature_config" to mapOf("thinking_enabled" to false)
                        )
                    )
                )
                val jsonBody = GSON.toJson(payload)
                val requestBody = jsonBody.toRequestBody("application/json;charset=utf-8".toMediaType())

                val headers = resolveHeaders(
                    baseUrl = "https://chat.qwen.ai",
                    chatId = chatId,
                    token = token,
                    cookie = cookieHeader
                )

                val res = okHttpClient.newCallResponse {
                    url(url)
                    post(requestBody)
                    addHeaders(headers)
                }
                val bodyStr = runCatching { res.body.string() }.getOrNull().orEmpty()
                extractPunishUrl(bodyStr)?.also {
                    lastPunishUrl = it
                }
            }.getOrNull()
        }
    }

    override val protocols: Set<String> = setOf(AiProtocol.QWEN_WEB)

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
                    throw Exception("Qwen Web returned empty response")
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
                        id = "qwen3.7-plus",
                        name = "Qwen 3.7 Plus (Mặc định Web · Cân bằng tốc độ & chất lượng)",
                        contextWindow = 131_072,
                        maxOutputTokens = 8_192,
                    ),
                    AiAvailableModel(
                        id = "qwen3.8-max",
                        name = "Qwen 3.8 Max (VIP Web · Đỉnh cao dịch thuật & suy luận)",
                        contextWindow = 32_768,
                        maxOutputTokens = 8_192,
                    ),
                    AiAvailableModel(
                        id = "qwen3.8-omni-flash",
                        name = "Qwen 3.8 Omni Flash (Phản hồi siêu tốc)",
                        contextWindow = 131_072,
                        maxOutputTokens = 8_192,
                    ),
                    AiAvailableModel(
                        id = "qwen-max",
                        name = "Qwen Max (Tự động map -> Qwen 3.7 Plus)",
                        contextWindow = 32_768,
                        maxOutputTokens = 8_192,
                    ),
                    AiAvailableModel(
                        id = "qwen-plus",
                        name = "Qwen Plus (Tự động map -> Qwen 3.7 Plus)",
                        contextWindow = 131_072,
                        maxOutputTokens = 8_192,
                    ),
                    AiAvailableModel(
                        id = "qwen-turbo",
                        name = "Qwen Turbo (Tự động map -> Qwen 3.7 Plus)",
                        contextWindow = 131_072,
                        maxOutputTokens = 8_192,
                    )
                )
            }
        }

    internal fun normalizeModel(model: String): String {
        val trimmed = model.trim()
        return when (trimmed.lowercase()) {
            "qwen-max", "qwen_max", "max" -> "qwen3.7-plus"
            "qwen-plus", "qwen_plus", "plus", "qwen-turbo", "qwen_turbo", "turbo", "qwen-2.5-72b" -> "qwen3.7-plus"
            "qwen-omni", "qwen-flash" -> "qwen3.8-omni-flash"
            "" -> "qwen3.7-plus"
            else -> trimmed
        }
    }

    private suspend fun streamInternal(
        request: AiGenerateRequest,
        emitEvent: suspend (AiStreamEvent) -> Unit
    ) {
        val pool = AiAccountPoolManager.getPool(AiProtocol.QWEN_WEB)
        val explicitCred = request.model.provider.apiKey.trim()

        if (pool.accounts.isEmpty() && explicitCred.isNotBlank()) {
            AiAccountPoolManager.upsertAccount(
                AiProtocol.QWEN_WEB,
                UpstreamAccount(
                    providerId = AiProtocol.QWEN_WEB,
                    label = "Mặc định",
                    credential = explicitCred,
                )
            )
        }

        val activePool = AiAccountPoolManager.getPool(AiProtocol.QWEN_WEB)
        if (activePool.accounts.isNotEmpty()) {
            AiAccountPoolManager.executeWithFailover(
                providerId = AiProtocol.QWEN_WEB,
                stickyKey = request.model.modelId,
            ) { account ->
                streamWithAccount(account, request, emitEvent)
            }
        } else {
            val fallbackAccount = UpstreamAccount(
                providerId = AiProtocol.QWEN_WEB,
                label = "Mặc định",
                credential = explicitCred,
            )
            streamWithAccount(fallbackAccount, request, emitEvent)
        }
    }

    private suspend fun streamWithAccount(
        account: UpstreamAccount,
        request: AiGenerateRequest,
        emitEvent: suspend (AiStreamEvent) -> Unit
    ) {
        val prompt = buildPrompt(request)
        val model = request.model.modelId.ifBlank { "qwen-max" }
        val rawBaseUrl = request.model.provider.baseUrl.trim().trimEnd('/')

        val isTongyiLegacy = rawBaseUrl.contains("tongyi.aliyun.com")
        if (isTongyiLegacy) {
            streamTongyiLegacy(account.credential, request, prompt, model, rawBaseUrl, emitEvent)
            return
        }

        // Modern chat.qwen.ai (Qwen2API standard)
        if (account.credential.contains("tongyi.aliyun.com") && !account.credential.contains("chat.qwen.ai") && parseToken(account.credential).isBlank()) {
            throw AiAccountExpiredException("Tài khoản chứa cookie tongyi.aliyun.com cũ, vui lòng đăng nhập lại chat.qwen.ai")
        }

        val baseUrl = if (rawBaseUrl.isNotBlank()) rawBaseUrl else "https://chat.qwen.ai"
        val normalizedModel = normalizeModel(model)
        var currentToken = parseToken(account.credential)
        var currentCookie = parseCookie(account.credential)

        // 1. Proactive JWT expiry check & auto-refresh
        if (isJwtExpiringSoon(currentToken)) {
            val refreshed = refreshAccessToken(account.credential)
            if (refreshed != null) {
                currentToken = refreshed.accessToken
                val updatedCred = updateCredentialWithNewToken(
                    account.credential,
                    refreshed.accessToken,
                    refreshed.refreshToken
                )
                val updatedAccount = account.copy(credential = updatedCred)
                AiAccountPoolManager.upsertAccount(AiProtocol.QWEN_WEB, updatedAccount)
                currentCookie = parseCookie(updatedCred)
            }
        }

        val cookieHeader = buildCookieHeader(currentCookie, currentToken)

        val chatId = getOrCreateChatSession(baseUrl, normalizedModel, currentToken, cookieHeader)
            ?: UUID.randomUUID().toString()

        val completionsUrl = "$baseUrl/api/v2/chat/completions?chat_id=$chatId"
        val bodyMap = mapOf(
            "stream" to true,
            "chat_id" to chatId,
            "chatId" to chatId,
            "model" to normalizedModel,
            "parent_id" to null,
            "parentId" to null,
            "messages" to listOf(
                mapOf(
                    "role" to "user",
                    "content" to prompt,
                    "chat_type" to "t2t",
                    "parent_id" to null,
                    "parentId" to null,
                    "feature_config" to mapOf(
                        "thinking_enabled" to false
                    )
                )
            )
        )
        val jsonBody = GSON.toJson(bodyMap)
        val requestBody = jsonBody.toRequestBody("application/json;charset=utf-8".toMediaType())

        val headers = resolveHeaders(
            baseUrl = baseUrl,
            chatId = chatId,
            token = currentToken,
            cookie = cookieHeader
        )

        val response = okHttpClient.newCallResponse {
            url(completionsUrl)
            post(requestBody)
            addHeaders(headers)
        }

        val contentType = response.header("Content-Type").orEmpty().lowercase()
        val isBxPunish = response.header("bxpunish") == "1" || response.header("x-baxia-punish") != null

        // WAF challenge detection on header or non-SSE payload
        if (isBxPunish || contentType.contains("application/json") || contentType.contains("text/html") || !response.isSuccessful) {
            val bodyStr = runCatching { response.body.string() }.getOrNull().orEmpty()
            if (isBxPunish || isWafChallenge(bodyStr)) {
                val punishUrl = extractPunishUrl(bodyStr)
                if (punishUrl != null) {
                    lastPunishUrl = punishUrl
                }
                throw AiAccountExpiredException(
                    "Qwen Web bị chặn bởi xác thực chống bot (Alibaba Cloud WAF Captcha). Vui lòng mở AI Router -> Đăng nhập lại Web AI để trượt mảnh ghép Captcha."
                )
            }
            if (contentType.contains("text/html")) {
                throw Exception("Qwen Web trả về trang HTML thay vì dữ liệu SSE: ${bodyStr.take(200)}")
            }
            if (!response.isSuccessful) {
                if (response.code == 429) {
                    val retryAfter = response.header("Retry-After")?.toLongOrNull()?.times(1000L)
                    throw AiAccountRateLimitException("Qwen Web Rate Limit (HTTP 429): $bodyStr", retryAfter)
                }
                if (response.code == 401 || response.code == 403) {
                    // Attempt token refresh for next retry/account
                    val refreshed = refreshAccessToken(account.credential)
                    if (refreshed != null) {
                        val updatedCred = updateCredentialWithNewToken(
                            account.credential,
                            refreshed.accessToken,
                            refreshed.refreshToken
                        )
                        AiAccountPoolManager.upsertAccount(
                            AiProtocol.QWEN_WEB,
                            account.copy(credential = updatedCred)
                        )
                    }
                    throw AiAccountExpiredException("Qwen Web Cookie/Token hết hạn hoặc không hợp lệ (HTTP ${response.code}): $bodyStr")
                }
                throw Exception("Qwen Web HTTP ${response.code}: ${response.message.ifBlank { bodyStr }}")
            }
        }

        var cumulativeText = ""
        var lastEmittedText = ""
        var hasEmittedContent = false

        response.body.byteStream().bufferedReader().useLines { lines ->
            for (line in lines) {
                val trimmed = line.trim()
                if (trimmed.isEmpty() || trimmed.startsWith(":") || trimmed == "data: [DONE]") {
                    continue
                }
                if (trimmed.startsWith("data:")) {
                    val data = trimmed.removePrefix("data:").trim()
                    if (data.isEmpty() || data == "[DONE]") continue

                    val parsedChunk = parseQwenStreamData(data) ?: continue
                    if (parsedChunk.isFunctionCall) {
                        // Drop web search function call results from Qwen
                        continue
                    }
                    if (!parsedChunk.reasoning.isNullOrEmpty()) {
                        emitEvent(AiStreamEvent.Reasoning(parsedChunk.reasoning))
                    }
                    if (parsedChunk.isDelta) {
                        if (parsedChunk.text.isNotEmpty()) {
                            emitEvent(AiStreamEvent.Content(parsedChunk.text))
                            cumulativeText += parsedChunk.text
                            lastEmittedText = cumulativeText
                            hasEmittedContent = true
                        }
                    } else {
                        // Cumulative output mode
                        val currentText = parsedChunk.text
                        if (currentText.startsWith(lastEmittedText)) {
                            val delta = currentText.substring(lastEmittedText.length)
                            if (delta.isNotEmpty()) {
                                emitEvent(AiStreamEvent.Content(delta))
                                lastEmittedText = currentText
                                hasEmittedContent = true
                            }
                        } else if (currentText.length > lastEmittedText.length) {
                            val delta = currentText.substring(lastEmittedText.length)
                            emitEvent(AiStreamEvent.Content(delta))
                            lastEmittedText = currentText
                            hasEmittedContent = true
                        } else if (currentText != lastEmittedText && currentText.isNotEmpty()) {
                            emitEvent(AiStreamEvent.Content(currentText))
                            lastEmittedText = currentText
                            hasEmittedContent = true
                        }
                        cumulativeText = currentText
                    }
                } else if (isWafChallenge(trimmed)) {
                    val punishUrl = extractPunishUrl(trimmed)
                    if (punishUrl != null) {
                        lastPunishUrl = punishUrl
                    }
                    throw AiAccountExpiredException(
                        "Qwen Web bị chặn bởi xác thực chống bot (Alibaba Cloud WAF Captcha). Vui lòng mở AI Router -> Đăng nhập lại Web AI để trượt mảnh ghép Captcha."
                    )
                }
            }
        }

        if (!hasEmittedContent) {
            throw Exception("Qwen Web không trả về nội dung (phiên làm việc kết thúc mà không có dữ liệu stream). Có thể token đã hết hạn hoặc phiên hội thoại bị hủy.")
        }
    }

    private suspend fun streamTongyiLegacy(
        credential: String,
        request: AiGenerateRequest,
        prompt: String,
        model: String,
        rawBaseUrl: String,
        emitEvent: suspend (AiStreamEvent) -> Unit
    ) {
        val parsedCookie = parseCookie(credential)
        val xsrfToken = extractXsrfToken(parsedCookie, credential)

        val url = rawBaseUrl.trimEnd('/') + request.model.provider.chatPath.ifEmpty { "/backend/api/v1/chat/conversation" }

        val bodyMap = mapOf(
            "model" to model,
            "action" to "next",
            "mode" to "chat",
            "user_action" to "chat",
            "requestId" to UUID.randomUUID().toString(),
            "contents" to listOf(
                mapOf(
                    "contentType" to "text",
                    "content" to prompt,
                    "role" to "user"
                )
            ),
            "parameters" to mapOf(
                "incrementalOutput" to true
            )
        )

        val jsonBody = GSON.toJson(bodyMap)
        val requestBody = jsonBody.toRequestBody("application/json;charset=utf-8".toMediaType())

        val headers = mutableMapOf(
            "Content-Type" to "application/json",
            "Accept" to "text/event-stream",
            "Origin" to "https://tongyi.aliyun.com",
            "Referer" to "https://tongyi.aliyun.com/chat",
            "User-Agent" to "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/133.0.0.0 Safari/537.36",
            "x-platform" to "pc_tongyi",
        )

        if (parsedCookie.isNotBlank()) {
            headers["Cookie"] = parsedCookie
        }
        if (xsrfToken.isNotBlank()) {
            headers["x-xsrf-token"] = xsrfToken
        }
        if (credential.startsWith("sk-") || credential.startsWith("Bearer ")) {
            val token = credential.removePrefix("Bearer ").trim()
            headers["Authorization"] = "Bearer $token"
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
                throw AiAccountRateLimitException("Qwen Web Rate Limit (HTTP 429): $errorBody", retryAfter)
            }
            if (response.code == 401 || response.code == 403) {
                throw AiAccountExpiredException("Qwen Web Cookie/Token hết hạn hoặc không hợp lệ (HTTP ${response.code}): $errorBody")
            }
            throw Exception("Qwen Web HTTP ${response.code}: ${response.message.ifBlank { errorBody }}")
        }

        var cumulativeText = ""
        var lastEmittedText = ""

        response.body.byteStream().bufferedReader().useLines { lines ->
            for (line in lines) {
                val trimmed = line.trim()
                if (trimmed.isEmpty() || trimmed.startsWith(":") || trimmed == "data: [DONE]") {
                    continue
                }
                if (trimmed.startsWith("data:")) {
                    val data = trimmed.removePrefix("data:").trim()
                    if (data.isEmpty() || data == "[DONE]") continue

                    val parsedChunk = parseQwenStreamData(data) ?: continue
                    if (parsedChunk.isDelta) {
                        if (parsedChunk.text.isNotEmpty()) {
                            emitEvent(AiStreamEvent.Content(parsedChunk.text))
                            cumulativeText += parsedChunk.text
                            lastEmittedText = cumulativeText
                        }
                    } else {
                        val currentText = parsedChunk.text
                        if (currentText.startsWith(lastEmittedText)) {
                            val delta = currentText.substring(lastEmittedText.length)
                            if (delta.isNotEmpty()) {
                                emitEvent(AiStreamEvent.Content(delta))
                                lastEmittedText = currentText
                            }
                        } else if (currentText.length > lastEmittedText.length) {
                            val delta = currentText.substring(lastEmittedText.length)
                            emitEvent(AiStreamEvent.Content(delta))
                            lastEmittedText = currentText
                        } else if (currentText != lastEmittedText && currentText.isNotEmpty()) {
                            emitEvent(AiStreamEvent.Content(currentText))
                            lastEmittedText = currentText
                        }
                        cumulativeText = currentText
                    }
                }
            }
        }
    }

    internal suspend fun getOrCreateChatSession(
        baseUrl: String,
        model: String,
        token: String,
        cookie: String
    ): String? = withContext(Dispatchers.IO) {
        runCatching {
            val newChatUrl = "$baseUrl/api/v2/chats/new"
            val body = mapOf(
                "chatId" to "",
                "models" to listOf(model),
                "project_id" to "",
                "timestamp" to System.currentTimeMillis(),
                "chat_type" to "t2t",
                "chat_mode" to "normal"
            )
            val jsonBody = GSON.toJson(body)
            val reqBody = jsonBody.toRequestBody("application/json;charset=utf-8".toMediaType())
            val headers = resolveHeaders(
                baseUrl = baseUrl,
                token = token,
                cookie = if (cookie.isNotBlank() && cookie.contains("token=")) cookie else if (token.isNotBlank()) "token=$token" else cookie,
                accept = "application/json"
            )
            val res = okHttpClient.newCallResponse {
                url(newChatUrl)
                post(reqBody)
                addHeaders(headers)
            }
            val bodyStr = res.body.string()
            val isBxPunish = res.header("bxpunish") == "1" || res.header("x-baxia-punish") != null
            if (res.isSuccessful && !isWafChallenge(bodyStr) && !isBxPunish) {
                val json = runCatching { GSON.fromJson(bodyStr, JsonObject::class.java) }.getOrNull()
                val dataObj = json?.getAsJsonObject("data")
                val innerData = dataObj?.getAsJsonObject("data")
                innerData?.get("id")?.asString
                    ?: dataObj?.get("id")?.asString
                    ?: json?.get("id")?.asString
            } else {
                if (isWafChallenge(bodyStr) || isBxPunish) {
                    val punishUrl = extractPunishUrl(bodyStr)
                    if (punishUrl != null) {
                        lastPunishUrl = punishUrl
                    }
                }
                null
            }
        }.getOrNull()
    }

    internal data class ParsedStreamChunk(
        val text: String = "",
        val reasoning: String? = null,
        val isDelta: Boolean = false,
        val isFunctionCall: Boolean = false,
    )

    internal fun parseQwenStreamData(jsonStr: String): ParsedStreamChunk? {
        val root = runCatching { GSON.fromJson(jsonStr, JsonObject::class.java) }.getOrNull() ?: return null

        // Format 1: OpenAI compatible delta
        val choices = root.getAsJsonArray("choices")
        if (choices != null && choices.size() > 0) {
            val choice = choices[0].asJsonObject
            val delta = choice.getAsJsonObject("delta")
            if (delta != null) {
                val role = delta.get("role")?.asString
                if (role == "function") {
                    return ParsedStreamChunk(isFunctionCall = true)
                }
                val content = delta.get("content")?.takeIf { !it.isJsonNull }?.asString
                val reasoning = delta.get("reasoning_content")?.takeIf { !it.isJsonNull }?.asString
                if (content != null || reasoning != null) {
                    return ParsedStreamChunk(
                        text = content.orEmpty(),
                        reasoning = reasoning,
                        isDelta = true
                    )
                }
            }
            val message = choice.getAsJsonObject("message")
            if (message != null) {
                val role = message.get("role")?.asString
                if (role == "function") {
                    return ParsedStreamChunk(isFunctionCall = true)
                }
                val content = message.get("content")?.takeIf { !it.isJsonNull }?.asString
                val reasoning = message.get("reasoning_content")?.takeIf { !it.isJsonNull }?.asString
                if (content != null || reasoning != null) {
                    return ParsedStreamChunk(
                        text = content.orEmpty(),
                        reasoning = reasoning,
                        isDelta = false
                    )
                }
            }
        }

        // Format 2: Tongyi native output { "output": { "text": "..." } } (Cumulative)
        val output = root.getAsJsonObject("output")
        if (output != null) {
            if (output.has("text")) {
                return ParsedStreamChunk(text = output.get("text").asString, isDelta = false)
            }
            if (output.has("content")) {
                return ParsedStreamChunk(text = output.get("content").asString, isDelta = false)
            }
        }

        // Format 3: Tongyi payload wrapper { "payload": { "output": { "text": "..." } } }
        val payload = root.getAsJsonObject("payload")
        if (payload != null) {
            val pOutput = payload.getAsJsonObject("output")
            if (pOutput != null && pOutput.has("text")) {
                return ParsedStreamChunk(text = pOutput.get("text").asString, isDelta = false)
            }
        }

        // Format 4: Direct text or content
        if (root.has("content")) {
            return ParsedStreamChunk(text = root.get("content").asString, isDelta = true)
        }
        if (root.has("text")) {
            return ParsedStreamChunk(text = root.get("text").asString, isDelta = false)
        }

        return null
    }



    private fun extractXsrfToken(cookie: String, credential: String): String {
        if (credential.startsWith("{") && credential.endsWith("}")) {
            val json = runCatching { GSON.fromJson(credential, JsonObject::class.java) }.getOrNull()
            val token = json?.get("xsrfToken")?.asString ?: json?.get("x-xsrf-token")?.asString
            if (!token.isNullOrBlank()) return token
        }
        val match = Regex("""(?:_csrf_token|XSRF-TOKEN)=([^;]+)""").find(cookie)
        return match?.groupValues?.get(1).orEmpty()
    }

    private fun buildPrompt(request: AiGenerateRequest): String {
        val parts = mutableListOf<String>()
        val systemPrompt = request.messages
            .filter { it.role == AiMessageRole.SYSTEM }
            .joinToString("\n\n") { it.content }
            .takeIf { it.isNotBlank() }

        if (systemPrompt != null) {
            parts.add("[Hệ thống]:\n$systemPrompt")
        }
        for (msg in request.messages.filter { it.role != AiMessageRole.SYSTEM }) {
            val rolePrefix = when (msg.role) {
                AiMessageRole.USER -> "[Người dùng]:"
                AiMessageRole.ASSISTANT -> "[Trợ lý]:"
                else -> "[Người dùng]:"
            }
            parts.add("$rolePrefix\n${msg.content}")
        }
        return parts.joinToString("\n\n")
    }

    internal data class QwenRefreshResult(
        val accessToken: String,
        val refreshToken: String? = null
    )

    internal suspend fun refreshAccessToken(credential: String): QwenRefreshResult? = withContext(Dispatchers.IO) {
        runCatching {
            val cookie = parseCookie(credential)
            val headers = resolveHeaders(
                baseUrl = "https://chat.qwen.ai",
                cookie = cookie,
                accept = "application/json"
            ).apply {
                this["sec-fetch-site"] = "same-site"
            }
            val res = okHttpClient.newCallResponse {
                url("https://auth.qwen.ai/api/v2/auths/refresh")
                get()
                addHeaders(headers)
            }
            val body = res.body.string()
            if (res.isSuccessful && !isWafChallenge(body)) {
                val json = GSON.fromJson(body, JsonObject::class.java)
                val success = json.get("success")?.asBoolean ?: false
                if (success) {
                    val dataObj = json.getAsJsonObject("data")
                    val newAccessToken = dataObj?.get("access_token")?.asString
                    val newRefreshToken = dataObj?.get("refresh_token")?.asString
                    if (!newAccessToken.isNullOrBlank()) {
                        runCatching {
                            val cm = CookieManager.getInstance()
                            listOf("https://chat.qwen.ai", "https://auth.qwen.ai", "https://qwen.ai").forEach { domain ->
                                cm.setCookie(domain, "token=$newAccessToken; Path=/; Domain=.qwen.ai")
                                if (!newRefreshToken.isNullOrBlank()) {
                                    cm.setCookie(domain, "refresh_token=$newRefreshToken; Path=/; Domain=.qwen.ai")
                                }
                            }
                            cm.flush()
                        }
                        return@runCatching QwenRefreshResult(newAccessToken, newRefreshToken)
                    }
                }
            }
            null
        }.getOrNull()
    }

    internal fun isJwtExpiringSoon(token: String, thresholdSeconds: Long = 60L): Boolean {
        if (token.isBlank()) return true
        val parts = token.split(".")
        if (parts.size < 2) return false
        return try {
            val payloadBytes = decodeBase64UrlSafe(parts[1])
            val jsonStr = String(payloadBytes, Charsets.UTF_8)
            val json = GSON.fromJson(jsonStr, JsonObject::class.java)
            val exp = json.get("exp")?.asLong ?: return false
            val nowSec = System.currentTimeMillis() / 1000L
            nowSec >= (exp - thresholdSeconds)
        } catch (e: Exception) {
            false
        }
    }

    internal fun decodeBase64UrlSafe(input: String): ByteArray {
        val normalized = input.replace('-', '+').replace('_', '/')
        val padded = when (normalized.length % 4) {
            2 -> "$normalized=="
            3 -> "$normalized="
            else -> normalized
        }
        return java.util.Base64.getDecoder().decode(padded)
    }

    internal fun updateCredentialWithNewToken(
        oldCredential: String,
        newToken: String,
        newRefreshToken: String?
    ): String {
        val cred = oldCredential.trim()
        if (cred.startsWith("{") && cred.endsWith("}")) {
            val json = runCatching { GSON.fromJson(cred, JsonObject::class.java) }.getOrNull()
            if (json != null) {
                json.addProperty("token", newToken)
                if (!newRefreshToken.isNullOrBlank()) {
                    val oldCookie = json.get("cookie")?.asString.orEmpty()
                    val updatedCookie = if (oldCookie.contains("refresh_token=")) {
                        oldCookie.replace(Regex("""refresh_token=[^;]+"""), "refresh_token=$newRefreshToken")
                    } else if (oldCookie.isNotBlank()) {
                        "$oldCookie; refresh_token=$newRefreshToken"
                    } else {
                        "refresh_token=$newRefreshToken"
                    }
                    json.addProperty("cookie", updatedCookie)
                }
                return json.toString()
            }
        }
        return newToken
    }


}
