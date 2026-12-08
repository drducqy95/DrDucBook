---
title: TtsModelManager/AssetDelivery - UI_ORCHESTRATION_AND_CATALOG_FILTER Pattern
type: pattern
slug: ttsmodelmanagerassetdelivery-ui-orchestration-and-catalog-filter-pattern
category: patterns
created: 2026-10-15T13:03:20
updated: 2026-10-15T13:03:20
status: active
source: /debug
tags: ["TtsModelManager/AssetDelivery", "UI_ORCHESTRATION_AND_CATALOG_FILTER", "auto-generated"]
---

# TtsModelManager/AssetDelivery - UI_ORCHESTRATION_AND_CATALOG_FILTER Pattern

> [!WARNING]
> **Origin:** `ERR_0061`
> **Module:** `TtsModelManager/AssetDelivery` | **Type:** `UI_ORCHESTRATION_AND_CATALOG_FILTER`

## 🚨 The Issue

**Message:** 
```text
Phần TTS cục bộ trong Cài đặt giao diện đọc cần cắt sang Cài đặt TTS; Rút gọn tên thành Cài đặt TTS; Bổ sung các config reader trong Cài đặt TTS; Danh mục voice thiếu Valtec & ZeroTTS; TTS Extension VBook chưa hiển thị trong Cài đặt TTS
```

**Root Cause:** 
TtsModelManagerScreen chỉ hiển thị LocalTtsModel mà bỏ sót HttpTTS/VBook extensions từ Room DB; AssetDeliveryCatalogResolver chỉ trả về ttsPiperVoiceAssets bỏ sót releaseEligibleTtsVoiceCatalog (Valtec, ZeroTTS); ReadConfigScreen còn giữ block local_tts dư thừa; thiếu các cấu hình playback ReadTtsConfig tại Cài đặt TTS

## 🛠️ The Fix

1) Cắt block local_tts khỏi ReadConfigScreen; 2) Đổi tên tts_setting thành Cài đặt TTS; 3) Mở rộng TtsModelManagerViewModel và TtsModelManagerScreen tích hợp toàn bộ config reader (tốc độ, audio focus, wake lock, stream, preload, interval, clear cache, system TTS); 4) Mở rộng AssetDeliveryCatalogResolver tải đầy đủ releaseEligibleTtsVoiceCatalog cho voice catalog; 5) Tích hợp observe httpTTSDao và VbookTtsEngine.syncInstalledPlugins hiển thị đầy đủ VBook TTS extensions trong Cài đặt TTS

**Files Affected:**
- `app/src/main/java/io/legado/app/ui/config/tts/TtsModelManagerScreen.kt`
- `app/src/main/java/io/legado/app/ui/config/tts/TtsModelManagerViewModel.kt`
- `app/src/main/java/io/legado/app/ui/config/tts/TtsModelManagerContract.kt`
- `app/src/main/java/io/legado/app/domain/model/AssetDeliveryModels.kt`
- `app/src/main/java/io/legado/app/ui/config/readConfig/ReadConfigScreen.kt`
- `app/src/main/java/io/legado/app/help/vbook/VbookTtsEngine.kt`

## 🛡️ Prevention

> [!TIP]
> - Check for similar issues in `TtsModelManager/AssetDelivery` module
> - Add test case to prevent regression
