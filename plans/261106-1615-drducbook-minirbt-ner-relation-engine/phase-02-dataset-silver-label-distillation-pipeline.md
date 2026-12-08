# Phase 02: Dataset & Silver-Label Distillation Pipeline

Status: ⬜ Pending
Dependencies: Phase 01

## Objective
Xây dựng pipeline tự động thu thập ngữ liệu tiểu thuyết Trung - Việt và gán nhãn chất lượng cao (Silver-label Distillation) bằng LLM mạnh (Teacher model: DeepSeek V3 / Qwen 2.5 / Gemini 2.5) cho 50,000 trích đoạn:
1. Gán nhãn Token Classification (19 nhãn BIO) phủ trọn 9 danh mục `EntityCategory` của DrDucBook.
2. Gán nhãn Quan hệ nhân vật & xưng hô theo danh mục 13 quan hệ chuẩn của `StoryRelationshipCatalog`.
3. Kiểm định chất lượng tập dữ liệu, loại bỏ nhiễu và chia tập Train / Validation / Test (80 / 10 / 10).

## Requirements

### Functional
- [ ] Thiết kế schema nhãn chuẩn BIO-19:
  - `O`: Ký tự thông thường
  - `B-PER`, `I-PER`: Tên nhân vật Trung/cổ trang (PERSON)
  - `B-FOR`, `I-FOR`: Tên ngoại quốc/Tây âu/Nhật/Hàn (FOREIGN_NAME)
  - `B-FAC`, `I-FAC`: Thế lực, môn phái, tông môn, gia tộc (FACTION)
  - `B-LOC`, `I-LOC`: Địa danh, bản đồ, thế giới (LOCATION)
  - `B-RLM`, `I-RLM`: Cảnh giới, cấp bậc tu vi (REALM)
  - `B-SKI`, `I-SKI`: Công pháp, kỹ năng, chiêu thức (SKILL)
  - `B-ART`, `I-ART`: Pháp bảo, binh khí, vũ khí (WEAPON_ARTIFACT)
  - `B-ITM`, `I-ITM`: Vật phẩm, đan dược, linh thảo (ITEM_RESOURCE)
  - `B-TRM`, `I-TRM`: Thuật ngữ chung, khái niệm thế giới quan (GENERAL_TERM)
- [ ] Xây dựng schema quan hệ đi kèm:
  `{"source": "raw_person_1", "target": "raw_person_2", "relationship": "code", "appellation": "xưng hô"}`.
- [ ] Pipeline trích xuất văn bản từ các bộ truyện tiên hiệp/kiếm hiệp mẫu trong kho dữ liệu DrDucBook.
- [ ] Prompt distillation chặt chẽ, sinh output JSON có kiểm tra alignment từng ký tự (character offset span match).

### Non-Functional
- [ ] Tỷ lệ bao phủ nhãn (Entity Density): $\ge 3$ thực thể / đoạn văn 150 chữ Hán.
- [ ] Độ khớp chính xác ký tự (Span Alignment Rate): 100% nhãn gán phải có chuỗi ký tự khớp chính xác trong RAW text.

## Implementation Steps
1. [ ] Xây dựng script trích xuất 50,000 đoạn văn (độ dài 128 - 180 chữ Hán) từ các tác phẩm tiêu biểu (tiên hiệp, huyền huyễn, kiếm hiệp, đô thị, dị giới).
2. [ ] Thiết kế LLM Prompt gán nhãn JSON song song (NER + Relation).
3. [ ] Xây dựng bộ parser chuyển đổi từ JSON Span -> Token BIO mapping theo Tokenizer của `hfl/minirbt-h288`.
4. [ ] Viết validation test kiểm tra tính toàn vẹn của dataset: không có nhãn I mồ côi (I-XXX mà không có B-XXX), kiểm tra tokenization subword alignment.
5. [ ] Lưu trữ dataset dạng HuggingFace Datasets / JSONL chuẩn nén.

## Files to Create/Modify
- `scripts/ai/ner/prepare_corpus.py` - Trích xuất corpus từ kho sách.
- `scripts/ai/ner/distill_silver_labels.py` - Pipeline sinh nhãn bằng Teacher LLM.
- `scripts/ai/ner/convert_to_bio.py` - Chuyển đổi Spans sang BIO Token sequence tương thích MiniRBT Tokenizer.
- `data/ner/drduc_ner_schema.json` - Schema định nghĩa nhãn và quan hệ.

## Test Criteria
- [ ] Tập train đạt tối thiểu 40,000 mẫu, validation 5,000 mẫu, test 5,000 mẫu.
- [ ] 100% mẫu vượt qua bài kiểm tra BIO sequence validity (không có invalid transition).

---
Next Phase: [Phase 03 - MiniRBT 9-Category NER Model Training](phase-03-minirbt-9category-ner-model-training.md)
