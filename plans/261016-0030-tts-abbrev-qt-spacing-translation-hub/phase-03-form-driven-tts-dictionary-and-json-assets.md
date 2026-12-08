# Phase 03: Hệ Thống Từ Điển Phát Âm & Lọc Rác TTS Hướng Form & Gói JSON Ngoại Vi

Status: ⬜ Pending  
Dependencies: Phase 02  
Estimated Time: 1 session  

---

## 1. Mục Tiêu & Bối Cảnh Yêu Cầu

Trong phiên làm việc trước, ứng dụng đã có màn hình *Từ điển phát âm & Lọc rác* (`TtsWordReplaceScreen.kt`, `TtsWordProcessor.kt`). Tuy nhiên, hệ thống này còn 3 hạn chế lớn:
1. **Phụ thuộc vào Regex thô:** Người dùng thông thường muốn thêm từ viết tắt (`TP.HCM` $\rightarrow$ `Thành phố Hồ Chí Minh`) hoặc từ viết tắt tiếng Anh (`API` $\rightarrow$ `Ây _ Pi _ Ai`) phải tự viết biểu thức chính quy phức tạp (`(?i)\bTP\.HCM\b`).
2. **Quy tắc mặc định bị hardcode trong mã nguồn:** Khi muốn cập nhật hoặc mở rộng danh sách từ viết tắt / đơn vị đo lường, lập trình viên phải sửa code Kotlin thay vì cấu hình bằng file ngoại vi.
3. **Thiếu cơ chế đánh vần Initialism có đệm ngắt nhịp `_` cho Piper ONNX:** Các từ viết tắt kỹ thuật như `API`, `UI`, `PDF`, `SQL` nếu đọc liền mạch sẽ bị nuốt âm hoặc méo tiếng; cần tự động chèn token ngắt nhịp `_` (pause ~50ms) giữa các âm tiết.
4. **Chưa có tính năng Nhập/Xuất (Import/Export JSON):** Người dùng không thể sao lưu, chia sẻ từ điển cho nhau hoặc nạp các bộ lọc truyện từ cộng đồng.

---

## 2. Thiết Kế Kiến Trúc & Chi Tiết Kỹ Thuật

### 2.1. Form Wizard Thông Minh 5 Nhóm Mẫu Quy Tắc (Template Selector)
Trong hộp thoại thêm/sửa quy tắc (`RuleEditDialog`), bổ sung một tab hoặc menu chọn **"Loại quy tắc (Template Type)"**:

```text
┌─────────────────────────────────────────────────────────────────┐
│ [MẪU QUY TẮC]                                                   │
│ (•) Viết tắt tiếng Việt  ( ) Viết tắt TA (Đánh vần - Initialism)│
│ ( ) Viết tắt TA (Đọc từ) ( ) Đơn vị đo lường ( ) Lọc rác / Link │
│ ( ) Nâng cao (Tự do Regex)                                      │
└─────────────────────────────────────────────────────────────────┘
```

#### Chi tiết cơ chế tự sinh (Auto-generation) của từng mẫu:

1. **Mẫu 1: Từ viết tắt tiếng Việt / Hành chính / Xưng hô:**
   - **Input Form:**
     * `Từ viết tắt`: `TP.HCM` (hoặc `ĐH`, `UBND`, `CNTT`, `BHYT`, `PGS.TS`).
     * `Nghĩa mở rộng`: `Thành phố Hồ Chí Minh`.
     * `Phân biệt hoa thường`: Checkbox (mặc định: Không).
   - **Tự sinh:**
     * `Pattern`: `(?i)\bTP\.HCM\b` (tự động escape dấu chấm và bọc `\b`).
     * `Replacement`: `Thành phố Hồ Chí Minh`.
     * `Group`: `"Viết tắt tiếng Việt"`.

