# Phase 02: Xây Dựng Thuật Toán DeepSeek PoW Solver (DeepSeekPowSolver)

Status: ✅ Complete
Dependencies: Phase 01

## Objective
Hiện thực thuật toán giải Proof-of-Work `DeepSeekHashV1` thuần Kotlin/Java, tối ưu hóa tốc độ tìm nghiệm (`answer`) bằng kỹ thuật song song (multithreaded chunks) để đạt thời gian phản hồi dưới 100ms trên thiết bị Android di động.

## Requirements

### Functional
- [x] Xây dựng data class `DeepSeekPowChallenge`:
  ```kotlin
  data class DeepSeekPowChallenge(
      val algorithm: String,
      val challenge: String,
      val salt: String,
      val difficulty: Int,
      val expireAt: Long,
      val signature: String,
      val targetPath: String,
  )
  ```
- [x] Xây dựng data class `DeepSeekPowResponse`:
  ```kotlin
  data class DeepSeekPowResponse(
      val algorithm: String,
      val challenge: String,
      val salt: String,
      val answer: Long,
      val signature: String,
      val targetPath: String,
  )
  ```
- [x] Thuật toán băm:
  - Công thức: `Hash(salt + "_" + expireAt + "_" + nonce) == challenge`
  - Chuẩn băm: Keccak-256 / SHA3-256 (32 bytes hex lowercase).
  - Tìm kiếm `nonce` từ `0` đến `difficulty`.
- [x] Đóng gói kết quả:
  - Chuyển `DeepSeekPowResponse` thành chuỗi JSON.
  - Mã hóa Base64 chuỗi JSON (dùng `Base64.NO_WRAP`) để sẵn sàng gán vào header `x-ds-pow-response`.

### Non-Functional
- [ ] Performance: Chia khoảng `difficulty` thành các chunk chạy song song trên `Dispatchers.Default` (sử dụng số CPU cores của thiết bị, ví dụ 4 - 8 threads) để hoàn tất 140.000 phép băm trong < 100ms.
- [ ] Resource friendly: Ngay khi một thread tìm thấy `answer`, hủy ngay các worker threads còn lại (`AtomicBoolean` / `cancelChildren`).

## Implementation Steps
1. [ ] Tạo file `app/src/main/java/io/legado/app/data/repository/ai/DeepSeekPowSolver.kt`.
2. [ ] Hiện thực engine Keccak-256 / SHA3-256 native (không phụ thuộc external native library nặng nề, tương thích 100% Android SDK 26 - 37).
3. [ ] Hiện thực phương thức `solve(challenge: DeepSeekPowChallenge): DeepSeekPowResponse`.
4. [ ] Viết hàm tiện ích `solveAndEncode(challenge: DeepSeekPowChallenge): String` trả về chuỗi Base64 hoàn chỉnh.

## Files to Create/Modify
- `app/src/main/java/io/legado/app/data/repository/ai/DeepSeekPowSolver.kt` (Create)

## Test Criteria
- [ ] Chạy unit test kiểm tra hàm băm và hàm `solve` với test vector mẫu.
- [ ] Đo thời gian giải 140.000 iterations: phải đạt < 200ms trên máy ảo/thiết bị thực.

---
Next Phase: [phase-03-session-completion-pipeline.md](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/plans/261019-1015-deepseek-web-complete-algorithm/phase-03-session-completion-pipeline.md)
