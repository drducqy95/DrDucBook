package io.legado.app.model.nlp

import android.app.Application
import android.net.Uri
import android.os.Build
import org.robolectric.util.ReflectionHelpers
import io.legado.app.data.repository.AssetDeliveryImportRepository
import io.legado.app.data.repository.LocalAiEngineRepository
import io.legado.app.data.repository.QuickDictionaryPackStore
import io.legado.app.domain.gateway.AssetDeliveryDownloadedFile
import io.legado.app.domain.gateway.QuickDictionaryGateway
import io.legado.app.domain.model.AssetDeliveryArtifact
import io.legado.app.domain.model.AssetDeliveryArtifactKind
import io.legado.app.domain.model.ExternalAssetCatalog
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import splitties.init.injectAsAppCtx
import java.io.File
import java.lang.reflect.Proxy
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35])
class MnnModelImportAndRoutingTest {

    private lateinit var app: Application

    @Before
    fun setUp() {
        app = RuntimeEnvironment.getApplication()
        app.injectAsAppCtx()
        ReflectionHelpers.setStaticField(Build::class.java, "SUPPORTED_64_BIT_ABIS", arrayOf("arm64-v8a"))
        ReflectionHelpers.setStaticField(Build::class.java, "SUPPORTED_ABIS", arrayOf("arm64-v8a", "x86_64"))
        File(app.filesDir, "models/nlp").deleteRecursively()
        File(app.filesDir, "qd_test_packs").deleteRecursively()
    }

    @Test
    fun detectModelIdPrioritizesMnnGraphOverOnnxNameHeuristics() {
        val qwenStaging = File(app.cacheDir, "mnn_qwen_stage").apply {
            deleteRecursively(); mkdirs()
            File(this, "llm.mnn").writeText("mnn")
            File(this, "llm.mnn.weight").writeText("weight")
            File(this, "config.json").writeText("{}")
            File(this, "tokenizer.json").writeText("{}")
        }
        val sparkStaging = File(app.cacheDir, "mnn_spark_stage").apply {
            deleteRecursively(); mkdirs()
            File(this, "llm.mnn").writeText("mnn")
            File(this, "llm.mnn.weight").writeText("weight")
            File(this, "config.json").writeText("{}")
            File(this, "tokenizer.mtok").writeText("mtok")
        }
        assertEquals(
            NlpModelRegistry.QWEN25_05B_STORY_MNN_ID,
            NlpModelImporter.detectModelId(qwenStaging, Uri.parse("file:///tmp/qwen2.5-0.5b-story.zip")),
        )
        assertEquals(
            NlpModelRegistry.SPARK_17B_STORY_MNN_ID,
            NlpModelImporter.detectModelId(sparkStaging, Uri.parse("file:///tmp/spark-1.7b-story-mnn-int4.zip")),
        )
    }

    @Test
    fun assetDeliveryImportRepositoryRoutesBothMnnZipsAndListsThem() = runBlocking {
        val engineRepo = LocalAiEngineRepository(app)
        val noOpQuickDict = Proxy.newProxyInstance(
            QuickDictionaryGateway::class.java.classLoader,
            arrayOf(QuickDictionaryGateway::class.java),
        ) { _, _, _ -> null } as QuickDictionaryGateway
        val packStore = QuickDictionaryPackStore(root = File(app.filesDir, "qd_test_packs"))
        val importRepo = AssetDeliveryImportRepository(
            context = app,
            quickDictionaryGateway = noOpQuickDict,
            quickDictionaryPackStore = packStore,
            localAiEngineGateway = engineRepo,
        )

        val qwenZip = createSyntheticMnnZip(
            File(app.cacheDir, "qwen2.5-0.5b-story-mnn-v1.zip"),
            tokenizerName = "tokenizer.json",
        )
        val sparkZip = createSyntheticMnnZip(
            File(app.cacheDir, "spark-1.7b-story-mnn-int4.zip"),
            tokenizerName = "tokenizer.mtok",
        )

        val qwenMsg = importRepo.importArtifact(
            artifact = AssetDeliveryArtifact(
                id = ExternalAssetCatalog.llmQwen2505bStoryMnnAssetId,
                displayName = "Qwen2.5-0.5B Story MNN",
                fileName = qwenZip.name,
                sizeBytes = qwenZip.length(),
                sha256 = "",
                kind = AssetDeliveryArtifactKind.LOCAL_AI,
                detail = "llm",
            ),
            downloadedFile = AssetDeliveryDownloadedFile(
                path = qwenZip.absolutePath,
                fileName = qwenZip.name,
                sizeBytes = qwenZip.length(),
                sha256 = "",
                mimeType = "application/zip",
            ),
        )
        val sparkMsg = importRepo.importArtifact(
            artifact = AssetDeliveryArtifact(
                id = ExternalAssetCatalog.llmSpark17bStoryMnnAssetId,
                displayName = "Spark-1.7B Story MNN",
                fileName = sparkZip.name,
                sizeBytes = sparkZip.length(),
                sha256 = "",
                kind = AssetDeliveryArtifactKind.LOCAL_AI,
                detail = "llm",
            ),
            downloadedFile = AssetDeliveryDownloadedFile(
                path = sparkZip.absolutePath,
                fileName = sparkZip.name,
                sizeBytes = sparkZip.length(),
                sha256 = "",
                mimeType = "application/zip",
            ),
        )

        assertTrue("Expected MNN-LLM in qwenMsg, got: $qwenMsg", qwenMsg.contains("MNN-LLM"))
        assertTrue("Expected MNN-LLM in sparkMsg, got: $sparkMsg", sparkMsg.contains("MNN-LLM"))

        val registry = NlpModelRegistry(app)
        assertTrue("Qwen MNN not installed: ${registry.missingFiles(NlpModelRegistry.QWEN25_05B_STORY_MNN_ID)}", registry.isInstalled(NlpModelRegistry.QWEN25_05B_STORY_MNN_ID))
        assertTrue("Spark MNN not installed: ${registry.missingFiles(NlpModelRegistry.SPARK_17B_STORY_MNN_ID)}", registry.isInstalled(NlpModelRegistry.SPARK_17B_STORY_MNN_ID))

        val installed = engineRepo.listInstalledModels().map { it.name }.toSet()
        assertTrue("Qwen missing from listInstalledModels: $installed", NlpModelRegistry.QWEN25_05B_STORY_MNN_ID in installed)
        assertTrue("Spark missing from listInstalledModels: $installed", NlpModelRegistry.SPARK_17B_STORY_MNN_ID in installed)
    }

    private fun createSyntheticMnnZip(target: File, tokenizerName: String): File {
        ZipOutputStream(target.outputStream().buffered()).use { zos ->
            listOf("llm.mnn", "llm.mnn.weight", "config.json", tokenizerName).forEach { entry ->
                zos.putNextEntry(ZipEntry("model/$entry"))
                zos.write("payload-$entry".toByteArray())
                zos.closeEntry()
            }
        }
        return target
    }
}
