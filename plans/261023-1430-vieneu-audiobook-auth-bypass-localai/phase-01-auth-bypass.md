# Phase 01: Auth Bypass (Premium-Level Full Access) & vBook Content Guard

Status: ⬜ Pending  
Dependencies: Không  

---

## 1. Mục Tiêu (Objective)
Cho phép người dùng trải nghiệm đầy đủ 100% tính năng của ứng dụng (tải mô hình TTS/NMT/Local AI, Cloud Backup, Authoring, Xuất ebook Legado, Web Service) mà không cần đăng nhập tài khoản.  
**Lưu ý quan trọng**:
- Quyền khi không đăng nhập tương đương **`AccountRole.PREMIUM`** (KHÔNG tương đương `ADMIN`, không có quyền quản lý tài khoản người dùng khác `MANAGE_ACCOUNTS`).
- Bảo lưu nguyên vẹn 100% cơ chế bảo vệ tác quyền của nguồn ngoại lai vBook (`VbookContentLockPolicy`).

---

## 2. Requirements & Chi Tiết Kỹ Thuật

### 2.1. Cấu Hình Toàn Cục & AccountAccess Premium-Level
- Thêm preference `temporaryAuthBypass: Boolean = true` trong `AppConfig.kt` (mặc định kích hoạt).
- Trong `AccountAccessModels.kt`:
  - Cập nhật hàm `AccountAccess.anonymous()` và `defaultFor()`:
    ```kotlin
    fun anonymous(): AccountAccess = if (AppConfig.temporaryAuthBypass) {
        AccountAccess(
            userId = ANONYMOUS_USER_ID,
            email = "guest@drducbook.local",
            role = AccountRole.PREMIUM, // Cấp quyền PREMIUM (Không phải ADMIN)
            permissions = AccountRole.PREMIUM.defaultPermissions, // Gồm: CLOUD_BACKUP, DOWNLOAD_CONTENT, EXPORT_EBOOK, AUTHORING_CHAPTER, EDIT_EBOOK_CHAPTER, WEB_SERVICE
        )
    } else {
        defaultFor(userId = ANONYMOUS_USER_ID)
    }
    ```
  - Trong `AccountFeatureLimits.forRole(PREMIUM)`:
    - `maxActiveTtsModels = null`, `maxInstalledLocalTtsModels = null` (không giới hạn số model TTS cài đặt).
  - Trong `AccountQuotaKind`:
    - Khi ở chế độ bypass: Không áp dụng giới hạn quota ngày của bản Free (`limit = null`, `remaining = null`).

### 2.2. AssetDeliveryRepository & REST Client
- Trong `AssetDeliveryRepository.kt`:
  - Bỏ chặn `accessToken.isBlank()` khi `temporaryAuthBypass == true`:
    ```kotlin
    if (accessToken.isBlank() && !AppConfig.temporaryAuthBypass) {
        throw IOException("Cần đăng nhập để tải gói mô hình")
    }
    ```
  - Khi người dùng chưa đăng nhập, tự động sử dụng Supabase Anon Key công khai để lấy asset ticket hoặc tải trực tiếp từ kho public.
- Trong `SupabaseAuthenticatedRestClient.kt`:
  - Cho phép các request nội bộ sử dụng `BuildConfig.SUPABASE_ANON_KEY` làm fallback an toàn.

### 2.3. AccountViewModel & Admin Boundary
- Trong `AccountViewModel.kt`:
  - `requireSession()`: Trả về guest session tương đương Premium khi ở chế độ bypass.
  - Các hàm quản trị Admin (`saveAccountRole`, `setAccountRoleDurationDays`): Vẫn kiểm tra `requester.effectiveRole() == AccountRole.ADMIN` $\to$ Người dùng guest ở quyền Premium sẽ **không thể** truy cập các chức năng quản trị tài khoản này, bảo đảm đúng yêu cầu.
  - `AccountScreen.kt`: Hiển thị huy hiệu `Khách (Đặc quyền Premium - Mở khóa toàn bộ tính năng)`.

### 2.4. Bảo Lưu Tuyệt Đối vBook Export Lock
- Giữ nguyên toàn bộ logic của `VbookContentLockPolicy.kt`:
  - Hàm `isLocked(origin, configuredCode)` vẫn kiểm tra:
    ```kotlin
    fun isLocked(origin: String?, configuredCode: String?): Boolean =
        isExternalVbookSource(origin) && !isUnlocked(configuredCode)
    ```
  - Khi người dùng xuất ebook từ nguồn `vbook://plugin/...`, nếu chưa cấu hình mã `"VBOOK-EDITOR-2026"`, tiến trình xuất lập tức bị chặn với thông báo:
    `"Sách tải từ nguồn VBook bên ngoài đang bị khóa xuất ebook và biên tập ebook"`.
  - Logic này hoàn toàn độc lập với Auth bypass, bảo vệ bản quyền extension.

---

## 3. Files Cần Sửa Đổi
- `app/src/main/java/io/legado/app/help/config/AppConfig.kt`
- `app/src/main/java/io/legado/app/domain/model/AccountAccessModels.kt`
- `app/src/main/java/io/legado/app/data/repository/AssetDeliveryRepository.kt`
- `app/src/main/java/io/legado/app/data/repository/SupabaseAuthenticatedRestClient.kt`
- `app/src/main/java/io/legado/app/ui/account/AccountViewModel.kt`
- `app/src/main/java/io/legado/app/ui/account/AccountScreen.kt`

---

## 4. Test Criteria
- [ ] Mở ứng dụng không đăng nhập $\to$ Trạng thái tài khoản là Premium, dùng được Web Service, Cloud Backup, tải mô hình không bị chặn.
- [ ] Không thể truy cập các tính năng sửa role tài khoản của Admin.
- [ ] Xuất ebook sách nguồn thường $\to$ Thành công, không bị giới hạn 1 lượt/ngày.
- [ ] Xuất ebook sách nguồn vBook ngoại lai $\to$ Vẫn bị chặn yêu cầu mã mở khóa `"VBOOK-EDITOR-2026"`.
