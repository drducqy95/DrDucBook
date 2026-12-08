---
title: Fine-tune Qwen 2.5 0.5B MNN for Novels (Zh-Vi & En-Vi) vs Hy-MT2 via Kaggle KRun
type: decision
slug: fine-tune-qwen-25-05b-mnn-for-novels-via-kaggle-krun
category: decisions
created: 2026-11-07T04:30:00
updated: 2026-11-07T04:46:00
status: active
source: /plan
tags: ["qwen", "mnn", "krun", "kaggle", "finetune", "hy-mt", "en-vi"]
---

# Fine-tune Qwen 2.5 0.5B MNN for Novels (Zh-Vi & En-Vi) vs Hy-MT2 via Kaggle KRun

Context: Base model Qwen 2.5 0.5B MNN runs ultra-fast and lightweight on mobile (350MB, 20+ tps) but suffers from pronoun drift, weak Sino-Vietnamese fluency, and anchor loss on real webnovels. Compared to Hy-MT2 1.8B GGUF (461MB, strong native En-Vi but weak on Sino-Vietnamese cultivation terms, slow 9 tps, high RAM 750MB), Qwen 0.5B lacks specialized translation tuning.

Rationale: Fine-tune LoRA on 50k multi-task webnovel pairs (25k Zh-Vi, 15k En-Vi, 5k QT, 5k JSON) enforcing 100% adherence to Legado's LocalAiTranslationPrompt pipeline (Glossary anchoring, exact paragraph count, genre-specific pronoun style) and export to MNN INT4 using KRun on Kaggle Free Tier.

Alternatives: Rely solely on Hy-MT2 (too heavy for <=4GB RAM devices, crashes frequently), 1.5B model (heavy).

Impact: Delivers a dual-direction (Zh-Vi & En-Vi) offline novel translation engine under 340MB, 22 tps, 450MB RAM with strict entity preservation.
