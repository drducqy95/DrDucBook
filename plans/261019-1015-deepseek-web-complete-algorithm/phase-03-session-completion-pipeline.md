# Phase 03: Tích Hợp PoW Header Vào Pipeline DeepSeekWebHandler

Status: ⬜ Pending
Dependencies: Phase 02

## Objective
Tích hợp quy trình lấy challenge từ server DeepSeek Web, giải challenge bằng `DeepSeekPowSolver`, lưu bộ nhớ cache theo thời gian hết hạn (`expire_at`), và tự động đính kèm header `x-ds-pow-response` vào mọi yêu cầu `/api/v0/chat/completion`.

## Requirements

### Functional
- [ ] Bổ sung hàm `acquirePowResponse(baseUrl: String, token: String, cookie: String?): String`:
  - Gửi `POST $baseUrl/api/v0/chat/create_pow_challenge` kèm body `{"target_path":"/api/v0/chat/completion"}` và headers (`Authorization: Bearer <token>`, `Origin`, `Referer`, `Cookie`).
  - Phân tích JSON trả về từ server:
    ```json
    {
      "code": 0,
      "data": {
        "biz_data": {
          "challenge": {
            "algorithm": "DeepSeekHashV1",
            "challenge": "...",
            "salt": "...",
            "difficulty": 140000,
            "expire_at": 1739764288699,
            "signature": "...",
            "target_path": "/api/v0/chat/completion"
          }
        }
      }
    }
    ```
  - Gọi `DeepSeekPowSolver.solveAndEncode(...)` để giải nghiệm.
- [ ] Quản lý Cache PoW (`powCache`):
  - Khóa cache: `"$baseUrl:$token"`.
  - Lưu cặp `(encodedHeader, expireAt)`.
  - Tái sử dụng PoW nếu thời gian hiện tại còn cách `expireAt` ít nhất 15 giây (tránh hết hạn giữa chừng).
- [ ] Đính kèm Header:
  - Khi gọi `https://chat.deepseek.com/api/v0/chat/completion`:
    `headers["x-ds-pow-response"] = powHeaderValue`

### Non-Functional
- [ ] Tự động thu hồi và làm mới: Nếu server trả về lỗi liên quan đến PoW hoặc 400/403:
  - Xóa cache PoW.
  - Lấy challenge mới, giải lại và thử lại request một lần duy nhất.

## Implementation Steps
1. [ ] Sửa `DeepSeekWebHandler.kt`:
   - Thêm `powCache: ConcurrentHashMap<String, CachedPowResponse>`.
   - Viết hàm `acquirePowResponse()`.
   - Đính kèm header `x-ds-pow-response` khi `isWebEndpoint == true`.
2. [ ] Xử lý fallback & auto-refresh trong khối bắt lỗi HTTP:
   - Nếu lỗi liên quan đến PoW, xóa `powCache` và `sessionCache`, lấy lại PoW mới và retry request.

## Files to Create/Modify
- `app/src/main/java/io/legado/app/data/repository/ai/DeepSeekWebHandler.kt`

## Test Criteria
- [ ] Gửi thử nghiệm một completion request đến mock server hoặc endpoint thực tế: Header `x-ds-pow-response` được đính kèm chuẩn xác định dạng Base64 JSON.
- [ ] Khi PoW còn hạn, không gọi lại `create_pow_challenge` (tiết kiệm băng thông và độ trễ).

---
Next Phase: [phase-04-dual-mode-resilience.md](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/plans/261019-1015-deepseek-web-complete-algorithm/phase-04-dual-mode-resilience.md)
