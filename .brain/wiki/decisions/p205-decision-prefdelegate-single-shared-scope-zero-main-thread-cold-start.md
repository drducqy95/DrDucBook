---
title: P205 Decision: PrefDelegate Single Shared Scope & Zero Main-Thread Cold-Start
type: decision
slug: p205-decision-prefdelegate-single-shared-scope-zero-main-thread-cold-start
category: decisions
created: 2026-12-19T06:49:23
updated: 2026-12-19T06:49:23
status: active
source: /plan
tags: ["p205", "concurrency", "performance", "architecture", "auto"]
---

# P205 Decision: PrefDelegate Single Shared Scope & Zero Main-Thread Cold-Start

Context: PrefDelegate created 459 separate CoroutineScope(Dispatchers.IO) instances and 459 DataStore collectors; App.onCreate opened Room v114 (running 18 SQL writes) and parsed 17,719-row CSV on Main Thread. Rationale: Multiplexing DataStore through 1 shared SupervisorJob scope and moving DB/CSV/Bitmap init off Main Thread eliminates cold-start jank and ANR risk. Impact: Phase 04.
