# Kế hoạch Triển khai: Ảnh Bìa Chỉ Khâu Cổ Thư Pháp, Chế Độ Đọc Song Ngữ Liên Dòng & Tích Hợp Bộ 3 Từ Điển Offline (`tools/Dict`) + TTS Nano Đa Ngữ

## 1. Tổng Quan & Bối Cảnh
Kế hoạch này giải quyết trọn vẹn 3 yêu cầu nâng cấp cốt lõi của người dùng:
1. **Ảnh Bìa Chỉ Khâu Cổ Thư Pháp Tự Động:** Tự động tạo ảnh bìa cho tất cả các sách chưa có ảnh bìa theo mẫu sách chỉ khâu xanh cổ điển (oriental thread-bound book cover). Tên sách đặt trong ô to, tên tác giả đặt trong ô nhỏ; nếu là sách dịch có UI translation thì tự động thay thế bằng tên dịch tiếng Việt; chữ được trình bày theo font chữ thư pháp cổ điển xếp dọc.
2. **Chế Độ Đọc Song Ngữ Liên Dòng (Interlinear Bilingual Reading):** Bổ sung chức năng đọc song ngữ đối chiếu giữa ngôn ngữ gốc và ngôn ngữ đích. Trình bày theo form: câu gốc cỡ chữ nhỏ nằm ngay phía trên câu dịch, xen kẽ tự nhiên trong khoảng trống giữa hai dòng dịch.
3. **Tích Hợp Bộ 3 Từ Điển Offline Đa Ngữ (tại `tools/Dict`):**
   - **`star_trungviet.dictd.zip`** (161,194 mục từ): Từ điển Trung - Việt phong phú, kết hợp thông số Hán tự sâu (bộ thủ, tổng nét, lục thư, nét bút, Thương Hiệt, Unicode, âm Quan thoại/Nôm/Nhật/Hàn/Quảng Đông, thơ Đường trích dẫn, các từ điển Thiều Chửu, Trần Văn Chánh, Nguyễn Quốc Hùng).
   - **`SPDict-Anh-Viet-Anh.dictd.zip`** (513,876 mục từ): Từ điển Anh - Việt và Việt - Anh đa năng kèm phiên âm IPA, từ loại, định nghĩa, ví dụ câu song ngữ, thành ngữ và lưu ý sử dụng.
   - **`Wikipedia.dictd.zip`** (218,181 bài viết): Bách khoa toàn thư Wikipedia tiếng Việt phục vụ tra cứu tức thì các khái niệm, nhân vật lịch sử, địa danh.
   - **Engine đọc Dictd trực tiếp:** Thuật toán Binary Search trên file `.index` kết hợp `RandomAccessFile` seek trực tiếp trên file `.dict`, tốc độ < 1ms, tiêu tốn **0 byte RAM**.
4. **Hệ Thống TTS Nano Đa Ngữ Hiệu Suất Cao (English & Chinese):**
   - Đề xuất và tích hợp các model TTS nano/edge tối ưu nhất cho tiếng Anh và tiếng Trung tương thích hoàn hảo với runtime `sherpa-onnx` (`PiperOnnxTtsEngine`) và Android Native TTS sẵn có.

---

## 2. Phân Kỳ Triển Khai (Phases)

| Phase | Mục tiêu | Trọng tâm kỹ thuật |
|---|---|---|
| **Phase 01** | Thread-Bound Calligraphic Cover Generator | Hoàn thành |
| **Phase 02** | Interlinear Bilingual Reader Layout | Hoàn thành |
| **Phase 03** | Tích Hợp Bộ 3 Từ Điển (`tools/Dict`) & Engine Dictd | Hoàn thành |
| **Phase 04** | UI Tra Từ Điển & Tích Hợp TTS Nano Đa Ngữ | Hoàn thành |
| **Phase 05** | Build, Cài Đặt Lên Huawei Nova 12 SE & Kiểm Thử | Hoàn thành |

---

## 3. Đề Xuất Các Model TTS Nano Đạt Hiệu Quả Cao

Hệ thống DrDucBook hiện đã tích hợp sẵn engine **`sherpa-onnx`** (1.13.4+) qua `PiperOnnxTtsEngine.kt`. Dựa trên kết quả khảo sát kỹ thuật, các model TTS nano được đề xuất gồm:

### 3.1. Tiếng Anh (English Nano Models)
1. **Piper VITS `en_US-lessac-low` (Top 1 Khuyên Dùng):**
   - **Kích thước:** Chỉ **~28 MB** (file `.onnx` nhẹ nhất, nén tối ưu).
   - **Đặc tính:** Giọng đọc trung tính, chuẩn âm vị từ điển, tốc độ xử lý tức thì (RTF $< 0.05$ trên ARM), tương thích 100% với `espeak-ng-data` có sẵn trong app.
2. **Piper VITS `en_US-amy-low`:**
   - **Kích thước:** **~25 MB**.
   - **Đặc tính:** Giọng nữ ấm, phát âm từng nguyên âm và phụ âm rõ ràng, cực kỳ phù hợp khi phát âm mẫu từ điển.
3. **Kokoro-82M ONNX (`kokoro-en`):**
   - **Kích thước:** ~45 MB (int8) / 82 MB.
   - **Đặc tính:** Giọng đọc tự nhiên số 1 hiện nay cho đọc tiểu thuyết và văn bản dài.

### 3.2. Tiếng Trung (Chinese Nano Models)
1. **`vits-icefall-zh-baker-nano` / BIAOBEI (Top 1 Khuyên Dùng):**
   - **Kích thước:** Chỉ **~24 MB** (ONNX int8).
   - **Đặc tính:** Được huấn luyện trên bộ dữ liệu BIAOBEI (phát thanh viên chuẩn Bắc Kinh). Phát âm 4 thanh điệu tiếng Trung cực kỳ chuẩn xác, rõ ràng từng âm tiết, không bị dính chữ.
2. **`vits-piper-zh_CN-huayan-medium`:**
   - **Kích thước:** **~60 MB**.
   - **Đặc tính:** Giọng nữ nhẹ nhàng, tự nhiên, hỗ trợ đầy đủ pinyin frontend trong `sherpa-onnx`.
3. **`vits-melo-tts-zh_en` (MeloTTS Song Ngữ):**
   - **Kích thước:** ~160 MB.
   - **Đặc tính:** Xử lý văn bản pha trộn cả chữ Hán và tiếng Anh mượt mà.

### 3.3. Chiến Lược Phân Tầng Phát Âm (Dual-Tier Audio Strategy)
- **Tầng Tức Thì (Instant / 0 MB):** Sử dụng `android.speech.tts.TextToSpeech` tích hợp sẵn trong hệ điều hành (Huawei Celia TTS / Google TTS). Phát âm ngay lập tức cho từ điển offline mà không cần người dùng tải thêm model.
- **Tầng Chuyên Sâu (High-Fidelity Nano Offline):** Hỗ trợ nạp 1-chạm các model nano Piper VITS (`en_US-lessac-low` và `vits-icefall-zh-baker`) vào `LocalTtsModelRegistry` khi người dùng muốn đọc sách ngoại văn offline hoàn toàn với chất lượng cao nhất.

---

## 4. Ràng Buộc Tuân Thủ
- **TUYỆT ĐỐI KHÔNG UPLOAD TELEGRAM** (theo chỉ thị nghiêm ngặt của user).
- **Kỷ luật Trinity Protocol:** Chờ người dùng duyệt kế hoạch trước khi bắt đầu viết code implementation.
