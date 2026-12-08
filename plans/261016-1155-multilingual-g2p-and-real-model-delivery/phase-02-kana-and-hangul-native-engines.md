# Phase 02: Xây Dựng Native Kana & Hangul Mathematical Engine

## 1. Mục Tiêu
- Hỗ trợ chuyển đổi trực tiếp ký tự gốc Kana (Hiragana & Katakana) và bảng Romaji mở rộng sang chuẩn IPA.
- Xây dựng thuật toán giải mã toán học Unicode cho 11.172 ký tự Hangul tiếng Hàn (`0xAC00`..`0xD7A3`), kết hợp bảng từ vựng Romanized K-novel/Manhwa đầy đủ.

---

## 2. Thiết Kế Chi Tiết

### 2.1. Japanese G2P Engine (`JapaneseG2pEngine.kt`)
1. **Xử lý Native Kana**:
   - Dải Hiragana: `\u3040` - `\u309F`
   - Dải Katakana: `\u30A0` - `\u30FF`
   - Ánh xạ trực tiếp từng ký tự và cặp ký tự ghép (Contracted sounds: `きゃ -> kja`, `しゃ -> ɕa`, `ちゃ -> tɕa`...).
   - Xúc âm (Sokuon `っ / ッ`): Nhân đôi phụ âm kế tiếp hoặc chèn âm câm ngắt nhịp `_`.
   - Trường âm (Chouon `ー`): Kéo dài nguyên âm trước đó (`o:`, `a:`, `u:`, `e:`, `i:`).
2. **Nâng cấp `ja_hepburn.json` (Romaji mở rộng)**:
   - Thêm đầy đủ âm tiết ghép: `kya, kyu, kyo, sha, shu, sho, cha, chu, cho, nya, nyu, nyo, hya, hyu, hyo, mya, myu, myo, rya, ryu, ryo, gya, gyu, gyo, ja, ju, jo, bya, byu, byo, pya, pyu, pyo`.
   - Thêm Katakana ngoại lai mở rộng: `fa, fi, fe, fo, ti, di, tu, du, wi, we, wo, va, vi, ve, vo, che, she, je, tsa, tse, tso`.
   - Xử lý nguyên âm dài Romaji: `aa, ii, uu, ee, oo, ou`.

### 2.2. Korean Mathematical Hangul Engine (`KoreanG2pEngine.kt`)
1. **Công thức giải cấu trúc toán học Unicode**:
   - Đối với mọi ký tự $C$ thuộc dải `0xAC00`..`0xD7A3`:
     $$S = \text{CharCode}(C) - 0xAC00$$
     $$I_{\text{cho}} = \lfloor S / 588 \rfloor$$
     $$I_{\text{jung}} = \lfloor (S \pmod{588}) / 28 \rfloor$$
     $$I_{\text{jong}} = S \pmod{28}$$
   - 19 Choseong:
     `ㄱ (k), ㄲ (k͈), ㄴ (n), ㄷ (t), ㄸ (t͈), ㄹ (ɾ), ㅁ (m), ㅂ (p), ㅃ (p͈), ㅅ (s), ㅆ (s͈), ㅇ (im-lặng), ㅈ (tɕ), ㅉ (tɕ͈), ㅊ (tɕʰ), ㅋ (kʰ), ㅌ (tʰ), ㅍ (pʰ), ㅎ (h)`.
   - 21 Jungseong:
     `ㅏ (a), ㅐ (ɛ), ㅑ (ja), ㅒ (jɛ), ㅓ (ʌ/ə), ㅔ (e), ㅕ (jə), ㅖ (je), ㅗ (o), ㅘ (wa), ㅙ (wɛ), ㅚ (we), ㅛ (jo), ㅜ (u), ㅝ (wə), ㅞ (we), ㅟ (wi), ㅠ (ju), ㅡ (ɯ), ㅢ (ɯi), ㅣ (i)`.
   - 28 Jongseong (Batchim):
     None, `k, k, k, n, n, n, t, l, k, m, p, l, t, p, l, m, p, p, t, t, ŋ, t, t, k, t, p, t`.
   - Khả năng: **Giải mã 100% tất cả 11.172 chữ tiếng Hàn sang IPA** hoàn hảo mà không cần nạp từ điển MB lớn.
2. **Mở rộng `ko_cjk.json` (Romanized Korean Terms)**:
   - Các đại từ xưng hô K-Novel: `oppa, unnie, hyung, noona, maknae, sunbae, hubae, ajussi, ajumma, haraboji, halmeoni, dongsaeng, appa, omma...`
   - Cảm thán & từ ngữ thịnh hành: `daebak, aigo, omona, saranghae, kamsahamnida, annyeong, jjang, chaebol, hanbok, kimbap, kimchi, soju, makgeolli, satoori, hallyu, manhwa, webtoon...`
   - Tên và địa danh phổ biến: `seoul, busan, incheon, daegu, gangnam, hongdae, jeju...`

---

## 3. Deliverables
- `app/src/main/java/io/legado/app/model/tts/piper/JapaneseG2pEngine.kt`
- `app/src/main/java/io/legado/app/model/tts/piper/KoreanG2pEngine.kt`
- `app/src/main/assets/tts/g2p/ja_hepburn.json`
- `app/src/main/assets/tts/g2p/ko_cjk.json`
- Tích hợp vào `CascadingG2pFrontend.kt`
