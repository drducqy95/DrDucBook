# Phase 02: Storage Resilience & Self-Healing Cache

## 1. Mục tiêu
Triệt tiêu hoàn toàn lỗi `EACCES (Permission denied)` khi ghi audio cache trong `LocalTtsSynthesis`.

## 2. Giải pháp Kỹ thuật
1. **Ưu tiên Bộ nhớ trong Private (`context.cacheDir`):**
   - Thay vì ưu tiên `context.externalCacheDir ?: context.cacheDir`, chuyển sang ưu tiên `context.cacheDir` (nằm ở `/data/user/0/<package>/cache/local_tts_audio`).
   - Private cache luôn thuộc quyền sở hữu của UID đang chạy, không bao giờ bị lỗi permission mismatch khi cập nhật APK.
   - Tốc độ đọc/ghi ext4 cao hơn nhiều so với FUSE layer của external storage.
2. **Cơ chế Self-Healing & Dual-Location Fallback:**
   - Trong `writeWaveAtomically`: Nếu ghi thất bại ở thư mục đích ban đầu (do lỗi quyền hạn hoặc hết bộ nhớ), tự động thử ghi sang thư mục dự phòng (internal cache fallback).
   - Tự động xóa file `.tmp` nếu có lỗi xảy ra để tránh rò rỉ dung lượng.
