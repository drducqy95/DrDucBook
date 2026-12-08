# KẾ HOẠCH TRIỂN KHAI MILESTONE P143 (CẬP NHẬT): CHUẨN HÓA MUSE.AI WEB TRỰC TIẾP, KHẮC PHỤC DEEPSEEK WEB & HOÀN THIỆN DỊCH MANGA

## 1. TỔNG QUAN & XÁC NHẬN NGUYÊN NHÂN GỐC RỄ (ROOT CAUSE ANALYSIS)

Sau khi kiểm tra trực tiếp cơ sở dữ liệu WebView (`app_hws_webview/Default/Cookies`) và bộ nhớ cache từ thiết bị Huawei (`HBN-LX9`):

---

### 1.1. Xác nhận thực tế về Muse.AI Web (Theo phản hồi của Người dùng)
- **Kiểm tra thực tế từ Database Cookies trên điện thoại Huawei:**
  - Hoàn toàn chính xác như bạn đã phản ánh: Trong cơ sở dữ liệu SQLite WebView trên thiết bị Huawei, bạn **đã đăng nhập thành công vào `https://muse.ai` tại Việt Nam mà không cần bật VPN**.
  - Toàn bộ các cookie phiên hợp lệ đã được lưu trữ cho domain `.muse.ai`:
    * `hatch_sess` (độ dài 629 ký tự)
    * `hatch_vml` (độ dài 2632 ký tự)
    * `hatch_gw` (độ dài 2563 ký tự)
    * `datr`, `hatch_native_auth_device`, `__Host-hatch_one_tap`...
- **Nguyên nhân tại sao app vẫn báo lỗi 401 "Meta Token/Cookie hết hạn":**
  - Trong `MuseAiSessionManager.kt:99-100` tồn tại đoạn mã xử lý sai lệch:
    ```kotlin
    val root = if (baseUrl.isNotBlank() && !baseUrl.contains("muse.ai")) baseUrl.trimEnd('/') else "https://hatch-api.meta.ai"
    val discoveryUrl = "$root/hatch/fetch_vms?notary_token=true"
    ```
  - Khi `baseUrl` là `https://muse.ai`, điều kiện `!baseUrl.contains("muse.ai")` trả về **False**, khiến ứng dụng bị ép buộc nhảy vào nhánh `else`: `"https://hatch-api.meta.ai"`!
  - Ứng dụng đã mang cookie được cấp bởi `muse.ai` gửi sang máy chủ của `meta.ai` (`https://hatch-api.meta.ai`). Vì cookie khác domain và `hatch-api.meta.ai` áp dụng geoblock US/CA, máy chủ Meta AI từ chối và trả về lỗi **HTTP 401 Authentication Error**.
- **Giải pháp chính xác theo yêu cầu người dùng:**
  - **Giữ nguyên 100% domain `https://muse.ai`** làm Base URL và Login URL, **KHÔNG chuyển sang `meta.ai`** hay gọi vào `hatch-api.meta.ai`.
  - Sửa `root` trong `MuseAiSessionManager` và `MuseAiWebHandler` luôn gọi trực tiếp tới `https://muse.ai`:
    * Endpoint Discovery: `https://muse.ai/hatch/fetch_vms?notary_token=true` (đã kiểm tra thực tế: endpoint này tồn tại trên `muse.ai` và nhận diện cookie `muse.ai`).
    * Endpoint Chat/Completion: Gọi trực tiếp tới `https://muse.ai/v1/chat/completions` hoặc WebSocket VM do `muse.ai` cấp.
    * Gửi kèm đầy đủ header: `Origin: https://muse.ai`, `Referer: https://muse.ai/`, `Cookie: ...`.
  - Loại bỏ hoàn toàn thông báo nhầm lẫn về "Meta Aura / VPN US/CA".

---

### 1.2. Khắc phục DeepSeek Web (Mã lỗi 40003: Invalid Token)
- Nâng cấp `WebLoginSheet.kt` và `DeepSeekWebHandler.kt`: Bóc tách chính xác `value` từ `localStorage.getItem('userToken')` và cookie `ds_user_token`.
- Bổ sung Pre-flight Validation ping tới `https://chat.deepseek.com/api/v0/users/current` ngay khi đóng WebView để đảm bảo token hoạt động trước khi lưu.

---

### 1.3. Khắc phục Lỗi Bóng Thoại Manga (Ảnh 1, 2, 4)
- **Sửa lỗi gộp cụm quá đà (`MangaReadingOrder.groupIntoBubbles`):** Siết chặt điều kiện khoảng cách dọc (`verticalGap`) và kiểm tra tỉ lệ khung hình để không gộp các đoạn thoại xa nhau thành một bounding box khổng lồ đè lên mặt nhân vật.
- **Sửa lỗi nền bóng thoại xám đen (`estimateBubbleStyle`):** Chỉ lấy mẫu màu tại các góc ngoài mép của bóng thoại, mặc định là nền trắng comic (`#FFFFFF`) bo góc tinh tế với viền mảnh và chữ đen đậm (`#111111`) như ở Ảnh 4.
- **Khử trùng lặp từ OCR:** Lọc bỏ lặp từ giữa các dòng OCR kế cận (`精英弟子精英弟子`).

---

