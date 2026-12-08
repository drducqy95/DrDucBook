# Phase 04: Verification, Device Test & Deployment

Status: ⬜ Pending
Dependencies: Phase 03

## Objective
Biên dịch Kotlin, đóng gói APK debug mới nhất, cài đặt lên điện thoại Huawei Nova HBN-LX9 và xác thực bắt logcat thực tế khi video đang phát.

## Implementation Steps
1. [ ] Chạy kiểm tra biên dịch Kotlin:
   `.\gradlew.bat :app:compileAppDebugKotlin`
2. [ ] Đóng gói APK Debug:
   `.\gradlew.bat assembleAppDebug`
3. [ ] Cài đặt bản cập nhật lên Huawei Nova HBN-LX9:
   `adb -s 2FK0224429001286 install -r "app\build\outputs\apk\app\debug\app-app-arm64-v8a-debug.apk"`
4. [ ] Khởi chạy và giám sát logcat thực tế:
   `adb -s 2FK0224429001286 logcat -s VRealtimeSub:I`
   Xác nhận các log sau xuất hiện liên tục theo nhịp phát video:
   - `VRealtimeSub: Kích hoạt Live Player TextureView Frame Capture thành công`
   - `VRealtimeSub: LIVE_FRAME_OCR at ...ms: '...'`
   - `VRealtimeSub: REALTIME_CUE [...]`
5. [ ] Cập nhật tiến độ `project_progress.json` sang `DONE`.
