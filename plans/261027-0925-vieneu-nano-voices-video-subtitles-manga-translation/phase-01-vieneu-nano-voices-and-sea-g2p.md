# Phase 01: Hoàn Thiện Danh Sách Giọng VieNeu V3 Nano & Chuẩn Hóa TTS Với Sea-G2P Chuẩn

Status: ✅ Complete
Dependencies: None

## Objective
Hoàn thiện danh sách giọng đọc của VieNeu V3 Nano bằng cách đưa toàn bộ 25 speaker embeddings 192-chiều từ kho tài nguyên Vbook vào `voices_v3_nano.json`, đồng bộ định nghĩa giọng trong `LocalTtsModelRegistry.kt`, loại bỏ triệt để việc fallback về dummy embedding. Giữ vững quy chuẩn: CHỈ sử dụng Sea-G2P chuẩn và hệ thống từ điển 2 tầng (`default_tts_rules.json`, 17.7k từ Vbook) cho TTS.

## 5 Phát Hiện Thiếu Sót & Giải Pháp Khắc Phục Trước Thực Thi (Pre-Flight Audit)

1. **Thiếu sót 1: `voices_v3_nano.json` hiện chỉ có 11 presets:**
   - Kho tài nguyên Vbook (`tools/Vbook/vieneu-v3-turbo/voices/`) có đủ 25 thư mục giọng với file `speaker.emb.txt` (192 float).
   - *Khắc phục:* Viết script tự động nạp toàn bộ 25 vector này vào `presets` của `voices_v3_nano.json`, đặt tên hiển thị tiếng Việt chuẩn có dấu (Minh Quân Pro, Adam bựa, Trúc Ly, Anh Khôi, Mai Anh, Thùy Dung, Thiền Tâm Đức, Ngọc Huyền, Quang Sơn, Ngọc Trân, Minh Đức, Phạm Tuyên, Thái Sơn, Xuân Vĩnh, Thanh Bình, Ngọc Linh, Đoan Trang, Thục Đoan, Minh Triết, Mỹ Duyên, Quỳnh Anh, Đức Trí, Kim Thanh, Adam, Mạnh Dũng).
2. **Thiếu sót 2: Cơ chế `isInstalledProperly` bỏ qua cập nhật trên máy đã cài:**
   - Trong `LocalTtsModelRegistry.ensureBundledVieNeuNano()`, nếu thư mục model đã tồn tại thì nó return luôn mà không ghi đè `voices_v3_nano.json` mới hoặc cập nhật `model.manifest.json`.
   - *Khắc phục:* Bổ sung điều kiện kiểm tra: nếu `manifest.voices.size < 25` hoặc `voices_v3_nano.json` trong target chưa đủ 25 preset thì tự động đồng bộ lại từ assets vào thư mục target và cập nhật lại manifest.
3. **Thiếu sót 3: Nguy cơ fallback dummy 0.05f khi thiếu ma trận `style`:**
   - Trong `VieNeuNanoOnnxEngine.resolveVoiceAcoustics()`, dòng 179: `if (embArray != null && styleArray != null)`. Nếu voice mới chỉ có `speaker_emb` mà chưa có `style` (50x256), nó sẽ nhảy xuống fallback dummy 0.05f!
   - *Khắc phục:* Tách biệt speaker embedding và style matrix:
     - Luôn nạp đúng vector `speaker_emb` 192-d của giọng đó.
     - Nếu `style` chưa có riêng, tự động gán `styleMatrix` chuẩn theo giới tính giọng: Giọng Nam dùng style của `Minh Quân` / `Adam`, Giọng Nữ dùng style của `Trúc Ly` / `Ái Hân`. Loại bỏ triệt để fallback dummy 0.05f.
4. **Thiếu sót 4: Tra cứu tên giọng (Alias Normalization):**
   - Đảm bảo trong `voices_v3_nano.json` mỗi preset có cả key tiếng Việt có dấu (`"Minh Quân Pro"`) và key không dấu/snake_case (`"minh_quan_pro"`) để tra cứu $O(1)$ không bao giờ bị trượt.
