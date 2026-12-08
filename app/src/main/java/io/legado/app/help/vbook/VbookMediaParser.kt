package io.legado.app.help.vbook

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import io.legado.app.domain.model.MediaContentKind
import io.legado.app.domain.model.MediaProtocol
import io.legado.app.domain.model.ResolvedAudioTrack
import io.legado.app.domain.model.ResolvedMediaVariant
import io.legado.app.domain.model.ResolvedSubtitleTrack
import splitties.init.appCtx
import java.io.File
import java.net.URI
import java.security.MessageDigest

internal object VbookMediaParser {

    data class ServerCandidate(
        val title: String,
        val data: String,
        val headers: Map<String, String>,
    )

    data class ParsedTrack(
        val variants: List<ResolvedMediaVariant>,
        val subtitles: List<ResolvedSubtitleTrack>,
        val audioTracks: List<ResolvedAudioTrack>,
    )

    fun parseServers(json: String, fallbackUrl: String): List<ServerCandidate> {
        val element = json.parseJsonOrNull()
        val candidates = mutableListOf<ServerCandidate>()
        collectServerCandidates(element, candidates)
        if (candidates.isEmpty() && fallbackUrl.isHttpUrl()) {
            candidates += ServerCandidate(
                title = "Mặc định",
                data = fallbackUrl,
                headers = emptyMap(),
            )
        }
        return candidates.distinctBy { "${it.title}\u0000${it.data}" }
    }

    fun parseTrack(
        json: String,
        candidate: ServerCandidate,
        defaultKind: MediaContentKind,
        idPrefix: String,
    ): ParsedTrack {
        val element = json.parseJsonOrNull()
        val root = element?.takeIf(JsonElement::isJsonObject)?.asJsonObject
        val hasExplicitHeaders = root?.has("headers") == true
        val explicitHeaders = root.headers()
        val inheritedCandidateHeaders = if (hasExplicitHeaders) {
            candidate.headers.filterKeys { !it.equals("referer", ignoreCase = true) }
        } else {
            candidate.headers
        }
        val commonHeaders = inheritedCandidateHeaders + explicitHeaders
        val explicitType = root?.string("type").orEmpty()
        val variantElements = when {
            root == null -> listOfNotNull(element)
            root.arrayOrNull("variants") != null -> root.arrayOrNull("variants")!!.toList()
            root.arrayOrNull("sources") != null -> root.arrayOrNull("sources")!!.toList()
            root.arrayOrNull("streams") != null -> root.arrayOrNull("streams")!!.toList()
            root.get("data")?.isJsonArray == true -> root.getAsJsonArray("data").toList()
            else -> listOf(root)
        }
        val variants = variantElements.mapIndexedNotNull { index, item ->
            parseVariant(
                element = item,
                candidate = candidate,
                defaultKind = defaultKind,
                commonHeaders = commonHeaders,
                explicitType = explicitType,
                idPrefix = idPrefix,
                index = index,
            )
        }.ifEmpty {
            val candData = candidate.data.trim()
            val isWebpage = candData.contains("/player/", ignoreCase = true) ||
                candData.endsWith(".html", ignoreCase = true) ||
                candData.endsWith(".htm", ignoreCase = true)
            if (isWebpage) {
                // Webpage URLs cannot be played directly by ExoPlayer
                emptyList()
            } else {
                val (candUri, candProto) = resolvePlayableUri(candidate.data, "$idPrefix\u00000")
                if (candUri.isNotBlank()) {
                    val mime = when {
                        candProto == MediaProtocol.DIRECT && candUri.endsWith(".mp4", ignoreCase = true) -> "video/mp4"
                        candProto == MediaProtocol.HLS -> "application/x-mpegURL"
                        else -> ""
                    }
                    val type = if (candProto == MediaProtocol.DIRECT && candUri.endsWith(".mp4", ignoreCase = true)) {
                        "native"
                    } else {
                        explicitType
                    }
                    listOf(
                        createVariant(
                            idPrefix = idPrefix,
                            index = 0,
                            title = candidate.title,
                            uri = candUri,
                            defaultKind = defaultKind,
                            explicitType = type,
                            mimeType = mime,
                            headers = commonHeaders,
                            expiresAt = null,
                            forcedProtocol = candProto,
                        )
                    )
                } else {
                    emptyList()
                }
            }
        }.distinctBy { "${it.uri}\u0000${it.title}" }
        return ParsedTrack(
            variants = variants,
            subtitles = parseSubtitleTracks(root, commonHeaders, idPrefix),
            audioTracks = parseAudioTracks(root, commonHeaders, idPrefix),
        )
    }

