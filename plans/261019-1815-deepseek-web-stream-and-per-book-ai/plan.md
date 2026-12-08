# Kế Hoạch P93: Khắc Phục Triệt Để Thuật Toán Cắt Stream DeepSeek Web, Tự Hàn Gắn JSON Pipeline, Cấu Hình Model/Combo AI Riêng Từng Truyện, Nâng Cấp Qwen AI Web (Qwen2API) & Hoàn Thiện Muse Web (Meta Aura Hatch)

Created: 2026-10-19T18:15:00+07:00
Updated: 2026-10-19T18:48:00+07:00
Status: 🟡 Planning Complete (Awaiting User Approval)
Milestone: P93

---

## 1. Bối Cảnh & Phân Tích Nguyên Nhân Gốc Rễ (Root Cause Analysis)

### A. DeepSeek Web: Lỗi mất ký tự đầu tiên ("Ch", "M", "Tr", "{\"") & dính FINISHED đuôi
1. **Mất ký tự đầu:**
   - Khi phát sinh đoạn phản hồi mới (fragment), `chat.deepseek.com` gửi frame đầu tiên:
     `{"p": "response/fragments", "o": "APPEND", "v": [{"type": "RESPONSE", "content": "Ch"}]}`.
   - Trường `v` ở frame này là một **JsonArray**. Trong `DeepSeekWebHandler.kt`, code cũ gọi `root.optObj("v")` và `root.get("v").stringOrNull()`. Cả hai đều trả về `null` $\to$ **bỏ rơi và nuốt mất token đầu tiên**.
2. **Dính FINISHED & session/title ở đuôi:**
   - DeepSeek gửi frame kết thúc: `{"v": "FINISHED", "p": "response/status"}` và event cập nhật tiêu đề: `{"p": "session/title", "v": "Tiêu đề"}`. Code cũ không chặn trường `p` và không lọc event `title`, khiến chuỗi `"FINISHED<Tiêu đề>"` bị phát thẳng vào đuôi câu trả lời.
3. **Lỗi `DeepSeek không trả về chat_session_id`:**
   - Máy chủ trả về: `{"code":0,"data":{"biz_data":{"chat_session":{"id":"uuid",...}}}}`. Code cũ chỉ kiểm tra `bizData?.get("id")` (bị null vì `id` nằm trong đối tượng con `chat_session`).

### B. Pipeline Dịch Thuật: Lỗi `refined_segments must be an array`
- Khi raw output của AI bị mất dấu `{` hoặc `{"` ở đầu (ví dụ do mất token đầu nên bắt đầu bằng `"refined_segments": [ ...`), `JsonParser.parseString` bị vỡ.
- Hàm `balancedJsonObjects` trong `AiTranslationRefinePipeline.kt` tìm thấy block `{...}` cân bằng đầu tiên chính là segment con số 1 (`{"id": 1, ...}`).
- Hàm lưu `firstObject = parsed` và trả về `firstObject` khi kết thúc vòng lặp dù nó không có `refined_segments`, dẫn tới `IllegalArgumentException("refined_segments must be an array")`.

### C. Nâng Cấp Qwen AI Web theo chuẩn `Rfym21/Qwen2API`:
- Code `QwenWebHandler.kt` hiện tại đang trỏ vào cổng cũ `https://tongyi.aliyun.com/backend/api/v1/chat/conversation`.
- Qua phân tích trực tiếp repo `Rfym21/Qwen2API`:
  1. Nền tảng hiện đại là `https://chat.qwen.ai` (FE version `0.3.19`).
  2. Bắt buộc header: `Version: 0.3.19`, `source: web`, `Authorization: Bearer <token>`, `cookie: token=<token>`, `referer: https://chat.qwen.ai/c/<chat_id>`. (Thiếu `Version: 0.3.19` sẽ bị 400 Bad Request!).
  3. Quy trình 2 bước chuẩn:
     - Tạo chat session: POST `https://chat.qwen.ai/api/v2/chats/new` $\to$ lấy `data.data.id` (`chat_id`).
     - Gửi completion: POST `https://chat.qwen.ai/api/v2/chat/completions?chat_id=<chat_id>` với `stream: true`.
  4. Lọc bỏ các chunk SSE có `choices[0].delta.role == "function"` (do Qwen tự tiêm kết quả tìm kiếm web vào stream, nếu không lọc sẽ làm bẩn văn bản dịch).
  5. Hỗ trợ trường `reasoning_content` (thinking mode) bên cạnh `content`.

