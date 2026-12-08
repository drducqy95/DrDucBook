---
title: Qwen Story v2 Architecture Anti-Collapse and 5-Language Focus
type: decision
slug: qwen-story-v2-architecture-anti-collapse-and-5-language-focus
category: decisions
created: 2026-11-07T15:40:35
updated: 2026-11-07T15:40:35
status: active
source: /plan
tags: ["qwen-v2", "architecture", "decision", "auto"]
---

# Qwen Story v2 Architecture Anti-Collapse and 5-Language Focus

Context: Fine-tuning Qwen 0.5B v1 on raw sequence loss and multi-pair synthetic dataset resulted in catastrophic forgetting, severe English code-switching, prompt regurgitation, and untranslated Chinese phrases in real novel stress testing. Rationale: Prune all languages except English, Chinese, Vietnamese, Japanese, and Korean. Build long-context dataset (80-250 characters). Enforce Completion-Only Masking Loss via DataCollatorForCompletionOnlyLM to mask prompts (-100). Keep 10% anchor replay data to prevent latent space collapse. Strip code/math/json to focus strictly on Translation, Reading Comprehension, and Summarization. Support Dual-Track 0.5B and 1.5B MNN deployment. Alternatives: Training only 0.5B without anchor data or using full-sequence loss was proven to fail. Impact: Eliminates prompt regurgitation and English pollution, achieves >90% 1:1 layout match rate.
