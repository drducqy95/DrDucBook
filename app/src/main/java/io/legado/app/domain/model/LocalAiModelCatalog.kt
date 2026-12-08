package io.legado.app.domain.model

data class LocalAiCatalogModel(
    val id: String,
    val repository: String,
    val revision: String,
    val fileName: String,
    val downloadUrl: String,
    val sizeBytes: Long,
    val sha256: String,
    val contextWindow: Int,
    val defaultParams: AiGenerationParams,
    val artifactId: String = id,
)

object LocalAiModelCatalog {
    private const val HY_MT2_REPOSITORY = "Hugging Face/Drduc/Legadofork"
    private const val HY_MT2_REVISION = "2026-07-21"

    private val hyMt2DefaultParams = AiGenerationParams(
        temperature = 0.7f,
        maxOutputTokens = 4_096,
        topP = 0.6f,
        topK = 20,
        repetitionPenalty = 1.05f,
        reasoningLevel = AiReasoningLevel.OFF,
    )

    val hyMt2V1 = LocalAiCatalogModel(
        id = "hy-mt2-1.8b-stq-stride16",
        repository = HY_MT2_REPOSITORY,
        revision = HY_MT2_REVISION,
        fileName = "Hy-MT2-1.8B-1.25bit-original.gguf",
        downloadUrl = AssetDeliveryCatalog.downloadUri("hy-mt2-1.8b-stq-stride16"),
        sizeBytes = 461_860_800L,
        sha256 = "cc497fe8f033b52b3b8b00a7669e9661435432f9d4cd43f7ed24400c01507a93",
        contextWindow = 4_096,
        defaultParams = hyMt2DefaultParams,
    )

    val hyMt2V2 = LocalAiCatalogModel(
        id = "hy-mt2-1.8b-v2",
        repository = HY_MT2_REPOSITORY,
        revision = HY_MT2_REVISION,
        fileName = "Hy-MT2-1.8B-1.25bit-v2.gguf",
        downloadUrl = AssetDeliveryCatalog.downloadUri("hy-mt2-1.8b-v2"),
        sizeBytes = 461_860_800L,
        sha256 = "13a33fc4f72d5c92c439a65fd343696de4ccd0485bca84de2712bc0d8cc4e773",
        contextWindow = 4_096,
        defaultParams = hyMt2DefaultParams,
    )

    val hyMt2V2Stq42 = LocalAiCatalogModel(
        id = "hy-mt2-1.8b-v2-stq42",
        repository = HY_MT2_REPOSITORY,
        revision = HY_MT2_REVISION,
        fileName = "Hy-MT2-1.8B-1.25bit-v2-stq42.gguf",
        downloadUrl = AssetDeliveryCatalog.downloadUri("hy-mt2-1.8b-v2-stq42"),
        sizeBytes = 461_860_800L,
        sha256 = "dca0302d5bd54f70e90287332e4169305ca3602d1052c6480d49b732fcccefbc",
        contextWindow = 4_096,
        defaultParams = hyMt2DefaultParams,
    )


    val spark17bStoryMnnV1 = LocalAiCatalogModel(
        id = "spark-1.7b-story-mnn-v1",
        repository = "Hugging Face/drducqy/spark-1.7b-story-mnn",
        revision = "2026-11-09",
        fileName = "spark-1.7b-story-mnn-int4.zip",
        downloadUrl = AssetDeliveryCatalog.downloadUri(ExternalAssetCatalog.llmSpark17bStoryMnnAssetId),
        sizeBytes = 900_891_772L,
        sha256 = "5a8bf449ec301147e6626c7d11e6efaa52e336cfa3636c52cdb8c25f9c17cfa4",
        contextWindow = 8_192,
        defaultParams = AiGenerationParams(
            temperature = 0.25f,
            maxOutputTokens = 2_048,
            topP = 0.85f,
            topK = 40,
            repetitionPenalty = 1.15f,
            reasoningLevel = AiReasoningLevel.OFF,
        ),
    )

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

    val recommended: LocalAiCatalogModel = hyMt2V1
    val all: List<LocalAiCatalogModel> = listOf(hyMt2V1, hyMt2V2, hyMt2V2Stq42, spark17bStoryMnnV1, qwen25StoryMnnV1)
}
