# Phase 01: Real Parallel Dataset Mining & Quality Assurance (Strict Zh-Vi & Mixed Foreign Entities)

Status: ⬜ Pending
Dependencies: None

## Objective
Xây dựng tập dữ liệu huấn luyện SFT v3 (20,000 mẫu: 18,000 train + 2,000 val) với chất lượng dịch thuật văn học đỉnh cao.
Loại bỏ triệt để 100% template cứng gây ra sụp đổ biểu diễn ngôn ngữ (`ERR_192`).
Tập trung trọn vẹn 100% dung lượng vào:
1. **Dịch Trung -> Việt thuần phong** (Tiên hiệp, Huyền huyễn, Đô thị, Võng du, Cổ phong).
2. **Dịch Trung văn có xen lẫn tên riêng ngoại lai** (Anime/Manga, Western Fantasy, Cthulhu/Lord of the Mysteries, Marvel/DC, Game RPG).
*Loại bỏ hoàn toàn (0%) cặp dịch Anh -> Việt thuần túy.*

## Requirements

### Functional
- [ ] **Khai thác kho ngữ liệu song ngữ chất lượng cao đã kiểm duyệt:**
  - Khai thác nguồn `tools/nmt-onnx/dataset_full_zh_vi/train.jsonl` (tập dữ liệu 516k mẫu dịch thuật văn học chưng cất từ Gemini 2.5/3.0 với catalog 600+ thực thể ngoại lai chuẩn mực).
  - Đối chiếu và tích hợp trích đoạn thực tế từ 9 bộ tiểu thuyết đồ sộ (>110 MB text tại `tools/Test model/`).
