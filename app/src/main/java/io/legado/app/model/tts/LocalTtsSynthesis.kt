package io.legado.app.model.tts

import android.content.Context
import io.legado.app.help.text.TtsWordProcessor
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest
import kotlin.math.absoluteValue

import io.legado.app.ui.config.readConfig.ReadConfig

/** Shared, serialized local-model synthesis for reader and WebService requests. */
object LocalTtsSynthesis {
    const val WAV_HEADER_SIZE = 44
    private val mutex = Mutex()
    private val cachedEngines = java.util.concurrent.ConcurrentHashMap<String, LocalTtsSynthesisEngine>()

    private data class ResolvedTarget(
        val model: LocalTtsModel,
        val voiceId: Int,
        val cleanText: String,
        val targetFile: File,
    )

    private fun resolveTarget(
        context: Context,
        engineReference: String,
        text: String,
        speed: Float,
    ): ResolvedTarget? {
        val reference = parseLocalTtsEngine(engineReference) ?: return null
        val model = findModel(context, reference.modelId) ?: return null
        val voiceId = reference.voiceId.takeIf { id -> model.voices.any { it.id == id } }
            ?: model.defaultVoiceId
        val cleanText = TtsWordProcessor.process(text, speechTextScope(model))
            .takeIf(String::isNotBlank)
            ?: return null
        val root = getCacheRoot(context)
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("v16\u0000${model.id}\u0000$voiceId\u0000$cleanText".toByteArray())
            .joinToString("") { "%02x".format(it) }
        val target = File(root, "$digest.wav")
        return ResolvedTarget(model, voiceId, cleanText, target)
    }

