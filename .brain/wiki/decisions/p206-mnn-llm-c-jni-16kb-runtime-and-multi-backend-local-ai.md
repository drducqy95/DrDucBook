---
title: P206: MNN-LLM C++ JNI 16KB Runtime and Multi-Backend Local AI
type: decision
slug: p206-mnn-llm-c-jni-16kb-runtime-and-multi-backend-local-ai
category: decisions
created: 2026-12-20T15:09:01
updated: 2026-12-20T15:09:01
status: active
source: /plan
tags: ["p206", "local-ai", "mnn", "architecture", "auto"]
---

# P206: MNN-LLM C++ JNI 16KB Runtime and Multi-Backend Local AI

Context: Qwen2.5-0.5B and Spark-1.7B Story MNN ZIP packages exist in catalog but crashed requireGguf on import and lacked MNN Transformer C++ JNI runtime. Rationale: Route MNN ZIPs through NlpModelImporter with file-first detectModelId and integrate 64-bit 16KB-aligned MnnLlmNativeBridge alongside llama.cpp GGUF and ONNX. Impact: Enables low-RAM offline novel translation across both MNN models.
