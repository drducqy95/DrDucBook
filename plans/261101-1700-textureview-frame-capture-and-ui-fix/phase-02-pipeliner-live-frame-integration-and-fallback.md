# Phase 02: Tích Hợp Live Frame Capture Vào VideoRealtimeSubtitlePipeliner

## Mục tiêu
Tích hợp nguồn khung hình `frameProvider` trực tiếp từ màn hình vào `VideoRealtimeSubtitlePipeliner`, kết hợp với MNN PaddleOCR Native và QuickTranslationGateway để bóc tách và dịch phụ đề song song với chuyển động của video.

## Chi tiết thực hiện

### 1. Mở rộng `VideoRealtimeSubtitlePipeliner.kt`
- Thêm biến tham chiếu:
  ```kotlin
  private var liveFrameProvider: (() -> Bitmap?)? = null
  ```
- Thêm hàm gán/hủy:
  ```kotlin
  fun attachLiveFrameProvider(provider: (() -> Bitmap?)?) {
      this.liveFrameProvider = provider
  }
  ```
- Trong vòng lặp `processLivePlayback`:
  - Mỗi khi video đang phát (`isPlaying`) hoặc vị trí hiện tại thay đổi:
  - Lấy `liveFrameProvider?.invoke()`.
  - Nếu có bitmap:
    - Cắt dải đáy (`cropYFactor = 0.62f`, `cropHeightFactor = 0.33f`).
    - Thực thi `nativeOcr.nativeDetect(handle, pixels, w, h)`.
    - Làm sạch văn bản (`cleanCjkText`), lọc nhiễu (`isGarbageOcrNoise`).
    - Dịch tức thời qua `quickTranslationGateway.translate(...)`.
    - Phát sinh `SubtitleCue` và đẩy thẳng lên UI.
  - Thêm thẻ logcat rõ ràng `android.util.Log.i("VRealtimeSub", ...)` để lập trình viên và người dùng dễ dàng theo dõi trên logcat.
- Nếu không có `liveFrameProvider` (ví dụ phát nền hoặc file local), tự động fallback sang `MediaMetadataRetriever`.
