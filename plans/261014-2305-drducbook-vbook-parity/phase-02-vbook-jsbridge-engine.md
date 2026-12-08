# Phase 02: VBook JSBridge Protocol & Runtime Environment

- **Mã phase:** `PHASE-02`
- **Trạng thái:** ✅ DONE
- **Độ ưu tiên:** Cao (Core Architecture)
- **Mục tiêu:** Nâng cấp `VbookExecutor` sang chuẩn `JSBridge.execFunction(data)` của vBook 1.0.9, nạp `core.js` và `crypto.js` shim.

---

## 1. YÊU CẦU KỸ THUẬT (SPECIFICATIONS)

1. **Chuẩn hóa Giao diện `JSBridge`:**
   - Thay vì tiêm các hàm native riêng lẻ (`_nativeFetch`, `_nativeLoad`), tạo đối tượng `JSBridge` kế thừa `IdScriptableObject` tương tự `kc8.java`:
     ```kotlin
     class VbookJsBridgeObject(private val dispatcher: VbookBridgeDispatcher) : IdScriptableObject() {
         init {
             activatePrototypeMap(MAX_PROTOTYPE_ID)
         }
         override fun execIdCall(...) {
             // Lấy mảng tham số, gọi dispatcher.dispatch(functionName, args)
         }
     }
     ```
   - Định nghĩa hàm proxy JS toàn cục trong `core.js`:
     ```javascript
     function __(data) {
         return JSBridge.execFunction(data);
     }
     ```
2. **Nhúng Thư viện Chuẩn (Assets Prelude):**
   - Đưa hai tệp sau vào `app/src/main/assets/vbook/`:
     - `core.js`: Cung cấp `fetch()`, `_HttpResponse`, `Html.parse()`, `Response.success()`, `Qt.translate()`, `WebSocket()`, `Browser()`.
     - `crypto.js`: Cung cấp toàn bộ API của CryptoJS shim kết nối qua `JSBridge.execFunction`.
   - Trong `VbookExecutor.executeScript()`: Khởi tạo Context Rhino với `languageVersion = 200` (ES6), nạp `core.js` + `crypto.js` trước khi thực thi script của extension.
3. **Cơ chế Gọi Hàm Entry Point:**
   - Script của extension khai báo hàm `execute(...)`.
   - `VbookExecutor` gọi trực tiếp `execute` qua Rhino Function Call với danh sách tham số chuẩn.
   - Nhận về chuỗi JSON kết quả `{"code": 0, "data": ...}` và bóc tách thành Domain Model.

---

## 2. CÁC TỆP CẦN TẠO / SỬA ĐỔI

- `app/src/main/assets/vbook/core.js`: Thư viện chuẩn bóc tách DOM & HTTP.
- `app/src/main/assets/vbook/crypto.js`: CryptoJS shim gia tốc native.
- `app/src/main/java/io/legado/app/help/vbook/VbookJsBridgeObject.kt`: Lớp Scriptable triển khai `JSBridge.execFunction`.
- `app/src/main/java/io/legado/app/help/vbook/VbookBridgeDispatcher.kt`: Bộ điều phối phân phối lệnh tới các handler.
- `app/src/main/java/io/legado/app/help/vbook/VbookExecutor.kt`: Tái cấu trúc nạp prelude và thực thi script.

---

## 3. TIÊU CHÍ NGHIỆM THU (TEST CRITERIA)
- [x] Chạy thành công đoạn script kiểm thử: `fetch(url).html().select("div").text()`.
- [x] Chạy thành công các hàm mã hóa của `CryptoJS.MD5`, `CryptoJS.AES.encrypt`, `CryptoJS.AES.decrypt`.
- [x] Nhận và xử lý chuẩn xác cấu trúc `Response.success(data)`.