### D. Nghiên Cứu & Hoàn Thiện Muse Web từ APK `com.facebook.aura`:
- Phân tích dịch ngược toàn bộ các file DEX của `tools/muse-from-meta-12-0-0-14-169.apk`:
  1. **Danh tính thực sự:** Đây là ứng dụng **Muse** của Meta (Tên gói `com.facebook.aura`, tên mã nội bộ **Hatch** / **Lobster**). Code cũ trong `MuseAiWebHandler` giả định nhầm là dịch vụ video `muse.ai`.
  2. **Kiến trúc giao tiếp của Meta Muse:**
     - **Discovery & Management API:** Gọi HTTP GET `https://hatch-api.meta.ai/hatch/fetch_vms?notary_token=true` (hoặc `https://api.muse.ai/hatch/fetch_vms`) với header `Authorization: Bearer <token>`, `X-API-Version: 1.0.0`.
     - Phản hồi trả về danh sách máy ảo: `vm_list: [ { vm_id, vm_ws_url, vm_name, vm_auth_token, vm_state, ... } ]`.
     - **Gateway WebSocket Stream:** Kết nối WebSocket trực tiếp tới `vm_ws_url` với query parameters:
       `?auth_token=<vm_auth_token>&app_id=4331325740476680&app_version=12.0.0.14.169&vm_id=<vm_id>`.
     - **Gửi tin nhắn (RPC Protocol):**
       - Subscribe: `{"type":"req","id":"<uuid>","method":"chat.subscribe","params":{"capabilities":["delta_stream","status_narration"]}}`.
       - Stream: `{"type":"req","id":"<uuid>","method":"chat.stream","params":{"message":"<prompt>"},"accept_language":"vi-VN"}`.
     - **Nhận luồng phản hồi:**
       - Frame `delta.text_append`: `payload.text` chứa token delta thực tế của AI!
       - Frame `delta.thinking_append`: `payload.text` chứa suy luận thinking.
       - Frame `delta.agent_done` / `message.done`: hoàn thành sinh nội dung.
  3. **Hỗ trợ 2 chế độ trong `MuseAiWebHandler`:**
     - *Chế độ 1 (Direct WebSocket Native):* Kết nối trực tiếp vào Meta Hatch/Lobster Gateway qua WebSocket bằng access token của tài khoản Meta.
     - *Chế độ 2 (Proxy Tunnel):* Tiếp tục hỗ trợ proxy OpenAI-compatible (`/v1/chat/completions`) nếu người dùng dựng reverse proxy trung gian (`muse2api`).

### E. Cấu Hình Model Profile & AI Combo (Route Profile) Riêng Từng Truyện:
- Độc giả có nhu cầu dịch từng truyện bằng các combo khác nhau (ví dụ: truyện tu tiên cần DeepSeek R1/V3, truyện ngôn tình cần Gemini Flash, truyện convert cần Qwen Max).
- Cần lưu cấu hình này trực tiếp vào `Book.ReadConfig` và cho phép chọn nhanh trong sheet tiến trình dịch `TranslationProgressSheet`.

---

## 2. Các Trụ Cột Kỹ Thuật (Architecture & Solutions)

### Trụ Cột 1: Sửa Triệt Để DeepSeek Web Handler (`DeepSeekWebHandler.kt`)
1. **Bắt frame mảng `response/fragments`:**
   - Khi `p == "response/fragments"`, duyệt qua mảng `v`, lấy `content` của fragment `type == "RESPONSE"` (cho content) và `type == "THINK"` (cho reasoning). Bảo tồn 100% token đầu `Ch`, `M`, `{\n  "`.
2. **Lọc metadata đuôi:**
   - Chặn tuyệt đối frame có `p in ["response/status", "session/title", "response/accumulated_token_usage"]` và event `title`.
   - Chặn giá trị `v == "FINISHED"`, `v == "WIP"`.