2. **Mẫu 2: Từ viết tắt tiếng Anh đánh vần (Initialism - Đọc rời từng chữ):**
   - **Input Form:**
     * `Từ viết tắt`: `API` (hoặc `UI`, `UX`, `PDF`, `SQL`, `SDK`, `CPU`, `RAM`).
     * Nút bấm: `[ 🪄 Gợi ý âm đọc chuẩn Piper ]`.
   - **Bảng Ánh xạ Ký tự sang Âm đọc Bồi có Nhịp Ngắt `_`:**
     * `A` $\rightarrow$ `Ây`, `B` $\rightarrow$ `Bi`, `C` $\rightarrow$ `Si`, `D` $\rightarrow$ `Đi`, `E` $\rightarrow$ `I`, `F` $\rightarrow$ `Ép`, `G` $\rightarrow$ `Di`, `H` $\rightarrow$ `Éch`, `I` $\rightarrow$ `Ai`, `J` $\rightarrow$ `Dê`, `K` $\rightarrow$ `Cây`, `L` $\rightarrow$ `E-lờ`, `M` $\rightarrow$ `Em`, `N` $\rightarrow$ `En`, `O` $\rightarrow$ `Ô`, `P` $\rightarrow$ `Pi`, `Q` $\rightarrow$ `Quy`, `R` $\rightarrow$ `A`, `S` $\rightarrow$ `És`, `T` $\rightarrow$ `Ti`, `U` $\rightarrow$ `U`, `V` $\rightarrow$ `Vi`, `W` $\rightarrow$ `Đắp-liu`, `X` $\rightarrow$ `Ích`, `Y` $\rightarrow$ `Oai`, `Z` $\rightarrow$ `Zét`.
   - **Tự sinh:**
     * Khi người dùng gõ `API` và bấm Gợi ý: Hệ thống tự điền `Ây _ Pi _ Ai` (với token `_` làm đệm ngắt nhịp vi mô để Piper đọc rành rọt từng chữ!).
     * `Pattern`: `\bAPI\b` (bắt buộc viết hoa) hoặc `(?i)\bAPI\b`.
     * `Replacement`: `Ây _ Pi _ Ai`.
     * `Group`: `"Viết tắt tiếng Anh"`.

3. **Mẫu 3: Từ viết tắt tiếng Anh đọc liền (Acronyms):**
   - **Input Form:**
     * `Từ viết tắt`: `AI`, `NASA`, `HTTP`, `COVID`.
     * `Cách đọc liền`: `ây ai`, `na-sa`, `hít-ti-pê`, `cô-vít`.
   - **Tự sinh:** `Pattern`: `(?i)\bAI\b` $\rightarrow$ `Replacement`: `ây ai`.

4. **Mẫu 4: Đơn vị đo lường (Measurement Units):**
   - **Input Form:**
     * `Ký hiệu đơn vị`: `km`, `kg`, `MB`, `GB`, `m²`, `°C`, `fps`.
     * `Cách đọc đầy đủ`: `ki-lô-mét`, `ki-lô-gam`, `mê-ga-byte`, `ghi-ga-byte`, `mét vuông`, `độ C`, `khung hình trên giây`.
   - **Tự sinh:**
     * `Pattern`: `(?i)(\d+(?:[.,]\d+)?)\s*km\b`
     * `Replacement`: `$1 ki-lô-mét` (bảo toàn số đứng trước qua group `$1`).
     * `Group`: `"Đơn vị đo lường"`.

5. **Mẫu 5: Lọc rác Web / Watermark:**
   - **Input Form:**
     * `Cụm từ rác hoặc URL`: `truyenfull.vn`, `Đọc tại truyen.xyz`, `===...===`.
     * `Hành vi`: Radio: `(•) Xóa cụm từ này` | `( ) Xóa toàn bộ dòng chứa cụm từ`.
   - **Tự sinh:**
     * Nếu xóa cụm: `(?i)truyenfull\.vn` $\rightarrow$ `""`.
     * Nếu xóa cả dòng: `(?i)^.*truyenfull\.vn.*$\R?` $\rightarrow$ `""`.
     * `Group`: `"Lọc rác web"`.

---

### 2.2. Tách Dữ Liệu Ra Gói JSON Ngoại Vi (`default_tts_rules.json`)
* Tạo file tài nguyên: `app/src/main/assets/tts/default_tts_rules.json`.
* **Cấu trúc JSON chuẩn:**
  ```json
  {
    "schemaVersion": 1,
    "lastUpdated": "2026-10-16",
    "rules": [
      {
        "ruleName": "TP.HCM",
        "group": "Viết tắt tiếng Việt",
        "pattern": "(?i)\\bTP\\.HCM\\b",
        "replacement": "Thành phố Hồ Chí Minh",
        "isRegex": true,
        "isEnabled": true,
        "scope": null
      },
      {
        "ruleName": "API (Initialism)",
        "group": "Viết tắt tiếng Anh",
        "pattern": "(?i)\\bAPI\\b",
        "replacement": "Ây _ Pi _ Ai",
        "isRegex": true,
        "isEnabled": true,
        "scope": null
      },
      {
        "ruleName": "Khoảng cách km",
        "group": "Đơn vị đo lường",
        "pattern": "(?i)(\\d+(?:[.,]\\d+)?)\\s*km\\b",
        "replacement": "$1 ki-lô-mét",
        "isRegex": true,
        "isEnabled": true,
        "scope": null
      }
    ]
  }
  ```
