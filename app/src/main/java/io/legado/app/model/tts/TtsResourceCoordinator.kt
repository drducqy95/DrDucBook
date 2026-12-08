package io.legado.app.model.tts

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Điều phối tài nguyên ONNX Runtime và giải quyết tranh chấp giữa
 * Reader TTS (Ưu tiên số 1 - tương tác trực tiếp) và Audiobook Studio Batch Export (Ưu tiên số 2 - chạy nền).
 */
object TtsResourceCoordinator {

    private val mutex = Mutex()
    private val _isReaderActive = MutableStateFlow(false)
    val isReaderActive = _isReaderActive.asStateFlow()

    private val _isStudioExportActive = MutableStateFlow(false)
    val isStudioExportActive = _isStudioExportActive.asStateFlow()

    suspend fun acquireReaderPriority() {
        mutex.withLock {
            _isReaderActive.value = true
        }
    }

    suspend fun releaseReaderPriority() {
        mutex.withLock {
            _isReaderActive.value = false
        }
    }

    suspend fun setStudioExportActive(active: Boolean) {
        mutex.withLock {
            _isStudioExportActive.value = active
        }
    }

    /**
     * Tiến trình xuất nền gọi hàm này trước khi gọi tổng hợp ONNX.
     * Nếu Reader TTS đang đọc, coroutine này sẽ tự động suspend nhường CPU/RAM,
     * và tự động resume khi Reader kết thúc.
     */
    suspend fun waitIfReaderActive(
        timeoutMs: Long = 15_000L,
        onPaused: (() -> Unit)? = null,
        onResumed: (() -> Unit)? = null,
    ) {
        if (_isReaderActive.value) {
            onPaused?.invoke()
            withTimeoutOrNull(timeoutMs) {
                _isReaderActive.first { !it }
            }
            onResumed?.invoke()
        }
    }
}
