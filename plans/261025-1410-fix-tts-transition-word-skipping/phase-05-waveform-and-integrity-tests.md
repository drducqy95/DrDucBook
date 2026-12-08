# Phase 05: Comprehensive Unit & Waveform Tests
Status: ⬜ Pending
Dependencies: Phase 01, Phase 02, Phase 03, Phase 04

## Objective
Xây dựng bộ kiểm thử tự động xác nhận tính toàn vẹn ký tự từ đầu vào đến đầu ra, đảm bảo không có từ nào bị bỏ sót trong quá trình chuẩn hóa, phân tách chunk và phiên âm.

## Implementation Steps
1. [ ] Tạo file test `app/src/test/java/io/legado/app/model/tts/VieNeuTextIntegrityTest.kt`:
   - Test case 1: Kiểm tra tính toàn vẹn từ (Word preservation) của `TtsTextSplitter` với các đoạn văn thực tế chứa lời thoại, ngoặc kép, số và ký tự đặc biệt.
   - Test case 2: Kiểm tra `VieNeuPhonemizer` đảm bảo số lượng token ngữ âm tương ứng đầy đủ với số từ của câu văn gốc.
   - Test case 3: Kiểm tra giải thuật `trimAndFade` không làm mất năng lượng của các xung phụ âm vô thanh mở đầu.
2. [ ] Chạy lệnh kiểm thử:
   `.\gradlew.bat :app:testAppDebugUnitTest --tests "io.legado.app.model.tts.VieNeuTextIntegrityTest"`

## Test Criteria
- Toàn bộ test case đạt 100% `PASSED`.
