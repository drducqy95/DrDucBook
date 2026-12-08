# Phase 04: Multi-Genre Relationship Graph Engine Upgrade

Status: ⬜ Pending
Dependencies: Phase 01

## Objective
Nâng cấp toàn diện cơ chế nhận diện quan hệ và xưng hô đối ứng (Relationship & Honorifics Graph Engine) hỗ trợ đầy đủ 3 đại bối cảnh (Cổ đại, Hiện đại, Tây phương), giải quyết dứt điểm vấn đề bóc tách quan hệ ở các batch nhỏ (10 - 20 chương).

## Requirements
### Functional
1. **Kiến trúc Từ điển Xưng hô 3 Bối cảnh (`StoryRelationshipCatalog.kt`)**:
   - **Cổ đại / Tiên hiệp / Cung đình**:
     - Tông môn: 师徒 (师尊/师父 ↔ 徒儿/弟子), 同门 (师兄/师姐 ↔ 师弟/师妹), 门派掌门 ↔ 护法/长老
     - Triều đình / Cung quy: 君臣 (陛下/圣上/吾皇 ↔ 微臣/罪臣/草民), 储君 (太子殿下 ↔ 詹事/侍卫), Hậu cung (娘娘/本宫 ↔ 臣妾/婢子/奴才)
     - Gia tộc: 父子 (父亲/生父 ↔ 孩儿/犬子), 祖孙 (老祖/老太爷 ↔ 晚辈/孙儿), 兄弟 (兄长 ↔ 贤弟)
     - Giang hồ: 前辈 ↔ 晚辈, 道友 ↔ 道友, 掌柜 ↔ 客官/小二
   - **Hiện đại / Đô thị / Khoa huyễn**:
     - Công sở: 上下级 (总裁/董事长/总经理 ↔ 助理/秘书/员工/小张/小李), 商业伙伴 (王总/李董)
     - Gia đình: 夫妻 (老公/老婆/亲爱的), 父母 (爸/妈 ↔ 儿子/女儿), 兄弟姐妹 (哥/姐 ↔ 弟/妹)
     - Trường học: 师生 (教授/老师 ↔ 同学/学生), 学长学妹 (学长/学姐 ↔ 学弟/学妹), 室友
     - Nghề nghiệp: 医患 (医生/大夫 ↔ 患者/病人), 战友 (队长/长官 ↔ 队员), 警官/探长
   - **Tây phương / Quý tộc / Ma pháp**:
     - Quý tộc: 君主 (陛下/Your Majesty ↔ 封臣/卿), 贵族领主 (公爵/伯爵/领主阁下 ↔ 侍从/封臣/领民), 少爷/小姐 ↔ 执事/管家/仆人
     - Tôn giáo / Giáo hội: 教皇 (His Holiness), 枢机主教, 神父/牧师 ↔ 信徒/迷途的羔羊
     - Pháp sư & Kỵ sĩ: 导师/大魔法师 ↔ 魔法学徒, 团长/圣骑士 ↔ 侍从骑士
     - Khế ước: 主人 ↔ 使魔/魔宠, 始祖/长老 ↔ 纯血/眷属/血奴
2. **Cơ chế Dialogue Turn Parser & Adaptive Paragraph Context Window**:
   - Quét đồng xuất hiện linh hoạt theo từng đoạn văn (Paragraph Window lên đến 250 ký tự).
   - Phân tích cú pháp hội thoại trong ngoặc kép `“...”`: Tự động bắt cặp nhân vật trước lời thoại (người nói) và danh xưng trong lời thoại (người nghe).
   - Tự động gán quan hệ đối ứng hai chiều (Bidirectional Reciprocal Honorifics).
3. **Thuật toán Tích lũy Tiến trình cho Batch nhỏ (Progressive Accumulation)**:
   - Dù chỉ quét 5 hoặc 10 chương, engine tự động gom cụm các tín hiệu xưng hô đơn lẻ thành cạnh liên kết trong đồ thị nhân vật với `confidence_score` $\ge 0.70$.

## Implementation Steps
1. Mở rộng `StoryRelationshipCatalog.kt` và cấu trúc ontology phân nhóm theo 3 bối cảnh.
2. Cập nhật logic Python suy luận đồ thị trong `scripts/ai/ner/run_real_novel_benchmark.py`.
3. Tích hợp trực tiếp vào `AnalyzeDownloadedEntitiesUseCase.kt`.

## Files to Create/Modify
- `app/src/main/java/io/legado/app/model/nlp/StoryRelationshipCatalog.kt`
- `scripts/ai/ner/run_real_novel_benchmark.py`
- `app/src/main/java/io/legado/app/domain/usecase/ai/AnalyzeDownloadedEntitiesUseCase.kt`

## Test Criteria
- [ ] Chạy kiểm thử trên tập Golden Relationship Set (75 cặp) đạt Accuracy $\ge 88\%$.
- [ ] Bóc tách chính xác cả xưng hô Cổ đại, Hiện đại và Tây phương.
- [ ] Quét batch 10 chương đạt tối thiểu 3 - 5 cặp quan hệ hợp lệ.
