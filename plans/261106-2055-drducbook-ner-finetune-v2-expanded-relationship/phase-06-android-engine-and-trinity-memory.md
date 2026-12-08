# Phase 06: Android Integration & Trinity Memory

Status: ⬜ Pending
Dependencies: Phase 05

## Objective
Tích hợp mô hình ONNX INT8 v2 và logic Relationship Graph mới vào ứng dụng Android Legado/DrDucBook, chạy unit test xác thực, và cập nhật toàn bộ hệ thống ký ức Trinity (Progress, Wiki, Global Errors).

## Requirements
### Functional
1. **Tích hợp Android Asset & Engine**:
   - Cập nhật model ONNX mới vào `models/drduc_minirbt_ner_v1/model_int8.onnx` và thư mục asset của app.
   - Đảm bảo `DrDucNerOnnxEngine.kt` tương thích 100% với model mới.
   - Đảm bảo các unit tests trong `DrDucNerEngineTest.kt` và `AnalyzeDownloadedEntitiesUseCaseTest.kt` pass 100%.
2. **Kỷ luật Ký ức Trinity**:
   - Cập nhật `project_progress.json` đánh dấu hoàn thành Milestone P186.
   - Cập nhật `.brain/session.json`.
   - Tạo trang wiki tổng kết kỹ thuật trên Trinity Wiki.

## Implementation Steps
1. Chạy `:app:testAppDebugUnitTest` xác thực các tests Android.
2. Chạy `:app:compileAppDebugKotlin` xác thực biên dịch sạch sẽ.
3. Cập nhật `project_progress.json`.

## Files to Create/Modify
- `app/src/main/java/io/legado/app/model/nlp/DrDucNerOnnxEngine.kt`
- `app/src/test/java/io/legado/app/model/nlp/DrDucNerEngineTest.kt`
- `project_progress.json`
- `.brain/session.json`

## Test Criteria
- [ ] `./gradlew :app:testAppDebugUnitTest` pass 100%.
- [ ] `./gradlew :app:compileAppDebugKotlin` BUILD SUCCESSFUL.
