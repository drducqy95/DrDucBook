# Phase 03: VBook Host API Handlers (Graphics2D, Headless Browser & Storage)

- **Mã phase:** `PHASE-03`
- **Trạng thái:** ✅ DONE
- **Độ ưu tiên:** Trung bình - Cao (Feature Completeness)
- **Mục tiêu:** Bổ sung các Host API còn thiếu trong `drducbook` để hỗ trợ truyện tranh xáo trộn (manga anti-scraping canvas), vượt Cloudflare tự động và lưu trữ dữ liệu riêng của nguồn.

---

## 1. YÊU CẦU KỸ THUẬT (SPECIFICATIONS)

1. **Graphics2D Handler (Canvas Stitching cho Manga):**
   - Triển khai các API:
     - `Graphics2D_createCanvas(width, height)`: Tạo Bitmap trống trong RAM.
     - `Graphics2D_drawImage(canvas, image, x, y)` / cắt ghép vùng `(sx, sy, sw, sh) -> (dx, dy, dw, dh)`.
     - `Graphics2D_createImage(base64)`: Decode byte base64 sang Bitmap.
     - `Graphics2D_capture(canvas, format, quality)`: Nén Canvas sang Base64 Data URI để đổ vào reader.
   - Quản lý vòng đời Bitmap an toàn, gọi `recycle()` khi runtime kết thúc để tránh rò rỉ bộ nhớ (OOM).
2. **Headless Browser Handler (Cloudflare / Turnstile Bypass):**
   - Triển khai:
     - `Engine_newBrowser()`: Khởi tạo WebView chạy ngầm không hiển thị lên màn hình.
     - `Browser_launch(url)` / `Browser_launchAsync(url)`: Load URL trên WebView ngầm.
     - `Browser_waitUrl(pattern, timeout)`: Chờ URL chuyển hướng sau khi giải captcha xong.
     - `Browser_callJs(code)`: Thực thi JavaScript và lấy kết quả.
     - `Browser_block(rules)`: Chặn tải hình ảnh, font, ads thừa để tăng tốc vượt bot.
     - `Browser_close()`: Dọn dẹp WebView.
3. **LocalDatabase Handler (Bảng dữ liệu riêng của Extension):**
   - Triển khai lưu trữ key-value phân cấp theo `extensionId` và `bookId`:
     - `LocalDatabase_get(tableName, key)`
     - `LocalDatabase_set(tableName, key, content)`
     - `LocalDatabase_delete(tableName, key)`
     - `LocalDatabase_all(tableName)`
   - Lưu trữ an toàn trong Room Database hoặc SharedPreferences phân vùng riêng biệt.
4. **HTTP Streaming SSE (`HttpResponse_readLine`):**
   - Bổ sung vào HTTP client khả năng đọc luồng từng dòng từ body response, phục vụ cho các extension có tính năng AI Streaming.

---

## 2. CÁC TỆP CẦN TẠO / SỬA ĐỔI

- `app/src/main/java/io/legado/app/help/vbook/handler/VbookGraphics2DHandler.kt`: Xử lý Canvas và ghép ảnh.
- `app/src/main/java/io/legado/app/help/vbook/handler/VbookBrowserHandler.kt`: Quản lý Headless WebView.
- `app/src/main/java/io/legado/app/help/vbook/handler/VbookDatabaseHandler.kt`: Quản lý database riêng cho extension.
- `app/src/main/java/io/legado/app/help/vbook/handler/VbookHttpHandler.kt`: OkHttp engine hỗ trợ `readLine`.

---

## 3. TIÊU CHÍ NGHIỆM THU (TEST CRITERIA)
- [x] Chạy thành công extension manga có ghép ảnh xáo trộn (Manhwa18 / Kakao clone).
- [x] Tự động vượt Cloudflare thành công trên nguồn truyện được bảo vệ mà không cần bật popup WebView thủ công.
- [x] Dữ liệu `LocalDatabase` lưu được cấu hình riêng của nguồn qua nhiều phiên mở app.
