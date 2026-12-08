# Phase 06: Kiểm Thử Đơn Vị & Xác Minh Live Toàn Diện

## 1. Mục Tiêu
- Kiểm tra toàn diện hệ thống luận âm đa ngữ (English G2P + Letter-to-Sound, Japanese Kana + Romaji, Korean Hangul Mathematical + Romanized terms, Latin French/German/Italian).
- Kiểm tra tính toàn vẹn của các file model thật sau khi tải về (integrity, unzipping, config, ONNX loading).
- Biên dịch Kotlin và chạy test suite tự động.

---

## 2. Kế Hoạch Test Chi Tiết

### 2.1. Test Bộ Luận Âm Đa Ngữ (`MultilingualG2pTest.kt`)
1. **Tiếng Anh (English)**:
   - Test từ điển: Các từ vựng gaming, fantasy (`Dungeon`, `Guild`, `Boss`, `Level`, `Arthur`, `Lucifer`).
   - Test Letter-to-Sound (LTS): Các từ lạ chưa có trong từ điển (`Shadowblade`, `Demonstone`, `Quicktransformation`).
2. **Tiếng Nhật (Japanese)**:
   - Test Native Kana: Hiragana (`さくら`, `ありがとう`, `センパイ`), Katakana (`サスケ`, `ナルト`, `カワイイ`).
   - Test Romaji mở rộng: Xúc âm (`shikata ga nai`, `gakkou`), trường âm (`toukyou`, `ryuu`).
3. **Tiếng Hàn (Korean)**:
   - Test Native Hangul toán học: `한글`, `오빠`, `사랑해`, `대박`, `안녕`.
   - Test Romanized Korean terms: `oppa`, `unnie`, `hyung`, `noona`, `sunbae`, `chaebol`.
4. **Tiếng Pháp, Đức, Ý**:
   - Test `eau`, `sch`, `gli`, `tz`.

### 2.2. Test Gói Tải Model Thật & Giải Nén
- Test tải và giải nén model Piper TTS thật (`vi_VN-vivos-x_low.onnx`, `vi_VN-25hours_single-low.onnx`).
- Test xác thực SHA-256 và kích thước byte.
- Test `LocalTtsModelRegistry` nhận diện voice Piper thật sau khi nhập.
- Test `NlpModelRegistry` nhận diện UIE và Qwen2.5 sau khi nhập.

### 2.3. Lệnh Thực Thi Kiểm Thử
```bash
# 1. Compile Kotlin
.\gradlew.bat :app:compileAppDebugKotlin

# 2. Run Multilingual G2P Unit Tests
.\gradlew.bat :app:testAppDebugUnitTest --tests "io.legado.app.model.tts.piper.MultilingualG2pTest"

# 3. Run Asset Delivery & Catalog Resolution Tests
.\gradlew.bat :app:testAppDebugUnitTest --tests "io.legado.app.domain.model.NlpAssetDeliveryCatalogTest"
```

---

## 3. Deliverables
- `app/src/test/java/io/legado/app/model/tts/piper/MultilingualG2pTest.kt`
- Báo cáo kết quả kiểm thử toàn diện
