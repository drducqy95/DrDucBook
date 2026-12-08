# Phase 01: Deprecate & Prune UIE Micro Model Artifacts

Status: ✅ Completed
Dependencies: None

## Objective
Loại bỏ hoàn toàn model UIE Micro cồng kềnh (118 MB) khỏi toàn bộ source code của app mà không làm ảnh hưởng đến Clean Architecture hay gây vỡ compilation:
1. Xóa bỏ `UieMicroOnnxEngine.kt`.
2. Đổi tên và refactor `UieMicroTokenizer.kt` thành `BertWordPieceTokenizer.kt` tổng quát (tokenizer WordPiece chuẩn dùng chung cho MiniRBT và các model BERT sau này).
3. Loại bỏ ID `nlpUieMicroAssetId` và URL tải `nlpUieMicroZipUrl` khỏi `ExternalAssetCatalog.kt`.
4. Dọn sạch các hàm `resolveUieMicroDir`, `isUieMicroInstalled` trong `ExternalAssetResolver.kt`.
5. Dọn sạch cấu hình model UIE trong `NlpModelRegistry.kt` và `AssetDeliveryImportRepository.kt`.

## Implementation Steps
1. [x] **Step 1 - Refactor Tokenizer**:
   - Đổi tên `UieMicroTokenizer.kt` sang `BertWordPieceTokenizer.kt`.
   - Cập nhật tên class thành `BertWordPieceTokenizer` và struct input thành `BertEncodedInput`.
   - Loại bỏ các tham số riêng biệt mang tên "uie" (vd: `UieEncodedInput`).
2. [x] **Step 2 - Remove UieMicroOnnxEngine**:
   - Xóa bỏ hoặc thay thế tệp `app/src/main/java/io/legado/app/model/nlp/UieMicroOnnxEngine.kt`.
3. [x] **Step 3 - Clean Model Catalog & Resolver**:
   - Trong `ExternalAssetCatalog.kt`: Xóa `nlpUieMicroAssetId`, `nlpUieMicroZipUrl` và item UIE trong `nlpAssets`.
   - Trong `ExternalAssetResolver.kt`: Xóa các hàm `resolveUieMicroDir`, `isUieMicroInstalled`, `isUieDirValid`.
   - Trong `NlpModelRegistry.kt`: Xóa `UIE_MICRO_ZH_ID` khỏi danh mục `ALL_DESCRIPTORS` và các hàm kiểm tra tương ứng.
4. [x] **Step 4 - Update Importers**:
   - Trong `NlpModelImporter.kt`: Xóa fallback `UIE_MICRO_ZH_ID`, chuyển mặc định nhận diện `vocab.txt` sang `MINIRBT_H288_ID`.
   - Trong `AssetDeliveryImportRepository.kt`: Loại bỏ case `nlpUieMicroAssetId`.

## Files to Create/Modify
- `app/src/main/java/io/legado/app/model/nlp/BertWordPieceTokenizer.kt` (New/Renamed from `UieMicroTokenizer.kt`)
- `app/src/main/java/io/legado/app/model/nlp/UieMicroOnnxEngine.kt` (Delete)
- `app/src/main/java/io/legado/app/domain/model/ExternalAssetCatalog.kt` (Modify)
- `app/src/main/java/io/legado/app/help/asset/ExternalAssetResolver.kt` (Modify)
- `app/src/main/java/io/legado/app/model/nlp/NlpModelRegistry.kt` (Modify)
- `app/src/main/java/io/legado/app/model/nlp/NlpModelImporter.kt` (Modify)
- `app/src/main/java/io/legado/app/data/repository/AssetDeliveryImportRepository.kt` (Modify)

## Test Criteria
- [x] Không còn bất kỳ tham chiếu nào đến `UieMicroOnnxEngine` trong mã nguồn Kotlin.
- [x] `BertWordPieceTokenizer` tokenize chính xác các chuỗi Hán tự và subword tiếng Anh/Pinyin.
