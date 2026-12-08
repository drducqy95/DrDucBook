# Phase 02: Ground-Truth Sea-G2P Test Suite Verification

Status: ⬜ Pending
Dependencies: Phase 01

---

## 1. Objective
Xây dựng bộ kiểm thử tự động (Unit Test Suite) toàn diện, so khớp từng từ và từng câu giữa kết quả của `VieNeuPhonemizer.kt` và ground-truth output từ thư viện `sea-g2p` Python, đảm bảo độ chuẩn xác 100% không còn bất kỳ trường hợp dị thường (anomaly) nào.

---

## 2. Requirements

### 2.1 Functional Test Cases
1. **Câu trọng tâm của User:**
   - Input: `"Nhìn thấy tất cả mọi người vào chỗ, thôn trưởng hài lòng mắt nhìn tất cả mọi người."`
   - Expected Output: `ɲˈi2n tˈəɪɜ t̪ˈəɜt̪ kˈaː4 mˌɔ6j ŋˈyə2j vˈaː2w tʃˈo5, tˈon tʃˈyə4ŋ hˈaː2j lˈɔ2ŋ mˈaɜt̪ ɲˈi2n t̪ˈəɜt̪ kˈaː4 mˌɔ6j ŋˈyə2j.`
2. **Kiểm tra 6 Thanh Điệu (6 Lexical Tones):**
   - `ba` -> `bˈaː` (Ngang)
   - `bà` -> `bˈaː2` (Huyền)
   - `bá` -> `bˈaːɜ` (Sắc)
   - `bả` -> `bˈaː4` (Hỏi)
   - `bã` -> `bˈaː5` (Ngã)
   - `bạ` -> `bˈaː6` (Nặng)
3. **Kiểm tra các từ có phụ âm tắc mang dấu sắc (Stop Codas with Sắc):**
   - `mắt` -> `mˈaɜt̪`
   - `tất` -> `t̪ˈəɜt̪`
   - `bác` -> `bˈaːɜk`
   - `nước` -> `nˈyəɜk`
   - `biết` -> `bˈiɛɜt̪`
   - `thích` -> `tˈiɜc`
   - `phút` -> `fˈuɜt̪`
   - `tiếp` -> `t̪ˈiɛɜp`
4. **Kiểm tra các từ có phụ âm tắc mang dấu nặng (Stop Codas with Nặng):**
   - `mặt` -> `mˈa6t̪`
   - `tật` -> `t̪ˈə6t̪`
   - `bạc` -> `bˈaː6k`
   - `được` -> `ɗˈyə6k`
   - `việc` -> `vˈiɛ6k`
5. **Kiểm tra liên tục 50 câu trích từ truyện thực tế (Tiên hiệp, Đô thị, Võng du).**

---

## 3. Implementation Steps
1. [ ] Cập nhật `VieNeuPhonemizerTest.kt` với các test case trên.
2. [ ] Chạy lệnh `.\gradlew.bat test --tests "io.legado.app.model.tts.VieNeuPhonemizerTest"` và đảm bảo 100% tests PASS.

---

## 4. Files to Create/Modify
- `app/src/test/java/io/legado/app/model/tts/VieNeuPhonemizerTest.kt`
