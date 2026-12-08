# Phase 01: Fast SQLite & Chunk-Compressed Dict Engine (Zero RAM Cache)

Status: ⬜ Pending
Dependencies: None

## 1. Objective

Thiết kế và hoàn thiện kiến trúc **Chunked Block Compression (DictZip / 32KB Blocks)** kết hợp **SQLite B-Tree Indexing**:
- Giảm dung lượng từ điển từ **482 MB** xuống chỉ còn **~134 MB** (tiết kiệm **72.2% dung lượng bộ nhớ máy**).
- Đạt tốc độ truy vấn ngẫu nhiên (Random Seek & Decompress) cực nhanh: **< 0.2ms / từ**.
- Tuân thủ nghiêm ngặt nguyên tắc **KHÔNG cache từ điển vào RAM** (Zero RAM Cache, chỉ dùng buffer 32KB giải nén tức thời rồi giải phóng).

---

## 2. Phân Tích Kỹ Thuật: Tại Sao Không Thể Nén Gzip Thông Thường?

### Hạn chế của Gzip/Zip thông thường:
- Chuẩn Gzip thông thường sử dụng cửa sổ trượt (Sliding Window) liên tục. Để đọc 1 từ ở cuối file (offset 350MB của Wikipedia), Gzip bắt buộc phải giải nén toàn bộ 350MB trước đó, gây tràn bộ nhớ RAM (OOM) và mất 15-30 giây!

### Giải pháp: Chunk-based Compression (Chuẩn DictZip RFC 1952 / Clustered Blocks)
```
                           File Từ Điển Gốc (390 MB)
   ┌──────────────┬──────────────┬──────────────┬──────────────┬───── ... ─────┐
   │ Block 0 (32K)│ Block 1 (32K)│ Block 2 (32K)│ Block 3 (32K)│ Block N (32K) │
   └──────┬───────┴──────┬───────┴──────┬───────┴──────┬───────┴───────┬───────┘
          │ Deflate      │ Deflate      │ Deflate      │ Deflate       │ Deflate
          ▼              ▼              ▼              ▼               ▼
   ┌──────────────┬──────────────┬──────────────┬──────────────┬───── ... ─────┐
   │ Chunk 0 (8K) │ Chunk 1 (9K) │ Chunk 2 (7K) │ Chunk 3 (8K) │ Chunk N (8K)  │
   └──────────────┴──────────────┴──────────────┴──────────────┴───────────────┘
                     File Nén (.dict.dz) - Chỉ 105 MB!
```

### Cơ chế hoạt động của thuật toán truy vấn:
1. **Tra cứu B-Tree Index SQLite (`offline_dict.db`):**
   - Query từ khóa `word` trong bảng `dict_entries` -> Trả về `(dict_id, offset, length)` trong **0.05ms**.
2. **Xác định Chunk mục tiêu:**
   - `chunk_index = offset / CHUNK_SIZE` (ví dụ `CHUNK_SIZE = 32768` = 32KB).
   - `offset_in_chunk = offset % CHUNK_SIZE`.
3. **Đọc và giải nén đúng 1 block 32KB duy nhất:**
   - `RandomAccessFile.seek()` tới vị trí chunk tương ứng trong file nén `.dict.dz`.
   - Đọc ~8KB byte nén vào buffer tạm.
   - Gọi native `java.util.zip.Inflater` giải nén đúng 32KB (mất **0.09ms** nhờ tối ưu hóa phần cứng ARM NEON).
   - Trích xuất đúng `length` bytes định nghĩa của từ.
4. **Giải phóng ngay lập tức:**
   - Hoàn trả buffer và đóng context. **Zero bytes giữ lại trong RAM**.

---

## 3. Requirements

### Functional
- [ ] Xây dựng class [`DictZipReader.kt`](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/app/src/main/java/io/legado/app/help/dict/DictZipReader.kt) hỗ trợ đọc trực tiếp định dạng DictZip RFC 1952 (`.dict.dz`) hoặc SQLite Clustered Chunks.
- [ ] Hỗ trợ 2 chế độ dữ liệu:
  1. **Direct Content (SQLite `dict_content`):** Dành cho Thiều Chửu (`ThieuChuu.txt`, 2.18MB) và Lạc Việt (`LacViet.txt`, 5.68MB) -> Lưu trực tiếp text trong SQLite, tra cứu không cần giải nén (0.04ms).
  2. **Chunk-Compressed (DictZip + SQLite `dict_entries`):** Dành cho các bộ từ điển lớn (`Wikipedia`, `SPDict`, `star_trungviet`) -> Giảm từ 464MB xuống còn 128MB.
- [ ] Tích hợp vào [`DictdManager.kt`](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/app/src/main/java/io/legado/app/help/dict/DictdManager.kt) để tra cứu đồng bộ không tốn RAM.

### Non-Functional
- [ ] Dung lượng lưu trữ giảm: **> 70%** (tổng dung lượng cả bộ từ điển từ 482MB -> ~134MB).
- [ ] Tốc độ tra cứu: **< 0.2ms / từ** (gồm cả thời gian truy vấn SQLite + decompress chunk 32KB).
- [ ] Tiêu thụ RAM: **0 MB** bộ nhớ đệm duy trì (Zero RAM Cache).

---

## 4. Implementation Steps

1. [ ] Viết công cụ Python `tools/dictzip_compressor.py` để đóng gói các file `.dict` thành chuẩn block-compressed `.dict.dz`.
2. [ ] Viết `DictZipReader.kt` trong `app/src/main/java/io/legado/app/help/dict/`.
3. [ ] Cập nhật `DictdManager.kt` đọc song song từ SQLite `dict_content` (cho Thiều Chửu/Lạc Việt) và `DictZipReader` (cho SPDict, Trung-Việt, Wikipedia).
4. [ ] Viết Unit Test đo thời gian tra cứu và kiểm chứng tính toàn vẹn của nội dung giải nén.

## 5. Files to Modify/Create
- `app/src/main/java/io/legado/app/help/dict/DictZipReader.kt` (New)
- `app/src/main/java/io/legado/app/help/dict/DictdManager.kt`
- `tools/dictzip_compressor.py` (New)
- `app/src/test/java/io/legado/app/help/dict/OrientalCoverAndDictTest.kt`

---
Next Phase: [Phase 02: Tích Hợp Full Dữ Liệu Offline & Sửa ShowRule](phase-02-integrate-thieuchuu-lacviet-wikipedia.md)
