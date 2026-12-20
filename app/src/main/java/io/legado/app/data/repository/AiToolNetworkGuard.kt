package io.legado.app.data.repository

import okhttp3.ResponseBody
import org.jsoup.Jsoup
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.InetAddress
import java.net.URI
import java.nio.charset.StandardCharsets

internal data class InternetPageContent(
    val title: String,
    val description: String,
    val text: String,
    val truncated: Boolean,
)

internal data class InternetBodyPreview(
    val text: String,
    val truncated: Boolean,
)

private val AGENT_VBOOK_IPV4_LITERAL_PATTERN = Regex("""(?:\d{1,3}\.){3}\d{1,3}""")
private val AGENT_VBOOK_PATH_TRAVERSAL_PATTERN =
    Regex("""(?:^|[\\/])\.\.(?:[\\/]|$)""")
private val AGENT_VBOOK_WINDOWS_ABSOLUTE_PATH_PATTERN =
    Regex("""(?i)\b[A-Z]:[\\/][^\s"'`<>]+""")
private const val DEFAULT_INTERNET_READ_BUFFER_BYTES = 8 * 1024

internal fun validateAgentVbookPluginDraftUrl(rawUrl: String): Result<String> = runCatching {
    val uri = URI(rawUrl.trim())
    val scheme = uri.scheme?.lowercase()
    require(scheme == "http" || scheme == "https") {
        "Plugin draft only allows http and https URLs"
    }
    require(uri.rawUserInfo.isNullOrBlank()) {
        "Plugin draft URLs with embedded credentials are not allowed"
    }
    val host = uri.host?.trim()?.trim('[', ']')?.lowercase()
    require(!host.isNullOrBlank()) {
        "Plugin draft URL host is required"
    }
    require(!host.isBlockedInternetFetchHost()) {
        "Plugin draft cannot target local host names"
    }
    host.toInetAddressIfLiteral()?.let { address ->
        require(!address.isBlockedInternetFetchAddress()) {
            "Plugin draft cannot target local or private network addresses"
        }
    }
    URI(
        scheme,
        null,
        host,
        uri.port,
        uri.path?.takeIf(String::isNotBlank),
        uri.query,
        null,
    ).normalize().toASCIIString()
}

internal fun isUnsafeAgentVbookPluginPath(value: String): Boolean {
    return AGENT_VBOOK_PATH_TRAVERSAL_PATTERN.containsMatchIn(value) ||
        AGENT_VBOOK_WINDOWS_ABSOLUTE_PATH_PATTERN.containsMatchIn(value)
}

internal fun validateAgentVbookPluginInstallFilePath(rawPath: String): File {
    val path = rawPath.trim()
    require(path.isNotBlank()) {
        "Plugin filePath is required"
    }
    require(!path.contains('\u0000')) {
        "Plugin filePath contains invalid null bytes"
    }
    require("://" !in path) {
        "Use the uri argument for URI plugin installs"
    }
    require(!isUnsafeAgentVbookPluginPath(path)) {
        "Unsafe plugin filePath: $path"
    }
    require(path.substringAfterLast('/').substringAfterLast('\\').endsWith(".zip", ignoreCase = true)) {
        "Plugin filePath must point to a .zip package"
    }
    return File(path)
}

internal fun validateInternetFetchUrl(
    rawUrl: String,
    resolver: (String) -> Array<InetAddress> = { InetAddress.getAllByName(it) },
): Result<String> = runCatching {
    val uri = URI(rawUrl.trim())
    val scheme = uri.scheme?.lowercase()
    require(scheme == "http" || scheme == "https") {
        "Only http and https URLs are allowed"
    }
    require(uri.rawUserInfo.isNullOrBlank()) {
        "URLs with embedded credentials are not allowed"
    }
    val host = uri.host?.trim()?.lowercase()
    require(!host.isNullOrBlank()) {
        "URL host is required"
    }
    require(!host.isBlockedInternetFetchHost()) {
        "Local host names are not allowed"
    }
    val addresses = runCatching { resolver(host) }
        .getOrElse { throw IllegalArgumentException("URL host cannot be resolved") }
    require(addresses.isNotEmpty()) {
        "URL host cannot be resolved"
    }
    require(addresses.none(InetAddress::isBlockedInternetFetchAddress)) {
        "Local or private network addresses are not allowed"
    }
    URI(
        scheme,
        null,
        host,
        uri.port,
        uri.path?.takeIf(String::isNotBlank),
        uri.query,
        null,
    ).normalize().toASCIIString()
}

internal fun isReadableInternetContentType(contentType: String?): Boolean {
    if (contentType.isNullOrBlank()) return true
    val mediaType = contentType.substringBefore(';').trim().lowercase()
    return mediaType.startsWith("text/") ||
        mediaType == "application/xhtml+xml" ||
        mediaType == "application/xml" ||
        mediaType.endsWith("+xml")
}