    fun getCacheRoot(context: Context): File {
        // Prioritize internal private cacheDir (/data/user/0/.../cache/local_tts_audio)
        // to prevent EACCES (Permission denied) across app updates/UID changes and ensure high-throughput I/O.
        val dir = File(context.cacheDir, "local_tts_audio")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun speechTextScope(context: Context, engineReference: String): String? {
        val reference = parseLocalTtsEngine(engineReference) ?: return null
        val model = findModel(context, reference.modelId) ?: return null
        return speechTextScope(model)
    }

    private fun findModel(context: Context, modelId: String): LocalTtsModel? {
        val registry = LocalTtsModelRegistry(context)
        registry.get(modelId)?.let { return it }
        val models = registry.list()
        return models.firstOrNull { it.engine == LocalTtsModelRegistry.ENGINE_ZEROTTS }
            ?: models.firstOrNull()
    }

    private fun speechTextScope(model: LocalTtsModel): String? {
        val language = model.language.substringBefore('-').substringBefore('_')
        return TtsWordProcessor.PIPER_VI_SCOPE.takeIf {
            model.engine == LocalTtsModelRegistry.ENGINE_PIPER_VITS && language.equals("vi", ignoreCase = true)
        }
    }

    fun getCachedWav(
        context: Context,
        engineReference: String,
        text: String,
        speed: Float = 1.0f,
    ): File? {
        val resolved = resolveTarget(context, engineReference, text, speed) ?: return null
        return if (resolved.targetFile.isFile && resolved.targetFile.length() > WAV_HEADER_SIZE.toLong()) {
            resolved.targetFile
        } else {
            null
        }
    }

    suspend fun synthesizeToWav(
        context: Context,
        engineReference: String,
        text: String,
        speed: Float = 1.0f,
        onProgress: ((currentChunk: Int, totalChunks: Int) -> Unit)? = null,
    ): File {
        getCachedWav(context, engineReference, text, speed)?.let { return it }
        return withContext(NonCancellable) {
            mutex.withLock {
                val resolved = resolveTarget(context, engineReference, text, speed)
                    ?: error("LOCAL_TTS_ENGINE_INVALID")
                if (!resolved.targetFile.isFile || resolved.targetFile.length() <= WAV_HEADER_SIZE.toLong()) {
                    android.util.Log.i("LocalTTS", "SYNTH input='${text.take(100)}' → clean='${resolved.cleanText.take(100)}'")
                    val engine = getOrCreateEngine(context, resolved.model)
                    val isVieNeuNano = resolved.model.engine == LocalTtsModelRegistry.ENGINE_VIENEU_NANO_ONNX
                    val maxWords = if (isVieNeuNano) 50 else TtsTextSplitter.DEFAULT_MAX_CLAUSE_WORDS
                    val maxChars = if (isVieNeuNano) 280 else TtsTextSplitter.DEFAULT_MAX_CLAUSE_CHARS
                    val commaThreshold = if (isVieNeuNano) 50 else TtsTextSplitter.COMMA_SPLIT_WORD_THRESHOLD
                    val chunks = TtsTextSplitter.splitIntoClauses(
                        resolved.cleanText,
                        maxWords = maxWords,
                        maxChars = maxChars,
                        commaSplitThreshold = commaThreshold,
                    )
                    if (chunks.size > 1) {
                        android.util.Log.i("LocalTTS", "SYNTH split into ${chunks.size} clauses: ${chunks.mapIndexed { i, c -> "[$i]${c.take(40)}" }}")
                    }
                    val samples = if (chunks.size <= 1) {
                        onProgress?.invoke(1, 1)
                        engine.synthesize(resolved.cleanText, resolved.voiceId, speed)
                    } else {
                        val sampleRate = resolved.model.sampleRate
                        val sampleList = ArrayList<FloatArray>(chunks.size * 2)
                        for ((idx, chunk) in chunks.withIndex()) {
                            onProgress?.invoke(idx + 1, chunks.size)
                            val chunkSamples = engine.synthesize(chunk, resolved.voiceId, speed)
                            if (chunkSamples.isNotEmpty()) {
                                sampleList.add(chunkSamples)
                                if (idx < chunks.lastIndex) {
                                    val trimmedChunk = chunk.trimEnd()
                                    val pauseSec = when {
                                        trimmedChunk.endsWith(",") || trimmedChunk.endsWith("，") ||
                                        trimmedChunk.endsWith(";") || trimmedChunk.endsWith("；") ||
                                        trimmedChunk.endsWith(":") || trimmedChunk.endsWith("：") ||
                                        trimmedChunk.endsWith("—") || trimmedChunk.endsWith("–") -> {
                                            // VieNeuNano trimAndFade already provides 12ms tail + 8ms lead-in (20ms smooth acoustic gap);
                                            // adding extra silence causes stuttering and breaking natural flow.
                                            if (isVieNeuNano) 0.0f else 0.015f
                                        }
                                        trimmedChunk.endsWith(".") || trimmedChunk.endsWith("。") ||
                                        trimmedChunk.endsWith("!") || trimmedChunk.endsWith("！") ||
                                        trimmedChunk.endsWith("?") || trimmedChunk.endsWith("？") ||
                                        trimmedChunk.endsWith("…") -> {
                                            if (isVieNeuNano) 0.06f else 0.08f
                                        }
                                        else -> 0.0f
                                    }
                                    if (pauseSec > 0f) {
                                        sampleList.add(FloatArray((sampleRate * pauseSec).toInt()))
                                    }
                                }
                            }
                        }
                        val totalSize = sampleList.sumOf { it.size }
                        val merged = FloatArray(totalSize)
                        var offset = 0
                        for (arr in sampleList) {
                            System.arraycopy(arr, 0, merged, offset, arr.size)
                            offset += arr.size
                        }
                        merged
                    }
                    if (samples.isNotEmpty()) {
                        val finalSamples = if (isVieNeuNano) {
                            // VieNeu Nano's trimAndFade already preserves 40ms safety margin and 15ms cosine fade at the start.
                            // Prepending dead zeroes causes perceptible delay and stutter between ExoPlayer tracks.
                            samples
                        } else {
                            val sampleRate = resolved.model.sampleRate
                            val leadInSamples = (0.050f * sampleRate).toInt()
                            val padded = FloatArray(leadInSamples + samples.size)
                            System.arraycopy(samples, 0, padded, leadInSamples, samples.size)
                            val fadeLen = (0.003f * sampleRate).toInt().coerceAtMost(leadInSamples)
                            if (fadeLen > 0) {
                                for (i in 0 until fadeLen) {
                                    val ramp = (0.5 - 0.5 * kotlin.math.cos(Math.PI * i / fadeLen)).toFloat()
                                    padded[i] *= ramp
                                }
                            }
                            padded
                        }
                        writeWaveAtomically(
                            resolved.targetFile,
                            finalSamples,
                            resolved.model.sampleRate
                        )
                    }
                }
                resolved.targetFile
            }
        }
    }

    private fun getOrCreateEngine(context: Context, model: LocalTtsModel): LocalTtsSynthesisEngine {
        return synchronized(cachedEngines) {
            cachedEngines.computeIfAbsent(model.id) {
                when (model.engine) {
                    LocalTtsModelRegistry.ENGINE_VALTEC_VITS -> ValtecOnnxTtsEngine(model)
                    LocalTtsModelRegistry.ENGINE_PIPER_VITS -> PiperOnnxTtsEngine(context.applicationContext, model)
                    LocalTtsModelRegistry.ENGINE_ZEROTTS -> ZeroTtsOnnxEngine(model)
                    LocalTtsModelRegistry.ENGINE_VIENEU_AUDIO_CPP -> VieNeuAudioCppTtsEngine(context.applicationContext, model)
                    LocalTtsModelRegistry.ENGINE_VIENEU_NANO_ONNX -> VieNeuNanoOnnxEngine(context.applicationContext, model)
                    else -> error("LOCAL_TTS_ENGINE_UNSUPPORTED")
                }
            }
        }
    }

    fun clearCache(context: Context? = null) {
        val engines = synchronized(cachedEngines) {
            val list = cachedEngines.values.toList()
            cachedEngines.clear()
            list
        }
        engines.forEach { runCatching { it.close() } }
        if (context != null) {
            runCatching {
                val root = getCacheRoot(context)
                if (root.isDirectory) {
                    root.listFiles()?.forEach { if (it.isFile && it.name.endsWith(".wav")) it.delete() }
                }
            }
        }
    }

    private fun writeWaveAtomically(target: File, samples: FloatArray, sampleRate: Int) {
        target.parentFile?.mkdirs()
        val temporary = File(target.parentFile, "${target.name}.tmp")
        val peak = samples.maxOfOrNull { it.absoluteValue }?.coerceAtLeast(1f) ?: 1f
        val pcm = ByteBuffer.allocate(samples.size * 2).order(ByteOrder.LITTLE_ENDIAN)
        samples.forEach { sample ->
            pcm.putShort(((sample / peak).coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort())
        }
        val data = pcm.array()
        val header = ByteBuffer.allocate(WAV_HEADER_SIZE).order(ByteOrder.LITTLE_ENDIAN).apply {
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
        try {
            temporary.outputStream().buffered().use { output ->
                output.write(header)
                output.write(data)
            }
            check(temporary.renameTo(target) || temporary.copyTo(target, overwrite = true).let { temporary.delete() }) {
                "LOCAL_TTS_AUDIO_WRITE_FAILED"
            }
        } catch (error: Throwable) {
            temporary.delete()
            throw error
        }
    }
}
