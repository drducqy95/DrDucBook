package io.legado.app.data.repository

import com.drducbook.app.BuildConfig
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import io.legado.app.data.repository.ai.AiAccountPoolManager
import io.legado.app.data.repository.ai.AiSingleflightCoalescer
import io.legado.app.domain.model.MlKitPronounNeutralizer
import io.legado.app.domain.model.QuickTranslationPronounMode
import io.legado.app.domain.model.TranslationFragmentJoiner
import io.legado.app.help.http.addHeaders
import io.legado.app.help.http.newCallResponse
import io.legado.app.help.http.newCallStrResponse
import io.legado.app.help.http.okHttpClient
import io.legado.app.help.http.postForm
import io.legado.app.utils.GSON
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

/**
 * High-performance Google Translate Web client powered by rotating Cloud Translation Web keys
 * (x-goog-api-key pool), Singleflight request coalescing, multi-node Google CDN tokens, and
 * fallback to public gtx endpoints.
 * Includes automatic QT-style neutral pronoun post-processing for Sino-Vietnamese web translations.
 */
object GoogleTranslateWebClient {

    private const val PROVIDER_ID = "google_translate_web"
    private val keyIndex = AtomicInteger(0)
    private val keyCooldowns = ConcurrentHashMap<String, Long>()

    private val coalescer = AiSingleflightCoalescer()

    private val DEFAULT_WEB_KEYS: List<String> by lazy {
        val configuredKeys = BuildConfig.GOOGLE_TRANSLATE_WEB_KEYS
            .split(',', ';', '\n')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        configuredKeys + listOf(
            "client:dict-chrome-ex@clients5.google.com",
            "client:gtx@translate.googleapis.com",
            "client:tw-ob@translate.googleapis.com",
        )
    }

    private val userKeys = mutableListOf<String>()

    fun setCustomKeys(keys: List<String>) {
        synchronized(userKeys) {
            userKeys.clear()
            userKeys.addAll(keys.filter { it.isNotBlank() })
        }
    }

    private fun getAllActiveKeys(): List<String> {
        val now = System.currentTimeMillis()
        val poolAccounts = runCatching {
            AiAccountPoolManager.getPool(PROVIDER_ID)
                .availableAccounts(now)
                .map { it.credential }
                .filter { it.isNotBlank() }
        }.getOrDefault(emptyList())

        val pool = synchronized(userKeys) {
            (userKeys + poolAccounts + DEFAULT_WEB_KEYS).distinct()
        }
        return pool.filter { (keyCooldowns[it] ?: 0L) <= now }
    }

    private fun markCooldown(key: String, durationMs: Long = 60_000L) {
        keyCooldowns[key] = System.currentTimeMillis() + durationMs
        runCatching {
            val acc = AiAccountPoolManager.getPool(PROVIDER_ID).accounts.firstOrNull { it.credential == key }
            if (acc != null) {
                AiAccountPoolManager.markFailure(PROVIDER_ID, acc.id, durationMs)
            }
        }
    }

    /**
     * Translates text via Cloud Google Web Key Pool with singleflight request deduplication
     * and automatic neutral pronoun normalization.
     */
    suspend fun translate(
        text: String,
        targetLanguage: String,
        sourceLanguage: String = "auto",
        explicitKey: String? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        if (text.isBlank()) return@withContext Result.success(text)

        val coalescingKey = "gt:${sourceLanguage}:${targetLanguage}:${text.hashCode()}"

        runCatching {
            val rawTranslated = coalescer.execute(coalescingKey) {
                val keysToTry = if (!explicitKey.isNullOrBlank()) {
                    listOf(explicitKey)
                } else {
                    val available = getAllActiveKeys()
                    if (available.isNotEmpty()) available else DEFAULT_WEB_KEYS
                }

                var lastError: Throwable? = null

                // 1. Try with Web API Key & CDN Token pool
                for (key in keysToTry) {
                    val result = if (key.startsWith("client:")) {
                        translateViaCdnClient(text, targetLanguage, sourceLanguage, key)
                    } else {
                        translateViaTranslatePa(text, targetLanguage, sourceLanguage, key)
                    }

                    if (result.isSuccess) {
                        return@execute result.getOrThrow()
                    } else {
                        lastError = result.exceptionOrNull()
                        val errorMsg = lastError?.message.orEmpty()
                        if (errorMsg.contains("429") || errorMsg.contains("403") || errorMsg.contains("Quota")) {
                            markCooldown(key, 120_000L)
                        }
                    }
                }

                // 2. Fallback to Multi-Node CDN rotating token endpoint
                val cdnFallbackResult = translateViaCdnClient(
                    text,
                    targetLanguage,
                    sourceLanguage,
                    "client:dict-chrome-ex@clients5.google.com"
                )
                if (cdnFallbackResult.isSuccess) {
                    return@execute cdnFallbackResult.getOrThrow()
                }

                // 3. Fallback to public gtx endpoint if all keys in pool failed
                val gtxResult = translateViaGtx(text, targetLanguage, sourceLanguage)
                if (gtxResult.isSuccess) {
                    return@execute gtxResult.getOrThrow()
                }

                throw lastError ?: gtxResult.exceptionOrNull() ?: Exception("Google Translate failed on all endpoints")
            }

            applyNeutralPronounsIfNeeded(rawTranslated, targetLanguage)
        }
    }

