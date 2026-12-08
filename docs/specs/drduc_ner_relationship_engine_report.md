# Báo Cáo Kỹ Thuật Toàn Diện: DrDucBook MiniRBT-h288 NER & Honorific Relationship Engine

## 1. Tổng Quan & Mục Tiêu Dự Án
Dự án được xây dựng nhằm giải quyết 2 nhiệm vụ cốt lõi:
1. **Bóc tách thực thể chuyên sâu (Named Entity Recognition - NER)**: Quét nhận diện tự động toàn bộ 9 danh mục thực thể tiểu thuyết mà DrDucBook đang hỗ trợ (`PERSON`, `FACTION`, `LOCATION`, `REALM`, `SKILL`, `WEAPON_ARTIFACT`, `ITEM_RESOURCE`, `FOREIGN_NAME`, `GENERAL_TERM`) thay vì chỉ 4 danh mục thô sơ như của Vbook.
2. **Khai phá quan hệ & Đồ thị xưng hô động (Relationship & Honorifics Graph)**: Phân tích tương tác giữa các thực thể, gán quan hệ hai chiều kèm cặp xưng hô đối ứng (như *Thầy trò: Sư tôn ↔ Đồ nhi*, *Đạo lữ: Phu quân ↔ Nương tử*) và tự động cập nhật vào `StoryWikiCharacterGraph`.
3. **Triển khai di động siêu nhẹ (Mobile-First Native ONNX)**: Tối ưu mô hình đạt footprint $< 15$ MB (đạt được **11.89 MB** sau lượng tử hóa INT8 Dynamic), độ trễ $< 5$ ms/câu, tích hợp trực tiếp qua ONNX Runtime Android `1.27.0`.

---

## 2. Kết Quả Decompilation & Audit Thuật Toán NER Của Vbook
Qua quá trình giải mã bytecode DEX (`classes3.dex`), thư viện native `libmnnner.so` và mô hình `ner.mnn` từ `vBook_1.1.8.apk`, hệ thống đã làm rõ:
- **Bản chất mô hình Vbook**: Thực chất là mô hình `hfl/minirbt-h288` (12.3M tham số, 6 layers Transformer, hidden dimension 288, 6 attention heads, intermediate size 1152, vocab size 21,128 tokens) được chuyển đổi sang MNN engine.
- **Tập nhãn thô của Vbook**: Chỉ có 4 danh mục thô:
  1. `PER` (Nhân vật)
  2. `LOC` (Địa danh)
  3. `ORG` (Tổ chức)
  4. `TERM` (Thuật ngữ gom chung)
- **Hạn chế nghiêm trọng**:
  - Không thể phân biệt Cảnh giới (`REALM`), Công pháp/Chiêu thức (`SKILL`), Pháp bảo (`WEAPON_ARTIFACT`), Đan dược/Vật phẩm (`ITEM_RESOURCE`), và Tên ngoại quốc (`FOREIGN_NAME`).
  - Hoàn toàn không có module Relation Extraction, không nhận diện được quan hệ giữa các nhân vật và không xây dựng được đồ thị xưng hô.
- **Thuật toán quét Vbook**:
  - Sliding Window: `max_len = 192` tokens.
  - Ngưỡng kích hoạt: `threshold_name = 0.70`, `threshold_term = 0.50`.
  - Hậu xử lý: Lọc `ner_skip_list`, yêu cầu tần suất $\ge 3$ trước khi phân phối vào từ điển Quick Translator (`qt_name_general`, `qt_vp_general`).

---

## 3. Kiến Trúc & Cải Tiến Của DrDucBook NER Engine

### 3.1. Hệ Thống 19 Nhãn BIO & 9 Danh Mục Chuẩn
DrDucBook nâng cấp tập nhãn lên 19 BIO labels, bao phủ trọn vẹn 9 phân loại của `EntityCategory`:

| STT | Mã BIO | Tên Danh Mục | `EntityCategory` Enum | Ngưỡng Tự Động |
|:---:|:---|:---|:---|:---:|
| 1 | `O` | Ngoài thực thể (Outside) | - | - |
| 2-3 | `B-PER`, `I-PER` | Nhân vật cổ trang / Trung | `PERSON` | $0.70$ |
| 4-5 | `B-ORG`, `I-ORG` | Thế lực / Môn phái / Gia tộc | `FACTION` | $0.70$ |
| 6-7 | `B-LOC`, `I-LOC` | Địa danh / Vị diện / Bản đồ | `LOCATION` | $0.70$ |
| 8-9 | `B-RLM`, `I-RLM` | Cảnh giới tu vi / Cấp bậc | `REALM` | $0.50$ |
| 10-11 | `B-SKI`, `I-SKI` | Công pháp / Kỹ năng / Thần thông | `SKILL` | $0.50$ |
| 12-13 | `B-WEA`, `I-WEA` | Pháp bảo / Binh khí / Vũ khí | `WEAPON_ARTIFACT` | $0.50$ |
| 14-15 | `B-ITM`, `I-ITM` | Vật phẩm / Đan dược / Linh thảo | `ITEM_RESOURCE` | $0.50$ |
| 16-17 | `B-ENG`, `I-ENG` | Tên ngoại quốc (Tây / Nhật / Hàn) | `FOREIGN_NAME` | $0.70$ |
| 18-19 | `B-TRM`, `I-TRM` | Thuật ngữ / Khái niệm chung | `GENERAL_TERM` | $0.50$ |

