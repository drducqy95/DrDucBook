# Phase 01: Minh Bạch Hóa Chi Tiết Lỗi Kỹ Thuật (Unmask Technical Detail)

Status: ✅ Complete
Dependencies: None

## Objective
Gỡ bỏ hoàn toàn tình trạng nuốt lỗi kỹ thuật trong `AiProviderFailure.kt` và `AiChatViewModel.kt`, đảm bảo mọi thông điệp lỗi HTTP (400, 401, 403, 422, 429, 500) và chuỗi phản hồi từ server được hiển thị rõ ràng lên giao diện để chẩn đoán chính xác.

## Requirements

### Functional
- [x] Trong `AiProviderFailure.kt`, sửa `userMessage` để luôn bổ sung `technicalDetail` khi nó có nội dung, thay vì chỉ hiển thị khi chứa các từ khóa đặc biệt (`👉`, `Vui lòng`, `Access Token`, `SNlM0e`).
- [x] Phân loại chính xác các mã lỗi đặc thù của DeepSeek Web:
  - Mã 40002 / 40003: `AUTHENTICATION` (Yêu cầu đăng nhập lại / token hết hạn).
  - Mã liên quan đến PoW challenge / thiếu `x-ds-pow-response`: phân loại rõ ràng thành `PROTOCOL` hoặc `AUTHENTICATION` kèm thông báo tiếng Việt.
- [x] Chuẩn hóa thông báo lỗi trong `AiChatViewModel.kt`: Không bọc cụm `Stream interrupted:` làm che khuất nội dung lỗi gốc khi đã có lỗi phân loại từ `AiProviderFailure`.

### Non-Functional
- [ ] Bảo mật: Luôn gọi `redactSecrets()` trước khi hiển thị `technicalDetail` để không làm lộ token hay API key.

## Implementation Steps
1. [ ] Sửa `AiProviderFailure.kt` tại nhánh render `userMessage`:
   - Nếu `technicalDetail.isNotBlank()`, hiển thị `append(".\n").append(technicalDetail)`.
   - Kết hợp `kind.vietnameseAction` ở cuối câu một cách tự nhiên.
2. [ ] Bổ sung các từ khóa nhận diện lỗi PoW trong `AiProviderFailure.classify()`:
   - Nhận diện `x-ds-pow-response`, `create_pow_challenge`, `DeepSeekHashV1`, `pow required`.
3. [ ] Cập nhật `AiChatViewModel.kt` để định dạng lỗi thân thiện, bảo toàn nguyên vẹn nguyên nhân kỹ thuật.

## Files to Create/Modify
- `app/src/main/java/io/legado/app/domain/model/AiProviderFailure.kt` - Gỡ bỏ điều kiện che giấu technicalDetail.
- `app/src/main/java/io/legado/app/ui/ai/chat/AiChatViewModel.kt` - Chuẩn hóa hiển thị thông báo lỗi stream.

## Test Criteria
- [ ] Khi một ngoại lệ bất kỳ (ví dụ `DeepSeek HTTP 400: PoW required`) được ném ra, UI chatbot và bảng dịch hiển thị chính xác chi tiết lỗi thay vì câu thông báo chung chung.
- [ ] Token và secret vẫn được làm mờ (redacted) an toàn, không rò rỉ trên UI.

---
Next Phase: [phase-02-pow-challenge-solver.md](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/plans/261019-1015-deepseek-web-complete-algorithm/phase-02-pow-challenge-solver.md)
