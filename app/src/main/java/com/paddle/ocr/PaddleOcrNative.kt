package com.paddle.ocr

import androidx.annotation.Keep
import io.legado.app.constant.AppLog

/**
 * JNI Bridge to libMNN.so and libpaddleocr.so (Alibaba MNN + PaddleOCR PP-OCRv6).
 *
 * Package name 'com.paddle.ocr' MUST match the native JNI symbol table:
 * - Java_com_paddle_ocr_PaddleOcrNative_nativeCreate
 * - Java_com_paddle_ocr_PaddleOcrNative_nativeDestroy
 * - Java_com_paddle_ocr_PaddleOcrNative_nativeDetect
 * - Java_com_paddle_ocr_PaddleOcrNative_nativeIsLoaded
 * - Java_com_paddle_ocr_PaddleOcrNative_nativeSetOptions
 */
@Keep
class PaddleOcrNative {

    companion object {
        private const val TAG = "PaddleOcrNative"
        private var isLoaded = false

        init {
            loadNativeLibraries()
        }

        fun loadNativeLibraries(): Boolean {
            if (isLoaded) return true
            return try {
                System.loadLibrary("MNN")
                System.loadLibrary("paddleocr")
                isLoaded = true
                AppLog.put("$TAG: Đã nạp thành công libMNN.so và libpaddleocr.so bản địa.")
                true
            } catch (t: Throwable) {
                runCatching { AppLog.put("$TAG: Không thể nạp thư viện libpaddleocr/MNN: ${t.message}") }
                false
            }
        }

        fun isSupported(): Boolean {
            if (!isLoaded) {
                loadNativeLibraries()
            }
            return isLoaded
        }
    }

    external fun nativeCreate(
        detModel: String,
        clsModel: String,
        recModel: String,
        keysPath: String,
        numThreads: Int,
        useGpu: Int,
    ): Long

    external fun nativeDestroy(handle: Long)

    external fun nativeDetect(handle: Long, argb: IntArray, width: Int, height: Int): String?

    external fun nativeIsLoaded(handle: Long): Boolean

    external fun nativeSetOptions(
        handle: Long,
        maxSideLen: Int,
        binThreshold: Float,
        boxThreshold: Float,
        unclipRatio: Float,
        recThreshold: Float,
    )
}
