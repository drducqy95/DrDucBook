# Phase 01: Vbook NER Decompilation & Algorithmic Audit

Status: ⬜ Pending
Dependencies: None

## Objective
Khảo sát, giải mã và phân tích sâu cơ chế hoạt động của model NER trong Vbook (vBook 1.1.5 và vBook 1.1.8 mới nhất):
1. Cấu trúc model `ner.mnn` (3.88MB), `config.json`, `vocab.txt` (21,128 tokens).
2. Binary native `libmnnner.so` và JNI interface `com.reader.ner.NerModelNative`.
3. Thuật toán phân đoạn câu trượt (Sliding Window, max_len=192), ngưỡng phân loại (`threshold_name=0.7`, `threshold_term=0.5`), cơ chế gom cụm BIO và bộ lọc rác (frequency $\ge 3$, word length 2-6 ký tự, skip list).
4. Xác định các điểm nghẽn và hạn chế làm căn cứ thiết kế model DrDucBook vượt trội.

## Requirements

### Functional
- [ ] Bóc tách và dịch ngược mã máy của `libmnnner.so` (arm64-v8a) để hiểu chính xác pipeline input/output của hàm native `run([I[III)[F`.
- [ ] Phân tích mã nguồn Kotlin/Java của `com.reader.ner` và màn hình quét Auto NER (`translate_qt_auto_ner`).
- [ ] Lập biểu đồ luồng dữ liệu (Dataflow Diagram) từ text thô -> Tokenizer -> Model -> Logits -> Softmax -> BIO entity merger -> QuickTranslator dictionary.

### Non-Functional
- [ ] Độ chính xác giải mã: 100% tài liệu hóa các tham số và hằng số của Vbook.
- [ ] An toàn: Chỉ đọc và phân tích mã decompiled phục vụ tương thích kỹ thuật, không phụ thuộc vào code đóng của bên thứ 3.

## Implementation Steps
1. [ ] Script trích xuất và phân tích tensor shapes, weight quantization của `tools/Vbook/ner_model/ner.mnn` bằng MNN Python / Flatbuffers inspector.
2. [ ] Disassemble chi tiết các hàm native trong `libmnnner.so`: `load`, `run`, `isLoaded`, `release`.
3. [ ] Tài liệu hóa thuật toán sliding window và cơ chế phân phối từ khóa vào từ điển QuickTranslator (`qt_name_general`, `qt_vp_general`).
4. [ ] Lập báo cáo đối chiếu chi tiết giữa 4 nhãn của Vbook và 9 danh mục của DrDucBook.

## Files to Create/Modify
- `docs/specs/vbook_ner_architecture_audit.md` - Tài liệu phân tích kỹ thuật kiến trúc NER của Vbook.
- `tools/ner/inspect_vbook_mnn.py` - Script kiểm tra trọng số và kiến trúc của model `ner.mnn`.

## Test Criteria
- [ ] Xác định rõ 100% shape tensor input (`input_ids`, `attention_mask`) và output (`logits` $[1, seq, 9]$).
- [ ] Khẳng định sự tương đồng cấu trúc giữa `ner.mnn` và `hfl/minirbt-h288`.

---
Next Phase: [Phase 02 - Dataset & Silver-Label Distillation Pipeline](phase-02-dataset-silver-label-distillation-pipeline.md)
