# Phase 04: Mở Rộng Unit Test Suite

## 1. Mục tiêu
- Viết test case tự động kiểm chứng việc không bị nuốt chữ và không tạo vế vi mô.

## 2. Chi tiết kỹ thuật
1. **`app/src/test/java/io/legado/app/model/tts/TtsTextSplitterTest.kt`:**
   - Test gộp vế 2 từ: `"Đương nhiên, hắn cũng sẽ không xem thường chính mình..."` $\rightarrow$ gộp thành 1 chunk duy nhất, không để `"Đương nhiên,"` đứng riêng.
   - Test câu liệt kê Paragraph 5: `"Vẽ thủy tiễn phù, liễm khí phù, Thần Hành phù lúc, độ thuần thục thu hoạch được tăng lên 20%"` $\rightarrow$ gộp các vế 3–4 từ thành các vế $\ge 6$ từ hợp ngữ pháp.
   - Test câu kiểm chuẩn P136: Giữ nguyên việc tách vế cho các câu dài $\ge 8$ từ mỗi vế.
2. Chạy test:
   `.\gradlew.bat :app:testAppDebugUnitTest --tests "io.legado.app.model.tts.*"`
