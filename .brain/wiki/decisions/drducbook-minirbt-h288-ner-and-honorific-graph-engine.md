---
title: DrDucBook MiniRBT-h288 NER and Honorific Graph Engine
type: decision
slug: drducbook-minirbt-h288-ner-and-honorific-graph-engine
category: decisions
created: 2026-11-06T16:12:38
updated: 2026-11-06T16:12:38
status: active
source: /plan
tags: ["ner", "minirbt", "story-memory", "relationship", "appellations", "architecture"]
---

# DrDucBook MiniRBT-h288 NER and Honorific Graph Engine

Context: Phân tích model NER của Vbook (ner.mnn 3.88MB, 4 nhãn thô, không quan hệ) và xây dựng model NER chuyên biệt của DrDucBook từ hfl/minirbt-h288. Rationale: hfl/minirbt-h288 (12.3M params, 6 layers, hidden 288) siêu nhẹ và chạy cực nhanh trên mobile (<5ms). Mở rộng lên 19 BIO labels tương ứng 9 danh mục EntityCategory và tích hợp StoryRelationshipCatalog tạo Graph xưng hô hai chiều. Alternatives: Dùng LLM lớn (quá chậm, tốn pin) hoặc UIE-Micro (24MB, nặng hơn). Impact: Phục vụ cả QuickDictionary và Story Memory Wiki với độ trễ tối thiểu.
