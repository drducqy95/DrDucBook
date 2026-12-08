# Phase 05: MNN INT4 Export & Multi-Genre Benchmark (Pure Zh-Vi & Mixed Foreign Entities)

Status: ⬜ Pending
Dependencies: Phase 04

## Objective
Kiểm định toàn diện chất lượng mô hình MNN INT4 Block-64 v3 trên máy cục bộ và thiết bị di động Android.
Chạy bộ kiểm thử đa thể loại đối kháng (Multi-Genre Stress Test):
1. **Tiên hiệp / Vô hạn lưu thuần Trung:** Dịch 10 chương thực tế tác phẩm *Chủ Thần Đại Đạo*.
2. **Đồng nhân Anime/Manga:** Dịch chương thực tế tác phẩm *Theo Tử Thần Bắt Đầu Đánh Xuyên Qua Tổng Mạn Vô Hạn* (kiểm tra khả năng dịch tên riêng Nhật Bản/Latinh như Kurosaki Ichigo, Aizen, Unohana, Zanpakuto).
3. **Tây phương kỳ huyễn:** Dịch chương thực tế tác phẩm *Hành Trình Vu Sư* (kiểm tra khả năng dịch tên phương Tây như Grimm, Ham, Tử Tước Phủ).

## Requirements

### Functional
- [ ] Giải nén mô hình v3 vào `data/models/qwen25_story_mnn_v3/`:
  - `llm.mnn`, `llm.mnn.weight`, `tokenizer.mtok`, `mnn_config.json`.
- [ ] Chạy unit test kiểm tra suy luận `tools/test_mnn_v3_infer.py`:
  - Đảm bảo dừng chuẩn xác tại `<|im_end|>`.
  - Không còn bất kỳ từ tiếng Anh rác hay ký tự loạn ngữ nào.
  - Tuân thủ 100% Glossary các danh từ riêng Hán-Việt và danh từ phương Tây/Nhật Bản.
- [ ] Chạy pipeline dịch tự động 10 chương thực tế qua `tools/translate_full_novel.py`:
  - Dịch trọn vẹn 10 chương đầu của *Chủ Thần Đại Đạo* (`tools/Test model/Chủ Thần Đại Đạo_Cổ Nguyệt Cư Sĩ.txt`).
  - Ghi nhận báo cáo vào `tools/Test model/full_translation/Chủ_Thần_Đại_Đạo/summary_10_chapters_v3.json`.
  - Thẩm định độ chính xác chuyển ngữ thực thể ngoại lai trên *Theo Tử Thần* và *Hành Trình Vu Sư*.
  - Đo đạc tốc độ suy luận (Tokens/s), RAM tiêu thụ đỉnh (Peak RSS MB), và tỷ lệ bảo toàn bố cục 1:1.

## Implementation Steps
1. Viết script kiểm thử đa thể loại `tools/test_mnn_v3_multi_genre.py`.
2. Chạy dịch 10 chương *Chủ Thần Đại Đạo* và các chương mẫu Đồng nhân / Tây phương kỳ huyễn.
3. Cập nhật `project_progress.json` đánh dấu hoàn tất Milestone P190.
4. Cập nhật `all_global_errors.jsonl` đánh dấu RESOLVED cho lỗi `ERR_192`.

## Files to Create/Modify
- `tools/test_mnn_v3_multi_genre.py` - Script kiểm thử đa thể loại v3.
- `tools/translate_full_novel.py` - Cấu hình đường dẫn mô hình v3.
- `data/models/qwen25_story_mnn_v3/` - Thư mục chứa mô hình MNN v3.

## Test Criteria
- [ ] 10/10 chương dịch thành công không vấp lỗi ngữ pháp hay ngắt câu.
- [ ] Tên riêng Anime (Aizen, Unohana...) và Tây phương (Grimm...) được giữ nguyên dạng chuẩn xác, không bị dịch bậy thành nghĩa đen Hán tự.
- [ ] Tỷ lệ dừng câu đạt 100% (không có đoạn nào bị cắt cụt do chạm trần 1536 tokens).
- [ ] RAM tiêu thụ tối đa dưới 420 MB cho bản 0.5B và dưới 900 MB cho bản 1.5B trên Android.

---
End of Milestone P190.