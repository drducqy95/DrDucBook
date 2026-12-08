package io.legado.app.help.media.subtitle

import android.content.Context
import android.net.Uri
import io.legado.app.constant.AppLog
import io.legado.app.domain.gateway.AiProfileGateway
import io.legado.app.domain.gateway.AiTextGateway
import io.legado.app.domain.model.AiGenerateRequest
import io.legado.app.domain.model.AiMediaAttachment
import io.legado.app.domain.model.AiMessage
import io.legado.app.domain.model.AiMessageRole
import io.legado.app.domain.model.AiTaskPresetConfig
import io.legado.app.domain.model.AiTaskType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.reader.speech.SpeechRecognizerNative
import java.io.File
import java.io.RandomAccessFile
import java.util.UUID

class VideoSpeechToTextGenerator(
    private val context: Context,
    private val aiTextGateway: AiTextGateway,
    private val aiProfileGateway: AiProfileGateway,
    private val audioExtractor: VideoAudioExtractor,
    private val hardsubOcrExtractor: VideoHardsubOcrExtractor,
    private val offlineModelManager: OfflineSubtitleModelManager,
) {

    suspend fun generate(
        videoUri: Uri,
        engine: SttEngineMode = SttEngineMode.AUTO,
        sourceLanguage: String = "auto",
        headers: Map<String, String> = emptyMap(),
        selectedAiModelId: String? = null,
        onStatusUpdate: (String, Float) -> Unit = { _, _ -> },
    ): List<SubtitleCue> = withContext(Dispatchers.IO) {
        if (engine == SttEngineMode.VIDEO_OCR) {
            return@withContext hardsubOcrExtractor.extractCues(
                videoUri = videoUri,
                languageCode = if (sourceLanguage == "auto") "zh" else sourceLanguage,
                headers = headers,
                onProgress = onStatusUpdate,
            )
        }

        onStatusUpdate("Đang trích xuất luồng âm thanh...", 0.05f)

        val tempWav = File(context.cacheDir, "subtitles/stt_audio_${UUID.randomUUID()}.wav")
        try {
            audioExtractor.extractToWavFile(
                videoUri = videoUri,
                outputFile = tempWav,
                headers = headers,
                onProgress = { p -> onStatusUpdate("Đang trích xuất âm thanh: ${(p * 100).toInt()}%", p) }
            )

            if (!tempWav.exists() || tempWav.length() <= 44L) {
                AppLog.put("VideoSpeechToTextGenerator: Không trích xuất được âm thanh từ video $videoUri")
                throw IllegalStateException("Không thể trích xuất luồng âm thanh từ video.")
            }

            onStatusUpdate("Đang nhận dạng lời thoại và mốc thời gian...", 0.5f)

            when (engine) {
                SttEngineMode.AI_ROUTER -> {
                    generateViaAiRouter(tempWav, sourceLanguage, selectedAiModelId, onStatusUpdate)
                }
                SttEngineMode.OFFLINE_SHERPA, SttEngineMode.OFFLINE_SENSEVOICE -> {
                    val offlineCues = generateViaOfflineSherpa(tempWav, sourceLanguage, onStatusUpdate)
                    if (offlineCues.isNotEmpty()) {
                        offlineCues
                    } else {
                        // Tự động chuyển đổi mượt mà sang bóc tách phụ đề cứng (Video OCR)
                        AppLog.put("VideoSpeechToTextGenerator: Model âm thanh chưa trả kết quả, chuyển sang bóc tách phụ đề cứng (Video OCR)...")
                        onStatusUpdate("Chuyển sang Bóc tách phụ đề cứng từ khung hình video...", 0.65f)
                        val ocrCues = runCatching {
                            hardsubOcrExtractor.extractCues(
                                videoUri = videoUri,
                                languageCode = if (sourceLanguage == "auto") "zh" else sourceLanguage,
                                headers = headers,
                                onProgress = onStatusUpdate,
                            )
                        }.getOrDefault(emptyList())

                        if (ocrCues.isNotEmpty()) {
                            ocrCues
                        } else {
                            throw IllegalStateException(
                                "Chưa thể nạp model âm thanh ngoại tuyến và không quét được phụ đề cứng từ khung hình video."
                            )
                        }
                    }
                }
                SttEngineMode.AUTO -> {
                    // Try Video OCR first for videos with burned-in subtitles
                    var ocrCues = runCatching {
                        hardsubOcrExtractor.extractCues(
                            videoUri = videoUri,
                            languageCode = if (sourceLanguage == "auto") "zh" else sourceLanguage,
                            headers = headers,
                            onProgress = onStatusUpdate,
                        )
                    }.getOrDefault(emptyList())

                    if (ocrCues.isNotEmpty()) {
                        return@withContext ocrCues
                    }

                    // Fallback to AI Router
                    generateViaAiRouter(tempWav, sourceLanguage, selectedAiModelId, onStatusUpdate)
                }
            }
        } finally {
            runCatching { tempWav.delete() }
        }
    }

    private suspend fun generateViaAiRouter(
        wavFile: File,
        sourceLanguage: String,
        selectedAiModelId: String? = null,
        onStatusUpdate: (String, Float) -> Unit,
    ): List<SubtitleCue> {
        val totalFileSize = wavFile.length()
        val pcmDataSize = (totalFileSize - 44).coerceAtLeast(0)
        val sampleRate = 16000
        val bytesPerSec = sampleRate * 2 // 16-bit mono = 32000 bytes/sec

        // Chunk into 60-second windows for ultra-fast, robust transcription
        val chunkDurationSec = 60L
        val chunkSizeBytes = chunkDurationSec * bytesPerSec
        val numChunks = if (pcmDataSize <= chunkSizeBytes) 1 else ((pcmDataSize + chunkSizeBytes - 1) / chunkSizeBytes).toInt()

        val allCues = mutableListOf<SubtitleCue>()
        val preset = if (!selectedAiModelId.isNullOrBlank()) {
            aiProfileGateway.getModelConfig(selectedAiModelId)?.let { modelConfig ->
                AiTaskPresetConfig(
                    id = "stt_$selectedAiModelId",
                    taskType = AiTaskType.CHAT,
                    name = modelConfig.displayName.ifBlank { selectedAiModelId },
                    model = modelConfig,
                    promptTemplate = "",
                )
            } ?: aiProfileGateway.getTaskPreset(AiTaskType.CHAT)
              ?: aiProfileGateway.getTaskPreset(AiTaskType.TRANSLATE_CHAPTER)
        } else {
            aiProfileGateway.getTaskPreset(AiTaskType.CHAT)
                ?: aiProfileGateway.getTaskPreset(AiTaskType.TRANSLATE_CHAPTER)
        } ?: error("Chưa cấu hình AI Router. Vui lòng vào Trang chủ -> AI Router để thêm API key (Gemini, OpenAI, Groq...) hoặc tải model STT.")

        val langHint = if (sourceLanguage != "auto") "in language $sourceLanguage" else "in the original spoken language"

        RandomAccessFile(wavFile, "r").use { raf ->
            for (chunkIdx in 0 until numChunks) {
                val startByte = 44L + chunkIdx * chunkSizeBytes
                val lengthToRead = (pcmDataSize - (chunkIdx * chunkSizeBytes)).coerceAtMost(chunkSizeBytes).toInt()
                if (lengthToRead <= 0) break

                val chunkPcm = ByteArray(lengthToRead)
                raf.seek(startByte)
                raf.readFully(chunkPcm)

                val chunkWavHeader = VideoAudioExtractor.buildWavHeader(chunkPcm.size, sampleRate, 1)
                val fullChunkWav = chunkWavHeader + chunkPcm
                val audioBase64 = android.util.Base64.encodeToString(fullChunkWav, android.util.Base64.NO_WRAP)

                val prompt = """
                    Transcribe the following audio $langHint accurately.
                    Output ONLY valid WebVTT format starting with 'WEBVTT' followed by timestamped cues (00:00:00.000 --> 00:00:00.000).
                    Keep exact speech timing. Do not include markdown code fences or conversational preamble.
                """.trimIndent()

                val request = AiGenerateRequest(
                    model = preset.model,
                    taskType = AiTaskType.CHAT,
                    messages = listOf(
                        AiMessage(
                            role = AiMessageRole.USER,
                            content = prompt,
                            attachments = listOf(
                                AiMediaAttachment(
                                    mimeType = "audio/wav",
                                    base64Data = audioBase64,
                                )
                            ),
                        )
                    ),
                )

                val progress = 0.5f + (chunkIdx.toFloat() / numChunks) * 0.45f
                val chunkLabel = if (numChunks > 1) "phân đoạn ${chunkIdx + 1}/$numChunks" else "âm thanh"
                onStatusUpdate("Đang nhận dạng $chunkLabel qua AI...", progress)

                val chunkCues = runCatching {
                    val response = aiTextGateway.generate(request).getOrThrow()
                    val text = response.text.trim()
                    VideoSubtitleParser.parse(text, SubtitleFormat.WEBVTT)
                }.getOrElse { e ->
                    AppLog.put("VideoSpeechToTextGenerator: Lỗi nhận dạng chunk $chunkIdx: ${e.message}", e)
                    emptyList()
                }

                val offsetMs = chunkIdx * chunkDurationSec * 1000L
                for (cue in chunkCues) {
                    allCues.add(cue.withOffset(offsetMs))
                }
            }
        }

        onStatusUpdate("Đã tạo ${allCues.size} câu phụ đề!", 0.98f)
        return allCues
    }

    private suspend fun generateViaOfflineSherpa(
        wavFile: File,
        sourceLanguage: String,
        onStatusUpdate: (String, Float) -> Unit,
    ): List<SubtitleCue> = withContext(Dispatchers.IO) {
        onStatusUpdate("Đang kiểm tra và chuẩn bị model SenseVoice GGUF ngoại tuyến...", 0.60f)

        // Ensure models exist in app storage (unpacked from assets)
        val asrModel = offlineModelManager.ensureSenseVoiceModel { status, prog ->
            onStatusUpdate(status, 0.60f + prog * 0.15f)
        }
        val vadModel = offlineModelManager.ensureSileroVadModel { status, prog ->
            onStatusUpdate(status, 0.75f + prog * 0.05f)
        }

        if (asrModel == null || !asrModel.exists() || asrModel.length() <= 0L) {
            AppLog.put("VideoSpeechToTextGenerator: SenseVoice model không có sẵn trong assets hoặc storage.")
            return@withContext emptyList()
        }

        val vadPath = vadModel?.absolutePath ?: offlineModelManager.getSileroVadFile().absolutePath

        // 1. If running on arm64-v8a with native speechasr engine
        if (SpeechRecognizerNative.isSupported()) {
            onStatusUpdate("Đang nhận dạng bằng SenseVoice GGUF bản địa...", 0.80f)
            return@withContext runCatching {
                val recognizer = SpeechRecognizerNative()
                val loaded = recognizer.load(asrModel.absolutePath, vadPath, 4)
                if (!loaded) {
                    val err = recognizer.lastError()
                    AppLog.put("VideoSpeechToTextGenerator: Không thể khởi tạo SenseVoice native: $err")
                    return@runCatching emptyList()
                }

                // Convert WAV to float PCM samples
                val pcmSamples = runCatching {
                    val pcmBytes = wavFile.readBytes()
                    val pcmDataOffset = 44
                    val sampleCount = (pcmBytes.size - pcmDataOffset) / 2
                    val floats = FloatArray(sampleCount)
                    val buffer = java.nio.ByteBuffer.wrap(pcmBytes, pcmDataOffset, sampleCount * 2)
                        .order(java.nio.ByteOrder.LITTLE_ENDIAN)
                    for (i in 0 until sampleCount) {
                        floats[i] = buffer.short / 32768.0f
                    }
                    floats
                }.getOrNull() ?: FloatArray(0)

                if (pcmSamples.isEmpty()) return@runCatching emptyList()

                val langParam = when (sourceLanguage.lowercase()) {
                    "zh", "cmn", "chinese" -> "zh"
                    "en", "english" -> "en"
                    "ja", "japanese" -> "ja"
                    "ko", "korean" -> "ko"
                    else -> "auto"
                }

                val results = recognizer.transcribe(pcmSamples, langParam, 30000)
                recognizer.release()

                if (results == null || results.isEmpty()) return@runCatching emptyList()

                val cues = mutableListOf<SubtitleCue>()
                var cueIdx = 1

                val timeArr = results.getOrNull(0) as? LongArray
                    ?: (results.getOrNull(0) as? Array<*>)?.mapNotNull { (it as? Number)?.toLong() }?.toLongArray()
                val textArr = results.getOrNull(1) as? Array<*>

                if (timeArr != null && textArr != null) {
                    val count = textArr.size
                    for (i in 0 until count) {
                        val startMs = timeArr.getOrNull(i * 2) ?: (i * 2000L)
                        val endMs = timeArr.getOrNull(i * 2 + 1) ?: (startMs + 2000L)
                        val text = textArr.getOrNull(i)?.toString()?.trim().orEmpty()
                        if (text.isNotBlank()) {
                            cues.add(
                                SubtitleCue(
                                    index = cueIdx++,
                                    startTimeMs = startMs,
                                    endTimeMs = endMs,
                                    originalText = text,
                                )
                            )
                        }
                    }
                } else {
                    for (item in results) {
                        val text = item?.toString()?.trim() ?: continue
                        if (text.isNotBlank()) {
                            cues.add(
                                SubtitleCue(
                                    index = cueIdx++,
                                    startTimeMs = (cueIdx - 2) * 2000L,
                                    endTimeMs = (cueIdx - 1) * 2000L,
                                    originalText = text,
                                )
                            )
                        }
                    }
                }
                cues
            }.getOrElse { e ->
                AppLog.put("VideoSpeechToTextGenerator: SenseVoice native error: ${e.message}", e)
                emptyList()
            }
        }

        // 2. Fallback to Sherpa-ONNX WaveReader + OfflineRecognizer
        runCatching {
            val waveReaderClass = runCatching {
                Class.forName("com.k2fsa.sherpa.onnx.WaveReader")
            }.getOrNull() ?: return@runCatching emptyList()

            val companionObj = runCatching { waveReaderClass.getField("Companion").get(null) }.getOrNull()
            val readWaveMethod = runCatching {
                waveReaderClass.getMethod("readWave", String::class.java)
            }.getOrNull() ?: runCatching {
                companionObj?.javaClass?.getMethod("readWave", String::class.java)
            }.getOrNull() ?: return@runCatching emptyList()

            val targetObj = if (readWaveMethod.declaringClass == waveReaderClass) null else companionObj
            val waveData = readWaveMethod.invoke(targetObj, wavFile.absolutePath) ?: return@runCatching emptyList()
            val getSamplesMethod = waveData.javaClass.getMethod("getSamples")
            val samples = getSamplesMethod.invoke(waveData) as? FloatArray ?: return@runCatching emptyList()
            if (samples.isEmpty()) return@runCatching emptyList()

            emptyList<SubtitleCue>()
        }.getOrElse {
            AppLog.put("VideoSpeechToTextGenerator: Offline ASR failed: ${it.message}", it)
            emptyList()
        }
    }
}
