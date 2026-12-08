package io.legado.app.model.tts

import io.legado.app.constant.FeatureFlags
import io.legado.app.nativecore.DrDucNativeBridge
import java.io.File
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.sin

/**
 * Audio feature extraction for VieNeu Voice Cloning:
 * - Reads WAV / PCM 16-bit Mono audio
 * - Computes 80-bin log-Mel spectrogram for ONNX speaker encoder
 */
object AudioFeatureExtractor {

    private const val N_MELS = 80
    private const val N_FFT = 512
    private const val HOP_LENGTH = 160
    private const val F_MIN = 20.0
    private const val F_MAX = 8000.0

    data class MelSpectrogramResult(
        val melData: FloatArray, // flattened [numFrames * 80]
        val numFrames: Int,
        val nMels: Int = N_MELS,
    )

    /**
     * Reads the sample rate from a 44-byte RIFF WAV header (offset 24, 32-bit LE integer).
     */
    fun readWavSampleRate(file: File): Int {
        if (!file.isFile || file.length() < 44) return 16000
        return try {
            val bytes = ByteArray(44)
            file.inputStream().use { it.read(bytes) }
            val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            val rate = bb.getInt(24)
            if (rate in 8000..96000) rate else 16000
        } catch (_: Throwable) {
            16000
        }
    }

    /**
     * Reads 16-bit PCM audio samples from a WAV file or stream, returning normalized [-1.0f, 1.0f].
     */
    fun readWavSamples(file: File): FloatArray {
        if (!file.isFile || file.length() < 44) return FloatArray(0)
        return try {
            file.inputStream().use { readWavSamples(it) }
        } catch (_: Throwable) {
            FloatArray(0)
        }
    }

    fun readWavSamples(input: InputStream): FloatArray {
        val bytes = input.readBytes()
        if (bytes.size < 44) return FloatArray(0)

        // Check RIFF header
        var dataOffset = 44
        if (bytes[0] == 'R'.code.toByte() && bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'F'.code.toByte() && bytes[3] == 'F'.code.toByte()
        ) {
            // Scan for "data" chunk
            for (i in 12 until bytes.size - 8) {
                if (bytes[i] == 'd'.code.toByte() && bytes[i + 1] == 'a'.code.toByte() &&
                    bytes[i + 2] == 't'.code.toByte() && bytes[i + 3] == 'a'.code.toByte()
                ) {
                    dataOffset = i + 8
                    break
                }
            }
        } else {
            // Raw PCM without header
            dataOffset = 0
        }

        val pcmByteCount = bytes.size - dataOffset
        if (pcmByteCount <= 1) return FloatArray(0)

        val numSamples = pcmByteCount / 2
        val samples = FloatArray(numSamples)
        val buffer = ByteBuffer.wrap(bytes, dataOffset, pcmByteCount).order(ByteOrder.LITTLE_ENDIAN)

        for (i in 0 until numSamples) {
            val s = buffer.short
            samples[i] = (s / 32768.0f).coerceIn(-1.0f, 1.0f)
        }
        return samples
    }

    /**
     * Computes 80-channel Log-Mel Spectrogram suitable for speaker_encoder.onnx [1, num_frames, 80].
     */
    fun computeMelSpectrogram(samples: FloatArray, sampleRate: Int = 16000): MelSpectrogramResult {
        if (FeatureFlags.isRustNativeActive()) {
            val nativeMel = DrDucNativeBridge.computeMelSpectrogram(samples, sampleRate)
            if (nativeMel != null && nativeMel.isNotEmpty() && nativeMel.size % N_MELS == 0) {
                return MelSpectrogramResult(nativeMel, nativeMel.size / N_MELS, N_MELS)
            }
        }
        return computeMelSpectrogramKotlin(samples, sampleRate)
    }

