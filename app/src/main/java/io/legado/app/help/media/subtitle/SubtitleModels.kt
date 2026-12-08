package io.legado.app.help.media.subtitle

import androidx.compose.runtime.Stable

@Stable
data class SubtitleCue(
    val index: Int,
    val startTimeMs: Long,
    val endTimeMs: Long,
    val originalText: String,
    val translatedText: String? = null,
) {
    fun withOffset(offsetMs: Long): SubtitleCue = copy(
        startTimeMs = (startTimeMs + offsetMs).coerceAtLeast(0L),
        endTimeMs = (endTimeMs + offsetMs).coerceAtLeast(0L)
    )

    fun displayText(mode: SubtitleDisplayMode): String = when (mode) {
        SubtitleDisplayMode.VIETNAMESE_ONLY -> translatedText?.ifBlank { originalText } ?: originalText
        SubtitleDisplayMode.BILINGUAL -> {
            val trans = translatedText?.takeIf { it.isNotBlank() }
            if (trans != null && trans != originalText) {
                "$originalText\n$trans"
            } else {
                originalText
            }
        }
        SubtitleDisplayMode.ORIGINAL_ONLY -> originalText
    }
}

enum class SubtitleDisplayMode(val label: String) {
    VIETNAMESE_ONLY("Tiếng Việt"),
    BILINGUAL("Song ngữ"),
    ORIGINAL_ONLY("Tiếng gốc"),
}

enum class SubtitleFormat {
    SRT,
    WEBVTT,
    AUTO,
}

enum class SttEngineMode(val label: String, val description: String) {
    VIDEO_OCR("Bóc tách phụ đề cứng (Video OCR) [Khuyên dùng]", "Nhận dạng phụ đề in sẵn trên video bằng Google ML Kit & PaddleOCR (nhanh & chuẩn nhất cho phim ngắn)"),
    OFFLINE_SENSEVOICE("Model AI (Offline)", ""),
    AUTO("Tự động (Ưu tiên OCR -> AI Cloud)", "Tự động nhận dạng phụ đề cứng trước, nếu không có sẽ dùng AI Cloud"),
    AI_ROUTER("AI Cloud (Gemini / Whisper)", "Nhận dạng phụ đề siêu tốc 1-2 giây qua AI Router"),
    OFFLINE_SHERPA("Sherpa-ONNX (Ngoại tuyến)", "Sử dụng engine Sherpa-ONNX tích hợp sẵn"),
}

@Stable
data class SttLanguageOption(
    val code: String,
    val label: String,
) {
    companion object {
        val DEFAULT_OPTIONS = listOf(
            SttLanguageOption("auto", "Tự động phát hiện"),
            SttLanguageOption("zh", "Tiếng Trung (Trung văn)"),
            SttLanguageOption("en", "Tiếng Anh (English)"),
            SttLanguageOption("ja", "Tiếng Nhật (日本語)"),
            SttLanguageOption("ko", "Tiếng Hàn (한국어)"),
            SttLanguageOption("vi", "Tiếng Việt"),
        )
    }
}
