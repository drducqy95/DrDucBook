# Phase 02: Multi-Task Story Corpus Architecture (Pipeline Cứng, Bộ Nhớ Dịch, Đa Thế Giới Quan & Đồng Nhân)

Status: ⬜ Pending
Dependencies: Phase 01

---

## 1. Objective & Design Philosophy
Xây dựng, chuẩn hóa và đóng gói bộ dữ liệu huấn luyện đa nhiệm **50.000 mẫu Supervised Fine-Tuning (SFT)** chuyên sâu bậc nhất cho tiểu thuyết mạng Trung - Việt và Anh - Việt. Bộ dữ liệu được thiết kế theo 3 trụ cột kỹ thuật khắt khe:

1. **Pipeline cứng & Kết nối Bộ nhớ dịch:** Ép 100% định dạng khuôn mẫu của `LocalAiTranslationPrompt.kt`, tích hợp chặt chẽ với hệ thống bóc tách thực thể `DrDucNerOnnxEngine` (MiniRBT-h288 v2) và bảng quan hệ `StoryRelationshipCatalog`, bảo đảm output tinh sạch không tạp niệm, bảo toàn 1:1 số đoạn văn.
2. **Bao phủ rộng, đủ, chính xác:** Tuyển chọn từ kho tiểu thuyết kinh điển đa thể loại, áp dụng 6 tầng lọc nhiễu tự động (loại bỏ watermark, text rác OCR, câu cụt, tỷ lệ độ dài bất thường).
3. **Ma trận Xưng hô ngữ cảnh, Tên riêng chồng lấn, Đa thế giới quan & Đồng nhân:** Xử lý triệt để các bài toán khó nhất của dịch tiểu thuyết (từ đồng âm dị nghĩa, tên lồng nhau, chuyển dịch xưng hô theo biến cố, và phiên âm đồng nhân Anime/Marvel/Harry Potter).

---

## 2. Trụ Cột 1: Pipeline Cứng & Kết Nối Bộ Nhớ Dịch (Translation Memory Grounding)

### 2.1. Khuôn Mẫu Pipeline Bất Biến (Rigid Prompt Schema)
Mọi mẫu huấn luyện đều phải khớp chính xác 100% với cấu trúc được tạo ra bởi `LocalAiTranslationPrompt.buildSystemPrompt()` và `LocalAiTranslationPrompt.buildUserPrompt()` trong Android app:

```json
{
  "messages": [
    {
      "role": "system",
      "content": "Expert literary translator into Vietnamese.\nRules:\n1. Names: All Chinese person/place names MUST be transliterated into standard Sino-Vietnamese (Hán-Việt, e.g. 崔桂英→Thôi Quế Anh, 李伟汉→Lý Vĩ Hán). NEVER use English Pinyin (Cui Guiying/Li Weihan).\n2. Pronouns: Use natural Vietnamese pronouns suited to context (hắn/gã/nàng/cô ấy/ta/ngươi).\n3. Layout: Keep EXACT paragraph count. Output ONLY translation text without notes.\nStyle: {genreStyle}"
    },
    {
      "role": "user",
      "content": "[Prior context, do NOT translate]:\n{priorContext}\n\nGlossary:\n{original_1} => {translation_1}\n{original_2} => {translation_2}\n\nTranslate into Vietnamese (翻译为流畅越南语，人名使用标准汉越音，禁止拼音). {N} paragraphs. Only output translation:\n\n{sourceText}"
    },
    {
      "role": "assistant",
      "content": "{translatedText}"
    }
  ]
}
```

### 2.2. Kết Nối Với Bộ Nhớ Dịch (Glossary Enforcement)
- **Nguồn sinh Glossary:** Mô phỏng luồng runtime thực tế của Legado:
  1. `DrDucNerOnnxEngine` bóc tách thực thể tiếng Trung trong `sourceText` (19 BIO labels, 9 danh mục: Nhân vật, Tông môn, Địa danh, Công pháp, Cảnh giới, Pháp bảo...).
  2. Bảng tra cứu `AiTranslationStoryEntity` hoặc `translation_dictionary.json` cung cấp từ dịch Hán Việt tương ứng.
  3. Ghim vào phần `Glossary:`.
