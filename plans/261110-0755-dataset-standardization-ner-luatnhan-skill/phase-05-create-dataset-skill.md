# Phase 05: Xây Dựng Skill Chuyên Sâu Tạo & Quản Trị Dataset (`story-dataset-engineer`)

Status: ⬜ Pending
Dependencies: Phase 01, Phase 02, Phase 03, Phase 04

## 1. Mục Tiêu (Objective)
Xây dựng một Agent Skill hoàn chỉnh, chuyên sâu và chuẩn hóa theo kiến trúc Antigravity Trinity Kernel:
**`story-dataset-engineer`**
Đảm bảo Agent có thể tự động hóa toàn diện quy trình tạo, thẩm định, làm sạch, và đóng gói dataset song ngữ truyện Trung - Việt cho huấn luyện mô hình ngôn ngữ lớn (LLM).

## 2. Vị Trí Lưu Trữ Của Skill
1. **Local Workspace:** `.agents/skills/story-dataset-engineer/`
2. **Global Config:** `C:\Users\vanki\.gemini\config\skills/story-dataset-engineer/`

## 3. Cấu Trúc Thành Phần Của Skill

```
story-dataset-engineer/
├── SKILL.md                          # Hướng dẫn quy trình, prompt, nguyên tắc vàng, schema
├── references/
│   ├── ner_schema_spec.md            # Đặc tả chuẩn cú pháp raw=dịch, cấm chú thích, cấm //
│   ├── international_names_guide.md  # Hướng dẫn phiên âm tên Tây, Nhật, Hàn
│   ├── luatnhan_grammar_patterns.md  # Bảng mẫu luật nhân và cấu trúc ngữ pháp tiếng Việt
│   └── quality_gates_matrix.md       # Ma trận ngưỡng chất lượng (tỷ lệ từ, độ dài, lọc rác)
└── scripts/
    ├── auto_ner_extractor.py         # Script tự động trích xuất thực thể theo chuẩn raw=dịch
    ├── auto_rel_miner.py             # Script tự động khai thác ma trận xưng hô A->B, B->A
    ├── dataset_quality_auditor.py    # Script quét và phát hiện lỗi lệch ngữ nghĩa, rác
    ├── format_converter.py           # Script xuất dataset sang ChatML, Alpaca, HF Datasets
    └── luatnhan_validator.py         # Script kiểm định quy tắc ngữ pháp QuickTranslator
```

## 4. Các Tính Năng Cốt Lõi Được Quy Định Trong Skill
1. **Quy chuẩn NER bắt buộc:** Chỉ chấp nhận `raw=dịch`. Tự động bóc tách bí danh thành từng dòng đơn lẻ.
2. **Quy chuẩn Quan hệ xưng hô (REL):** Tự động phát hiện cặp nhân vật và lập bảng xưng hô 2 chiều.
3. **Quy tắc tên ngoại lai:** Phân loại thể loại truyện (Đông phương, Tây phương, Nhật Bản Anime, Kinh dị) để chọn bộ quy chuẩn dịch tên phù hợp.
4. **Cổng kiểm soát chất lượng (Quality Gate):**
   - Loại bỏ câu có tỷ lệ từ bất thường (`word_ratio < 0.45` hoặc `> 2.2`).
   - Loại bỏ watermark trang web (`truyenfull`, `metruyenchu`, `dtv-ebook`...).
   - Kiểm tra bảo toàn thực thể (Entity Preservation Check).
   - Kiểm tra Zero-Pollution (Tuyệt đối không lẫn bản Convert thô vào mẫu train).

## 5. Tiêu Chí Kiểm Thử (Test Criteria)
- [ ] Tệp `SKILL.md` hợp lệ với YAML frontmatter và đầy đủ hướng dẫn thực thi.
- [ ] Tất cả các script trong `scripts/` chạy thử nghiệm thành công không phát sinh ngoại lệ.
- [ ] Skill xuất hiện trong danh mục skills sẵn sàng của Antigravity Agent.
