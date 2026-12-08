# Phase 00: Vietnamese G2P & Tone Phonemizer for VieNeu Nano Engine

Created: 2026-10-25T08:52:00+07:00
Status: 🟡 Planned
Milestone: P130
Task: TASK_P130_00

## 1. Context & Problem Statement
Khi kiểm tra âm thanh TTS phát từ mô hình VieNeu Nano trên LDPlayer, âm thanh phát ra không giống tiếng Việt (tiếng xì xào, nuốt âm, phát âm kỳ dị).
Phân tích `config.json` của mô hình `VieNeu Nano` (48M OT-CFM):
- Bảng từ vựng (`vocab`) chỉ có **81 tokens**:
  - Punctuation & digits: `! , - . ? 1 2 4 5 6 7`
  - Latin cơ bản không dấu: `a..z`
  - Ký tự ngữ âm quốc tế (IPA): `æ, ð, ŋ, ɐ, ɑ, ɔ, ɗ, ə, ɚ, ɛ, ɜ, ɡ, ɣ, ɪ, ɲ, ɹ, ɾ, ʃ, ʊ, ʌ, ʐ, ʒ, θ, ᵻ, ʔ, ɬ, ˈ, ˌ, ː, ̪`
  - Ký hiệu thanh điệu: `①..⑨`
- Trong `VieNeuNanoOnnxEngine.kt` (dòng 259-264):
  ```kotlin
  for (ch in text.lowercase()) {
      val token = vocab[ch.toString()]
      if (token != null) {
          ids.add(token)
      }
  }
  ```
- **Hệ quả nghiêm trọng**: Mọi nguyên âm có dấu trong tiếng Việt (`á, à, ả, ã, ạ, â, ầ, ấ, ẩ, ẫ, ậ, ă, ằ, ắ, ẳ, ẵ, ặ, ê, ề, ế, ể, ễ, ệ, ô, ồ, ố, ổ, ỗ, ộ, ơ, ờ, ớ, ở, ỡ, ợ, ư, ừ, ứ, ử, ữ, ự, đ...`) đều KHÔNG CÓ trong bảng từ vựng `vocab` -> BỊ VỨT BỎ HOÀN TOÀN (dropped)!
- Đồng thời các dấu thanh (huyền, sắc, hỏi, ngã, nặng) không hề được sinh ra.
- Ví dụ: cụm từ `"Liên tục năm năm Super Bowl"` bị biến thành `"lin tc nm nm super bowl"`, làm mất hoàn toàn nguyên âm và thanh điệu tiếng Việt!

## 2. Solution: Bộ chuyển đổi Ngữ âm tiếng Việt siêu nhẹ (Pure Kotlin G2P Phonemizer)
Thay vì nhúng từ điển nhị phân `sea_g2p.bin` nặng 62.8 MB (sẽ làm phình to APK trái với tiêu chí giữ APK gọn nhẹ của User), ta xây dựng **`VieNeuPhonemizer.kt`** thuần Kotlin chuẩn quy tắc ngữ âm tiếng Việt (Deterministic Phonetic Transliteration):

1. **Tách dấu thanh (Tone Extraction & Mapping)**:
   - Thanh Ngang (thanh 1 / không dấu) -> Không thêm ký tự thanh
   - Thanh Huyền (thanh 2) -> `2` (Token 9 trong vocab)
   - Thanh Sắc (thanh 3) -> `ɜ` (Token 48 trong vocab - chuẩn của VieNeu)
   - Thanh Hỏi (thanh 4) -> `4` (Token 10 trong vocab)
   - Thanh Ngã (thanh 5) -> `5` (Token 11 trong vocab)
   - Thanh Nặng (thanh 6) -> `6` (Token 12 trong vocab)

2. **Chuyển đổi phụ âm đầu (Initial Consonants)**:
   - `th` -> `t`
   - `tr`, `ch` -> `tʃ`
   - `t` -> `t̪`
   - `đ` -> `ɗ`
   - `ng`, `ngh` -> `ŋ`
   - `nh` -> `ɲ`
   - `d`, `gi` -> `z`
   - `r` -> `ɹ`
   - `v` -> `v`
   - `kh` -> `x`
   - `ph` -> `f`
   - `qu` -> `kw`
   - `gh`, `g` -> `ɣ`
   - `c`, `k` -> `k`
   - `b`, `m`, `n`, `l`, `h`, `s`, `x`, `p` -> giữ nguyên

3. **Chuyển đổi nguyên âm & nguyên âm đôi (Vowels & Diphthongs)**:
   - `ia`, `ya`, `iê`, `yê` -> `iɛ`
   - `ua`, `uô` -> `uə`
   - `ưa`, `ươ` -> `yə`
   - `a` (âm tiết mở hoặc có bán âm cuối) -> `aː`
   - `ă` -> `a`
   - `â` -> `ə`
   - `e` -> `ɛ`
   - `ê` -> `e`
   - `i`, `y` -> `i`
   - `o` -> `ɔ`
   - `ô` -> `o`
   - `ơ` -> `əː`
   - `u` -> `u`
   - `ư` -> `y`
   - Âm đệm `oa`, `oe`, `uê`, `uy` -> bán âm `w` + nguyên âm chính

4. **Chuyển đổi phụ âm cuối & bán âm (Final Consonants & Offglides)**:
   - `nh` -> `ɲ`
   - `ng` -> `ŋ`
   - `c` (sau i, e, ê, y) -> `c`
   - `c` (sau các nguyên âm khác) -> `k`
   - `ch` -> `c`
   - `t` -> `t̪`
   - `p` -> `p`
   - `m` -> `m`
   - `n` -> `n`
   - `i`, `y` cuối -> `j`
   - `o`, `u` cuối -> `w`

5. **Trọng âm (Primary Stress)**:
   - Đặt dấu `ˈ` trước nguyên âm chính của mỗi âm tiết có nghĩa.

6. **Tích hợp vào VieNeuNanoOnnxEngine**:
   - Trong `VieNeuNanoOnnxEngine.synthesizeInternal`:
     ```kotlin
     val phonemes = VieNeuPhonemizer.phonemize(text)
     val ids = ArrayList<Long>(phonemes.length + 2)
     ids.add(bosId)
     for (ch in phonemes) {
         val token = vocab[ch.toString()]
         if (token != null) {
             ids.add(token)
         }
     }
     ids.add(eosId)
     ```
   - Tỷ lệ khớp từ vựng đạt **100%**, tỷ lệ mất ký tự (drop rate) giảm về **0%**.

## 3. Acceptance Criteria
1. `"Liên tục năm năm Super Bowl"` -> Chuyển thành `lˈiɛn t̪ˈu6c nˈam nˈam sˈuːpɚ bˈoʊl`.
2. Mọi nguyên âm tiếng Việt đều được phát âm rõ ràng, chuẩn ngữ âm tiếng Việt miền Bắc/chuẩn VieNeu.
3. Độ trễ chuyển đổi ngữ âm trong Kotlin: < 1ms cho một đoạn văn (không ảnh hưởng hiệu năng).
4. Kích thước APK không tăng thêm byte nào (0 MB external dictionary).
