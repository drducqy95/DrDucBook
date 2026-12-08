package io.legado.app.domain.gateway

import io.legado.app.domain.model.asset.HuggingFaceDownloadProgress
import io.legado.app.domain.model.asset.HuggingFaceManifest
import io.legado.app.domain.model.asset.HuggingFacePackageInfo
import io.legado.app.domain.model.asset.HuggingFacePackageStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import java.io.File

interface HuggingFaceAssetGateway {
    val manifest: StateFlow<HuggingFaceManifest?>
    suspend fun refreshManifest(force: Boolean = false): Result<HuggingFaceManifest>
    fun getPackageStatus(packageInfo: HuggingFacePackageInfo): HuggingFacePackageStatus
    fun downloadAndInstallPackage(packageInfo: HuggingFacePackageInfo): Flow<HuggingFaceDownloadProgress>
    suspend fun deletePackage(packageInfo: HuggingFacePackageInfo): Boolean
    fun getExternalAssetsRootDir(): File
    fun getPackageInstalledDir(packageInfo: HuggingFacePackageInfo): File
    fun isPackageInstalled(packageId: String): Boolean
}