- **Luật Tối Thượng (Hard Constraint):** Trong `translatedText` của Assistant, **BẮT BUỘC 100%** các từ dịch chỉ định trong Glossary phải xuất hiện đúng vị trí ngữ cảnh tương ứng, không được phép thay thế bằng pinyin, dịch nghĩa đen, hay từ đồng nghĩa.
- **Bảo Toàn Số Đoạn (Paragraph Integrity):** Nếu `sourceText` có $N$ đoạn văn tách nhau bằng `\n\n`, `translatedText` **bắt buộc phải có đúng $N$ đoạn văn**. Không được gộp đoạn, không được nuốt đoạn.
- **Loại Bỏ Hoàn Toàn Tạp Niệm (Zero Hallucination):** Tuyệt đối cấm sinh thêm lời chào, câu dẫn dắt ("Dưới đây là bản dịch..."), ghi chú dịch giả (Translator's Note - TN), hoặc giữ lại chữ Hán/tiếng Anh chưa dịch.

---

## 3. Trụ Cột 2: Quy Mô & Chiến Lược Bao Phủ Dữ Liệu Rộng - Đủ - Chính Xác

### 3.1. Phân Bổ Tỷ Trọng 50.000 Mẫu

| Nhóm Dữ Liệu | Thể Loại / Tác Vụ | Quy Mô | Tỷ Lệ | Trọng Tâm Đảm Bảo |
|---|---|---|---|---|
| **Nhóm A: Trung - Việt (Zh-Vi)** | Tiên hiệp, Kiếm hiệp, Huyền huyễn, Cổ phong | 20.000 | 40% | Hán Việt chuẩn, xưng hô tôn ti, khí chất trầm hùng |
| **Nhóm B: Đồng Nhân & Xuyên Không** | Đồng nhân Anime, Marvel, Harry Potter, Game | 7.000 | 14% | Khớp tên nhân vật gốc, phiên âm quốc tế chuẩn theo Glossary |
| **Nhóm C: Tây Phương Huyễn Tưởng** | Western Fantasy, D&D, LitRPG, Sci-Fi (En-Vi & Zh-Vi) | 13.000 | 26% | Câu văn thoát ý, xưng hô hiệp sĩ/quý tộc, thuật ngữ ma pháp |
| **Nhóm D: Đô Thị, Dị Năng & Mạt Thế** | Hiện đại, Trọng sinh, Mạt thế Zombie, Cyberpunk | 5.000 | 10% | Xưng hô đời thường, tự nhiên, nhịp điệu dồn dập |
| **Nhóm E: Trau Chuốt QuickTranslator (QT)** | Sửa lỗi đảo ngữ "của", ngữ pháp ngược | 2.500 | 5% | Chuyển từ QT thô ráp thành câu văn mượt mà |
| **Nhóm F: Story Memory Strict JSON** | Bóc tách Timeline, Quan hệ nhân vật theo Room DB | 2.500 | 5% | 100% parse được vào cơ sở dữ liệu Legado |

### 3.2. 6 Tầng Lọc Sạch Dữ Liệu (Heuristic Data Cleaning Filters)
1. **Lọc Watermark nguồn web:** Xóa bỏ toàn bộ chuỗi ký tự nhận diện của các website: `uukanshu`, `qidian`, `faloo`, `truyenfull`, `tangthuvien`, `truyenyy`, "cầu hoa tươi", "cầu nguyệt phiếu".
2. **Lọc Tỷ lệ Độ dài (Length Ratio Filter):**
   - Hướng Zh $\to$ Vi: Giữ các mẫu có tỷ lệ $\frac{\text{len}(Vi)}{\text{len}(Zh)} \in [1.2, 2.3]$.
   - Hướng En $\to$ Vi: Giữ các mẫu có tỷ lệ $\frac{\text{len}(Vi)}{\text{len}(En)} \in [0.85, 1.35]$.
3. **Lọc Cấu trúc Đoạn (Paragraph Consistency Filter):** Loại bỏ mẫu nếu số đoạn văn bản dịch $\neq$ số đoạn văn bản nguồn.
4. **Lọc Toàn vẹn Glossary (Glossary Completeness Filter):** Quét kiểm tra chuỗi, nếu có bất kỳ thực thể dịch nào trong `Glossary:` vắng mặt trong target $\to$ Loại bỏ ngay.
5. **Lọc Rác Dịch Máy Cũ:** Loại bỏ các mẫu chứa tàn dư Vietphrase thô chưa dịch (chứa dấu ngoặc đơn `{...}` hoặc dấu gạch chéo `/`).
6. **Lọc Trùng Lặp (Deduplication via MinHash LSH):** Đảm bảo tính đa dạng ngữ liệu, không bị trùng lặp các đoạn văn mô tả lặp lại.

---

## 4. Trụ Cột 3: Ngữ Cảnh Xưng Hô, Tên Riêng Chồng Lấn, Đa Thế Giới Quan & Đồng Nhân

### 4.1. Ma Trận Xưng Hô Ngữ Cảnh Đa Tầng (Contextual Pronoun Matrix)
Huấn luyện mô hình nắm bắt ngữ cảnh từ `[Prior context]` để chọn cặp đại từ chính xác:

```
[Bối Cảnh Tiên Hiệp / Cổ Phong]
├── Sư Đồ: Sư tôn / Vi sư ⟷ Đồ nhi / Đệ tử
├── Môn Phái: Chưởng môn / Trưởng lão ⟷ Đệ tử / Chấp sự
├── Đạo Lữ: Chàng / Nàng ⟷ Phu quân / Nàng / Nàng ấy
├── Bằng Hữu Ngang Hàng: Huynh / Đệ ⟷ Hiền đệ / Huynh đài ⟷ Đạo hữu
├── Kẻ Thù / Khiêu Chiến: Bản tọa / Lão phu ⟷ Lũ tiểu bối / Nghiệt súc ⟷ Ngươi / Ta

[Bối Cảnh Tây Phương Huyễn Tưởng & Quý Tộc]
├── Quân Thần: Bệ hạ / Điện hạ ⟷ Thần / Kỵ sĩ hèn mọn này
├── Quý Tộc / Chủ Tớ: Đại nhân ⟷ Tiểu nhân / Thuộc hạ
├── Phiêu Lưu Giả: Ta / Ngươi ⟷ Cậu / Tớ ⟷ Anh bạn

[Biến Chuyển Xưng Hô Động Theo Cốt Truyện (Dynamic Shift)]
├── Gặp mặt ban đầu (Xa cách): Các hạ ⟷ Tại hạ
├── Sau khi kết nghĩa (Thân tình): Đại ca ⟷ Hiền đệ
└── Khi phản bội (Thù hận): Lão tặc / Cẩu tặc ⟷ Nghiệt đồ
```

### 4.2. Xử Lý Tên Riêng Chồng Lấn & Nhập Nhằng (Overlapping & Polysemic Entities)
Đưa vào **2.000 mẫu đối kháng (Adversarial Hard Negatives)** để giải quyết triệt để 3 loại bẫy ngữ nghĩa:

1. **Từ Đồng Âm Dị Nghĩa (Tên riêng vs Từ thông dụng):**
   - *Case 1 (Có trong Glossary):* `Glossary: 白云 => Bạch Vân (Nhân vật)`  
     $\to$ `白云真人走了过来` dịch là: *"Bạch Vân chân nhân bước tới"*.
   - *Case 2 (Không có trong Glossary):* `天空中飘着几朵白云`  
     $\to$ Dịch đúng nghĩa tự nhiên: *"Trên bầu trời bay lượn vài đám mây trắng"* (KHÔNG được dịch thành "vài đám Bạch Vân").
2. **Tên Lồng Nhau (Substring Inclusion):**
   - `萧炎` (Tiêu Viêm) nằm trong `萧炎哥哥` $\to$ Huấn luyện mô hình dịch mượt thành *"anh Tiêu Viêm"* hoặc *"Tiêu Viêm ca ca"*, không bị ngắt ngữ ngớ ngẩn (*"Tiêu Viêm anh"*).
   - `药老` (Dược Lão) và `药尘` (Dược Trần - tên thật) $\to$ Model phân biệt được ngữ cảnh gọi thân mật vs xưng hô chính thức.
3. **Thực Thể Đa Danh Xưng (Aliases):**
   - Một nhân vật có nhiều tên: `Tần Vũ` = `Lưu Tinh` (Sát thủ) = `Lan Thúc đệ tử`.
   - Glossary ghim bí danh nào thì trong đoạn văn đó dịch đúng bí danh đó.

### 4.3. Đa Thế Giới Quan (Multi-Worldview Taxonomy)

```mermaid
mindmap
  root((5 Hệ Thống Thế Giới Quan))
    Tiên Hiệp & Tu Chân
      Cảnh Giới: Luyện Khí, Trúc Cơ, Kim Đan, Nguyên Anh, Hóa Thần
      Bảo Vật: Trữ vật giới chỉ, Pháp bảo, Linh đan, Trận pháp
      Tư Duy: Nghịch thiên cải mệnh, Đạo tâm, Thiên kiếp
    Võ Hiệp Cổ Điển
      Hệ Thống: Nhâm Đốc nhị mạch, Đan điền khí hải, Khinh công
      Môn Phái: Thiếu Lâm, Võ Đang, Nga Mi, Cái Bang
      Văn Phong: Trượng nghĩa giang hồ, Ân oán tình thù
    Tây Phương Huyễn Tưởng
      Hệ Thống: Ma pháp hoàn (Tier 1-9), Mana, Chiến khí
      Giai Tầng: Thánh kỵ sĩ, Ma đạo sư, Đại công tước, Long tộc
      Phong Cách: Sử thi hoành tráng, Lời thề danh dự
    Khoa Huyễn & Mạt Thế
      Hệ Thống: Gen tiến hóa cấp bậc, Cơ giáp (Mech), Năng lượng tinh thể
      Bối Cảnh: Chiến hạm vũ trụ, Trí tuệ nhân tạo, Virus Zombie
      Nhịp Điệu: Dồn dập, Thực dụng, Tàn khốc
    Đồng Nhân Đa Vũ Trụ
      Anime/Manga: Naruto, One Piece, Bleach, Hunter x Hunter
      Comics/Movie: Marvel, DC, Harry Potter, Cthulhu
      Game: Genshin, LoL, DOTA, King of Glory
```

### 4.4. Chuyên Đề Tiểu Thuyết Đồng Nhân (Fanfiction & Cross-IP Entities)
Tiểu thuyết đồng nhân là nơi tập trung các lỗi dịch nặng nề nhất do sự lai căng giữa chữ Hán và tên gốc Nhật/Anh. Tập dữ liệu xây dựng **7.000 mẫu chuyên biệt** với quy tắc ghim chặt chẽ:

* **Đồng nhân Anime Nhật Bản:**
  ```text
  Glossary:
  佐助 => Sasuke
  鸣人 => Naruto
  写轮眼 => Sharingan
  木叶村 => Làng Lá
  卡卡西 => Kakashi
  纲手 => Tsunade
  白胡子 => Râu Trắng
  草帽一伙 => Băng Mũ Rơm
  ```
  $\to$ *Đoạn gốc:* `卡卡西看着佐助眼中开启的单勾玉写轮眼，心中微微一震。`  
  $\to$ *Bản dịch:* `Kakashi nhìn thấy Sharingan một phẩy vừa thức tỉnh trong mắt Sasuke, trong lòng không khỏi khẽ chấn động.`
* **Đồng nhân Harry Potter / Marvel phương Tây:**
  ```text
  Glossary:
  哈利·波特 => Harry Potter
  邓布利多 => Dumbledore
  格兰芬多 => Gryffindor
  托尼·斯塔克 => Tony Stark
  神盾局 => S.H.I.E.L.D.
  ```
  $\to$ *Bản dịch:* Tuyệt đối không phiên âm Hán Việt thô (*"Cáp Lợi Ba Đặc"*, *"Đặng Bố Lợi Đa"*), mà xuất thẳng tên chuẩn quốc tế quen thuộc với độc giả Việt Nam.

---

## 5. Quy Trình Sản Xuất Dataset (Production Pipeline)

```mermaid
flowchart TD
    A["Raw Multilingual Corpus<br/>Kho truyện Zh & En chất lượng cao"] --> B["Tầng 1: Lọc Watermark & Text Rác Web"]
    B --> C["Tầng 2: Bóc tách Entity bằng MiniRBT NER v2"]
    C --> D["Tầng 3: Tự Động Sinh Glossary & Anchor Injection"]
    D --> E["Tầng 4: Ghép Khung Prompt Chuẩn LocalAiTranslationPrompt"]
    E --> F["Tầng 5: Kiểm Duyệt Mẫu Đối Kháng & Đa Ngữ Cảnh Xưng Hô"]
    F --> G["Tầng 6: Thẩm Định 1:1 Paragraph Integrity & Deduplication"]
    G --> H["Bộ Dataset Hoàn Thiện 50.000 Mẫu<br/>train_story_sft_50k.jsonl"]
    H --> I["Tải lên Private Kaggle Dataset<br/>drducqy/legado-story-sft-50k"]
```

---

## 6. Files to Create/Modify
- `scripts/ai/qwen/build_multi_language_story_sft.py` - Pipeline chính sinh 50k mẫu đa thế giới quan
- `scripts/ai/qwen/inject_adversarial_glossary.py` - Kịch bản tạo mẫu đối kháng từ đồng âm & tên lồng nhau
- `scripts/ai/qwen/verify_pipeline_adherence.py` - Bộ test kiểm định 100% độ tuân thủ pipeline của App
- `data/sft/sample_preview_multi_worldview.jsonl` - 200 mẫu đại diện cho 5 thế giới quan và đồng nhân

---

## 7. Test Criteria
- [ ] Tập dữ liệu đạt chính xác 50.000 mẫu JSONL hợp lệ, phân bổ đúng tỷ lệ 5 nhóm thể loại.
- [ ] 100% mẫu tuân thủ tuyệt đối cấu trúc của `LocalAiTranslationPrompt.kt`.
- [ ] Tỷ lệ tuân thủ Glossary trong tập Validation đạt $\ge 99.8\%$.
- [ ] 100% mẫu bảo toàn đúng số lượng đoạn văn giữa Input và Output.
- [ ] Nhận diện và dịch chính xác 100% các thực thể đồng nhân mẫu (Sasuke, Sharingan, Dumbledore, Tony Stark) theo Glossary.