* **Cơ chế nạp & Khôi phục:**
  - `TtsWordReplaceRepository.kt`: Đọc file JSON từ assets qua Kotlin Serialization / Gson.
  - Khi người dùng bấm *"Khôi phục mặc định"*: Tải lại toàn bộ quy tắc từ file này mà không cần hardcode bất kỳ chuỗi nào trong mã nguồn.

---

### 2.3. Tính Năng Nhập / Xuất File JSON (SAF)
* Thêm hai nút hành động trên TopAppBar của `TtsWordReplaceScreen.kt`:
  1. **Nút Xuất (Export JSON):** Mở Storage Access Framework (`ActivityResultContracts.CreateDocument("application/json")`), tuần tự hóa toàn bộ quy tắc hiện có thành file `tts_rules_backup.json`.
  2. **Nút Nhập (Import JSON):** Mở SAF (`ActivityResultContracts.OpenDocument()`), đọc file JSON:
     - Hiển thị hộp thoại xác nhận: `(•) Gộp thêm vào danh sách hiện tại` | `( ) Ghi đè toàn bộ`.
     - Validate cú pháp regex trước khi nạp để đảm bảo an toàn tuyệt đối, không crash ứng dụng.

---

### 2.4. Khung Thử Nghiệm Trực Tiếp (Live Test Preview Playground)
* Bên dưới màn hình danh sách quy tắc:
  - Ô nhập mẫu văn bản (`previewSampleText`): Người dùng có thể gõ thử: *"Hôm nay tại TP.HCM, kỹ sư dùng API tải 500MB dữ liệu..."*.
  - Kết quả hiển thị tức thì (`previewResultText`): *"Hôm nay tại Thành phố Hồ Chí Minh, kỹ sư dùng Ây _ Pi _ Ai tải 500 mê-ga-byte dữ liệu..."*.
  - Kiểm tra xem token ngắt nhịp `_` có được áp dụng chuẩn xác hay không.

---

## 3. Danh Sách Files Cần Sửa Đổi & Tạo Mới

- `app/src/main/assets/tts/default_tts_rules.json` (File dữ liệu quy tắc mẫu chuẩn)
- `app/src/main/java/io/legado/app/ui/config/tts/replace/TtsWordReplaceScreen.kt` (Bổ sung Form Wizard UI, Tab chọn mẫu, nút Import/Export)
- `app/src/main/java/io/legado/app/ui/config/tts/replace/TtsWordReplaceContract.kt` (Bổ sung RuleType, Import/Export Intent/Effect)
- `app/src/main/java/io/legado/app/ui/config/tts/replace/TtsWordReplaceViewModel.kt` (Xử lý logic tự sinh regex & import/export)
- `app/src/main/java/io/legado/app/help/text/TtsWordProcessor.kt` (Tối ưu biên dịch và map nhịp ngắt `_`)
- `app/src/main/java/io/legado/app/data/repository/TtsWordReplaceRepository.kt` (Hỗ trợ nạp từ assets và JSON stream)

---

## 4. Tiêu Chí Nghiệm Thu
- [ ] Chọn mẫu "Từ viết tắt tiếng Việt": Nhập `TP.HCM` và `Thành phố Hồ Chí Minh` tự động tạo regex hợp lệ.
- [ ] Chọn mẫu "Initialism": Nhập `API` bấm "Gợi ý" tự sinh `Ây _ Pi _ Ai` với token `_`.
- [ ] Bấm nút Xuất JSON lưu file thành công qua SAF; Bấm Nhập JSON nạp lại toàn bộ quy tắc mượt mà.
- [ ] Ô Live Test Preview phản ánh ngay lập tức kết quả chuyển đổi văn bản.
- [ ] Đọc TTS trong sách: Reader highlight giữ nguyên vị trí từ gốc `API` khi âm thanh đọc `"Ây - Pi - Ai"`.
