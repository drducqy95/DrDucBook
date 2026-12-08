package io.legado.app.domain.model.asset

import androidx.compose.runtime.Stable
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class AssetPackageCategory {
    @SerialName("LOCAL_AI")
    LOCAL_AI,
    @SerialName("TTS")
    TTS,
    @SerialName("TRANSLATION_DICT")
    TRANSLATION_DICT,
    @SerialName("NMT")
    NMT,
    @SerialName("ASR")
    ASR,
    @SerialName("OCR")
    OCR,
}

@Stable
@Serializable
data class HuggingFacePackageInfo(
    val id: String,
    val title: String,
    val description: String = "",
    val category: AssetPackageCategory,
    val version: Int = 1,
    @SerialName("size_bytes")
    val sizeBytes: Long,
    @SerialName("uncompressed_size_bytes")
    val uncompressedSizeBytes: Long = sizeBytes,
    val sha256: String = "",
    @SerialName("download_path")
    val downloadPath: String,
    @SerialName("extract_target")
    val extractTarget: String,
    @SerialName("is_archive")
    val isArchive: Boolean = true,
    @SerialName("required_features")
    val requiredFeatures: List<String> = emptyList(),
)

@Stable
@Serializable
data class HuggingFaceManifest(
    @SerialName("manifest_version")
    val manifestVersion: Int = 1,
    @SerialName("updated_at")
    val updatedAt: String = "",
    @SerialName("base_repo")
    val baseRepo: String = "Drduc/Legadofork",
    val packages: List<HuggingFacePackageInfo> = emptyList(),
)

@Stable
sealed interface HuggingFacePackageStatus {
    @Stable
    data object NotDownloaded : HuggingFacePackageStatus

    @Stable
    data class Downloading(
        val bytesDownloaded: Long,
        val totalBytes: Long,
        val speedBytesPerSec: Long,
        val percent: Float,
    ) : HuggingFacePackageStatus

    @Stable
    data class Extracting(val percent: Float = 0f) : HuggingFacePackageStatus

    @Stable
    data class Installed(
        val version: Int,
        val localSizeBytes: Long,
    ) : HuggingFacePackageStatus

    @Stable
    data class UpdateAvailable(
        val installedVersion: Int,
        val latestVersion: Int,
        val localSizeBytes: Long,
    ) : HuggingFacePackageStatus

    @Stable
    data class Error(val message: String) : HuggingFacePackageStatus
}

@Stable
data class HuggingFaceDownloadProgress(
    val packageId: String,
    val bytesDownloaded: Long,
    val totalBytes: Long,
    val speedBytesPerSec: Long,
    val percent: Float,
    val isCompleted: Boolean = false,
    val error: String? = null,
)

object HuggingFaceEndpointResolver {
    const val DEFAULT_REPO = "Drduc/Legadofork"
    const val DEFAULT_BRANCH = "main"

    fun resolveDownloadUrl(repo: String, downloadPath: String, branch: String = DEFAULT_BRANCH): String {
        val cleanRepo = repo.trim().ifEmpty { DEFAULT_REPO }
        val cleanPath = downloadPath.trimStart('/')
        return "https://huggingface.co/datasets/$cleanRepo/resolve/$branch/$cleanPath"
    }

    fun resolveManifestUrl(repo: String, branch: String = DEFAULT_BRANCH): String {
        val cleanRepo = repo.trim().ifEmpty { DEFAULT_REPO }
        return "https://huggingface.co/datasets/$cleanRepo/raw/$branch/huggingface_manifest.json"
    }
}
