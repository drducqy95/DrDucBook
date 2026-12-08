package io.legado.app.ui.assetdelivery.hf

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.legado.app.constant.AppLog
import io.legado.app.domain.gateway.HuggingFaceAssetGateway
import io.legado.app.domain.model.asset.HuggingFacePackageInfo
import io.legado.app.domain.model.asset.HuggingFacePackageStatus
import io.legado.app.help.config.AppConfig
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableMap
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

class HuggingFaceAssetViewModel(
    private val gateway: HuggingFaceAssetGateway,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        run {
            val initialManifest = gateway.manifest.value
            val initialStatuses = initialManifest?.packages?.associate { it.id to gateway.getPackageStatus(it) } ?: emptyMap()
            HuggingFaceAssetUiState(
                repo = AppConfig.hfDatasetRepo,
                token = AppConfig.hfDatasetToken,
                manifest = initialManifest,
                packages = initialManifest?.packages?.toImmutableList() ?: kotlinx.collections.immutable.persistentListOf(),
                statuses = initialStatuses.toImmutableMap(),
            )
        }
    )
    val uiState = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<HuggingFaceAssetEffect>(extraBufferCapacity = 16)
    val effects = _effects.asSharedFlow()

    private val downloadJobs = ConcurrentHashMap<String, Job>()

    init {
        viewModelScope.launch {
            gateway.manifest.collect { manifest ->
                if (manifest != null) {
                    val statusMap = manifest.packages.associate { pkg ->
                        pkg.id to gateway.getPackageStatus(pkg)
                    }
                    _uiState.update { current ->
                        current.copy(
                            manifest = manifest,
                            packages = manifest.packages.toImmutableList(),
                            statuses = statusMap.toImmutableMap(),
                            isLoading = false,
                        )
                    }
                }
            }
        }
        viewModelScope.launch {
            gateway.refreshManifest(force = false)
        }
    }

    fun onIntent(intent: HuggingFaceAssetIntent) {
        when (intent) {
            is HuggingFaceAssetIntent.LoadManifest -> loadManifest(force = true)
            is HuggingFaceAssetIntent.DownloadPackage -> downloadPackage(intent.packageInfo)
            is HuggingFaceAssetIntent.DeletePackage -> deletePackage(intent.packageInfo)
            is HuggingFaceAssetIntent.SaveRepoConfig -> saveRepoConfig(intent.repo, intent.token)
            is HuggingFaceAssetIntent.ShowRepoDialog -> {
                _uiState.update {
                    it.copy(
                        activeDialog = if (intent.show) {
                            HuggingFaceAssetDialog.EditRepoConfig(it.repo, it.token)
                        } else null
                    )
                }
            }
            is HuggingFaceAssetIntent.ShowDeleteConfirmDialog -> {
                _uiState.update {
                    it.copy(
                        activeDialog = intent.packageInfo?.let { pkg ->
                            HuggingFaceAssetDialog.ConfirmDelete(pkg)
                        }
                    )
                }
            }
            is HuggingFaceAssetIntent.DismissDialog -> {
                _uiState.update { it.copy(activeDialog = null) }
            }
        }
    }

    private fun loadManifest(force: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val result = gateway.refreshManifest(force = force)
            _uiState.update { it.copy(isLoading = false) }
            result.onSuccess {
                _effects.tryEmit(HuggingFaceAssetEffect.ShowToast("Đã làm mới danh mục gói từ Hugging Face Hub"))
            }.onFailure { error ->
                _effects.tryEmit(
                    HuggingFaceAssetEffect.ShowToast(
                        "Lỗi tải manifest: ${error.localizedMessage ?: error.message}"
                    )
                )
            }
        }
    }

    private fun downloadPackage(pkg: HuggingFacePackageInfo) {
        if (downloadJobs[pkg.id]?.isActive == true) return

        val job = viewModelScope.launch {
            updatePackageStatus(
                pkg.id,
                HuggingFacePackageStatus.Downloading(0L, pkg.sizeBytes, 0L, 0f)
            )

            gateway.downloadAndInstallPackage(pkg)
                .catch { error ->
                    AppLog.put("HuggingFaceAssetViewModel: Tải gói ${pkg.id} thất bại", error)
                    updatePackageStatus(
                        pkg.id,
                        HuggingFacePackageStatus.Error(error.localizedMessage ?: "Tải thất bại")
                    )
                    _effects.tryEmit(
                        HuggingFaceAssetEffect.ShowToast("Tải gói ${pkg.title} thất bại: ${error.message}")
                    )
                }
                .collect { progress ->
                    if (progress.isCompleted) {
                        val latestStatus = gateway.getPackageStatus(pkg)
                        updatePackageStatus(pkg.id, latestStatus)
                        _effects.tryEmit(
                            HuggingFaceAssetEffect.ShowToast("Đã tải và cài đặt thành công: ${pkg.title}!")
                        )
                    } else if (progress.error != null) {
                        updatePackageStatus(
                            pkg.id,
                            HuggingFacePackageStatus.Error(progress.error)
                        )
                    } else {
                        updatePackageStatus(
                            pkg.id,
                            HuggingFacePackageStatus.Downloading(
                                bytesDownloaded = progress.bytesDownloaded,
                                totalBytes = progress.totalBytes,
                                speedBytesPerSec = progress.speedBytesPerSec,
                                percent = progress.percent,
                            )
                        )
                    }
                }
        }
        downloadJobs[pkg.id] = job
    }

    private fun deletePackage(pkg: HuggingFacePackageInfo) {
        viewModelScope.launch {
            downloadJobs[pkg.id]?.cancel()
            downloadJobs.remove(pkg.id)

            val success = gateway.deletePackage(pkg)
            if (success) {
                updatePackageStatus(pkg.id, HuggingFacePackageStatus.NotDownloaded)
                _uiState.update { it.copy(activeDialog = null) }
                _effects.tryEmit(HuggingFaceAssetEffect.ShowToast("Đã xóa gói ${pkg.title} để giải phóng bộ nhớ"))
            } else {
                _effects.tryEmit(HuggingFaceAssetEffect.ShowToast("Không thể xóa gói ${pkg.title}"))
            }
        }
    }

    private fun saveRepoConfig(newRepo: String, newToken: String) {
        val cleanRepo = newRepo.trim().ifEmpty { "Drduc/Legadofork" }
        val cleanToken = newToken.trim()
        AppConfig.hfDatasetRepo = cleanRepo
        AppConfig.hfDatasetToken = cleanToken

        _uiState.update {
            it.copy(
                repo = cleanRepo,
                token = cleanToken,
                activeDialog = null,
            )
        }
        _effects.tryEmit(HuggingFaceAssetEffect.ShowToast("Đã lưu cấu hình kho Hugging Face"))
        loadManifest(force = true)
    }

    private fun updatePackageStatus(id: String, status: HuggingFacePackageStatus) {
        _uiState.update { current ->
            val updated = current.statuses.toMutableMap()
            updated[id] = status
            current.copy(statuses = updated.toImmutableMap())
        }
    }

    override fun onCleared() {
        super.onCleared()
        downloadJobs.values.forEach { it.cancel() }
        downloadJobs.clear()
    }
}
