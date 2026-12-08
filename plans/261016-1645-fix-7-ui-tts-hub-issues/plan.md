# MASTER PLAN — P85: KHẮC PHỤC 7 VẤN ĐỀ UI/TTS/HUB & NÂNG CẤP CHẤT LƯỢNG DỊCH QT, BỘ BÓC TÁCH THỰC THỂ NER

> **Milestone ID:** `P85`  
> **Dự án:** `legado-with-MD3-main` (DrDucBook)  
> **Phiên bản:** `v1.0 (Database v113)`  
> **Điều chỉnh theo phản hồi người dùng:**
> 1. **KHÔNG tạo mục mới trong Không gian**: Hoàn thiện các phần tải cũ. Model AI dịch & phân tích thực thể (Hachimi MT, UIE-Micro, LLM) đặt tại Kho tải trong **Cài đặt Dịch**. Model TTS đặt tại **Danh mục Voice (Cài đặt TTS)**.
> 2. **Khắc phục lỗi dính chữ trong dịch QT**: Sửa hàm `needsWordSeparator`, bổ sung đầy đủ dấu câu kết thúc/mở ngoặc/gạch ngang và ranh giới từ.
> 3. **Khắc phục chất lượng kém của phân tích thực thể NER**: Loại bỏ n-gram mù quáng, thêm bộ lọc từ dừng (Stop Words), sửa hàm `sigmoid` và tích hợp kết quả UIE-Micro thực chất vào bộ lọc ứng viên.

---

## 1. PHÂN TÍCH NGUYÊN NHÂN GỐC RỄ (RCA)

### A. Vấn đề 1 & 2: Avatar nguồn trong suốt & Sticky Header Khám Phá
- `ExploreDiscoverySourceAvatarButton` có nền xám đục `surfaceVariant` và gọi `BookSourceAvatar` bị hardcode bo góc vuông `RoundedCornerShape(10.dp)`.
- Dòng danh mục nằm trong item cuộn của `LazyVerticalGrid` nên bị trôi mất khi cuộn xem truyện.

### B. Vấn đề 3: Lỗi nhập model TTS Piper
- `PiperDirectOnnxEngine` cố ép kiểu tensor qua reflection `outputs[0].value as Array<*>` thay vì đọc trực tiếp native `(outputs[0] as OnnxTensor).floatBuffer`.
- `CascadingG2pFrontend` Tier 3b nuốt chửng các từ Latin tiếng Việt không dấu (`xin`, `chao`) biến thành âm vị tiếng Anh sai lệch.
- `PROBE_TEXT = "Xin chao."` không dấu và thiếu log chẩn đoán.

### C. Vấn đề 4: Icon nguồn trực tuyến & Tìm kiếm kho VBook
- Thiếu `OnlineSourceAvatar` hiển thị ảnh đại diện/favicon của từng nguồn trong kho Yckceo và VBook.
- Tab VBook hoàn toàn thiếu ô `SearchBar` để lọc plugin theo tên, tác giả, mô tả.

### D. Vấn đề 5: Tràn icon dòng cuối giao diện Audiobook
- `ReadAloudSheet` chứa 5 nút hành động dùng `MediumTonalButton` (56dp) không có `weight(1f)` và nhãn dài, làm nút Cài đặt bị tràn khỏi mép màn hình thiết bị thật.

### E. Vấn đề 6: Tối ưu hiển thị, chống tràn và vỡ chữ toàn bộ UI
- Loại bỏ các `width` cố định trên các card, dialog; kích hoạt `softWrap = true`, `maxLines` và `TextOverflow.Ellipsis`.

### F. Vấn đề Điều chỉnh 1: Hoàn Thiện Hệ Thống Asset Delivery Có Sẵn: Tải Trực Tiếp, Chống Rớt Mạng & Tự Động Nhập App (Không Mở Link)
- **Tận dụng 100% nền tảng có sẵn:** `AssetDeliveryRepository` (tải resumable với HTTP Range, Direct Mirror HF, xác thực SHA-256), `AssetDeliveryImportRepository` (tự động nạp TTS, NMT, NLP, LLM, GGUF), `AssetDeliveryCatalogResolver` và `AssetDeliveryScreen`.
- **Gỡ bỏ rào cản Supabase Auth trong `AssetDeliveryUseCase` & `AssetDeliveryViewModel`:** Cho phép tải trực tiếp qua Direct Mirror không bắt buộc đăng nhập tài khoản.
- **Tối ưu chống rớt mạng:** Giữ nguyên file tạm `.part`, hỗ trợ tự động tiếp tục (Resume) qua HTTP Range khi có mạng trở lại mà không tải lại từ 0%.
- **Sửa điều hướng (Không mở link ngoài):** Thay thế các lệnh `context.openUrl` bằng điều hướng Navigation 3 in-app vào `MainRouteAssetDelivery(catalogId)`.
- **Vị trí chuẩn:** Đặt tại **Cài đặt Dịch (`TranslationConfigScreen`)** cho model AI (UIE-Micro, Hachimi MT, Qwen2.5, Hy-MT2) và **Danh mục Voice (`TtsModelManagerScreen`)** cho model TTS (Piper, ZeroTTS, Valtec). Không thêm mục mới vào Không gian (`WorkspaceScreen`).

