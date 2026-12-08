# Phase 01: Khắc Phục Lỗi Tải Kho (HF Token & HTTP 401)

Status: ⬜ PENDING
Dependencies: None

## Objective
Xử lý dứt điểm lỗi HTTP 401 khi tải các gói dữ liệu từ Hugging Face Hub dataset repo `Drduc/Legadofork`.

## Implementation Steps
1. [ ] Cập nhật `app/build.gradle.kts`:
   - Thêm `buildConfigField("String", "HF_DATASET_TOKEN", quotedBuildValue(publicBuildValue("HF_DATASET_TOKEN")))`
2. [ ] Cập nhật `local.properties`:
   - Thêm `HF_DATASET_TOKEN=...` lấy từ token có sẵn trong môi trường của người dùng (`$env:HF_TOKEN`).
3. [ ] Cập nhật `AppConfig.kt`:
   - Cho phép `hfDatasetToken` tự động fallback sang `BuildConfig.HF_DATASET_TOKEN` nếu SharedPreferences chưa có token tùy chỉnh của user.
4. [ ] Cập nhật `HuggingFaceAssetDownloader.kt`:
   - Tự động đính kèm Bearer token vào header mọi request tải manifest và tải archive zip.
   - Thêm cơ chế nhận diện lỗi HTTP 401 để gợi ý hành động thích hợp.

## Files to Modify
- `app/build.gradle.kts`
- `local.properties`
- `app/src/main/java/io/legado/app/help/config/AppConfig.kt`
- `app/src/main/java/io/legado/app/help/asset/HuggingFaceAssetDownloader.kt`

## Test Criteria
- Gọi API tải `dict/qt2025_pack.zip` trả về HTTP 200 OK thay vì HTTP 401.
