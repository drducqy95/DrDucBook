package io.legado.app.domain.model

import io.legado.app.model.nlp.NlpModelRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NlpAssetDeliveryCatalogTest {

    @Test
    fun resolvesMiniRbtNerDownloadUri() {
        val resolution = AssetDeliveryCatalogResolver.resolve(
            ExternalAssetCatalog.nlpMinirbtH288ZipUrl
        )

        val single = resolution as AssetDeliveryResolution.Single
        assertEquals(ExternalAssetCatalog.nlpMinirbtH288AssetId, single.artifact.id)
        assertEquals("legado-nlp-minirbt-h288-onnx.zip", single.artifact.fileName)
        assertEquals(AssetDeliveryArtifactKind.LOCAL_AI, single.artifact.kind)
        assertEquals("nlp", single.artifact.detail)
    }

    @Test
    fun resolvesQwen25DownloadUri() {
        val resolution = AssetDeliveryCatalogResolver.resolve(
            ExternalAssetCatalog.llmQwen2505bZipUrl
        )

        val single = resolution as AssetDeliveryResolution.Single
        assertEquals(ExternalAssetCatalog.llmQwen2505bAssetId, single.artifact.id)
        assertEquals("legado-llm-qwen25-05b-onnx.zip", single.artifact.fileName)
        assertEquals(AssetDeliveryArtifactKind.LOCAL_AI, single.artifact.kind)
        assertEquals("llm", single.artifact.detail)
    }

    @Test
    fun resolvesRwkv6DownloadUri() {
        val resolution = AssetDeliveryCatalogResolver.resolve(
            ExternalAssetCatalog.llmRwkv604bZipUrl
        )

        val single = resolution as AssetDeliveryResolution.Single
        assertEquals(ExternalAssetCatalog.llmRwkv604bAssetId, single.artifact.id)
        assertEquals("legado-llm-rwkv7-g1d-04b-q8_0.zip", single.artifact.fileName)
        assertEquals("model.gguf", single.artifact.sourceFiles.single().fileName)
        assertEquals(501_498_208L, single.artifact.sizeBytes)
        assertEquals(AssetDeliveryArtifactKind.LOCAL_AI, single.artifact.kind)
        assertEquals("llm", single.artifact.detail)
    }

    @Test
    fun resolvesNlpAndLlmCatalogs() {
        val nlpResolution = AssetDeliveryCatalogResolver.resolve(ExternalAssetCatalog.nlpFolderUrl)
        val nlpCatalog = nlpResolution as AssetDeliveryResolution.Catalog
        assertEquals(ExternalAssetCatalog.nlpCatalogId, nlpCatalog.id)
        assertTrue(nlpCatalog.artifacts.any { it.id == ExternalAssetCatalog.nlpMinirbtH288AssetId })

        val llmResolution = AssetDeliveryCatalogResolver.resolve(ExternalAssetCatalog.llmFolderUrl)
        val llmCatalog = llmResolution as AssetDeliveryResolution.Catalog
        assertEquals(ExternalAssetCatalog.llmCatalogId, llmCatalog.id)
        assertTrue(llmCatalog.artifacts.any { it.id == ExternalAssetCatalog.llmQwen2505bAssetId })
        assertTrue(llmCatalog.artifacts.any { it.id == ExternalAssetCatalog.llmRwkv604bAssetId })
    }

    @Test
    fun verifiesNlpModelRegistryDescriptors() {
        val minirbtDesc = NlpModelRegistry.ALL_DESCRIPTORS[NlpModelRegistry.MINIRBT_H288_ID]
        assertNotNull(minirbtDesc)
        assertTrue(minirbtDesc!!.requiredFiles.contains("model.onnx"))
        assertTrue(minirbtDesc.requiredFiles.contains("vocab.txt"))

        val qwenDesc = NlpModelRegistry.ALL_DESCRIPTORS[NlpModelRegistry.QWEN25_05B_ID]
        assertNotNull(qwenDesc)
        assertTrue(qwenDesc!!.requiredFiles.contains("model.onnx"))
        assertTrue(qwenDesc.requiredFiles.contains("tokenizer.json"))

        val rwkvDesc = NlpModelRegistry.ALL_DESCRIPTORS[NlpModelRegistry.RWKV6_04B_ID]
        assertNotNull(rwkvDesc)
        assertTrue(rwkvDesc!!.requiredFiles.contains("model.gguf"))
    }
}
