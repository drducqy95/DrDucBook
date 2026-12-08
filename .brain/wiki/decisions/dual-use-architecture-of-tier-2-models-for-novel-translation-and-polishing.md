---
title: Dual-Use Architecture of Tier 2 Models for Novel Translation and Polishing
type: decision
slug: dual-use-architecture-of-tier-2-models-for-novel-translation-and-polishing
category: decisions
created: 2026-10-16T08:32:12
updated: 2026-10-16T08:32:12
status: active
source: /plan
tags: ["translation", "qwen", "slm", "quick-dict", "dual-use"]
---

# Dual-Use Architecture of Tier 2 Models for Novel Translation and Polishing

Context: Tận dụng các mô hình Tier 2 (Qwen2.5-0.5B ONNX, BAAI Aquila-135M, RWKV-6) cho cả tác vụ dịch thuật và làm mượt truyện tiếng Trung sang tiếng Việt. Rationale: Người dùng chỉ cần tải 1 mô hình 320MB là có cả Story Memory, Timeline và Offline Local AI Translation. Kết hợp Gloss Injection từ QuickDictionary giúp câu dịch vừa thuần Việt vừa đúng 100% thuật ngữ tiên hiệp. Alternatives: Bắt người dùng tải thêm model NMT dịch riêng biệt gây tốn dung lượng. Impact: Đạt chất lượng dịch truyện cao cấp mà không tốn thêm tài nguyên bộ nhớ.