5. **Thiếu sót 5: Ngưỡng ID giọng Cloned:**
   - Trong `LocalTtsModelRegistry.kt`, dòng 98: `if (vId != null && vId >= 9)`.
   - Khi tăng số giọng mặc định lên 25 (ID 0 đến 24), ngưỡng nhận diện giọng cloned người dùng tự tạo phải đổi thành `vId >= 25`.

---

## Requirements

### Functional
- [x] Trích xuất toàn bộ 25 vector speaker embedding 192-chiều từ `tools/Vbook/vieneu-v3-turbo/voices/*/speaker.emb.txt` và đóng gói vào `app/src/main/assets/tts_models/vieneu_nano/voices_v3_nano.json`.
- [x] Cập nhật `LocalTtsModelRegistry.kt` để đăng ký đầy đủ 25 giọng đọc chuẩn (ID 0 đến 24).
- [x] Cập nhật cơ chế đồng bộ trong `ensureBundledVieNeuNano()` để máy đã cài tự động nhận đủ 25 giọng.
- [x] Cập nhật `VieNeuNanoOnnxEngine.kt`:
  - Ghép cặp `speaker_emb` 192-d với `styleMatrix` thông minh theo giới tính (Nam/Nữ) nếu preset không có style riêng.
  - Loại bỏ hoàn toàn fallback về mảng số ảo (`0.05f`), ném lỗi hoặc log cảnh báo rõ ràng nếu thiếu embedding.
- [x] Giữ nguyên 100% tính toàn vẹn của luồng Sea-G2P chuẩn và hệ thống từ điển 2 tầng (`default_tts_rules.json`, 17.7k từ Vbook).

### Non-Functional
- [x] Thời gian nạp embedding: $< 1$ms từ JSON cache.
- [x] Tương thích 100% với các tính năng P133-P138 (không nuốt chữ, ngắt nghỉ mượt mà).

## Implementation Steps
1. [x] Viết script Python tự động parse và gộp 25 tệp `speaker.emb.txt` thành mảng `presets` trong `voices_v3_nano.json`.
2. [x] Sửa `LocalTtsModelRegistry.kt` khai báo danh sách `baseVoices` đầy đủ 25 giọng, đảm bảo mapping ID và tên khớp với `voices_v3_nano.json`, nâng ngưỡng clone lên $\ge 25$, bổ sung auto-sync cho target cũ.
3. [x] Cải tiến `VieNeuNanoOnnxEngine.kt` để nạp và ghép style ma trận chuẩn cho từng giọng.
4. [x] Viết Unit Test `VieNeuNanoVoicesTest.kt` kiểm tra:
   - Tất cả 25 giọng đều có vector 192-chiều hợp lệ (không rỗng, không NaN/Inf).
   - VieNeuNanoOnnxEngine tổng hợp âm thanh thành công cho từng giọng trong 25 giọng.

## Files to Create/Modify
- `app/src/main/assets/tts_models/vieneu_nano/voices_v3_nano.json` - Bổ sung đầy đủ 25 presets embedding.
- `app/src/main/java/io/legado/app/model/tts/LocalTtsModelRegistry.kt` - Đăng ký đầy đủ danh sách 25 giọng và logic auto-sync.
- `app/src/main/java/io/legado/app/model/tts/VieNeuNanoOnnxEngine.kt` - Tinh chỉnh nạp vector, ghép style theo giới tính, xóa dummy fallback.
- `app/src/test/java/io/legado/app/model/tts/VieNeuNanoVoicesTest.kt` - Unit test kiểm thử độ toàn vẹn của 25 giọng.

## Test Criteria
- [x] Tất cả 25 giọng đọc đều được hiển thị trên giao diện cài đặt TTS và thanh điều khiển ReadAloud.
- [x] Khi chọn bất kỳ giọng nào trong 25 giọng, giọng phát ra mang đúng đặc trưng âm học của giọng đó, không bị rè hoặc câm tiếng.
- [x] Unit test pass 100%.

---
Next Phase: [phase-02-video-subtitles.md](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/plans/261027-0925-vieneu-nano-voices-video-subtitles-manga-translation/phase-02-video-subtitles.md)
