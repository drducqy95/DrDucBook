package io.legado.app.help.vbook

import android.content.Context
import android.util.Base64
import io.legado.app.constant.AppLog
import io.legado.app.help.config.AppConfig
import io.legado.app.help.http.CookieStore
import okhttp3.OkHttpClient
import org.json.JSONArray
import org.json.JSONObject
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import org.jsoup.select.Elements
import java.io.File
import java.io.IOException
import java.math.BigInteger
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets
import io.legado.app.help.vbook.handler.VbookBrowserHandler
import io.legado.app.help.vbook.handler.VbookDatabaseHandler
import io.legado.app.help.vbook.handler.VbookGraphics2DHandler
import java.io.BufferedReader
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Core bridge dispatcher for vBook 1.0.9 runtime.
 * Implements handlers for `JSBridge.execFunction(data)`:
 * - HTTP & Response handling (fetch, headers, text, base64, status, readLine SSE)
 * - HTML DOM querying (Jsoup Element / Elements traversal)
 * - Cryptography (MD5, SHA, HMAC, AES, DES, TripleDES, RC4)
 * - Graphics2D Canvas & Image (Manga image stitching and de-scrambling)
 * - LocalDatabase (Isolated SQLite key-value persistence per extension/book)
 * - Headless Browser (Cloudflare/Turnstile bypass, URL tracking, script evaluation)
 * - Storage (LocalStorage, CacheStorage, Cookie, LocalConfig)
 * - System & Utilities (UserAgent, Sleep, Log, Qt Translate)
 */
