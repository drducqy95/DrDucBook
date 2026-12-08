---
title: HFL Training Recipe and BAAI RWKV Integration Architecture
type: decision
slug: hfl-training-recipe-and-baai-rwkv-integration-architecture
category: decisions
created: 2026-10-16T08:25:32
updated: 2026-10-16T08:25:32
status: active
source: /plan
tags: ["hfl", "fine-tuning", "baai", "rwkv", "story-memory", "architecture"]
---

# HFL Training Recipe and BAAI RWKV Integration Architecture

Context: Đánh giá tính khả thi huấn luyện hfl/minirbt-h288 cho tiểu thuyết và bổ sung BAAI Aquila-135M, RWKV-6. Rationale: Fine-tuning HFL 12.3M params hoàn toàn khả thi trong 1.5-3 giờ trên 1 GPU phổ thông bằng phương pháp Silver Labeling từ LLM. BAAI Aquila-135M ONNX là giải pháp lý tưởng cho máy 2GB-4GB RAM. RWKV-6 World sở hữu kiến trúc Linear RNN với RAM cố định O(1) giải quyết triệt để vấn đề context dài. Alternatives: Chỉ dựa vào UIE-Micro hoặc LLM lớn. Impact: Hệ thống đạt độ phủ 100% phần cứng từ máy 2GB đến 16GB RAM.
