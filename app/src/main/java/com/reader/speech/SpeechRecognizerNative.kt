package com.reader.speech

import androidx.annotation.Keep
import io.legado.app.constant.AppLog

/**
 * JNI Bridge to libspeechasr.so and libaudiocpp.so for SenseVoice GGUF + Silero VAD.
 *
 * Package name 'com.reader.speech' matches the native JNI exported symbol table
 * in libspeechasr.so (Java_com_reader_speech_SpeechRecognizerNative_*).
 */
@Keep
class SpeechRecognizerNative {

    companion object {
        private const val TAG = "SpeechRecognizerNative"
        private var isNativeLoaded = false

        init {
            loadNativeLibraries()
        }

        fun loadNativeLibraries(): Boolean {
            if (isNativeLoaded) return true
            return try {
                System.loadLibrary("audiocpp")
                System.loadLibrary("speechasr")
                isNativeLoaded = true
                AppLog.put("$TAG: Thư viện bản địa audiocpp và speechasr đã được nạp thành công.")
                true
            } catch (t: Throwable) {
                AppLog.put("$TAG: Không thể nạp thư viện speechasr: ${t.message}")
                false
            }
        }

        fun isSupported(): Boolean {
            if (!isNativeLoaded) {
                loadNativeLibraries()
            }
            return isNativeLoaded
        }
    }

    external fun load(modelPath: String, vadModelPath: String, threads: Int): Boolean
    external fun isLoaded(): Boolean
    external fun transcribe(pcm: FloatArray, language: String, maxSegmentMs: Int): Array<Any?>?
    external fun stop()
    external fun release()
    external fun lastError(): String
}
