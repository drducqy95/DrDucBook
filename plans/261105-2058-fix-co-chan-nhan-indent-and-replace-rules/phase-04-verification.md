# Phase 04: Build Debug APK & Verification on Device

Status: ⬜ Pending

## Objective
Biên dịch, build APK debug, cài đặt lên Huawei Nova 12 SE và kiểm chứng trực quan bằng screenshot và UI dump.

## Verification Checklist
1. [ ] Biên dịch `.\gradlew.bat :app:compileAppDebugKotlin` thành công.
2. [ ] Đóng gói `.\gradlew.bat assembleAppDebug` thành công.
3. [ ] Cài đặt lên thiết bị `2FK0224429001286`: `adb install -r ...`
4. [ ] Khởi chạy app, mở truyện "Cổ Chân Nhân".
5. [ ] Kiểm tra Chương 1: Văn bản có thụt lề đầu dòng chuẩn xác.
6. [ ] Kiểm tra phần Giới thiệu: Rác credit 2 dòng đã bị loại bỏ hoàn toàn.
7. [ ] Cập nhật state files và ghi nhận mã lỗi vào `all_global_errors.jsonl`.
8. [ ] Tuyệt đối KHÔNG upload Telegram.
