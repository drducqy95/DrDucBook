# Phase 03: Unit Test Suite Expansion

## 1. Mục tiêu
Bổ sung test cases bao phủ toàn diện thuật toán Micro-Clause Packing trong `TtsTextSplitterTest.kt`.

## 2. Các Test Case Trọng tâm
1. `microClausesUnderSixWordsArePackedIntoAdjacentClauses`:
   Kiểm tra câu *"Đương nhiên, cũng không bài trừ số ít thiên tư lỗi lạc, nhưng hiển nhiên không phải Lục Thiên Hà cùng hắn."* không để *"Đương nhiên,"* đứng một mình.
2. `enumeratedClauseListsArePackedNaturally`:
   Kiểm tra câu *"Vẽ thủy tiễn phù, liễm khí phù, Thần Hành phù lúc, độ thuần thục thu hoạch được tăng lên 20%."* chỉ tách thành tối đa 2 chunks thay vì 4 micro-chunks.
3. `p136TargetSentencePreservesTwoClauses`:
   Đảm bảo câu *"Nhìn thấy tất cả mọi người vào chỗ, thôn trưởng hài lòng mắt nhìn tất cả mọi người."* vẫn tách thành đúng 2 vế tại dấu phẩy để chống nuốt từ 100%.
