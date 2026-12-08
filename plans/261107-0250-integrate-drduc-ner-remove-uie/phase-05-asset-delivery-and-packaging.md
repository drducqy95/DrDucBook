# Phase 05: Asset Delivery, Packaging & Model Bundling

Status: ✅ Completed
Dependencies: Phase 01

## Objective
Thiết lập cơ chế phân phối gói model MiniRBT NER cho người dùng qua hệ thống Asset Delivery của app:
1. Đăng ký model trong `ExternalAssetCatalog.kt`:
   - `nlpMinirbtH288AssetId = "nlp-minirbt-h288-onnx"`
   - Tên hiển thị: `"DrDucBook MiniRBT-h288 NER INT8 (Entity & Relation Extractor)"`
   - File nén zip: `legado-nlp-minirbt-h288-onnx.zip` (dung lượng 9.30 MB / 9,750,355 bytes)
   - Các file thành phần: `drduc_minirbt_ner_int8.onnx` (11.89 MB) và `vocab.txt` (109 KB) kèm SHA-256 chính xác.
2. Cập nhật `ExternalAssetResolver.kt`:
   - Thêm `resolveMiniRbtNerDir(context: Context): File?`
   - Thêm `isMiniRbtNerInstalled(context: Context): Boolean`
   - Thêm `isMiniRbtNerDirValid(dir: File): Boolean` (kiểm tra `model_int8.onnx` / `drduc_minirbt_ner_int8.onnx` / `model.onnx` và `vocab.txt`).
3. Đóng gói file zip thử nghiệm hoặc chuẩn bị script packaging để xuất file zip sẵn sàng tải trên Hugging Face Drduc/Legadofork.

## Implementation Steps
1. [x] **Step 1 - Register Asset Catalog Entry**:
   - Thêm định nghĩa `ExternalPackageAsset` cho MiniRBT NER vào `ExternalAssetCatalog.kt`.
2. [x] **Step 2 - Resolver Methods**:
   - Cập nhật `ExternalAssetResolver.kt` với các phương thức kiểm tra và resolve đường dẫn thư mục model.
3. [x] **Step 3 - Test Asset Packaging**:
   - Đóng gói file zip chứa `drduc_minirbt_ner_int8.onnx` và `vocab.txt` để kiểm tra khả năng giải nén và nạp model của `NlpModelImporter`.

## Files to Create/Modify
- `app/src/main/java/io/legado/app/domain/model/ExternalAssetCatalog.kt` (Modify)
- `app/src/main/java/io/legado/app/help/asset/ExternalAssetResolver.kt` (Modify)
- `app/src/main/java/io/legado/app/model/nlp/NlpModelRegistry.kt` (Modify)

## Test Criteria
- [x] `ExternalAssetResolver.isMiniRbtNerInstalled` trả về true khi model được đặt vào đúng thư mục.
- [x] `AssetDeliveryCatalogResolverTest` pass 100% khi kiểm tra các asset IDs.
