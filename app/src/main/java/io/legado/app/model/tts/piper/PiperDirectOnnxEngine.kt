package io.legado.app.model.tts.piper

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.content.Context
import io.legado.app.model.tts.LocalTtsModel
import io.legado.app.model.tts.LocalTtsModelRegistry
import io.legado.app.model.tts.LocalTtsSynthesisEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import splitties.init.appCtx
import java.io.File
import java.io.IOException
import java.nio.FloatBuffer
import java.nio.LongBuffer

/**
 * Pure ONNX Piper inference engine.
 *
 * Runs Piper .onnx models directly via Microsoft ONNX Runtime Android without any
 * reliance on sherpa-onnx OfflineTts or espeak-ng-data runtime asset installation.
 */
class PiperDirectOnnxEngine(
    private val model: LocalTtsModel,
    context: Context = appCtx,
) : LocalTtsSynthesisEngine {

    private val mutex = Mutex()
    private val scope = CoroutineScope(Dispatchers.Default)
    private val g2p = CascadingG2pFrontend(context)

    private var session: OrtSession? = null
    private var symbolToId: Map<String, Int> = emptyMap()
    private var defaultNoiseScale: Float = 0.667f
    private var defaultLengthScale: Float = 1.0f
    private var defaultNoiseW: Float = 0.8f
    private var numSpeakers: Int = 1
    private var idleUnloadJob: Job? = null

    init {
        loadConfig()
    }

    private fun loadConfig() {
        val directory = File(model.directoryPath)
        val configFile = File(directory, LocalTtsModelRegistry.PIPER_CONFIG_FILE)
        if (!configFile.isFile) {
            throw IOException("Thiếu file cấu hình Piper: ${configFile.name}")
        }

        val json = JSONObject(configFile.readText())
        val idMapJson = json.optJSONObject("phoneme_id_map")
            ?: throw IOException("Cấu hình Piper thiếu phoneme_id_map")

        val map = mutableMapOf<String, Int>()
        val keys = idMapJson.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val value = idMapJson.get(key)
            val id = when (value) {
                is JSONArray -> if (value.length() > 0) value.getInt(0) else -1
                is Number -> value.toInt()
                else -> -1
            }
            if (id >= 0) {
                map[key] = id
            }
        }
        symbolToId = map

        val inference = json.optJSONObject("inference")
        if (inference != null) {
            defaultNoiseScale = inference.optDouble("noise_scale", 0.667).toFloat()
            defaultLengthScale = inference.optDouble("length_scale", 1.0).toFloat()
            defaultNoiseW = inference.optDouble("noise_w", 0.8).toFloat()
        }
        numSpeakers = json.optInt("num_speakers", model.voices.size.coerceAtLeast(1))
    }

    private fun getOrCreateSession(): OrtSession {
        session?.let { return it }
        val directory = File(model.directoryPath)
        val modelFile = File(directory, LocalTtsModelRegistry.PIPER_MODEL_FILE)
        if (!modelFile.isFile) {
            throw IOException("Thiếu file trọng số Piper: ${modelFile.name}")
        }

        val env = OrtEnvironment.getEnvironment()
        val options = OrtSession.SessionOptions().apply {
            setOptimizationLevel(OrtSession.SessionOptions.OptLevel.BASIC_OPT)
            setIntraOpNumThreads(2)
        }
        return env.createSession(modelFile.absolutePath, options).also { session = it }
    }

    override suspend fun synthesize(text: String, voiceId: Int, speed: Float): FloatArray =
        withContext(Dispatchers.Default) {
            require(text.isNotBlank()) { "Văn bản phát âm đang trống" }
            mutex.withLock {
                idleUnloadJob?.cancel()
                val currentSession = getOrCreateSession()
                val env = OrtEnvironment.getEnvironment()

                // 1. Text -> Padded Token IDs
                val tokens = g2p.textToPaddedTokens(
                    text = text,
                    symbolToId = symbolToId,
                    padId = symbolToId["_"] ?: 0,
                    bosId = symbolToId["^"] ?: 1,
                    eosId = symbolToId["$"] ?: 2,
                )
                val seqLen = tokens.size.toLong()

                // 2. Prepare Tensors
                val inputTensor = OnnxTensor.createTensor(
                    env,
                    LongBuffer.wrap(tokens),
                    longArrayOf(1, seqLen),
                )

                val inputLengthsTensor = OnnxTensor.createTensor(
                    env,
                    LongBuffer.wrap(longArrayOf(seqLen)),
                    longArrayOf(1),
                )

                val effectiveLengthScale = (defaultLengthScale / speed.coerceIn(0.25f, 4.0f))
                val scalesTensor = OnnxTensor.createTensor(
                    env,
                    FloatBuffer.wrap(floatArrayOf(defaultNoiseScale, effectiveLengthScale, defaultNoiseW)),
                    longArrayOf(3),
                )

                val inputs = mutableMapOf<String, OnnxTensor>(
                    "input" to inputTensor,
                    "input_lengths" to inputLengthsTensor,
                    "scales" to scalesTensor,
                )

                var sidTensor: OnnxTensor? = null
                if (currentSession.inputNames.contains("sid")) {
                    val speakerId = voiceId.coerceIn(0, (numSpeakers - 1).coerceAtLeast(0))
                    sidTensor = OnnxTensor.createTensor(
                        env,
                        LongBuffer.wrap(longArrayOf(speakerId.toLong())),
                        longArrayOf(1),
                    )
                    inputs["sid"] = sidTensor
                }

                val samples: FloatArray
                try {
                    val outputs = currentSession.run(inputs)
                    try {
                        val outputTensor = outputs[0] as? OnnxTensor
                        val outputValue = runCatching { outputTensor?.value }.getOrNull()
                        samples = extractAudioSamples(outputTensor, outputValue)
                    } finally {
                        outputs.close()
                    }
                } finally {
                    inputTensor.close()
                    inputLengthsTensor.close()
                    scalesTensor.close()
                    sidTensor?.close()
                }

                scheduleIdleUnload()
                samples
            }
        }

    private fun extractAudioSamples(tensor: OnnxTensor?, outputValue: Any?): FloatArray {
        // 1. Direct native FloatBuffer extraction (fastest, 0 reflection overhead, 100% reliable)
        tensor?.let {
            val directSamples = runCatching {
                val fb = it.floatBuffer
                val array = FloatArray(fb.remaining())
                fb.get(array)
                array
            }.getOrNull()
            if (directSamples != null && directSamples.isNotEmpty()) {
                return directSamples
            }
        }

        // 2. Multidimensional reflection array fallback
        return when (outputValue) {
            is Array<*> -> {
                val first = outputValue.firstOrNull()
                when (first) {
                    is Array<*> -> {
                        // 3D array: [1, 1, samples]
                        (first.firstOrNull() as? FloatArray) ?: FloatArray(0)
                    }
                    is FloatArray -> {
                        // 2D array: [1, samples]
                        first
                    }
                    else -> FloatArray(0)
                }
            }
            is FloatArray -> outputValue
            else -> FloatArray(0)
        }
    }

    private fun scheduleIdleUnload() {
        idleUnloadJob?.cancel()
        idleUnloadJob = scope.launch {
            delay(IDLE_UNLOAD_MS)
            mutex.withLock { closeSession() }
        }
    }

    private fun closeSession() {
        session?.close()
        session = null
    }

    override fun close() {
        idleUnloadJob?.cancel()
        idleUnloadJob = null
        closeSession()
    }

    companion object {
        private const val IDLE_UNLOAD_MS = 3 * 60 * 1000L // 3 minutes
    }
}