3. **Trích xuất session id:**
   - Đọc: `bizData?.optObj("chat_session")?.get("id").stringOrNull() ?: bizData?.get("id").stringOrNull()`.

### Trụ Cột 2: Cơ Chế Tự Hàn Gắn JSON (Auto-Heal) Trong Pipeline Dịch
1. **Tự vá dấu ngoặc:** Nếu chuỗi bắt đầu bằng `"refined_segments"` hoặc `refined_segments`, tự động bổ sung `{"` vào đầu và `}` vào đuôi.
2. **Trích xuất mảng trực tiếp:** Nếu tìm thấy `refined_segments: [ ... ]`, parse trực tiếp mảng và bọc thành `JsonObject`.
3. **Gom nhặt object con:** Nếu raw text chứa các object `{ "id": ..., "refined_translation": ... }`, gom toàn bộ lại thành mảng `refined_segments`.
4. **Loại bỏ rác:** Không bao giờ trả về `firstObject` rác không chứa `refined_segments`.

### Trụ Cột 3: Nâng Cấp Qwen AI Web Theo Chuẩn `Rfym21/Qwen2API` (`QwenWebHandler.kt`)
1. **Hỗ trợ Portal Hiện Đại `chat.qwen.ai`:**
   - Headers: `Version: 0.3.19`, `source: web`, `Authorization: Bearer <token>`, `cookie: token=<token>`, `x-request-id: <uuid>`, `origin: https://chat.qwen.ai`.
2. **Quy trình 2 bước:**
   - Tạo session qua `POST https://chat.qwen.ai/api/v2/chats/new`.
   - Gửi yêu cầu qua `POST https://chat.qwen.ai/api/v2/chat/completions?chat_id=<chat_id>`.
3. **Xử lý Stream SSE & Thinking:**
   - Đọc `choices[0].delta.content` (nội dung chính).
   - Đọc `choices[0].delta.reasoning_content` (suy luận thinking).
   - Loại bỏ `role == "function"` (kết quả web search nội bộ của Qwen).
   - Tự động fallback về `tongyi.aliyun.com` nếu người dùng cấu hình URL Tongyi cũ.

### Trụ Cột 4: Hoàn Thiện Muse Web (Meta Aura / Hatch Gateway) (`MuseAiWebHandler.kt` & `MuseAiSessionManager.kt`)
1. **Cấu trúc lại `MuseAiSessionManager`:**
   - Nhận diện credential: Nếu là Meta Bearer token (`EAA...` hoặc token JWT), tự động gọi API `https://hatch-api.meta.ai/hatch/fetch_vms?notary_token=true`.
   - Lưu cache thông tin `vm_id`, `vm_ws_url`, `vm_auth_token`.
2. **WebSocket Client trong `MuseAiWebHandler`:**
   - Nếu kết nối trực tiếp: Sử dụng OkHttp WebSocket kết nối tới `vm_ws_url` kèm query params `auth_token`, `app_id=4331325740476680`, `app_version=12.0.0.14.169`, `vm_id`.
   - Gửi RPC frame `chat.subscribe` và `chat.stream`.
   - Lắng nghe sự kiện `delta.text_append` $\to$ emit `AiStreamEvent.Content(text)`.
   - Lắng nghe `delta.agent_done` $\to$ kết thúc stream sạch sẽ.
3. **Chế độ Proxy tương thích ngược:**
   - Nếu `baseUrl` được cấu hình dạng HTTP (`http://proxy:18610/v1`), tiếp tục hỗ trợ luồng SSE OpenAI-compatible mượt mà.

### Trụ Cột 5: Cấu Hình Model & Combo AI Riêng Cho Từng Cuốn Sách
1. **Lớp Dữ Liệu (`Book.kt`):**
   - Bổ sung 3 trường vào `Book.ReadConfig`:
     - `var translationModelProfileId: String? = null`
     - `var translationRouteProfileId: String? = null`
     - `var translationPresetId: String? = null`
2. **Lớp Điều Phối (`TranslateChapterUseCase.kt`):**
   - Trong `resolveTranslationPreset(book: Book?)`: Ưu tiên áp dụng model/combo riêng của sách nếu có, nếu không thì dùng mặc định toàn hệ thống.
