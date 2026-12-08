# Phase 07: Tối Ưu Hiệu Năng 60 FPS & Kiểm Thử Giả Lập

Trạng thái: ⬜ Pending  
Phụ thuộc: Phase 01 đến Phase 06  

## 1. Mục Tiêu (Objective)
Đảm bảo toàn bộ hệ thống đồ họa, bản đồ Canvas, danh sách vật phẩm và âm thanh vận hành trơn tru ở tần số quét 60 FPS ổn định, không gây rò rỉ bộ nhớ (Memory Leak), không bị dừng hình rác bộ nhớ (GC Stutter) và vượt qua quy trình kiểm thử thực tế trên thiết bị giả lập Android LDPlayer 9 (`127.0.0.1:5555`).

## 2. Tiêu Chuẩn Hiệu Năng Khắt Khe

### 2.1. Zero-Allocation Trong Vòng Lặp Vẽ (Compose DrawScope):
- Tuyệt đối không khởi tạo đối tượng Java/Kotlin mới (`new Bitmap`, `new Paint`, `new Path`, `new Offset`) bên trong các khối `Canvas { ... }` hoặc `Modifier.drawBehind { ... }`.
- Tận dụng triệt để `drawWithCache` và tái sử dụng các đối tượng hình học đã tính toán trước trong ViewModel hoặc `remember`.

### 2.2. Kiểm Soát Dung Lượng Bộ Nhớ Đệm Hình Ảnh (Coil & Bitmap Cache):
- Giới hạn kích thước Bitmap hiển thị bằng kích thước thật của View (Downsampling).
- Cấu hình LRU Memory Cache tối đa 20% dung lượng RAM khả dụng của ứng dụng.
- Dọn sạch tài nguyên ảnh và audio khi người dùng thoát khỏi màn hình Game Hub.

### 2.3. Tốc Độ Phản Hồi Tương Tác:
- Thao tác kéo thả bản đồ (Pan) và nhấp đúp di chuyển (Double-tap Travel) phản hồi tức thì dưới 16ms (1 khung hình).
- Thời gian mở các BottomSheet (Thành trấn, Túi đồ, Đấu pháp) dưới 150ms.

## 3. Quy Trình Kiểm Thử (Testing Steps)

### 3.1. Unit Test & Stability Test:
- Viết test case `GameAssetManagerTest.kt`:
  - Kiểm tra tính toàn vẹn của tất cả các đường dẫn file asset trong bundle.
  - Đảm bảo 100% fallback an toàn không gây NullPointerException.
- Viết test case `GameMapPerformanceTest.kt`:
  - Mô phỏng 1.000 thao tác vẽ liên tục và đo thời gian thực thi trung bình.

### 3.2. Kiểm Thử Khói Thực Tế Trên LDPlayer 9 (`127.0.0.1:5555`):
- Biên dịch ứng dụng bằng lệnh:
  ```powershell
  .\gradlew.bat :app:compileAppDebugKotlin
  ```
- Cài đặt bản debug lên thiết bị giả lập LDPlayer qua ADB:
  ```powershell
  adb connect 127.0.0.1:5555
  adb install -r app/build/outputs/apk/app/debug/app-app-debug.apk
  ```
- Mở màn hình Game, kiểm tra trực quan:
  - Nền bản đồ giấy xuyến chỉ hiển thị rõ nét, không vỡ hạt.
  - Các node sơn môn / thành trấn có icon đặc trưng.
  - Avatar nhân vật hiển thị tại HUD với khung viền cảnh giới sắc sảo.
  - Thao tác mở Phường thị và Đấu pháp diễn ra trơn tru.

## 4. Tiêu Chí Nghiệm Thu (Test Criteria)
- [ ] Code Kotlin biên dịch hoàn toàn sạch sẽ không có cảnh báo nghiêm trọng.
- [ ] Vòng lặp vẽ Canvas đạt 60 FPS không giật lag trên LDPlayer.
- [ ] Không có crash OOM hay lỗi rò rỉ âm thanh sau khi chơi thử và thoát ra nhiều lần.
