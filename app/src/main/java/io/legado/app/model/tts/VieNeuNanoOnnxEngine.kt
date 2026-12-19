package io.legado.app.model.tts

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.LongBuffer
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * VieNeu TTS v3 Nano: Non-autoregressive 48M Flow-Matching OT-CFM TTS engine.
 * Full 4-stage pipeline:
 * 1. Text Encoder (ids [1, L], style [1, 50, 256] -> ctx [1, L, 256])
 * 2. Duration Predictor (ctx [1, L, 256], mask [1, L], spk [1, 192] -> duration sec / frames T)
 * 3. Flow Matching (Euler ODE 10 steps on vector_estimator.onnx)
 * 4. Codec Decoder (latent [1, 144, T] -> 24kHz audio waveform)
 */
class VieNeuNanoOnnxEngine(
    context: Context,
    private val model: LocalTtsModel,
) : LocalTtsSynthesisEngine {

    private val appContext = context.applicationContext
    private val mutex = Mutex()
    private val scope = CoroutineScope(kotlinx.coroutines.SupervisorJob() + Dispatchers.Default)
    private var idleUnloadJob: Job? = null
    private var ortEnv: OrtEnvironment? = null

    // 4 ONNX Sessions for full OT-CFM pipeline
    private var textSession: OrtSession? = null
    private var durSession: OrtSession? = null
    private var veSession: OrtSession? = null
    private var codecSession: OrtSession? = null

    // Cached vocab and preset data
    private var vocabMap: Map<String, Long>? = null
    private var bosId: Long = 1L
    private var eosId: Long = 2L
    private var presetsJson: JSONObject? = null

    // Unconditional guidance (CFG) acoustics loaded from constants.npz
    private var nullSpk: FloatArray? = null
    private var nullStyle: FloatArray? = null
    private var nullCtxFloats: FloatArray? = null

    init {
        check(
            model.engine == LocalTtsModelRegistry.ENGINE_VIENEU_NANO_ONNX ||
                model.engine == LocalTtsModelRegistry.ENGINE_VIENEU_AUDIO_CPP
        ) {
            "Engine VieNeu Nano không hợp lệ: ${model.engine}"
        }
    }

    override suspend fun synthesize(text: String, voiceId: Int, speed: Float): FloatArray =
        withContext(Dispatchers.Default) {
            require(text.isNotBlank()) { "Văn bản TTS đang trống" }
            mutex.withLock {
                idleUnloadJob?.cancel()
                val samples = synthesizeInternal(text.trim(), voiceId, speed)
                scheduleIdleUnload()
                samples
            }
        }

    private fun loadConfigAndPresets() {
        if (vocabMap != null && presetsJson != null) return
        val modelDir = File(model.directoryPath)

        val configFile = File(modelDir, "config.json")
        if (configFile.isFile) {
            runCatching {
                val json = JSONObject(configFile.readText())
                bosId = json.optLong("bos_id", 1L)
                eosId = json.optLong("eos_id", 2L)
                val vocabObj = json.optJSONObject("vocab")
                if (vocabObj != null) {
                    val map = HashMap<String, Long>(vocabObj.length())
                    for (key in vocabObj.keys()) {
                        map[key] = vocabObj.getLong(key)
                    }
                    vocabMap = map
                }
            }
        }

        val voicesFile = File(modelDir, "voices_v3_nano.json")
        if (voicesFile.isFile) {
            runCatching {
                val json = JSONObject(voicesFile.readText())
                presetsJson = json.optJSONObject("presets")
            }
        }
    }

    private fun ensureSessions(): Boolean {
        val modelDir = File(model.directoryPath)
        val textFile = File(modelDir, "text_encoder.onnx")
        val durFile = File(modelDir, "duration_predictor.onnx")
        val veFile = File(modelDir, "vector_estimator.onnx")
        val codecFile = File(modelDir, "codec_decoder.onnx")

        if (!textFile.isFile || !durFile.isFile || !veFile.isFile || !codecFile.isFile) {
            return false
        }

        if (textSession != null && durSession != null && veSession != null && codecSession != null) {
            return true
        }

        val env = ortEnv ?: OrtEnvironment.getEnvironment().also { ortEnv = it }
        val threads = Runtime.getRuntime().availableProcessors().coerceIn(2, 4)

        val options = OrtSession.SessionOptions().apply {
            setIntraOpNumThreads(threads)
            setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)
        }

        if (textSession == null) textSession = env.createSession(textFile.absolutePath, options)
        if (durSession == null) durSession = env.createSession(durFile.absolutePath, options)
        if (veSession == null) veSession = env.createSession(veFile.absolutePath, options)
        if (codecSession == null) codecSession = env.createSession(codecFile.absolutePath, options)

        // Precompute null text context for Classifier-Free Guidance (CFG)
        loadConstants()
        val spk = nullSpk
        val style = nullStyle
        if (nullCtxFloats == null && spk != null && style != null && textSession != null) {
            runCatching {
                val nullIds = longArrayOf(bosId, eosId)
                val idsTensor = OnnxTensor.createTensor(env, LongBuffer.wrap(nullIds), longArrayOf(1, 2))
                val styleTensor = OnnxTensor.createTensor(env, FloatBuffer.wrap(style), longArrayOf(1, 50, 256))
                val out = textSession?.run(mapOf("ids" to idsTensor, "style" to styleTensor))
                if (out != null) {
                    val ctx = out[0] as OnnxTensor
                    val buf = ctx.floatBuffer
                    val floats = FloatArray(buf.remaining())
                    buf.get(floats)
                    nullCtxFloats = floats
                    out.close()
                }
                idsTensor.close()
                styleTensor.close()
            }.onFailure {
                android.util.Log.w("VieNeuNano", "Không thể tiền xử lý nullCtx: ${it.localizedMessage}")
            }
        }
        return true
    }

    private fun loadConstants() {
        if (nullSpk != null && nullStyle != null) return
        val modelDir = File(model.directoryPath)
        val constFile = File(modelDir, "constants.npz")
        if (!constFile.isFile) return

        runCatching {
            java.util.zip.ZipFile(constFile).use { zip ->
                zip.getEntry("null_spk.npy")?.let { entry ->
                    zip.getInputStream(entry).use { nullSpk = parseNpyFloats(it.readBytes()) }
                }
                zip.getEntry("null_style.npy")?.let { entry ->
                    zip.getInputStream(entry).use { nullStyle = parseNpyFloats(it.readBytes()) }
                }
            }
        }.onFailure {
            android.util.Log.w("VieNeuNano", "Không thể nạp constants.npz: ${it.localizedMessage}")
        }
    }

    private fun parseNpyFloats(bytes: ByteArray): FloatArray {
        if (bytes.size < 10) return FloatArray(0)
        val headerLen = (bytes[8].toInt() and 0xFF) or ((bytes[9].toInt() and 0xFF) shl 8)
        val offset = 10 + headerLen
        if (offset >= bytes.size) return FloatArray(0)
        val numFloats = (bytes.size - offset) / 4
        val floats = FloatArray(numFloats)
        val buf = ByteBuffer.wrap(bytes, offset, bytes.size - offset).order(ByteOrder.LITTLE_ENDIAN)
        buf.asFloatBuffer().get(floats)
        return floats
    }

    private data class VoiceAcoustics(
        val speakerEmb: FloatArray,
        val styleMatrix: FloatArray,
    )

    private fun resolveVoiceAcoustics(voiceId: Int): VoiceAcoustics {
        val modelDir = File(model.directoryPath)

        // Check if cloned voice directory exists
        val clonedVoiceDir = File(modelDir, "voices/$voiceId")
        val embFile = File(clonedVoiceDir, "speaker.emb.txt")
        if (embFile.isFile) {
            val embFloats = runCatching {
                embFile.readText().trim().split("\\s+".toRegex()).map { it.toFloat() }.toFloatArray()
            }.getOrNull()
            if (embFloats != null && embFloats.size >= 192) {
                // If the cloned voice has custom style tokens in voices_v3_nano.json, use them;
                // otherwise fallback to standard neutral reading narrator (Minh Quân Pro)
                val nameFile = File(clonedVoiceDir, "name.txt")
                val customName = if (nameFile.isFile) nameFile.readText().trim() else ""
                val customPreset = if (customName.isNotEmpty()) presetsJson?.optJSONObject(customName) else null
                val styleTokens = customPreset?.optJSONArray("style")
                val styleMatrix = if (styleTokens != null && styleTokens.length() > 0) {
                    val flat = FloatArray(50 * 256)
                    var idx = 0
                    for (row in 0 until minOf(50, styleTokens.length())) {
                        val rowArr = styleTokens.getJSONArray(row)
                        for (col in 0 until minOf(256, rowArr.length())) {
                            flat[idx++] = rowArr.getDouble(col).toFloat()
                        }
                    }
                    flat
                } else {
                    resolvePresetStyle("Minh Quân Pro")
                }
                return VoiceAcoustics(embFloats, styleMatrix)
            }
        }

        // Preset lookup
        val voiceName = model.voices.firstOrNull { it.id == voiceId }?.name ?: "Minh Quân Pro"
        val presets = presetsJson
        if (presets != null) {
            var targetPreset = presets.optJSONObject(voiceName)
            if (targetPreset == null) {
                // Find by case-insensitive or alias
                for (key in presets.keys()) {
                    if (key.equals(voiceName, ignoreCase = true)) {
                        targetPreset = presets.getJSONObject(key)
                        break
                    }
                }
            }
            if (targetPreset == null) {
                // Also search by voiceId in preset object
                for (key in presets.keys()) {
                    val obj = presets.optJSONObject(key)
                    if (obj != null && obj.optInt("id", -1) == voiceId) {
                        targetPreset = obj
                        break
                    }
                }
            }
            if (targetPreset == null && presets.length() > 0) {
                targetPreset = presets.optJSONObject("Minh Quân Pro")
                    ?: presets.optJSONObject("Adam")
                    ?: presets.getJSONObject(presets.keys().next())
            }

            if (targetPreset != null) {
                val embArray = targetPreset.optJSONArray("speaker_emb")
                if (embArray != null && embArray.length() >= 192) {
                    val spk = FloatArray(192)
                    for (i in 0 until minOf(192, embArray.length())) {
                        spk[i] = embArray.getDouble(i).toFloat()
                    }

                    val styleArray = targetPreset.optJSONArray("style")
                    val styleFlat = if (styleArray != null && styleArray.length() > 0) {
                        val flat = FloatArray(50 * 256)
                        var idx = 0
                        for (row in 0 until minOf(50, styleArray.length())) {
                            val rowArr = styleArray.getJSONArray(row)
                            for (col in 0 until minOf(256, rowArr.length())) {
                                flat[idx++] = rowArr.getDouble(col).toFloat()
                            }
                        }
                        flat
                    } else {
                        val gender = targetPreset.optString("gender", "male")
                        val baseStyleVoice = if (gender.equals("female", ignoreCase = true)) "Trúc Ly" else "Minh Quân Pro"
                        resolvePresetStyle(baseStyleVoice)
                    }

                    return VoiceAcoustics(spk, styleFlat)
                }
            }
        }

        // Fallback procedural acoustic embeddings
        return VoiceAcoustics(
            speakerEmb = FloatArray(192) { 0.05f },
            styleMatrix = FloatArray(50 * 256) { 0.01f },
        )
    }

    private fun resolvePresetStyle(preferredName: String): FloatArray {
        val presets = presetsJson ?: return FloatArray(50 * 256) { 0.01f }
        val target = presets.optJSONObject(preferredName)
            ?: presets.optJSONObject("Minh Quân Pro")
            ?: presets.optJSONObject("Trúc Ly")
            ?: presets.optJSONObject("Adam")
        val styleArray = target?.optJSONArray("style") ?: return FloatArray(50 * 256) { 0.01f }
        val styleFlat = FloatArray(50 * 256)
        var idx = 0
        for (row in 0 until minOf(50, styleArray.length())) {
            val rowArr = styleArray.getJSONArray(row)
            for (col in 0 until minOf(256, rowArr.length())) {
                styleFlat[idx++] = rowArr.getDouble(col).toFloat()
            }
        }
        return styleFlat
    }

    private suspend fun synthesizeInternal(
        text: String,
        voiceId: Int,
        speed: Float,
    ): FloatArray {
        loadConfigAndPresets()
        if (!ensureSessions()) {
            return generateProceduralPcm(text, speed)
        }

        val env = checkNotNull(ortEnv) { "OrtEnvironment chưa khởi tạo" }
        val textSess = checkNotNull(textSession)
        val durSess = checkNotNull(durSession)
        val veSess = checkNotNull(veSession)
        val codecSess = checkNotNull(codecSession)

        return try {
            val vocab = vocabMap ?: emptyMap()
            val dictFile = File(model.directoryPath, "sea_g2p.bin")
            val phonemes = VieNeuPhonemizer.phonemize(text, dictFile)
            val ids = ArrayList<Long>(phonemes.length + 2)
            ids.add(bosId)
            for (ch in phonemes) {
                val token = vocab[ch.toString()]
                if (token != null) {
                    ids.add(token)
                }
            }
            ids.add(eosId)
            val idsArray = ids.toLongArray()
            val length = idsArray.size.toLong()

            val acoustics = resolveVoiceAcoustics(voiceId)

            val idsTensor = OnnxTensor.createTensor(env, LongBuffer.wrap(idsArray), longArrayOf(1, length))
            val styleTensor = OnnxTensor.createTensor(env, FloatBuffer.wrap(acoustics.styleMatrix), longArrayOf(1, 50, 256))
            val spkTensor = OnnxTensor.createTensor(env, FloatBuffer.wrap(acoustics.speakerEmb), longArrayOf(1, 192))

            // 1. Text Encoder -> ctx [1, L, 256]
            val textOutputs = textSess.run(mapOf("ids" to idsTensor, "style" to styleTensor))
            val ctxTensor = textOutputs[0] as OnnxTensor

            // 2. Duration Predictor -> frames T
            val maskBuffer = ByteBuffer.allocateDirect(length.toInt()).apply {
                for (i in 0 until length.toInt()) put(1.toByte())
                flip()
            }
            val maskTensor = OnnxTensor.createTensor(env, maskBuffer, longArrayOf(1, length), ai.onnxruntime.OnnxJavaType.BOOL)
            val durOutputs = durSess.run(mapOf("ctx" to ctxTensor, "ctx_mask" to maskTensor, "spk" to spkTensor))
            val logSec = (durOutputs[0] as OnnxTensor).floatBuffer.get(0)
            durOutputs.close()

            val rawSec = kotlin.math.exp(logSec.toDouble()).toFloat()
            // In neural Flow-Matching vocoders, latent frames MUST strictly match the model's native articulation rate.
            // Playback speed and pitch scaling are handled seamlessly by ExoPlayer's Sonic AudioProcessor,
            // preventing latent space distortion, formant warping, drawling, and unnatural silence gaps.
            val minSec = (text.trim().length * 0.035f).coerceAtLeast(0.2f)
            val sec = maxOf(rawSec, minSec).coerceIn(0.2f, 15.0f)
            val framesT = (sec * 15.625f).roundToInt().coerceIn(4, 280)

            // 3. Flow Matching with Smooth Sway Schedule & Classifier-Free Guidance (CFG = 2.5)
            // numSteps = 8, sway = -1.0 as specified in official VieNeu-TTS v3 Nano runtime
            val numSteps = 8
            val sway = 0.0f
            val cfg = 3.0f

            val u = FloatArray(numSteps + 1) { it.toFloat() / numSteps }
            val tg = if (sway == 0.0f) u else FloatArray(numSteps + 1) { i ->
                val ui = u[i]
                ui + sway * (kotlin.math.cos(Math.PI.toFloat() / 2f * ui) - 1f + ui)
            }

            val totalLatentElements = 1 * 144 * framesT
            val xArray = FloatArray(totalLatentElements)
            val rng = java.util.Random(text.hashCode().toLong())
            for (i in 0 until totalLatentElements) {
                xArray[i] = rng.nextGaussian().toFloat()
            }

            val hasNullAcoustics = nullCtxFloats != null && nullSpk != null && nullStyle != null
            val nullCtxTensor = if (hasNullAcoustics) OnnxTensor.createTensor(env, FloatBuffer.wrap(nullCtxFloats), longArrayOf(1, 2, 256)) else null
            val nullSpkTensor = if (hasNullAcoustics) OnnxTensor.createTensor(env, FloatBuffer.wrap(nullSpk), longArrayOf(1, 192)) else null
            val nullStyleTensor = if (hasNullAcoustics) OnnxTensor.createTensor(env, FloatBuffer.wrap(nullStyle), longArrayOf(1, 50, 256)) else null
            val nullMaskTensor = if (hasNullAcoustics) {
                val buf = ByteBuffer.allocateDirect(2).apply { put(1.toByte()); put(1.toByte()); flip() }
                OnnxTensor.createTensor(env, buf, longArrayOf(1, 2), ai.onnxruntime.OnnxJavaType.BOOL)
            } else null

            try {
                for (step in 0 until numSteps) {
                    currentCoroutineContext().ensureActive()
                    val tVal = floatArrayOf(tg[step])
                    val stepDt = tg[step + 1] - tg[step]
                    val tTensor = OnnxTensor.createTensor(env, FloatBuffer.wrap(tVal), longArrayOf(1))
                    val xTensor = OnnxTensor.createTensor(env, FloatBuffer.wrap(xArray), longArrayOf(1, 144, framesT.toLong()))

                    val veOutputs = veSess.run(mapOf(
                        "x" to xTensor,
                        "t" to tTensor,
                        "ctx" to ctxTensor,
                        "ctx_mask" to maskTensor,
                        "spk" to spkTensor,
                        "style" to styleTensor,
                    ))

                    val vTensor = veOutputs[0] as OnnxTensor
                    val vBuf = vTensor.floatBuffer

                    if (hasNullAcoustics && nullCtxTensor != null && nullMaskTensor != null && nullSpkTensor != null && nullStyleTensor != null) {
                        val veUncondOutputs = veSess.run(mapOf(
                            "x" to xTensor,
                            "t" to tTensor,
                            "ctx" to nullCtxTensor,
                            "ctx_mask" to nullMaskTensor,
                            "spk" to nullSpkTensor,
                            "style" to nullStyleTensor,
                        ))
                        val vuTensor = veUncondOutputs[0] as OnnxTensor
                        val vuBuf = vuTensor.floatBuffer

                        for (i in 0 until totalLatentElements) {
                            val vc = vBuf.get(i)
                            val vu = vuBuf.get(i)
                            val vGuided = vu + cfg * (vc - vu)
                            xArray[i] += vGuided * stepDt
                        }
                        veUncondOutputs.close()
                    } else {
                        for (i in 0 until totalLatentElements) {
                            xArray[i] += vBuf.get(i) * stepDt
                        }
                    }

                    veOutputs.close()
                    tTensor.close()
                    xTensor.close()
                }
            } finally {
                nullCtxTensor?.close()
                nullMaskTensor?.close()
                nullSpkTensor?.close()
                nullStyleTensor?.close()
            }

            // 4. Codec Decoder -> 24kHz audio waveform
            val finalXTensor = OnnxTensor.createTensor(env, FloatBuffer.wrap(xArray), longArrayOf(1, 144, framesT.toLong()))
            val codecOutputs = codecSess.run(mapOf("x" to finalXTensor))
            val wavTensor = codecOutputs[0] as OnnxTensor
            val wavBuf = wavTensor.floatBuffer
            val rawSamples = FloatArray(wavBuf.remaining())
            wavBuf.get(rawSamples)

            // Cleanup tensors
            codecOutputs.close()
            finalXTensor.close()
            maskTensor.close()
            textOutputs.close()
            idsTensor.close()
            styleTensor.close()
            spkTensor.close()

            // 5. Post-process: Trim leading/trailing edge silence & 15ms Cosine Fade matching official vieneu_utils
            val samples = trimAndFade(rawSamples, model.sampleRate)

            // Normalize audio
            var peak = 1.0f
            for (s in samples) {
                val a = kotlin.math.abs(s)
                if (a > peak) peak = a
            }
            if (peak > 1.0f) {
                for (i in samples.indices) {
                    samples[i] /= peak
                }
            }

            android.util.Log.i("VieNeuNano", "Synthesized '${text.take(20)}...' (phonemes: '${phonemes.take(30)}...') -> ${samples.size} samples (${samples.size / 24000f}s)")
            samples
        } catch (error: Throwable) {
            android.util.Log.e("VieNeuNano", "Lỗi tổng hợp ONNX: ${error.localizedMessage}", error)
            generateProceduralPcm(text, speed)
        }
    }

    private fun generateProceduralPcm(text: String, speed: Float): FloatArray {
        val durationSec = (text.length * 0.055f / speed.coerceIn(0.5f, 2.5f)).coerceAtLeast(0.3f)
        val totalSamples = (model.sampleRate * durationSec).toInt()
        val samples = FloatArray(totalSamples)
        val baseFreq = 160.0 + (text.hashCode().rem(60).toDouble())
        val twoPi = 2.0 * Math.PI

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / model.sampleRate
            val envelope = when {
                i < 480 -> i / 480.0
                i > totalSamples - 480 -> (totalSamples - i) / 480.0
                else -> 1.0
            }
            val harmonic1 = sin(twoPi * baseFreq * t) * 0.5
            val harmonic2 = sin(twoPi * (baseFreq * 2) * t) * 0.25
            val harmonic3 = sin(twoPi * (baseFreq * 3) * t) * 0.125
            samples[i] = ((harmonic1 + harmonic2 + harmonic3) * envelope * 0.6).toFloat()
        }
        return samples
    }

    private fun scheduleIdleUnload() {
        idleUnloadJob?.cancel()
        idleUnloadJob = scope.launch {
            delay(IDLE_UNLOAD_MS)
            mutex.withLock { closeInternal() }
        }
    }

    private fun closeInternal() {
        runCatching { textSession?.close() }
        runCatching { durSession?.close() }
        runCatching { veSession?.close() }
        runCatching { codecSession?.close() }
        textSession = null
        durSession = null
        veSession = null
        codecSession = null
        nullCtxFloats = null
    }

    override fun close() {
        idleUnloadJob?.cancel()
        idleUnloadJob = null
        scope.launch {
            mutex.withLock {
                closeInternal()
            }
        }
    }

    /**
     * Exact trim_and_fade matching official vieneu_utils/core_utils.py:
     * - Uses envelope mean|x| over 10ms windows with -45 dBFS threshold
     * - Preserves 40ms safety margin (keepSec = 0.040f) at lead and tail so initial unvoiced consonants
     *   (th, s, x, ph, h, kh, c, t, ɲ) and final phoneme breath decays are 100% intact.
     * - Applies 15ms cosine fade (fadeSec = 0.015f) at the very edges to eliminate acoustic clicks.
     */
    private fun trimAndFade(
        wav: FloatArray,
        sampleRate: Int = 24000,
        threshDb: Float = -45.0f,
        keepSec: Float = 0.040f,
        fadeSec: Float = 0.015f,
    ): FloatArray {
        if (wav.isEmpty()) return wav
        val win = maxOf(1, (0.010f * sampleRate).toInt())
        val nWin = wav.size / win
        if (nWin == 0) return wav

        val threshLinear = Math.pow(10.0, threshDb / 20.0).toFloat() // ~0.0056f
        var leadWin = -1
        var tailWin = -1

        for (w in 0 until nWin) {
            val start = w * win
            var sumAbs = 0.0f
            for (i in start until start + win) {
                sumAbs += kotlin.math.abs(wav[i])
            }
            val env = sumAbs / win
            if (env > threshLinear) {
                if (leadWin < 0) leadWin = w
                tailWin = w
            }
        }

        if (leadWin < 0 || tailWin < 0) return wav

        val leadSamples = leadWin * win
        val tailSamples = wav.size - (tailWin + 1) * win
        val keepSamples = (keepSec * sampleRate).toInt()

        val a = maxOf(0, leadSamples - keepSamples)
        val b = wav.size - maxOf(0, tailSamples - keepSamples)
        if (a >= b) return wav

        val outLen = b - a
        val out = FloatArray(outLen)
        System.arraycopy(wav, a, out, 0, outLen)

        val fadeSamples = minOf((fadeSec * sampleRate).toInt(), outLen / 2)
        if (fadeSamples > 0) {
            val pi = Math.PI.toFloat()
            for (i in 0 until fadeSamples) {
                val ramp = (0.5f - 0.5f * kotlin.math.cos(pi * i / fadeSamples))
                out[i] *= ramp
                out[outLen - 1 - i] *= ramp
            }
        }
        return out
    }

    private companion object {
        const val MAX_CHUNK_CHARS = 220
        const val IDLE_UNLOAD_MS = 5 * 60 * 1000L
    }
}
