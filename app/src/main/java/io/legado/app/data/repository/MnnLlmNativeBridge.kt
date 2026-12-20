package io.legado.app.data.repository

import android.os.Build
import androidx.annotation.Keep

/**
 * JNI bridge to `libmnn_llm_jni.so` (Alibaba MNN Transformer LLM engine).
 * Safely reports `isAvailable = false` on JVM unit tests or devices without the packaged library.
 */
@Keep
internal object MnnLlmNativeBridge {
    val loadErrorMessage: String
    val isAvailable: Boolean

    init {
        val supported64Bit = runCatching { Build.SUPPORTED_64_BIT_ABIS }.getOrNull()
        if (supported64Bit == null || supported64Bit.isEmpty()) {
            isAvailable = false
            loadErrorMessage = "MNN-LLM yêu cầu thiết bị 64-bit (arm64-v8a hoặc x86_64)."
        } else {
            val result = runCatching { System.loadLibrary("mnn_llm_jni") }
            isAvailable = result.isSuccess
            loadErrorMessage = result.exceptionOrNull()?.let { err ->
                "Chưa nạp được libmnn_llm_jni.so: ${err.message ?: err::class.java.simpleName}"
            } ?: "MNN-LLM runtime chưa được đóng gói cho ABI ${supported64Bit.firstOrNull()}"
        }
    }

    @Keep
    interface Callback {
        fun onToken(text: String)
        fun isCancelled(): Boolean
    }

    @Keep
    @JvmStatic
    external fun nativeLoad(configJsonPath: String): Long

    @Keep
    @JvmStatic
    external fun nativeGenerate(
        handle: Long,
        roles: Array<String>,
        contents: Array<String>,
        maxOutputTokens: Int,
        temperature: Float,
        topP: Float,
        topK: Int,
        repetitionPenalty: Float,
        callback: Callback,
    )

    @Keep
    @JvmStatic
    external fun nativeCancel(handle: Long)

    @Keep
    @JvmStatic
    external fun nativeFree(handle: Long)
}
