package io.legado.app.domain.model

import java.net.URI

enum class AssetDeliveryArtifactKind {
    TRANSLATION,
    TTS,
    LOCAL_AI,
}

data class AssetDeliveryArtifact(
    val id: String,
    val displayName: String,
    val fileName: String,
    val sizeBytes: Long,
    val sha256: String,
    val kind: AssetDeliveryArtifactKind,
    val detail: String,
    val downloadable: Boolean = true,
    val downloadUnavailableReason: String? = null,
    val sourceFiles: List<ExternalAssetSourceFile> = emptyList(),
) {
    val mimeType: String
        get() = when (fileName.substringAfterLast('.', "").lowercase()) {
            "zip" -> "application/zip"
            "gguf" -> "application/octet-stream"
            else -> "application/octet-stream"
        }
}

sealed interface AssetDeliveryResolution {
    data class Single(val artifact: AssetDeliveryArtifact) : AssetDeliveryResolution
    data class Catalog(
        val id: String,
        val title: String,
        val artifacts: List<AssetDeliveryArtifact>,
    ) : AssetDeliveryResolution

    data class Invalid(val rawUri: String) : AssetDeliveryResolution
}

object AssetDeliveryCatalogResolver {

    fun resolve(rawUri: String): AssetDeliveryResolution {
        val trimmed = rawUri.trim()
        if (trimmed.isEmpty()) return AssetDeliveryResolution.Invalid(rawUri)

        // 1. Direct match with allArtifactsById (bare download artifact ID)
        allArtifactsById[trimmed]?.let { return AssetDeliveryResolution.Single(it) }

        // 2. Direct match with catalog (bare catalog ID or alias)
        val directCatalogArtifacts = catalogArtifacts(trimmed)
        if (directCatalogArtifacts.isNotEmpty()) {
            return AssetDeliveryResolution.Catalog(
                id = canonicalCatalogId(trimmed),
                title = catalogTitle(trimmed),
                artifacts = directCatalogArtifacts,
            )
        }

        // 3. Parse URI or path reference
        val reference = parseReference(trimmed) ?: return AssetDeliveryResolution.Invalid(rawUri)
        return when (reference.kind) {
            ParsedAssetKind.DOWNLOAD -> allArtifactsById[reference.id]
                ?.let(AssetDeliveryResolution::Single)
                ?: AssetDeliveryResolution.Invalid(rawUri)

            ParsedAssetKind.CATALOG -> {
                val artifacts = catalogArtifacts(reference.id)
                if (artifacts.isEmpty()) {
                    AssetDeliveryResolution.Invalid(rawUri)
                } else {
                    AssetDeliveryResolution.Catalog(
                        id = canonicalCatalogId(reference.id),
                        title = catalogTitle(reference.id),
                        artifacts = artifacts,
                    )
                }
            }
        }
    }

    fun allArtifacts(): List<AssetDeliveryArtifact> = allArtifactsById.values.toList()

    fun canonicalCatalogId(catalogId: String): String = when (catalogId.lowercase()) {
        ExternalAssetCatalog.ttsPiperVoiceCatalogId,
        ExternalAssetCatalog.ttsVoiceCatalogId,
        "tts", "tts-voices", "tts_voices", "tts-piper-voices", "tts_piper_voices", "voices", "voice" ->
            ExternalAssetCatalog.ttsVoiceCatalogId

        ExternalAssetCatalog.ggufCatalogId,
        "gguf", "local-ai", "local_ai", "hy-mt2", "local-ai-hy-mt2" ->
            ExternalAssetCatalog.ggufCatalogId

        ExternalAssetCatalog.translationCatalogId,
        "translation", "translation-models", "translation_models", "nmt" ->
            ExternalAssetCatalog.translationCatalogId

        ExternalAssetCatalog.nlpCatalogId,
        "nlp", "nlp-models", "nlp_models", "minirbt", "ner", "uie", "entity" ->
            ExternalAssetCatalog.nlpCatalogId

        ExternalAssetCatalog.llmCatalogId,
        "llm", "llm-models", "llm_models" ->
            ExternalAssetCatalog.llmCatalogId

        else -> catalogId
    }

    private fun catalogArtifacts(catalogId: String): List<AssetDeliveryArtifact> = when (canonicalCatalogId(catalogId)) {
        ExternalAssetCatalog.ttsVoiceCatalogId -> ExternalAssetCatalog.releaseEligibleTtsVoiceCatalog
            .map { it.toArtifact() }
            .sortedBy { it.displayName.lowercase() }

        ExternalAssetCatalog.ggufCatalogId -> LocalAiModelCatalog.all
            .map { it.toArtifact() }
            .sortedBy { it.displayName.lowercase() }

        ExternalAssetCatalog.translationCatalogId -> ExternalAssetCatalog.translationAssets
            .map { it.toArtifact() }
            .sortedBy { it.displayName.lowercase() }

        ExternalAssetCatalog.nlpCatalogId -> ExternalAssetCatalog.nlpAssets
            .map { it.toArtifact() }
            .sortedBy { it.displayName.lowercase() }

        ExternalAssetCatalog.llmCatalogId -> ExternalAssetCatalog.llmAssets
            .map { it.toArtifact() }
            .sortedBy { it.displayName.lowercase() }

        else -> emptyList()
    }

