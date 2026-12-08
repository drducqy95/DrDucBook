# Phase 01: VBook DRM & Native Decryption Engine

- **Mã phase:** `PHASE-01`
- **Trạng thái:** ✅ DONE
- **Độ ưu tiên:** Cao (Critical Path)
- **Mục tiêu:** Cho phép `drducbook` giải mã và nạp thành công các BookSource vBook bị mã hóa (encrypted sources V1 & V2).

---

## 1. YÊU CẦU KỸ THUẬT (SPECIFICATIONS)

1. **JNI Native Bridge:**
   - Tạo class `com.reader.crypto.SourceCryptoNative` tương thích 100% chữ ký hàm JNI của `libvbcrypto.so`:
     - `v1Decrypt(source: String, author: String, ciphertext: ByteArray): ByteArray?`
     - `v1Encrypt(source: String, author: String, plaintext: ByteArray): ByteArray?`
     - `v2Decrypt(source: String, author: String, envelope: ByteArray): ByteArray?`
     - `v2Encrypt(source: String, author: String, salt: ByteArray, plaintext: ByteArray): ByteArray?`
   - Đặt file `libvbcrypto.so` vào thư mục `app/src/main/jniLibs/arm64-v8a/libvbcrypto.so`.
2. **Thuật toán Xử lý Payload Envelope:**
   - Xây dựng lớp `VbookCryptoManager` trong `io.legado.app.help.vbook`:
     - Xử lý hoán vị ký tự Base64:
       `x0P1Xx` $\rightarrow$ `+`
       `x0P2Xx` $\rightarrow$ `/`
       `x0P3Xx` $\rightarrow$ `=`
     - Kiểm tra 3 byte Magic Header: `0xA7, 0xE4, 0x1D` (tương ứng `{-89, -28, 29}`).
     - Nếu byte 4 == `0x02` $\rightarrow$ Gọi `v2Decrypt(source, author, payload)`.
     - Nếu không có Magic Header $\rightarrow$ Fallback gọi `v1Decrypt(source, author, payload)`.
3. **Bộ nhớ đệm trong RAM (Decrypted Script Cache):**
   - Cache các đoạn code đã giải mã trong RAM bằng `ConcurrentHashMap<String, String>` để tránh giải mã lặp lại nhiều lần gây tốn CPU.
   - Tuyệt đối không ghi tệp code giải mã xuống đĩa để bảo vệ bản quyền nguồn.
4. **Cấu hình Proguard / R8 Rule:**
   - Thêm vào `app/proguard-rules.pro`:
     ```proguard
     -keep class com.reader.crypto.SourceCryptoNative { *; }
     ```

---

## 2. CÁC TỆP ĐÃ TẠO / SỬA ĐỔI

- `app/src/main/jniLibs/arm64-v8a/libvbcrypto.so`: Sao chép từ APK vBook decompile (20,232 bytes).
- `app/src/main/java/com/reader/crypto/SourceCryptoNative.kt`: JNI bridge class.
- `app/src/main/java/io/legado/app/help/vbook/VbookCryptoManager.kt`: Điều phối bóc tách payload, un-obfuscate Base64, RAM cache và gọi native.
- `app/src/main/java/io/legado/app/help/vbook/VbookExecutor.kt`: Chuyển tiếp `VbookScriptCodec.decrypt` sang `VbookCryptoManager`.
- `app/proguard-rules.pro`: Thêm rule bảo vệ class `com.reader.crypto.**`.
- `app/src/test/java/io/legado/app/help/vbook/VbookCryptoManagerTest.kt`: Bộ unit test xác thực logic Base64 tokens, Envelope Header và fallback AES.

---

## 3. TIÊU CHÍ NGHIỆM THU (TEST CRITERIA)
- [x] Tải thư viện `System.loadLibrary("vbcrypto")` mà không bị `UnsatisfiedLinkError` trên arm64-v8a.
- [x] Tích hợp logic un-obfuscate token Base64 (`x0P1Xx`, `x0P2Xx`, `x0P3Xx`).
- [x] Kiểm tra Magic bytes `0xA7, 0xE4, 0x1D` và Version `0x02` V2 Envelope.
- [x] Bộ unit test `VbookCryptoManagerTest` PASS 100%.
- [x] Đã biên dịch và build thành công APK Debug: `app-app-arm64-v8a-debug.apk` và `app-app-universal-debug.apk`.

