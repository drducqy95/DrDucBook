package io.legado.app.help.dict

import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import io.legado.app.constant.AppLog
import io.legado.app.help.http.okHttpClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Request
import splitties.init.appCtx
import java.io.File
import java.net.URLEncoder
import java.util.Locale

/**
 * Audio pronunciation player for dictionary entries.
 * Automatically chooses the appropriate TTS language (Chinese, English, Vietnamese)
 * with a Dual Engine:
 * 1. Native Android TextToSpeech (if available and voice is installed).
 * 2. Automatic Online Audio Fallback via OkHttp + MediaPlayer (downloading clean MP3 stream to temp file).
 */
object DictAudioPronouncer {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(Dispatchers.IO)
    private var textToSpeech: TextToSpeech? = null
    private var isInitialized = false
    private var isTtsAvailable = false
    private var mediaPlayer: MediaPlayer? = null
    private var downloadJob: Job? = null
    private val pendingRequests = mutableListOf<Pair<String, Locale>>()

    @Synchronized
    private fun ensureTts(onReady: () -> Unit) {
        if (textToSpeech != null && isInitialized) {
            onReady()
            return
        }
        if (textToSpeech == null) {
            textToSpeech = TextToSpeech(appCtx) { status ->
                synchronized(DictAudioPronouncer) {
                    if (status == TextToSpeech.SUCCESS) {
                        isInitialized = true
                        isTtsAvailable = true
                        textToSpeech?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                            override fun onStart(utteranceId: String?) {}
                            override fun onDone(utteranceId: String?) {}
                            @Deprecated("Deprecated in Java")
                            override fun onError(utteranceId: String?) {
                                AppLog.put("DictAudioPronouncer TTS utterance error: $utteranceId")
                            }
                        })
                    } else {
                        isInitialized = true
                        isTtsAvailable = false
                        AppLog.put("DictAudioPronouncer native TextToSpeech not available (status=$status), switching to online audio fallback")
                    }
                    mainHandler.post {
                        synchronized(DictAudioPronouncer) {
                            pendingRequests.forEach { (word, loc) ->
                                speakInternal(word, loc)
                            }
                            pendingRequests.clear()
                        }
                    }
                }
            }
        }
    }

    /**
     * Pronounce the given word with auto-detected language.
     */
    fun pronounce(word: String, preferredLocale: Locale? = null) {
        val clean = word.trim()
        if (clean.isBlank()) return
        val targetLocale = preferredLocale ?: detectLocale(clean)
        synchronized(this) {
            if (isInitialized) {
                speakInternal(clean, targetLocale)
            } else {
                pendingRequests.add(clean to targetLocale)
                ensureTts {
                    speakInternal(clean, targetLocale)
                }
            }
        }
    }

    private fun speakInternal(text: String, locale: Locale) {
        val tts = textToSpeech
        if (tts != null && isTtsAvailable) {
            val avail = runCatching { tts.isLanguageAvailable(locale) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
            if (avail >= TextToSpeech.LANG_AVAILABLE) {
                val langResult = runCatching { tts.setLanguage(locale) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
                if (langResult >= TextToSpeech.LANG_AVAILABLE) {
                    val speakRes = runCatching {
                        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "dict_${System.currentTimeMillis()}")
                    }.getOrDefault(TextToSpeech.ERROR)
                    if (speakRes == TextToSpeech.SUCCESS) {
                        return
                    }
                }
            }
        }
        // Fallback to online audio stream
        playOnlineAudio(text, locale)
    }

    private fun playOnlineAudio(text: String, locale: Locale) {
        downloadJob?.cancel()
        downloadJob = scope.launch {
            val encoded = runCatching { URLEncoder.encode(text, "UTF-8") }.getOrDefault(text)
            val langTag = when (locale.language) {
                "zh" -> "zh-CN"
                "en" -> "en"
                else -> "vi"
            }
            val audioUrl = "https://translate.google.com/translate_tts?ie=UTF-8&tl=$langTag&client=tw-ob&q=$encoded"

            runCatching {
                val request = Request.Builder()
                    .url(audioUrl)
                    .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
                    .header("Referer", "https://translate.google.com/")
                    .build()

                val response = okHttpClient.newCall(request).execute()
                if (response.isSuccessful) {
                    val bytes = response.body.bytes()
                    if (bytes.size > 200) {
                        val cacheFile = File(appCtx.cacheDir, "dict_pronounce_${System.currentTimeMillis()}.mp3")
                        cacheFile.writeBytes(bytes)
                        withContext(Dispatchers.Main) {
                            playLocalFile(cacheFile)
                        }
                    }
                } else {
                    AppLog.put("DictAudioPronouncer failed to download audio, status=${response.code}")
                }
            }.onFailure {
                AppLog.put("DictAudioPronouncer download error for $text", it)
            }
        }
    }

    private fun playLocalFile(file: File) {
        synchronized(DictAudioPronouncer) {
            try {
                mediaPlayer?.stop()
                mediaPlayer?.release()
            } catch (_: Throwable) {
            }
            mediaPlayer = null

            try {
                val player = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .build()
                    )
                    setDataSource(file.absolutePath)
                    setOnPreparedListener { mp ->
                        mp.start()
                    }
                    setOnCompletionListener { mp ->
                        mp.release()
                        file.delete()
                        synchronized(DictAudioPronouncer) {
                            if (mediaPlayer === mp) mediaPlayer = null
                        }
                    }
                    setOnErrorListener { mp, what, extra ->
                        AppLog.put("DictAudioPronouncer local playback error: what=$what, extra=$extra")
                        mp.release()
                        file.delete()
                        synchronized(DictAudioPronouncer) {
                            if (mediaPlayer === mp) mediaPlayer = null
                        }
                        true
                    }
                    prepareAsync()
                }
                mediaPlayer = player
            } catch (e: Throwable) {
                AppLog.put("DictAudioPronouncer failed to play local file ${file.name}", e)
                file.delete()
            }
        }
    }

    fun stop() {
        downloadJob?.cancel()
        runCatching { textToSpeech?.stop() }
        synchronized(this) {
            runCatching {
                mediaPlayer?.stop()
                mediaPlayer?.release()
            }
            mediaPlayer = null
        }
    }

    fun release() {
        downloadJob?.cancel()
        synchronized(this) {
            runCatching {
                textToSpeech?.stop()
                textToSpeech?.shutdown()
            }
            textToSpeech = null
            isInitialized = false
            isTtsAvailable = false
            pendingRequests.clear()
            runCatching {
                mediaPlayer?.stop()
                mediaPlayer?.release()
            }
            mediaPlayer = null
        }
    }

    fun detectLocale(text: String): Locale {
        val trimmed = text.trim()
        for (ch in trimmed) {
            val code = ch.code
            if (code in 0x4E00..0x9FFF || code in 0x3400..0x4DBF || code in 0x20000..0x2A6DF || code in 0xF900..0xFAFF) {
                return Locale.CHINESE
            }
        }
        if (trimmed.matches(Regex("^[a-zA-Z\\s'’\\-]+$"))) {
            return Locale.US
        }
        return Locale.forLanguageTag("vi-VN")
    }
}
