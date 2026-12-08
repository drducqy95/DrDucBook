---
title: Hybrid Two-Tier Mobile NLP Engine for Novel Story Memory
type: decision
slug: hybrid-two-tier-mobile-nlp-engine-for-novel-story-memory
category: decisions
created: 2026-10-16T08:06:28
updated: 2026-10-16T08:06:28
status: active
source: /plan
tags: ["nlp", "uie-micro", "qwen", "story-memory", "architecture"]
---

# Hybrid Two-Tier Mobile NLP Engine for Novel Story Memory

Context: Cần trích xuất thực thể, quan hệ, timeline và world building trên mobile mà không gây OOM hay hao pin. Rationale: Chọn PaddleNLP/uie-micro-zh (ONNX 24MB) cho Tier 1 quét batch thực thể và quan hệ trực diện; Qwen2.5-0.5B-Instruct (GGUF 350MB) cho Tier 2 tổng hợp timeline và thế giới quan (có fallback Cloud AI). Loại rbt3 và minirbt-h288 do thiếu extraction head. Alternatives: Dùng LLM cho toàn bộ (quá chậm, nóng máy) hoặc chỉ dùng regex (kém chính xác). Impact: Khả thi 100% trên phần cứng Android từ 4GB RAM trở lên.
