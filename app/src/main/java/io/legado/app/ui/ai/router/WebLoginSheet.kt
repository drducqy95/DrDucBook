package io.legado.app.ui.ai.router

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.Color
import android.net.http.SslError
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewFeature
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Refresh
import io.legado.app.ui.widget.components.AppScaffold
import io.legado.app.ui.widget.components.topbar.GlassMediumFlexibleTopAppBar
import io.legado.app.ui.widget.components.topbar.TopBarActionButton
import io.legado.app.ui.widget.components.topbar.TopBarNavigationButton
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import io.legado.app.data.repository.ai.ChatGptWebSessionManager
import io.legado.app.domain.model.AiProtocol
import io.legado.app.ui.widget.components.AppTextField
import io.legado.app.ui.widget.components.modalBottomSheet.AppModalBottomSheet
import io.legado.app.utils.GSON
import io.legado.app.utils.openUrl
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebLoginScreen(
    loginUrl: String,
    protocol: String,
    isAddingAccount: Boolean = false,
    onLoginSuccess: (cookieString: String, isAddingAccount: Boolean) -> Unit,
    onDismissRequest: () -> Unit,
) {
    BackHandler(onBack = onDismissRequest)

    val isGemini = protocol == AiProtocol.GEMINI_WEB
    val isChatGPT = protocol == AiProtocol.CHATGPT_WEB
    val isDeepSeek = protocol == AiProtocol.DEEPSEEK_WEB || protocol == "deepseek_web"
    val isQwen = protocol == AiProtocol.QWEN_WEB
    val providerName = when (protocol) {
        AiProtocol.GEMINI_WEB -> "Gemini Web"
        AiProtocol.CHATGPT_WEB -> "ChatGPT Web"
        AiProtocol.DEEPSEEK_WEB -> "DeepSeek Web"
        AiProtocol.QWEN_WEB -> "Qwen Web"
        else -> if (protocol.contains("gemini", true)) "Gemini Web" else "ChatGPT Web"
    }

    val configuration = LocalConfiguration.current
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    var addingAsNewAccount by remember(isAddingAccount) { mutableStateOf(isAddingAccount) }
    var selectedTab by remember { mutableIntStateOf(if (isGemini) 1 else 0) }
    var manualCookieText by remember { mutableStateOf("") }
    var capturedCookie by remember { mutableStateOf<String?>(null) }
    var capturedToken by remember { mutableStateOf<String?>(null) }
    var capturedSnlm0e by remember { mutableStateOf<String?>(null) }
    var capturedBl by remember { mutableStateOf<String?>(null) }
    var capturedAccountEmail by remember { mutableStateOf<String?>(null) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var currentUrl by remember { mutableStateOf(loginUrl) }
    var webViewInstance by remember { mutableStateOf<WebView?>(null) }
    var isTestingToken by remember { mutableStateOf(false) }
    var tokenTestResult by remember { mutableStateOf<String?>(null) }

    fun triggerSessionScan(webView: WebView?, pageUrl: String) {
        val cm = CookieManager.getInstance()
        val cookies = cm.getCookie(pageUrl) ?: cm.getCookie(loginUrl).orEmpty()
        if (cookies.isNotBlank()) {
            capturedCookie = cookies
            if (!isGemini && !isChatGPT && !isDeepSeek && capturedToken == null) {
                statusMessage = "✅ Đã nhận diện phiên Cookie ($providerName)"
            }
        }

        if (isGemini) {
            val script = """
            (function() {
                try {
                    var wiz = window.WIZ_global_data;
                    if (wiz && wiz.SNlM0e) {
                        return JSON.stringify({
                            snlm0e: wiz.SNlM0e,
                            bl: wiz.cfb2h || ""
                        });
                    }
                } catch (e) {}
                return "";
            })();
            """.trimIndent()
            webView?.evaluateJavascript(script) { rawResult ->
                val unescaped = rawResult?.trim('"')?.replace("\\\"", "\"")
                if (!unescaped.isNullOrBlank() && unescaped != "null" && unescaped != "\"\"") {
                    val json = runCatching { GSON.fromJson(unescaped, JsonObject::class.java) }.getOrNull()
                    val sn = json?.get("snlm0e")?.asString
                    val bl = json?.get("bl")?.asString
                    if (!sn.isNullOrBlank()) {
                        capturedSnlm0e = sn
                        capturedBl = bl
                        if (cookies.contains("__Secure-1PSID")) {
                            statusMessage = "✅ Đã nhận diện phiên đăng nhập Gemini (__Secure-1PSID & SNlM0e)"
                        }
                    }
                }
            }
        } else if (isChatGPT) {
            val script = """
            (function() {
                try {
                    return window.__chatgpt_session_json || "";
                } catch (e) { return ""; }
            })();
            """.trimIndent()
            webView?.evaluateJavascript(script) { rawResult ->
                val unescaped = rawResult?.trim('"')?.replace("\\\"", "\"")?.replace("\\\\", "\\")
                if (!unescaped.isNullOrBlank() && unescaped != "null" && unescaped != "\"\"") {
                    val json = runCatching { GSON.fromJson(unescaped, JsonObject::class.java) }.getOrNull()
                    val token = json?.get("accessToken")?.asString
                    val email = json?.get("email")?.asString.orEmpty()
                    if (!token.isNullOrBlank()) {
                        capturedToken = token
                        capturedAccountEmail = email
                        statusMessage = if (email.isNotBlank()) {
                            "✅ Đã nhận diện ChatGPT Access Token ($email)"
                        } else {
                            "✅ Đã nhận diện ChatGPT Access Token (JWT)"
                        }
                    }
                }
            }

            // Probe /api/auth/session if on chatgpt.com
            if (pageUrl.contains("chatgpt.com")) {
                val directFetchScript = """
                (function() {
                    fetch('/api/auth/session')
                        .then(function(r) { return r.json(); })
                        .then(function(d) {
                            if (d && d.accessToken) {
                                window.__chatgpt_session_json = JSON.stringify({
                                    accessToken: d.accessToken,
                                    email: (d.user && d.user.email) || ""
                                });
                            }
                        })
                        .catch(function() {});
                })();
                """.trimIndent()
                webView?.evaluateJavascript(directFetchScript, null)
            }
        } else if (isDeepSeek) {
            val script = """
            (function() {
                try {
                    var ut = localStorage.getItem('userToken');
                    if (ut) {
                        try {
                            var parsed = JSON.parse(ut);
                            return parsed.value || parsed.token || ut;
                        } catch(e) {
                            return ut;
                        }
                    }
                    var t = localStorage.getItem('token') || localStorage.getItem('auth_token') || localStorage.getItem('d_token');
                    if (t) return t;
                } catch(e) {}
                return "";
            })();
            """.trimIndent()
            webView?.evaluateJavascript(script) { rawResult ->
                var unescaped = rawResult?.trim('"')?.replace("\\\"", "\"")?.replace("\\\\", "\\")
                if (!unescaped.isNullOrBlank() && unescaped != "null" && unescaped != "\"\"" && !unescaped.contains("\"value\":null")) {
                    if (unescaped.startsWith("{") && unescaped.contains("\"value\":")) {
                        val m = Regex(""""value"\s*:\s*"([^"]+)"""").find(unescaped)
                        if (m != null) unescaped = m.groupValues[1]
                    }
                    if (unescaped.isNotBlank() && !unescaped.startsWith("{") && unescaped != "null") {
                        capturedToken = unescaped
                        statusMessage = "✅ Đã nhận diện DeepSeek User Token!"
                    }
                }
            }
            val cm = CookieManager.getInstance()
            val dsCookies = cm.getCookie(pageUrl) ?: cm.getCookie(loginUrl) ?: cm.getCookie("https://chat.deepseek.com").orEmpty()
            if (capturedToken == null && dsCookies.isNotBlank()) {
                val match = Regex("""(?:^|;\s*)(?:ds_user_token|userToken)=([^;]+)""").find(dsCookies)
                if (match != null) {
                    val candidate = match.groupValues[1].trim()
                    if (candidate.isNotBlank() && candidate != "null" && !candidate.contains("\"value\":null")) {
                        capturedToken = candidate
                        statusMessage = "✅ Đã nhận diện DeepSeek User Token từ Cookie!"
                    }
                }
            }
        } else if (isQwen) {
            val script = """
            (function() {
                try {
                    var t = localStorage.getItem('token') || localStorage.getItem('qwen_token') || localStorage.getItem('user_token');
                    if (t) return t;
                    var cookies = document.cookie;
                    var m = cookies.match(/(?:^|;\s*)token=([^;]+)/);
                    if (m) return m[1];
                } catch(e) {}
                return "";
            })();
            """.trimIndent()
            webView?.evaluateJavascript(script) { rawResult ->
                val unescaped = rawResult?.trim('"')?.replace("\\\"", "\"")?.replace("\\\\", "\\")
                if (!unescaped.isNullOrBlank() && unescaped != "null" && unescaped != "\"\"") {
                    capturedToken = unescaped
                    statusMessage = "✅ Đã nhận diện Qwen Web Token!"
                } else {
                    val cm = CookieManager.getInstance()
                    val cookieStr = cm.getCookie("https://chat.qwen.ai").orEmpty()
                    val m = Regex("""(?:^|;\s*)token=([^;]+)""").find(cookieStr)
                    if (m != null) {
                        capturedToken = m.groupValues[1].trim()
                        statusMessage = "✅ Đã nhận diện Qwen Web Token từ Cookie!"
                    }
                }
                val cm = CookieManager.getInstance()
                val currentCookies = cm.getCookie(pageUrl).orEmpty()
                val chatCookies = cm.getCookie("https://chat.qwen.ai").orEmpty()
                if (currentCookies.contains("x5sec=") || chatCookies.contains("x5sec=")) {
                    statusMessage = "✅ Đã vượt qua Captcha & nhận diện phiên Qwen Web!"
                    capturedCookie = if (currentCookies.isNotBlank()) currentCookies else chatCookies
                }
            }
        }
    }

    LaunchedEffect(currentUrl) {
        if (isQwen && currentUrl.contains("punish")) {
            while (isActive) {
                delay(1200L)
                webViewInstance?.let { wb ->
                    triggerSessionScan(wb, currentUrl)
                }
            }
        }
    }

    val hasCapturedSession = when {
        isGemini -> !capturedCookie.isNullOrBlank() && (capturedCookie!!.contains("__Secure-1PSID") || !capturedSnlm0e.isNullOrBlank())
        isChatGPT -> !capturedToken.isNullOrBlank()
        isDeepSeek || isQwen -> !capturedToken.isNullOrBlank() || !capturedCookie.isNullOrBlank()
        else -> !capturedCookie.isNullOrBlank() || !capturedToken.isNullOrBlank()
    }

    LaunchedEffect(selectedTab, capturedToken, capturedCookie) {
        if (selectedTab == 0 && (isChatGPT || isDeepSeek || isQwen) && !hasCapturedSession) {
            while (isActive && !hasCapturedSession) {
                delay(2000L)
                webViewInstance?.let { wb ->
                    triggerSessionScan(wb, currentUrl)
                }
            }
        }
    }

    fun applyCapturedSession() {
        if (isGemini) {
            val cm = CookieManager.getInstance()
            val fullCookies = cm.getCookie(currentUrl) ?: cm.getCookie(loginUrl) ?: capturedCookie.orEmpty()
            val finalPayload = if (!capturedSnlm0e.isNullOrBlank()) {
                val json = JsonObject().apply {
                    addProperty("cookie", fullCookies)
                    addProperty("snlm0e", capturedSnlm0e)
                    addProperty("bl", capturedBl.orEmpty())
                }
                json.toString()
            } else {
                fullCookies
            }
            onLoginSuccess(finalPayload, addingAsNewAccount)
            onDismissRequest()
        } else if (isQwen) {
            val cm = CookieManager.getInstance()
            val chatCookies = cm.getCookie("https://chat.qwen.ai").orEmpty()
            val authCookies = cm.getCookie("https://auth.qwen.ai").orEmpty()
            val qwenCookies = cm.getCookie("https://qwen.ai").orEmpty()
            val currentCookies = cm.getCookie(currentUrl).orEmpty()
            val rawCombined = listOf(chatCookies, authCookies, qwenCookies, currentCookies, capturedCookie.orEmpty())
                .filter { it.isNotBlank() }
                .joinToString("; ")

            val cookieMap = io.legado.app.data.repository.ai.QwenWebHandler.deduplicateCookies(rawCombined)
            val combinedCookies = cookieMap.entries.joinToString("; ") { "${it.key}=${it.value}" }

            var token = capturedToken?.trim().orEmpty()
            if (token.isBlank()) {
                token = cookieMap["token"].orEmpty()
            }

            val json = JsonObject().apply {
                if (token.isNotBlank()) addProperty("token", token)
                if (combinedCookies.isNotBlank()) addProperty("cookie", combinedCookies)
            }
            val finalPayload = if (json.size() > 0) json.toString() else token.ifBlank { combinedCookies }
            if (finalPayload.isNotBlank()) {
                onLoginSuccess(finalPayload, addingAsNewAccount)
                onDismissRequest()
            }
        } else if (isChatGPT || isDeepSeek) {
            val finalCredential = capturedToken?.takeIf { it.isNotBlank() } ?: capturedCookie.orEmpty()
            if (finalCredential.isNotBlank()) {
                onLoginSuccess(finalCredential, addingAsNewAccount)
                onDismissRequest()
            }
        } else {
            val cm = CookieManager.getInstance()
            val fullCookies = cm.getCookie(currentUrl) ?: cm.getCookie(loginUrl) ?: capturedCookie.orEmpty()
            val finalCredential = capturedToken?.takeIf { it.isNotBlank() } ?: fullCookies
            if (finalCredential.isNotBlank()) {
                onLoginSuccess(finalCredential, addingAsNewAccount)
                onDismissRequest()
            }
        }
    }

    AppScaffold(
        topBar = {
            GlassMediumFlexibleTopAppBar(
                title = "Đăng nhập $providerName",
                subtitle = runCatching { java.net.URI(currentUrl).host }.getOrNull() ?: providerName,
                navigationIcon = {
                    TopBarNavigationButton(onClick = onDismissRequest)
                },
                actions = {
                    TopBarActionButton(
                        onClick = { webViewInstance?.reload() },
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Tải lại",
                    )
                    TopBarActionButton(
                        onClick = { context.openUrl(currentUrl) },
                        imageVector = Icons.Default.OpenInBrowser,
                        contentDescription = "Mở Chrome",
                    )
                },
            )
        },
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = paddingValues.calculateTopPadding()),
        ) {
            if (addingAsNewAccount) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "➕ Chế độ: Thêm tài khoản mới vào pool ($providerName)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    )
                }
            }

            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("🌐 Trình duyệt đăng nhập") },
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("📋 Dán Cookie / Token") },
                )
            }

            if (selectedTab == 0) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    if (isLoading) {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }

                    // Compact Tip / Shortcut Bar
                    Surface(
                        color = if (isGemini) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.15f)
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = if (isGemini) "💡 Dùng Zero-Auth hoặc mở Chrome lấy Cookie"
                                       else if (isChatGPT) "💡 Đăng nhập tài khoản hoặc mở Chrome lấy Token"
                                       else if (isQwen && currentUrl.contains("punish")) "👉 Kéo thanh trượt để xác minh không phải robot!"
                                       else "💡 Đăng nhập để tự động nhận diện phiên",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isQwen && currentUrl.contains("punish")) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                            )
                            if (isGemini) {
                                TextButton(
                                    onClick = {
                                        onLoginSuccess("", false)
                                        onDismissRequest()
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                ) {
                                    Text("⚡ Zero-Auth")
                                }
                            }
                            if (isQwen) {
                                var isProbingWaf by remember { mutableStateOf(false) }
                                TextButton(
                                    onClick = {
                                        coroutineScope.launch {
                                            isProbingWaf = true
                                            statusMessage = "⏳ Đang kết nối WAF để lấy mảnh ghép Captcha..."
                                            val punishUrl = io.legado.app.data.repository.ai.QwenWebHandler.obtainFreshPunishUrl()
                                            isProbingWaf = false
                                            if (punishUrl != null) {
                                                currentUrl = punishUrl
                                                webViewInstance?.loadUrl(punishUrl)
                                                statusMessage = "👉 Hãy kéo thanh trượt để xác minh!"
                                            } else {
                                                statusMessage = "✅ Phiên Qwen Web bình thường, không bị WAF chặn."
                                            }
                                        }
                                    },
                                    enabled = !isProbingWaf,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                ) {
                                    if (isProbingWaf) {
                                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                                    } else {
                                        Text("🧩 Vượt Captcha")
                                    }
                                }
                            }
                            TextButton(
                                onClick = { selectedTab = 1 },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            ) {
                                Text("Dán Token 👉")
                            }
                        }
                    }

                    // Browser viewport taking 100% of remaining height
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                WebView(ctx).apply {
                                    layoutParams = ViewGroup.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                    )
                                    setBackgroundColor(Color.WHITE)
                                    setLayerType(View.LAYER_TYPE_NONE, null)

                                    setOnTouchListener { v, _ ->
                                        v.parent?.requestDisallowInterceptTouchEvent(true)
                                        false
                                    }

                                    val cm = CookieManager.getInstance()
                                    cm.setAcceptCookie(true)
                                    cm.setAcceptThirdPartyCookies(this, true)

                                    settings.apply {
                                        javaScriptEnabled = true
                                        domStorageEnabled = true
                                        databaseEnabled = true
                                        useWideViewPort = true
                                        loadWithOverviewMode = true
                                        javaScriptCanOpenWindowsAutomatically = true
                                        setSupportMultipleWindows(false)
                                        cacheMode = WebSettings.LOAD_DEFAULT
                                        mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW

                                        val defaultUa = userAgentString
                                        userAgentString = defaultUa
                                            .replace("; wv", "")
                                            .replace("Version/4.0 ", "")
                                    }

                                    if (WebViewFeature.isFeatureSupported(WebViewFeature.REQUESTED_WITH_HEADER_ALLOW_LIST)) {
                                        WebSettingsCompat.setRequestedWithHeaderOriginAllowList(settings, emptySet())
                                    }

                                    webChromeClient = object : WebChromeClient() {
                                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                            isLoading = newProgress < 100
                                        }
                                    }

                                    webViewClient = object : WebViewClient() {
                                        override fun shouldOverrideUrlLoading(
                                            view: WebView?,
                                            request: WebResourceRequest?,
                                        ): Boolean {
                                            val url = request?.url?.toString() ?: return false
                                            if (url.startsWith("http://") || url.startsWith("https://")) {
                                                return false
                                            }
                                            runCatching { context.openUrl(url) }
                                            return true
                                        }

                                        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                            isLoading = true
                                            url?.let { currentUrl = it }
                                        }

                                        override fun onPageFinished(view: WebView?, url: String?) {
                                            isLoading = false
                                            url?.let { pageUrl ->
                                                currentUrl = pageUrl
                                                triggerSessionScan(view, pageUrl)

                                                if (isChatGPT) {
                                                    view?.evaluateJavascript(
                                                        "(function() { return document.body ? (document.body.innerText || document.body.textContent) : ''; })();"
                                                    ) { body ->
                                                        val unescaped = body?.trim('"')
                                                            ?.replace("\\\"", "\"")
                                                            ?.replace("\\\\", "\\")
                                                            ?.replace("\\n", "\n")
                                                            ?.replace("\\r", "")
                                                            .orEmpty()
                                                        val token = ChatGptWebSessionManager.extractJwt(unescaped)
                                                        if (token != null) {
                                                            capturedToken = token
                                                            statusMessage = "✅ Đã nhận diện ChatGPT Access Token (JWT)!"
                                                        }
                                                    }

                                                    val pollScript = """
                                                    (function() {
                                                        if (window.__legado_chatgpt_poll) return;
                                                        function poll() {
                                                            fetch('/api/auth/session')
                                                                .then(function(r) { return r.json(); })
                                                                .then(function(d) {
                                                                    if (d && d.accessToken) {
                                                                        window.__chatgpt_session_json = JSON.stringify({
                                                                            accessToken: d.accessToken,
                                                                            email: (d.user && d.user.email) || ""
                                                                        });
                                                                    }
                                                                })
                                                                .catch(function() {});
                                                        }
                                                        poll();
                                                        window.__legado_chatgpt_poll = setInterval(poll, 2500);
                                                    })();
                                                    """.trimIndent()
                                                    view?.evaluateJavascript(pollScript, null)
                                                }
                                            }
                                        }

                                        override fun onReceivedSslError(
                                            view: WebView?,
                                            handler: SslErrorHandler?,
                                            error: SslError?,
                                        ) {
                                            handler?.proceed()
                                        }

                                        override fun onReceivedError(
                                            view: WebView?,
                                            request: WebResourceRequest?,
                                            error: WebResourceError?,
                                        ) {
                                            if (request?.isForMainFrame == true) {
                                                val desc = error?.description?.toString() ?: "Lỗi mạng"
                                                statusMessage = "⚠️ Không thể tải trang: $desc (Bấm 🔄 Tải lại hoặc dùng tab Dán Token)"
                                            }
                                        }
                                    }
                                    webViewInstance = this
                                    loadUrl(loginUrl)
                                }
                            },
                            onRelease = { webView ->
                                webView.stopLoading()
                                webView.destroy()
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    // Bottom Bar with Elevation
                    Surface(
                        tonalElevation = 6.dp,
                        shadowElevation = 6.dp,
                        color = if (hasCapturedSession) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = statusMessage
                                        ?: if (hasCapturedSession) "✅ Đã nhận diện phiên!"
                                        else "⏳ Đang duyệt $providerName...",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (hasCapturedSession) MaterialTheme.colorScheme.onPrimaryContainer
                                            else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                )
                                capturedAccountEmail?.takeIf { it.isNotBlank() }?.let { email ->
                                    Text(
                                        text = "👤 $email",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (hasCapturedSession) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { triggerSessionScan(webViewInstance, currentUrl) },
                                ) {
                                    Text("🔍 Quét")
                                }
                                Button(
                                    onClick = { applyCapturedSession() },
                                    enabled = hasCapturedSession,
                                ) {
                                    Text("💾 Lưu & Sử dụng")
                                }
                            }
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = when {
                                    isGemini -> "📌 Hướng dẫn kết nối Gemini Web (nhanh gọn):"
                                    isChatGPT -> "📌 Hướng dẫn kết nối ChatGPT Web:"
                                    isDeepSeek -> "📌 Hướng dẫn kết nối DeepSeek Web & API:"
                                    isQwen -> "📌 Hướng dẫn kết nối Qwen Web (chat.qwen.ai):"
                                    else -> "📌 Hướng dẫn kết nối $providerName:"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            when {
                                isGemini -> {
                                    Text(
                                        text = "📱 CÁCH 1 (Trên điện thoại - Không cần F12):\n" +
                                               "1. Bấm nút '📑 1. Chép Bookmarklet' bên dưới.\n" +
                                               "2. Bấm '🌐 2. Mở Gemini' trên Chrome đã đăng nhập Google.\n" +
                                               "3. Tạo 1 Dấu trang (Bookmark) trên Chrome, đặt tên là 'cookie' và dán mã vừa sao chép vào ô URL.\n" +
                                               "4. Tại trang Gemini, chạm vào thanh địa chỉ Chrome, gõ 'cookie' và chạm vào Dấu trang -> Cookie & Token sẽ được tự động copy!\n" +
                                               "5. Quay lại đây bấm '📋 Dán từ Clipboard' rồi bấm 'Áp dụng & Lưu'.\n\n" +
                                               "📱 CÁCH 2 (Dùng tiện ích): Mở Kiwi Browser / Firefox Android -> Cài Cookie-Editor -> Xuất JSON -> Dán vào đây.\n\n" +
                                               "💻 CÁCH 3 (Cho máy tính PC): Bấm '💻 Chép lệnh PC' -> Mở F12 (Console) trên Chrome -> Dán và nhấn Enter.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                isChatGPT -> {
                                    Text(
                                        text = "1. Bấm '🌐 1. Mở ChatGPT' để đăng nhập trên Chrome/Edge (hỗ trợ cả đăng nhập bằng Google).\n" +
                                               "2. Bấm '🔑 2. Lấy Token' để mở trang session.\n" +
                                               "3. TRÊN CHROME: Chạm giữ màn hình -> Bấm menu (⋮) -> Chọn 'Chọn tất cả' (Select All) -> 'Sao chép' (Copy).\n" +
                                               "4. Quay lại đây bấm '📋 Dán từ Clipboard' -> Hệ thống tự bóc tách Access Token!",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                isDeepSeek -> {
                                    Text(
                                        text = "1. CÁCH 1 (Đăng nhập Web): Đăng nhập trực tiếp tại tab Trình duyệt, app sẽ tự quét User Token từ LocalStorage.\n" +
                                               "2. CÁCH 2 (Dùng API Key): Lấy API Key từ platform.deepseek.com (bắt đầu bằng sk-...) dán vào đây, app sẽ tự động kết nối qua api.deepseek.com.\n" +
                                               "3. CÁCH 3 (Dán Token/Cookie): Dán chuỗi Bearer Token hoặc Cookie vào ô bên dưới rồi bấm Lưu.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                isQwen -> {
                                    Text(
                                        text = "1. CÁCH 1 (Đăng nhập Web): Đăng nhập trực tiếp tại tab Trình duyệt, app sẽ tự động quét Token từ LocalStorage.\n" +
                                               "2. CÁCH 2 (Dán Token/Cookie): Lấy Token phiên từ F12 (Application -> LocalStorage -> token hoặc Cookie token) trên chat.qwen.ai dán vào khung bên dưới rồi bấm Lưu.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                else -> {
                                    Text(
                                        text = "Dán chuỗi Cookie hoặc Token phiên của $providerName vào khung bên dưới rồi bấm 'Áp dụng & Lưu'.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }

                    when {
                        isChatGPT -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    modifier = Modifier.weight(1f),
                                    onClick = { context.openUrl("https://chatgpt.com") },
                                ) {
                                    Text("🌐 1. Mở ChatGPT")
                                }
                                OutlinedButton(
                                    modifier = Modifier.weight(1f),
                                    onClick = { context.openUrl("https://chatgpt.com/api/auth/session") },
                                ) {
                                    Text("🔑 2. Lấy Token")
                                }
                            }
                        }
                        isGemini -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    modifier = Modifier.weight(1.2f),
                                    onClick = {
                                        val bookmarklet = """javascript:(function(){var c=document.cookie;var w=window.WIZ_global_data||{};var d=JSON.stringify({cookie:c,snlm0e:w.SNlM0e||"",bl:w.cfb2h||""});if(navigator.clipboard&&navigator.clipboard.writeText){navigator.clipboard.writeText(d).then(function(){alert("✅ Đã sao chép Cookie & Token Gemini vào bộ nhớ tạm! Hãy quay lại DrDucBook và bấm Dán.");}).catch(function(){prompt("Sao chép đoạn mã này:",d);});}else{prompt("Sao chép đoạn mã này:",d);}})();"""
                                        clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(bookmarklet))
                                    },
                                ) {
                                    Text("📑 1. Chép Bookmarklet")
                                }
                                OutlinedButton(
                                    modifier = Modifier.weight(1f),
                                    onClick = { context.openUrl("https://gemini.google.com/app") },
                                ) {
                                    Text("🌐 2. Mở Gemini")
                                }
                            }
                        }
                        isDeepSeek -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    modifier = Modifier.weight(1f),
                                    onClick = { context.openUrl("https://chat.deepseek.com") },
                                ) {
                                    Text("🌐 Mở DeepSeek Web")
                                }
                                OutlinedButton(
                                    modifier = Modifier.weight(1.2f),
                                    onClick = { context.openUrl("https://platform.deepseek.com/api_keys") },
                                ) {
                                    Text("🔑 Lấy Key (sk-...)")
                                }
                            }
                        }
                        isQwen -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    modifier = Modifier.weight(1f),
                                    onClick = { context.openUrl("https://chat.qwen.ai") },
                                ) {
                                    Text("🌐 Mở chat.qwen.ai")
                                }
                                Button(
                                    modifier = Modifier.weight(1.2f),
                                    onClick = {
                                        coroutineScope.launch {
                                            statusMessage = "⏳ Đang lấy link Captcha..."
                                            val pUrl = io.legado.app.data.repository.ai.QwenWebHandler.obtainFreshPunishUrl()
                                            if (pUrl != null) {
                                                context.openUrl(pUrl)
                                            } else {
                                                context.openUrl("https://chat.qwen.ai")
                                            }
                                        }
                                    },
                                ) {
                                    Text("🧩 Trượt trên Chrome")
                                }
                            }
                        }
                    }

                    val filePickerIoScope = androidx.compose.runtime.rememberCoroutineScope()
                    val jsonFilePickerLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
                        contract = androidx.activity.result.contract.ActivityResultContracts.GetContent()
                    ) { uri ->
                        if (uri != null) {
                            filePickerIoScope.launch {
                                runCatching {
                                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                        context.contentResolver.openInputStream(uri)?.use { stream ->
                                            stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                                        }
                                    }
                                }.onSuccess { text ->
                                    if (!text.isNullOrBlank()) {
                                        manualCookieText = text.trim()
                                        tokenTestResult = "Đã nạp file thành công (${text.length} ký tự)"
                                    }
                                }.onFailure { err ->
                                    tokenTestResult = "Lỗi đọc file: ${err.localizedMessage}"
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            modifier = Modifier.weight(1.3f),
                            onClick = {
                                clipboardManager.getText()?.text?.let { text ->
                                    if (text.isNotBlank()) {
                                        manualCookieText = text.trim()
                                        tokenTestResult = null
                                    }
                                }
                            },
                        ) {
                            Text("📋 Dán Clipboard")
                        }
                        OutlinedButton(
                            modifier = Modifier.weight(1.3f),
                            onClick = {
                                jsonFilePickerLauncher.launch("*/*")
                            },
                        ) {
                            Text("📁 Chọn Tệp JSON")
                        }
                        OutlinedButton(
                            modifier = Modifier.weight(0.8f),
                            onClick = {
                                manualCookieText = ""
                                tokenTestResult = null
                            },
                        ) {
                            Text("🗑️ Xóa")
                        }
                    }

                    val isTruncated = remember(manualCookieText, isChatGPT) {
                        isChatGPT && ChatGptWebSessionManager.isJwtTruncated(manualCookieText)
                    }
                    val validJwt = remember(manualCookieText, isChatGPT) {
                        if (isChatGPT) ChatGptWebSessionManager.extractJwt(manualCookieText) else null
                    }
                    val jwtInfo = remember(validJwt) {
                        validJwt?.let { parseJwtInfo(it) }
                    }
                    val isDeepSeekKey = remember(manualCookieText, isDeepSeek) {
                        isDeepSeek && manualCookieText.trim().startsWith("sk-")
                    }

                    if (isChatGPT && validJwt != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "🟢 Access Token ChatGPT hợp lệ (JWT)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                jwtInfo?.email?.let { email ->
                                    Text(
                                        text = "👤 Tài khoản: $email",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                jwtInfo?.expiresAt?.let { expSec ->
                                    val expDateStr = formatExpDate(expSec)
                                    val remainingText = if (jwtInfo.isExpired) {
                                        "🔴 Đã hết hạn!"
                                    } else {
                                        val days = (jwtInfo.expiresInHours ?: 0) / 24
                                        val hours = (jwtInfo.expiresInHours ?: 0) % 24
                                        "🟢 Còn $days ngày $hours giờ"
                                    }
                                    Text(
                                        text = "⏳ Hạn dùng: $expDateStr ($remainingText)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    } else if (isChatGPT && isTruncated) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.7f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "⚠️ Access Token bị cắt ngắn khi sao chép trên điện thoại (thiếu phần đuôi/chữ ký)!\n" +
                                       "👉 Vui lòng mở lại Chrome -> Chạm giữ màn hình -> Chọn menu (⋮) -> 'Chọn tất cả' (Select All) -> 'Sao chép' rồi bấm Dán lại.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    } else if (isDeepSeek && isDeepSeekKey) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "🟢 DeepSeek API Key (sk-...) hợp lệ\n👉 App sẽ tự động kết nối qua api.deepseek.com bảo đảm siêu mượt và không bị chặn Web WAF.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }

                    AppTextField(
                        value = manualCookieText,
                        onValueChange = {
                            manualCookieText = it
                            tokenTestResult = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = when {
                            isGemini -> "Google Cookie (__Secure-1PSID hoặc JSON)"
                            isChatGPT -> "Access Token (eyJ...) hoặc JSON Session"
                            isDeepSeek -> "User Token, Bearer Token hoặc API Key (sk-...)"
                            else -> "Token / Cookie phiên đăng nhập"
                        },
                        minLines = 3,
                        maxLines = 6,
                    )

                    if (isChatGPT && validJwt != null) {
                        OutlinedButton(
                            onClick = {
                                isTestingToken = true
                                tokenTestResult = "Đang kiểm tra kết nối tới ChatGPT..."
                                coroutineScope.launch(Dispatchers.IO) {
                                    val res = ChatGptWebSessionManager.testAccessToken(validJwt)
                                    withContext(Dispatchers.Main) {
                                        isTestingToken = false
                                        tokenTestResult = res
                                    }
                                }
                            },
                            enabled = !isTestingToken,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            if (isTestingToken) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Text("  Đang kiểm tra...")
                            } else {
                                Text("⚡ Kiểm tra kết nối token")
                            }
                        }
                    }

                    if (tokenTestResult != null) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = tokenTestResult.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                    }

                    Button(
                        onClick = {
                            val text = manualCookieText.trim()
                            if (text.isNotBlank()) {
                                val resolved = io.legado.app.utils.CookieJsonParser.resolveCredentialForProtocol(protocol, text) ?: text
                                if (isChatGPT) {
                                    val directJwt = ChatGptWebSessionManager.extractJwt(resolved)
                                        ?: ChatGptWebSessionManager.extractJwt(text)
                                    if (directJwt != null) {
                                        onLoginSuccess(directJwt, addingAsNewAccount)
                                        onDismissRequest()
                                    } else if (resolved.contains("__Secure-next-auth.session-token") || resolved.contains("=") || text.startsWith("[")) {
                                        val cm = CookieManager.getInstance()
                                        cm.setAcceptCookie(true)
                                        val pairs = if (text.startsWith("[")) {
                                            runCatching {
                                                val arr = GSON.fromJson(text, JsonArray::class.java)
                                                arr.mapNotNull {
                                                    val obj = it.asJsonObject
                                                    val n = obj.get("name")?.asString
                                                    val v = obj.get("value")?.asString
                                                    if (!n.isNullOrBlank() && v != null) "$n=$v" else null
                                                }
                                            }.getOrDefault(emptyList())
                                        } else {
                                            resolved.split(";")
                                        }
                                        for (p in pairs) {
                                            val tr = p.trim()
                                            if (tr.isNotBlank()) cm.setCookie("https://chatgpt.com", tr)
                                        }
                                        cm.flush()
                                        // Áp dụng cookie trực tiếp vào session mà không bị chặn bởi Cloudflare WebView
                                        onLoginSuccess(resolved, addingAsNewAccount)
                                        onDismissRequest()
                                    } else {
                                        onLoginSuccess(resolved, addingAsNewAccount)
                                        onDismissRequest()
                                    }
                                } else {
                                    onLoginSuccess(resolved, addingAsNewAccount)
                                    onDismissRequest()
                                }
                            }
                        },
                        enabled = manualCookieText.isNotBlank() && !isTruncated,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(if (addingAsNewAccount) "💾 Lưu tài khoản mới vào pool" else "Áp dụng & Lưu")
                    }

                    if (isGemini) {
                        OutlinedButton(
                            onClick = {
                                onLoginSuccess("", false)
                                onDismissRequest()
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("⚡ Dùng Chế độ Miễn phí (Không cần Cookie)")
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun WebLoginSheet(
    show: Boolean,
    loginUrl: String,
    protocol: String,
    isAddingAccount: Boolean = false,
    onLoginSuccess: (cookieString: String, isAddingAccount: Boolean) -> Unit,
    onDismissRequest: () -> Unit,
) {
    if (!show) return
    WebLoginScreen(
        loginUrl = loginUrl,
        protocol = protocol,
        isAddingAccount = isAddingAccount,
        onLoginSuccess = onLoginSuccess,
        onDismissRequest = onDismissRequest,
    )
}

private data class JwtInfo(
    val email: String?,
    val expiresAt: Long?,
    val isExpired: Boolean,
    val expiresInHours: Long?,
)

private fun parseJwtInfo(jwt: String): JwtInfo? {
    return runCatching {
        val parts = jwt.trim().split(".")
        if (parts.size < 2) return null
        val payloadBytes = android.util.Base64.decode(
            parts[1],
            android.util.Base64.URL_SAFE or android.util.Base64.NO_PADDING or android.util.Base64.NO_WRAP
        )
        val jsonStr = String(payloadBytes, Charsets.UTF_8)
        val json = GSON.fromJson(jsonStr, JsonObject::class.java)

        val email = json.get("email")?.asString
            ?: json.getAsJsonObject("https://api.openai.com/profile")?.get("email")?.asString
            ?: json.getAsJsonObject("user")?.get("email")?.asString

        val exp = json.get("exp")?.asLong
        val isExpired = if (exp != null) (exp * 1000L) < System.currentTimeMillis() else false
        val remainingHours = if (exp != null && !isExpired) {
            ((exp * 1000L - System.currentTimeMillis()) / (1000L * 60 * 60)).coerceAtLeast(0)
        } else null

        JwtInfo(
            email = email,
            expiresAt = exp,
            isExpired = isExpired,
            expiresInHours = remainingHours,
        )
    }.getOrNull()
}

private fun formatExpDate(expTimestampSeconds: Long): String {
    val sdf = java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.getDefault())
    return sdf.format(java.util.Date(expTimestampSeconds * 1000L))
}

