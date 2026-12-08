package io.legado.app.ui.config.tts.clone

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Lightweight, resilient in-app WAV audio recorder for VieNeu Voice Cloning.
 * Supports universal hardware sample rates (16kHz, 44.1kHz, 48kHz, 24kHz)
 * with atomic WAV header finalization.
 */
class WavAudioRecorder(private val context: Context) {

    private var audioRecord: AudioRecord? = null
    private var recordJob: Job? = null
    private var outputFile: File? = null

    @Volatile
    var isRecording: Boolean = false
        private set

    @Volatile
    var maxAmplitude: Int = 0
        private set

    @Volatile
    var actualSampleRate: Int = 16000
        private set

    @SuppressLint("MissingPermission")
    fun start(scope: CoroutineScope, onStopAuto: () -> Unit): File {
        stop()
        val file = File(context.cacheDir, "cloning_recorded_sample.wav")
        if (file.exists()) file.delete()
        outputFile = file

        val channelConfig = AudioFormat.CHANNEL_IN_MONO
        val audioFormat = AudioFormat.ENCODING_PCM_16BIT

        // Probe hardware supported sample rates (prefer 16k or 24k, fallback to 44.1k/48k)
        val rateCandidates = listOf(16000, 24000, 44100, 48000)
        var selectedRecord: AudioRecord? = null
        var selectedRate = 16000
        var selectedBufferSize = 4096

        for (rate in rateCandidates) {
            val minBuf = AudioRecord.getMinBufferSize(rate, channelConfig, audioFormat)
            if (minBuf > 0) {
                val bufSize = (minBuf * 2).coerceAtLeast(4096)
                try {
                    val record = AudioRecord(
                        MediaRecorder.AudioSource.MIC,
                        rate,
                        channelConfig,
                        audioFormat,
                        bufSize,
                    )
                    if (record.state == AudioRecord.STATE_INITIALIZED) {
                        selectedRecord = record
                        selectedRate = rate
                        selectedBufferSize = bufSize
                        break
                    } else {
                        record.release()
                    }
                } catch (_: Throwable) {
                }
            }
        }

        checkNotNull(selectedRecord) { "Không thể khởi tạo bộ thu âm AudioRecord trên thiết bị" }
        actualSampleRate = selectedRate
        audioRecord = selectedRecord

        try {
            selectedRecord.startRecording()
        } catch (e: Throwable) {
            selectedRecord.release()
            audioRecord = null
            throw IllegalStateException("Không thể bắt đầu thu âm: ${e.localizedMessage}")
        }
        isRecording = true

        val bufferSize = selectedBufferSize
        val sampleRate = selectedRate

        recordJob = scope.launch(Dispatchers.IO) {
            var totalBytesWritten = 0L
            try {
                FileOutputStream(file).use { fos ->
                    // Write placeholder 44-byte WAV header
                    fos.write(ByteArray(44))

                    val buffer = ShortArray(bufferSize / 2)
                    val byteBuffer = ByteBuffer.allocate(bufferSize).order(ByteOrder.LITTLE_ENDIAN)

                    while (isActive && isRecording) {
                        val readCount = selectedRecord.read(buffer, 0, buffer.size)
                        if (readCount > 0) {
                            byteBuffer.clear()
                            var currentMax = 0
                            for (i in 0 until readCount) {
                                val sample = buffer[i]
                                byteBuffer.putShort(sample)
                                val absVal = kotlin.math.abs(sample.toInt())
                                if (absVal > currentMax) currentMax = absVal
                            }
                            maxAmplitude = currentMax
                            fos.write(byteBuffer.array(), 0, readCount * 2)
                            totalBytesWritten += readCount * 2
                        }
                    }
                    fos.flush()
                }
            } finally {
                if (file.isFile && totalBytesWritten > 0) {
                    runCatching {
                        writeWavHeader(file, sampleRate, 1, 16, totalBytesWritten)
                    }
                }
            }
        }

        return file
    }

    fun stop(): File? {
        if (!isRecording && outputFile != null) return outputFile
        isRecording = false

        runCatching {
            audioRecord?.stop()
            audioRecord?.release()
        }
        audioRecord = null
        maxAmplitude = 0

        // Await coroutine completion so FileOutputStream is closed before writing header
        val job = recordJob
        recordJob = null
        if (job != null && job.isActive) {
            runBlocking {
                withTimeoutOrNull(600) { job.join() }
            }
        }

        val file = outputFile
        if (file != null && file.isFile && file.length() > 44) {
            val pcmDataLength = file.length() - 44
            runCatching {
                writeWavHeader(file, actualSampleRate, 1, 16, pcmDataLength)
            }
        }
        return file
    }

    private fun writeWavHeader(
        file: File,
        sampleRate: Int,
        channels: Int,
        bitsPerSample: Int,
        dataLength: Long,
    ) {
        val totalLength = dataLength + 36
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val blockAlign = channels * bitsPerSample / 8

        RandomAccessFile(file, "rw").use { raf ->
            raf.seek(0)
            raf.writeBytes("RIFF")
            raf.writeInt(Integer.reverseBytes(totalLength.toInt()))
            raf.writeBytes("WAVE")
            raf.writeBytes("fmt ")
            raf.writeInt(Integer.reverseBytes(16)) // Subchunk1Size (16 for PCM)
            raf.writeShort(java.lang.Short.reverseBytes(1.toShort()).toInt()) // AudioFormat (1 = PCM)
            raf.writeShort(java.lang.Short.reverseBytes(channels.toShort()).toInt())
            raf.writeInt(Integer.reverseBytes(sampleRate))
            raf.writeInt(Integer.reverseBytes(byteRate))
            raf.writeShort(java.lang.Short.reverseBytes(blockAlign.toShort()).toInt())
            raf.writeShort(java.lang.Short.reverseBytes(bitsPerSample.toShort()).toInt())
            raf.writeBytes("data")
            raf.writeInt(Integer.reverseBytes(dataLength.toInt()))
        }
    }
}
