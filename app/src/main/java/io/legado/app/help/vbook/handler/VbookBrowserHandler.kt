package io.legado.app.help.vbook.handler

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import io.legado.app.help.vbook.VbookExecutor
import io.legado.app.utils.runOnUI
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import splitties.init.appCtx
import java.io.ByteArrayInputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference
import java.util.regex.Pattern

/**
 * Host handler for VBook Headless Browser API.
 * Provides virtual browser sessions, real Android WebView rendering when available,
 * DOM inspection, script evaluation, URL network interception, and Cloudflare/Turnstile helper logic.
 */
class VbookBrowserHandler(
    private val context: Context? = null,
    private val fetchEngine: VbookExecutor.FetchEngine? = null,
) {
    private val idCounter = AtomicLong(0)

    data class UrlWaiter(
        val patterns: List<String>,
        val latch: CountDownLatch,
        val matchedUrl: AtomicReference<String> = AtomicReference(""),
    )

    class BrowserSession(
        var userAgent: String = "",
        val requestedUrls: MutableList<String> = CopyOnWriteArrayList(),
        var blockedPatterns: List<String> = emptyList(),
        var currentUrl: String = "",
        var currentHtml: String = "",
        val cookies: MutableMap<String, String> = ConcurrentHashMap(),
        val runtimeVariables: MutableMap<String, String> = ConcurrentHashMap(),
        var webView: WebView? = null,
        val pageLoadLatch: AtomicReference<CountDownLatch?> = AtomicReference(null),
        val urlWaiters: MutableList<UrlWaiter> = CopyOnWriteArrayList(),
    )

    private class VbookJsBridge(private val session: BrowserSession) {
        @JavascriptInterface
        fun putVariable(key: String?, value: String?) {
            if (!key.isNullOrBlank()) {
                session.runtimeVariables[key] = value.orEmpty()
            }
        }

        @JavascriptInterface
        fun getVariable(key: String?): String {
            if (key.isNullOrBlank()) return ""
            return session.runtimeVariables[key].orEmpty()
        }
    }

    private val sessions = ConcurrentHashMap<String, BrowserSession>()

    fun newBrowser(): String {
        val id = "browser_${idCounter.incrementAndGet()}"
        val session = BrowserSession()
        sessions[id] = session
        getOrCreateWebView(session)
        return id
    }

    fun setUserAgent(browserId: String, userAgent: String) {
        val session = sessions[browserId] ?: return
        session.userAgent = userAgent
        session.webView?.let { wv ->
            runOnUI {
                runCatching { wv.settings.userAgentString = userAgent }
            }
        }
    }

    fun block(browserId: String, rulesJson: String) {
        val session = sessions[browserId] ?: return
        val list = mutableListOf<String>()
        try {
            if (rulesJson.trim().startsWith("[")) {
                val arr = JSONArray(rulesJson)
                for (i in 0 until arr.length()) {
                    val pattern = arr.optString(i, "")
                    if (pattern.isNotEmpty()) list.add(pattern)
                }
            } else if (rulesJson.isNotEmpty()) {
                list.add(rulesJson)
            }
        } catch (_: Exception) {
            if (rulesJson.isNotEmpty()) list.add(rulesJson)
        }
        session.blockedPatterns = list
    }

    fun urls(browserId: String): String {
        val session = sessions[browserId] ?: return "[]"
        val arr = JSONArray()
        session.requestedUrls.forEach { arr.put(it) }
        return arr.toString()
    }

    private fun recordAndNotifyUrl(session: BrowserSession, url: String) {
        if (url.isBlank()) return
        session.requestedUrls.add(url)
        val iterator = session.urlWaiters.iterator()
        while (iterator.hasNext()) {
            val waiter = iterator.next()
            for (p in waiter.patterns) {
                if (p.isEmpty() || url.contains(p) || runCatching { Regex(p).containsMatchIn(url) }.getOrDefault(false)) {
                    waiter.matchedUrl.compareAndSet("", url)
                    waiter.latch.countDown()
                    break
                }
            }
        }
    }

    fun waitUrl(browserId: String, patternOrJson: String, timeout: Long): String {
        val session = sessions[browserId] ?: return ""
        val patterns = mutableListOf<String>()
        try {
            if (patternOrJson.trim().startsWith("[")) {
                val arr = JSONArray(patternOrJson)
                for (i in 0 until arr.length()) {
                    patterns.add(arr.optString(i, ""))
                }
            } else if (patternOrJson.isNotEmpty()) {
                patterns.add(patternOrJson)
            }
        } catch (_: Exception) {
            patterns.add(patternOrJson)
        }

        // 1. Check URLs already requested
        for (i in session.requestedUrls.indices.reversed()) {
            val candidate = session.requestedUrls.getOrNull(i) ?: continue
            for (p in patterns) {
                if (p.isEmpty()) return candidate
                val regex = runCatching { Regex(p) }.getOrNull()
                if (regex?.containsMatchIn(candidate) == true || candidate.contains(p)) {
                    return candidate
                }
            }
        }

        // 2. Reactive event-driven waiter: unblocks the exact millisecond request occurs!
        val effectiveTimeout = timeout.coerceAtLeast(100L)
        val waiterLatch = CountDownLatch(1)
        val waiter = UrlWaiter(patterns, waiterLatch)
        session.urlWaiters.add(waiter)
        try {
            // Re-check in case a URL arrived right before registering the waiter
            for (i in session.requestedUrls.indices.reversed()) {
                val candidate = session.requestedUrls.getOrNull(i) ?: continue
                for (p in patterns) {
                    if (p.isEmpty() || candidate.contains(p) || runCatching { Regex(p).containsMatchIn(candidate) }.getOrDefault(false)) {
                        return candidate
                    }
                }
            }
            waiterLatch.await(effectiveTimeout, TimeUnit.MILLISECONDS)
            val matched = waiter.matchedUrl.get()
            if (matched.isNotEmpty()) {
                return matched
            }
        } finally {
            session.urlWaiters.remove(waiter)
        }
        return ""
    }

    fun launch(browserId: String, url: String, timeout: Long = 15000L): String {
        val session = sessions[browserId] ?: return ""
        if (url.isEmpty()) return ""

        // Check if URL is blocked
        for (pattern in session.blockedPatterns) {
            val regex = runCatching { Regex(pattern) }.getOrNull()
            if (regex?.containsMatchIn(url) == true || url.contains(pattern)) {
                return ""
            }
        }

        session.currentUrl = url
        recordAndNotifyUrl(session, url)

        val wv = getOrCreateWebView(session)
        if (wv != null) {
            val loadLatch = CountDownLatch(1)
            session.pageLoadLatch.set(loadLatch)
            runOnUI {
                try {
                    if (session.userAgent.isNotBlank()) {
                        wv.settings.userAgentString = session.userAgent
                    }
                    if (session.cookies.isNotEmpty()) {
                        val cookieManager = CookieManager.getInstance()
                        session.cookies.forEach { (k, v) ->
                            cookieManager.setCookie(url, "$k=$v")
                        }
                    }
                    wv.loadUrl(url)
                } catch (_: Throwable) {
                    session.pageLoadLatch.getAndSet(null)?.countDown()
                }
            }

            // Wait for initial page loading - unblocks immediately when onPageFinished fires!
            loadLatch.await(timeout.coerceIn(1000L, 30000L), TimeUnit.MILLISECONDS)
            session.pageLoadLatch.set(null)

            // Extract outerHTML from WebView
            val htmlLatch = CountDownLatch(1)
            var extractedHtml = ""
            runOnUI {
                try {
                    wv.evaluateJavascript("document.documentElement.outerHTML") { result ->
                        extractedHtml = unwrapJsString(result.orEmpty())
                        htmlLatch.countDown()
                    }
                } catch (_: Throwable) {
                    htmlLatch.countDown()
                }
            }
            htmlLatch.await(3000L, TimeUnit.MILLISECONDS)
            if (extractedHtml.isNotBlank()) {
                session.currentHtml = extractedHtml
                syncCookiesFromWebView(url, session)
                return extractedHtml
            }
        }

        // Fallback to fetchEngine if WebView is unavailable or returned empty
        val engine = fetchEngine
        if (engine != null) {
            val options = JSONObject().apply {
                put("timeout", timeout)
                val headers = JSONObject()
                if (session.userAgent.isNotEmpty()) {
                    headers.put("User-Agent", session.userAgent)
                }
                if (session.cookies.isNotEmpty()) {
                    val cookieStr = session.cookies.entries.joinToString("; ") { "${it.key}=${it.value}" }
                    headers.put("Cookie", cookieStr)
                }
                if (headers.length() > 0) {
                    put("headers", headers)
                }
            }

            val response = engine.executeFetch(url, options.toString())
            val html = response.getBodyString()
            session.currentHtml = html

            // Extract cookies from Set-Cookie headers
            response.headers.forEach { (k, v) ->
                if (k.equals("set-cookie", ignoreCase = true)) {
                    val parts = v.split(";")
                    if (parts.isNotEmpty()) {
                        val kv = parts[0].split("=", limit = 2)
                        if (kv.size == 2) {
                            session.cookies[kv[0].trim()] = kv[1].trim()
                        }
                    }
                }
            }

            // Follow meta-refresh if present
            val metaRefreshMatcher = Pattern.compile(
                """<meta[^>]+http-equiv=["']refresh["'][^>]+content=["']\d+;\s*url=([^"']+)["']""",
                Pattern.CASE_INSENSITIVE
            ).matcher(html)
            if (metaRefreshMatcher.find()) {
                val redirectUrl = metaRefreshMatcher.group(1)?.trim().orEmpty()
                if (redirectUrl.isNotEmpty()) {
                    val resolvedUrl = resolveRelativeUrl(url, redirectUrl)
                    session.requestedUrls.add(resolvedUrl)
                }
            }
            return html
        }

        return session.currentHtml
    }

    fun launchAsync(browserId: String, url: String) {
        val session = sessions[browserId] ?: return
        if (url.isEmpty()) return
        session.currentUrl = url
        recordAndNotifyUrl(session, url)
        val wv = getOrCreateWebView(session)
        if (wv != null) {
            runOnUI {
                try {
                    if (session.userAgent.isNotBlank()) {
                        wv.settings.userAgentString = session.userAgent
                    }
                    wv.loadUrl(url)
                } catch (_: Throwable) {
                    // Ignore async launch errors
                }
            }
        } else {
            launch(browserId, url)
        }
    }

    fun loadHtml(browserId: String, baseUrl: String, html: String, timeout: Long = 10000L) {
        val session = sessions[browserId] ?: return
        session.currentUrl = baseUrl
        session.currentHtml = html
        val wv = getOrCreateWebView(session)
        if (wv != null) {
            val loadLatch = CountDownLatch(1)
            session.pageLoadLatch.set(loadLatch)
            runOnUI {
                try {
                    wv.loadDataWithBaseURL(baseUrl, html, "text/html", "utf-8", baseUrl)
                } catch (_: Throwable) {
                    session.pageLoadLatch.getAndSet(null)?.countDown()
                }
            }
            loadLatch.await(timeout.coerceIn(500L, 20000L), TimeUnit.MILLISECONDS)
            session.pageLoadLatch.set(null)
        }
    }

    fun getVariable(browserId: String, name: String): String {
        val session = sessions[browserId] ?: return ""
        if (name.isEmpty()) return ""

        // 1. Check runtime variables populated via Cache.putVariable()
        session.runtimeVariables[name]?.let { return it }

        // 2. Evaluate window[name] in active WebView
        val wv = session.webView
        if (wv != null) {
            val latch = CountDownLatch(1)
            var evaluated = ""
            runOnUI {
                try {
                    val script = "try { String(window['$name'] || '') } catch (e) { '' }"
                    wv.evaluateJavascript(script) { res ->
                        evaluated = unwrapJsString(res.orEmpty())
                        latch.countDown()
                    }
                } catch (_: Throwable) {
                    latch.countDown()
                }
            }
            latch.await(2000L, TimeUnit.MILLISECONDS)
            if (evaluated.isNotBlank()) return evaluated
        }

        // 3. Regex fallback on static HTML
        val html = session.currentHtml
        if (html.isEmpty()) return ""
        val pattern = Pattern.compile(
            """(?:var|let|const|window\.)\s*${Pattern.quote(name)}\s*=\s*['"]?([^'";\n]+)['"]?""",
            Pattern.CASE_INSENSITIVE
        )
        val matcher = pattern.matcher(html)
        return if (matcher.find()) {
            matcher.group(1)?.trim().orEmpty()
        } else {
            ""
        }
    }

    fun callJs(browserId: String, script: String, timeout: Long = 5000L): String {
        val session = sessions[browserId] ?: return ""
        val wv = session.webView
        if (wv != null) {
            val latch = CountDownLatch(1)
            var evalResult = ""
            runOnUI {
                try {
                    wv.evaluateJavascript(script) { rawResult ->
                        evalResult = unwrapJsString(rawResult.orEmpty())
                        latch.countDown()
                    }
                } catch (_: Throwable) {
                    latch.countDown()
                }
            }
            latch.await(timeout.coerceIn(500L, 120000L), TimeUnit.MILLISECONDS)
            return evalResult
        }

        // Fallback for static stub/testing
        val html = session.currentHtml
        if (script.contains("outerHTML") || script.contains("innerHTML")) {
            return html
        }
        if (script.startsWith("window.") || script.startsWith("document.")) {
            val varName = script.substringAfter("window.").substringAfter("document.").substringBefore(";")
            val variableVal = getVariable(browserId, varName)
            if (variableVal.isNotEmpty()) return variableVal
        }
        return html
    }

    fun html(browserId: String, timeout: Long = 5000L): String {
        val session = sessions[browserId] ?: return ""
        val wv = session.webView
        if (wv != null) {
            val latch = CountDownLatch(1)
            var res = ""
            runOnUI {
                try {
                    wv.evaluateJavascript("document.documentElement.outerHTML") { raw ->
                        res = unwrapJsString(raw.orEmpty())
                        latch.countDown()
                    }
                } catch (_: Throwable) {
                    latch.countDown()
                }
            }
            latch.await(timeout.coerceIn(500L, 10000L), TimeUnit.MILLISECONDS)
            if (res.isNotBlank()) {
                session.currentHtml = res
                return res
            }
        }
        return session.currentHtml
    }

    fun close(browserId: String) {
        val session = sessions.remove(browserId) ?: return
        session.pageLoadLatch.getAndSet(null)?.countDown()
        session.urlWaiters.forEach { it.latch.countDown() }
        session.urlWaiters.clear()
        session.webView?.let { wv ->
            runOnUI {
                runCatching {
                    wv.stopLoading()
                    wv.destroy()
                }
            }
        }
        session.webView = null
    }

    fun cleanUp() {
        sessions.values.forEach { session ->
            session.pageLoadLatch.getAndSet(null)?.countDown()
            session.urlWaiters.forEach { it.latch.countDown() }
            session.urlWaiters.clear()
            session.webView?.let { wv ->
                runOnUI {
                    runCatching {
                        wv.stopLoading()
                        wv.destroy()
                    }
                }
            }
            session.webView = null
        }
        sessions.clear()
    }

    @SuppressLint("SetJavaScriptEnabled", "JavascriptInterface")
    @Suppress("DEPRECATION")
    private fun getOrCreateWebView(session: BrowserSession): WebView? {
        if (session.webView != null) return session.webView
        val effectiveContext = context ?: runCatching { appCtx }.getOrNull() ?: return null
        if (!isMainLooperAvailable()) return null

        val latch = CountDownLatch(1)
        var created: WebView? = null
        runOnUI {
            try {
                val wv = WebView(effectiveContext)
                val settings = wv.settings
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.databaseEnabled = true
                settings.allowFileAccess = true
                settings.allowContentAccess = true
                settings.blockNetworkImage = false
                settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                settings.mediaPlaybackRequiresUserGesture = false
                if (session.userAgent.isNotBlank()) {
                    settings.userAgentString = session.userAgent
                }

                runCatching {
                    val cookieManager = CookieManager.getInstance()
                    cookieManager.setAcceptCookie(true)
                    cookieManager.setAcceptThirdPartyCookies(wv, true)
                }

                val jsBridge = VbookJsBridge(session)
                wv.addJavascriptInterface(jsBridge, "Cache")
                wv.addJavascriptInterface(jsBridge, "_vbookNative")

                wv.webViewClient = object : WebViewClient() {
                    override fun shouldInterceptRequest(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): WebResourceResponse? {
                        val reqUrl = request?.url?.toString() ?: return null
                        recordAndNotifyUrl(session, reqUrl)

                        for (pattern in session.blockedPatterns) {
                            val regex = runCatching { Regex(pattern) }.getOrNull()
                            if (regex?.containsMatchIn(reqUrl) == true || reqUrl.contains(pattern)) {
                                return WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))
                            }
                        }
                        return super.shouldInterceptRequest(view, request)
                    }

                    override fun onLoadResource(view: WebView?, url: String?) {
                        super.onLoadResource(view, url)
                        url?.let { recordAndNotifyUrl(session, it) }
                    }

                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): Boolean {
                        request?.url?.toString()?.let { recordAndNotifyUrl(session, it) }
                        return false
                    }

                    override fun onPageFinished(view: WebView?, url: String?) {
                        super.onPageFinished(view, url)
                        session.currentUrl = url.orEmpty()
                        view?.evaluateJavascript("document.documentElement.outerHTML") { htmlResult ->
                            if (!htmlResult.isNullOrBlank() && htmlResult != "null") {
                                session.currentHtml = unwrapJsString(htmlResult)
                            }
                            syncCookiesFromWebView(session.currentUrl, session)
                            session.pageLoadLatch.getAndSet(null)?.countDown()
                        } ?: run {
                            session.pageLoadLatch.getAndSet(null)?.countDown()
                        }
                    }

                    override fun onReceivedError(
                        view: WebView?,
                        errorCode: Int,
                        description: String?,
                        failingUrl: String?
                    ) {
                        super.onReceivedError(view, errorCode, description, failingUrl)
                        session.pageLoadLatch.getAndSet(null)?.countDown()
                    }

                    override fun onReceivedError(
                        view: WebView?,
                        request: WebResourceRequest?,
                        error: WebResourceError?
                    ) {
                        super.onReceivedError(view, request, error)
                        if (request?.isForMainFrame == true) {
                            session.pageLoadLatch.getAndSet(null)?.countDown()
                        }
                    }

                    override fun onRenderProcessGone(
                        view: WebView?,
                        detail: RenderProcessGoneDetail?
                    ): Boolean {
                        // Prevent the host process from crashing on LDPlayer / Android Emulator
                        runCatching {
                            view?.stopLoading()
                            view?.destroy()
                        }
                        if (session.webView === view) {
                            session.webView = null
                        }
                        session.pageLoadLatch.getAndSet(null)?.countDown()
                        return true
                    }
                }
                created = wv
                session.webView = wv
            } catch (_: Throwable) {
                // In non-Android or unit test environments where WebView factory is not available
            } finally {
                latch.countDown()
            }
        }
        latch.await(2000L, TimeUnit.MILLISECONDS)
        return created
    }

    private fun isMainLooperAvailable(): Boolean {
        return runCatching { Looper.getMainLooper() != null }.getOrDefault(false)
    }

    private fun syncCookiesFromWebView(url: String, session: BrowserSession) {
        runCatching {
            val cookieStr = CookieManager.getInstance().getCookie(url).orEmpty()
            if (cookieStr.isNotBlank()) {
                cookieStr.split(";").forEach { item ->
                    val pair = item.trim().split("=", limit = 2)
                    if (pair.size == 2) {
                        session.cookies[pair[0].trim()] = pair[1].trim()
                    }
                }
            }
        }
    }

    private fun unwrapJsString(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed == "null" || trimmed == "undefined") return ""
        if (trimmed.startsWith("\"") && trimmed.endsWith("\"") && trimmed.length >= 2) {
            return try {
                JSONTokener(trimmed).nextValue().toString()
            } catch (_: Throwable) {
                trimmed.substring(1, trimmed.length - 1)
                    .replace("\\\"", "\"")
                    .replace("\\n", "\n")
                    .replace("\\r", "\r")
                    .replace("\\t", "\t")
                    .replace("\\\\", "\\")
            }
        }
        return trimmed
    }

    private fun resolveRelativeUrl(baseUrl: String, relative: String): String {
        return if (relative.startsWith("http://") || relative.startsWith("https://")) {
            relative
        } else if (relative.startsWith("/")) {
            val uri = runCatching { java.net.URI(baseUrl) }.getOrNull()
            if (uri != null) "${uri.scheme}://${uri.authority}$relative" else relative
        } else {
            val baseWithoutFile = baseUrl.substringBeforeLast("/") + "/"
            baseWithoutFile + relative
        }
    }
}
