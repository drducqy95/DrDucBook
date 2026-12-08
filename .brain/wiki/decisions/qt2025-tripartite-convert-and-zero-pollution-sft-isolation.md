---
title: QT2025 Tripartite Convert and Zero-Pollution SFT Isolation
type: decision
slug: qt2025-tripartite-convert-and-zero-pollution-sft-isolation
category: decisions
created: 2026-11-09T18:45:43
updated: 2026-11-09T18:45:43
status: active
source: /plan
tags: ["dataset", "qt2025", "zero-pollution", "sft", "m193"]
---

# QT2025 Tripartite Convert and Zero-Pollution SFT Isolation

Context: Cần cung cấp cột convert QT2025 để người dùng đối chiếu nhanh nhưng không được làm bẩn dữ liệu huấn luyện. Rationale: Tách biệt hoàn toàn tầng hiển thị 3 cột và trích xuất dataset; dataset chỉ lấy NER, REL và Raw ZH - Dịch Chuẩn VI. Alternatives: Lưu trộn text convert với dịch chuẩn (bị loại vì làm suy giảm chất lượng LLM). Impact: Đảm bảo mô hình học được ngôn ngữ tự nhiên, không bị nhiễm phong cách thô ráp của QT.