### 3.2. Dataset & Quy Trình Chưng Cất Dữ Liệu Bạc (Silver Distillation)
- Xây dựng generator bằng kỹ thuật **Exact Slot-Offset Tracking** (`scripts/ai/ner/distill_silver_labels.py`):
  - Khắc phục 100% lỗi substring collision (ví dụ: chữ "斗帝" trong "天斗帝国") mà các giải pháp `str.find()` thông thường mắc phải.
  - Tạo 50,000 mẫu dữ liệu sạch phân bổ: Train (40,000), Val (5,000), Test (5,000).
  - Validation 100% qua bộ kiểm tra chuỗi BIO (`convert_to_bio.py`).

### 3.3. Huấn Luyện & Tối Ưu Hóa Mô Hình (Phase 03)
- Base Model: `hfl/minirbt-h288` (12.23M tham số).
- Hàm mất mát: `FocalTokenLoss` ($\gamma = 2.0$) khắc phục triệt để hiện tượng mất cân bằng nhãn giữa nhãn nền `O` ($> 85\%$) và các thực thể hiếm.
- Optimizer: `AdamW` (learning rate $5\times 10^{-5}$, weight decay $0.01$, linear warmup $10\%$).
- Checkpoint: Lưu trữ an toàn tại `models/drduc_minirbt_ner_v1/model.safetensors`.

---

## 4. Mobile Export & INT8 Dynamic Quantization (Phase 05)
- Xuất khẩu sang định dạng chuẩn Open Neural Network Exchange (ONNX) qua `torch.onnx.export` opset 17.
- Lượng tử hóa động sang `INT8` (`quantize_dynamic` với `QuantType.QInt8`):
  - Kích thước mô hình INT8: **12,465,053 bytes (~11.89 MB)**.
  - Đạt tiêu chuẩn phân phối kèm APK hoặc tải động theo nhu cầu mà không gây tốn dung lượng bộ nhớ.

---

## 5. Module Khai Phá Quan Hệ & Đồ Thị Xưng Hô (Phase 04)
- **`StoryRelationshipExtractor.kt`**:
  - Quét đồng xuất hiện thực thể trong phạm vi cửa sổ ngữ cảnh (`windowCharRadius = 80`).
  - Ánh xạ từ khóa đối ứng từ `StoryRelationshipCatalog` với 13 mối quan hệ kinh điển:
    - *Thầy trò* (Sư phụ ↔ Đồ đệ)
    - *Đạo lữ* (Phu quân ↔ Nương tử)
    - *Kẻ thù* (Lão tặc ↔ Ngươi)
    - *Huynh đệ* (Đại ca ↔ Hiền đệ)
    - *Tông môn* (Sư huynh ↔ Sư đệ / Chưởng môn ↔ Đệ tử)
    - *Tiền bối - Hậu bối* (Tiền bối ↔ Vãn bối)
    - *Chủ tớ* (Chủ nhân ↔ Thuộc hạ)
    - v.v.
  - Phân tích cú pháp hướng quan hệ (Subject $\to$ Object) qua cấu trúc đặc thù (e.g., `A 拜 B 为师` $\to$ Source: A, Target: B).
  - Xây dựng đồ thị `StoryWikiCharacterGraph` gồm `nodes` (các nhân vật) và `edges` (quan hệ có hướng kèm danh xưng đối ứng).

---

## 6. Tích Hợp Hệ Thống Android Clean Architecture (Phase 06)
- **`DrDucNerOnnxEngine.kt`**: Engine ONNX Runtime Android native chạy đa luồng (`intraOp = 2`, `interOp = 2`), phân tách sliding window 160 ký tự, áp dụng softmax và ngưỡng kép (Name: $0.70$, Term: $0.50$), lọc stop words.
- **`AnalyzeDownloadedEntitiesUseCase.kt`**: Tự động nhận diện khi model `nlp-minirbt-h288-onnx` được cài đặt qua `NlpModelRegistry`, song song bóc tách 9 danh mục thực thể và quan hệ xưng hô.
- **Koin DI (`appModule.kt`)**: Đăng ký `StoryRelationshipExtractor` và `AnalyzeDownloadedEntitiesUseCase`.
- **Kiểm thử tự động**: Viết đầy đủ unit tests cho cả `StoryRelationshipExtractorTest` và `DrDucNerEngineTest`.