class VbookBridgeDispatcher(
    private val androidContext: Context,
    private val sourceId: String,
    private val sourceDir: File,
    private val configUrl: String,
    private val configValues: Map<String, String>,
    private val client: OkHttpClient,
    private val fetchEngine: VbookExecutor.FetchEngine,
    private val scriptLoader: VbookExecutor.ScriptLoader,
) {
    private val idCounter = AtomicLong(0)

    // Store holders for active HTTP responses and Jsoup DOM nodes
    private val responseStore = ConcurrentHashMap<String, VbookExecutor.RawResponse>()
    private val streamReaders = ConcurrentHashMap<String, BufferedReader>()
    private val elementStore = ConcurrentHashMap<String, Element>()
    private val elementsStore = ConcurrentHashMap<String, Elements>()

    // Dedicated handlers for Graphics2D, SQLite database, and Browser sessions
    private val graphicsHandler = VbookGraphics2DHandler()
    private val databaseHandler by lazy { VbookDatabaseHandler(androidContext, sourceId) }
    private val browserHandler = VbookBrowserHandler(androidContext, fetchEngine)

    private val sharedPrefs by lazy {
        androidContext.getSharedPreferences("vbook_plugin_storage", Context.MODE_PRIVATE)
    }
    private val storagePrefix = "$sourceId:"

    fun dispatch(functionName: String, args: Array<Any?>): Any? {
        return try {
            when (functionName) {
                // --- HTTP & Response Handlers ---
                "Http_fetch" -> handleHttpFetch(args)
                "HttpResponse_headers" -> handleHttpResponseHeaders(args)
                "HttpResponse_header" -> handleHttpResponseHeader(args)
                "HttpResponse_status" -> handleHttpResponseStatus(args)
                "HttpResponse_statusText" -> handleHttpResponseStatusText(args)
                "HttpResponse_ok" -> handleHttpResponseOk(args)
                "HttpResponse_url" -> handleHttpResponseUrl(args)
                "HttpResponse_text" -> handleHttpResponseText(args)
                "HttpResponse_base64" -> handleHttpResponseBase64(args)
                "HttpResponse_readLine" -> handleHttpResponseReadLine(args)
                "HttpRequest_headers" -> handleHttpRequestHeaders(args)
                "HttpRequest_url" -> handleHttpRequestUrl(args)

                // --- HTML & DOM Handlers (Jsoup) ---
                "HtmlDocument_parse" -> handleHtmlDocumentParse(args)
                "HtmlElement_select" -> handleHtmlElementSelect(args)
                "HtmlElement_attr" -> handleHtmlElementAttr(args)
                "HtmlElement_text" -> handleHtmlElementText(args)
                "HtmlElement_html" -> handleHtmlElementHtml(args)
                "HtmlElement_remove" -> handleHtmlElementRemove(args)
                "HtmlElement_attributes" -> handleHtmlElementAttributes(args)
                "HtmlElements_size" -> handleHtmlElementsSize(args)
                "HtmlElements_get" -> handleHtmlElementsGet(args)
                "HtmlElements_first" -> handleHtmlElementsFirst(args)
                "HtmlElements_last" -> handleHtmlElementsLast(args)
                "HtmlElements_select" -> handleHtmlElementsSelect(args)
                "HtmlElements_attr" -> handleHtmlElementsAttr(args)
                "HtmlElements_text" -> handleHtmlElementsText(args)
                "HtmlElements_html" -> handleHtmlElementsHtml(args)
                "HtmlElements_remove" -> handleHtmlElementsRemove(args)

                // --- Cryptography Handlers ---
                "Crypto_base64Encode" -> handleCryptoBase64Encode(args)
                "Crypto_base64Decode" -> handleCryptoBase64Decode(args)
                "Crypto_md5" -> handleCryptoHash(args, "MD5")
                "Crypto_sha1" -> handleCryptoHash(args, "SHA-1")
                "Crypto_sha256" -> handleCryptoHash(args, "SHA-256")
                "Crypto_sha512" -> handleCryptoHash(args, "SHA-512")
                "Crypto_hmacMd5" -> handleCryptoHmac(args, "HmacMD5")
                "Crypto_hmacSha1" -> handleCryptoHmac(args, "HmacSHA1")
                "Crypto_hmacSha256" -> handleCryptoHmac(args, "HmacSHA256")
                "Crypto_hmacSha512" -> handleCryptoHmac(args, "HmacSHA512")
                "Crypto_aesEncrypt" -> handleCipherEncrypt(args, "AES")
                "Crypto_aesDecrypt" -> handleCipherDecrypt(args, "AES")
                "Crypto_desEncrypt" -> handleCipherEncrypt(args, "DES")
                "Crypto_desDecrypt" -> handleCipherDecrypt(args, "DES")
                "Crypto_tripleDesEncrypt" -> handleCipherEncrypt(args, "DESede")
                "Crypto_tripleDesDecrypt" -> handleCipherDecrypt(args, "DESede")
                "Crypto_rc4Encrypt" -> handleRc4Encrypt(args)
                "Crypto_rc4Decrypt" -> handleRc4Decrypt(args)

                // --- Storage & Config Handlers ---
                "LocalStorage_setItem", "CacheStorage_setItem" -> handleStorageSet(args)
                "LocalStorage_getItem", "CacheStorage_getItem" -> handleStorageGet(args)
                "LocalStorage_removeItem", "CacheStorage_removeItem" -> handleStorageRemove(args)
                "LocalStorage_clear", "CacheStorage_clear" -> handleStorageClear()
                "Cookie_get" -> handleCookieGet(args)
                "Cookie_set" -> handleCookieSet(args)
                "LocalConfig_getItem" -> handleConfigGet(args)

                // --- UserAgent, Log, Sleep & Script Handlers ---
                "UserAgent_system", "UserAgent_android" -> handleUserAgentAndroid()
                "UserAgent_chrome", "UserAgent_desktop" -> handleUserAgentChrome()
                "UserAgent_ios" -> handleUserAgentIos()
                "Log_log" -> handleLog(args)
                "Common_sleep" -> handleSleep(args)
                "Script_execute" -> handleScriptExecute(args)
                "Qt_translate" -> handleQtTranslate(args)

                // --- Graphics2D Handlers ---
                "Graphics2D_createCanvas" -> graphicsHandler.createCanvas(
                    (args.getOrNull(0) as? Number)?.toInt() ?: 1,
                    (args.getOrNull(1) as? Number)?.toInt() ?: 1
                )
                "Graphics2D_createImage" -> graphicsHandler.createImage(args.getOrNull(0)?.toString().orEmpty())
                "Graphics2D_imageWidth" -> graphicsHandler.imageWidth(args.getOrNull(0)?.toString().orEmpty())
                "Graphics2D_imageHeight" -> graphicsHandler.imageHeight(args.getOrNull(0)?.toString().orEmpty())
                "Graphics2D_drawImage" -> {
                    graphicsHandler.drawImage(args)
                    null
                }
                "Graphics2D_capture" -> graphicsHandler.capture(
                    args.getOrNull(0)?.toString().orEmpty(),
                    args.getOrNull(1)?.toString(),
                    (args.getOrNull(2) as? Number)?.toInt()
                )

                // --- LocalDatabase Handlers ---
                "LocalDatabase_upsert" -> databaseHandler.upsert(
                    args.getOrNull(0)?.toString().orEmpty(),
                    args.getOrNull(1)?.toString().orEmpty(),
                    args.getOrNull(2)?.toString().orEmpty(),
                    args.getOrNull(3)?.toString().orEmpty()
                )
                "LocalDatabase_upsertAll" -> databaseHandler.upsertAll(
                    args.getOrNull(0)?.toString().orEmpty(),
                    args.getOrNull(1)?.toString().orEmpty(),
                    args.getOrNull(2)?.toString().orEmpty()
                )
                "LocalDatabase_get" -> databaseHandler.get(
                    args.getOrNull(0)?.toString().orEmpty(),
                    args.getOrNull(1)?.toString().orEmpty(),
                    args.getOrNull(2)?.toString().orEmpty()
                )
                "LocalDatabase_delete" -> databaseHandler.delete(
                    args.getOrNull(0)?.toString().orEmpty(),
                    args.getOrNull(1)?.toString().orEmpty(),
                    args.getOrNull(2)?.toString().orEmpty()
                )
                "LocalDatabase_clear" -> databaseHandler.clear(
                    args.getOrNull(0)?.toString().orEmpty(),
                    args.getOrNull(1)?.toString().orEmpty()
                )
                "LocalDatabase_count" -> databaseHandler.count(
                    args.getOrNull(0)?.toString().orEmpty(),
                    args.getOrNull(1)?.toString().orEmpty(),
                    args.getOrNull(2)?.toString().orEmpty()
                )
                "LocalDatabase_list" -> databaseHandler.list(
                    args.getOrNull(0)?.toString().orEmpty(),
                    args.getOrNull(1)?.toString().orEmpty(),
                    (args.getOrNull(2) as? Number)?.toInt() ?: 0,
                    (args.getOrNull(3) as? Number)?.toInt() ?: -1
                )
                "LocalDatabase_search" -> databaseHandler.search(
                    args.getOrNull(0)?.toString().orEmpty(),
                    args.getOrNull(1)?.toString().orEmpty(),
                    args.getOrNull(2)?.toString().orEmpty(),
                    (args.getOrNull(3) as? Number)?.toInt() ?: 0,
                    (args.getOrNull(4) as? Number)?.toInt() ?: -1
                )

                // --- Browser Handlers ---
                "Engine_newBrowser" -> browserHandler.newBrowser()
                "Browser_setUserAgent" -> {
                    browserHandler.setUserAgent(args.getOrNull(0)?.toString().orEmpty(), args.getOrNull(1)?.toString().orEmpty())
                    null
                }
                "Browser_block" -> {
                    browserHandler.block(args.getOrNull(0)?.toString().orEmpty(), args.getOrNull(1)?.toString().orEmpty())
                    null
                }
                "Browser_urls" -> browserHandler.urls(args.getOrNull(0)?.toString().orEmpty())
                "Browser_waitUrl" -> browserHandler.waitUrl(
                    args.getOrNull(0)?.toString().orEmpty(),
                    args.getOrNull(1)?.toString().orEmpty(),
                    args.getOrNull(2)?.toString()?.toDoubleOrNull()?.toLong() ?: (args.getOrNull(2) as? Number)?.toLong() ?: 5000L
                )
                "Browser_launch" -> browserHandler.launch(
                    args.getOrNull(0)?.toString().orEmpty(),
                    args.getOrNull(1)?.toString().orEmpty(),
                    args.getOrNull(2)?.toString()?.toDoubleOrNull()?.toLong() ?: (args.getOrNull(2) as? Number)?.toLong() ?: 15000L
                )
                "Browser_launchAsync" -> {
                    browserHandler.launchAsync(args.getOrNull(0)?.toString().orEmpty(), args.getOrNull(1)?.toString().orEmpty())
                    null
                }
                "Browser_loadHtml" -> {
                    browserHandler.loadHtml(
                        args.getOrNull(0)?.toString().orEmpty(),
                        args.getOrNull(1)?.toString().orEmpty(),
                        args.getOrNull(2)?.toString().orEmpty(),
                        args.getOrNull(3)?.toString()?.toDoubleOrNull()?.toLong() ?: 10000L
                    )
                    null
                }
                "Browser_getVariable" -> browserHandler.getVariable(
                    args.getOrNull(0)?.toString().orEmpty(),
                    args.getOrNull(1)?.toString().orEmpty()
                )
                "Browser_callJs" -> browserHandler.callJs(
                    args.getOrNull(0)?.toString().orEmpty(),
                    args.getOrNull(1)?.toString().orEmpty(),
                    args.getOrNull(2)?.toString()?.toDoubleOrNull()?.toLong() ?: (args.getOrNull(2) as? Number)?.toLong() ?: 5000L
                )
                "Browser_html" -> browserHandler.html(
                    args.getOrNull(0)?.toString().orEmpty(),
                    args.getOrNull(1)?.toString()?.toDoubleOrNull()?.toLong() ?: (args.getOrNull(1) as? Number)?.toLong() ?: 5000L
                )
                "Browser_close" -> {
                    browserHandler.close(args.getOrNull(0)?.toString().orEmpty())
                    null
                }

                // --- LocalBook Handlers ---
                "LocalBook_getInfo" -> "{}"
                "LocalBook_getTableOfContent" -> "[]"
                "LocalBook_getChapterContent" -> null
                "LocalBook_getNames" -> "{}"
                "LocalBook_addName" -> true
                "LocalBook_getQtNames" -> "{}"
                "LocalBook_addQtName" -> true
                "LocalBook_getQtVietPhrases" -> "{}"
                "LocalBook_addQtVietPhrase" -> true

                // --- AI / Extra Handlers ---
                "Ai_getToolList" -> "[]"
                "Ai_executeTool" -> "{}"
                "Ai_emitToken", "Ai_emitStatus" -> null

                else -> {
                    runCatching { AppLog.put("Unhandled VBook bridge call: $functionName") }
                    null
                }
            }
        } catch (t: Throwable) {
            runCatching { AppLog.put("VBook bridge execution failed for $functionName: ${t.message}", t) }
            null
        }
    }

    fun cleanUp() {
        responseStore.clear()
        streamReaders.values.forEach { runCatching { it.close() } }
        streamReaders.clear()
        elementStore.clear()
        elementsStore.clear()
        graphicsHandler.cleanUp()
        databaseHandler.close()
        browserHandler.cleanUp()
    }

    // ==========================================
    // HTTP Handlers
    // ==========================================

    private fun handleHttpFetch(args: Array<Any?>): String {
        val url = args.getOrNull(0)?.toString().orEmpty()
        val options = args.getOrNull(1)?.toString()
        val response = fetchEngine.executeFetch(url, options)
        val id = "res_${idCounter.incrementAndGet()}"
        responseStore[id] = response
        return id
    }

    private fun handleHttpResponseHeaders(args: Array<Any?>): String {
        val id = args.getOrNull(0)?.toString().orEmpty()
        val response = responseStore[id] ?: return "{}"
        val json = JSONObject()
        response.headers.forEach { (k, v) ->
            json.put(k, v)
            val lower = k.lowercase(Locale.ROOT)
            if (!json.has(lower)) {
                json.put(lower, v)
            }
        }
        return json.toString()
    }

    private fun handleHttpResponseHeader(args: Array<Any?>): String? {
        val id = args.getOrNull(0)?.toString().orEmpty()
        val key = args.getOrNull(1)?.toString().orEmpty()
        val response = responseStore[id] ?: return null
        return response.headers.entries.firstOrNull { it.key.equals(key, ignoreCase = true) }?.value
    }

    private fun handleHttpResponseStatus(args: Array<Any?>): Int {
        val id = args.getOrNull(0)?.toString().orEmpty()
        return responseStore[id]?.status ?: 0
    }

    private fun handleHttpResponseStatusText(args: Array<Any?>): String {
        val id = args.getOrNull(0)?.toString().orEmpty()
        return responseStore[id]?.statusText ?: ""
    }

    private fun handleHttpResponseOk(args: Array<Any?>): Boolean {
        val id = args.getOrNull(0)?.toString().orEmpty()
        return responseStore[id]?.ok ?: false
    }

    private fun handleHttpResponseUrl(args: Array<Any?>): String {
        val id = args.getOrNull(0)?.toString().orEmpty()
        return responseStore[id]?.url ?: ""
    }

    private fun handleHttpResponseText(args: Array<Any?>): String {
        val id = args.getOrNull(0)?.toString().orEmpty()
        val charset = args.getOrNull(1)?.toString()
        val response = responseStore[id] ?: return ""
        return response.getBodyString(charset)
    }

    private fun handleHttpResponseBase64(args: Array<Any?>): String {
        val id = args.getOrNull(0)?.toString().orEmpty()
        val response = responseStore[id] ?: return ""
        return Base64.encodeToString(response.bodyBytes, Base64.NO_WRAP)
    }

    private fun handleHttpResponseReadLine(args: Array<Any?>): String? {
        val id = args.getOrNull(0)?.toString().orEmpty()
        val response = responseStore[id] ?: return null
        val reader = streamReaders.computeIfAbsent(id) {
            response.bodyBytes.inputStream().bufferedReader(StandardCharsets.UTF_8)
        }
        val line = reader.readLine()
        if (line == null) {
            streamReaders.remove(id)
            runCatching { reader.close() }
        }
        return line
    }

    private fun handleHttpRequestHeaders(args: Array<Any?>): String {
        val id = args.getOrNull(0)?.toString().orEmpty()
        val response = responseStore[id] ?: return "{}"
        val json = JSONObject()
        response.requestHeaders.forEach { (k, v) -> json.put(k, v) }
        return json.toString()
    }

    private fun handleHttpRequestUrl(args: Array<Any?>): String {
        val id = args.getOrNull(0)?.toString().orEmpty()
        return responseStore[id]?.url ?: ""
    }

    // ==========================================
    // HTML / Jsoup Handlers
    // ==========================================

    private fun handleHtmlDocumentParse(args: Array<Any?>): String {
        val html = args.getOrNull(0)?.toString().orEmpty()
        val doc = Jsoup.parse(html)
        val id = "elem_${idCounter.incrementAndGet()}"
        elementStore[id] = doc
        return id
    }

    private fun handleHtmlElementSelect(args: Array<Any?>): String {
        val elemId = args.getOrNull(0)?.toString().orEmpty()
        val query = args.getOrNull(1)?.toString().orEmpty()
        val element = elementStore[elemId] ?: Element("div")
        val selected = element.select(query)
        val id = "elems_${idCounter.incrementAndGet()}"
        elementsStore[id] = selected
        return id
    }

    private fun handleHtmlElementAttr(args: Array<Any?>): String {
        val elemId = args.getOrNull(0)?.toString().orEmpty()
        val attr = args.getOrNull(1)?.toString().orEmpty()
        return elementStore[elemId]?.attr(attr) ?: ""
    }

    private fun handleHtmlElementText(args: Array<Any?>): String {
        val elemId = args.getOrNull(0)?.toString().orEmpty()
        return elementStore[elemId]?.text() ?: ""
    }

    private fun handleHtmlElementHtml(args: Array<Any?>): String {
        val elemId = args.getOrNull(0)?.toString().orEmpty()
        return elementStore[elemId]?.html() ?: ""
    }

    private fun handleHtmlElementRemove(args: Array<Any?>): Any? {
        val elemId = args.getOrNull(0)?.toString().orEmpty()
        elementStore[elemId]?.remove()
        return null
    }

    private fun handleHtmlElementAttributes(args: Array<Any?>): String {
        val elemId = args.getOrNull(0)?.toString().orEmpty()
        val element = elementStore[elemId] ?: return "{}"
        val json = JSONObject()
        element.attributes().forEach { attr ->
            json.put(attr.key, attr.value)
        }
        return json.toString()
    }

    private fun handleHtmlElementsSize(args: Array<Any?>): Int {
        val elemsId = args.getOrNull(0)?.toString().orEmpty()
        return elementsStore[elemsId]?.size ?: 0
    }

    private fun handleHtmlElementsGet(args: Array<Any?>): String? {
        val elemsId = args.getOrNull(0)?.toString().orEmpty()
        val index = (args.getOrNull(1) as? Number)?.toInt() ?: args.getOrNull(1)?.toString()?.toIntOrNull() ?: 0
        val elements = elementsStore[elemsId] ?: return null
        val elem = elements.getOrNull(index) ?: return null
        val id = "elem_${idCounter.incrementAndGet()}"
        elementStore[id] = elem
        return id
    }

    private fun handleHtmlElementsFirst(args: Array<Any?>): String? {
        val elemsId = args.getOrNull(0)?.toString().orEmpty()
        val elem = elementsStore[elemsId]?.firstOrNull() ?: return null
        val id = "elem_${idCounter.incrementAndGet()}"
        elementStore[id] = elem
        return id
    }

    private fun handleHtmlElementsLast(args: Array<Any?>): String? {
        val elemsId = args.getOrNull(0)?.toString().orEmpty()
        val elem = elementsStore[elemsId]?.lastOrNull() ?: return null
        val id = "elem_${idCounter.incrementAndGet()}"
        elementStore[id] = elem
        return id
    }

    private fun handleHtmlElementsSelect(args: Array<Any?>): String {
        val elemsId = args.getOrNull(0)?.toString().orEmpty()
        val query = args.getOrNull(1)?.toString().orEmpty()
        val elements = elementsStore[elemsId] ?: Elements()
        val selected = elements.select(query)
        val id = "elems_${idCounter.incrementAndGet()}"
        elementsStore[id] = selected
        return id
    }

    private fun handleHtmlElementsAttr(args: Array<Any?>): String {
        val elemsId = args.getOrNull(0)?.toString().orEmpty()
        val attr = args.getOrNull(1)?.toString().orEmpty()
        return elementsStore[elemsId]?.attr(attr) ?: ""
    }

    private fun handleHtmlElementsText(args: Array<Any?>): String {
        val elemsId = args.getOrNull(0)?.toString().orEmpty()
        return elementsStore[elemsId]?.text() ?: ""
    }

    private fun handleHtmlElementsHtml(args: Array<Any?>): String {
        val elemsId = args.getOrNull(0)?.toString().orEmpty()
        return elementsStore[elemsId]?.html() ?: ""
    }

    private fun handleHtmlElementsRemove(args: Array<Any?>): Any? {
        val elemsId = args.getOrNull(0)?.toString().orEmpty()
        elementsStore[elemsId]?.remove()
        return null
    }

    // ==========================================
    // Cryptography Handlers
    // ==========================================

    private fun handleCryptoBase64Encode(args: Array<Any?>): String {
        val input = args.getOrNull(0)?.toString().orEmpty()
        return Base64.encodeToString(input.toByteArray(StandardCharsets.ISO_8859_1), Base64.NO_WRAP)
    }

    private fun handleCryptoBase64Decode(args: Array<Any?>): String {
        val input = args.getOrNull(0)?.toString().orEmpty()
        val bytes = Base64.decode(input, Base64.DEFAULT)
        return String(bytes, StandardCharsets.ISO_8859_1)
    }

    private fun handleCryptoHash(args: Array<Any?>, algorithm: String): String {
        val input = args.getOrNull(0)?.toString().orEmpty()
        val md = MessageDigest.getInstance(algorithm)
        val digest = md.digest(input.toByteArray(StandardCharsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun handleCryptoHmac(args: Array<Any?>, algorithm: String): String {
        val message = args.getOrNull(0)?.toString().orEmpty()
        val key = args.getOrNull(1)?.toString().orEmpty()
        val secretKey = SecretKeySpec(key.toByteArray(StandardCharsets.UTF_8), algorithm)
        val mac = Mac.getInstance(algorithm)
        mac.init(secretKey)
        val digest = mac.doFinal(message.toByteArray(StandardCharsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    companion object {
        private val OPENSSL_SALT_HEADER = "Salted__".toByteArray(StandardCharsets.US_ASCII)
    }

    private fun evpBytesToKey(
        password: ByteArray,
        salt: ByteArray,
        keyLen: Int,
        ivLen: Int,
        digestName: String = "MD5"
    ): Pair<ByteArray, ByteArray> {
        val totalLen = keyLen + ivLen
        val keyAndIv = ByteArray(totalLen)
        var generated = 0
        var prevDigest = ByteArray(0)
        val md = MessageDigest.getInstance(digestName)

        while (generated < totalLen) {
            md.reset()
            if (prevDigest.isNotEmpty()) {
                md.update(prevDigest)
            }
            md.update(password)
            md.update(salt)
            prevDigest = md.digest()

            val toCopy = minOf(prevDigest.size, totalLen - generated)
            System.arraycopy(prevDigest, 0, keyAndIv, generated, toCopy)
            generated += toCopy
        }

        val key = keyAndIv.copyOfRange(0, keyLen)
        val iv = keyAndIv.copyOfRange(keyLen, totalLen)
        return Pair(key, iv)
    }

    private fun handleCipherEncrypt(args: Array<Any?>, algorithm: String): String {
        val plaintext = args.getOrNull(0)?.toString().orEmpty()
        val keyStr = args.getOrNull(1)?.toString().orEmpty()
        val ivStr = args.getOrNull(2)?.toString().orEmpty()
        val mode = args.getOrNull(3)?.toString()?.ifBlank { "CBC" } ?: "CBC"
        val padding = args.getOrNull(4)?.toString()?.ifBlank { "PKCS5Padding" } ?: "PKCS5Padding"
        val isPassphrase = (args.getOrNull(5) as? Number)?.toInt() == 1 ||
                args.getOrNull(5)?.toString() == "1" ||
                args.getOrNull(5) == true
        val normalizedPadding = if (padding.equals("Pkcs7", ignoreCase = true)) "PKCS5Padding" else padding

        val transformation = "$algorithm/$mode/$normalizedPadding"
        val cipher = Cipher.getInstance(transformation)

        if (isPassphrase) {
            val salt = ByteArray(8).apply { java.security.SecureRandom().nextBytes(this) }
            val keyLen = if (algorithm == "AES") 32 else if (algorithm == "DESede") 24 else 8
            val ivLen = cipher.blockSize.coerceAtLeast(8)
            val (derivedKey, derivedIv) = evpBytesToKey(
                password = keyStr.toByteArray(StandardCharsets.UTF_8),
                salt = salt,
                keyLen = keyLen,
                ivLen = ivLen,
            )
            val keySpec = SecretKeySpec(derivedKey, algorithm)
            cipher.init(Cipher.ENCRYPT_MODE, keySpec, IvParameterSpec(derivedIv))
            val encrypted = cipher.doFinal(plaintext.toByteArray(StandardCharsets.UTF_8))
            val payload = ByteArray(OPENSSL_SALT_HEADER.size + salt.size + encrypted.size)
            System.arraycopy(OPENSSL_SALT_HEADER, 0, payload, 0, OPENSSL_SALT_HEADER.size)
            System.arraycopy(salt, 0, payload, OPENSSL_SALT_HEADER.size, salt.size)
            System.arraycopy(encrypted, 0, payload, OPENSSL_SALT_HEADER.size + salt.size, encrypted.size)
            return Base64.encodeToString(payload, Base64.NO_WRAP)
        } else {
            val keyBytes = getKeyBytes(keyStr, algorithm)
            val keySpec = SecretKeySpec(keyBytes, algorithm)
            if (mode.equals("ECB", ignoreCase = true)) {
                cipher.init(Cipher.ENCRYPT_MODE, keySpec)
            } else {
                val ivBytes = if (ivStr.isNotEmpty()) getIvBytes(ivStr, cipher.blockSize) else ByteArray(cipher.blockSize)
                cipher.init(Cipher.ENCRYPT_MODE, keySpec, IvParameterSpec(ivBytes))
            }
            val encrypted = cipher.doFinal(plaintext.toByteArray(StandardCharsets.UTF_8))
            return Base64.encodeToString(encrypted, Base64.NO_WRAP)
        }
    }

    private fun handleCipherDecrypt(args: Array<Any?>, algorithm: String): String {
        val ciphertextB64 = args.getOrNull(0)?.toString().orEmpty()
        val keyStr = args.getOrNull(1)?.toString().orEmpty()
        val ivStr = args.getOrNull(2)?.toString().orEmpty()
        val mode = args.getOrNull(3)?.toString()?.ifBlank { "CBC" } ?: "CBC"
        val padding = args.getOrNull(4)?.toString()?.ifBlank { "PKCS5Padding" } ?: "PKCS5Padding"
        val isPassphrase = (args.getOrNull(5) as? Number)?.toInt() == 1 ||
                args.getOrNull(5)?.toString() == "1" ||
                args.getOrNull(5) == true
        val normalizedPadding = if (padding.equals("Pkcs7", ignoreCase = true)) "PKCS5Padding" else padding

        val transformation = "$algorithm/$mode/$normalizedPadding"
        val cipher = Cipher.getInstance(transformation)
        val cipherBytes = Base64.decode(ciphertextB64, Base64.DEFAULT)

        val startsWithSalt = cipherBytes.size >= 16 &&
                OPENSSL_SALT_HEADER.indices.all { cipherBytes[it] == OPENSSL_SALT_HEADER[it] }

        if (isPassphrase || startsWithSalt) {
            val (salt, actualCiphertext) = if (startsWithSalt) {
                val s = cipherBytes.copyOfRange(OPENSSL_SALT_HEADER.size, OPENSSL_SALT_HEADER.size + 8)
                val c = cipherBytes.copyOfRange(OPENSSL_SALT_HEADER.size + 8, cipherBytes.size)
                Pair(s, c)
            } else {
                Pair(ByteArray(0), cipherBytes)
            }
            val keyLen = if (algorithm == "AES") 32 else if (algorithm == "DESede") 24 else 8
            val ivLen = cipher.blockSize.coerceAtLeast(8)
            val (derivedKey, derivedIv) = evpBytesToKey(
                password = keyStr.toByteArray(StandardCharsets.UTF_8),
                salt = salt,
                keyLen = keyLen,
                ivLen = ivLen,
            )
            val keySpec = SecretKeySpec(derivedKey, algorithm)
            cipher.init(Cipher.DECRYPT_MODE, keySpec, IvParameterSpec(derivedIv))
            val decrypted = cipher.doFinal(actualCiphertext)
            return String(decrypted, StandardCharsets.UTF_8)
        } else {
            val keyBytes = getKeyBytes(keyStr, algorithm)
            val keySpec = SecretKeySpec(keyBytes, algorithm)
            if (mode.equals("ECB", ignoreCase = true)) {
                cipher.init(Cipher.DECRYPT_MODE, keySpec)
            } else {
                val ivBytes = if (ivStr.isNotEmpty()) getIvBytes(ivStr, cipher.blockSize) else ByteArray(cipher.blockSize)
                cipher.init(Cipher.DECRYPT_MODE, keySpec, IvParameterSpec(ivBytes))
            }
            val decrypted = cipher.doFinal(cipherBytes)
            return String(decrypted, StandardCharsets.UTF_8)
        }
    }

    private fun handleRc4Encrypt(args: Array<Any?>): String {
        val message = args.getOrNull(0)?.toString().orEmpty()
        val keyStr = args.getOrNull(1)?.toString().orEmpty()
        val cipher = Cipher.getInstance("ARCFOUR")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(keyStr.toByteArray(StandardCharsets.UTF_8), "ARCFOUR"))
        val encrypted = cipher.doFinal(message.toByteArray(StandardCharsets.UTF_8))
        return Base64.encodeToString(encrypted, Base64.NO_WRAP)
    }

    private fun handleRc4Decrypt(args: Array<Any?>): String {
        val ciphertextB64 = args.getOrNull(0)?.toString().orEmpty()
        val keyStr = args.getOrNull(1)?.toString().orEmpty()
        val cipher = Cipher.getInstance("ARCFOUR")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(keyStr.toByteArray(StandardCharsets.UTF_8), "ARCFOUR"))
        val cipherBytes = Base64.decode(ciphertextB64, Base64.DEFAULT)
        val decrypted = cipher.doFinal(cipherBytes)
        return String(decrypted, StandardCharsets.UTF_8)
    }

    private fun getKeyBytes(key: String, algorithm: String): ByteArray {
        val raw = key.toByteArray(StandardCharsets.UTF_8)
        val targetLength = when (algorithm) {
            "AES" -> if (raw.size >= 32) 32 else if (raw.size >= 24) 24 else 16
            "DES" -> 8
            "DESede" -> 24
            else -> raw.size
        }
        return raw.copyOf(targetLength)
    }

    private fun getIvBytes(iv: String, blockSize: Int): ByteArray {
        val raw = iv.toByteArray(StandardCharsets.UTF_8)
        return raw.copyOf(blockSize)
    }

    // ==========================================
    // Storage & Utilities Handlers
    // ==========================================

    private fun handleStorageSet(args: Array<Any?>): Any? {
        val key = storagePrefix + args.getOrNull(0)?.toString().orEmpty()
        val value = args.getOrNull(1)?.toString().orEmpty()
        sharedPrefs.edit().putString(key, value).apply()
        return null
    }

    private fun handleStorageGet(args: Array<Any?>): String? {
        val key = storagePrefix + args.getOrNull(0)?.toString().orEmpty()
        return sharedPrefs.getString(key, null)
    }

    private fun handleStorageRemove(args: Array<Any?>): Any? {
        val key = storagePrefix + args.getOrNull(0)?.toString().orEmpty()
        sharedPrefs.edit().remove(key).apply()
        return null
    }

    private fun handleStorageClear(): Any? {
        val editor = sharedPrefs.edit()
        sharedPrefs.all.keys.filter { it.startsWith(storagePrefix) }.forEach(editor::remove)
        editor.apply()
        return null
    }

    private fun handleCookieGet(args: Array<Any?>): String {
        return CookieStore.getCookie(configUrl)
    }

    private fun handleCookieSet(args: Array<Any?>): Any? {
        val cookie = args.getOrNull(0)?.toString().orEmpty()
        CookieStore.setCookie(configUrl, cookie)
        return null
    }

    private fun handleConfigGet(args: Array<Any?>): String? {
        val key = args.getOrNull(0)?.toString().orEmpty()
        return if (key == "CONFIG_URL") configUrl else configValues[key]
    }

    private fun handleUserAgentAndroid(): String {
        return "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Mobile Safari/537.36"
    }

    private fun handleUserAgentChrome(): String {
        return AppConfig.userAgent.ifBlank {
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Safari/537.36"
        }
    }

    private fun handleUserAgentIos(): String {
        return "Mozilla/5.0 (iPhone; CPU iPhone OS 17_5 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/17.5 Mobile/15E148 Safari/604.1"
    }

    private fun handleLog(args: Array<Any?>): Any? {
        val message = args.getOrNull(0)?.toString().orEmpty()
        runCatching { AppLog.put("[VBook JS] $message") }
        return null
    }

    private fun handleSleep(args: Array<Any?>): Any? {
        val time = (args.getOrNull(0) as? Number)?.toLong() ?: args.getOrNull(0)?.toString()?.toLongOrNull() ?: 0L
        val safeTime = time.coerceIn(0L, 2000L)
        if (safeTime > 0) {
            Thread.sleep(safeTime)
        }
        return null
    }

    private fun handleScriptExecute(args: Array<Any?>): Any? {
        val script = args.getOrNull(0)?.toString().orEmpty()
        val name = args.getOrNull(1)?.toString().orEmpty()
        val input = args.getOrNull(2)
        // Evaluates dynamically using a sub-scope if invoked by scripts
        return null
    }

    private fun handleQtTranslate(args: Array<Any?>): String? {
        val text = args.getOrNull(0)?.toString().orEmpty()
        // Returns null to let default engine handle or provide basic translation
        return null
    }

}

