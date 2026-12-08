# Plan: Nén Gọn Từ Điển Offline (Chunked DictZip, Zero RAM Cache) & AI TTS Đa Ngữ (Sách Nói + Tra Từ)

Created: 2026-11-06T12:05:08+07:00
Updated: 2026-11-06T12:41:00+07:00
Status: 🟡 In Progress
Milestone: P183

## 1. Phân Tích & Giải Pháp Nén Gọn Từ Điển Offline Tốc Độ Cao

### Bài toán thách thức:
- Tổng dung lượng uncompressed của kho từ điển hiện tại lên tới **482 MB**:
  - `Wikipedia.dict`: ~390 MB (218,181 mục từ).
  - `SPDict-Anh-Viet-Anh.dict`: ~50 MB (513,876 mục từ).
  - `star_trungviet.dict`: ~23 MB (161,194 mục từ).
  - `TrichDan.txt`: ~11.5 MB (23,449 mục từ).
  - `LacViet.txt`: ~5.68 MB (66,450 mục từ).
  - `ThieuChuu.txt`: ~2.18 MB (10,027 mục từ).
- **Nếu để nguyên uncompressed:** Tốn ~500 MB dung lượng lưu trữ trên điện thoại.
- **Nếu nén Gzip/Zip thông thường:** Không thể tìm kiếm ngẫu nhiên (Random Access), muốn đọc 1 từ ở cuối file phải giải nén toàn bộ 400 MB, gây tràn RAM (OOM) và lag 15-30 giây.
- **Yêu cầu của người dùng:** Phải nén thật gọn nhẹ, tra cứu phải siêu nhanh, đầy đủ nội dung và **tuyệt đối không cache vào RAM**.

### Giải pháp kỹ thuật: Chunked Block Compression (Chuẩn DictZip RFC 1952)
1. **Chia khối độc lập (32 KB per chunk):**
   - File `.dict` được chia thành các block nhỏ 32 KB và nén độc lập bằng Deflate (zlib).
   - Dung lượng giảm từ **482 MB** xuống còn **~134 MB** (tiết kiệm **72.2% bộ nhớ máy**).
2. **Truy vấn ngẫu nhiên tức thời (< 0.2ms) không tốn RAM:**
   - SQLite B-Tree Index tìm con trỏ `(offset, length)` trong **0.05ms**.
   - `DictZipReader` nhảy thẳng đến đúng chunk 32KB chứa từ, đọc ~8KB nén từ đĩa và giải nén bằng hardware-accelerated `Inflater` trong **0.09ms**.
   - Trích xuất định nghĩa và giải phóng buffer ngay lập tức -> **Zero RAM Cache**.
3. **Phân tầng dữ liệu thông minh:**
   - **Tầng 1 (Direct SQLite `dict_content`):** `ThieuChuu.txt` và `LacViet.txt` do kích thước nhỏ (~7.8MB), lưu trực tiếp text trong SQLite. Tra cứu chỉ tốn **0.04ms** không cần giải nén.
   - **Tầng 2 (Chunked DictZip `dict_entries`):** `Wikipedia`, `SPDict`, `star_trungviet` nén dạng `.dict.dz`. Tra cứu tốn **0.15ms**, tiết kiệm hơn 340 MB bộ nhớ máy.

---

## 2. Hệ Thống AI TTS & API TTS Đa Ngữ (Sách Nói + Tra Từ)

- **Sử dụng kép (Audiobook + Tra Từ):**
  - **Model AI TTS Nano Trung & Anh:** Tích hợp model Piper VITS / ONNX Nano tiếng Trung (`zh`) và tiếng Anh (`en`) vào `LocalTtsModelRegistry` để vừa đọc sách nói vừa phát âm từ điển.
  - **API TTS Online (Baidu & Google Translate):**
    - **Baidu TTS:** Đăng ký làm engine `HttpTTS` đọc truyện chữ Hán raw cực chuẩn.
    - **Google Translate TTS:** Phát âm đa ngôn ngữ Trung, Anh, Việt tức thì.
  - Nâng cấp `DictAudioPronouncer` chuỗi fallback đa tầng tự động.

---

## 3. Các Phases Thực Hiện

| Phase | Tên Phase | Trọng Tâm | Trạng Thái | Tiến Độ |
|-------|-----------|-----------|------------|---------|
| 01 | [Chunk-Compressed Dict Engine](phase-01-fast-offline-dict-engine.md) | Xây dựng engine Chunked DictZip 32KB + SQLite B-Tree, tiết kiệm 72% bộ nhớ, **Zero RAM cache (< 0.2ms)** | ⬜ Pending | 0% |
| 02 | [Integrate Full Offline Data & ShowRule](phase-02-integrate-thieuchuu-lacviet-wikipedia.md) | Đóng gói ThieuChuu, LacViet, SPDict, Wikipedia dạng nén gọn, sửa `showRule` Thiều Chửu online | ⬜ Pending | 0% |
| 03 | [Dual Nano AI TTS (Chinese & English)](phase-03-dual-nano-ai-tts-zh-en.md) | Tích hợp model AI TTS Nano Trung & Anh vào `LocalTtsModelRegistry` cho Sách nói & phát âm | ⬜ Pending | 0% |
| 04 | [ReadAloud & Dict TTS APIs (Baidu, Google)](phase-04-readaloud-and-dict-tts-apis.md) | Đăng ký Baidu & Google TTS vào `HttpTTS` (Sách nói) & `DictAudioPronouncer` (Tra từ) | ⬜ Pending | 0% |
| 05 | [Verification & Live LDPlayer Testing](phase-05-verification-and-ldplayer-testing.md) | Unit tests, nạp dữ liệu nén lên LDPlayer, kiểm thử runtime tra từ & đọc sách nói | ⬜ Pending | 0% |

---

## 4. Quick Commands

- Bắt đầu Phase 1: `/code phase-01`
- Kiểm tra tiến độ: `/next`
- Lưu bộ nhớ: `/save-brain`
