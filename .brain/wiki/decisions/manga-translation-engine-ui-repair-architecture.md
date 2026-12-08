---
title: Manga Translation Engine & UI Repair Architecture
type: decision
slug: manga-translation-engine-ui-repair-architecture
category: decisions
created: 2026-11-01T23:46:27
updated: 2026-11-01T23:46:27
status: active
source: /plan
tags: ["manga", "translation", "ui", "ocr", "auto"]
---

# Manga Translation Engine & UI Repair Architecture

Context: Manga reader translation produced fragmented bubbles, overlapping black-bordered white rectangles, single-word vertical columns, and background status artifacts. Rationale: Shift from 1-pass sequential greedy clustering to Spatial 2D Distance & IoU Graph; eliminate artificial black stroke borders; implement Elliptical line wrapping and adaptive auto-fit typography; isolate native MNN handles with mutexes. Impact: Completely restores natural comic reading experience, coherent translation sentences, and zero native crashes.
