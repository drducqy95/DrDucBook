package io.legado.app.model.tts.piper

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Coroutine-based streaming audio player using Android [AudioTrack].
 * Supports streaming playback of PCM float audio samples with sub-millisecond response.
 */
class PiperAudioStreamer(
    val sampleRate: Int = 22050,
) {
    private var audioTrack: AudioTrack? = null
    private val isPlaying = AtomicBoolean(false)

    private fun getOrCreateAudioTrack(): AudioTrack {
        audioTrack?.let { return it }

        val minBufferSize = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_FLOAT,
        ).coerceAtLeast(sampleRate * 2)

        val track = AudioTrack(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build(),
            AudioFormat.Builder()
                .setSampleRate(sampleRate)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .setEncoding(AudioFormat.ENCODING_PCM_FLOAT)
                .build(),
            minBufferSize,
            AudioTrack.MODE_STREAM,
            AudioManager.AUDIO_SESSION_ID_GENERATE,
        )

        audioTrack = track
        return track
    }

    /**
     * Plays audio samples in streaming mode.
     */
    suspend fun playSamples(
        samples: FloatArray,
        chunkSize: Int = 4096,
        onProgress: (progress: Float) -> Unit = {},
    ) = withContext(Dispatchers.IO) {
        if (samples.isEmpty()) return@withContext

        val track = getOrCreateAudioTrack()
        if (track.playState != AudioTrack.PLAYSTATE_PLAYING) {
            track.play()
        }
        isPlaying.set(true)

        var offset = 0
        val total = samples.size

        try {
            while (offset < total && isPlaying.get()) {
                coroutineContext.ensureActive()
                val count = (total - offset).coerceAtMost(chunkSize)
                val written = track.write(samples, offset, count, AudioTrack.WRITE_BLOCKING)
                if (written < 0) break
                offset += count
                onProgress(offset.toFloat() / total)
            }
        } catch (e: CancellationException) {
            stop()
            throw e
        }
    }

    fun stop() {
        isPlaying.set(false)
        try {
            audioTrack?.apply {
                if (playState == AudioTrack.PLAYSTATE_PLAYING) {
                    pause()
                    flush()
                }
            }
        } catch (_: Throwable) {}
    }

    fun release() {
        stop()
        try {
            audioTrack?.release()
        } catch (_: Throwable) {}
        audioTrack = null
    }
}