    internal fun computeMelSpectrogramKotlin(samples: FloatArray, sampleRate: Int = 16000): MelSpectrogramResult {
        if (samples.isEmpty()) {
            return MelSpectrogramResult(FloatArray(N_MELS), 1, N_MELS)
        }

        val numFrames = max(1, (samples.size - N_FFT) / HOP_LENGTH + 1)
        val window = FloatArray(N_FFT) { n ->
            (0.5 - 0.5 * cos(2.0 * PI * n / N_FFT)).toFloat()
        }

        val melFilters = createMelFilterbank(sampleRate, N_FFT, N_MELS, F_MIN, F_MAX)
        val melData = FloatArray(numFrames * N_MELS)

        val frameRe = DoubleArray(N_FFT)
        val frameIm = DoubleArray(N_FFT)
        val powerSpec = DoubleArray(N_FFT / 2 + 1)

        for (frameIdx in 0 until numFrames) {
            val startSample = frameIdx * HOP_LENGTH
            for (n in 0 until N_FFT) {
                val sampleIdx = startSample + n
                val sampleVal = if (sampleIdx < samples.size) samples[sampleIdx] else 0f
                frameRe[n] = (sampleVal * window[n]).toDouble()
                frameIm[n] = 0.0
            }

            // In-place FFT (N_FFT = 512 is power of 2)
            fftRadix2(frameRe, frameIm)

            for (k in 0..N_FFT / 2) {
                powerSpec[k] = frameRe[k] * frameRe[k] + frameIm[k] * frameIm[k]
            }

            // Apply 80 Mel filters and take log
            val outOffset = frameIdx * N_MELS
            for (m in 0 until N_MELS) {
                val filter = melFilters[m]
                var energy = 0.0
                for (k in 0..N_FFT / 2) {
                    energy += powerSpec[k] * filter[k]
                }
                val logMel = ln(max(energy, 1e-5)).toFloat()
                melData[outOffset + m] = logMel
            }
        }

        // Feature normalization across time (zero-mean per mel channel)
        for (m in 0 until N_MELS) {
            var sum = 0.0
            for (t in 0 until numFrames) {
                sum += melData[t * N_MELS + m]
            }
            val mean = (sum / numFrames).toFloat()
            for (t in 0 until numFrames) {
                melData[t * N_MELS + m] -= mean
            }
        }

        return MelSpectrogramResult(melData, numFrames, N_MELS)
    }

    private fun createMelFilterbank(
        sampleRate: Int,
        nFft: Int,
        nMels: Int,
        fMin: Double,
        fMax: Double,
    ): Array<DoubleArray> {
        fun hzToMel(hz: Double): Double = 2595.0 * log10(1.0 + hz / 700.0)
        fun melToHz(mel: Double): Double = 700.0 * (Math.pow(10.0, mel / 2595.0) - 1.0)

        val minMel = hzToMel(fMin)
        val maxMel = hzToMel(fMax)
        val melPoints = DoubleArray(nMels + 2) { i ->
            minMel + i * (maxMel - minMel) / (nMels + 1)
        }
        val binPoints = IntArray(nMels + 2) { i ->
            val hz = melToHz(melPoints[i])
            ((nFft + 1) * hz / sampleRate).toInt().coerceIn(0, nFft / 2)
        }

        val filters = Array(nMels) { DoubleArray(nFft / 2 + 1) }
        for (m in 0 until nMels) {
            val left = binPoints[m]
            val center = binPoints[m + 1]
            val right = binPoints[m + 2]

            for (k in left until center) {
                if (center > left) {
                    filters[m][k] = (k - left).toDouble() / (center - left)
                }
            }
            for (k in center until right) {
                if (right > center) {
                    filters[m][k] = (right - k).toDouble() / (right - center)
                }
            }
        }
        return filters
    }

    private fun fftRadix2(re: DoubleArray, im: DoubleArray) {
        val n = re.size
        var j = 0
        for (i in 0 until n - 1) {
            if (i < j) {
                val tempRe = re[i]
                re[i] = re[j]
                re[j] = tempRe
                val tempIm = im[i]
                im[i] = im[j]
                im[j] = tempIm
            }
            var k = n shr 1
            while (k <= j) {
                j -= k
                k = k shr 1
            }
            j += k
        }

        var len = 2
        while (len <= n) {
            val half = len shr 1
            val angle = -2.0 * PI / len
            val wStepRe = cos(angle)
            val wStepIm = sin(angle)

            var i = 0
            while (i < n) {
                var wRe = 1.0
                var wIm = 0.0
                for (k in 0 until half) {
                    val uRe = re[i + k]
                    val uIm = im[i + k]
                    val vRe = re[i + k + half] * wRe - im[i + k + half] * wIm
                    val vIm = re[i + k + half] * wIm + im[i + k + half] * wRe

                    re[i + k] = uRe + vRe
                    im[i + k] = uIm + vIm
                    re[i + k + half] = uRe - vRe
                    im[i + k + half] = uIm - vIm

                    val nextWRe = wRe * wStepRe - wIm * wStepIm
                    val nextWIm = wRe * wStepIm + wIm * wStepRe
                    wRe = nextWRe
                    wIm = nextWIm
                }
                i += len
            }
            len = len shl 1
        }
    }
}
