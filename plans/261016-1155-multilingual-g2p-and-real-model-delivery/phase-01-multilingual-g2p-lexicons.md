# Phase 01: Mở rộng Từ Điển & Quy Tắc Tiếng Anh & Latin Tây Âu

## 1. Mục Tiêu
- Thay thế file `en_lexicon.json` 125 từ nghèo nàn bằng từ điển phong phú chứa hàng nghìn từ tiếng Anh thông dụng, tên nhân vật, thuật ngữ Gaming/RPG/Fantasy.
- Xây dựng module `EnglishRuleG2pEngine` giải mã phiên âm theo quy tắc ngữ âm (Letter-to-Sound) cho các từ chưa có trong từ điển.
- Nâng cấp `latin_rules.json` bổ sung các quy tắc biến âm tiếng Pháp, Đức, Ý.

---

## 2. Thiết Kế Chi Tiết

### 2.1. Cấu trúc `en_lexicon.json`
- Mở rộng tập từ vựng:
  - Các đại từ, mạo từ, trợ động từ, trạng từ thông dụng.
  - Tên nhân vật phương Tây thường gặp trong tiểu thuyết (Arthur, Alice, Merlin, Lucifer, Michael, Gabriel, Morgan, Lancelot, David, Peter, John, Alex, Leo, Luna, Diana...).
  - Thuật ngữ Web Novel / RPG / Fantasy (Guild, Dungeon, Boss, Level, Skill, Status, Quest, Player, Mana, Magic, Inventory, Item, Weapon, Shield, Sword, Bow, Dragon, Goblin, Orc, Elf, Dwarf, Hero, Demon, Lord, King, Queen, Knight, Priest, Assassin, Hunter, Tower, System, Shadow...).
  - Đơn vị đo lường và công nghệ (km, kg, hp, mp, exp, lv, cpu, ai, vr, ar...).

### 2.2. Module `EnglishRuleG2pEngine.kt`
- Xử lý khi từ tiếng Anh không nằm trong `en_lexicon.json`:
  1. Tách tiền tố (`un-`, `re-`, `dis-`, `pre-`, `in-`, `im-`).
  2. Tách hậu tố (`-tion` -> `ʃən`, `-sion` -> `ʒən`, `-ment` -> `mənt`, `-ness` -> `nəs`, `-able` -> `əbəl`, `-ing` -> `iŋ`, `-ed` -> `d/t/id`, `-ly` -> `li`).
  3. Quy tắc phụ âm ghép: `th` -> `θ`, `sh` -> `ʃ`, `ch` -> `tʃ`, `ph` -> `f`, `wh` -> `w`, `ck` -> `k`, `ng` -> `ŋ`.
  4. Quy tắc nguyên âm ghép: `ee/ea` -> `i`, `oo` -> `u`, `ai/ay` -> `ej`, `oa` -> `ow`, `ou/ow` -> `aw`, `oi/oy` -> `ɔj`.
  5. Quy tắc Magic E (silent e): Nguyên âm + phụ âm + e -> phát âm nguyên âm dài (`make` -> `m-e-j-k`, `life` -> `l-a-j-f`, `hope` -> `h-o-w-p`).

### 2.3. Cập nhật `latin_rules.json`
- Tiếng Pháp: `eau` -> `o`, `aux` -> `o`, `oux` -> `u`, `ch` -> `ʃ`, `gn` -> `ɲ`, `oi` -> `wa`.
- Tiếng Đức: `sch` -> `ʃ`, `ei` -> `aj`, `ie` -> `i`, `sp` -> `ʃp`, `st` -> `ʃt`, `tz` -> `ts`.
- Tiếng Ý: `chi/che` -> `ki/ke`, `gli` -> `ʎi`, `gn` -> `ɲ`.

---

## 3. Deliverables
- `app/src/main/assets/tts/g2p/en_lexicon.json`
- `app/src/main/assets/tts/g2p/latin_rules.json`
- `app/src/main/java/io/legado/app/model/tts/piper/EnglishRuleG2pEngine.kt`
- Tích hợp vào `CascadingG2pFrontend.kt`
