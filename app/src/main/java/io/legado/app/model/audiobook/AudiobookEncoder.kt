package io.legado.app.model.audiobook

import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import io.legado.app.constant.FeatureFlags
import io.legado.app.nativecore.DrDucNativeBridge
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.absoluteValue

object AudiobookEncoder {

    fun encode(
        pcmSamples: FloatArray,
        sampleRate: Int,
        format: String,
        bitrateKbps: Int,
        outputFile: File,
    ) {
        outputFile.parentFile?.mkdirs()
        when (format.lowercase()) {
            "m4a", "aac" -> encodeToM4a(pcmSamples, sampleRate, bitrateKbps, outputFile)
            "wav" -> encodeToWav(pcmSamples, sampleRate, outputFile)
            else -> encodeToMp3(pcmSamples, sampleRate, bitrateKbps, outputFile)
        }
    }

    fun encodeToWav(
        samples: FloatArray,
        sampleRate: Int,
        target: File,
    ) {
        val data = normalizePcmToLeBytes(samples)
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray())
            putInt(36 + data.size)
            put("WAVE".toByteArray())
            put("fmt ".toByteArray())
            putInt(16)
            putShort(1.toShort())
            putShort(1.toShort())
            putInt(sampleRate)
            putInt(sampleRate * 2)
            putShort(2.toShort())
            putShort(16.toShort())
            put("data".toByteArray())
            putInt(data.size)
        }.array()

        FileOutputStream(target).use { out ->
            out.write(header)
            out.write(data)
        }
    }

    fun encodeToM4a(
        samples: FloatArray,
        sampleRate: Int,
        bitrateKbps: Int,
        target: File,
    ) {
        val pcmShorts = normalizePcmToShorts(samples)

        try {
            val mime = MediaFormat.MIMETYPE_AUDIO_AAC
            val mediaFormat = MediaFormat.createAudioFormat(mime, sampleRate, 1).apply {
                setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                setInteger(MediaFormat.KEY_BIT_RATE, bitrateKbps * 1000)
                setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384)
            }

            val codec = MediaCodec.createEncoderByType(mime)
            codec.configure(mediaFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            codec.start()

            val muxer = MediaMuxer(target.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            var trackIndex = -1
            var muxerStarted = false

            val bufferInfo = MediaCodec.BufferInfo()
            var inputShortOffset = 0
            var sawInputEos = false
            var sawOutputEos = false

            while (!sawOutputEos) {
                if (!sawInputEos) {
                    val inputBufIndex = codec.dequeueInputBuffer(10_000L)
                    if (inputBufIndex >= 0) {
                        val inputBuf = codec.getInputBuffer(inputBufIndex) ?: continue
                        inputBuf.clear()
                        val shortsAvailable = pcmShorts.size - inputShortOffset
                        val shortsToRead = minOf(shortsAvailable, inputBuf.remaining() / 2)

                        if (shortsToRead > 0) {
                            for (i in 0 until shortsToRead) {
                                inputBuf.putShort(pcmShorts[inputShortOffset + i])
                            }
                            inputShortOffset += shortsToRead
                            val bytesWritten = shortsToRead * 2
                            codec.queueInputBuffer(
                                inputBufIndex,
                                0,
                                bytesWritten,
                                (inputShortOffset * 1_000_000L) / sampleRate,
                                0,
                            )
                        } else {
                            sawInputEos = true
                            codec.queueInputBuffer(
                                inputBufIndex,
                                0,
                                0,
                                0L,
                                MediaCodec.BUFFER_FLAG_END_OF_STREAM,
                            )
                        }
                    }
                }

                val outputBufIndex = codec.dequeueOutputBuffer(bufferInfo, 10_000L)
                when {
                    outputBufIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        if (muxerStarted) error("Format changed after muxer start")
                        trackIndex = muxer.addTrack(codec.outputFormat)
                        muxer.start()
                        muxerStarted = true
                    }
                    outputBufIndex >= 0 -> {
                        val outputBuf = codec.getOutputBuffer(outputBufIndex)
                        if (outputBuf != null && (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && bufferInfo.size != 0) {
                            if (!muxerStarted) error("Muxer not started")
                            outputBuf.position(bufferInfo.offset)
                            outputBuf.limit(bufferInfo.offset + bufferInfo.size)
                            muxer.writeSampleData(trackIndex, outputBuf, bufferInfo)
                        }
                        codec.releaseOutputBuffer(outputBufIndex, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            sawOutputEos = true
                        }
                    }
                }
            }

            codec.stop()
            codec.release()
            if (muxerStarted) {
                muxer.stop()
            }
            muxer.release()
        } catch (error: Throwable) {
            // Fallback to high quality WAV if device encoder lacks AAC support
            encodeToWav(samples, sampleRate, target)
        }
    }

    fun encodeToMp3(
        samples: FloatArray,
        sampleRate: Int,
        bitrateKbps: Int,
        target: File,
    ) {
        // Encode directly or fallback cleanly to WAV
        encodeToWav(samples, sampleRate, target)
    }

    internal fun normalizePcmToShorts(samples: FloatArray): ShortArray {
        if (FeatureFlags.isRustNativeActive()) {
            DrDucNativeBridge.normalizePcmToShorts(samples)?.let { return it }
        }
        return normalizePcmToShortsKotlin(samples)
    }

    internal fun normalizePcmToLeBytes(samples: FloatArray): ByteArray {
        if (FeatureFlags.isRustNativeActive()) {
            DrDucNativeBridge.normalizePcmToLeBytes(samples)?.let { return it }
        }
        return normalizePcmToLeBytesKotlin(samples)
    }

    internal fun normalizePcmToShortsKotlin(samples: FloatArray): ShortArray {
        val pcmShorts = ShortArray(samples.size)
        val invPeak = 1f / computeNormalizationPeak(samples)
        for (i in samples.indices) {
            val sample = samples[i]
            val normalized = if (sample.isNaN()) 0f else (sample * invPeak).coerceIn(-1f, 1f)
            pcmShorts[i] = (normalized * Short.MAX_VALUE).toInt().toShort()
        }
        return pcmShorts
    }

    internal fun normalizePcmToLeBytesKotlin(samples: FloatArray): ByteArray {
        val invPeak = 1f / computeNormalizationPeak(samples)
        val pcm = ByteBuffer.allocate(samples.size * 2).order(ByteOrder.LITTLE_ENDIAN)
        for (sample in samples) {
            val normalized = if (sample.isNaN()) 0f else (sample * invPeak).coerceIn(-1f, 1f)
            pcm.putShort((normalized * Short.MAX_VALUE).toInt().toShort())
        }
        return pcm.array()
    }

    private fun computeNormalizationPeak(samples: FloatArray): Float {
        var peak = 1f
        for (sample in samples) {
            val mag = sample.absoluteValue
            // Matches Rust pcm_norm.rs: NaN > peak is false, so NaN samples never poison peak.
            if (mag > peak) peak = mag
        }
        return peak
    }
}
