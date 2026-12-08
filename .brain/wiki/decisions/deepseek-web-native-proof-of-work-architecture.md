---
title: DeepSeek Web Native Proof-of-Work Architecture
type: decision
slug: deepseek-web-native-proof-of-work-architecture
category: decisions
created: 2026-10-19T10:15:37
updated: 2026-10-19T10:15:37
status: active
source: /plan
tags: ["deepseek-web", "pow", "architecture", "auto"]
---

# DeepSeek Web Native Proof-of-Work Architecture

Context: DeepSeek Web chat.deepseek.com requires solving client-side PoW challenge DeepSeekHashV1 via create_pow_challenge before completion requests. Rationale: Implementing pure Kotlin multithreaded Keccak-256 solver satisfies the challenge under 100ms without heavy external wasm engines. Alternatives: WebView JS evaluation (too heavy/flaky), server proxy (requires external server). Impact: Enables native 100% reliable DeepSeek Web chatbot & translation directly inside DrDucBook.
