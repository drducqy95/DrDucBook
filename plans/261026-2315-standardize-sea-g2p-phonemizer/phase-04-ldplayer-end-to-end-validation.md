# Phase 04: LDPlayer End-to-End Validation & Audio Cache Purge

Status: ⬜ Pending
Dependencies: Phase 01, Phase 02

---

## 1. Objective
Kiểm thử thực chiến end-to-end trên thiết bị LDPlayer (`emulator-5554`), xóa toàn bộ audio cache cũ của các đoạn có lỗi, tổng hợp lại audio và nghe trực tiếp để kiểm chứng từ "mắt" và các từ dấu sắc đã được phát âm rõ ràng, tròn vành rõ chữ, 0% mất chữ.

---

## 2. Test Procedure

### 2.1 Audio Cache Purge
```bash
adb -s emulator-5554 shell "rm -rf /sdcard/Android/data/com.drducbook.app.debug/cache/local_tts_audio/*"
```

### 2.2 Rebuild & Install Debug APK
```bash
.\gradlew.bat assembleAppDebug
adb -s emulator-5554 install -r app/build/outputs/apk/app/debug/app-app-x86_64-debug.apk
```

### 2.3 Live Playback Verification
1. Mở truyện: *Ta Tại Võng Du Bên Trong Làm Npc* - Chương 05.
2. Nhảy tới Đoạn 16: *"Nhìn thấy tất cả mọi người vào chỗ, thôn trưởng hài lòng mắt nhìn tất cả mọi người."*
3. Bắt logcat:
   - Xác nhận log: `SYNTH input='... mắt nhìn ...' -> clean='... mắt nhìn ...'`
   - Xác nhận phonemize log: `phonemize: in='... mắt ...' -> out='... mˈaɜt̪ ...'`
4. Kéo file audio mới tạo về máy trạm (`adb pull`) và kiểm tra waveform / thời lượng:
   - Thời lượng phải tăng lên ~5.8s - 6.2s (đầy đủ âm vị của từ "mắt" và "tất", không còn bị sụp duration xuống 4.6s).
   - Kiểm tra audio spectrogram xác nhận có đỉnh năng lượng của âm `/m/`, nguyên âm `/a/`, dấu sắc `/ɜ/` và âm kết `/t̪/`.

---

## 3. Success Criteria
- [ ] Đoạn 16 phát ra âm thanh rõ ràng từ "mắt nhìn tất cả mọi người".
- [ ] Toàn bộ 46 đoạn của Chương 5 chạy liên tục mượt mà, transition reason=1(AUTO), không nuốt bất kỳ từ nào.
