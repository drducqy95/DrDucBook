package io.legado.app.help.media

import android.content.Context
import android.net.Uri
import android.util.Base64
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.drm.DefaultDrmSessionManager
import androidx.media3.exoplayer.drm.DefaultDrmSessionManagerProvider
import androidx.media3.exoplayer.drm.DrmSessionManager
import androidx.media3.exoplayer.drm.ExoMediaDrm
import androidx.media3.exoplayer.drm.FrameworkMediaDrm
import androidx.media3.exoplayer.drm.MediaDrmCallback
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MergingMediaSource
import io.legado.app.constant.AppLog
import io.legado.app.domain.model.MediaContentKind
import io.legado.app.domain.model.ResolvedAudioTrack
import io.legado.app.domain.model.ResolvedMediaVariant
import io.legado.app.domain.model.ResolvedSubtitleTrack
import io.legado.app.help.config.AppConfig
import io.legado.app.help.http.okHttpClient
import java.util.UUID
import java.util.concurrent.TimeUnit

@OptIn(UnstableApi::class)
class ResolvedMediaPlayer private constructor(
    val player: ExoPlayer,
    private val dataSourceFactory: OkHttpDataSource.Factory,
    private val mediaSourceFactory: DefaultMediaSourceFactory,
) {

    private var activeDrmSessionManager: DrmSessionManager? = null
    private val defaultDrmProvider = DefaultDrmSessionManagerProvider()

    init {
        mediaSourceFactory.setDrmSessionManagerProvider { mediaItem ->
            activeDrmSessionManager ?: defaultDrmProvider.get(mediaItem)
        }
    }

    fun prepare(
        variant: ResolvedMediaVariant,
        subtitles: List<ResolvedSubtitleTrack>,
        audioTracks: List<ResolvedAudioTrack> = emptyList(),
        desiredAudioTrackId: String? = null,
        playWhenReady: Boolean,
    ) {
        val requestHeaders = variant.headers.toMutableMap()
        if (!requestHeaders.keys.any { it.equals("User-Agent", ignoreCase = true) }) {
            requestHeaders["User-Agent"] = AppConfig.userAgent
        }
        if (variant.referer.isNotBlank() && !requestHeaders.keys.any { it.equals("Referer", ignoreCase = true) }) {
            requestHeaders["Referer"] = variant.referer
        }
        dataSourceFactory.setDefaultRequestProperties(requestHeaders)
        val subtitleConfigurations = subtitles.map { subtitle ->
            MediaItem.SubtitleConfiguration.Builder(Uri.parse(subtitle.uri))
                .setId(subtitle.id)
                .setLabel(subtitle.label)
                .setLanguage(subtitle.language.takeIf(String::isNotBlank))
                .setMimeType(subtitle.mimeType.takeIf(String::isNotBlank))
                .setSelectionFlags(if (subtitle.isDefault) C.SELECTION_FLAG_DEFAULT else 0)
                .build()
        }

        val clearkeyJson = if (variant.drmScheme.equals("clearkey", ignoreCase = true) && !variant.drmKeys.isNullOrBlank()) {
            buildClearKeyJson(variant.drmKeys)
        } else null

        activeDrmSessionManager = if (!clearkeyJson.isNullOrBlank()) {
            runCatching {
                AppLog.put("ResolvedMediaPlayer initializing ClearKey DRM session manager for keys=${variant.drmKeys}")
                DefaultDrmSessionManager.Builder()
                    .setUuidAndExoMediaDrmProvider(C.CLEARKEY_UUID, FrameworkMediaDrm.DEFAULT_PROVIDER)
                    .setMultiSession(false)
                    .build(ClearKeyDrmCallback(clearkeyJson.toByteArray(Charsets.UTF_8)))
            }.getOrElse { error ->
                AppLog.put("Failed to create ClearKey DrmSessionManager", error)
                null
            }
        } else {
            null
        }

        val drmConfig = if (activeDrmSessionManager != null) {
            MediaItem.DrmConfiguration.Builder(C.CLEARKEY_UUID).build()
        } else null

        val mediaItem = MediaItem.Builder()
            .setMediaId(variant.id)
            .setUri(variant.uri)
            .setMimeType(
                variant.mimeType.takeIf {
                    it.isNotBlank() && !it.endsWith("/*")
                }
            )
            .setSubtitleConfigurations(subtitleConfigurations)
            .apply {
                if (drmConfig != null) setDrmConfiguration(drmConfig)
            }
            .build()

        val selectedAudio = if (variant.contentKind == MediaContentKind.VIDEO && audioTracks.isNotEmpty()) {
            audioTracks.firstOrNull { it.id == desiredAudioTrackId }
                ?: audioTracks.firstOrNull { it.isDefault }
                ?: audioTracks.firstOrNull()
        } else {
            null
        }

        val videoSource = mediaSourceFactory.createMediaSource(mediaItem)
        if (selectedAudio != null && selectedAudio.uri.isNotBlank() && selectedAudio.uri != variant.uri) {
            val audioItem = MediaItem.Builder()
                .setMediaId(selectedAudio.id)
                .setUri(selectedAudio.uri)
                .setMimeType(
                    selectedAudio.mimeType.takeIf {
                        it.isNotBlank() && !it.endsWith("/*")
                    } ?: "audio/mp4"
                )
                .apply {
                    if (drmConfig != null) setDrmConfiguration(drmConfig)
                }
                .build()
            val audioSource = mediaSourceFactory.createMediaSource(audioItem)
            val mergedSource = MergingMediaSource(videoSource, audioSource)
            player.setMediaSource(mergedSource)
        } else {
            player.setMediaSource(videoSource)
        }
        player.playWhenReady = playWhenReady
        player.prepare()
    }

    private fun buildClearKeyJson(keysString: String): String? = runCatching {
        val pairs = keysString.split(',', ';').mapNotNull { pair ->
            val parts = pair.trim().split(':')
            if (parts.size >= 2) {
                val kidHex = parts[0].trim().replace("-", "")
                val keyHex = parts[1].trim().replace("-", "")
                if (kidHex.isNotBlank() && keyHex.isNotBlank()) kidHex to keyHex else null
            } else null
        }
        if (pairs.isEmpty()) return@runCatching null

        val keyObjects = pairs.map { (kidHex, keyHex) ->
            val kidB64 = hexToBase64Url(kidHex)
            val keyB64 = hexToBase64Url(keyHex)
            """{"kty":"oct","k":"$keyB64","kid":"$kidB64"}"""
        }
        """{"keys":[${keyObjects.joinToString(",")}], "type":"temporary"}"""
    }.getOrNull()

    private fun hexToBase64Url(hex: String): String {
        val bytes = ByteArray(hex.length / 2)
        for (i in bytes.indices) {
            val index = i * 2
            bytes[i] = hex.substring(index, index + 2).toInt(16).toByte()
        }
        return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP).trim()
    }

    fun release() {
        activeDrmSessionManager = null
        player.release()
    }

    private class ClearKeyDrmCallback(private val response: ByteArray) : MediaDrmCallback {
        override fun executeProvisionRequest(uuid: UUID, request: ExoMediaDrm.ProvisionRequest): ByteArray {
            throw UnsupportedOperationException("ProvisionRequest not supported for ClearKey")
        }

        override fun executeKeyRequest(uuid: UUID, request: ExoMediaDrm.KeyRequest): ByteArray {
            return response
        }
    }

    companion object {
        fun create(context: Context): ResolvedMediaPlayer {
            val client = okHttpClient.newBuilder()
                .callTimeout(45, TimeUnit.SECONDS)
                .build()
            val dataSourceFactory = OkHttpDataSource.Factory(client)
                .setUserAgent(AppConfig.userAgent)
            val schemeAwareDataSourceFactory = DefaultDataSource.Factory(context, dataSourceFactory)
            val mediaSourceFactory = DefaultMediaSourceFactory(context)
                .setDataSourceFactory(schemeAwareDataSourceFactory)
                .setLiveTargetOffsetMs(5_000)
            val player = ExoPlayer.Builder(context)
                .setMediaSourceFactory(mediaSourceFactory)
                .build()
            return ResolvedMediaPlayer(player, dataSourceFactory, mediaSourceFactory)
        }
    }
}
