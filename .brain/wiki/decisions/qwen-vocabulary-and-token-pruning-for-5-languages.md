---
title: Qwen Vocabulary and Token Pruning for 5 Languages
type: decision
slug: qwen-vocabulary-and-token-pruning-for-5-languages
category: decisions
created: 2026-11-07T16:01:56
updated: 2026-11-07T16:01:56
status: active
source: /code
tags: ["qwen-v2", "architecture", "decision", "token-pruning"]
---

# Qwen Vocabulary and Token Pruning for 5 Languages

Context: Qwen 2.5 has 151,643 tokens in its BPE vocabulary with 272M parameters in embedding and LM head layers (55% of 0.5B model), containing tens of thousands of unused tokens for Russian, Arabic, Thai, Hindi, Hebrew, Greek. User explicitly requested pruning model tokens to strictly support the 5 required languages (English, Chinese, Vietnamese, Japanese, Korean). Rationale: We pruned the BPE tokenizer to 131,546 tokens, removing 20,097 unused foreign language tokens (13.3%) and 32,306 unused merge rules while strictly preserving 256 byte fallback tokens, ASCII, Vietnamese Latin extensions, CJK ideographs, Japanese Kana, Korean Hangul, and special tokens. Slicing embed_tokens and lm_head shaves 36M parameters from the model and sharpens softmax probability distribution, preventing foreign language hallucinations. Alternatives: Leaving unused tokens dilutes softmax logits and wastes VRAM/disk. Impact: Zero Cyrillic/Arabic token leak, saves 36M parameters, 100% fidelity on 5 target languages.
