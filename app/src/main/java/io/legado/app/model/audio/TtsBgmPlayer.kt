package io.legado.app.model.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.runtime.Stable
import io.legado.app.constant.AppLog
import io.legado.app.ui.config.readConfig.ReadConfig
import io.legado.app.utils.LogUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import splitties.init.appCtx
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import kotlin.math.PI
import kotlin.math.sin

@Stable
data class BgmTrack(
    val path: String,
    val name: String,
    val isSelected: Boolean = false,
)

object TtsBgmPlayer {

    private const val TAG = "TtsBgmPlayer"
    private var mediaPlayer: MediaPlayer? = null
    private var isPreviewing: Boolean = false
    private var currentLoadedPath: String? = null

    private var isDucked: Boolean = false
    private var currentVolumeMultiplier: Float = 1.0f
    private var fadeJob: Job? = null
    private val playerScope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    val isAudioDucked: Boolean
        get() = isDucked

    val duckMultiplier: Float
        get() = currentVolumeMultiplier

    val isPlaying: Boolean
        get() = mediaPlayer?.isPlaying == true

    /**
     * Get list of tracks from ReadConfig.
     */
    fun getTracks(context: Context = appCtx): List<BgmTrack> {
        ensureDefaultTrack(context)
        val jsonStr = ReadConfig.ttsBgmTracks
        val currentPath = ReadConfig.ttsBgmPath
        val result = mutableListOf<BgmTrack>()
        if (jsonStr.isNotBlank()) {
            runCatching {
                val array = JSONArray(jsonStr)
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val path = obj.getString("path")
                    val name = obj.getString("name")
                    if (File(path).exists()) {
                        result.add(
                            BgmTrack(
                                path = path,
                                name = name,
                                isSelected = path == currentPath
                            )
                        )
                    }
                }
            }
        }
        if (result.isNotEmpty() && result.none { it.isSelected }) {
            // Pick first track as selected if none is selected
            val first = result[0].copy(isSelected = true)
            result[0] = first
            ReadConfig.ttsBgmPath = first.path
        }
        return result
    }

    /**
     * Save track list to config
     */
    private fun saveTracks(tracks: List<BgmTrack>) {
        val array = JSONArray()
        for (t in tracks) {
            array.put(JSONObject().apply {
                put("path", t.path)
                put("name", t.name)
            })
        }
        ReadConfig.ttsBgmTracks = array.toString()
    }

    /**
     * Import an audio file from Uri
     */
    fun addTrack(context: Context, uri: Uri): BgmTrack? {
        val bgmDir = File(context.filesDir, "bgm").apply { mkdirs() }
        var displayName = "Nhạc nền_${System.currentTimeMillis()}"

        runCatching {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIndex >= 0) {
                        val name = cursor.getString(nameIndex)
                        if (!name.isNullOrBlank()) {
                            displayName = name
                        }
                    }
                }
            }
        }

        val sanitized = displayName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val targetFile = File(bgmDir, "${System.currentTimeMillis()}_$sanitized")

        return try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(targetFile).use { output ->
                    input.copyTo(output)
                }
            }
            val cleanName = displayName.substringBeforeLast(".")
            val newTrack = BgmTrack(
                path = targetFile.absolutePath,
                name = cleanName,
                isSelected = true
            )
            val currentList = getTracks(context).map { it.copy(isSelected = false) }.toMutableList()
            currentList.add(newTrack)
            saveTracks(currentList)
            ReadConfig.ttsBgmPath = newTrack.path

            if (ReadConfig.ttsBgmEnabled && isPreviewing) {
                stopPreview()
            }
            newTrack
        } catch (e: Exception) {
            AppLog.put("Lỗi khi thêm bài nhạc nền: ${e.message}", e)
            null
        }
    }

    /**
     * Remove track
     */
    fun removeTrack(context: Context, path: String) {
        val currentTracks = getTracks(context).filter { it.path != path }
        saveTracks(currentTracks)
        runCatching { File(path).delete() }

        if (ReadConfig.ttsBgmPath == path) {
            val nextTrack = currentTracks.firstOrNull()
            ReadConfig.ttsBgmPath = nextTrack?.path
            if (nextTrack != null) {
                if (mediaPlayer?.isPlaying == true) {
                    play(context)
                }
            } else {
                stop()
            }
        }
    }

    /**
     * Select a track as active
     */
    fun selectTrack(context: Context, path: String) {
        ReadConfig.ttsBgmPath = path
        if (ReadConfig.ttsBgmEnabled && mediaPlayer?.isPlaying == true) {
            play(context)
        }
    }

    /**
     * Set playback volume (0..100)
     */
    fun setVolume(volumePercent: Int) {
        ReadConfig.ttsBgmVolume = volumePercent.coerceIn(0, 100)
        val baseVol = (ReadConfig.ttsBgmVolume / 100f).coerceIn(0f, 1f)
        val effVol = (baseVol * currentVolumeMultiplier).coerceIn(0f, 1f)
        mediaPlayer?.setVolume(effVol, effVol)
    }

    /**
     * Duck BGM volume when TTS starts speaking (drops to 35% of set volume over 300ms)
     */
    fun duck(durationMs: Long = 300L) {
        if (!ReadConfig.ttsBgmEnabled || mediaPlayer == null) return
        if (isDucked) return
        isDucked = true
        animateVolume(targetMultiplier = 0.35f, durationMs = durationMs)
    }

    /**
     * Unduck BGM volume when TTS finishes speaking or pauses (returns to 100% of set volume over 300ms)
     */
    fun unduck(durationMs: Long = 300L) {
        if (!ReadConfig.ttsBgmEnabled || mediaPlayer == null) return
        if (!isDucked) return
        isDucked = false
        animateVolume(targetMultiplier = 1.0f, durationMs = durationMs)
    }

    private fun animateVolume(targetMultiplier: Float, durationMs: Long) {
        fadeJob?.cancel()
        val baseVol = (ReadConfig.ttsBgmVolume / 100f).coerceIn(0f, 1f)
        if (baseVol <= 0f || mediaPlayer == null) {
            currentVolumeMultiplier = targetMultiplier
            return
        }
        val startMultiplier = currentVolumeMultiplier
        val startTime = System.currentTimeMillis()
        fadeJob = playerScope.launch {
            while (isActive) {
                val elapsed = System.currentTimeMillis() - startTime
                val progress = (elapsed.toFloat() / durationMs.coerceAtLeast(1L)).coerceIn(0f, 1f)
                currentVolumeMultiplier = startMultiplier + (targetMultiplier - startMultiplier) * progress
                val effVol = (baseVol * currentVolumeMultiplier).coerceIn(0f, 1f)
                runCatching { mediaPlayer?.setVolume(effVol, effVol) }
                if (progress >= 1f) break
                delay(30)
            }
        }
    }

    /**
     * Set enabled/disabled state
     */
    fun setEnabled(context: Context, enabled: Boolean, isTtsPlaying: Boolean) {
        ReadConfig.ttsBgmEnabled = enabled
        if (enabled) {
            if (isTtsPlaying) {
                play(context)
            }
        } else {
            pause()
        }
    }

    /**
     * Play or resume background music looping
     */
    @Synchronized
    fun play(context: Context = appCtx) {
        if (!ReadConfig.ttsBgmEnabled) return
        val path = ReadConfig.ttsBgmPath ?: getTracks(context).firstOrNull()?.path ?: return

        try {
            val baseVol = (ReadConfig.ttsBgmVolume / 100f).coerceIn(0f, 1f)
            val effVol = (baseVol * currentVolumeMultiplier).coerceIn(0f, 1f)

            if (mediaPlayer != null && currentLoadedPath == path) {
                mediaPlayer?.setVolume(effVol, effVol)
                if (mediaPlayer?.isPlaying != true) {
                    mediaPlayer?.start()
                }
                return
            }

            stop()

            val player = MediaPlayer().apply {
                setDataSource(path)
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                isLooping = true
                prepare()
                setVolume(effVol, effVol)
                start()
            }
            mediaPlayer = player
            currentLoadedPath = path
            isPreviewing = false
        } catch (e: Exception) {
            LogUtils.e(TAG, "Lỗi khi phát nhạc nền: ${e.message}")
            stop()
        }
    }

    /**
     * Pause background music
     */
    @Synchronized
    fun pause() {
        fadeJob?.cancel()
        try {
            if (mediaPlayer?.isPlaying == true) {
                mediaPlayer?.pause()
            }
        } catch (e: Exception) {
            LogUtils.e(TAG, "Lỗi khi tạm dừng nhạc nền: ${e.message}")
        }
    }

    /**
     * Stop and release player
     */
    @Synchronized
    fun stop() {
        fadeJob?.cancel()
        isDucked = false
        currentVolumeMultiplier = 1.0f
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        } catch (e: Exception) {
            // ignored
        } finally {
            mediaPlayer = null
            currentLoadedPath = null
            isPreviewing = false
        }
    }

    /**
     * Preview a track briefly
     */
    @Synchronized
    fun preview(context: Context, path: String) {
        try {
            stop()
            val player = MediaPlayer().apply {
                setDataSource(path)
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                isLooping = true
                prepare()
                val vol = (ReadConfig.ttsBgmVolume / 100f).coerceIn(0.2f, 1f)
                setVolume(vol, vol)
                start()
            }
            mediaPlayer = player
            currentLoadedPath = path
            isPreviewing = true
        } catch (e: Exception) {
            LogUtils.e(TAG, "Lỗi khi nghe thử nhạc nền: ${e.message}")
        }
    }

    /**
     * Stop preview and restore state
     */
    @Synchronized
    fun stopPreview(context: Context = appCtx, isTtsPlaying: Boolean = false) {
        stop()
        if (ReadConfig.ttsBgmEnabled && isTtsPlaying) {
            play(context)
        }
    }

    /**
     * Generate default soothing ambient zen chime tone WAVs if no tracks exist.
     */
    fun ensureDefaultTrack(context: Context) {
        val bgmDir = File(context.filesDir, "bgm").apply { mkdirs() }
        val defaultFile1 = File(bgmDir, "Thien_Nhien_Em_Diu.wav")
        val defaultFile2 = File(bgmDir, "Mua_Roi_Thu_Gian.wav")
        val defaultFile3 = File(bgmDir, "Song_Bien_Em_Dem.wav")

        var changed = false
        if (!defaultFile1.exists()) {
            runCatching { generateAmbientWav(defaultFile1, durationSeconds = 8) }
            changed = true
        }
        if (!defaultFile2.exists()) {
            runCatching { generateRainWav(defaultFile2, durationSeconds = 8) }
            changed = true
        }
        if (!defaultFile3.exists()) {
            runCatching { generateOceanWavesWav(defaultFile3, durationSeconds = 10) }
            changed = true
        }

        val jsonStr = ReadConfig.ttsBgmTracks
        if (jsonStr.isBlank() || changed) {
            val existing = mutableListOf<BgmTrack>()
            if (jsonStr.isNotBlank()) {
                runCatching {
                    val array = JSONArray(jsonStr)
                    for (i in 0 until array.length()) {
                        val obj = array.getJSONObject(i)
                        val path = obj.getString("path")
                        val name = obj.getString("name")
                        if (File(path).exists()) {
                            existing.add(BgmTrack(path, name))
                        }
                    }
                }
            }

            val defaultTracks = listOf(
                BgmTrack(defaultFile1.absolutePath, "Thiên nhiên êm dịu (Mặc định)"),
                BgmTrack(defaultFile2.absolutePath, "Mưa rơi thư giãn (Ambient Rain)"),
                BgmTrack(defaultFile3.absolutePath, "Sóng biển êm đềm (Ocean Waves)")
            )

            for (dt in defaultTracks) {
                if (existing.none { it.path == dt.path }) {
                    existing.add(dt)
                }
            }

            val currentPath = ReadConfig.ttsBgmPath
            val tracksWithSelection = existing.map { t ->
                t.copy(isSelected = t.path == currentPath || (currentPath.isNullOrBlank() && t.path == defaultFile1.absolutePath))
            }
            saveTracks(tracksWithSelection)
            if (ReadConfig.ttsBgmPath.isNullOrBlank()) {
                ReadConfig.ttsBgmPath = defaultFile1.absolutePath
            }
        }
    }

    private fun writeWavHeader(raf: RandomAccessFile, sampleRate: Int, numSamples: Int, numChannels: Int = 1, bitsPerSample: Int = 16) {
        val byteRate = sampleRate * numChannels * bitsPerSample / 8
        val blockAlign = numChannels * bitsPerSample / 8
        val subChunk2Size = numSamples * numChannels * bitsPerSample / 8
        val chunkSize = 36 + subChunk2Size

        raf.setLength(0)
        raf.writeBytes("RIFF")
        raf.writeInt(Integer.reverseBytes(chunkSize))
        raf.writeBytes("WAVE")
        raf.writeBytes("fmt ")
        raf.writeInt(Integer.reverseBytes(16))
        raf.writeShort(java.lang.Short.reverseBytes(1.toShort()).toInt())
        raf.writeShort(java.lang.Short.reverseBytes(numChannels.toShort()).toInt())
        raf.writeInt(Integer.reverseBytes(sampleRate))
        raf.writeInt(Integer.reverseBytes(byteRate))
        raf.writeShort(java.lang.Short.reverseBytes(blockAlign.toShort()).toInt())
        raf.writeShort(java.lang.Short.reverseBytes(bitsPerSample.toShort()).toInt())
        raf.writeBytes("data")
        raf.writeInt(Integer.reverseBytes(subChunk2Size))
    }

    /**
     * Generates a 22.05kHz 16-bit mono gentle ambient chord loop (C major 9th peaceful chord with gentle binaural shimmer)
     */
    private fun generateAmbientWav(file: File, durationSeconds: Int = 8) {
        val sampleRate = 22050
        val numSamples = sampleRate * durationSeconds

        RandomAccessFile(file, "rw").use { raf ->
            writeWavHeader(raf, sampleRate, numSamples)

            // Soothing chord frequencies: C3 (130.81Hz), G3 (196.0Hz), C4 (261.63Hz), E4 (329.63Hz), B4 (493.88Hz)
            val freqs = doubleArrayOf(130.81, 196.00, 261.63, 329.63, 493.88)
            val weights = doubleArrayOf(0.35, 0.25, 0.20, 0.15, 0.08)

            for (i in 0 until numSamples) {
                val t = i.toDouble() / sampleRate
                val loopFade = sin(PI * i / numSamples).coerceIn(0.0, 1.0)
                var sampleVal = 0.0
                for (j in freqs.indices) {
                    val f = freqs[j]
                    val w = weights[j]
                    val mod = 1.0 + 0.003 * sin(2.0 * PI * 0.25 * t)
                    sampleVal += w * sin(2.0 * PI * f * mod * t)
                }
                val shimmer = (Math.random() - 0.5) * 0.02
                val finalSample = ((sampleVal + shimmer) * loopFade * 0.40).coerceIn(-1.0, 1.0)
                val pcm16 = (finalSample * 32767).toInt().toShort()
                raf.writeShort(java.lang.Short.reverseBytes(pcm16).toInt())
            }
        }
    }

    /**
     * Generates a gentle ambient rainfall soundscape
     */
    private fun generateRainWav(file: File, durationSeconds: Int = 8) {
        val sampleRate = 22050
        val numSamples = sampleRate * durationSeconds

        RandomAccessFile(file, "rw").use { raf ->
            writeWavHeader(raf, sampleRate, numSamples)
            var brownNoise = 0.0
            for (i in 0 until numSamples) {
                val loopFade = sin(PI * i / numSamples).coerceIn(0.0, 1.0)
                val white = (Math.random() - 0.5) * 2.0
                brownNoise = (brownNoise + (0.04 * white)) / 1.04
                val ping = if (Math.random() < 0.0008) (Math.random() * 0.4) else 0.0
                val sampleVal = (brownNoise * 0.75 + ping) * loopFade * 0.35
                val pcm16 = (sampleVal.coerceIn(-1.0, 1.0) * 32767).toInt().toShort()
                raf.writeShort(java.lang.Short.reverseBytes(pcm16).toInt())
            }
        }
    }

    /**
     * Generates a calming ocean wave swell loop
     */
    private fun generateOceanWavesWav(file: File, durationSeconds: Int = 10) {
        val sampleRate = 22050
        val numSamples = sampleRate * durationSeconds

        RandomAccessFile(file, "rw").use { raf ->
            writeWavHeader(raf, sampleRate, numSamples)
            var pinkNoise = 0.0
            for (i in 0 until numSamples) {
                val t = i.toDouble() / sampleRate
                val loopFade = sin(PI * i / numSamples).coerceIn(0.0, 1.0)
                val swell = (sin(2.0 * PI * t / 5.0) + 1.0) * 0.5
                val white = (Math.random() - 0.5) * 2.0
                pinkNoise = pinkNoise * 0.96 + white * 0.04
                val sampleVal = (pinkNoise * (0.3 + 0.7 * swell)) * loopFade * 0.45
                val pcm16 = (sampleVal.coerceIn(-1.0, 1.0) * 32767).toInt().toShort()
                raf.writeShort(java.lang.Short.reverseBytes(pcm16).toInt())
            }
        }
    }
}
