# Phase 05: Unit Tests, Build APK Debug & Xác Thực Runtime Trên Huawei Nova 12 SE

Status: ⬜ Pending
Dependencies: Phase 01, Phase 02, Phase 03, Phase 04

## Objective
Xác thực toàn bộ hệ thống bằng unit tests, biên dịch APK debug, cài đặt trực tiếp lên thiết bị Huawei Nova 12 SE (`2FK0224429001286`) và kiểm thử live cả 2 tính năng Tra từ điển và Đọc song ngữ.

## Requirements

### Test Scenarios
1. **Unit Test Coverage:**
   - Cập nhật và chạy kiểm thử `OrientalCoverAndDictTest`:
     - Kiểm tra chuỗi HTML song ngữ sinh ra có đầy đủ `<usehtml>` và `</usehtml>`.
     - Kiểm tra giải mã từ điển, trích xuất nghĩa, và tách câu.
   - Thêm test case cho `DictViewModel` hoặc phân giải ngôn ngữ từ tra cứu.
2. **Compile & Build APK:**
   - `compileAppDebugKotlin` đạt 0 lỗi.
   - `testAppDebugUnitTest` vượt qua 100%.
   - `assembleAppDebug` tạo APK `app-app-arm64-v8a-debug.apk` thành công.
3. **Runtime Live Test Trên Huawei Nova 12 SE:**
   - Cài đặt APK qua ADB.
   - Kịch bản 1: Mở sách (vd `Cổ Chân Nhân` hoặc sách tiếng Trung), chọn chế độ dịch (Quick Translator) rồi bật Song ngữ -> Xác nhận các câu gốc tiếng Trung hiển thị màu nhạt phía trên câu dịch tiếng Việt mượt mà, không giật lag.
   - Kịch bản 2: Bôi đen một từ tiếng Việt trong sách, bấm "Tra từ" -> `DictSheet` mở lên và hiển thị tra từ điển tiếng Việt/Hán Việt.
   - Kịch bản 3: Bôi đen một từ tiếng Trung hoặc tiếng Việt, bấm "Thêm vào từ điển" -> `QuickDictionarySheet` mở lên và điền sẵn từ đã chọn vào ô từ gốc.

## Implementation Steps
1. Chạy `.\gradlew.bat testAppDebugUnitTest --tests "io.legado.app.help.dict.OrientalCoverAndDictTest"`.
2. Chạy `.\gradlew.bat :app:compileAppDebugKotlin`.
3. Chạy `.\gradlew.bat assembleAppDebug`.
4. Cài đặt APK lên thiết bị `2FK0224429001286`.
5. Thực hiện test runtime và trích xuất logcat để kiểm chứng 0 exception.
6. Cập nhật `project_progress.json` và bộ nhớ Trinity.

## Test Criteria
- [ ] 100% Unit tests pass.
- [ ] Cả 2 tính năng Tra từ và Song ngữ hoạt động chính xác trên máy thật Huawei.
