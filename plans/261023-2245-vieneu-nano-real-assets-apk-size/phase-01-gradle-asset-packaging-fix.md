# Phase 01: Khắc Phục Cấu Hình Gradle Asset Packaging

Milestone: P127  
File Tác Động: `app/build.gradle.kts`  
Mục Tiêu: Cho phép AAPT đóng gói thư mục `tts_models` vào APK assets và không nén các tệp mô hình lớn.

---

## 1. Chi Tiết Thay Đổi

Trong `app/build.gradle.kts`:
```kotlin
androidResources {
    noCompress += listOf("onnx", "qtdict", "npz")
    ignoreAssetsPattern =
        "!.svn:!.git:!.ds_store:!*.scc:.*:<dir>_*:!CVS:!thumbs.db:!picasa.ini:!*~"
}
```
- Loại bỏ `:tts_models` ở cuối chuỗi `ignoreAssetsPattern`.
- Bổ sung `"npz"` vào danh sách `noCompress` để tệp ma trận hằng số `constants.npz` không bị nén, tối ưu hóa tốc độ nạp bộ nhớ.

## 2. Tiêu Chí Nghiệm Thu (Acceptance Criteria)
1. Khi chạy `./gradlew :app:processDebugResources` (hoặc build APK), AAPT duyệt qua thư mục `app/src/main/assets/tts_models` và không bỏ qua các tệp bên trong.
2. Kiểm tra tệp APK bằng công cụ zipfile xác nhận tồn tại các đường dẫn `assets/tts_models/...`.
