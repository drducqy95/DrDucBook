---
title: Core Quad-Engine Generic Algorithms
type: decision
slug: core-quad-engine-generic-algorithms
category: decisions
created: 2026-10-20T10:06:28
updated: 2026-10-20T10:06:28
status: active
source: /plan
tags: ["game", "core-engine", "algorithms", "poisson-disc", "causal-graph", "cultivation-math", "decision"]
---

# Core Quad-Engine Generic Algorithms

Context: Xây dựng bộ tứ thuật toán lõi dùng chung trước khi đi vào thế giới quan chi tiết. Rationale: 4 Động cơ cốt lõi (1. OrganicTerrainEngine phi lưới Poisson Disc + Delaunay + Simplex Noise + Catmull-Rom Spline; 2. TemporalEventNpcEngine nhịp thời gian rời rạc + 2-Tier LOD + Utility AI; 3. TieredCausalEngine bể sự kiện 5 Tiers + DAG chuỗi nhân quả 5-30 năm; 4. CultivationMathEngine hàm thọ nguyên cấp số mũ + xác suất đột phá 3 kịch bản + chỉ số chiến lực) giúp tách biệt hoàn toàn thuật toán mô phỏng khỏi framework UI, bảo đảm 100% offline, kiểm thử JVM cực nhanh và tái sử dụng cho toàn bộ 6 vũ trụ. Impact: Codebase sạch sẽ, không trùng lặp code, thế giới sinh ra tự nhiên không khô cứng.
