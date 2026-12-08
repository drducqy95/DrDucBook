package io.legado.app.data.repository

import android.content.Context
import io.legado.app.constant.AppLog
import io.legado.app.domain.gateway.HuggingFaceAssetGateway
import io.legado.app.domain.model.ExternalAssetCatalog
import io.legado.app.domain.gateway.QuickTranslationGateway
import io.legado.app.domain.gateway.TranslationCacheGateway
import io.legado.app.domain.model.asset.AssetPackageCategory
import io.legado.app.domain.model.asset.HuggingFaceDownloadProgress
import io.legado.app.domain.model.asset.HuggingFaceManifest
import io.legado.app.domain.model.asset.HuggingFacePackageInfo
import io.legado.app.domain.model.asset.HuggingFacePackageStatus
import io.legado.app.help.asset.HuggingFaceAssetDownloader
import io.legado.app.help.asset.SafeAssetExtractor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap

class HuggingFaceAssetRepository(
    private val context: Context,
    private val downloader: HuggingFaceAssetDownloader = HuggingFaceAssetDownloader(context),
    private val quickTranslationGateway: QuickTranslationGateway? = null,
    private val translationCacheGateway: TranslationCacheGateway? = null,
) : HuggingFaceAssetGateway {

    companion object {
        private const val EXTERNAL_ASSETS_DIR = "external_assets"
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _manifest = MutableStateFlow<HuggingFaceManifest?>(null)
    override val manifest = _manifest.asStateFlow()

    private val activeDownloads = ConcurrentHashMap<String, HuggingFaceDownloadProgress>()

    init {
        _manifest.value = getFallbackManifest()
        scope.launch {
            // Load manifest on startup (with fallback)
            refreshManifest(force = false)
        }
    }

    override fun getExternalAssetsRootDir(): File {
        return File(context.filesDir, EXTERNAL_ASSETS_DIR).apply { mkdirs() }
    }

    override fun getPackageInstalledDir(packageInfo: HuggingFacePackageInfo): File {
        return File(getExternalAssetsRootDir(), packageInfo.extractTarget)
    }

    override fun isPackageInstalled(packageId: String): Boolean {
        val manifestObj = _manifest.value ?: getFallbackManifest()
        val pkg = manifestObj.packages.find { it.id == packageId } ?: return false
        val target = getPackageInstalledDir(pkg)
        return if (pkg.isArchive) {
            target.exists() && target.isDirectory && (target.listFiles()?.isNotEmpty() == true)
        } else {
            target.exists() && target.isFile && target.length() > 0L
        }
    }

    override suspend fun refreshManifest(force: Boolean): Result<HuggingFaceManifest> = withContext(Dispatchers.IO) {
        val fallback = getFallbackManifest()
        val current = _manifest.value
        if (!force && current != null && current.packages.size >= fallback.packages.size) {
            return@withContext Result.success(current)
        }

        val result = downloader.fetchManifest()
        val merged = result.fold(
            onSuccess = { remoteOrCached ->
                mergeWithFallback(remoteOrCached)
            },
            onFailure = { error ->
                AppLog.put("HuggingFaceAssetRepository: Không thể tải manifest từ xa, sử dụng fallback cấu hình sẵn", error)
                fallback
            }
        )
        _manifest.value = merged
        Result.success(merged)
    }

    private fun mergeWithFallback(incoming: HuggingFaceManifest?): HuggingFaceManifest {
        val fallback = getFallbackManifest()
        if (incoming == null) return fallback

        val packageMap = LinkedHashMap<String, HuggingFacePackageInfo>()
        for (pkg in fallback.packages) {
            packageMap[pkg.id] = pkg
        }
        for (pkg in incoming.packages) {
            packageMap[pkg.id] = pkg
        }

        val manifestVersion = maxOf(fallback.manifestVersion, incoming.manifestVersion)
        val updatedAt = if (incoming.updatedAt.isNotBlank()) incoming.updatedAt else fallback.updatedAt
        val baseRepo = if (incoming.baseRepo.isNotBlank()) incoming.baseRepo else fallback.baseRepo

        return HuggingFaceManifest(
            manifestVersion = manifestVersion,
            updatedAt = updatedAt,
            baseRepo = baseRepo,
            packages = packageMap.values.toList(),
        )
    }

    override fun getPackageStatus(packageInfo: HuggingFacePackageInfo): HuggingFacePackageStatus {
        val active = activeDownloads[packageInfo.id]
        if (active != null && !active.isCompleted) {
            return HuggingFacePackageStatus.Downloading(
                bytesDownloaded = active.bytesDownloaded,
                totalBytes = active.totalBytes,
                speedBytesPerSec = active.speedBytesPerSec,
                percent = active.percent,
            )
        }

        val target = getPackageInstalledDir(packageInfo)
        val isInstalled = if (packageInfo.isArchive) {
            target.exists() && target.isDirectory && !target.listFiles().isNullOrEmpty()
        } else {
            target.exists() && target.isFile && target.length() > 0L
        }
        if (!isInstalled) {
            return HuggingFacePackageStatus.NotDownloaded
        }

        val installedBytes = if (packageInfo.isArchive) {
            val meta = SafeAssetExtractor.readInstalledMeta(target)
            meta?.optLong("uncompressed_bytes", 0L) ?: target.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        } else {
            target.length()
        }
        val installedVersion = if (packageInfo.isArchive) {
            SafeAssetExtractor.readInstalledMeta(target)?.optInt("version", 1) ?: 1
        } else {
            1
        }

        return if (packageInfo.version > installedVersion) {
            HuggingFacePackageStatus.UpdateAvailable(
                installedVersion = installedVersion,
                latestVersion = packageInfo.version,
                localSizeBytes = installedBytes,
            )
        } else {
            HuggingFacePackageStatus.Installed(
                version = installedVersion,
                localSizeBytes = installedBytes,
            )
        }
    }

    override fun downloadAndInstallPackage(packageInfo: HuggingFacePackageInfo): Flow<HuggingFaceDownloadProgress> = flow {
        val targetDir = getPackageInstalledDir(packageInfo)

        downloader.downloadPackageFlow(packageInfo).collect { progress ->
            activeDownloads[packageInfo.id] = progress
            emit(progress)

            if (progress.isCompleted) {
                // Download complete -> Trigger extraction
                val tmpFile = downloader.getDownloadedTmpFile(packageInfo.id)
                AppLog.put("HuggingFaceAssetRepository: Bắt đầu giải nén gói ${packageInfo.id} vào ${targetDir.absolutePath}")

                val extractResult = SafeAssetExtractor.extractPackage(
                    archiveOrFile = tmpFile,
                    packageInfo = packageInfo,
                    targetDir = targetDir,
                    onProgress = { p ->
                        val extProgress = HuggingFaceDownloadProgress(
                            packageId = packageInfo.id,
                            bytesDownloaded = packageInfo.sizeBytes,
                            totalBytes = packageInfo.sizeBytes,
                            speedBytesPerSec = 0L,
                            percent = 1.0f,
                            isCompleted = false,
                        )
                        activeDownloads[packageInfo.id] = extProgress
                    }
                )

                if (extractResult.isFailure) {
                    val err = extractResult.exceptionOrNull()
                    val errMsg = err?.localizedMessage ?: err?.message ?: "Lỗi giải nén gói"
                    val failedProgress = HuggingFaceDownloadProgress(
                        packageId = packageInfo.id,
                        bytesDownloaded = 0L,
                        totalBytes = packageInfo.sizeBytes,
                        speedBytesPerSec = 0L,
                        percent = 0f,
                        isCompleted = false,
                        error = errMsg,
                    )
                    activeDownloads.remove(packageInfo.id)
                    emit(failedProgress)
                    throw IOException(errMsg, err)
                }

                // Clean tmp download file on success
                downloader.cleanDownloadTmp(packageInfo.id)
                activeDownloads.remove(packageInfo.id)

                if (packageInfo.category == AssetPackageCategory.TRANSLATION_DICT || packageInfo.id == "dict_qt2025") {
                    AppLog.put("HuggingFaceAssetRepository: Tải xong gói từ điển ${packageInfo.id}. Reload QuickTranslator runtime & dọn dẹp cache cũ.")
                    quickTranslationGateway?.reloadPack()
                    runCatching {
                        translationCacheGateway?.clearDynamicUiTranslations()
                        translationCacheGateway?.deleteAllTranslation()
                        translationCacheGateway?.clearAllChunkCache()
                    }
                }

                val successProgress = HuggingFaceDownloadProgress(
                    packageId = packageInfo.id,
                    bytesDownloaded = packageInfo.sizeBytes,
                    totalBytes = packageInfo.sizeBytes,
                    speedBytesPerSec = 0L,
                    percent = 1.0f,
                    isCompleted = true,
                )
                emit(successProgress)
            }
        }
    }.flowOn(Dispatchers.IO)

    override suspend fun deletePackage(packageInfo: HuggingFacePackageInfo): Boolean = withContext(Dispatchers.IO) {
        val target = getPackageInstalledDir(packageInfo)
        downloader.cleanDownloadTmp(packageInfo.id)
        activeDownloads.remove(packageInfo.id)
        if (target.exists()) {
            if (target.isDirectory) target.deleteRecursively() else target.delete()
        } else {
            true
        }
    }

    fun getFallbackManifest(): HuggingFaceManifest {
        val piperPackages = ExternalAssetCatalog.ttsPiperVoiceAssets.map { voice ->
            HuggingFacePackageInfo(
                id = "tts_piper_${voice.id}",
                title = voice.displayName,
                description = "Mô hình Piper TTS VITS chất lượng cao: ${voice.displayName}",
                category = AssetPackageCategory.TTS,
                version = 1,
                sizeBytes = voice.sizeBytes,
                uncompressedSizeBytes = voice.sizeBytes,
                sha256 = voice.sha256,
                downloadPath = "packages/tts/piper/${voice.fileName}",
                extractTarget = "tts_models/piper/${voice.id}",
                isArchive = true,
                requiredFeatures = listOf("local_tts", "piper_vits"),
            )
        }

        val basePackages = listOf(
            // ── LOCAL AI (GGUF) ──
            HuggingFacePackageInfo(
                id = "local_ai_qwen2_5_0_5b_mnn",
                title = "Qwen 2.5 0.5B Instruct MNN (Alibaba)",
                description = "Mô hình ngôn ngữ MNN native siêu nhẹ (~426 MB nén) tối ưu cho Alibaba MNN Engine trên di động, hỗ trợ suy luận và dịch thuật",
                category = AssetPackageCategory.LOCAL_AI,
                version = 1,
                sizeBytes = 447_534_905L,
                uncompressedSizeBytes = 556_812_654L,
                sha256 = "06ea9b5ae5363cc990765b5024bfb32cdc575189316ced0dc82bb4aaa8f2096c",
                downloadPath = "models/local-ai/qwen2.5-0.5b-instruct-mnn.zip",
                extractTarget = "local_ai/qwen2.5-0.5b-mnn",
                isArchive = true,
                requiredFeatures = listOf("local_ai_generation", "local_ai_low_ram"),
            ),
            HuggingFacePackageInfo(
                id = "local_ai_qwen2_5_1_5b_instruct",
                title = "Local AI Qwen 2.5 1.5B Instruct GGUF",
                description = "Mô hình ngôn ngữ nhỏ gọn (~980 MB) tối ưu cho thiết bị di động, phân tích nhân vật và timeline truyện",
                category = AssetPackageCategory.LOCAL_AI,
                version = 1,
                sizeBytes = 980000000L,
                uncompressedSizeBytes = 980000000L,
                sha256 = "",
                downloadPath = "models/qwen2.5-1.5b-instruct-q4_k_m.gguf",
                extractTarget = "local_ai/qwen2.5-1.5b-instruct-q4_k_m.gguf",
                isArchive = false,
                requiredFeatures = listOf("local_ai_generation", "world_building_reasoning"),
            ),
            HuggingFacePackageInfo(
                id = "local_ai_hy_mt2_1_8b_v2",
                title = "Local AI Hy-MT2 1.8B 1.25-bit v2 GGUF (Khuyên dùng)",
                description = "Mô hình dịch thuật chuyên biệt Trung-Việt Hy-MT2 v2 (~462 MB), câu văn trôi chảy và chuẩn ngữ cảnh",
                category = AssetPackageCategory.LOCAL_AI,
                version = 1,
                sizeBytes = 461860800L,
                uncompressedSizeBytes = 461860800L,
                sha256 = "13a33fc4f72d5c92c439a65fd343696de4ccd0485bca84de2712bc0d8cc4e773",
                downloadPath = "models/local-ai/hy-mt2/Hy-MT2-1.8B-1.25bit-v2.gguf",
                extractTarget = "local_ai/Hy-MT2-1.8B-1.25bit-v2.gguf",
                isArchive = false,
                requiredFeatures = listOf("local_ai_translation", "offline_inference"),
            ),
            HuggingFacePackageInfo(
                id = "local_ai_hy_mt2_1_8b_original",
                title = "Local AI Hy-MT2 1.8B 1.25-bit Original GGUF",
                description = "Mô hình dịch thuật chuyên biệt Hy-MT2 bản gốc tối ưu 1.25-bit (~462 MB), dịch siêu tốc trên máy",
                category = AssetPackageCategory.LOCAL_AI,
                version = 1,
                sizeBytes = 461860800L,
                uncompressedSizeBytes = 461860800L,
                sha256 = "cc497fe8f033b52b3b8b00a7669e9661435432f9d4cd43f7ed24400c01507a93",
                downloadPath = "models/local-ai/hy-mt2/Hy-MT2-1.8B-1.25bit-original.gguf",
                extractTarget = "local_ai/Hy-MT2-1.8B-1.25bit-original.gguf",
                isArchive = false,
                requiredFeatures = listOf("local_ai_translation", "offline_inference"),
            ),
            HuggingFacePackageInfo(
                id = "local_ai_hy_mt2_1_8b_v2_stq42",
                title = "Local AI Hy-MT2 1.8B 1.25-bit v2 STQ42 GGUF",
                description = "Biến thể STQ42 của Hy-MT2 v2 cân bằng tốc độ suy luận và chất lượng từ vựng (~462 MB)",
                category = AssetPackageCategory.LOCAL_AI,
                version = 1,
                sizeBytes = 461860800L,
                uncompressedSizeBytes = 461860800L,
                sha256 = "dca0302d5bd54f70e90287332e4169305ca3602d1052c6480d49b732fcccefbc",
                downloadPath = "models/local-ai/hy-mt2/Hy-MT2-1.8B-1.25bit-v2-stq42.gguf",
                extractTarget = "local_ai/Hy-MT2-1.8B-1.25bit-v2-stq42.gguf",
                isArchive = false,
                requiredFeatures = listOf("local_ai_translation", "offline_inference"),
            ),

            // ── GIỌNG ĐỌC AI NÂNG CAO (VIENEU, ZEROTTS, VALTEC) ──
            HuggingFacePackageInfo(
                id = "tts_vieneu_turbo",
                title = "Giọng đọc AI VieNeu v3 Turbo (Khuyên dùng)",
                description = "Mô hình VieNeu Turbo siêu tốc 48kHz GGUF và 19 giọng đọc chuẩn cảm xúc cao",
                category = AssetPackageCategory.TTS,
                version = 1,
                sizeBytes = 174448018L,
                uncompressedSizeBytes = 188067159L,
                sha256 = "45fee635489e35a3eec254d428932006199b5fee95078099f0c7c0a7f27bec5f",
                downloadPath = "tts/vieneu_v3_turbo.zip",
                extractTarget = "tts_models/vieneu_turbo",
                isArchive = true,
                requiredFeatures = listOf("local_tts", "audiobook_studio"),
            ),
            HuggingFacePackageInfo(
                id = "tts_vieneu_cloner_mnn",
                title = "Bộ Công Cụ Clone Giọng Đọc MNN (VieNeu Cloner)",
                description = "Hệ thống trích xuất speaker embedding và acoustic code MNN siêu nhẹ (22.3 MB) cho phép clone giọng tức thì",
                category = AssetPackageCategory.TTS,
                version = 1,
                sizeBytes = 22340871L,
                uncompressedSizeBytes = 25066877L,
                sha256 = "d7e19dd1e399c7afe335a274716f2b53a7444d25772cf6af34dce5e28f372fe2",
                downloadPath = "tts/vieneu_cloner_mnn.zip",
                extractTarget = "tts_models/vieneu_cloner",
                isArchive = true,
                requiredFeatures = listOf("local_tts", "voice_cloning"),
            ),
            HuggingFacePackageInfo(
                id = "tts_vieneu_nano",
                title = "Giọng đọc AI VieNeu Nano (25 giọng đa vùng miền)",
                description = "Bộ mô hình tổng hợp giọng đọc tiếng Việt cảm xúc cao với 25 giọng đọc nam/nữ/Bắc/Trung/Nam",
                category = AssetPackageCategory.TTS,
                version = 1,
                sizeBytes = 318287872L,
                uncompressedSizeBytes = 388960000L,
                sha256 = "",
                downloadPath = "tts/vieneu_nano.zip",
                extractTarget = "tts_models/vieneu_nano",
                isArchive = true,
                requiredFeatures = listOf("local_tts", "audiobook_studio"),
            ),
            HuggingFacePackageInfo(
                id = "tts_zerotts_base",
                title = "ZeroTTS Tiếng Việt (Base + Giọng Mai Chi)",
                description = "Mô hình ZeroTTS nền tảng và giọng nữ Mai Chi biểu cảm tự nhiên cho đọc truyện",
                category = AssetPackageCategory.TTS,
                version = 1,
                sizeBytes = 443908123L,
                uncompressedSizeBytes = 450000000L,
                sha256 = "57bbbbd098ac4a048d8d3b2264ebf31f785af17c66b2a2649aee830b38685cbd",
                downloadPath = "packages/tts/zerotts/legado-tts-zerotts-base.zip",
                extractTarget = "tts_models/zerotts/base",
                isArchive = true,
                requiredFeatures = listOf("local_tts", "zerotts_engine"),
            ),
            HuggingFacePackageInfo(
                id = "tts_zerotts_voices_pack",
                title = "Gói 8 Giọng Đọc Bổ Sung ZeroTTS (1-Chạm)",
                description = "Toàn bộ 8 giọng đọc biểu cảm bổ sung cho ZeroTTS Engine (Bắc, Trung, Nam: Bảo Trang, Kim Oanh, Gia Huy, Hữu Đức, Quang Minh, Tiến Đạt, Hà My, Mai Chi)",
                category = AssetPackageCategory.TTS,
                version = 1,
                sizeBytes = 229324L,
                uncompressedSizeBytes = 246900L,
                sha256 = "efcc4dc83e61e4ef6cafd6adc2f231b4b0d2651fc4e30becdfb06328b186e0b6",
                downloadPath = "tts/zerotts_voices_pack.zip",
                extractTarget = "tts_models/zerotts/voices",
                isArchive = true,
                requiredFeatures = listOf("local_tts", "zerotts_engine"),
            ),
            HuggingFacePackageInfo(
                id = "tts_valtec_vi",
                title = "Mô hình Valtec VITS Tiếng Việt",
                description = "Mô hình TTS Valtec đa giọng đọc tiếng Việt mượt mà và tiết kiệm pin",
                category = AssetPackageCategory.TTS,
                version = 1,
                sizeBytes = 159788142L,
                uncompressedSizeBytes = 165000000L,
                sha256 = "c7ae93f185799793f61e27a69623e16c3918a09f3e4ca170668b5ea9f5e19747",
                downloadPath = "packages/tts/valtec/legado-tts-valtec-vietnamese-20260721.zip",
                extractTarget = "tts_models/valtec_vi",
                isArchive = true,
                requiredFeatures = listOf("local_tts", "valtec_engine"),
            ),
            HuggingFacePackageInfo(
                id = "tts_piper_25hours",
                title = "Giọng đọc Piper - 25hours (Nữ Tự Nhiên)",
                description = "Mô hình Piper VITS đọc truyện audiobook truyền cảm xúc",
                category = AssetPackageCategory.TTS,
                version = 1,
                sizeBytes = 58223188L,
                uncompressedSizeBytes = 63108702L,
                sha256 = "fcd63fedf81fa046f022ec1e86b02aa3cf5d82a99b44b99a6596b068bb1d4753",
                downloadPath = "tts/piper-25hours.zip",
                extractTarget = "tts_models/piper/25hours",
                isArchive = true,
                requiredFeatures = listOf("local_tts", "piper_vits"),
            ),
            HuggingFacePackageInfo(
                id = "tts_piper_vivos",
                title = "Giọng đọc Piper - Vivos (Đa Dạng Giọng)",
                description = "Mô hình Piper VITS huấn luyện trên tập dữ liệu Vivos",
                category = AssetPackageCategory.TTS,
                version = 1,
                sizeBytes = 25391549L,
                uncompressedSizeBytes = 27795005L,
                sha256 = "8ec8eea46eb5be572f85f60d9e428667a74a65660bf0aa66a31870f8780b1d6e",
                downloadPath = "tts/piper-vivos.zip",
                extractTarget = "tts_models/piper/vivos",
                isArchive = true,
                requiredFeatures = listOf("local_tts", "piper_vits"),
            ),

            // ── TỪ ĐIỂN & DỊCH MÁY NMT (QT2025, HACHIMI, ENVIT5, UIE) ──
            HuggingFacePackageInfo(
                id = "dict_qt2025",
                title = "Bộ từ điển QuickTranslator 2025 Toàn Diện",
                description = "Từ điển dịch nhanh Trung-Việt tối ưu hóa mmap mở rộng, hỗ trợ VietPhrase, Luật Nhân 692 quy tắc, Hán Việt",
                category = AssetPackageCategory.TRANSLATION_DICT,
                version = 1,
                sizeBytes = 17929457L,
                uncompressedSizeBytes = 41334000L,
                sha256 = "",
                downloadPath = "dict/qt2025_pack.zip",
                extractTarget = "qt_dicts/qt2025",
                isArchive = true,
                requiredFeatures = listOf("quick_translation", "manga_offline_cjk"),
            ),
            HuggingFacePackageInfo(
                id = "nmt_hachimi_onnx",
                title = "Dịch Máy Offline Trung - Việt MarianMT Hachimi",
                description = "Mô hình MarianMT ONNX INT8 chuyên biệt dịch tiểu thuyết tiên hiệp, kiếm hiệp Trung - Việt chất lượng cao",
                category = AssetPackageCategory.NMT,
                version = 1,
                sizeBytes = 58266746L,
                uncompressedSizeBytes = 62000000L,
                sha256 = "8429161d713c7347963d7e828d506941caeebe96b9eb5c48b2da5f9f6e6900f8",
                downloadPath = "packages/translation/legado-hachimi-onnx-arm64-20260721.zip",
                extractTarget = "translation/hachimi",
                isArchive = true,
                requiredFeatures = listOf("nmt_translation", "manga_offline_cjk"),
            ),
            HuggingFacePackageInfo(
                id = "nmt_hachimi_qt_onnx",
                title = "Dịch Máy Hachimi MarianMT QT-Vocab",
                description = "Mô hình dịch MarianMT kết hợp từ vựng QuickTranslator giúp xưng hô và thuật ngữ mượt mà tự nhiên",
                category = AssetPackageCategory.NMT,
                version = 1,
                sizeBytes = 176484951L,
                uncompressedSizeBytes = 185000000L,
                sha256 = "0826c36e241e6338a8e43f6d9a99ff06285834a19d8f29dcfc4e434232c08294",
                downloadPath = "packages/translation/hachimi-mt60-qt-zh-vi-onnx.zip",
                extractTarget = "translation/hachimi_qt",
                isArchive = true,
                requiredFeatures = listOf("nmt_translation", "quick_translation"),
            ),
            HuggingFacePackageInfo(
                id = "nmt_envit5_int8",
                title = "Dịch Máy Offline Anh - Việt EnViT5 ONNX INT8",
                description = "Mô hình dịch Anh - Việt đa thể loại",
                category = AssetPackageCategory.NMT,
                version = 2,
                sizeBytes = 222232241L,
                uncompressedSizeBytes = 326416349L,
                sha256 = "22afdfe6bc2d288fd5db799e1d291cbc53efef05d0304d1d81f82d1c0cb23a02",
                downloadPath = "translation/envit5_en_vi.zip",
                extractTarget = "translation/envit5",
                isArchive = true,
                requiredFeatures = listOf("nmt_translation", "manga_offline_en"),
            ),
            HuggingFacePackageInfo(
                id = "nlp_uie_micro_onnx",
                title = "Trích xuất Thực thể & Quan hệ UIE-Micro (PaddleNLP)",
                description = "Mô hình NLP siêu nhẹ trích xuất tự động nhân vật, môn phái, địa danh, công pháp từ nội dung chương",
                category = AssetPackageCategory.NMT,
                version = 1,
                sizeBytes = 86922441L,
                uncompressedSizeBytes = 94000000L,
                sha256 = "d16ecb67c0b92a758d9263fdd8d2d1261090f3c17c78061154944f4f69e376e1",
                downloadPath = "translation/uie_micro.zip",
                extractTarget = "translation/uie",
                isArchive = true,
                requiredFeatures = listOf("nlp_entity_extraction", "world_building_reasoning"),
            ),

            // ── NHẬN DẠNG CHỮ HÌNH ẢNH (PADDLEOCR MNN ĐẦY ĐỦ 9 NGÔN NGỮ) ──
            HuggingFacePackageInfo(
                id = "ocr_ppocr_default",
                title = "PaddleOCR v5 Đa Ngôn Ngữ (Trung / Nhật / Anh / Việt)",
                description = "Mô hình MNN bóc tách chữ từ bong bóng thoại truyện tranh và video subtitle độ chính xác cao (<50ms)",
                category = AssetPackageCategory.OCR,
                version = 1,
                sizeBytes = 6621019L,
                uncompressedSizeBytes = 8407099L,
                sha256 = "771e5041b3129bdc65b175500ab88b1f166816b97a8492741f5f82ba485f3405",
                downloadPath = "ocr/ppocr-default.zip",
                extractTarget = "ocr/default",
                isArchive = true,
                requiredFeatures = listOf("manga_ocr", "video_hardsub_ocr"),
            ),
            HuggingFacePackageInfo(
                id = "ocr_ppocr_korean",
                title = "PaddleOCR v5 Tiếng Hàn (Manhwa Hangul)",
                description = "Mô hình MNN chuyên biệt nhận diện chữ Hangul cho truyện tranh manhwa Hàn Quốc",
                category = AssetPackageCategory.OCR,
                version = 1,
                sizeBytes = 3851818L,
                uncompressedSizeBytes = 6344107L,
                sha256 = "0f6112f74d30989f1f5fd691d47e814ae40f7f00ab7aa4723d3701d201cde197",
                downloadPath = "ocr/ppocr-korean.zip",
                extractTarget = "ocr/korean",
                isArchive = true,
                requiredFeatures = listOf("manga_ocr_korean"),
            ),
            HuggingFacePackageInfo(
                id = "ocr_ppocr_thai",
                title = "PaddleOCR v5 Tiếng Thái (Thai)",
                description = "Mô hình MNN nhận diện chữ tiếng Thái cho truyện tranh và tài liệu",
                category = AssetPackageCategory.OCR,
                version = 1,
                sizeBytes = 3575570L,
                uncompressedSizeBytes = 4790851L,
                sha256 = "b7b995d71e8499e543628405252cd3b7859dcf2152adfbd307ea5c8235151783",
                downloadPath = "ocr/ppocr-thai.zip",
                extractTarget = "ocr/thai",
                isArchive = true,
                requiredFeatures = listOf("manga_ocr_thai"),
            ),
            HuggingFacePackageInfo(
                id = "ocr_ppocr_cyrillic",
                title = "PaddleOCR v5 Tiếng Nga / Kirin (Cyrillic)",
                description = "Mô hình MNN nhận diện chữ Kirin (tiếng Nga, Ukraina, Belarus)",
                category = AssetPackageCategory.OCR,
                version = 1,
                sizeBytes = 3575142L,
                uncompressedSizeBytes = 4834897L,
                sha256 = "f4da26b4a9dfea8b6677a4af5a08c5062cc592b6c72a00fd0658c876b913c800",
                downloadPath = "ocr/ppocr-cyrillic.zip",
                extractTarget = "ocr/cyrillic",
                isArchive = true,
                requiredFeatures = listOf("manga_ocr_cyrillic"),
            ),
            HuggingFacePackageInfo(
                id = "ocr_ppocr_devanagari",
                title = "PaddleOCR v5 Tiếng Hindi (Devanagari)",
                description = "Mô hình MNN nhận diện chữ Devanagari (tiếng Hindi, Phạn, Marathi)",
                category = AssetPackageCategory.OCR,
                version = 1,
                sizeBytes = 3599974L,
                uncompressedSizeBytes = 4796835L,
                sha256 = "d9d6724762933dc52613fe67148d049f3267501ebaccd0e3da9603abf184d540",
                downloadPath = "ocr/ppocr-devanagari.zip",
                extractTarget = "ocr/devanagari",
                isArchive = true,
                requiredFeatures = listOf("manga_ocr_devanagari"),
            ),
            HuggingFacePackageInfo(
                id = "ocr_ppocr_arabic",
                title = "PaddleOCR v5 Tiếng Ả Rập (Arabic)",
                description = "Mô hình MNN nhận diện văn bản tiếng Ả Rập, Ba Tư, Urdu",
                category = AssetPackageCategory.OCR,
                version = 1,
                sizeBytes = 3512203L,
                uncompressedSizeBytes = 4820889L,
                sha256 = "574092d2b477afab844ea7350a96f743a1edf6b3472299dd84807350645cf7c0",
                downloadPath = "ocr/ppocr-arabic.zip",
                extractTarget = "ocr/arabic",
                isArchive = true,
                requiredFeatures = listOf("manga_ocr_arabic"),
            ),
            HuggingFacePackageInfo(
                id = "ocr_ppocr_greek",
                title = "PaddleOCR v5 Tiếng Hy Lạp (Greek)",
                description = "Mô hình MNN nhận diện chữ tiếng Hy Lạp",
                category = AssetPackageCategory.OCR,
                version = 1,
                sizeBytes = 3556437L,
                uncompressedSizeBytes = 4767747L,
                sha256 = "121ff984e48ecc8cf4c82411b0e1e82aed4fdeb4c43bc351efb89db60643f5b3",
                downloadPath = "ocr/ppocr-greek.zip",
                extractTarget = "ocr/greek",
                isArchive = true,
                requiredFeatures = listOf("manga_ocr_greek"),
            ),
            HuggingFacePackageInfo(
                id = "ocr_ppocr_tamil",
                title = "PaddleOCR v5 Tiếng Tamil",
                description = "Mô hình MNN nhận diện văn bản chữ Tamil",
                category = AssetPackageCategory.OCR,
                version = 1,
                sizeBytes = 3572488L,
                uncompressedSizeBytes = 4789355L,
                sha256 = "b5044b01799f29f5f3534d6ce40e92724cd9dda3146aa9b0a7f9a3187ce9eeac",
                downloadPath = "ocr/ppocr-tamil.zip",
                extractTarget = "ocr/tamil",
                isArchive = true,
                requiredFeatures = listOf("manga_ocr_tamil"),
            ),
            HuggingFacePackageInfo(
                id = "ocr_ppocr_telugu",
                title = "PaddleOCR v5 Tiếng Telugu",
                description = "Mô hình MNN nhận diện văn bản chữ Telugu",
                category = AssetPackageCategory.OCR,
                version = 1,
                sizeBytes = 3592613L,
                uncompressedSizeBytes = 4793027L,
                sha256 = "1f5403c5918bc7b3a788b58d6276709af55b6158cab3f967bbefccc23fe7f276",
                downloadPath = "ocr/ppocr-telugu.zip",
                extractTarget = "ocr/telugu",
                isArchive = true,
                requiredFeatures = listOf("manga_ocr_telugu"),
            ),

            // ── NHẬN DẠNG GIỌNG NÓI (ASR) ──
            HuggingFacePackageInfo(
                id = "asr_sensevoice_q8",
                title = "Nhận dạng giọng nói SenseVoice Small Q8",
                description = "Mô hình đa ngôn ngữ nhận diện giọng nói tiếng Việt/Anh/Trung siêu nhanh, độ chính xác cao",
                category = AssetPackageCategory.ASR,
                version = 1,
                sizeBytes = 244807549L,
                uncompressedSizeBytes = 255450948L,
                sha256 = "06ff11debb37d4c3db34c47caa019f23d6aa1983019faacd5371a64794285022",
                downloadPath = "asr/sensevoice-small-q8.zip",
                extractTarget = "asr",
                isArchive = true,
                requiredFeatures = listOf("speech_to_text", "video_subtitles_stt"),
            ),
        )

        return HuggingFaceManifest(
            manifestVersion = 3,
            updatedAt = "2026-11-02T22:05:00.000000+00:00",
            baseRepo = "Drduc/Legadofork",
            packages = basePackages + piperPackages,
        )
    }
}