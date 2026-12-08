package io.legado.app.utils

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser

data class ParsedCookieResult(
    val cookieHeader: String,
    val token: String? = null,
    val snlm0e: String? = null,
    val buildLabel: String? = null,
    val authUser: String? = null,
    val count: Int = 0,
    val tokensMap: Map<String, String> = emptyMap(),
)

object CookieJsonParser {

    private val JWT_REGEX = Regex("""(eyJ[a-zA-Z0-9_-]{15,}\.[a-zA-Z0-9_-]{15,}\.[a-zA-Z0-9_-]+)""")

    fun unwrapToken(raw: String?): String? {
        val s = raw?.trim() ?: return null
        if (s.isBlank()) return null
        val decoded = runCatching {
            java.net.URLDecoder.decode(s, "UTF-8")
        }.getOrDefault(s)

        // Try parsing decoded as JSON object (e.g. DeepSeek userToken={"value":"ey..."})
        if (decoded.startsWith("{") && decoded.endsWith("}")) {
            val el = runCatching { JsonParser.parseString(decoded) }.getOrNull()
            if (el != null && el.isJsonObject) {
                val obj = el.asJsonObject
                for (k in listOf("value", "token", "userToken", "accessToken", "access_token", "jwt", "ds_user_token")) {
                    if (obj.has(k) && obj.get(k).isJsonPrimitive) {
                        val nested = obj.get(k).asString.trim()
                        if (nested.isNotBlank()) return unwrapToken(nested)
                    }
                }
            }
        }
        // Check if decoded contains a JWT
        JWT_REGEX.find(decoded)?.value?.let { return it }
        return decoded
    }

    fun isWebProtocol(protocol: String?): Boolean {
        val p = protocol?.trim()?.lowercase() ?: return false
        return p == "gemini_web" ||
            p == "chatgpt_web" ||
            p == "deepseek_web" ||
            p.endsWith("_web") ||
            p.contains("web")
    }

    fun isWebProvider(providerId: String?, protocol: String? = null): Boolean {
        if (isWebProtocol(protocol)) return true
        val id = providerId?.trim()?.lowercase()?.removePrefix("catalog_") ?: return false
        return isWebProtocol(id) || id.contains("web")
    }

    fun resolveCredentialForProtocol(protocol: String, rawText: String?): String? {
        val parsed = parse(rawText) ?: return null
        val p = protocol.trim().lowercase()
        return when {
            p.contains("gemini") -> {
                if (!parsed.snlm0e.isNullOrBlank() && !parsed.buildLabel.isNullOrBlank()) {
                    // Bundled JSON format for full session
                    val obj = JsonObject().apply {
                        addProperty("cookie", parsed.cookieHeader)
                        addProperty("snlm0e", parsed.snlm0e)
                        addProperty("bl", parsed.buildLabel)
                        if (!parsed.authUser.isNullOrBlank()) addProperty("authUser", parsed.authUser)
                    }
                    obj.toString()
                } else {
                    parsed.cookieHeader
                }
            }
            p.contains("chatgpt") -> {
                // If JWT accessToken was found in JSON or token, prefer it directly; otherwise cookie or session token
                parsed.token?.takeIf { it.startsWith("eyJ") }
                    ?: unwrapToken(parsed.tokensMap["accessToken"])
                    ?: unwrapToken(parsed.tokensMap["access_token"])
                    ?: parsed.tokensMap["__Secure-next-auth.session-token"]
                    ?: parsed.cookieHeader
            }
            p.contains("deepseek") -> {
                val candidate = parsed.tokensMap["ds_user_token.unwrapped"]
                    ?: parsed.tokensMap["userToken.unwrapped"]
                    ?: parsed.tokensMap["ds_user_token"]
                    ?: parsed.tokensMap["userToken"]
                    ?: parsed.tokensMap["token.unwrapped"]
                    ?: parsed.tokensMap["token"]
                    ?: parsed.tokensMap["auth_token"]
                    ?: parsed.tokensMap["d_token"]
                    ?: parsed.token
                unwrapToken(candidate) ?: parsed.cookieHeader
            }
            p.contains("muse") -> {
                parsed.cookieHeader
            }
            else -> {
                unwrapToken(parsed.token) ?: parsed.cookieHeader
            }
        }
    }

