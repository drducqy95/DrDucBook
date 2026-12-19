---
title: P205 Decision: Zero Client Secret Leak & Mandatory KtorServer Pairing/Same-Origin
type: decision
slug: p205-decision-zero-client-secret-leak-mandatory-ktorserver-pairingsame-origin
category: decisions
created: 2026-12-19T06:49:22
updated: 2026-12-19T06:49:22
status: active
source: /plan
tags: ["p205", "security", "architecture", "auto"]
---

# P205 Decision: Zero Client Secret Leak & Mandatory KtorServer Pairing/Same-Origin

Context: HF_DATASET_TOKEN, GOOGLE_DRIVE_API_KEY, GOOGLE_TRANSLATE_WEB_KEYS were compiled into BuildConfig of public GitHub Release APKs; temporaryAuthBypass defaulted to true in Release; KtorServer had CSWSH and unauthenticated LAN access. Rationale: Never ship private secrets in client APKs; gate debug bypass strictly by BuildConfig.DEBUG; require Same-Origin + rate-limited Pairing across LAN, Tunnel, and WebSockets. Impact: Phase 01.