    private fun collectServerCandidates(
        element: JsonElement?,
        output: MutableList<ServerCandidate>,
        inheritedTitle: String = "Mặc định",
        inheritedHeaders: Map<String, String> = emptyMap(),
    ) {
        when {
            element == null || element.isJsonNull -> Unit
            element.isJsonPrimitive && element.asJsonPrimitive.isString -> {
                val value = element.asString.trim()
                if (value.isNotBlank()) {
                    output += ServerCandidate(inheritedTitle, value, inheritedHeaders)
                }
            }

            element.isJsonArray -> element.asJsonArray.forEach {
                collectServerCandidates(it, output, inheritedTitle, inheritedHeaders)
            }

            element.isJsonObject -> {
                val objectValue = element.asJsonObject
                if (objectValue.string("type").equals("section", ignoreCase = true)) return
                val title = objectValue.firstString("title", "name", "label", "quality")
                    .orEmpty()
                    .ifBlank { inheritedTitle }
                val headers = inheritedHeaders + objectValue.headers()
                val direct = objectValue.firstString("data", "url", "uri", "file", "src", "link")
                if (!direct.isNullOrBlank()) {
                    output += ServerCandidate(title, direct, headers)
                } else {
                    listOf("servers", "variants", "sources", "streams", "data").forEach { key ->
                        objectValue.get(key)?.let {
                            collectServerCandidates(it, output, title, headers)
                        }
                    }
                }
            }
        }
    }

    private fun parseVariant(
        element: JsonElement,
        candidate: ServerCandidate,
        defaultKind: MediaContentKind,
        commonHeaders: Map<String, String>,
        explicitType: String,
        idPrefix: String,
        index: Int,
    ): ResolvedMediaVariant? {
        val objectValue = element.takeIf(JsonElement::isJsonObject)?.asJsonObject
        val rawValue = when {
            element.isJsonPrimitive && element.asJsonPrimitive.isString -> element.asString
            objectValue != null -> objectValue.firstString(
                "data",
                "url",
                "uri",
                "file",
                "src",
                "link",
            )

            else -> null
        }?.trim()

        val (uri, detectedProtocol) = if (!rawValue.isNullOrBlank()) {
            resolvePlayableUri(rawValue, "$idPrefix\u0000$index")
        } else {
            "" to null
        }
        if (uri.isBlank()) return null

        val title = objectValue?.firstString("title", "name", "label", "quality", "resolution")
            .orEmpty()
            .ifBlank { candidate.title }
        val isMp4File = uri.substringBefore('?').endsWith(".mp4", ignoreCase = true)
        val isExtractedMp4 = isMp4File || (detectedProtocol == MediaProtocol.DIRECT && isMp4File)
        val type = if (isExtractedMp4) {
            "native"
        } else {
            objectValue?.string("type").orEmpty().ifBlank { explicitType }
        }
        val rawMime = objectValue?.firstString("mime", "mimeType", "contentType").orEmpty()
        val mimeType = when {
            isExtractedMp4 -> "video/mp4"
            rawMime.isNotBlank() && !isExtractedMp4 -> rawMime
            detectedProtocol == MediaProtocol.HLS -> "application/x-mpegURL"
            else -> ""
        }
        val expiresAt = objectValue?.long("expiresAt")
            ?: objectValue?.long("expiry")
            ?: expirationFromUrl(uri)
        val drmObj = objectValue?.get("drm")?.takeIf(JsonElement::isJsonObject)?.asJsonObject
        val drmScheme = drmObj?.string("scheme")
        val drmKeys = drmObj?.firstString("keys", "key")
        val objectHeaders = objectValue.headers()
        val effectiveHeaders = if (objectValue?.has("headers") == true) {
            val baseWithoutReferer = commonHeaders.filterKeys { !it.equals("referer", ignoreCase = true) }
            baseWithoutReferer + objectHeaders
        } else {
            commonHeaders + objectHeaders
        }
        return createVariant(
            idPrefix = idPrefix,
            index = index,
            title = title,
            uri = uri,
            defaultKind = defaultKind,
            explicitType = type,
            mimeType = mimeType,
            headers = effectiveHeaders,
            expiresAt = expiresAt,
            forcedProtocol = if (isExtractedMp4) MediaProtocol.DIRECT else detectedProtocol,
            drmScheme = drmScheme,
            drmKeys = drmKeys,
        )
    }