internal fun extractInternetPageContent(
    raw: String,
    baseUrl: String,
    contentType: String?,
    maxChars: Int,
): InternetPageContent {
    val mediaType = contentType?.substringBefore(';')?.trim()?.lowercase().orEmpty()
    val looksLikeHtml = "html" in mediaType ||
        raw.contains("<html", ignoreCase = true) ||
        raw.contains("<body", ignoreCase = true)
    val parsed = if (looksLikeHtml) {
        val doc = Jsoup.parse(raw, baseUrl)
        doc.select(
            "script,style,noscript,input,textarea,select,button,svg,canvas,iframe,form,template"
        ).remove()
        val title = doc.title().trim().take(300)
        val description = doc.selectFirst("meta[name=description]")
            ?.attr("content")
            ?.trim()
            ?.takeIf(String::isNotBlank)
            ?: doc.selectFirst("meta[property=og:description]")
                ?.attr("content")
                ?.trim()
                ?.takeIf(String::isNotBlank)
        InternetPageContent(
            title = title,
            description = description?.take(1_000).orEmpty(),
            text = cleanInternetPageText(doc.body().text()),
            truncated = false,
        )
    } else {
        InternetPageContent(
            title = "",
            description = "",
            text = cleanInternetPageText(raw),
            truncated = false,
        )
    }
    val cap = maxChars.coerceAtLeast(0)
    val cappedText = parsed.text.take(cap)
    return parsed.copy(
        text = cappedText,
        truncated = parsed.text.length > cappedText.length,
    )
}

internal fun readInternetBodyPreview(
    body: ResponseBody,
    maxBytes: Int,
): InternetBodyPreview {
    val limit = maxBytes.coerceAtLeast(1)
    val contentType = body.contentType()
    val charset = contentType?.charset(StandardCharsets.UTF_8) ?: StandardCharsets.UTF_8
    val output = ByteArrayOutputStream()
    val buffer = ByteArray(DEFAULT_INTERNET_READ_BUFFER_BYTES)
    var total = 0
    var truncated = false
    body.byteStream().use { input ->
        while (total <= limit) {
            val remaining = limit + 1 - total
            val read = input.read(buffer, 0, minOf(buffer.size, remaining))
            if (read < 0) break
            output.write(buffer, 0, read)
            total += read
            if (total > limit) {
                truncated = true
                break
            }
        }
    }
    val bytes = output.toByteArray().let { value ->
        if (value.size > limit) value.copyOf(limit) else value
    }
    return InternetBodyPreview(
        text = String(bytes, charset),
        truncated = truncated,
    )
}

internal fun cleanInternetPageText(raw: String): String {
    return raw
        .replace('\u00A0', ' ')
        .replace(Regex("[\\t\\r\\f]+"), " ")
        .lines()
        .map { line -> line.trim().replace(Regex(" {2,}"), " ") }
        .filter(String::isNotBlank)
        .joinToString("\n")
}

internal fun String.isBlockedInternetFetchHost(): Boolean {
    return this == "localhost" ||
        endsWith(".localhost") ||
        endsWith(".local")
}

internal fun InetAddress.isBlockedInternetFetchAddress(): Boolean {
    if (
        isAnyLocalAddress ||
        isLoopbackAddress ||
        isLinkLocalAddress ||
        isSiteLocalAddress ||
        isMulticastAddress
    ) {
        return true
    }
    val bytes = address.map { it.toInt() and 0xff }
    return when (bytes.size) {
        4 -> {
            val first = bytes[0]
            val second = bytes[1]
            first == 0 ||
                first == 10 ||
                first == 127 ||
                (first == 100 && second in 64..127) ||
                (first == 169 && second == 254) ||
                (first == 172 && second in 16..31) ||
                (first == 192 && second == 168) ||
                (first == 198 && second in 18..19)
        }
        16 -> (bytes[0] and 0xfe) == 0xfc
        else -> true
    }
}

internal fun String.toInetAddressIfLiteral(): InetAddress? {
    val candidate = trim().trim('[', ']')
    if (!AGENT_VBOOK_IPV4_LITERAL_PATTERN.matches(candidate) && ':' !in candidate) {
        return null
    }
    return runCatching { InetAddress.getByName(candidate) }.getOrNull()
}

internal fun String.excerptAround(index: Int, maxChars: Int): String {
    if (length <= maxChars) return trim()
    val start = (index - maxChars / 2).coerceAtLeast(0)
    val end = (start + maxChars).coerceAtMost(length)
    return substring(start, end).trim()
}
