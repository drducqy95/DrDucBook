# Phase 05: Verification & Live LDPlayer Testing

Status: ⬜ Pending
Dependencies: Phase 01, Phase 02, Phase 03, Phase 04

## 1. Objective

Thực hiện kiểm thử toàn diện cả ở mức Unit Tests (JVM) lẫn Live Verification trên thiết bị kết nối LDPlayer (`emulator-5554`, Android 14): kiểm tra tra từ Hán Việt Thiều Chửu offline, Lạc Việt offline, SPDict Anh - Việt offline, Bách khoa Wikipedia offline, phát âm từ bằng Baidu/Google TTS, và phát âm thử sách nói (Audiobook) tiếng Trung/Anh/Việt.

## 2. Requirements

### Functional
- [ ] **Unit Tests:**
  - `testDirectBinarySearchDictd()`: Xác thực binary search trên file `.index` chuẩn Dictd cho các từ khóa `hello`, `并`, `道`, `Hồ Chí Minh`. Thời gian tìm kiếm `< 1ms`.
  - `testQuickTranslatorThieuChuu()`: Xác thực đọc và bóc tách dữ liệu từ `ThieuChuu.txt` cho các chữ `一`, `并`, `修`, `真`, `道`.
  - `testLacVietCompoundLookups()`: Xác thực tra từ ghép `长生`, `阿爸` từ `LacViet.txt`.
  - `testOnlineDictRuleJsoup()`: Xác thực `showRule` sau khi sửa không còn trả về rỗng cho `并` và `修真`.
  - `testBaiduAndGoogleTtsUrlBuilder()`: Xác thực các tham số URL sinh ra cho Baidu TTS và Google Translate TTS.
- [ ] **Device Deployment & Live Verification:**
  - Build APK debug `:app:assembleAppDebug`.
  - Cài đặt APK mới lên `emulator-5554`.
  - Đẩy dữ liệu từ điển offline (`ThieuChuu.txt`, `LacViet.txt`, `SPDict`, `Wikipedia`, `star_trungviet`) vào `/sdcard/Android/data/com.drducbook.app.debug/files/dict/`.
  - Mở app, mở sách đọc truyện song ngữ:
    1. Chọn chữ `并` -> Sheet mở ra ngay lập tức, hiển thị Tab **Hán Việt (Thiều Chửu Offline)** với đầy đủ âm `tịnh [bing1|bing4]` và các nghĩa `1. Gồm, đều...`.
    2. Chọn từ `长生` -> Hiển thị Tab **Lạc Việt (Offline)** với phiên âm `chángshēng` và giải nghĩa `trường sinh; sống lâu`.
    3. Chọn từ `hello` -> Hiển thị Tab **Anh - Việt (SPDict Offline)** với phiên âm `/hə'lou/` và nghĩa chi tiết.
    4. Bấm nút loa phát âm -> Âm thanh phát ra to rõ (Baidu TTS cho tiếng Trung, Google TTS cho tiếng Anh/Việt).
    5. Vào Menu Sách Nói (Audiobook) -> Thấy giọng đọc Baidu TTS & Google TTS hoạt động mượt mà.

## 3. Test Cases & Verification Checklist

- [ ] [TC-01] Binary search trên file `.index` 500,000 dòng mất dưới 1ms.
- [ ] [TC-02] Không có lỗi ANR / freeze UI khi mở từ điển.
- [ ] [TC-03] Tra từ Hán Việt Thiều Chửu hoạt động 100% khi tắt WiFi/Data trên máy.
- [ ] [TC-04] Đọc sách nói phát âm tiếng Trung bằng Baidu TTS không giật lag.
- [ ] [TC-05] Không có crash `Look-behind` hay `PatternSyntaxException`.

---
End of Plan
