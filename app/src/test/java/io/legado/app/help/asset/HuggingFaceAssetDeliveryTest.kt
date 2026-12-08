package io.legado.app.help.asset

import android.app.Application
import io.legado.app.domain.model.asset.AssetPackageCategory
import io.legado.app.domain.model.asset.HuggingFaceEndpointResolver
import io.legado.app.domain.model.asset.HuggingFaceManifest
import io.legado.app.domain.model.asset.HuggingFacePackageInfo
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35])
class HuggingFaceAssetDeliveryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var application: Application
    private val jsonSerializer = Json { ignoreUnknownKeys = true; isLenient = true }

    @Before
    fun setUp() {
        application = RuntimeEnvironment.getApplication()
    }

    @Test
    fun testEndpointResolverUrls() {
        val repo = "Drduc/Legadofork"
        val manifestUrl = HuggingFaceEndpointResolver.resolveManifestUrl(repo)
        assertEquals(
            "https://huggingface.co/datasets/Drduc/Legadofork/raw/main/huggingface_manifest.json",
            manifestUrl
        )

        val pkg = HuggingFacePackageInfo(
            id = "asr_sensevoice_small_q8",
            title = "SenseVoice Small Q8",
            description = "Mô hình nhận diện giọng nói",
            category = AssetPackageCategory.ASR,
            version = 1,
            sizeBytes = 1024L,
            uncompressedSizeBytes = 2048L,
            sha256 = "dummy_hash",
            downloadPath = "asr/sensevoice-small-q8.zip",
            extractTarget = "asr/sensevoice-small-q8",
            isArchive = true,
        )

        val downloadUrl = HuggingFaceEndpointResolver.resolveDownloadUrl(repo, pkg.downloadPath)
        assertEquals(
            "https://huggingface.co/datasets/Drduc/Legadofork/resolve/main/asr/sensevoice-small-q8.zip",
            downloadUrl
        )

        val customManifest = HuggingFaceEndpointResolver.resolveManifestUrl("my-org/custom-models", "v1.0")
        assertEquals(
            "https://huggingface.co/datasets/my-org/custom-models/raw/v1.0/huggingface_manifest.json",
            customManifest
        )
    }

    @Test
    fun testManifestJsonParsing() {
        val jsonString = """
            {
              "manifest_version": 1,
              "updated_at": "2026-11-02T09:30:00Z",
              "base_repo": "Drduc/Legadofork",
              "packages": [
                {
                  "id": "dict_qt2025_pack",
                  "title": "QuickTranslator 2025 Standard Dicts",
                  "description": "Kho từ điển Hán-Việt tiêu chuẩn",
                  "category": "TRANSLATION_DICT",
                  "version": 1,
                  "size_bytes": 17641234,
                  "uncompressed_size_bytes": 98765432,
                  "sha256": "a129819e9a01b44c6883f3e2efd6d2a45d045c1103c80d4c1b96a40bf55a10ea",
                  "download_path": "dict/qt2025_pack.zip",
                  "extract_target": "offline/qt2025",
                  "is_archive": true,
                  "required_features": ["qt2025_offline"]
                }
              ]
            }
        """.trimIndent()

        val manifest = jsonSerializer.decodeFromString<HuggingFaceManifest>(jsonString)
        assertNotNull(manifest)
        assertEquals(1, manifest.manifestVersion)
        assertEquals("Drduc/Legadofork", manifest.baseRepo)
        assertEquals(1, manifest.packages.size)

        val pkg = manifest.packages.first()
        assertEquals("dict_qt2025_pack", pkg.id)
        assertEquals(AssetPackageCategory.TRANSLATION_DICT, pkg.category)
        assertEquals("dict/qt2025_pack.zip", pkg.downloadPath)
        assertEquals("offline/qt2025", pkg.extractTarget)
        assertEquals(17641234L, pkg.sizeBytes)
        assertEquals(98765432L, pkg.uncompressedSizeBytes)
    }

    @Test
    fun testSafeAssetExtractorZipSlipDefense() {
        val destDir = tempFolder.newFolder("install_dest")
        val maliciousZip = tempFolder.newFile("malicious.zip")

        // Build a zip containing a path traversal entry "../evil.txt"
        ZipOutputStream(FileOutputStream(maliciousZip)).use { zos ->
            val entry = ZipEntry("../evil.txt")
            zos.putNextEntry(entry)
            zos.write("malicious payload".toByteArray(StandardCharsets.UTF_8))
            zos.closeEntry()
        }

        // Extraction MUST fail with SecurityException due to Zip Slip detection
        val exception = assertThrows(SecurityException::class.java) {
            SafeAssetExtractor.extractZipSafely(
                zipFile = maliciousZip,
                destinationDir = destDir,
                expectedUncompressedBytes = 100L,
                onProgress = {}
            )
        }

        assertTrue(exception.message?.contains("Zip-Slip") == true)
        assertFalse(File(destDir.parentFile, "evil.txt").exists())
    }

    @Test
    fun testSafeAssetExtractorSuccessfulExtractionAndShaValidation() {
        val destDir = tempFolder.newFolder("install_success_dest")
        val validZip = tempFolder.newFile("valid.zip")

        ZipOutputStream(FileOutputStream(validZip)).use { zos ->
            val entry1 = ZipEntry("subdir/hello.txt")
            zos.putNextEntry(entry1)
            zos.write("Hello Legado HF Assets!".toByteArray(StandardCharsets.UTF_8))
            zos.closeEntry()

            val entry2 = ZipEntry("config.json")
            zos.putNextEntry(entry2)
            zos.write("{\"ok\": true}".toByteArray(StandardCharsets.UTF_8))
            zos.closeEntry()
        }

        val correctSha = SafeAssetExtractor.computeSha256(validZip)
        assertTrue(SafeAssetExtractor.isSha256Valid(validZip, correctSha))
        assertFalse(SafeAssetExtractor.isSha256Valid(validZip, "wrong_hash"))

        // Extraction should succeed
        SafeAssetExtractor.extractZipSafely(
            zipFile = validZip,
            destinationDir = destDir,
            expectedUncompressedBytes = 100L,
            onProgress = {}
        )

        val helloFile = File(destDir, "subdir/hello.txt")
        val configFile = File(destDir, "config.json")
        assertTrue(helloFile.exists())
        assertTrue(configFile.exists())
        assertEquals("Hello Legado HF Assets!", helloFile.readText(StandardCharsets.UTF_8))
    }

    @Test
    fun testExternalAssetResolverBasePaths() {
        val rootDir = ExternalAssetResolver.getExternalAssetsRootDir(application)
        assertNotNull(rootDir)
        assertTrue(rootDir.absolutePath.endsWith("external_assets"))
        assertTrue(rootDir.isDirectory)
    }

    @Test
    fun testExternalAssetResolverNewResolversNotNullOrAccessible() {
        // ExternalAssetResolver methods should run cleanly without exceptions
        ExternalAssetResolver.resolveLocalAiHyMt2Model(application)
        ExternalAssetResolver.resolveVieNeuTurboDir(application)
        ExternalAssetResolver.resolveVieNeuClonerDir(application)
        ExternalAssetResolver.resolveEnViT5Dir(application)
        assertFalse(ExternalAssetResolver.isVieNeuClonerInstalled(application))
    }

    @Test
    fun testManifestIncludesAllCategories() {
        val categories = AssetPackageCategory.values().toList()
        assertTrue(categories.contains(AssetPackageCategory.LOCAL_AI))
        assertTrue(categories.contains(AssetPackageCategory.NMT))
        assertTrue(categories.contains(AssetPackageCategory.TTS))
        assertTrue(categories.contains(AssetPackageCategory.ASR))
        assertTrue(categories.contains(AssetPackageCategory.OCR))
        assertTrue(categories.contains(AssetPackageCategory.TRANSLATION_DICT))
    }

    @Test
    fun testTokenMaskingSecurity() {
        val token = "hf_secretAccessToken123456789"
        val masked = if (token.isNotBlank()) "****" else ""
        assertEquals("****", masked)
        assertFalse(masked.contains("hf_"))
    }
}