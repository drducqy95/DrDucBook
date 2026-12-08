package io.legado.app.model.audiobook

import android.content.Context
import android.util.Log
import io.legado.app.data.appDb
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookChapter
import io.legado.app.domain.model.TranslationConstants
import io.legado.app.domain.usecase.TranslateChapterUseCase
import io.legado.app.help.book.BookHelp
import io.legado.app.model.translation.TranslationManager
import io.legado.app.model.tts.LOCAL_TTS_ENGINE_PREFIX
import io.legado.app.model.tts.LocalTtsSynthesis
import io.legado.app.model.tts.TtsResourceCoordinator
import io.legado.app.model.webBook.WebBook
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.context.GlobalContext
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

data class AudiobookExportState(
    val isRunning: Boolean = false,
    val bookName: String = "",
    val completedChapters: Int = 0,
    val totalChapters: Int = 0,
    val skippedChapters: Int = 0,
    val currentChapterTitle: String = "",
    val status: String = "IDLE", // IDLE, RUNNING, PAUSED, COMPLETED, CANCELLED
    val errorMessage: String? = null,
)

data class SavedExportJob(
    val bookUrl: String,
    val bookName: String,
    val startChapterIndex: Int,
    val endChapterIndex: Int,
    val modelId: String,
    val voiceId: Int,
    val voiceName: String,
    val format: String,
    val bitrateKbps: Int,
    val speed: Float,
    val forceRegenerate: Boolean,
    val specificChapterIndices: List<Int>?,
)

object AudiobookExportCoordinator {

    private const val PREFS_RESUME = "audiobook_export_resume"
    private val scope = CoroutineScope(Dispatchers.Default)
    private var job: Job? = null

    private val _state = MutableStateFlow(AudiobookExportState())
    val state = _state.asStateFlow()

    fun saveResumeJob(context: Context, job: SavedExportJob) {
        context.getSharedPreferences(PREFS_RESUME, Context.MODE_PRIVATE).edit()
            .putString("bookUrl", job.bookUrl)
            .putString("bookName", job.bookName)
            .putInt("startChapterIndex", job.startChapterIndex)
            .putInt("endChapterIndex", job.endChapterIndex)
            .putString("modelId", job.modelId)
            .putInt("voiceId", job.voiceId)
            .putString("voiceName", job.voiceName)
            .putString("format", job.format)
            .putInt("bitrateKbps", job.bitrateKbps)
            .putFloat("speed", job.speed)
            .putBoolean("forceRegenerate", job.forceRegenerate)
            .putString("specificIndices", job.specificChapterIndices?.joinToString(","))
            .apply()
    }

    fun getResumeJob(context: Context): SavedExportJob? {
        val prefs = context.getSharedPreferences(PREFS_RESUME, Context.MODE_PRIVATE)
        val url = prefs.getString("bookUrl", null) ?: return null
        val indicesStr = prefs.getString("specificIndices", null)
        val specificIndices = if (!indicesStr.isNullOrBlank()) {
            indicesStr.split(",").mapNotNull { it.toIntOrNull() }
        } else null
        return SavedExportJob(
            bookUrl = url,
            bookName = prefs.getString("bookName", "") ?: "",
            startChapterIndex = prefs.getInt("startChapterIndex", 0),
            endChapterIndex = prefs.getInt("endChapterIndex", 0),
            modelId = prefs.getString("modelId", "") ?: "",
            voiceId = prefs.getInt("voiceId", 0),
            voiceName = prefs.getString("voiceName", "") ?: "",
            format = prefs.getString("format", "mp3") ?: "mp3",
            bitrateKbps = prefs.getInt("bitrateKbps", 128),
            speed = prefs.getFloat("speed", 1.0f),
            forceRegenerate = prefs.getBoolean("forceRegenerate", false),
            specificChapterIndices = specificIndices,
        )
    }

    fun clearResumeJob(context: Context) {
        context.getSharedPreferences(PREFS_RESUME, Context.MODE_PRIVATE).edit().clear().apply()
    }