### G. Vấn đề Điều chỉnh 2: Lỗi dính chữ trong dịch QT
- Hàm `needsWordSeparator(previous, next)` trong `QuickTranslationRepository.kt`:
  - Chỉ kiểm tra `previous in inlineTerminators` với tập ký tự hạn hẹp (chỉ `, . ; : ! ?`).
  - **Thiếu hoàn toàn:** dấu ngoặc kép đóng (`"`, `”`, `’`, `'`, `»`), dấu ngoặc đơn/vuông đóng (`)`, `]`), dấu gạch ngang (`-`, `—`), dấu ngã đối thoại (`~`), dấu ba chấm (`…`).
  - Khi từ đi liền sau dấu ngoặc kép hoặc gạch ngang (ví dụ `"Đi thôi"hắn nói` hay `-Ta hiểu`), hàm trả về `false` $\implies$ DÍNH CHỮ.
  - Khi từ đi trước dấu mở ngoặc kép `“`, `"`, `(`, `[`: `nextIsWord` trả về `false` vì dấu ngoặc không phải chữ/số $\implies$ DÍNH CHỮ (`nói"Ta không đi"`).

### H. Vấn đề Điều chỉnh 3: Lỗi phân tích NER chất lượng rất kém
- **N-gram mù quáng:** `addRun()` sinh tất cả các cụm từ 2 đến 6 ký tự ở mọi vị trí của văn bản tiếng Trung mà không có từ điển phân đoạn hay stop words.
- **Quy tắc gán nhãn ngây thơ:** Mọi cụm 2-4 ký tự tiếng Trung xuất hiện $\ge 2$ lần không khớp quy tắc khác đều bị ép thành `PERSON` (Nhân vật) và viết hoa: `"可以"` $\to$ `"Khả Dĩ"`, `"什么"` $\to$ `"Thập Ma"`, `"知道"` $\to$ `"Tri Đạo"`...
- **Thiếu Chinese Stop Words:** Không lọc các hư từ, liên từ, đại từ phổ biến nhất (`我, 你, 他, 的, 了, 着, 在, 是, 有, 和, 因为, 所以`...).
- **Lỗi hàm Sigmoid trong `UieMicroOnnxEngine`:** Dòng 298: `if (x in 0.0f..1.0f) x else 1.0f / (1.0f + exp(-x))` làm sai lệch toàn bộ xác suất của logits mô hình trong khoảng 0 đến 1!
- **UIE không dùng để lọc:** Kết quả UIE chỉ dùng để gán nhãn phụ, trong khi danh sách ứng viên vẫn lấy từ 40.000 n-gram rác.

---

## 2. KẾ HOẠCH TRIỂN KHAI CHI TIẾT THEO CÁC PHASE

```mermaid
flowchart TD
    P1["Phase 01: Avatar Trong Suốt & Sticky Header Khám Phá"] --> P2["Phase 02: Khắc Phục Lỗi Nhập Model TTS & Luận Âm G2P"]
    P2 --> P3["Phase 03: Icon Nguồn Trực Tuyến & Tìm Kiếm Kho VBook"]
    P3 --> P4["Phase 04: Thu Gọn Thanh Điều Khiển Cuối Màn Hình Đọc To"]
    P4 --> P5["Phase 05: Sửa Triệt Để Lỗi Dính Chữ trong Dịch QT"]
    P5 --> P6["Phase 06: Tái Thiết Lập Động Cơ Bóc Tách Thực Thể NER"]
    P6 --> P7["Phase 07: Hoàn Thiện Kho Tải trong Cài Đặt Dịch & Danh Mục Voice"]
    P7 --> P8["Phase 08: Tối Ưu Toàn Bộ UI, Kiểm Thử & Build Debug APK"]
```

---

## 3. DANH SÁCH FILE CÁC PHASE CHI TIẾT

1. [`phase-01-explore-avatar-transparent-and-sticky-header.md`](phase-01-explore-avatar-transparent-and-sticky-header.md)
2. [`phase-02-tts-import-engine-and-g2p-fix.md`](phase-02-tts-import-engine-and-g2p-fix.md)
3. [`phase-03-source-hub-icons-and-vbook-search.md`](phase-03-source-hub-icons-and-vbook-search.md)
4. [`phase-04-audiobook-bottom-bar-compact.md`](phase-04-audiobook-bottom-bar-compact.md)
5. [`phase-05-qt-spacing-and-separator-fix.md`](phase-05-qt-spacing-and-separator-fix.md)
6. [`phase-06-ner-and-entity-extraction-fix.md`](phase-06-ner-and-entity-extraction-fix.md)
7. [`phase-07-model-download-hub-parity.md`](phase-07-model-download-hub-parity.md)
8. [`phase-08-verification-and-build.md`](phase-08-verification-and-build.md)
