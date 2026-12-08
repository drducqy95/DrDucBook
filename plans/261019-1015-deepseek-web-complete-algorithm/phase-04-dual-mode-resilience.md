# Phase 04: Hoàn Thiện Cơ Chế Dual-Mode & Khả Năng Tự Phục Hồi

Status: ⬜ Pending
Dependencies: Phase 03

## Objective
Hoàn thiện kiến trúc Dual-Mode cho DeepSeek, cho phép người dùng sử dụng cả tài khoản Web Native (đăng nhập WebView lấy token/cookie + giải PoW) VÀ Official API Key (`sk-...` qua `api.deepseek.com`), tự động điều hướng đúng pipeline mà không cần cấu hình thủ công phức tạp.

## Requirements

### Functional
- [ ] **Dual-Mode Smart Routing**:
  - Nếu credential bắt đầu bằng `sk-`:
    - Tự động dùng endpoint `https://api.deepseek.com/chat/completions`.
    - Không cần tạo session (`chat_session_id`) và không cần giải PoW challenge.
    - Dùng định dạng payload chuẩn OpenAI: `{"model":"deepseek-chat","messages":[...],"stream":true}`.
  - Nếu credential là Web Token (JWT hoặc token 32/64 ký tự từ `chat.deepseek.com`):
    - Tự động dùng endpoint `https://chat.deepseek.com/api/v0/chat/completion`.
    - Tự động tạo và duy trì `chat_session_id`.
    - Tự động giải và đính kèm `x-ds-pow-response`.
    - Dùng định dạng web payload: `{"chat_session_id": "...", "prompt": "...", "thinking_enabled": true/false}`.
- [ ] **Tự phục hồi phiên (Self-Healing Session & Token)**:
  - Khi token hết hạn (mã HTTP 401 hoặc mã JSON 40003/40002):
    - Đưa ra cảnh báo đăng nhập lại rõ ràng bằng tiếng Việt.
    - Đánh dấu tài khoản cooldown trong `AiAccountPoolManager` để tự động chuyển sang tài khoản dự phòng nếu có.
  - Khi session bị hủy hoặc không tồn tại (mã HTTP 400 / 422 `chat_session_id` invalid):
    - Tự động xóa cache session cũ và tạo session mới trong suốt không gián đoạn người dùng.

## Implementation Steps
1. [ ] Rà soát logic `DeepSeekWebHandler.kt` để đảm bảo 2 nhánh `isWebEndpoint` và `isApiEndpoint` hoàn toàn độc lập, sạch sẽ và không gây ảnh hưởng chéo.
2. [ ] Kiểm tra khả năng tương thích của `AiAccountPoolManager` với nhiều tài khoản DeepSeek Web.
3. [ ] Đảm bảo cả hai mô hình `deepseek-chat` (V3) và `deepseek-reasoner` (R1) đều hoạt động trơn tru trong cả 2 chế độ.

## Files to Create/Modify
- `app/src/main/java/io/legado/app/data/repository/ai/DeepSeekWebHandler.kt`
- `app/src/main/java/io/legado/app/data/repository/ai/AiAccountPoolManager.kt` (nếu cần)

## Test Criteria
- [ ] Kiểm thử chuyển đổi luân phiên giữa 1 tài khoản `sk-...` và 1 tài khoản Web token: Cả 2 đều sinh phản hồi thành công.
- [ ] Kiểm tra luồng Dịch truyện (`AiTranslationEngine`): Các đoạn văn bản dài được dịch ổn định, không bị ngắt quãng giữa chừng.

---
Next Phase: [phase-05-testing-build-verification.md](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/plans/261019-1015-deepseek-web-complete-algorithm/phase-05-testing-build-verification.md)
