# Plan: DrDucBook MiniRBT-h288 NER Fine-Tune v2 & Multi-Genre Relationship Graph Engine

Created: 2026-11-06T20:55:00+07:00
Updated: 2026-11-06T20:58:00+07:00
Status: 🟡 In Progress
Milestone: P186
Related Milestone: P185 (Foundation NER & INT8 Model)

## 1. Overview & Comprehensive Scope
Mở rộng toàn diện mô hình NER và Engine Đồ thị Quan hệ Xưng hô DrDucBook từ phạm vi đơn thể loại (Tiên hiệp/Cổ phong) sang **Đa bối cảnh toàn diện (Multi-Genre Omni-Context)**:
1. **Cổ đại / Tiên hiệp / Kiếm hiệp / Cung đình (Ancient / Xianxia / Wuxia / Imperial)**:
   - NER: Tông môn, Hoàng triều, Tiên phủ, Đan dược, Pháp bảo, Công pháp, Cảnh giới tu vi, Tên cổ trang.
   - Xưng hô & Quan hệ:
     - Tông môn: 师尊/徒儿, 师兄/师弟, 掌门/长老, 供奉...
     - Cung đình: 陛下/微臣, 圣上/草民, 娘娘/臣妾, 殿下, 奴才, 本宫...
     - Gia tộc: 父亲/孩儿, 老祖/晚辈, 兄长/贤弟, 表哥/表妹...
     - Giang hồ: 各下/在下, 前辈/晚辈, 道友, 掌柜/小二, 兄台/姑娘...
2. **Hiện đại / Đô thị / Khoa huyễn / Quân sự / Thương trường (Modern / Urban / Sci-Fi / Corporate)**:
   - NER: Tập đoàn, Công ty, Bệnh viện, Viện nghiên cứu, Trường học, Vũ khí quân sự/Mecha, Dị năng/Gen, Tên hiện đại.
   - Xưng hô & Quan hệ:
     - Thương trường & Công sở: 总裁/助理, 董事长/秘书, 老板/员工, 主管, 经理...
     - Gia đình hiện đại: 爸/妈 ↔ 儿子/女儿, 哥/弟/姐/妹, 老公/老婆, 男友/女友...
     - Trường học & Học thuật: 教授/院士, 老师/学生, 学长/学姐 ↔ 学弟/学妹, 室友...
     - Y tế / Quân sự / Pháp luật: 医生/患者, 长官/司令 ↔ 士兵, 警官, 探长, 律师...
3. **Tây phương / Ma pháp huyền ảo / Dị giới / Cthulhu (Western Fantasy / Magic / Nobility / Lovecraftian)**:
   - NER: Tên ngoại phương Tây (亚瑟, 罗兰, 爱丽丝, 克莱恩, 奥黛丽, 维克托...), Giáo hội (教廷, 裁判所), Kỵ sĩ đoàn (骑士团), Pháp sư tháp (魔法塔), Hội mạo hiểm giả, Ma trượng, Ma tinh, Thánh kiếm, Dược tề ma pháp, Cấm chú, Cấp bậc ma pháp/kỵ sĩ.
   - Xưng hô & Quan hệ:
     - Quý tộc: 陛下 (Your Majesty), 殿下 (Your Highness), 阁下 (Your Excellency), 公爵/伯爵/男爵 (Lord), 少爷/小姐 (Master/Lady), 执事/管家 (Butler), 侍从 (Squire)...
     - Tôn giáo & Thần bí: 教皇, 枢机主教, 圣子/圣女, 主教, 神父/牧师 ↔ 信徒/羔羊...
     - Học viện & Hội đồng: 导师/学徒, 团长/骑士, 会长/冒险者...
     - Khế ước & Dị tộc: 主人 ↔ 使魔/魔宠, 始祖/长老 ↔ 血奴 (Huyết tộc)...

---

## 2. Tech Stack & Runtime Budget
- **Base Model**: Checkpoint `models/drduc_minirbt_ner_v1` (hội tụ từ `hfl/minirbt-h288`, 12.3M params)
- **Dataset Pipeline**: Python 3.12, Hugging Face Transformers, Datasets, Tokenizers, Seqeval
- **Inference Runtime**: ONNX Runtime INT8 (kích thước $\le 12.5$ MB, độ trễ $\le 5$ ms/chunk trên thiết bị di động Android)
- **Domain & Database**: Room DB version 114 (`AiTranslationStoryEntity`, `AiTranslationStoryRelationship`, `StoryWikiCharacterGraph`, `StoryRelationshipCatalog`)
- **Ngôn ngữ**: Python (Training, Quantization, Evaluation) + Kotlin (Android Clean Architecture MVI)

---

## 3. Phases Breakdown

| Phase | Tên Giai Đoạn | Trọng Tâm Kỹ Thuật | Trạng Thái | Tiến Độ |
|:---:|---|---|:---:|:---:|
| **01** | Multi-Genre Golden Benchmark Set | Xây dựng bộ test ground-truth 3 bối cảnh (Cổ đại, Hiện đại, Tây phương): 150 mẫu NER + 75 cặp quan hệ | ⬜ Pending | 0% |
| **02** | Multi-Genre Expanded Dataset v2 | Sinh 40,000+ mẫu bao quát: Cổ phong, Đô thị hiện đại, Ma pháp tây phương, đối thoại xưng hô 3 thể loại | ⬜ Pending | 0% |
| **03** | MiniRBT-h288 Fine-Tune v2 | Huấn luyện tinh chỉnh v2 với label smoothing, warmup, balanced loss trên cả 9 nhãn và 3 bối cảnh | ⬜ Pending | 0% |
| **04** | Multi-Genre Relationship Engine Upgrade | Nâng cấp `StoryRelationshipCatalog` với 3 bộ ontology xưng hô (Ancient, Modern, Western) + Dialogue Turn Parser | ⬜ Pending | 0% |
| **05** | ONNX INT8 Export & Benchmark Comparison | Lượng tử hóa INT8 v2, đo đạc Before vs After trên Golden Multi-Genre Set & 3 batch tiểu thuyết thật | ⬜ Pending | 0% |
| **06** | Android Integration & Trinity Memory | Cập nhật Kotlin Engine, Unit tests, đồng bộ `project_progress.json` & Trinity Second Brain | ⬜ Pending | 0% |

---

## 4. Quick Commands
- Bắt đầu Phase 1: `/code phase-01`
- Kiểm tra tiến độ: `/next`
- Lưu trạng thái: `/save-brain`
