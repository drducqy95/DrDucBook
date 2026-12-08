package io.legado.app.ui.assetdelivery.hf

import androidx.compose.runtime.Stable
import io.legado.app.domain.model.asset.HuggingFaceManifest
import io.legado.app.domain.model.asset.HuggingFacePackageInfo
import io.legado.app.domain.model.asset.HuggingFacePackageStatus
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf

@Stable
data class HuggingFaceAssetUiState(
    val repo: String = "",
    val token: String = "",
    val manifest: HuggingFaceManifest? = null,
    val packages: ImmutableList<HuggingFacePackageInfo> = persistentListOf(),
    val statuses: ImmutableMap<String, HuggingFacePackageStatus> = persistentMapOf(),
    val isLoading: Boolean = false,
    val activeDialog: HuggingFaceAssetDialog? = null,
)

sealed interface HuggingFaceAssetIntent {
    data object LoadManifest : HuggingFaceAssetIntent
    data class DownloadPackage(val packageInfo: HuggingFacePackageInfo) : HuggingFaceAssetIntent
    data class DeletePackage(val packageInfo: HuggingFacePackageInfo) : HuggingFaceAssetIntent
    data class SaveRepoConfig(val repo: String, val token: String) : HuggingFaceAssetIntent
    data class ShowRepoDialog(val show: Boolean) : HuggingFaceAssetIntent
    data class ShowDeleteConfirmDialog(val packageInfo: HuggingFacePackageInfo?) : HuggingFaceAssetIntent
    data object DismissDialog : HuggingFaceAssetIntent
}

sealed interface HuggingFaceAssetEffect {
    data class ShowToast(val message: String) : HuggingFaceAssetEffect
}

sealed interface HuggingFaceAssetDialog {
    data class EditRepoConfig(val repo: String, val token: String) : HuggingFaceAssetDialog
    data class ConfirmDelete(val packageInfo: HuggingFacePackageInfo) : HuggingFaceAssetDialog
}