    private fun createVariant(
        idPrefix: String,
        index: Int,
        title: String,
        uri: String,
        defaultKind: MediaContentKind,
        explicitType: String,
        mimeType: String,
        headers: Map<String, String>,
        expiresAt: Long?,
        forcedProtocol: MediaProtocol? = null,
        drmScheme: String? = null,
        drmKeys: String? = null,
    ): ResolvedMediaVariant {
        val protocol = forcedProtocol ?: inferProtocol(uri, explicitType)
        val contentKind = inferContentKind(uri, mimeType, defaultKind)
        val normalizedMime = mimeType.ifBlank { inferMimeType(uri, protocol, contentKind) }
        val referer = headers.entries
            .firstOrNull { it.key.equals("referer", ignoreCase = true) }
            ?.value
            .orEmpty()
        return ResolvedMediaVariant(
            id = stableId("$idPrefix\u0000$index\u0000$uri"),
            title = title.ifBlank { "Mặc định" },
            uri = uri,
            contentKind = contentKind,
            protocol = protocol,
            mimeType = normalizedMime,
            headers = headers,
            referer = referer,
            expiresAt = expiresAt?.normalizeEpochMillis(),
            downloadSupported = protocol in setOf(
                MediaProtocol.DIRECT,
                MediaProtocol.HLS,
                MediaProtocol.DASH,
            ),
            externalPlayerRequired = protocol == MediaProtocol.IFRAME,
            drmScheme = drmScheme,
            drmKeys = drmKeys,
        )
    }

    private fun parseSubtitleTracks(
        root: JsonObject?,
        commonHeaders: Map<String, String>,
        idPrefix: String,
    ): List<ResolvedSubtitleTrack> {
        val array = root.firstArray("subtitles", "subtitle", "captions", "textTracks")
            ?: return emptyList()
        return array.mapIndexedNotNull { index, element ->
            val item = element.takeIf(JsonElement::isJsonObject)?.asJsonObject ?: return@mapIndexedNotNull null
            val rawUri = item.firstString("url", "uri", "file", "src", "data", "link")
            val (uri, _) = if (!rawUri.isNullOrBlank()) {
                resolvePlayableUri(rawUri, "$idPrefix\u0000subtitle\u0000$index")
            } else "" to null
            if (uri.isBlank()) return@mapIndexedNotNull null
            ResolvedSubtitleTrack(
                id = stableId("$idPrefix\u0000subtitle\u0000$index\u0000$uri"),
                label = item.firstString("label", "title", "name").orEmpty().ifBlank { "Phụ đề" },
                language = item.firstString("language", "lang", "locale").orEmpty(),
                uri = uri,
                mimeType = item.firstString("mime", "mimeType").orEmpty()
                    .ifBlank { subtitleMime(uri) },
                headers = commonHeaders + item.headers(),
                isDefault = item.boolean("default") || item.boolean("isDefault"),
            )
        }
    }

    private fun parseAudioTracks(
        root: JsonObject?,
        commonHeaders: Map<String, String>,
        idPrefix: String,
    ): List<ResolvedAudioTrack> {
        val array = root.firstArray("audioTracks", "audios", "audio")
            ?: return emptyList()
        return array.mapIndexedNotNull { index, element ->
            val item = element.takeIf(JsonElement::isJsonObject)?.asJsonObject ?: return@mapIndexedNotNull null
            val rawUri = item.firstString("url", "uri", "file", "src", "data", "link")
            val (uri, _) = if (!rawUri.isNullOrBlank()) {
                resolvePlayableUri(rawUri, "$idPrefix\u0000audio\u0000$index")
            } else "" to null
            if (uri.isBlank()) return@mapIndexedNotNull null
            ResolvedAudioTrack(
                id = stableId("$idPrefix\u0000audio\u0000$index\u0000$uri"),
                label = item.firstString("label", "title", "name").orEmpty().ifBlank { "Âm thanh" },
                language = item.firstString("language", "lang", "locale").orEmpty(),
                uri = uri,
                mimeType = item.firstString("mime", "mimeType").orEmpty()
                    .ifBlank { inferMimeType(uri, MediaProtocol.DIRECT, MediaContentKind.AUDIO) },
                headers = commonHeaders + item.headers(),
                isDefault = item.boolean("default") || item.boolean("isDefault"),
            )
        }
    }

