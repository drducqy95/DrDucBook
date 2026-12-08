# Phase 05: Kiểm Thử Đơn Vị, Build APK & Xác Thực Trực Tiếp Trên LDPlayer

Status: 🟢 Completed (100%)
Target Files:
- `app/src/test/java/io/legado/app/help/book/BilingualRubyLayoutTest.kt`

## 1. Ma Trận Unit Tests Đa Ngôn Ngữ
Xây dựng test class `BilingualRubyLayoutTest.kt`:
1. **Kiểm thử Universal Tokenizer (`splitClauses`, `splitSentences`):**
   - Tiếng Anh: Tách cụm câu có chứa viết tắt `Mr. Smith, Dr. Watson`, số thực `$1,500.50`, ngoặc kép `"Hello," he said.`
   - Tiếng Trung: Tách cụm theo `，`, `、`, `：`, `。`, `！`, `？`, ngoặc kép `「...」`.
   - Tiếng Nhật: Tách cụm theo `・`, `〜`, `「...」`.
2. **Kiểm thử 5 Phong Cách Định Dạng:**
   - Kiểm thử đầu ra HTML của `RUBY_FLOW`, `RUBY_LINE`, `PARALLEL_COLUMN`, `BLOCK_CARD`, `TARGET_ONLY` với các cặp ngôn ngữ:
     - `en -> vi` (Tiếng Anh sang Tiếng Việt)
     - `zh -> vi` (Tiếng Trung sang Tiếng Việt)
     - `ja -> vi` (Tiếng Nhật sang Tiếng Việt)
   - Đảm bảo thẻ `<usehtml>` luôn chuẩn cú pháp và thoát ký tự an toàn.
3. **Kiểm thử Cơ Chế Fallback Đa Tầng:**
   - Test passthrough: Sách cùng ngôn ngữ dịch ($L_{src} == L_{tgt}$) -> Trả về nguyên tác trực tiếp, không tạo song ngữ giả.
   - Test zh->vi fallback: Sách tiếng Trung chưa dịch -> Tự động gọi Quick Translator fallback.
   - Test exception/safe fallback: Khi bản dịch rỗng/lỗi -> Luôn trả về nguyên tác an toàn, không sinh màn hình trắng.

## 2. Quy Trình Biên Dịch & Cài Đặt
1. **Biên dịch Kotlin:**
   ```bash
   .\gradlew.bat :app:compileAppDebugKotlin
   ```
2. **Chạy Unit Tests:**
   ```bash
   .\gradlew.bat test --tests "io.legado.app.help.book.BilingualRubyLayoutTest"
   ```
3. **Đóng gói APK Debug:**
   ```bash
   .\gradlew.bat assembleAppDebug
   ```
4. **Cài đặt lên LDPlayer (`emulator-5554`):**
   ```bash
   adb -s emulator-5554 install -r app/build/outputs/apk/app/debug/app-app-debug.apk
   ```

## 3. Xác Thực Trực Tiếp Trên Máy Ảo LDPlayer
1. **Kịch bản 1 (Sách Tiếng Anh - `en -> vi`):**
   - Mở sách tiếng Anh (EPUB hoặc text), bật song ngữ.
   - Thử nghiệm cả 5 phong cách trình bày -> Kiểm tra căn chỉnh từ tiếng Anh trên câu dịch tiếng Việt.
2. **Kịch bản 2 (Sách Tiếng Trung - `zh -> vi`):**
   - Mở tiểu thuyết tiếng Trung, bật song ngữ.
   - Kiểm tra Quick Translator fallback tức thì (~15ms) đối với chương mới chưa có bản dịch AI.
3. **Kịch bản 3 (Sách Tiếng Việt - `vi -> vi`):**
   - Mở sách tiếng Việt, bật song ngữ.
   - Kiểm tra: Ứng dụng thông minh nhận diện sách đã là tiếng Việt, hiển thị mượt mà nội dung gốc mà không lặp chữ hay lỗi bố cục.