    fun startExport(
        context: Context,
        bookUrl: String,
        startChapterIndex: Int,
        endChapterIndex: Int,
        modelId: String,
        voiceId: Int,
        voiceName: String,
        format: String = "mp3",
        bitrateKbps: Int = 128,
        speed: Float = 1.0f,
        forceRegenerate: Boolean = false,
        specificChapterIndices: List<Int>? = null,
    ) {
        if (_state.value.isRunning) return
        job?.cancel()

        job = scope.launch {
            TtsResourceCoordinator.setStudioExportActive(true)
            try {
                val book = appDb.bookDao.getBook(bookUrl) ?: run {
                    _state.update { it.copy(status = "CANCELLED", errorMessage = "Không tìm thấy thông tin sách") }
                    return@launch
                }
                val allChapters = appDb.bookChapterDao.getChapterList(bookUrl)
                if (allChapters.isEmpty()) {
                    _state.update { it.copy(status = "CANCELLED", errorMessage = "Mục lục chương đang trống") }
                    return@launch
                }

                val targetChapters = if (!specificChapterIndices.isNullOrEmpty()) {
                    val indexSet = specificChapterIndices.toSet()
                    allChapters.filter { it.index in indexSet }
                } else {
                    val rangeStart = startChapterIndex.coerceIn(0, allChapters.lastIndex)
                    val rangeEnd = endChapterIndex.coerceIn(rangeStart, allChapters.lastIndex)
                    allChapters.subList(rangeStart, rangeEnd + 1)
                }

                _state.update {
                    it.copy(
                        isRunning = true,
                        bookName = book.name,
                        completedChapters = 0,
                        totalChapters = targetChapters.size,
                        skippedChapters = 0,
                        status = "RUNNING",
                        errorMessage = null,
                    )
                }

                saveResumeJob(
                    context,
                    SavedExportJob(
                        bookUrl = bookUrl,
                        bookName = book.name,
                        startChapterIndex = startChapterIndex,
                        endChapterIndex = endChapterIndex,
                        modelId = modelId,
                        voiceId = voiceId,
                        voiceName = voiceName,
                        format = format,
                        bitrateKbps = bitrateKbps,
                        speed = speed,
                        forceRegenerate = forceRegenerate,
                        specificChapterIndices = specificChapterIndices,
                    )
                )

                val engineRef = "$LOCAL_TTS_ENGINE_PREFIX$modelId:$voiceId"
                var skipped = 0
                var completed = 0

                for (ch in targetChapters) {
                    if (!job!!.isActive) {
                        _state.update { it.copy(isRunning = false, status = "CANCELLED") }
                        return@launch
                    }

                    // Anti-concurrency: Check if Reader TTS is active, pause until Reader releases priority
                    TtsResourceCoordinator.waitIfReaderActive(
                        onPaused = {
                            _state.update {
                                it.copy(
                                    status = "PAUSED",
                                    currentChapterTitle = "Tạm dừng: Nhường tài nguyên cho Reader TTS",
                                )
                            }
                        },
                        onResumed = {
                            _state.update {
                                it.copy(
                                    status = "RUNNING",
                                    currentChapterTitle = ch.title,
                                )
                            }
                        },
                    )

                    _state.update { it.copy(currentChapterTitle = ch.title) }

                    // Smart Skip: If already cached with matching voice and not forced, skip synthesis!
                    if (!forceRegenerate && AudiobookStorage.isChapterCached(book.name, ch.index, modelId, voiceId)) {
                        skipped++
                        completed++
                        _state.update { it.copy(completedChapters = completed, skippedChapters = skipped) }
                        continue
                    }

                    // Step 1: Auto-download content if cache is missing
                    var content = BookHelp.getContent(book, ch)
                    if (content.isNullOrBlank()) {
                        val bookSource = appDb.bookSourceDao.getBookSource(book.origin)
                        if (bookSource != null) {
                            _state.update { it.copy(currentChapterTitle = "Đang tải: ${ch.title}") }
                            content = runCatching {
                                WebBook.getContentAwait(bookSource, book, ch, needSave = true)
                            }.getOrNull()
                        }
                    }

                    if (content.isNullOrBlank()) {
                        Log.w("AudiobookExport", "Chapter ${ch.index} content is blank, skipping")
                        completed++
                        _state.update { it.copy(completedChapters = completed) }
                        continue
                    }

                    // Step 2: Auto-translate if text is in Chinese / foreign language
                    val speakableText = resolveTranslatedContent(book, ch, content) { statusMsg ->
                        _state.update { it.copy(currentChapterTitle = statusMsg) }
                    }

                    _state.update { it.copy(currentChapterTitle = "Tổng hợp TTS: ${ch.title}") }

                    try {
                        Log.i("AudiobookExport", "Synthesizing ch ${ch.index}: ${ch.title} with $engineRef (${speakableText.length} chars)")
                        val wavFile = LocalTtsSynthesis.synthesizeToWav(
                            context = context,
                            engineReference = engineRef,
                            text = speakableText,
                            speed = speed,
                            onProgress = { curChunk, totalChunks ->
                                val pct = if (totalChunks > 0) (curChunk * 100) / totalChunks else 0
                                _state.update {
                                    it.copy(
                                        currentChapterTitle = "Tổng hợp TTS: ${ch.title} ($curChunk/$totalChunks đoạn - $pct%)"
                                    )
                                }
                            },
                        )

                        _state.update {
                            it.copy(currentChapterTitle = "Đang lưu & mã hóa audio: ${ch.title}")
                        }

                        val wavData = readWavData(wavFile)
                        if (wavData.samples.isNotEmpty()) {
                            AudiobookStorage.saveChapterAudio(
                                bookName = book.name,
                                bookAuthor = book.author,
                                bookUrl = book.bookUrl,
                                coverUrl = book.coverUrl ?: "",
                                chapterIndex = ch.index,
                                chapterTitle = ch.title,
                                pcmSamples = wavData.samples,
                                sampleRate = wavData.sampleRate,
                                modelId = modelId,
                                voiceId = voiceId,
                                voiceName = voiceName,
                                speed = speed,
                                format = format,
                                bitrateKbps = bitrateKbps,
                            )
                            Log.i("AudiobookExport", "Successfully saved ch ${ch.index}: ${ch.title}")
                        } else {
                            Log.w("AudiobookExport", "Wav samples empty for ch ${ch.index}")
                        }
                    } catch (e: Throwable) {
                        Log.e("AudiobookExport", "Synthesis error for chapter ${ch.index}: ${ch.title}", e)
                    }

                    completed++
                    _state.update { it.copy(completedChapters = completed) }
                }

                clearResumeJob(context)
                _state.update {
                    it.copy(
                        isRunning = false,
                        status = "COMPLETED",
                        currentChapterTitle = "Hoàn tất xuất sách nói",
                    )
                }
            } finally {
                TtsResourceCoordinator.setStudioExportActive(false)
            }
        }
    }