    private fun inferProtocol(uri: String, explicitType: String): MediaProtocol {
        val type = explicitType.trim().lowercase()
        val path = uri.substringBefore('?').lowercase()
        return when {
            type == "iframe" || type == "embed" -> MediaProtocol.IFRAME
            type == "hls" || path.endsWith(".m3u8") -> MediaProtocol.HLS
            type == "dash" || path.endsWith(".mpd") -> MediaProtocol.DASH
            type == "native" || path.endsWith(".mp4") || path.endsWith(".mp3") ||
                path.endsWith(".m4a") || path.endsWith(".aac") ||
                path.endsWith(".webm") || path.endsWith(".mkv") -> MediaProtocol.DIRECT
            uri.startsWith("file:", ignoreCase = true) && path.endsWith(".m3u8") -> MediaProtocol.HLS
            uri.startsWith("file:", ignoreCase = true) -> MediaProtocol.DIRECT

            else -> MediaProtocol.UNKNOWN
        }
    }

    private fun inferContentKind(
        uri: String,
        mimeType: String,
        defaultKind: MediaContentKind,
    ): MediaContentKind {
        val mime = mimeType.lowercase()
        val path = uri.substringBefore('?').lowercase()
        return when {
            mime.startsWith("audio/") ||
                listOf(".mp3", ".m4a", ".aac", ".ogg", ".opus", ".flac", ".wav")
                    .any(path::endsWith) -> MediaContentKind.AUDIO

            mime.startsWith("video/") ||
                listOf(".mp4", ".m3u8", ".mpd", ".webm", ".mkv")
                    .any(path::endsWith) -> MediaContentKind.VIDEO

            else -> defaultKind
        }
    }

    private fun inferMimeType(
        uri: String,
        protocol: MediaProtocol,
        kind: MediaContentKind,
    ): String {
        val path = uri.substringBefore('?').lowercase()
        return when {
            protocol == MediaProtocol.HLS -> "application/x-mpegURL"
            protocol == MediaProtocol.DASH -> "application/dash+xml"
            path.endsWith(".mp4") -> "video/mp4"
            path.endsWith(".webm") -> "video/webm"
            path.endsWith(".mp3") -> "audio/mpeg"
            path.endsWith(".m4a") -> "audio/mp4"
            path.endsWith(".aac") -> "audio/aac"
            path.endsWith(".ogg") || path.endsWith(".opus") -> "audio/ogg"
            kind == MediaContentKind.VIDEO -> "video/*"
            kind == MediaContentKind.AUDIO -> "audio/*"
            else -> ""
        }
    }

    private fun subtitleMime(uri: String): String {
        val path = uri.substringBefore('?').lowercase()
        return when {
            path.endsWith(".vtt") -> "text/vtt"
            path.endsWith(".srt") -> "application/x-subrip"
            path.endsWith(".ass") || path.endsWith(".ssa") -> "text/x-ssa"
            else -> "text/plain"
        }
    }

    private fun expirationFromUrl(uri: String): Long? = runCatching {
        URI(uri).rawQuery
            ?.split('&')
            ?.asSequence()
            ?.mapNotNull { part ->
                val key = part.substringBefore('=').lowercase()
                val value = part.substringAfter('=', "").toLongOrNull()
                value?.takeIf { key in setOf("exp", "expires", "expiry", "expires_at") }
            }
            ?.firstOrNull()
    }.getOrNull()

    private fun Long.normalizeEpochMillis(): Long = if (this in 1..9_999_999_999L) {
        this * 1_000L
    } else {
        this
    }

    private fun JsonObject?.headers(): Map<String, String> {
        val objectValue = this ?: return emptyMap()
        val headers = objectValue.get("headers")
            ?.takeIf(JsonElement::isJsonObject)
            ?.asJsonObject
            ?: return emptyMap()
        return buildMap {
            headers.entrySet().forEach { (key, value) ->
                if (value.isJsonPrimitive) {
                    runCatching { value.asString }.getOrNull()
                        ?.takeIf(String::isNotBlank)
                        ?.let { put(key, it) }
                }
            }
        }
    }

