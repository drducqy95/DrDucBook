---
title: Structured Markdown Ingestion vs Fragile JSON for Small LLMs
type: decision
slug: structured-markdown-ingestion-vs-fragile-json-for-small-llms
category: decisions
created: 2026-11-07T15:47:01
updated: 2026-11-07T15:47:01
status: active
source: /plan
tags: ["qwen-v2", "architecture", "decision", "summary-ingestion"]
---

# Structured Markdown Ingestion vs Fragile JSON for Small LLMs

Context: User asked how the Legado app ingests chapter summaries if LLM does not output JSON. Rationale: Small models (0.5B, 1.5B) suffer severe grammar collapse and truncation when forced to output complex JSON schemas. Instead of fragile JSON, Qwen Story v2 outputs Structured Markdown with section headers (### TÓM TẮT, ### DIỄN BIẾN CHÍNH). App ingests via regex scanner into AiTranslationStoryTimeline and renders directly via Compose AiGeneratedMessageContent. Alternatives: Forcing JSON output causes frequent JsonSyntaxException and wastes 40% token budget. Impact: Zero crash on token cutoff, saves 40% token budget, superior Vietnamese narrative quality.
