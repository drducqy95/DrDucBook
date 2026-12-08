# -*- coding: utf-8 -*-
import os

path = "app/src/main/java/io/legado/app/domain/model/ExternalAssetCatalog.kt"
with open(path, "r", encoding="utf-8") as f:
    content = f.read()

target1 = 'const val llmQwen2505bAssetId = "llm-qwen25-05b-onnx"'
repl1 = target1 + '\n    const val llmQwen2505bStoryMnnAssetId = "llm-qwen25-05b-story-mnn"'
if target1 in content and "llmQwen2505bStoryMnnAssetId" not in content:
    content = content.replace(target1, repl1, 1)

target2 = 'val llmQwen2505bZipUrl = AssetDeliveryCatalog.downloadUri(llmQwen2505bAssetId)'
repl2 = target2 + '\n    val llmQwen2505bStoryMnnZipUrl = AssetDeliveryCatalog.downloadUri(llmQwen2505bStoryMnnAssetId)'
if target2 in content and "llmQwen2505bStoryMnnZipUrl" not in content:
    content = content.replace(target2, repl2, 1)

asset_block = """        ExternalPackageAsset(
            id = llmQwen2505bStoryMnnAssetId,
            displayName = "Qwen2.5-0.5B Story MNN INT4 (P188 Dual-Direction Zh-Vi and En-Vi)",
            fileName = "qwen2.5-0.5b-story-mnn-v1.zip",
            downloadUrl = llmQwen2505bStoryMnnZipUrl,
            sizeBytes = 261_359_999L,
            sha256 = "c43525def45993a06240cb53905d023a8587f474958ebac5dc0a8a2403bea502",
            category = "llm",
            sourceFiles = listOf(
                ExternalAssetSourceFile(
                    fileName = "llm.mnn",
                    downloadUrl = "",
                    sizeBytes = 678_400L,
                ),
                ExternalAssetSourceFile(
                    fileName = "llm.mnn.weight",
                    downloadUrl = "",
                    sizeBytes = 278_321_152L,
                ),
                ExternalAssetSourceFile(
                    fileName = "config.json",
                    downloadUrl = "",
                    sizeBytes = 1_283L,
                ),
                ExternalAssetSourceFile(
                    fileName = "tokenizer.json",
                    downloadUrl = "",
                    sizeBytes = 11_421_892L,
                ),
            ),
        ),
"""

target3 = "val llmAssets: List<ExternalPackageAsset> = listOf(\r\n"
if target3 not in content:
    target3 = "val llmAssets: List<ExternalPackageAsset> = listOf(\n"

if target3 in content and "llmQwen2505bStoryMnnAssetId" not in content.split("val llmAssets")[1]:
    content = content.replace(target3, target3 + asset_block, 1)

with open(path, "w", encoding="utf-8") as f:
    f.write(content)
print("Updated ExternalAssetCatalog.kt successfully.")

# Update LocalAiModelCatalog.kt
catalog_path = "app/src/main/java/io/legado/app/domain/model/LocalAiModelCatalog.kt"
with open(catalog_path, "r", encoding="utf-8") as f:
    cat_content = f.read()

story_model_code = """
    val qwen25StoryMnnV1 = LocalAiCatalogModel(
        id = "qwen2.5-0.5b-story-mnn-v1",
        repository = "Hugging Face/drducqy/qwen2.5-0.5b-story-mnn",
        revision = "2026-11-07",
        fileName = "qwen2.5-0.5b-story-mnn-v1.zip",
        downloadUrl = AssetDeliveryCatalog.downloadUri(ExternalAssetCatalog.llmQwen2505bStoryMnnAssetId),
        sizeBytes = 261_359_999L,
        sha256 = "c43525def45993a06240cb53905d023a8587f474958ebac5dc0a8a2403bea502",
        contextWindow = 4_096,
        defaultParams = AiGenerationParams(
            temperature = 0.6f,
            maxOutputTokens = 2_048,
            topP = 0.8f,
            topK = 30,
            repetitionPenalty = 1.05f,
            reasoningLevel = AiReasoningLevel.OFF,
        ),
    )
"""

if "qwen25StoryMnnV1" not in cat_content:
    cat_target = "    val recommended: LocalAiCatalogModel = hyMt2V1"
    cat_content = cat_content.replace(cat_target, story_model_code + "\n" + cat_target, 1)
    cat_content = cat_content.replace("listOf(hyMt2V1, hyMt2V2, hyMt2V2Stq42)", "listOf(hyMt2V1, hyMt2V2, hyMt2V2Stq42, qwen25StoryMnnV1)")
    with open(catalog_path, "w", encoding="utf-8") as f:
        f.write(cat_content)
    print("Updated LocalAiModelCatalog.kt successfully.")

# Update NlpModelRegistry.kt
nlp_path = "app/src/main/java/io/legado/app/model/nlp/NlpModelRegistry.kt"
with open(nlp_path, "r", encoding="utf-8") as f:
    nlp_content = f.read()

if "QWEN25_05B_STORY_MNN_ID" not in nlp_content:
    c_target = "const val QWEN25_05B_ID = ExternalAssetCatalog.llmQwen2505bAssetId"
    nlp_content = nlp_content.replace(c_target, c_target + "\n        const val QWEN25_05B_STORY_MNN_ID = ExternalAssetCatalog.llmQwen2505bStoryMnnAssetId", 1)
    
    desc_target = "QWEN25_05B_ID to NlpModelDescriptor("
    desc_code = """            QWEN25_05B_STORY_MNN_ID to NlpModelDescriptor(
                id = QWEN25_05B_STORY_MNN_ID,
                displayName = "Qwen2.5-0.5B Story MNN INT4 (Legado Zh-Vi / En-Vi)",
                type = NlpModelType.GENERATIVE,
                requiredFiles = listOf("llm.mnn", "llm.mnn.weight", "config.json", "tokenizer.json"),
                minRamRequiredMb = 450,
                recommendedRamMb = 800,
            ),
"""
    nlp_content = nlp_content.replace(desc_target, desc_code + "            " + desc_target, 1)
    with open(nlp_path, "w", encoding="utf-8") as f:
        f.write(nlp_content)
    print("Updated NlpModelRegistry.kt successfully.")