- [ ] **Phân bổ tỷ trọng tập dữ liệu (Dataset Distribution - 20,000 mẫu):**
  - **Nhóm 1 (65% - 13,000 mẫu) - Trung -> Việt thuần phong:**
    - Ngữ liệu: *Thái Nhất Đạo Quả*, *Vạn Yêu Chi Tổ*, *Chủ Thần Đại Đạo*, *Địa Phủ Tái Nhập Nhân Gian*.
    - Văn phong Hán-Việt lưu loát, thuật ngữ tu chân (linh khí, đan điền, hộ sơn đại trận, pháp bảo, kim đan, nguyên anh), đại từ xưng hô cổ trang (hắn, nàng, gã, ta, ngươi, bổn tọa, tiền bối, vãn bối, sư huynh).
  - **Nhóm 2 (25% - 5,000 mẫu) - Trung văn có xen lẫn Tên riêng Ngoại lai:**
    - Ngữ liệu:
      * Đồng nhân Anime/Manga (*Theo Tử Thần Bắt Đầu Đánh Xuyên Qua Tổng Mạn Vô Hạn*, Bleach, Naruto, One Piece, Jujutsu Kaisen).
      * Tây phương kỳ huyễn & Cthulhu (*Hành Trình Vu Sư*, *Ta Tế Bào Ngục Giam*, Lord of the Mysteries / Quỷ Bí Chi Chủ: Klein, Audrey, Alger, Hội Tarot).
      * Đồng nhân phương Tây (*Harry Potter*, *Marvel*, *DC*, *Sherlock Holmes*).
      * Thuật ngữ Game RPG / Vô hạn lưu (HP, MP, EXP, BOSS, Crit, Level, Buff, Debuff, NPC).
    - Quy ước dịch thuật tối thượng (User Directive):
      * **Giữ nguyên gốc 100% các từ ngữ, chiêu thức, danh xưng trong Anime, Manga, Comic, KHÔNG dịch sang tiếng Việt**:
        - Bleach: `Zanpakuto`, `Shikai`, `Bankai`, `Hollowfication`, `Hogyoku`, `Soul Society`, `Hueco Mundo`, `Las Noches`, `Arrancar`, `Espada`, `Reiatsu`, `Shinigami`, `Quincy`, `Kido`, `Shunpo`.
        - Naruto: `Sharingan`, `Mangekyo Sharingan`, `Eternal Mangekyo Sharingan`, `Rinnegan`, `Byakugan`, `Tenseigan`, `Susanoo`, `Kamui`, `Amaterasu`, `Tsukuyomi`, `Rasengan`, `Rasenshuriken`, `Chidori`, `Raikiri`, `Hiraishin no Jutsu`, `Kage Bunshin no Jutsu`, `Edo Tensei`, `Sage Mode`, `Jinchuriki`, `Akatsuki`, `Hokage`, `Chakra`.
        - One Piece: `Haoshoku Haki`, `Busoshoku Haki`, `Kenbunshoku Haki`, `Ryuo`, `Devil Fruit`, `Hito Hito no Mi`, `Marineford`, `Mary Geoise`.
        - Jujutsu Kaisen: `Domain Expansion`, `Unlimited Void`, `Malevolent Shrine`.
        - Western Comic (Marvel/DC): `S.H.I.E.L.D.`, `Hydra`, `Avengers`, `Infinity Stones`, `Infinity Gauntlet`, `Arkham Asylum`, `Gotham`, `Iron Man`, `Spider-Man`, `Batman`, `Superman`.
        - Gaming / Manhwa: `HP`, `MP`, `EXP`, `BOSS`, `Crit`, `DPS`, `Tanker`, `Healer`, `Buff`, `Debuff`, `CD`, `Level`, `NPC`, `Quest`, `Dungeon`, `Gate`, `Arise`, `Shadow Monarch`.
      * **Ranh giới phân định rạch ròi cho từ ngữ chỉ chung (Generic Tropes) - DỊCH TIẾNG VIỆT TỰ NHIÊN**:
        - Những từ chỉ chung, cấp bậc thông thường, nghề nghiệp, bối cảnh đại trà KHÔNG gắn đặc thù thương hiệu độc quyền với tác phẩm thì **BẮT BUỘC DỊCH TIẾNG VIỆT TỰ NHIÊN** (CẤM sính ngoại để nguyên tiếng Anh):
          * `S级猎人` -> **`Thợ săn cấp S`** (CẤM để *S-Rank Hunter*).
          * `猎人协会` -> **`Hiệp hội Thợ săn`** (CẤM để *Hunter Association*).
          * `地下城` / `地下城暴走` -> **`Hầm ngục`** / **`Hầm ngục bạo tẩu`** (CẤM để *Dungeon / Dungeon Break*).
          * `传送门` / `红门` -> **`Cổng dịch chuyển`** / **`Cổng Đỏ`** (CẤM để *Portal / Red Gate*).
          * `觉醒者` / `影子士兵` -> **`Người Thức Tỉnh`** / **`Binh sĩ bóng tối`** (CẤM để *Awakened / Shadow Soldier*).
          * `公会` / `公会会长` -> **`Bang hội`** / **`Hội trưởng bang hội`** (CẤM để *Guild / Guild Master*).
          * `调查兵团` / `鬼杀队` / `日轮刀` -> **`Binh đoàn Trinh sát`** / **`Đội Diệt Quỷ`** / **`Nhật Luân Đao`**.
      * Bắt buộc tuân thủ 100% khối Glossary khi được cung cấp. Tuyệt đối không dịch máy ép sang âm Hán thô cứng (ví dụ cấm dịch *Thủy Giải/Khởi Giải* cho Shikai, cấm dịch *Vạn Giải* cho Bankai, cấm dịch *Trảm Phách Đao/Trảm Hồn Đao* cho Zanpakuto).
  - **Nhóm 3 (10% - 2,000 mẫu) - Anchor Replay & Alignment:**
    - Văn học, tóm tắt diễn biến, hỏi đáp cốt truyện bằng tiếng Việt chuẩn để giữ độ ổn định ngữ pháp và chống quên tri thức (Catastrophic Forgetting).
  - **Cặp dịch Anh -> Việt:** **0%** (Tạm gác lại hoàn toàn).
