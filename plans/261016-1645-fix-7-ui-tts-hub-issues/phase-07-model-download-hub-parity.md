# PHASE 07 — HOÀN THIỆN HỆ THỐNG ASSET DELIVERY CÓ SẴN: TẢI TRỰC TIẾP CHẠY NGẦM, CHỐNG MẤT MẠNG & TỰ ĐỘNG NHẬP APP (KHÔNG MỞ LINK)

> **Mục tiêu:**
> 1. **Tận dụng 100% cơ chế tải và nạp model ĐÃ CÓ SẴN trong codebase** (`AssetDeliveryRepository`, `AssetDeliveryImportRepository`, `AssetDeliveryViewModel`, `AssetDeliveryScreen`, `AssetDeliveryCatalogResolver`).
> 2. **Chỉ tập trung hoàn thiện các mắt xích còn thiếu hoặc bị nghẽn:**
>    - **Gỡ bỏ rào cản Supabase Auth**: Cho phép tải trực tiếp qua Hugging Face Direct Mirror mà không bắt buộc đăng nhập tài khoản.
>    - **Tối ưu khả năng chống rớt mạng**: Khi mất mạng, giữ nguyên file tạm `.part`; khi có mạng trở lại, tự động resume qua HTTP `Range` header mà không phải tải lại từ đầu (0%).
>    - **Sửa điều hướng (Không mở link ngoài)**: Thay thế toàn bộ các lệnh `context.openUrl` bằng điều hướng Navigation 3 vào `MainRouteAssetDelivery(catalogId)`.
>    - **Hoàn thiện điểm vào trực quan**: Trong `TranslationConfigScreen` và `TtsModelManagerScreen`, dẫn thẳng người dùng vào danh mục model tương ứng trong Hub để tải 1-chạm.

---

## 1. KHẢO SÁT HỆ THỐNG HIỆN HỮU & CÁC ĐIỂM NGHẼN ĐÃ TÌM THẤY

### A. Những thành phần ĐÃ CÓ SẴN 100% trong dự án
| Thành phần | File mã nguồn | Hiện trạng sẵn có |
|---|---|---|
| **Động cơ tải Resumable** | `AssetDeliveryRepository.kt` | Đã có sẵn logic tải qua Direct Mirror (`https://huggingface.co/Drduc/Legadofork/resolve/main/${artifact.safeFileName()}`), đã hỗ trợ HTTP header `Range: bytes=$existingBytes-`, lưu file tạm `.part`, xác thực SHA-256 và ghi đè nguyên tử `replaceAtomically`. |
| **Động cơ Tự động Nhập App (Auto-Import)** | `AssetDeliveryImportRepository.kt` | Đã có sẵn 100% logic tự động giải nén và nạp model vào app: TTS (`LocalTtsModelImporter`), NMT (`HachimiOnnxModelImporter`), NLP/LLM (`NlpModelImporter`), GGUF (`localAiEngineGateway.importModel`), QT (`importQuickDictionary`). |
| **Giao diện Hub tải model** | `AssetDeliveryScreen.kt` | Màn hình Compose hoàn chỉnh hiển thị danh sách gói, kích thước, SHA-256, thanh tiến trình % tải, nút tải và nút nhập lại. |
| **Bộ phân giải danh mục** | `AssetDeliveryCatalogResolver.kt` & `ExternalAssetCatalog.kt` | Đã khai báo đầy đủ danh mục: `ttsVoiceCatalogId` (Piper, ZeroTTS, Valtec), `translationCatalogId`, `nlpCatalogId` (UIE-Micro), `llmCatalogId` (Qwen2.5, RWKV-6), `ggufCatalogId` (Hy-MT2). |
| **Định tuyến Navigation 3** | `MainNavGraph.kt:383` | Đã có sẵn `entry<MainRouteAssetDelivery> { route -> AssetDeliveryRouteScreen(rawUri = route.rawUri, ...) }`. |

---

