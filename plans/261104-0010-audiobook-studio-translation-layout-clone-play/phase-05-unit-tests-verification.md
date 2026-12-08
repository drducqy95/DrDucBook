# Phase 05: Unit Tests, Build Verification & Regression Check

**Files to create/modify:**
- `app/src/test/java/io/legado/app/ui/audiobook/studio/AudiobookStudioPlaybackTest.kt`
- `app/src/test/java/io/legado/app/model/tts/VieNeuVoiceClonerTest.kt`

---

## 1. Mục tiêu
1. Kiểm tra unit test logic làm sạch chuỗi tác giả (loại bỏ ISO timestamp).
2. Kiểm tra unit test giải thuật định tuyến thư mục và cập nhật manifest giọng clone.
3. Kiểm tra logic chuyển chương tự động khi phát tuần tự (sequential playback).
4. Thực thi Gradle compile và unit test suite để đảm bảo mã nguồn sạch sẽ 100%.

---

## 2. Các test case chính

1. **`testAuthorSanitization()`**:
   - Input: `"2026-11-03T15:23:55.083Z"` -> Output: `"Không rõ"`
   - Input: `""` -> Output: `"Không rõ"`
   - Input: `"Nam Cao"` -> Output: `"Nam Cao"`
2. **`testVoiceCloningModelDirectoryResolution()`**:
   - Kiểm tra khi có model VieNeu Nano hoặc Turbo trong registry, cloner sẽ ghi file vào đúng thư mục của model đó.
3. **`testSequentialPlaybackNextIndexResolution()`**:
   - Với danh sách chương [0: có file, 1: không có file, 2: có file, 3: không có file]:
   - Khi phát xong chương 0 -> tiếp theo phải là chương 2.
   - Khi phát xong chương 2 -> hoàn tất phát danh sách.
4. **Compile & Unit Test Verification**:
   - `./gradlew :app:testAppDebugUnitTest`
   - `./gradlew :app:compileAppDebugKotlin`
