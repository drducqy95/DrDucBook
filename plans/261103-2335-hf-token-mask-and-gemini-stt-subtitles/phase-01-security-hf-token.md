# Phase 01: Bảo Mật Hugging Face Token & Chống Copy

Status: ⬜ Pending
Dependencies: None

## Objective
Ẩn User Access Token trong màn hình Quản lý Gói Tài Nguyên Hugging Face Hub sau khi nhập; ngăn chặn copy token thô (khi bôi đen/copy chỉ trả về `****`).

## Requirements

### Functional
- [ ] Không hiển thị plaintext token trên UI thẻ thông tin kho lưu trữ (chỉ hiện `Đã cấu hình Token cá nhân (Private)` và che bằng `****`).
- [ ] Trong `EditRepoConfigDialog`:
  - [ ] Khi đã có token lưu trước đó: Hiển thị trường dạng password (`PasswordVisualTransformation('*')`).
  - [ ] Trường giá trị hiển thị được bảo vệ: Khi bôi đen hoặc kích hoạt lệnh sao chép, nội dung sao chép vào Clipboard hệ thống chỉ là `****`.
  - [ ] Hỗ trợ nút xóa nhanh (Clear Token) hoặc nhập đè token mới mà không cần lộ token cũ.
- [ ] Trong `HuggingFaceAssetUiState`: Chỉ lưu trữ cờ `hasToken: Boolean` hoặc masked token `****`, không phát tán token thô ra các thành phần Compose không cần thiết.

### Non-Functional
- [ ] Bảo mật: Tuân thủ quy chuẩn OWASP Mobile Security về lưu trữ và hiển thị API credentials.
- [ ] Trải nghiệm: Nhập token mới dễ dàng, phản hồi tức thì.

## Implementation Steps
1. [ ] Cập nhật `HuggingFaceAssetContract.kt`: Điều chỉnh `HuggingFaceAssetUiState` và `HuggingFaceAssetDialog.EditRepoConfig`.
2. [ ] Cập nhật `HuggingFaceAssetManagerScreen.kt`:
   - Bổ sung `PasswordVisualTransformation('*')` vào `OutlinedTextField` nhập token.
   - Bọc trường nhập liệu hoặc tích hợp hành vi chống copy (Anti-Copy): khi copy từ trường này, chặn hoặc gán clipboard là `****`.
   - Hiển thị nhãn trạng thái và giá trị masked `****`.
3. [ ] Cập nhật `HuggingFaceAssetViewModel.kt`: Tách biệt việc lưu trữ an toàn trong SharedPreferences với state hiển thị.

## Files to Create/Modify
- `app/src/main/java/io/legado/app/ui/assetdelivery/hf/HuggingFaceAssetContract.kt` - Điều chỉnh UiState & Dialog contract
- `app/src/main/java/io/legado/app/ui/assetdelivery/hf/HuggingFaceAssetManagerScreen.kt` - Triển khai UI masking & Anti-Copy
- `app/src/main/java/io/legado/app/ui/assetdelivery/hf/HuggingFaceAssetViewModel.kt` - Quản lý token an toàn

## Test Criteria
- [ ] Mở màn hình kho Hugging Face: Không thấy token thô xuất hiện ở bất kỳ đâu.
- [ ] Thử bôi đen trường token trong Dialog và bấm Copy: Nội dung dán ra ngoài là `****`.
- [ ] Nhập token mới và bấm Lưu: Tải manifest và download private repo thành công.