### B. Các mắt xích bị nghẽn khiến tính năng chưa hoạt động như mong muốn
1. **Nghẽn rào cản Auth trong `AssetDeliveryUseCase.kt:31-33`:**
   ```kotlin
   val accessToken = accountAuthUseCase.currentAccessToken()
       ?.takeIf { it.isNotBlank() }
       ?: throw AssetDeliveryAuthRequiredException()
   ```
   Dù `AssetDeliveryRepository` đã có fallback tải qua Direct Mirror (không cần tài khoản), nhưng `AssetDeliveryUseCase` lại chặn ngang và quăng `AssetDeliveryAuthRequiredException` khi người dùng chưa đăng nhập. Đồng thời `AssetDeliveryViewModel.kt:220` kiểm tra `if (!assetDeliveryUseCase.configured)` chặn không cho bấm tải.
2. **Nghẽn xử lý rớt mạng trong `AssetDeliveryViewModel.kt:318`:**
   Khi mất mạng (SocketTimeout / EOF / ConnectException), ViewModel coi đây là lỗi fatal và đổi status thành `ERROR`. Dù file `.part` vẫn còn trên đĩa, nhưng người dùng phải bấm tải lại thủ công thay vì tự động resume khi có mạng.
3. **Nghẽn điều hướng mở link ngoài (`openUrl`):**
   - Trong `TranslationConfigScreen.kt:411`: `onClick = { context.openUrl(ExternalAssetCatalog.translationFolderUrl) }` mở intent trình duyệt.
   - Trong `TranslationConfigScreen.kt:857`: `onClick = { context.openUrl(ExternalAssetCatalog.ggufFolderUrl) }` mở intent trình duyệt.
   - Trong `TtsModelManagerViewModel.kt:88`: `OpenCatalog` phát emit `OpenUrl(...)` mở browser.
   Các lệnh này cần được chuyển thành điều hướng trực tiếp trong Compose: `onNavigateToAssetDelivery(catalogId)`.
4. **Nghẽn trải nghiệm tại `TtsModelManagerScreen.kt`:**
   Khi chưa tải model TTS nào, màn hình chỉ hiện dòng chữ "Chưa có model TTS cục bộ nào" mà không có nút hướng dẫn mở kho model để tải.

---

## 2. KẾ HOẠCH HOÀN THIỆN CHI TIẾT (SURGICAL IMPLEMENTATION)

### Bước 1: Mở khóa Direct Mirror không bắt buộc đăng nhập trong `AssetDeliveryUseCase.kt` & `AssetDeliveryViewModel.kt`
- Trong `AssetDeliveryUseCase.kt:27-39`:
  - Cho phép tải qua Direct Mirror nếu chưa đăng nhập hoặc Supabase chưa cấu hình:
    ```kotlin
    suspend fun downloadArtifact(
        artifact: AssetDeliveryArtifact,
        onProgress: (AssetDownloadProgress) -> Unit,
    ): AssetDeliveryDownloadedFile {
        val accessToken = accountAuthUseCase.currentAccessToken().orEmpty()
        return assetDeliveryGateway.downloadArtifact(
            artifact = artifact,
            accessToken = accessToken,
            onProgress = onProgress,
        )
    }
    ```
- Trong `AssetDeliveryRepository.kt:63`:
  - Kiểm tra: Nếu `configured && accessToken.isNotBlank()`, thử lấy ticket Supabase. Nếu không có accessToken hoặc Supabase lỗi $\implies$ Tự động fallback thẳng sang `downloadDirect(mirrorUrl, target, artifact, onProgress)`!
- Trong `AssetDeliveryViewModel.kt`:
  - Bỏ điều kiện chặn `if (!assetDeliveryUseCase.configured)` trong `startDownload`.
  - Cập nhật `needsSignIn = false` khi tải các gói công khai từ catalog (Hachimi, UIE-Micro, Piper, ZeroTTS, Valtec).

### Bước 2: Tối ưu khả năng phục hồi khi mất mạng (Resilience & Auto-Retry)
- Trong `AssetDeliveryRepository.kt`:
  - Bảo đảm ngoại lệ mạng không làm xóa file `.part`.
  - Hỗ trợ server trả về mã `206 Partial Content` (tiếp tục từ byte hiện có) và tính checksum chuẩn xác.
