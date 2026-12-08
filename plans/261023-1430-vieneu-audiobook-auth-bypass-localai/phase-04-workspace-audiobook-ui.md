# Phase 04: Workspace Audiobook Studio UI & Voice Cloning Entrance

Status: ⬜ Pending  
Dependencies: Phase 03  

---

## 1. Mục Tiêu (Objective)
Tích hợp phân hệ **Studio Sách Nói (Audiobook Studio)** trực tiếp vào tab **Không gian (Workspace)** của ứng dụng.  
Đặc biệt:
- **Tích hợp lối vào Tạo giọng nói AI (Voice Cloning)** trực tiếp ngay trong giao diện Studio Sách Nói để người dùng có thể thu âm/tạo giọng mới và áp dụng ngay cho sách nói.
- Cung cấp tính năng **Xuất file sách nói** ra bộ nhớ ngoài hoặc chia sẻ.
- Giao diện quản lý thư viện, theo dõi tiến độ tổng hợp, cấu hình dải chương và định dạng MP3/M4A.

---

## 2. Thiết Kế Giao Diện & Trải Nghiệm Người Dùng (UI/UX)

### 2.1. Module Studio Sách Nói Trong Tab Không Gian
- `WorkspaceContract.kt`:
  ```kotlin
  enum class WorkspaceModule {
      WRITING,
      EBOOK_EDITOR,
      AGENT,
      RSS,
      STORY_WIKI,
      BOOK_SOURCE_HUB,
      BATCH_TRANSLATION,
      GAME,
      AUDIOBOOK_STUDIO, // <-- Module mới
  }
  ```
- Hiển thị trên tab Không gian:
  - Tên: **Studio Sách Nói**
  - Icon: `Icons.Default.Headphones` (tai nghe)
  - Mô tả: "Tạo và quản lý sách nói offline, tạo giọng đọc AI cá nhân"
  - Badge: Số lượng sách nói đã hoàn thành.

### 2.2. Màn Hình Studio Sách Nói (`AudiobookStudioScreen`)

#### 1. Thanh Công Cụ Nhanh (Top Action Bar)
- Nút **"Tạo giọng nói AI"** (Icon `RecordVoiceOver` / `Mic`):
  - Bấm vào mở ngay `VoiceCloningDialog`: Người dùng có thể thu âm giọng mẫu 5 giây hoặc nạp file âm thanh, đặt tên và lưu giọng mới.
  - Ngay sau khi lưu, giọng mới lập tức xuất hiện trong danh sách giọng của Studio để áp dụng vào sách nói!
- Nút **"Xuất file sách nói"** (Icon `Share` / `FolderZip`):
  - Cho phép xuất trọn bộ file audio của một cuốn sách ra thư mục ngoài qua SAF hoặc chia sẻ file `.zip`.

#### 2. Tab 1: Thư Viện Sách Nói (Library)
- Danh sách truyện đã có sách nói:
  - Bìa sách, tên truyện, tác giả.
  - Trạng thái tiến độ: `Đã tạo 45/90 chương (50%)` kèm progress bar.
  - Dung lượng lưu trữ: `210 MB (MP3 128 kbps)`.
  - Giọng đọc hiện tại: `Ngọc Ngạn` (hoặc `Minh Quân Pro`).
- Các nút thao tác trên từng truyện:
  - **Nghe ngay** (Icon Play): Mở trình phát sách nói.
  - **Tạo tiếp**: Mở wizard với dải chương chưa tạo (tự động bỏ qua các chương đã có).
  - **Đổi giọng đọc**: Mở dialog chọn giọng mới (kèm cảnh báo tự động xóa file cũ và tạo lại bằng giọng mới).
  - **Xuất ra thư mục máy** (Icon Export).
  - **Xóa sách nói**: Xóa file audio để giải phóng bộ nhớ máy.

#### 3. Tab 2: Wizard Tạo Sách Nói Mới (Create Wizard)
- **Bước 1**: Chọn truyện từ Giá sách.
- **Bước 2**: Chọn dải chương (Tất cả chương, hoặc nhập dải `1 - 30`).
  - Hiển thị thông báo thông minh: *"Đã phát hiện 10 chương có sẵn, hệ thống sẽ tự động bỏ qua để tiết kiệm thời gian"*.
- **Bước 3**: Chọn Model TTS & Giọng đọc:
  - Model: Piper TTS, VieNeu v3 Nano, VieNeu v3 Turbo.
  - Giọng đọc: Danh sách giọng tích hợp sẵn (Ngọc Ngạn, Ngọc Huyền new, Adam, Trúc Ly, Minh Quân...) + các Giọng Clone của người dùng.
  - Nút nhanh *"Tạo giọng mới ngay"* nếu người dùng muốn clone giọng khác.
  - Tốc độ đọc: Thanh trượt từ `0.8x` đến `2.0x`.
- **Bước 4**: Chọn Định dạng & Bitrate:
  - RadioButton: **MP3** (128 kbps / 192 kbps) vs **M4A / AAC** (64 kbps / 96 kbps / 128 kbps).
- Nút bấm **"Bắt đầu xuất sách nói"**: Kích hoạt `AudiobookExportService` chạy ngầm.

---

## 3. Files Cần Sửa Đổi / Tạo Mới
- `app/src/main/java/io/legado/app/ui/workspace/WorkspaceContract.kt`
- `app/src/main/java/io/legado/app/ui/workspace/WorkspaceScreen.kt`
- `app/src/main/java/io/legado/app/ui/workspace/WorkspaceViewModel.kt`
- `app/src/main/java/io/legado/app/ui/main/MainNavKey.kt`
- `app/src/main/java/io/legado/app/ui/main/MainNavGraph.kt`
- `app/src/main/java/io/legado/app/ui/audiobook/studio/AudiobookStudioContract.kt`
- `app/src/main/java/io/legado/app/ui/audiobook/studio/AudiobookStudioViewModel.kt`
- `app/src/main/java/io/legado/app/ui/audiobook/studio/AudiobookStudioScreen.kt`
- `app/src/main/java/io/legado/app/ui/config/tts/clone/VoiceCloningDialog.kt`

---

## 4. Test Criteria
- [ ] Mở tab Không gian $\to$ Module "Studio Sách Nói" hiển thị nổi bật.
- [ ] Trong Studio Sách Nói $\to$ Có nút "Tạo giọng nói AI", bấm vào mở dialog thu âm clone giọng mượt mà.
- [ ] Chọn truyện, bấm xuất sách nói $\to$ Tiến trình chạy nền ổn định, các chương đã có được tự động bỏ qua.
- [ ] Bấm nút "Xuất file sách nói" $\to$ Lưu thành công file ZIP hoặc thư mục qua SAF ra bộ nhớ ngoài.
