# Vbook NER Architecture & Algorithmic Audit Specification

Tài liệu kiểm định và giải mã kỹ thuật toàn diện về mô hình và thuật toán bóc tách thực thể (Named Entity Recognition - NER) trong hệ sinh thái Vbook (vBook 1.1.5 và vBook 1.1.8).

---

## 1. Bản chất & Cấu trúc Model NER Vbook

### 1.1. Tập tin phân phối trong app
| File | Đường dẫn | Dung lượng | Mô tả kỹ thuật |
|---|---|---|---|
| `ner.mnn` | `tools/Vbook/ner_model/ner.mnn` | 3,879,632 bytes (~3.70 MB) | Model Alibaba MNN FlatBuffers, lượng tử hóa 8-bit weight-only |
| `config.json` | `tools/Vbook/ner_model/config.json` | 180 bytes | Cấu hình nhãn BIO, sequence length và thresholds |
| `vocab.txt` | `tools/Vbook/ner_model/vocab.txt` | 109,540 bytes | 21,128 tokens WordPiece (chuẩn BERT/RoBERTa tiếng Trung) |
| `libmnnner.so` | `lib/arm64-v8a/libmnnner.so` | 50,816 bytes | Thư viện C++ JNI bridge giao tiếp Android ART và MNN Runtime |
| `libMNN.so` | `lib/arm64-v8a/libMNN.so` | 2,752,384 bytes | Alibaba MNN Core Inference Engine |

### 1.2. Xác thực kiến trúc mạng
Qua trích xuất các layer normalization và tensor names:
- `/emb_ln/LayerNormalization_output_0`
- 6 Transformer Encoder Blocks: `/ln1.0` - `/ln2.0` đến `/ln1.5` - `/ln2.5`
- Tensors đầu vào: `input_ids` ($[1, S]$), `attention_mask` ($[1, S]$)
- Tensors đầu ra: `logits` ($[1, S, 9]$)
- Hidden dimension: $D = 288$
- Attention heads: $H = 6$
- Intermediate feed-forward: $I = 1152$
- **Kết luận**: Model Vbook chính là **`hfl/minirbt-h288`** (12.3M tham số) được fine-tune với Token Classification Head 9 classes và export qua MNN converter.

---

## 2. JNI Interface & Native Execution

Interface trong DEX (`com.reader.ner.NerModelNative`):
```java
package com.reader.ner;

public class NerModelNative {
    // Nạp model từ đường dẫn file trên bộ nhớ trong
    public native boolean load(String modelPath, int numThreads);
    
    // Kiểm tra trạng thái sẵn sàng của session
    public native boolean isLoaded();
    
    // Số nhãn output (trả về 9)
    public native int numLabels();
    
    // Suy luận theo batch/sequence
    public native float[] run(int[] inputIds, int[] attentionMask, int batchSize, int seqLen);
    
    // Giải phóng bộ nhớ C++ RuntimeManager và Module
    public native void release();
    
    // Lấy thông báo lỗi gần nhất
    public native String lastError();
}
```

---

## 3. Thuật toán quét NER & Phân loại của Vbook

```mermaid
flowchart TD
    Raw[Văn bản chương truyện] --> Split[Sliding Window Splitter<br/>cắt theo dấu câu, max_len <= 192]
    Split --> Tok[WordPiece Tokenizer<br/>vocab.txt: 21,128 tokens]
    Tok --> Inp["input_ids & attention_mask<br/>(thêm CLS 101 và SEP 102)"]
    Inp --> MNN["NerModelNative.run()<br/>MNN 8-bit Engine (< 5ms)"]
    MNN --> Logits["Logits [1, seq_len, 9]"]
    Logits --> Softmax["Softmax tính xác suất"]
    Softmax --> BIO{"BIO Entity Merger & Threshold Check"}
    BIO -- "P(PER, LOC, ORG) >= 0.7" --> NameEntities[PER / LOC / ORG]
    BIO -- "P(TERM) >= 0.5" --> TermEntities[TERM]
    NameEntities --> Filter["Bộ lọc rác:<br/>1. Độ dài 2-6 ký tự<br/>2. Tần suất >= 3 lần<br/>3. Lọc qua ner_skip_list"]
    TermEntities --> Filter
    Filter --> Dict["Từ điển QuickTranslator:<br/>PER -> Name.txt<br/>TERM -> Vietphrase.txt"]
```

### 3.1. Phân đoạn trượt (Sliding Window)
- Giới hạn độ dài: `max_len = 192` (clamped từ 8 đến 512).
- Thuật toán duyệt văn bản:
  - Cắt câu theo ranh giới câu tự nhiên `。！？!?\n`.
  - Nếu câu quá dài $> 190$ ký tự, cắt cứng ở ký tự 190 để chừa 2 vị trí cho token `[CLS]` ở đầu và `[SEP]` ở cuối.