- Trong `AssetDeliveryViewModel.kt`:
  - Bổ sung trạng thái `WAITING_FOR_NETWORK` hoặc `PAUSED` khi gặp lỗi mất kết nối.
  - Tích hợp lắng nghe trạng thái kết nối mạng qua `NetworkUtils` / `ConnectivityManager`: Khi thiết bị có mạng trở lại $\implies$ Tự động gọi lại `startDownload(artifact)` để tiếp tục tải từ vị trí byte gián đoạn.
  - Trên giao diện `AssetDeliveryScreen`, nút hành động chuyển thành **"Tiếp tục tải" (Resume)** thay vì bắt đầu lại.

### Bước 3: Sửa toàn bộ các liên kết mở link ngoài thành điều hướng in-app
1. **Trong `TranslationConfigScreen.kt`:**
   - Sửa tham số callback `onNavigateToAssetDelivery: (String) -> Unit`.
   - Dòng 411 ("Kho Model Dịch & Từ Điển"):
     `onClick = { onNavigateToAssetDelivery(ExternalAssetCatalog.translationCatalogId) }`
   - Dòng 850 ("Quản lý / Tải model ONNX (UIE, Qwen2.5, RWKV-6)"):
     `onClick = { onNavigateToAssetDelivery(ExternalAssetCatalog.nlpCatalogId) }`
   - Dòng 854 ("Tải model GGUF khuyến nghị"):
     `onClick = { onNavigateToAssetDelivery(ExternalAssetCatalog.ggufCatalogId) }`
2. **Trong `TtsModelManagerScreen.kt` & `TtsModelManagerRouteScreen.kt`:**
   - Thêm tham số `onNavigateToAssetDelivery: (String) -> Unit`.
   - Nút "Mở danh mục (OpenCatalog)":
     Đổi thành gọi `onNavigateToAssetDelivery(ExternalAssetCatalog.ttsVoiceCatalogId)`.
   - Xóa bỏ `TtsModelManagerEffect.OpenUrl`.
3. **Cập nhật `MainNavGraph.kt`:**
   - Cung cấp callback điều hướng từ `TranslationConfigRouteScreen` và `TtsModelManagerRouteScreen` vào `MainRouteAssetDelivery(catalogId)`.

### Bước 4: Hoàn thiện hiển thị Danh mục Voice trong `TtsModelManagerScreen.kt`
- Đổi tên Section thành **"Danh mục Voice & Model TTS Cục Bộ"**.
- Bổ sung Card thông tin:
  - Hiển thị tóm tắt: Hỗ trợ các model Piper (Vivos, 25hours), ZeroTTS (Mai Chi, Bảo Trang...), Valtec.
  - Nút **"Khám phá & Tải Giọng Đọc"** nổi bật $\to$ Bấm vào mở ngay `AssetDeliveryRouteScreen` với catalog `ttsVoiceCatalogId`.
- Trong `AssetDeliveryScreen`: Danh sách hơn 20 giọng đọc tiếng Việt của Piper và ZeroTTS được hiển thị đầy đủ kèm dung lượng (25MB - 58MB), người dùng chỉ cần nhấn biểu tượng Tải về $\to$ Tự động tải ngầm $\to$ Tự động nạp vào app $\to$ Quay lại màn hình TTS là có thể sử dụng ngay!

---

## 3. VERIFICATION CHECKLIST

- [ ] Không còn bất kỳ nút nào mở ra trình duyệt Chrome/mạng ngoài.
- [ ] Người dùng chưa đăng nhập tài khoản Supabase vẫn tải được 100% các model từ Hub (Hachimi, UIE-Micro, Piper Voices, ZeroTTS, Valtec).
- [ ] Tắt mạng giữa chừng khi đang tải $\implies$ Không mất dữ liệu, file `.part` được giữ nguyên. Bật mạng lại $\implies$ Tự động tải tiếp tục từ số byte đã tải.
- [ ] Tải xong 100% $\implies$ Tự động giải nén và đăng ký model vào hệ thống (`LocalTtsModelImporter` / `HachimiOnnxModelImporter` / `NlpModelImporter`) mà không cần chọn file thủ công.
- [ ] Quay về màn hình Cài đặt Dịch hoặc Danh mục Voice: Model mới xuất hiện trong danh sách và sẵn sàng sử dụng.