- [ ] **Bộ lọc kiểm duyệt chất lượng 4 tầng (4-Stage Quality Gate):**
  1. *Gate 1 - Heuristic Length & Ratio Check:*
     - Đoạn văn tiếng Trung: 50 - 450 ký tự Hán.
     - Tỷ lệ ký tự Việt / Trung: Bắt buộc trong dải $[1.1, 2.2]$. Loại bỏ các bản dịch quá ngắn hoặc quá dài.
  2. *Gate 2 - Purity & Anti-Artifact Filter:*
     - Zero Hanzi: Cấm triệt để còn sót $\ge 2$ chữ Hán liên tiếp trong bản dịch tiếng Việt.
     - Zero QuickTranslator Machine Artifacts: Quét và loại bỏ sạch: `ngã môn`, `tha môn`, `nhĩ môn`, `hốt nhiên`, `lập khắc`, `khán kiến`, `thập ma`.
     - Zero English Junk: Cấm các chuỗi tiếng Anh rác bị chêm ngẫu nhiên do suy thoái mô hình (`left left`, `better better`, `a connection web`).
  3. *Gate 3 - Glossary Injection & Fidelity Verification:*
     - 40% số mẫu được tự động trích xuất các thực thể để gắn khối `### GLOSSARY:`.
     - Chạy qua chốt chặn kiểm toán tự động `tools/audit_glossary.py` đối soát 100% âm Hán-Việt và tên riêng ngoại lai (loại bỏ hoàn toàn các lỗi dịch thuật như Tru Tiên Kiếm, Ngoan Nhân Đại Đế, Trảm Phách Đao, Thủy Giải, Tử Tinh Ma Viên, Trái Hito Hito Nika).
     - Xác minh kiểm toán tự động: 100% các từ khóa trong Glossary PHẢI xuất hiện nguyên vẹn trong bản dịch mục tiêu `assistant`.
  4. *Gate 4 - Layout & Paragraph Structure Preservation:*
     - Bảo toàn cấu trúc xuống dòng `\n` và dấu hội thoại `“...”`.

### Non-Functional
- [ ] Format: Chuẩn ChatML (`messages: [{role: system}, {role: user}, {role: assistant}]`).
- [ ] Ngân sách token: Phân bổ chiều dài chuỗi trong khoảng 128 - 1024 tokens, trần tối đa 1536 tokens.

## Implementation Steps
1. Viết script `scripts/ai/qwen/build_real_corpus_story_sft_v3.py`:
   - Nạp các mẫu chất lượng cao từ `tools/nmt-onnx/dataset_full_zh_vi/train.jsonl` và trích xuất các đoạn văn từ 9 bộ tiểu thuyết `tools/Test model/`.
   - Phân loại chính xác 3 nhóm: Trung thuần, Trung lẫn tên ngoại (Anime/Western/Gaming), và Anchor Replay.
   - Chạy qua Bộ lọc kiểm duyệt 4 tầng.
   - Tự động sinh `### GLOSSARY:` cho 40% số mẫu và xác minh tính hiện diện 100%.
2. Phân chia tập dữ liệu thành `train_story_sft_v3_20k.jsonl` (18,000 mẫu) và `val_story_sft_v3_2k.jsonl` (2,000 mẫu).
3. Viết script kiểm tra kiểm toán `scripts/ai/qwen/audit_dataset_v3_quality.py`:
   - Thống kê tỷ lệ từ vựng duy nhất (Vocabulary Richness).
   - Kiểm tra 0% template trùng lặp.
   - Kiểm tra 100% tuân thủ Glossary.
   - Đo đạc phân bổ token length theo tokenizer đã pruned 132,385 tokens.
4. Đóng gói và upload lên Kaggle Dataset `drducqy/legado-story-sft-50k-v2` (version 4).

## Files to Create/Modify
- `scripts/ai/qwen/build_real_corpus_story_sft_v3.py` - Trích xuất, xây dựng và lọc sạch tập dữ liệu v3.
- `scripts/ai/qwen/audit_dataset_v3_quality.py` - Script kiểm định chất lượng toàn diện của tập dữ liệu.
- `data/sft_v3/train_story_sft_v3_20k.jsonl` - 18,000 mẫu huấn luyện chuẩn ChatML.
- `data/sft_v3/val_story_sft_v3_2k.jsonl` - 2,000 mẫu kiểm định.

## Test Criteria
- [ ] 100% mẫu trong tập dữ liệu vượt qua Bộ lọc kiểm duyệt 4 tầng.
- [ ] Không còn bất kỳ câu nào thuộc 12 template câu cũ của bản v2.
- [ ] Độ phong phú từ vựng độc nhất (`len(set(tokens))`) tăng gấp $\ge 10$ lần so với bản v2.
- [ ] Đạt chuẩn 0% cặp dịch Anh -> Việt thuần túy.

---
Next Phase: [phase-02-collator-and-eos-hardening.md](file:///d:/Downloads/Archives/legado-with-MD3-main\legado-with-MD3-main/plans/261108-1045-qwen-story-finetune-v3-pipeline-hardening/phase-02-collator-and-eos-hardening.md)