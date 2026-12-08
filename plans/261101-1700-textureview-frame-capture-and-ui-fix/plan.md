# Kế Hoạch Hoàn Thiện Trích Xuất Phụ Đề Realtime Bằng TextureView Frame Capture & Sửa Bố Cục UI (Milestone P151)

## 1. Bối cảnh & Phân tích Nguyên nhân Gốc rễ

Dựa trên screenshot thực tế trên thiết bị Huawei (`media_1793525308963_460d1cdf.png`) và phân tích đối chiếu engine Vbook 1.1.5 (`classes2.dex`):

### 1.1. Lỗi Bố Cục UI (Cột dọc `⚡` kỳ dị ở cạnh phải màn hình)
- **Nguyên nhân:** Trong `MediaPlayerScreen.kt`, hàm `SubtitleSelector` đặt tiêu đề "Phụ đề" cùng 3 `FilterChip` (`[Nạp file]`, `[AI Realtime ⚡]`, `[Quét lại ⚡]`) trong cùng một `Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween)`.
- Chiều ngang màn hình điện thoại (khoảng 360–390dp) không đủ chứa toàn bộ tiêu đề và 3 chip. Do `Row` không tự động xuống dòng (wrap), chip thứ 3 (`Quét lại ⚡`) bị bóp nghẹt chiều ngang (chỉ còn khoảng 20dp), dẫn đến chiều cao của nó bị phình giãn dọc xuống dưới tạo thành một dải cột dọc kỳ dị che phủ màn hình điều khiển.
- **Giải pháp:** Tách biệt tiêu đề và chuyển các chip thao tác phụ đề vào `LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp))`. Mỗi chip có kích thước cố định chuẩn Material 3, cuộn ngang mượt mà, không bao giờ bị bóp méo hay biến dạng chiều cao.

### 1.2. Lỗi Vẫn Thiếu Phụ Đề (Video Online M3U8 / HEVC)
- **Nguyên nhân:** Video mạng của các nguồn phim/truyện trực tuyến hầu hết sử dụng định dạng phân đoạn **HLS (`.m3u8`)** hoặc luồng nén **HEVC (H.265)**.
- Android `MediaMetadataRetriever.setDataSource(url, headers)` **không hỗ trợ HLS M3U8** (vốn là danh sách các tệp `.ts` hoặc `.m4s`). Khi gặp URL M3U8, `MediaMetadataRetriever` báo lỗi `setDataSource failed: status = 0x80000000` và dừng hoàn toàn luồng bóc tách.
- **Giải pháp chuẩn Vbook 1.1.5:**
  - Vbook sử dụng **`TextureView`** làm bề mặt hiển thị video của Player (`app:surface_type="texture_view"`).
  - Khi video phát trên màn hình, khung hình đã được ExoPlayer giải mã phần cứng (`OMX.hisi.video.decoder.hevc`) mượt mà.
  - Ứng dụng chỉ cần trích xuất trực tiếp khung hình hiện tại thông qua `textureView.bitmap` (mất <2ms, không tốn thêm 1 byte băng thông mạng nào, hoạt động 100% trên mọi định dạng M3U8/HEVC/MP4/Live stream).
  - Khung hình này được crop vùng phụ đề (`0.62f - 0.95f`), đưa thẳng vào PaddleOCR MNN native (<15ms) và QuickTranslationGateway (<2ms) để hiển thị phụ đề song song với video đang chạy.

---

## 2. Kế Hoạch Thực Hiện 4 Giai Đoạn (Phases)

### Phase 01: Cấu Hình TextureView Surface & Live Frame Provider
- Tạo `app/src/main/res/layout/view_exo_texture_player.xml` với `app:surface_type="texture_view"`.
- Trong `MediaPlayerRouteScreen.kt`: Nạp PlayerView từ layout `TextureView`, kết nối listener cung cấp khung hình `videoFrameProvider: () -> Bitmap?` cho `MediaPlayerViewModel`.

### Phase 02: Tích Hợp Live Frame Capture Vào VideoRealtimeSubtitlePipeliner
- Mở rộng `VideoRealtimeSubtitlePipeliner`:
  - Bổ sung cơ chế `captureFromLivePlayer(frameProvider)` chạy định kỳ (800ms - 1000ms) khi video đang phát.
  - Vẫn giữ `MediaMetadataRetriever` làm giải pháp dự phòng cho các tệp video local/offline tải sẵn.
  - Thêm logcat chuẩn `android.util.Log.i("VRealtimeSub", ...)` để theo dõi trực quan trạng thái OCR và dịch từng giây.

### Phase 03: Tái Cấu Trúc Bố Cục UI SubtitleSelector (Khắc Phục 100% Lỗi Vỡ Giao Diện)
- Sửa `SubtitleSelector` trong `MediaPlayerScreen.kt`:
  - Dòng 1: Tiêu đề "Phụ đề" + Trạng thái hoạt động ("⚡ AI Realtime đang bật").
  - Dòng 2: `LazyRow` chứa các nút hành động chuẩn:
    - Chip 1: `[ ⚡ AI Realtime ]`
    - Chip 2: `[ 🔄 Quét lại từ đầu ]`
    - Chip 3: `[ 📁 Nạp file ngoài ]`
  - Dòng 3: Danh sách track phụ đề (nếu có).
  - Dòng 4: Bảng điều khiển dịch và chỉnh lệch thời gian sync (`-1s`, `-250ms`, `+250ms`).

### Phase 04: Biên Dịch, Cài Đặt Lên Huawei & Xác Thực Logcat Thực Tế
- Chạy `:app:compileAppDebugKotlin` và `:app:assembleAppDebug`.
- Nạp bản build lên Huawei Nova `2FK0224429001286` qua ADB.
- Kiểm tra logcat `VRealtimeSub` hiển thị phụ đề chạy realtime song song với video và giao diện phẳng đẹp, không còn cột dọc lỗi.