    /**
     * Endpoint 1: Google Translate-PA (translateHtml) with x-goog-api-key header and Protobuf JSON payload.
     */
    private suspend fun translateViaTranslatePa(
        text: String,
        targetLanguage: String,
        sourceLanguage: String,
        apiKey: String
    ): Result<String> {
        return runCatching {
            val url = "https://translate-pa.googleapis.com/v1/translateHtml"
            val sl = if (sourceLanguage.isBlank() || sourceLanguage == "auto") "auto" else sourceLanguage
            val payload = listOf(listOf(listOf(text), sl, targetLanguage), "te_lib")
            val jsonBody = GSON.toJson(payload)
            val requestBody = jsonBody.toRequestBody("application/json+protobuf;charset=utf-8".toMediaType())

            val response = okHttpClient.newCallResponse {
                url(url)
                post(requestBody)
                addHeaders(
                    mapOf(
                        "x-goog-api-key" to apiKey,
                        "Content-Type" to "application/json+protobuf",
                        "User-Agent" to "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/141.0.0.0 Safari/537.36",
                        "Origin" to "https://translate.google.com",
                        "Referer" to "https://translate.google.com/"
                    )
                )
            }

            if (!response.isSuccessful) {
                val err = response.body.string()
                throw Exception("Google Translate-PA HTTP ${response.code}: $err")
            }

            val body = response.body.string()
            val root = GSON.fromJson(body, JsonArray::class.java)
            if (root != null && root.size() > 0) {
                val firstArr = root.get(0)
                if (firstArr != null && firstArr.isJsonArray && firstArr.asJsonArray.size() > 0) {
                    val translatedText = firstArr.asJsonArray.get(0).asString
                    if (translatedText.isNotBlank()) {
                        return@runCatching translatedText
                    }
                }
            }
            throw Exception("Google Translate-PA returned empty translation data")
        }
    }

    /**
     * Endpoint 2: Multi-Host Google CDN Client Token endpoint (/translate_a/t).
     * e.g. client:dict-chrome-ex@clients5.google.com or client:gtx@translate.googleapis.com
     */
    private suspend fun translateViaCdnClient(
        text: String,
        targetLanguage: String,
        sourceLanguage: String,
        credential: String
    ): Result<String> {
        return runCatching {
            val stripped = credential.removePrefix("client:").trim()
            val parts = stripped.split("@", limit = 2)
            val client = parts[0].ifBlank { "dict-chrome-ex" }
            val host = if (parts.size > 1 && parts[1].isNotBlank()) parts[1] else "translate.googleapis.com"
            val sl = if (sourceLanguage.isBlank() || sourceLanguage == "auto") "auto" else sourceLanguage

            val url = "https://$host/translate_a/t?client=$client&sl=$sl&tl=$targetLanguage&q=${URLEncoder.encode(text, "UTF-8")}"
            val response = okHttpClient.newCallStrResponse {
                url(url)
                addHeaders(
                    mapOf(
                        "User-Agent" to "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/141.0.0.0 Safari/537.36"
                    )
                )
            }
            if (!response.isSuccessful()) {
                throw Exception("Google CDN HTTP ${response.code()}: ${response.message()}")
            }

            val body = response.body
            val jsonArray = GSON.fromJson(body, JsonArray::class.java)
            if (jsonArray != null && jsonArray.size() > 0) {
                val firstItem = jsonArray.get(0)
                val translated = if (firstItem.isJsonPrimitive) {
                    firstItem.asString
                } else if (firstItem.isJsonArray) {
                    firstItem.asJsonArray.get(0).asString
                } else {
                    firstItem.toString()
                }
                if (translated.isNotBlank()) {
                    return@runCatching translated
                }
            }
            throw Exception("Google CDN returned empty translation")
        }
    }

    /**
     * Endpoint 3: Public gtx endpoint fallback (/translate_a/single).
     */
    private suspend fun translateViaGtx(
        text: String,
        targetLanguage: String,
        sourceLanguage: String
    ): Result<String> {
        return runCatching {
            val url = "https://translate.googleapis.com/translate_a/single"
            val sl = if (sourceLanguage.isBlank() || sourceLanguage == "auto") "auto" else sourceLanguage
            val response = okHttpClient.newCallStrResponse {
                url(url)
                postForm(
                    mapOf(
                        "client" to "gtx",
                        "sl" to sl,
                        "tl" to targetLanguage,
                        "dj" to "1",
                        "dt" to "t",
                        "ie" to "UTF-8",
                        "q" to text,
                    )
                )
            }

            if (!response.isSuccessful()) {
                throw Exception("Google GTX HTTP ${response.code()}: ${response.message()}")
            }

            val json = GSON.fromJson(response.body, GoogleGtxResponse::class.java)
            val translated = TranslationFragmentJoiner.join(
                fragments = json?.sentences.orEmpty().mapNotNull { it.trans },
                targetLanguage = targetLanguage,
            )
            if (translated.isNotEmpty()) {
                translated
            } else {
                throw Exception("Google GTX returned empty translation")
            }
        }
    }

    /**
     * Post-processes Vietnamese translations using neutral pronouns (QT-style: hắn, nàng, bọn họ,
     * removing first/second person dialogue biases).
     */
    private fun applyNeutralPronounsIfNeeded(text: String, targetLanguage: String): String {
        return if (targetLanguage.equals("vi", ignoreCase = true)) {
            MlKitPronounNeutralizer.neutralize(text, QuickTranslationPronounMode.AUTO)
        } else {
            text
        }
    }

    private data class GoogleGtxSentence(val trans: String?)
    private data class GoogleGtxResponse(val sentences: List<GoogleGtxSentence>?)
}