3. **Lớp Giao Diện (`TranslationProgressSheet.kt` + `ReadBookViewModel.kt`):**
   - Bổ sung dropdown cho phép chọn nhanh Model hoặc Combo AI (Route Profile) cho cuốn sách đang đọc kèm mục "Mặc định hệ thống".

---

## 3. Danh Sách Tệp Cần Sửa Đổi / Tạo Mới

1. `app/src/main/java/io/legado/app/data/repository/ai/DeepSeekWebHandler.kt` (Sửa stream parser & session ID)
2. `app/src/main/java/io/legado/app/domain/model/AiTranslationRefinePipeline.kt` (Auto-heal JSON output)
3. `app/src/main/java/io/legado/app/data/repository/ai/QwenWebHandler.kt` (Nâng cấp chuẩn Qwen2API)
4. `app/src/main/java/io/legado/app/data/repository/ai/MuseAiWebHandler.kt` (Nâng cấp chuẩn Meta Aura WebSocket + Proxy)
5. `app/src/main/java/io/legado/app/data/repository/ai/MuseAiSessionManager.kt` (Quản lý VM provisioning & auth token)
6. `app/src/main/java/io/legado/app/data/entities/Book.kt` (Bổ sung config model/combo riêng)
7. `app/src/main/java/io/legado/app/domain/usecase/TranslateChapterUseCase.kt` (Áp dụng model/combo theo sách)
8. `app/src/main/java/io/legado/app/ui/book/read/ReadBookContract.kt` (Thêm state/intent cho model/combo của sách)
9. `app/src/main/java/io/legado/app/ui/book/read/ReadBookViewModel.kt` (Xử lý lưu cấu hình AI của sách)
10. `app/src/main/java/io/legado/app/ui/book/read/sheet/TranslationProgressSheet.kt` (Thêm UI chọn Model/Combo)
11. Unit tests: `DeepSeekWebHandlerTest.kt`, `QwenWebHandlerTest.kt`, `MuseAiWebHandlerTest.kt`, `AiTranslationRefinePipelineTest.kt`.

---

## 4. Kế Hoạch Triển Khai Chi Tiết (Phases)

| Phase | Tên Giai Đoạn | Nhiệm Vụ Trọng Tâm | Trạng Thái |
|---|---|---|---|
| **01** | **Bảo Vệ Stream & Session DeepSeek Web** | Sửa `parseDeepSeekChunk`, stream filtering và `getOrCreateChatSession` | ⬜ Chờ duyệt |
| **02** | **Tự Hàn Gắn JSON Pipeline Dịch Thuật** | Triển khai Auto-heal và trích xuất mảng trực tiếp trong `AiTranslationRefinePipeline.kt` | ⬜ Chờ duyệt |
| **03** | **Nâng Cấp Qwen AI Web Chuẩn Qwen2API** | Triển khai `chat.qwen.ai` v2, `Version: 0.3.19`, `chats/new`, stream SSE & drop `role: function` | ⬜ Chờ duyệt |
| **04** | **Hoàn Thiện Muse Web Chuẩn Meta Aura Hatch** | Triển khai Fetch VMs, kết nối WebSocket Gateway, gửi RPC `chat.stream`, bóc tách `delta.text_append` | ⬜ Chờ duyệt |
| **05** | **Kiến Trúc & Giao Diện Model/Combo Riêng Từng Sách** | Thêm config vào `Book.kt`, điều phối trong `TranslateChapterUseCase.kt`, dropdown trong `TranslationProgressSheet.kt` | ⬜ Chờ duyệt |
| **06** | **Unit Test, Biên Dịch APK Debug & Kiểm Thử Live** | Viết unit tests, biên dịch `assembleAppDebug`, cài đặt lên Huawei Nova 12, xác minh live | ⬜ Chờ duyệt |

---

## 5. Cam Kết & Ràng Buộc
- **TUYỆT ĐỐI CHƯA GỬI LÊN TELEGRAM** (tuân thủ nghiêm ngặt mệnh lệnh của người dùng).
- **Tuân thủ quy trình Trinity Protocol (Phase 1: Planning $\to$ User Approval $\to$ Phase 2: Execution).**
- **Cập nhật đầy đủ `project_progress.json` và `all_global_errors.jsonl`.**