    fun parse(rawText: String?): ParsedCookieResult? {
        val raw = rawText?.trim() ?: return null
        if (raw.isBlank()) return null

        val cookies = mutableMapOf<String, String>()
        var snlm0e: String? = null
        var buildLabel: String? = null
        var authUser: String? = null
        var extractedToken: String? = JWT_REGEX.find(raw)?.value

        // 1. Try JSON
        val jsonElement = runCatching { JsonParser.parseString(raw) }.getOrNull()

        if (jsonElement != null) {
            when {
                jsonElement.isJsonArray -> {
                    parseJsonArray(jsonElement.asJsonArray, cookies)
                }
                jsonElement.isJsonObject -> {
                    val obj = jsonElement.asJsonObject
                    // Check if it has an array of cookies (e.g. from extensions)
                    for (key in listOf("cookies", "cookieList", "data", "items")) {
                        if (obj.has(key) && obj.get(key).isJsonArray) {
                            parseJsonArray(obj.getAsJsonArray(key), cookies)
                        }
                    }
                    // Check if it has string cookie
                    for (key in listOf("cookie", "Cookie", "cookieHeader")) {
                        if (obj.has(key) && obj.get(key).isJsonPrimitive) {
                            parseCookieString(obj.get(key).asString, cookies)
                        }
                    }
                    // Check token keys
                    for (key in listOf("accessToken", "token", "userToken", "access_token", "authToken", "auth_token", "key", "apiKey")) {
                        if (obj.has(key) && obj.get(key).isJsonPrimitive) {
                            val candidate = unwrapToken(obj.get(key).asString.trim())
                            if (!candidate.isNullOrBlank() && (extractedToken == null || candidate.startsWith("eyJ"))) {
                                extractedToken = candidate
                            }
                        }
                    }
                    // Check Gemini metadata
                    for (key in listOf("snlm0e", "SNlM0e", "at")) {
                        if (obj.has(key) && obj.get(key).isJsonPrimitive) {
                            snlm0e = obj.get(key).asString
                        }
                    }
                    for (key in listOf("bl", "cfb2h", "buildLabel", "build_label")) {
                        if (obj.has(key) && obj.get(key).isJsonPrimitive) {
                            buildLabel = obj.get(key).asString
                        }
                    }
                    for (key in listOf("authUser", "auth_user", "userIndex", "u")) {
                        if (obj.has(key) && obj.get(key).isJsonPrimitive) {
                            authUser = obj.get(key).asString
                        }
                    }
                    // If no explicit cookies found, maybe the object itself is key-value pairs
                    if (cookies.isEmpty()) {
                        obj.entrySet().forEach { (k, v) ->
                            if (v.isJsonPrimitive) {
                                cookies[k] = v.asString
                            }
                        }
                    }
                }
            }
        } else {
            // 2. Netscape format or Raw Cookie String
            parseCookieString(raw, cookies)
        }

        if (cookies.isEmpty() && extractedToken.isNullOrBlank()) return null

        // Check token from cookies if not yet extracted
        if (extractedToken.isNullOrBlank()) {
            extractedToken = cookies["accessToken"]
                ?: cookies["userToken"]
                ?: cookies["ds_user_token"]
                ?: cookies["token"]
                ?: cookies["access_token"]
                ?: cookies["__Secure-next-auth.session-token"]
        }

        // Check if SNlM0e is in cookies
        if (snlm0e.isNullOrBlank()) {
            snlm0e = cookies["SNlM0e"] ?: cookies["snlm0e"] ?: cookies["at"]
        }

        // Format to standard RFC 6265 cookie header
        val header = cookies.entries.joinToString("; ") { "${it.key}=${it.value}" }
        return ParsedCookieResult(
            cookieHeader = header,
            token = extractedToken,
            snlm0e = snlm0e,
            buildLabel = buildLabel,
            authUser = authUser,
            count = cookies.size.coerceAtLeast(if (extractedToken != null) 1 else 0),
            tokensMap = cookies,
        )
    }

    private fun parseJsonArray(arr: JsonArray, out: MutableMap<String, String>) {
        arr.forEach { el ->
            if (el.isJsonObject) {
                val item = el.asJsonObject
                val name = item.get("name")?.asString ?: item.get("key")?.asString
                val value = item.get("value")?.asString ?: item.get("val")?.asString
                if (!name.isNullOrBlank() && value != null) {
                    val trimmedName = name.trim()
                    val trimmedVal = value.trim()
                    out[trimmedName] = trimmedVal
                    if (trimmedName in listOf("userToken", "ds_user_token", "accessToken", "access_token", "token")) {
                        unwrapToken(trimmedVal)?.let { unwrapped ->
                            out["$trimmedName.unwrapped"] = unwrapped
                        }
                    }
                }
            }
        }
    }

    private fun parseCookieString(str: String, out: MutableMap<String, String>) {
        str.lines().forEach { line ->
            val trimmed = line.trim()
            if (trimmed.isBlank() || trimmed.startsWith("#")) return@forEach
            // Netscape format: domain flag path secure expiration name value
            val parts = trimmed.split("\t")
            if (parts.size >= 7) {
                val name = parts[5].trim()
                val value = parts[6].trim()
                if (name.isNotBlank()) {
                    out[name] = value
                }
            } else {
                // Header format: name=value; name2=value2
                trimmed.split(";").forEach { pair ->
                    val eq = pair.indexOf('=')
                    if (eq > 0) {
                        val name = pair.substring(0, eq).trim()
                        val value = pair.substring(eq + 1).trim()
                        if (name.isNotBlank()) {
                            out[name] = value
                        }
                    }
                }
            }
        }
    }
}
