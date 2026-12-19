package io.legado.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AssetDeliveryCatalogResolverTest {

    @Test
    fun resolvesPinnedDownloadUriToArtifactMetadata() {
        val resolution = AssetDeliveryCatalogResolver.resolve(
            ExternalAssetCatalog.quickTranslationCleanZipUrl,
        )

        val single = resolution as AssetDeliveryResolution.Single
        assertEquals(ExternalAssetCatalog.quickTranslationCleanAssetId, single.artifact.id)
        assertEquals("legado-qt-clean-20260721.zip", single.artifact.fileName)
        assertEquals(AssetDeliveryArtifactKind.TRANSLATION, single.artifact.kind)
    }

    @Test
    fun resolvesPiperCatalogToDownloadableArtifacts() {
        val resolution = AssetDeliveryCatalogResolver.resolve(
            ExternalAssetCatalog.ttsPiperVoiceFolderUrl,
        )

        val catalog = resolution as AssetDeliveryResolution.Catalog
        assertEquals(ExternalAssetCatalog.ttsVoiceCatalogId, catalog.id)
        assertEquals(34, catalog.artifacts.size)
        assertTrue(catalog.artifacts.any { it.id == ExternalAssetCatalog.ttsValtecModelAssetId })
        assertTrue(catalog.artifacts.any { it.id == ExternalAssetCatalog.ttsZeroTtsBaseAssetId })
        assertTrue(catalog.artifacts.any { it.id.startsWith("tts-zerotts-") })
        assertTrue(catalog.artifacts.any { it.id.startsWith("tts-piper-") })
        assertTrue(catalog.artifacts.all { it.mimeType == "application/zip" || it.id == ExternalAssetCatalog.ttsVieNeuTurboAssetId })
        assertFalse(catalog.artifacts.any { it.id in blockedPiperArtifactIds })
    }

    @Test
    fun resolvesBareCatalogIdsAndAliases() {
        val testCases = listOf(
            "translation-models" to ExternalAssetCatalog.translationCatalogId,
            "translation" to ExternalAssetCatalog.translationCatalogId,
            "nlp-models" to ExternalAssetCatalog.nlpCatalogId,
            "nlp" to ExternalAssetCatalog.nlpCatalogId,
            "llm-models" to ExternalAssetCatalog.llmCatalogId,
            "llm" to ExternalAssetCatalog.llmCatalogId,
            "local-ai-hy-mt2" to ExternalAssetCatalog.ggufCatalogId,
            "gguf" to ExternalAssetCatalog.ggufCatalogId,
            "tts-voices" to ExternalAssetCatalog.ttsVoiceCatalogId,
            "tts" to ExternalAssetCatalog.ttsVoiceCatalogId,
        )

        testCases.forEach { (input, expectedId) ->
            val resolution = AssetDeliveryCatalogResolver.resolve(input)
            assertTrue("Expected Catalog for '$input'", resolution is AssetDeliveryResolution.Catalog)
            val catalog = resolution as AssetDeliveryResolution.Catalog
            assertEquals("Catalog ID mismatch for '$input'", expectedId, catalog.id)
            assertTrue("Artifacts should not be empty for '$input'", catalog.artifacts.isNotEmpty())
        }
    }

    @Test
    fun resolvesAllFolderUrls() {
        val folders = listOf(
            ExternalAssetCatalog.translationFolderUrl to ExternalAssetCatalog.translationCatalogId,
            ExternalAssetCatalog.nlpFolderUrl to ExternalAssetCatalog.nlpCatalogId,
            ExternalAssetCatalog.llmFolderUrl to ExternalAssetCatalog.llmCatalogId,
            ExternalAssetCatalog.ggufFolderUrl to ExternalAssetCatalog.ggufCatalogId,
            ExternalAssetCatalog.ttsVoiceFolderUrl to ExternalAssetCatalog.ttsVoiceCatalogId,
        )

        folders.forEach { (url, expectedId) ->
            val resolution = AssetDeliveryCatalogResolver.resolve(url)
            assertTrue("Expected Catalog for '$url'", resolution is AssetDeliveryResolution.Catalog)
            val catalog = resolution as AssetDeliveryResolution.Catalog
            assertEquals("Catalog ID mismatch for '$url'", expectedId, catalog.id)
            assertTrue("Artifacts should not be empty for '$url'", catalog.artifacts.isNotEmpty())
        }
    }

    @Test
    fun resolvesBareArtifactIdsDirectly() {
        val artifactIds = listOf(
            ExternalAssetCatalog.quickTranslationCleanAssetId,
            ExternalAssetCatalog.ttsValtecModelAssetId,
            ExternalAssetCatalog.nlpMinirbtH288AssetId,
            ExternalAssetCatalog.llmQwen2505bAssetId,
        )

        artifactIds.forEach { id ->
            val resolution = AssetDeliveryCatalogResolver.resolve(id)
            assertTrue("Expected Single for '$id'", resolution is AssetDeliveryResolution.Single)
            val single = resolution as AssetDeliveryResolution.Single
            assertEquals(id, single.artifact.id)
        }
    }

    @Test
    fun resolvesPathBasedCatalogAndDownloadUris() {
        val catResolution = AssetDeliveryCatalogResolver.resolve("catalog/translation-models")
        assertTrue(catResolution is AssetDeliveryResolution.Catalog)
        assertEquals(ExternalAssetCatalog.translationCatalogId, (catResolution as AssetDeliveryResolution.Catalog).id)

        val dlResolution = AssetDeliveryCatalogResolver.resolve("download/translation-quick-clean")
        assertTrue(dlResolution is AssetDeliveryResolution.Single)
        assertEquals(ExternalAssetCatalog.quickTranslationCleanAssetId, (dlResolution as AssetDeliveryResolution.Single).artifact.id)
    }

    @Test
    fun rejectsLicensePendingPiperDirectDownloads() {
        blockedPiperArtifactIds.forEach { artifactId ->
            val resolution = AssetDeliveryCatalogResolver.resolve(
                AssetDeliveryCatalog.downloadUri(artifactId),
            )

            assertTrue(resolution is AssetDeliveryResolution.Invalid)
        }
    }

    @Test
    fun resolvesLocalAiCatalogToGgufArtifacts() {
        val resolution = AssetDeliveryCatalogResolver.resolve(
            ExternalAssetCatalog.ggufFolderUrl,
        )

        val catalog = resolution as AssetDeliveryResolution.Catalog
        assertEquals(LocalAiModelCatalog.all.size, catalog.artifacts.size)
        assertTrue(catalog.artifacts.all { it.kind == AssetDeliveryArtifactKind.LOCAL_AI })
        assertTrue(catalog.artifacts.all { it.fileName.endsWith(".gguf") || it.fileName.endsWith(".zip") })
    }

    @Test
    fun allCatalogSourceFilesHaveValidChecksumAndSize() {
        val allCatalogs = listOf(
            ExternalAssetCatalog.ttsVoiceCatalogId,
            ExternalAssetCatalog.translationCatalogId,
            ExternalAssetCatalog.nlpCatalogId,
            ExternalAssetCatalog.llmCatalogId,
        )

        val hex64Regex = Regex("^[a-fA-F0-9]{64}$")
        allCatalogs.forEach { catalogId ->
            val res = AssetDeliveryCatalogResolver.resolve(catalogId)
            assertTrue("Catalog resolution failed for $catalogId", res is AssetDeliveryResolution.Catalog)
            val catalog = res as AssetDeliveryResolution.Catalog
            catalog.artifacts.forEach { artifact ->
                artifact.sourceFiles.forEach { src ->
                    assertTrue(
                        "Artifact ${artifact.id} source ${src.fileName} has invalid SHA-256: '${src.sha256}' (length=${src.sha256.length})",
                        src.sha256.matches(hex64Regex),
                    )
                    assertTrue(
                        "Artifact ${artifact.id} source ${src.fileName} has non-positive size: ${src.sizeBytes}",
                        src.sizeBytes > 0L,
                    )
                }
            }
        }
    }

    @Test
    fun rejectsUnknownInternalAssetUri() {
        val resolution = AssetDeliveryCatalogResolver.resolve(
            "${AssetDeliveryCatalog.assetUriScheme}://download/missing-package",
        )

        assertTrue(resolution is AssetDeliveryResolution.Invalid)
    }

    private companion object {
        val blockedPiperArtifactIds = setOf(
            "tts-piper-indo_goreng",
            "tts-piper-john",
            "tts-piper-mattheo",
            "tts-piper-mattheo1",
        )
    }
}
