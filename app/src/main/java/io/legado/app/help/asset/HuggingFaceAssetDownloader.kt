package io.legado.app.help.asset

import android.content.Context
import io.legado.app.constant.AppLog
import io.legado.app.domain.model.asset.HuggingFaceDownloadProgress
import io.legado.app.domain.model.asset.HuggingFaceEndpointResolver
import io.legado.app.domain.model.asset.HuggingFaceManifest
import io.legado.app.domain.model.asset.HuggingFacePackageInfo
import io.legado.app.help.config.AppConfig
import io.legado.app.help.http.okHttpClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.RandomAccessFile
import java.util.concurrent.TimeUnit

class HuggingFaceAssetDownloader(
    private val context: Context,
    private val client: OkHttpClient = okHttpClient,
) {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val downloadClient = client.newBuilder()
        .callTimeout(0, TimeUnit.MILLISECONDS)
        .readTimeout(10, TimeUnit.MINUTES)
        .build()

    private val downloadDir: File by lazy {
        File(context.cacheDir, "hf_downloads").apply { mkdirs() }
    }

    private val cacheDir: File by lazy {
        File(context.cacheDir, "hf_manifest").apply { mkdirs() }
    }

    suspend fun fetchManifest(
        customRepo: String? = null,
        customToken: String? = null,
    ): Result<HuggingFaceManifest> = withContext(Dispatchers.IO) {
        runCatching {
            val repo = customRepo?.trim()?.ifEmpty { null } ?: AppConfig.hfDatasetRepo
            val token = customToken?.trim()?.ifEmpty { null } ?: AppConfig.hfDatasetToken
            val manifestUrl = HuggingFaceEndpointResolver.resolveManifestUrl(repo)
            val cacheFile = File(cacheDir, "manifest_${repo.replace('/', '_')}.json")

            AppLog.put("HuggingFaceAssetDownloader: Fetching manifest from $manifestUrl")

            val requestBuilder = Request.Builder()
                .url(manifestUrl)
                .header("User-Agent", "Legado-MD3-MicroKernel/1.0")

            if (token.isNotBlank()) {
                requestBuilder.header("Authorization", "Bearer $token")
            }

            try {
                downloadClient.newCall(requestBuilder.build()).execute().use { response ->
                    if (!response.isSuccessful) {
                        if (response.code == 401) {
                            throw IOException("HTTP 401 Unauthorized: Kho Hugging Face '$repo' đang ở chế độ Riêng tư (Private). Vui lòng cấu hình Access Token để tải.")
                        }
                        throw IOException("HTTP ${response.code} ${response.message} khi lấy manifest từ Hugging Face")
                    }
                    val bodyString = response.body.string()
                    val manifest = json.decodeFromString<HuggingFaceManifest>(bodyString)
                    // Cache successful manifest to disk
                    cacheFile.writeText(bodyString, Charsets.UTF_8)
                    manifest
                }
            } catch (networkError: Throwable) {
                AppLog.put("HuggingFaceAssetDownloader: Lỗi mạng khi tải manifest, thử đọc từ cache cục bộ", networkError)
                if (cacheFile.isFile && cacheFile.length() > 0L) {
                    val cachedBody = cacheFile.readText(Charsets.UTF_8)
                    try {
                        val cached = json.decodeFromString<HuggingFaceManifest>(cachedBody)
                        if (cached.manifestVersion < 3 || cached.packages.size < 20) {
                            cacheFile.delete()
                            throw networkError
                        }
                        cached
                    } catch (_: Exception) {
                        cacheFile.delete()
                        throw networkError
                    }
                } else {
                    throw networkError
                }
            }
        }
    }

    fun downloadPackageFlow(
        packageInfo: HuggingFacePackageInfo,
        customRepo: String? = null,
        customToken: String? = null,
    ): Flow<HuggingFaceDownloadProgress> = flow {
        val repo = customRepo?.trim()?.ifEmpty { null } ?: AppConfig.hfDatasetRepo
        val token = customToken?.trim()?.ifEmpty { null } ?: AppConfig.hfDatasetToken
        val downloadUrl = HuggingFaceEndpointResolver.resolveDownloadUrl(repo, packageInfo.downloadPath)
        val targetTmpFile = File(downloadDir, "${packageInfo.id}.zip.tmp")

        AppLog.put("HuggingFaceAssetDownloader: Starting download for ${packageInfo.id} from $downloadUrl")

        // 1. Check if temporary file already completed and valid
        if (targetTmpFile.isFile && targetTmpFile.length() == packageInfo.sizeBytes) {
            if (SafeAssetExtractor.isSha256Valid(targetTmpFile, packageInfo.sha256)) {
                emit(
                    HuggingFaceDownloadProgress(
                        packageId = packageInfo.id,
                        bytesDownloaded = packageInfo.sizeBytes,
                        totalBytes = packageInfo.sizeBytes,
                        speedBytesPerSec = 0L,
                        percent = 1.0f,
                        isCompleted = true,
                    )
                )
                return@flow
            } else {
                targetTmpFile.delete()
            }
        }

        var downloadedBytes = if (targetTmpFile.isFile) targetTmpFile.length() else 0L
        if (downloadedBytes > packageInfo.sizeBytes) {
            targetTmpFile.delete()
            downloadedBytes = 0L
        }

        val requestBuilder = Request.Builder()
            .url(downloadUrl)
            .header("User-Agent", "Legado-MD3-MicroKernel/1.0")

        if (token.isNotBlank()) {
            requestBuilder.header("Authorization", "Bearer $token")
        }

        var appendMode = false
        if (downloadedBytes > 0L) {
            requestBuilder.header("Range", "bytes=$downloadedBytes-")
            appendMode = true
        }

        try {
            val response = downloadClient.newCall(requestBuilder.build()).execute()
            if (!response.isSuccessful && response.code != 206) {
                response.close()
                if (appendMode && (response.code == 416 || response.code == 400)) {
                    // Range invalid, reset from scratch
                    targetTmpFile.delete()
                    downloadedBytes = 0L
                    appendMode = false
                } else if (response.code == 401) {
                    throw IOException("HTTP 401 Unauthorized: Kho '$repo' yêu cầu quyền truy cập (Private). Vui lòng cấu hình User Access Token trong Cài đặt.")
                } else {
                    throw IOException("HTTP ${response.code} ${response.message} khi tải gói ${packageInfo.id}")
                }
            }

            val body = response.body
            val totalBytes = if (response.code == 206) {
                downloadedBytes + body.contentLength()
            } else {
                downloadedBytes = 0L
                appendMode = false
                body.contentLength()
            }.coerceAtLeast(packageInfo.sizeBytes)

            val outputStream = FileOutputStream(targetTmpFile, appendMode)
            val buffer = ByteArray(64 * 1024)
            var bytesRead: Int
            var lastProgressEmitTime = System.currentTimeMillis()
            var bytesSinceLastEmit = 0L

            body.byteStream().use { inputStream ->
                outputStream.use { fos ->
                    while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                        currentCoroutineContext().ensureActive()
                        fos.write(buffer, 0, bytesRead)
                        downloadedBytes += bytesRead
                        bytesSinceLastEmit += bytesRead

                        val now = System.currentTimeMillis()
                        val deltaMs = now - lastProgressEmitTime
                        if (deltaMs >= 250L || downloadedBytes == totalBytes) {
                            val speed = if (deltaMs > 0) (bytesSinceLastEmit * 1000L) / deltaMs else 0L
                            val percent = if (totalBytes > 0L) {
                                (downloadedBytes.toFloat() / totalBytes).coerceIn(0f, 1.0f)
                            } else 0f

                            emit(
                                HuggingFaceDownloadProgress(
                                    packageId = packageInfo.id,
                                    bytesDownloaded = downloadedBytes,
                                    totalBytes = totalBytes,
                                    speedBytesPerSec = speed,
                                    percent = percent,
                                    isCompleted = false,
                                )
                            )
                            lastProgressEmitTime = now
                            bytesSinceLastEmit = 0L
                        }
                    }
                    fos.flush()
                }
            }

            // 2. Verify SHA-256 Checksum after download
            if (packageInfo.sha256.isNotBlank()) {
                val isValid = SafeAssetExtractor.isSha256Valid(targetTmpFile, packageInfo.sha256)
                if (!isValid) {
                    targetTmpFile.delete()
                    throw IOException("Mã băm SHA-256 không khớp! Tệp tải về có thể đã bị lỗi đường truyền.")
                }
            }

            emit(
                HuggingFaceDownloadProgress(
                    packageId = packageInfo.id,
                    bytesDownloaded = targetTmpFile.length(),
                    totalBytes = targetTmpFile.length(),
                    speedBytesPerSec = 0L,
                    percent = 1.0f,
                    isCompleted = true,
                )
            )
        } catch (c: CancellationException) {
            AppLog.put("HuggingFaceAssetDownloader: Tải gói ${packageInfo.id} đã bị hủy bởi người dùng")
            throw c
        } catch (e: Throwable) {
            AppLog.put("HuggingFaceAssetDownloader: Lỗi trong quá trình tải gói ${packageInfo.id}", e)
            emit(
                HuggingFaceDownloadProgress(
                    packageId = packageInfo.id,
                    bytesDownloaded = downloadedBytes,
                    totalBytes = packageInfo.sizeBytes,
                    speedBytesPerSec = 0L,
                    percent = 0f,
                    isCompleted = false,
                    error = e.localizedMessage ?: e.message ?: "Lỗi tải không xác định",
                )
            )
            throw e
        }
    }.flowOn(Dispatchers.IO)

    fun getDownloadedTmpFile(packageId: String): File {
        return File(downloadDir, "$packageId.zip.tmp")
    }

    fun cleanDownloadTmp(packageId: String) {
        val file = File(downloadDir, "$packageId.zip.tmp")
        if (file.exists()) file.delete()
    }
}