### 3.2. Ngưỡng phân loại & Gom cụm BIO
9 nhãn trong `config.json`:
- `0: O`: Không phải thực thể.
- `1: B-PER`, `2: I-PER`: Bắt đầu và phần tiếp của Tên người.
- `3: B-LOC`, `4: I-LOC`: Bắt đầu và phần tiếp của Địa danh.
- `5: B-ORG`, `6: I-ORG`: Bắt đầu và phần tiếp của Thế lực/Tổ chức/Tông môn.
- `7: B-TERM`, `8: I-TERM`: Bắt đầu và phần tiếp của Thuật ngữ/Công pháp/Pháp bảo.

Ngưỡng kích hoạt:
$$\text{Threshold}_{\text{name}} = 0.70 \quad (\text{dùng cho PER, LOC, ORG})$$
$$\text{Threshold}_{\text{term}} = 0.50 \quad (\text{dùng cho TERM})$$

### 3.3. Hậu xử lý & Lọc rác
1. **Lọc độ dài**: Loại bỏ các chuỗi $< 2$ ký tự hoặc $> 6$ ký tự.
2. **Lọc tần suất**: Chỉ giữ lại thực thể có số lần xuất hiện trong dải chương quét $\ge 3$ lần.
3. **Danh sách loại trừ (`ner_skip_list`)**: Lọc các đại từ nhân xưng thông dụng (ta, hắn, nàng, ngươi...), các động từ/hư từ tiếng Trung thường bị mô hình nhận nhầm.
4. **Phân phối từ điển**:
   - `PER`, `LOC`, `ORG` $\to$ Đưa vào từ điển Tên riêng (`Name.txt`, viết hoa Hán Việt).
   - `TERM` $\to$ Đưa vào từ điển Cụm từ (`Vietphrase.txt`).

---

## 4. Hạn chế cốt tử của Vbook đối với nhu cầu DrDucBook

1. **Phân loại quá nông (Coarse-grained)**:
   - Vbook chỉ có 4 nhóm: `PER`, `LOC`, `ORG`, `TERM`.
   - Toàn bộ cảnh giới tu vi (Đại Thừa, Hóa Thần...), công pháp chiêu thức (Phật Nộ Hỏa Liên...), pháp bảo binh khí (Huyền Trọng Thước...), đan dược linh thảo (Tụ Khí Đan...) đều bị gom chung thành một nhãn `TERM` duy nhất, không thể hiển thị chuyên biệt trên giao diện World Building hay phân cấp sức mạnh của truyện.
2. **Hoàn toàn thiếu vắng module Trích xuất Quan hệ (Relation Extraction)**:
   - Mô hình chỉ tìm ra danh sách thực thể rời rạc. Không thể phân biệt Tiêu Viêm và Dược Lão có quan hệ Thầy trò, Tiêu Viêm và Nạp Lan Yên Nhiên là Kẻ thù, hay Tiêu Viêm và Huân Nhi là Đạo lữ.
3. **Không xây dựng được Đồ thị Xưng hô (Appellations Graph)**:
   - Thiếu năng lực gán danh xưng đối ứng 2 chiều (Sư tôn ↔ Đồ nhi, Huynh ↔ Muội, Lão tặc ↔ Ngươi). Do đó không hỗ trợ được bộ dịch AI / QuickTranslator xưng hô chuẩn xác theo vai vế ngữ cảnh.

---

## 5. Kiến trúc Đề xuất Vượt trội của DrDucBook (`hfl/minirbt-h288`)

Để giải quyết triệt để các hạn chế trên, DrDucBook sẽ:
1. Giữ nguyên kiến trúc foundation siêu nhẹ `hfl/minirbt-h288` (12.3M params, 6 layers, hidden 288) để đạt tốc độ $< 5$ms trên mobile.
2. Mở rộng Token Classification Head từ 9 nhãn lên **19 nhãn BIO** phủ trọn 9 danh mục của `EntityCategory`:
   - `PERSON`, `FOREIGN_NAME`, `FACTION`, `LOCATION`, `REALM`, `SKILL`, `WEAPON_ARTIFACT`, `ITEM_RESOURCE`, `GENERAL_TERM`.
3. Tích hợp Two-tier Relation Extractor + `StoryRelationshipCatalog` để tự động dựng **StoryWikiCharacterGraph** và gán cặp xưng hô 2 chiều.
4. Triển khai qua `ai.onnxruntime:onnxruntime-android:1.27.0` (INT8 Quantization, dung lượng ~12MB, không cần compile C++ native JNI phức tạp).