    private fun catalogTitle(catalogId: String): String = when (canonicalCatalogId(catalogId)) {
        ExternalAssetCatalog.ttsVoiceCatalogId -> "Danh mục giọng đọc & Model TTS"
        ExternalAssetCatalog.ggufCatalogId -> "Hy-MT2 GGUF models"
        ExternalAssetCatalog.translationCatalogId -> "Danh mục Model Dịch & Từ điển QT"
        ExternalAssetCatalog.nlpCatalogId -> "Danh mục Mô hình NLP (Bóc tách thực thể & quan hệ)"
        ExternalAssetCatalog.llmCatalogId -> "Danh mục Mô hình LLM Cục bộ (ONNX)"
        else -> catalogId
    }

    private fun parseReference(rawUri: String): ParsedAssetReference? {
        val trimmed = rawUri.trim()
        val uri = runCatching { URI(trimmed) }.getOrNull()
        if (uri != null && uri.scheme == AssetDeliveryCatalog.assetUriScheme) {
            val kind = when (uri.host) {
                "download" -> ParsedAssetKind.DOWNLOAD
                "catalog" -> ParsedAssetKind.CATALOG
                else -> return null
            }
            val id = uri.path?.trim('/')?.takeIf(String::isNotBlank) ?: return null
            if (!assetIdRegex.matches(id)) return null
            return ParsedAssetReference(kind = kind, id = id)
        }

        if (trimmed.startsWith("catalog/")) {
            val id = trimmed.removePrefix("catalog/").trim('/')
            if (id.isNotBlank() && assetIdRegex.matches(id)) {
                return ParsedAssetReference(kind = ParsedAssetKind.CATALOG, id = id)
            }
        }
        if (trimmed.startsWith("download/")) {
            val id = trimmed.removePrefix("download/").trim('/')
            if (id.isNotBlank() && assetIdRegex.matches(id)) {
                return ParsedAssetReference(kind = ParsedAssetKind.DOWNLOAD, id = id)
            }
        }

        return null
    }

    private val allArtifactsById: Map<String, AssetDeliveryArtifact> by lazy {
        buildList {
            addAll(ExternalAssetCatalog.externalPackageAssets.map { it.toArtifact() })
            addAll(ExternalAssetCatalog.releaseEligibleTtsVoiceCatalog.map { it.toArtifact() })
            addAll(LocalAiModelCatalog.all.map { it.toArtifact() })
        }.associateBy { it.id }
    }

    private fun ExternalPackageAsset.toArtifact(): AssetDeliveryArtifact {
        val artifactKind = when (category) {
            "nlp", "llm" -> AssetDeliveryArtifactKind.LOCAL_AI
            else -> AssetDeliveryArtifactKind.TRANSLATION
        }
        return AssetDeliveryArtifact(
            id = id,
            displayName = displayName,
            fileName = fileName,
            sizeBytes = sizeBytes,
            sha256 = sha256,
            kind = artifactKind,
            detail = category,
            downloadable = downloadable,
            downloadUnavailableReason = downloadUnavailableReason,
            sourceFiles = sourceFiles,
        )
    }

    private fun ExternalTtsVoiceAsset.toArtifact(): AssetDeliveryArtifact =
        AssetDeliveryArtifact(
            id = artifactId,
            displayName = displayName,
            fileName = fileName,
            sizeBytes = sizeBytes,
            sha256 = sha256,
            kind = AssetDeliveryArtifactKind.TTS,
            detail = engine,
            sourceFiles = sourceFiles,
        )

    private fun LocalAiCatalogModel.toArtifact(): AssetDeliveryArtifact =
        AssetDeliveryArtifact(
            id = artifactId,
            displayName = fileName.substringBeforeLast('.'),
            fileName = fileName,
            sizeBytes = sizeBytes,
            sha256 = sha256,
            kind = AssetDeliveryArtifactKind.LOCAL_AI,
            detail = "$repository@$revision",
        )

    private data class ParsedAssetReference(
        val kind: ParsedAssetKind,
        val id: String,
    )

    private enum class ParsedAssetKind {
        DOWNLOAD,
        CATALOG,
    }

    private val assetIdRegex = Regex("^[a-z0-9][a-z0-9._-]{1,127}$")
}