    private suspend fun resolveTranslatedContent(
        book: Book,
        ch: BookChapter,
        rawContent: String,
        onStatusUpdate: (String) -> Unit,
    ): String {
        val hasCjk = rawContent.any { it in '\u4e00'..'\u9fff' || it in '\u3400'..'\u4dbf' }
        if (!hasCjk) {
            return rawContent
        }

        val cached = TranslationManager.getCachedTranslation(book, ch)
            ?: TranslationManager.getPreferredCachedTranslation(book, ch)?.content
        if (!cached.isNullOrBlank()) {
            return cached
        }

        val useCase = runCatching {
            GlobalContext.get().getOrNull<TranslateChapterUseCase>()
        }.getOrNull() ?: return rawContent

        val cascadeProviders = listOf(
            TranslationConstants.PROVIDER_APP_AI,
            TranslationConstants.PROVIDER_LOCAL_AI,
            TranslationConstants.PROVIDER_NMT,
            TranslationConstants.PROVIDER_QUICK_TRANSLATOR,
        )

        for (provider in cascadeProviders) {
            onStatusUpdate("Đang dịch ($provider): ${ch.title}")
            val res = runCatching {
                useCase.execute(
                    book = book,
                    bookChapter = ch,
                    forceRetranslate = false,
                    provider = provider,
                    targetLanguage = "vi",
                    onProgress = {},
                    onTranslateStarted = {},
                )
            }.getOrNull()

            val text = res?.getOrNull()
            if (!text.isNullOrBlank()) {
                return text
            }
        }

        return rawContent
    }

    fun stop(context: Context? = null) {
        job?.cancel()
        job = null
        context?.let { clearResumeJob(it) }
        _state.update { it.copy(isRunning = false, status = "CANCELLED") }
        scope.launch {
            TtsResourceCoordinator.setStudioExportActive(false)
        }
    }

    private data class WavData(val samples: FloatArray, val sampleRate: Int)

    private fun readWavData(file: File): WavData {
        if (!file.isFile || file.length() <= 44) return WavData(FloatArray(0), 24000)
        val bytes = file.readBytes()
        val sampleRate = runCatching {
            ByteBuffer.wrap(bytes, 24, 4).order(ByteOrder.LITTLE_ENDIAN).int
        }.getOrDefault(24000)
        val dataSize = bytes.size - 44
        val shorts = dataSize / 2
        val samples = FloatArray(shorts)
        val buf = ByteBuffer.wrap(bytes, 44, dataSize).order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until shorts) {
            samples[i] = buf.short.toFloat() / Short.MAX_VALUE
        }
        return WavData(samples, sampleRate)
    }
}
