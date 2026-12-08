# Kế Hoạch Sửa Lỗi: Nhập Cookies JSON, Mở Kho Nguồn Trên Trình Duyệt & Tối Ưu Bố Cục Sách EPUB / Ngoài

> **Mã kế hoạch:** `P173` | **Thư mục:** `plans/261104-0845-fix-cookies-sourcehub-epub-layout/`  
> **Hệ thống:** Trinity Protocol v1.0  
> **Trạng thái:** DRAFT (Đang chờ User duyệt trước khi viết code)

---

## 1. Tổng Quan Mục Tiêu
Khắc phục triệt để 3 vấn đề người dùng báo cáo:
1. **Cookies JSON Trình Duyệt Ngoài:** Bổ sung lối dẫn nạp file `cookies.json` trực tiếp từ bộ nhớ máy, sửa lỗi phân tích & kích hoạt xác thực cho ChatGPT, Gemini và DeepSeek Web (xử lý token URL-encoded và bypass Cloudflare WebView).
2. **Mở Kho Nguồn Trực Tuyến Bằng Trình Duyệt:** Thêm nút mở trình duyệt ngoài trên TopAppBar, trong màn hình lỗi mạng, trên từng thẻ nguồn (YCKCEO, MiaoGongZi, VBook), và mở lối dẫn từ menu quản lý nguồn sách.
3. **Lỗi Regex Bố Cục Chương & Tối Ưu Hiển Thị EPUB Chuẩn:** Bổ sung bộ quy tắc regex mục lục tiếng Việt cho sách ngoài; loại bỏ hoàn toàn lỗi tự tiện chèn thụt lề `\u3000\u3000` làm hỏng thẻ `<usehtml>` của EPUB; tắt `reSegment` phá vỡ HTML; bảo toàn 100% ý đồ nghệ thuật gốc của người tạo EPUB (drop cap, căn lề CSS, thơ, bảng biểu).

---

## 2. Phân Bổ Các Phase Thực Hiện

| Phase | Tên Phase | Nội Dung Trọng Tâm | Chi Tiết |
|---|---|---|---|
| **Phase 01** | **Nạp Cookies JSON Web Providers** | Thêm File Picker tệp JSON, URL-decode token DeepSeek, auto-extract JWT token ChatGPT không cần WebView, trích xuất cookie Gemini | [phase-01-cookies-import.md](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/plans/261104-0845-fix-cookies-sourcehub-epub-layout/phase-01-cookies-import.md) |
| **Phase 02** | **Mở Kho Nguồn Bằng Trình Duyệt** | Thêm nút `Icons.Default.OpenInBrowser` trên TopBar `BookSourceHubScreen`, nút mở trên Error Card, mở URL từng nguồn, và lối dẫn trong `BookSourceActivity` | [phase-02-source-hub-browser.md](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/plans/261104-0845-fix-cookies-sourcehub-epub-layout/phase-02-source-hub-browser.md) |
| **Phase 03** | **Regex Mục Lục Tiếng Việt & Chuẩn Bố Cục EPUB** | Thêm regex chương tiếng Việt vào `txtTocRule.json`; sửa lỗi chèn `\u3000\u3000` làm hỏng `<usehtml>` trong `ContentProcessor.kt` và `TextChapterLayout.kt`; bảo toàn bố cục EPUB gốc | [phase-03-epub-layout-regex.md](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/plans/261104-0845-fix-cookies-sourcehub-epub-layout/phase-03-epub-layout-regex.md) |
| **Phase 04** | **Kiểm Thử & Biên Dịch Xác Minh** | Viết unit tests cho Cookie Parser, Regex Tiếng Việt, Format EPUB; kiểm tra biên dịch `:app:compileAppDebugKotlin` | [phase-04-testing.md](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/plans/261104-0845-fix-cookies-sourcehub-epub-layout/phase-04-testing.md) |

---

## 3. Rủi Ro & Biện Pháp Kiểm Soát
- **Rủi ro 1:** Token DeepSeek chứa ký tự đặc biệt hoặc JSON nhúng sâu.
  - *Giải pháp:* Giải mã đệ quy `URLDecoder.decode()` kết hợp JSON parse kiểm tra key `value` hoặc token raw.
- **Rủi ro 2:** Cloudflare trên WebView chặn xác thực ChatGPT.
  - *Giải pháp:* Trích xuất trực tiếp `accessToken` hoặc `__Secure-next-auth.session-token` từ JSON đã nạp mà không chuyển hướng WebView bắt load trang `/api/auth/session`.
- **Rủi ro 3:** Sách TXT tiếng Việt có định dạng chương dị biệt.
  - *Giải pháp:* Tạo bộ regex đa dạng từ chuẩn phổ biến (`Chương \d+`, `Hồi \d+`, `Quyển \d+`, `Ngoại truyện`) đến chữ Hán-Việt (`Chương Một`, `Chương Thứ...`).
- **Rủi ro 4:** Vỡ bố cục khi người dùng bật/tắt `paragraphIndent`.
  - *Giải pháp:* Bóc tách các đoạn HTML/special blocks ra khỏi quy trình thêm `paragraphIndent` ở cả `ContentProcessor` và `TextChapterLayout`.

---

## 4. Cam Kết Trinity Protocol
- ⛔ **TUYỆT ĐỐI KHÔNG VIẾT CODE** cho đến khi User phản hồi duyệt (`/code` hoặc "ok").