    private fun JsonObject?.firstArray(vararg names: String): JsonArray? {
        val objectValue = this ?: return null
        return names.firstNotNullOfOrNull { objectValue.arrayOrNull(it) }
    }

    private fun JsonObject.arrayOrNull(name: String): JsonArray? =
        get(name)?.takeIf(JsonElement::isJsonArray)?.asJsonArray

    private fun JsonObject.firstString(vararg names: String): String? =
        names.firstNotNullOfOrNull { string(it) }

    private fun JsonObject.string(name: String): String? = runCatching {
        get(name)
            ?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }
            ?.asString
    }.getOrNull()

    private fun JsonObject.long(name: String): Long? = runCatching {
        get(name)?.takeIf { it.isJsonPrimitive }?.asLong
    }.getOrNull()

    private fun JsonObject.boolean(name: String): Boolean = runCatching {
        get(name)?.takeIf { it.isJsonPrimitive }?.asBoolean == true
    }.getOrDefault(false)

    private fun String.parseJsonOrNull(): JsonElement? =
        runCatching { JsonParser.parseString(this) }.getOrNull()

    private fun resolvePlayableUri(
        raw: String,
        idPrefix: String,
    ): Pair<String, MediaProtocol?> {
        val trimmed = raw.trim().removeSurrounding("\"").removeSurrounding("'")
        if (trimmed.startsWith("#EXTM3U", ignoreCase = true) ||
            trimmed.contains("#EXT-X-VERSION", ignoreCase = true) ||
            trimmed.contains("#EXT-X-TARGETDURATION", ignoreCase = true)
        ) {
            val embeddedMedia = extractEmbeddedMediaDataUri(trimmed)
            if (embeddedMedia != null) {
                val file = writeBytesToCache(embeddedMedia.first, idPrefix, embeddedMedia.second)
                return file.toURI().toString() to MediaProtocol.DIRECT
            }
            val cacheFile = writeManifestToCache(trimmed, idPrefix)
            return cacheFile.toURI().toString() to MediaProtocol.HLS
        }
        if (trimmed.startsWith("data:", ignoreCase = true)) {
            val comma = trimmed.indexOf(',')
            val meta = if (comma >= 0) trimmed.substring(5, comma).lowercase() else ""

            val decodedBytes = decodeDataUri(trimmed)
            if (decodedBytes != null) {
                // If the data URI was directly a binary media file
                if (meta.contains("video/mp4") || meta.contains("/mp4")) {
                    val file = writeBytesToCache(decodedBytes, idPrefix, "mp4")
                    return file.toURI().toString() to MediaProtocol.DIRECT
                }
                if (meta.contains("audio/mpeg") || meta.contains("/mp3")) {
                    val file = writeBytesToCache(decodedBytes, idPrefix, "mp3")
                    return file.toURI().toString() to MediaProtocol.DIRECT
                }
                if (meta.contains("audio/mp4") || meta.contains("/m4a")) {
                    val file = writeBytesToCache(decodedBytes, idPrefix, "m4a")
                    return file.toURI().toString() to MediaProtocol.DIRECT
                }

                // Check text payload for embedded media segments or HLS manifests
                val asText = String(decodedBytes, Charsets.UTF_8)
                val embeddedMedia = extractEmbeddedMediaDataUri(asText)
                if (embeddedMedia != null) {
                    val file = writeBytesToCache(embeddedMedia.first, idPrefix, embeddedMedia.second)
                    return file.toURI().toString() to MediaProtocol.DIRECT
                }

                val isM3u = asText.startsWith("#EXTM3U", ignoreCase = true) ||
                    asText.contains("#EXT-X-VERSION", ignoreCase = true) ||
                    asText.contains("#EXT-X-TARGETDURATION", ignoreCase = true)
                val ext = if (isM3u) "m3u8" else "media"
                val file = writeBytesToCache(decodedBytes, idPrefix, ext)
                return file.toURI().toString() to (if (isM3u) MediaProtocol.HLS else MediaProtocol.DIRECT)
            }
        }
        if (trimmed.isSupportedUri()) {
            return trimmed to null
        }
        return "" to null
    }

    private fun extractEmbeddedMediaDataUri(text: String): Pair<ByteArray, String>? {
        val markers = listOf(
            "data:video/mp4;base64," to "mp4",
            "data:audio/mp4;base64," to "m4a",
            "data:audio/mpeg;base64," to "mp3",
            "data:video/webm;base64," to "webm",
        )
        for ((marker, ext) in markers) {
            val markerIndex = text.indexOf(marker, ignoreCase = true)
            if (markerIndex >= 0) {
                val b64Start = markerIndex + marker.length
                val newlineIndex = text.indexOfAny(charArrayOf('\n', '\r', '"', '\''), b64Start)
                val b64End = if (newlineIndex >= 0) newlineIndex else text.length
                val rawB64 = text.substring(b64Start, b64End).trim()
                val cleanB64 = if (rawB64.any(Char::isWhitespace)) {
                    rawB64.filterNot(Char::isWhitespace)
                } else {
                    rawB64
                }
                val bytes = decodeBase64Safe(cleanB64)
                if (bytes != null && bytes.isNotEmpty()) {
                    return bytes to ext
                }
            }
        }
        return null
    }

    private fun decodeBase64Safe(input: String): ByteArray? = runCatching {
        android.util.Base64.decode(input, android.util.Base64.DEFAULT)
    }.getOrElse {
        runCatching {
            java.util.Base64.getDecoder().decode(input)
        }.getOrNull()
    }

    private fun decodeUriComponent(input: String): String {
        // Protect literal '+' from being converted into space by URLDecoder
        val protected = input.replace("+", "%2B")
        return java.net.URLDecoder.decode(protected, "UTF-8")
    }

    private fun writeManifestToCache(manifest: String, idPrefix: String): File {
        val dir = File(appCtx.cacheDir, "vbook_manifests").apply { mkdirs() }
        val hash = stableId("$idPrefix\u0000$manifest")
        val file = File(dir, "playlist_$hash.m3u8")
        if (!file.exists() || file.length() != manifest.toByteArray(Charsets.UTF_8).size.toLong()) {
            file.writeText(manifest, Charsets.UTF_8)
        }
        return file
    }

    private fun writeBytesToCache(bytes: ByteArray, idPrefix: String, extension: String): File {
        val dir = File(appCtx.cacheDir, "vbook_media_cache").apply { mkdirs() }
        val hash = stableId("$idPrefix\u0000${bytes.size}")
        val file = File(dir, "media_$hash.$extension")
        if (!file.exists() || file.length() != bytes.size.toLong()) {
            file.writeBytes(bytes)
        }
        return file
    }

    private fun decodeDataUri(dataUri: String): ByteArray? = runCatching {
        val commaIndex = dataUri.indexOf(',')
        if (commaIndex < 0) return@runCatching null
        val meta = dataUri.substring(5, commaIndex)
        val data = dataUri.substring(commaIndex + 1)
        if (meta.contains(";base64", ignoreCase = true)) {
            decodeBase64Safe(data)
        } else {
            var decodedStr = data
            var iterations = 0
            while (iterations < 5 && (decodedStr.contains("%25") || decodedStr.contains("%23EXT", ignoreCase = true) || decodedStr.contains("%23ext", ignoreCase = true))) {
                val next = runCatching { decodeUriComponent(decodedStr) }.getOrNull()
                if (next == null || next == decodedStr) break
                decodedStr = next
                iterations++
            }
            decodedStr.toByteArray(Charsets.UTF_8)
        }
    }.getOrNull()

    private fun String.isSupportedUri(): Boolean = runCatching {
        val parsed = URI(this)
        val scheme = parsed.scheme?.lowercase()
        (scheme in setOf("http", "https") && !parsed.host.isNullOrBlank()) ||
            (scheme in setOf("file", "content"))
    }.getOrDefault(false)

    private fun String.isHttpUrl(): Boolean = runCatching {
        val parsed = URI(this)
        parsed.scheme?.lowercase() in setOf("http", "https") && !parsed.host.isNullOrBlank()
    }.getOrDefault(false)

    private fun stableId(value: String): String {
        return MessageDigest.getInstance("SHA-256")
            .digest(value.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
            .take(24)
    }
}