### 1.4. Phòng Vệ HTTP 400 Gemini Web & Gemini API (Ảnh 6, 7)
- Chuyển đổi mảng JSON cookies thành Cookie Header hợp lệ RFC 6265 qua `CookieJsonParser`.
- Pre-flight check API Key Google AI Studio, chuẩn hóa model mapping sang `gemini-2.0-flash` / `gemini-1.5-flash`.

---

### 1.5. Hoàn thiện UI & Tối giản STT (Ảnh 3, 4, 5)
- Dịch động `Các chương: ...` trong `BookInfoScreen` và tiêu đề Manga Reader.
- Đổi label `Model AI (Offline)` và loại bỏ dòng mô tả phụ trong STT Dialog.
- Cho phép chọn model AI Cloud cho cả STT và Dịch truyện tranh per-book.
- Nạp file JSON cookies cho toàn bộ 4 AI Web.

---

## 2. KẾ HOẠCH TRIỂN KHAI THEO PHASES (ROADMAP)

| Phase | Nhiệm vụ chính | Phạm vi tệp tin |
|-------|----------------|-----------------|
| **Phase 01** | **Khắc phục triệt để Muse.AI Web Trực Tiếp & DeepSeek Web**<br>- Sửa `MuseAiSessionManager` & `MuseAiWebHandler` gọi thẳng `https://muse.ai`, xóa bỏ ép buộc `hatch-api.meta.ai`.<br>- Bóc tách cookie `muse.ai` (`hatch_sess`, `hatch_vml`, `hatch_gw`), giữ Origin `muse.ai`.<br>- Nâng cấp bóc tách token DeepSeek và pre-validation ping. | `MuseAiSessionManager.kt`<br>`MuseAiWebHandler.kt`<br>`DeepSeekWebHandler.kt`<br>`WebLoginSheet.kt`<br>`AiRouterViewModel.kt` |
| **Phase 02** | **Nâng cấp thuật toán Bóc tách Bounding Box & Hiển thị Bóng thoại Manga**<br>- Siết chặt phân cụm `groupIntoBubbles` chống gộp sai và đè mặt nhân vật.<br>- Chuẩn hóa màu nền bóng thoại sang trắng comic thẩm mỹ (`estimateBubbleStyle`).<br>- Khử trùng lặp OCR text lines. | `MangaTranslationModels.kt`<br>`MangaTranslationOverlayController.kt`<br>`MangaTranslationOverlay.kt` |
| **Phase 03** | **Cấu hình Dịch Manga Per-Book & Chọn Model AI Cloud**<br>- Lưu cấu hình riêng cho từng truyện (`MangaBookTranslationConfig`).<br>- Sheet chọn Provider, Ngôn ngữ, Gói OCR, Model AI Cloud theo từng truyện. | `MangaBookTranslationConfig.kt`<br>`MangaTranslationOptionsSheet.kt`<br>`ReadMangaActivity.kt`<br>`MangaTranslationOverlayController.kt` |
| **Phase 04** | **Phòng vệ Model AI, Xử lý lỗi HTTP 400 & Nạp File JSON Cookies Toàn Diện**<br>- Chuẩn hóa danh mục model Gemini, pre-flight check API key.<br>- Nâng cấp `CookieJsonParser` hỗ trợ nạp file JSON cookies cho toàn bộ 4 AI Web. | `GeminiHandler.kt`<br>`GeminiWebHandler.kt`<br>`CookieJsonParser.kt`<br>`AiRouterScreen.kt`<br>`AiProviderConfigSheet.kt` |
| **Phase 05** | **Hoàn thiện Dịch động UI Manga & Tối giản Giao diện STT**<br>- Dịch động `Các chương: ...` trong `BookInfoScreen` và tiêu đề Manga Reader.<br>- Đổi label `Model AI (Offline)` và bỏ mô tả nhỏ trong STT Dialog. | `BookInfoViewModel.kt`<br>`MangaMenu.kt`<br>`ReadMangaActivity.kt`<br>`SubtitleModels.kt`<br>`MediaPlayerScreen.kt` |
| **Phase 06** | **Biên dịch, Đóng gói APK & Kiểm thử thực tế trên Huawei & Emulator**<br>- Chạy unit test và build APK arm64-v8a.<br>- Cài đặt và nghiệm thu trực tiếp trên điện thoại Huawei `2FK0224429001286`. | Toàn bộ dự án |

---

## 3. TIÊU CHÍ NGHIỆM THU (TEST & ACCEPTANCE CRITERIA)

1. **Muse.AI Web:**
   - Ứng dụng gửi request trực tiếp tới `https://muse.ai` (không gọi `hatch-api.meta.ai`).
   - Sử dụng đúng bộ cookie `hatch_sess`, `hatch_vml`, `hatch_gw` đã đăng nhập trên `muse.ai` của Huawei.
   - Thử nghiệm dịch chương/câu thoại với Muse.AI thành công 100% mà không cần VPN.
2. **DeepSeek Web:**
   - Đăng nhập và xác thực token thành công, vượt qua pre-validation ping.
   - Dịch thử nghiệm thành công không bị mã lỗi 40003.
3. **Manga Translation Display:**
   - Khung thoại không còn bị đen mờ, không đè mặt nhân vật, hiển thị bóng thoại trắng sáng, chữ sắc nét.
4. **Build & Deploy:**
   - Compile pass, cài đặt APK arm64-v8a lên điện thoại Huawei thành công.
