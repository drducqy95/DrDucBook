package io.legado.app.model.tts

import android.content.Context
import androidx.annotation.Keep
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

internal class VieNeuAudioCppTtsEngine(
    context: Context,
    private val model: LocalTtsModel,
) : LocalTtsSynthesisEngine {

    private val appContext = context.applicationContext
    private val modelDirectory = File(model.directoryPath)
    private val lock = Any()
    @Volatile
    private var isClosed = false
    private var nativeHandle: Long = 0L

    init {
        check(model.engine == LocalTtsModelRegistry.ENGINE_VIENEU_AUDIO_CPP) {
            "LOCAL_TTS_ENGINE_INVALID"
        }
        val cache = appContext.cacheDir
        if (!cache.exists()) cache.mkdirs()
        runCatching {
            android.system.Os.setenv("TMPDIR", cache.absolutePath, true)
        }
        val modelFile = File(modelDirectory, "model.gguf").takeIf { it.isFile }
            ?: File(modelDirectory, "vieneu-v3-turbo.gguf").takeIf { it.isFile }
            ?: File(modelDirectory, "model.gguf")

        val g2pFile = File(modelDirectory, "sea_g2p.bin").takeIf { it.isFile }
            ?: File(modelDirectory.parentFile, "7669656e65752d6e616e6f31/sea_g2p.bin").takeIf { it.isFile }
            ?: File(appContext.filesDir, "external_assets/tts_models/vieneu_nano/sea_g2p.bin").takeIf { it.isFile }
            ?: File(modelDirectory, "sea_g2p.bin")

        VieNeuAudioCppNative.ensureLoaded()
        nativeHandle = VieNeuAudioCppNative.create(
            modelPath = modelFile.absolutePath,
            g2pDictionaryPath = g2pFile.absolutePath,
            g2pLibraryPath = File(appContext.applicationInfo.nativeLibraryDir, "libsea_g2p_rs.so").absolutePath,
            threads = Runtime.getRuntime().availableProcessors().coerceIn(2, 4),
        )
    }

    override suspend fun synthesize(text: String, voiceId: Int, speed: Float): FloatArray =
        withContext(Dispatchers.IO) {
            if (text.length > 260) {
                val chunks = TtsTextSplitter.splitIntoChunks(text, 240)
                val pause = FloatArray((model.sampleRate * 0.08f).toInt())
                val sampleList = ArrayList<FloatArray>(chunks.size * 2)
                for ((idx, chunk) in chunks.withIndex()) {
                    val chunkSamples = synthesize(chunk, voiceId, speed)
                    if (chunkSamples.isNotEmpty()) {
                        sampleList.add(chunkSamples)
                        if (idx < chunks.lastIndex) sampleList.add(pause)
                    }
                }
                val total = sampleList.sumOf { it.size }
                val merged = FloatArray(total)
                var offset = 0
                for (arr in sampleList) {
                    System.arraycopy(arr, 0, merged, offset, arr.size)
                    offset += arr.size
                }
                return@withContext merged
            }
            val handle = synchronized(lock) {
                if (isClosed || nativeHandle == 0L) return@withContext FloatArray(0)
                nativeHandle
            }
            val voice = model.voices.firstOrNull { it.id == voiceId } ?: model.voices.first()
            val voiceDirectory = File(modelDirectory, "voices/${voice.id}")
            try {
                VieNeuAudioCppNative.synthesize(
                    nativeHandle = handle,
                    text = text,
                    language = "Auto",
                    referenceCodesPath = File(voiceDirectory, "ref_codes.txt").absolutePath,
                    speakerEmbeddingPath = File(voiceDirectory, "speaker.emb.txt").absolutePath,
                    speakingRate = speed,
                )
            } catch (error: Throwable) {
                if (isClosed) FloatArray(0) else throw error
            }
        }

    override fun close() {
        val handleToClose = synchronized(lock) {
            if (isClosed) return
            isClosed = true
            val handle = nativeHandle
            nativeHandle = 0L
            handle
        }
        if (handleToClose != 0L) {
            runCatching { VieNeuAudioCppNative.close(handleToClose) }
        }
    }
}

@Keep
private object VieNeuAudioCppNative {
    @Volatile
    private var loaded = false

    @Synchronized
    fun ensureLoaded() {
        if (loaded) return
        try {
            System.loadLibrary("sea_g2p_rs")
            System.loadLibrary("legado_vieneu_tts")
            loaded = true
        } catch (error: UnsatisfiedLinkError) {
            throw IllegalStateException(
                "VieNeu-TTS cần runtime audio.cpp và SEA-G2P cho Android. Chạy scripts/setup-vieneu-tts-runtime.ps1 rồi build lại.",
                error,
            )
        }
    }

    external fun create(
        modelPath: String,
        g2pDictionaryPath: String,
        g2pLibraryPath: String,
        threads: Int,
    ): Long

    external fun synthesize(
        nativeHandle: Long,
        text: String,
        language: String,
        referenceCodesPath: String,
        speakerEmbeddingPath: String,
        speakingRate: Float,
    ): FloatArray

    external fun close(nativeHandle: Long)
}
