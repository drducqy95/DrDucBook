---
title: Intra-Chapter Segmentation and Pre-Export Book Styling Architecture
type: decision
slug: intra-chapter-segmentation-and-pre-export-book-styling-architecture
category: decisions
created: 2026-11-09T18:57:41
updated: 2026-11-09T18:57:41
status: active
source: /plan
tags: ["segmentation", "epub3", "styler", "drop-cap", "m193"]
---

# Intra-Chapter Segmentation and Pre-Export Book Styling Architecture

Context: Dataset cần chia nhỏ thành các segments cân bằng có kiểm soát độ dài và bảo toàn lời thoại. Đồng thời trước khi xuất EPUB cần cho phép người dùng tùy biến bố cục trang sách (ảnh, drop caps, icon phân cách, căn lề). Rationale: Phân đoạn segment nội bộ đảm bảo mô hình học được ngữ cảnh trọn vẹn không bị cắt cụt câu thoại; Pre-Export Styler đem lại chất lượng xuất bản sách điện tử chuyên nghiệp tương thích 100% mọi e-reader. Alternatives: Xuất thô không styling hoặc chỉ tách chương cấp 1 (thiếu linh hoạt). Impact: Nâng tầm công cụ thành hệ thống xuất bản và huấn luyện AI hoàn chỉnh.
