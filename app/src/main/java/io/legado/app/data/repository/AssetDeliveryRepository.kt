package io.legado.app.data.repository

import android.content.Context
import com.drducbook.app.cloud.AssetDeliveryClientContract
import com.drducbook.app.cloud.AssetFunctionRequest
import com.drducbook.app.cloud.SupabaseClientProvider
import com.drducbook.app.cloud.SupabasePublicConfig
import io.legado.app.domain.gateway.AssetDeliveryDownloadedFile
import io.legado.app.domain.gateway.AssetDeliveryGateway
import io.legado.app.domain.gateway.AssetDownloadProgress
import io.legado.app.domain.model.AssetDeliveryArtifact
import io.legado.app.domain.model.AssetDeliveryArtifactKind
import io.legado.app.help.http.okHttpClient
import io.legado.app.model.tts.LocalTtsModelRegistry
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext

class AssetDeliveryRepository(
    context: Context,
    private val configProvider: () -> SupabasePublicConfig = { SupabaseClientProvider.config },
    private val client: OkHttpClient = okHttpClient,
    private val json: Json = Json { ignoreUnknownKeys = true },
) : AssetDeliveryGateway {

    private val appContext = context.applicationContext
    private val downloadClient = client.newBuilder()
        // Model packages can legitimately take many minutes on a slow connection. Keep the
        // per-read timeout, but remove the shared client's 60-second whole-call deadline.
        .callTimeout(0, TimeUnit.MILLISECONDS)
        .readTimeout(DOWNLOAD_READ_TIMEOUT_MINUTES, TimeUnit.MINUTES)
        .build()

    override val configured: Boolean
        get() = configProvider().isConfigured

    override suspend fun downloadArtifact(
        artifact: AssetDeliveryArtifact,
        accessToken: String,
        onProgress: (AssetDownloadProgress) -> Unit,
    ): AssetDeliveryDownloadedFile {
        if (artifact.sourceFiles.isNotEmpty()) {
            return downloadSourceFiles(artifact, onProgress)
        }

        val target = targetFile(artifact)
        if (target.isFile && verifyFile(target, artifact)) {
            onProgress(AssetDownloadProgress(target.length(), artifact.sizeBytes))
            return target.toDownloadedFile(artifact)
        }

        completedPartialFile(artifact, target)?.let { completed ->
            onProgress(AssetDownloadProgress(completed.length(), artifact.sizeBytes))
            return completed.toDownloadedFile(artifact)
        }

        if (!configured) throw IOException("Máy chủ phân phối mô hình chưa được cấu hình")
        val effectiveToken = if (accessToken.isBlank() && io.legado.app.help.config.AppConfig.temporaryAuthBypass) {
            configProvider().publishableKey
        } else {
            accessToken
        }
        if (effectiveToken.isBlank()) throw IOException("Cần đăng nhập để tải gói mô hình")

        var lastError: IOException? = null
        for (attempt in 0 until DOWNLOAD_ATTEMPTS) {
            coroutineContext.ensureActive()
            try {
                val ticket = fetchTicket(artifact, effectiveToken)
                return downloadWithTicket(artifact, ticket, target, onProgress)
            } catch (error: IOException) {
                lastError = error
                if (!error.isRetryableAssetFailure() || attempt == DOWNLOAD_ATTEMPTS - 1) break
                delay(DOWNLOAD_RETRY_DELAY_MS * (attempt + 1L))
            }
        }

        val ticketError = lastError ?: IOException("Asset download failed")
        if (
            ticketError is AssetHttpException &&
            ticketError.statusCode == 404 &&
            ticketError.message?.contains("artifact_not_found", ignoreCase = true) == true
        ) {
            throw IOException(
                "Gói mô hình chưa được đăng ký trong danh mục máy chủ phân phối; cần cập nhật manifest tải mô hình.",
                ticketError,
            )
        }
        throw ticketError
    }

    private suspend fun downloadSourceFiles(
        artifact: AssetDeliveryArtifact,
        onProgress: (AssetDownloadProgress) -> Unit,
    ): AssetDeliveryDownloadedFile {
        val totalBytes = artifact.sourceFiles.sumOf { it.sizeBytes }
        require(totalBytes == artifact.sizeBytes) { "Model source size does not match catalog metadata" }
        require(artifact.sourceFiles.map { it.fileName }.distinct().size == artifact.sourceFiles.size) {
            "Model source files contain duplicate names"
        }
        require(artifact.id.matches(Regex("[A-Za-z0-9][A-Za-z0-9._-]{1,127}"))) {
            "Invalid model source artifact id"
        }
        artifact.sourceFiles.forEach(::validateSourceFile)
        val isTtsPackage = artifact.kind == AssetDeliveryArtifactKind.TTS
        val ttsRoot = File(appContext.filesDir, LocalTtsModelRegistry.MODEL_ROOT)
        val installedDirectory = if (isTtsPackage) {
            ttsRoot.listFiles().orEmpty()
                .asSequence()
                .filter(File::isDirectory)
                .firstOrNull { verifySourceDirectory(it, artifact) }
        } else {
            File(File(appContext.filesDir, "models/nlp"), artifact.id)
                .takeIf { verifySourceDirectory(it, artifact) }
        }
        if (installedDirectory != null) {
            onProgress(AssetDownloadProgress(totalBytes, totalBytes))
            return installedDirectory.toDownloadedDirectory(artifact, totalBytes)
        }

        val stagingRoot = if (isTtsPackage) ttsRoot else File(appContext.filesDir, "$ASSET_DIR/nlp")
        if (!stagingRoot.exists() && !stagingRoot.mkdirs()) {
            throw IOException("Cannot create model download directory")
        }
        val stagingDirectory = File(stagingRoot, if (isTtsPackage) "asset_${artifact.id}" else artifact.id)
        if (!stagingDirectory.exists() && !stagingDirectory.mkdirs()) {
            throw IOException("Cannot create model download staging directory")
        }
        val resumableFiles = artifact.sourceFiles
            .flatMap { listOf(it.fileName, "${it.fileName}.part") }
            .toSet() + SOURCE_MANIFEST_MARKER
        stagingDirectory.walkTopDown()
            .filter(File::isFile)
            .filter { file -> file.relativeTo(stagingDirectory).invariantSeparatorsPath !in resumableFiles }
            .forEach { staleFile ->
                if (!staleFile.delete()) {
                    throw IOException("Cannot remove stale model download file")
                }
            }

        var completedBytes = 0L
        for (sourceFile in artifact.sourceFiles) {
            validateSourceFile(sourceFile)
            val target = File(stagingDirectory, sourceFile.fileName)
            if (verifySourceFile(target, sourceFile)) {
                completedBytes += sourceFile.sizeBytes
                onProgress(AssetDownloadProgress(completedBytes, totalBytes))
                continue
            }
            if (target.exists() && !target.delete()) {
                throw IOException("Cannot reset invalid downloaded model file")
            }
            downloadSourceFile(
                sourceFile = sourceFile,
                stagingDirectory = stagingDirectory,
                completedBytes = completedBytes,
                totalBytes = totalBytes,
                onProgress = onProgress,
            )
            completedBytes += sourceFile.sizeBytes
        }

        File(stagingDirectory, SOURCE_MANIFEST_MARKER).writeText(sourceManifestHash(artifact))
        if (!verifySourceDirectory(stagingDirectory, artifact)) {
            throw IOException("Downloaded model files failed verification")
        }
        onProgress(AssetDownloadProgress(totalBytes, totalBytes))
        return stagingDirectory.toDownloadedDirectory(artifact, totalBytes)
    }

    private suspend fun downloadSourceFile(
        sourceFile: io.legado.app.domain.model.ExternalAssetSourceFile,
        stagingDirectory: File,
        completedBytes: Long,
        totalBytes: Long,
        onProgress: (AssetDownloadProgress) -> Unit,
    ) {
        val target = File(stagingDirectory, sourceFile.fileName)
        val partial = File(stagingDirectory, "${sourceFile.fileName}.part")
        var lastError: IOException? = null
        for (attempt in 0 until DOWNLOAD_ATTEMPTS) {
            coroutineContext.ensureActive()
            try {
                downloadSourceFileAttempt(
                    sourceFile = sourceFile,
                    target = target,
                    partial = partial,
                    completedBytes = completedBytes,
                    totalBytes = totalBytes,
                    onProgress = onProgress,
                )
                return
            } catch (error: IOException) {
                lastError = error
                if (!error.isRetryableAssetFailure() || attempt == DOWNLOAD_ATTEMPTS - 1) break
                delay(DOWNLOAD_RETRY_DELAY_MS * (attempt + 1L))
            }
        }
        throw lastError ?: IOException("Model source download failed")
    }

    private suspend fun downloadSourceFileAttempt(
        sourceFile: io.legado.app.domain.model.ExternalAssetSourceFile,
        target: File,
        partial: File,
        completedBytes: Long,
        totalBytes: Long,
        onProgress: (AssetDownloadProgress) -> Unit,
    ) {
        target.parentFile?.let { parent ->
            if (!parent.exists() && !parent.mkdirs()) throw IOException("Cannot create model source directory")
        }
        partial.parentFile?.let { parent ->
            if (!parent.exists() && !parent.mkdirs()) throw IOException("Cannot create model source directory")
        }
        if (partial.isFile && partial.length() == sourceFile.sizeBytes) {
            if (verifySourceFile(partial, sourceFile)) {
                replaceAtomically(partial, target)
                onProgress(AssetDownloadProgress(completedBytes + sourceFile.sizeBytes, totalBytes))
                return
            }
            if (!partial.delete()) throw IOException("Cannot reset invalid complete model file")
        }

        var existingBytes = partial.takeIf(File::isFile)?.length() ?: 0L
        if (existingBytes > sourceFile.sizeBytes) {
            if (!partial.delete()) throw IOException("Cannot reset invalid partial model file")
            existingBytes = 0L
        }

        val request = Request.Builder()
            .url(sourceFile.downloadUrl)
            .apply {
                if (existingBytes > 0L) header("Range", "bytes=$existingBytes-")
            }
            .get()
            .build()
        downloadClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw AssetHttpException(
                    statusCode = response.code,
                    message = "Model source download failed (${response.code})",
                )
            }

            val append = existingBytes > 0L && response.code == 206
            if (existingBytes > 0L && !append) {
                if (!partial.delete()) throw IOException("Cannot reset partial model file")
                existingBytes = 0L
            }

            val digest = MessageDigest.getInstance("SHA-256")
            if (append) updateDigest(digest, partial)
            var downloadedBytes = existingBytes
            var lastProgressBytes = existingBytes
            onProgress(AssetDownloadProgress(completedBytes + downloadedBytes, totalBytes))
            response.body.byteStream().use { input ->
                java.io.FileOutputStream(partial, append).use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    while (true) {
                        coroutineContext.ensureActive()
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        digest.update(buffer, 0, read)
                        downloadedBytes += read
                        if (
                            downloadedBytes == sourceFile.sizeBytes ||
                            downloadedBytes - lastProgressBytes >= PROGRESS_STEP_BYTES
                        ) {
                            lastProgressBytes = downloadedBytes
                            onProgress(AssetDownloadProgress(completedBytes + downloadedBytes, totalBytes))
                        }
                    }
                }
            }

            if (downloadedBytes != sourceFile.sizeBytes) {
                if (downloadedBytes > sourceFile.sizeBytes) partial.delete()
                throw IncompleteAssetDownloadException(downloadedBytes, sourceFile.sizeBytes)
            }
            if (!digest.digest().toHexString().equals(sourceFile.sha256, ignoreCase = true)) {
                partial.delete()
                throw IOException("Downloaded model file checksum mismatch")
            }
        }

        replaceAtomically(partial, target)
    }

    private fun validateSourceFile(sourceFile: io.legado.app.domain.model.ExternalAssetSourceFile) {
        val relativePath = sourceFile.fileName.replace('\\', '/')
        require(
            relativePath.split('/').all { segment ->
                segment.isNotEmpty() && segment != "." && segment != ".." &&
                    segment.matches(Regex("[A-Za-z0-9._-]+"))
            }
        ) { "Invalid model source file name" }
        require(sourceFile.sizeBytes > 0L) { "Invalid model source file size" }
        require(sourceFile.sha256.matches(Regex("[a-fA-F0-9]{64}"))) { "Invalid model source checksum" }
        val uri = runCatching { java.net.URI(sourceFile.downloadUrl) }.getOrNull()
        require(uri?.scheme == "https" && uri.host in setOf("huggingface.co", "github.com")) {
            "Invalid model source URL"
        }
    }

    private fun verifySourceDirectory(
        directory: File,
        artifact: AssetDeliveryArtifact,
    ): Boolean {
        if (!directory.isDirectory) return false
        if (artifact.sourceFiles.any { sourceFile ->
                val file = File(directory, sourceFile.fileName)
                !file.isFile || file.length() != sourceFile.sizeBytes
            }
        ) return false

        val marker = File(directory, SOURCE_MANIFEST_MARKER)
        val expectedManifestHash = sourceManifestHash(artifact)
        if (marker.isFile && marker.readText() == expectedManifestHash) return true
        if (!artifact.sourceFiles.all { sourceFile ->
                verifySourceFile(File(directory, sourceFile.fileName), sourceFile)
            }
        ) return false

        marker.writeText(expectedManifestHash)
        return true
    }

    private fun sourceManifestHash(artifact: AssetDeliveryArtifact): String {
        val manifest = artifact.sourceFiles
            .sortedBy { it.fileName }
            .joinToString("\n") { "${it.fileName}|${it.sizeBytes}|${it.sha256}|${it.downloadUrl}" }
        return MessageDigest.getInstance("SHA-256")
            .digest(manifest.toByteArray(Charsets.UTF_8))
            .toHexString()
    }

    private fun verifySourceFile(
        file: File,
        sourceFile: io.legado.app.domain.model.ExternalAssetSourceFile,
    ): Boolean = file.isFile &&
        file.length() == sourceFile.sizeBytes &&
        sha256(file).equals(sourceFile.sha256, ignoreCase = true)

    private fun targetFile(artifact: AssetDeliveryArtifact): File {
        val externalRoot = appContext.getExternalFilesDir(ASSET_DIR)
        val root = if (externalRoot != null && (externalRoot.exists() || externalRoot.mkdirs()) && externalRoot.canWrite()) {
            externalRoot
        } else {
            File(appContext.filesDir, ASSET_DIR)
        }
        val dir = File(root, artifact.kind.name.lowercase())
        if (!dir.exists() && !dir.mkdirs()) {
            val fallbackDir = File(File(appContext.filesDir, ASSET_DIR), artifact.kind.name.lowercase())
            if (!fallbackDir.exists() && !fallbackDir.mkdirs()) {
                throw IOException("Cannot create asset directory")
            }
            return File(fallbackDir, artifact.safeFileName())
        }
        return File(dir, artifact.safeFileName())
    }

    private fun fetchTicket(
        artifact: AssetDeliveryArtifact,
        accessToken: String,
    ): String {
        val request = AssetDeliveryClientContract.buildTicketRequest(
            config = configProvider(),
            artifactId = artifact.id,
            supabaseAccessToken = accessToken,
        ).toOkHttpRequest()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw AssetHttpException(
                    statusCode = response.code,
                    message = "Asset ticket request failed (${response.code}): " +
                        response.body.string().take(ERROR_BODY_LIMIT)
                )
            }
            val ticketResponse = json.decodeFromString<AssetTicketResponse>(
                response.body.string(),
            )
            val ticket = ticketResponse.ticket.takeIf { it.isNotBlank() }
                ?: throw IOException("Asset ticket response is missing a ticket")
            ticketResponse.artifact?.validateAgainst(artifact)
            return ticket
        }
    }

    private suspend fun downloadWithTicket(
        artifact: AssetDeliveryArtifact,
        ticket: String,
        target: File,
        onProgress: (AssetDownloadProgress) -> Unit,
    ): AssetDeliveryDownloadedFile {
        val temp = File(target.parentFile, "${artifact.id}.part")
        var existingBytes = temp.takeIf(File::isFile)?.length() ?: 0L
        if (existingBytes > artifact.sizeBytes) {
            if (!temp.delete()) throw IOException("Cannot reset invalid partial asset file")
            existingBytes = 0L
        }

        val request = AssetDeliveryClientContract.buildDownloadRequest(
            config = configProvider(),
            artifactId = artifact.id,
            ticket = ticket,
            rangeHeader = existingBytes.takeIf { it > 0L }?.let { "bytes=$it-" },
        ).toOkHttpRequest()

        downloadClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw AssetHttpException(
                    statusCode = response.code,
                    message = "Asset download failed (${response.code}): " +
                        response.body.string().take(ERROR_BODY_LIMIT)
                )
            }
            response.header("x-drducbook-size")
                ?.toLongOrNull()
                ?.validateSize(artifact)
            response.header("x-drducbook-sha256")
                ?.takeIf { it.isNotBlank() }
                ?.validateSha256(artifact)

            val totalBytes = response.header("x-drducbook-size")?.toLongOrNull()
                ?: response.body.contentLength().takeIf { it > 0L }?.let { length ->
                    if (response.code == 206) existingBytes + length else length
                }
                ?: artifact.sizeBytes
            val append = existingBytes > 0L && response.code == 206
            if (!append && existingBytes > 0L) {
                if (!temp.delete()) throw IOException("Cannot reset partial asset file")
                existingBytes = 0L
            }
            val digest = MessageDigest.getInstance("SHA-256")
            if (append) updateDigest(digest, temp)
            var downloaded = existingBytes
            var lastProgress = existingBytes
            if (existingBytes > 0L) {
                onProgress(AssetDownloadProgress(existingBytes, totalBytes))
            }
            response.body.byteStream().use { input ->
                java.io.FileOutputStream(temp, append).use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    while (true) {
                        coroutineContext.ensureActive()
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        digest.update(buffer, 0, read)
                        downloaded += read
                        if (
                            downloaded == totalBytes ||
                            downloaded - lastProgress >= PROGRESS_STEP_BYTES
                        ) {
                            lastProgress = downloaded
                            onProgress(AssetDownloadProgress(downloaded, totalBytes))
                        }
                    }
                }
            }

            if (downloaded != artifact.sizeBytes) {
                if (downloaded > artifact.sizeBytes) temp.delete()
                throw IncompleteAssetDownloadException(downloaded, artifact.sizeBytes)
            }
            val actualSha256 = digest.digest().toHexString()
            if (!actualSha256.equals(artifact.sha256, ignoreCase = true)) {
                temp.delete()
                throw IOException("Downloaded asset checksum mismatch")
            }
        }

        replaceAtomically(temp, target)
        onProgress(AssetDownloadProgress(target.length(), artifact.sizeBytes))
        return target.toDownloadedFile(artifact)
    }

    private fun completedPartialFile(
        artifact: AssetDeliveryArtifact,
        target: File,
    ): File? {
        val temp = File(target.parentFile, "${artifact.id}.part")
        if (!temp.isFile || temp.length() != artifact.sizeBytes) return null
        if (!verifyFile(temp, artifact)) {
            temp.delete()
            return null
        }
        replaceAtomically(temp, target)
        return target
    }

    private fun replaceAtomically(temp: File, target: File) {
        if (target.exists() && !target.delete()) {
            temp.delete()
            throw IOException("Cannot replace existing asset file")
        }
        if (!temp.renameTo(target)) {
            temp.copyTo(target, overwrite = true)
            temp.delete()
        }
    }

    private fun verifyFile(file: File, artifact: AssetDeliveryArtifact): Boolean {
        if (file.length() != artifact.sizeBytes) return false
        return sha256(file).equals(artifact.sha256, ignoreCase = true)
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        updateDigest(digest, file)
        return digest.digest().toHexString()
    }

    private fun updateDigest(digest: MessageDigest, file: File) {
        file.inputStream().use { input ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            while (true) {
                val read = input.read(buffer)
                if (read == -1) break
                digest.update(buffer, 0, read)
            }
        }
    }

    private fun AssetFunctionRequest.toOkHttpRequest(): Request {
        val builder = Request.Builder().url(url)
        headers.forEach { (name, value) -> builder.addHeader(name, value) }
        return when (method.uppercase()) {
            "POST" -> builder
                .post((body ?: "").toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()

            "GET" -> builder.get().build()
            else -> throw IllegalArgumentException("Unsupported asset request method")
        }
    }

    private fun TicketArtifact.validateAgainst(expected: AssetDeliveryArtifact) {
        if (id != expected.id) {
            throw IOException("Asset ticket artifact mismatch")
        }
        sizeBytes?.validateSize(expected)
        sha256?.takeIf { it.isNotBlank() }?.validateSha256(expected)
    }

    private fun Long.validateSize(expected: AssetDeliveryArtifact) {
        if (this != expected.sizeBytes) {
            throw IOException("Asset metadata size mismatch")
        }
    }

    private fun String.validateSha256(expected: AssetDeliveryArtifact) {
        if (!equals(expected.sha256, ignoreCase = true)) {
            throw IOException("Asset metadata checksum mismatch")
        }
    }

    private fun AssetDeliveryArtifact.safeFileName(): String {
        val cleaned = fileName
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .replace(unsafeFileNameChars, "_")
            .trim()
        require(cleaned.isNotBlank()) { "Invalid asset file name" }
        return cleaned
    }

    private fun File.toDownloadedFile(artifact: AssetDeliveryArtifact): AssetDeliveryDownloadedFile =
        AssetDeliveryDownloadedFile(
            path = absolutePath,
            fileName = name,
            sizeBytes = length(),
            sha256 = artifact.sha256,
            mimeType = artifact.mimeType,
        )

    private fun File.toDownloadedDirectory(
        artifact: AssetDeliveryArtifact,
        sizeBytes: Long,
    ): AssetDeliveryDownloadedFile = AssetDeliveryDownloadedFile(
        path = absolutePath,
        fileName = artifact.fileName,
        sizeBytes = sizeBytes,
        sha256 = "",
        mimeType = artifact.mimeType,
        postImportPath = File(File(appContext.filesDir, "models/nlp"), artifact.id).absolutePath,
    )

    private fun ByteArray.toHexString(): String =
        joinToString("") { byte -> "%02x".format(byte.toInt() and 0xff) }

    @Serializable
    private data class AssetTicketResponse(
        val ticket: String,
        val expiresAt: String? = null,
        val artifact: TicketArtifact? = null,
    )

    @Serializable
    private data class TicketArtifact(
        val id: String,
        val fileName: String? = null,
        val sizeBytes: Long? = null,
        val sha256: String? = null,
        val deliveryClass: String? = null,
        val inventoryState: String? = null,
    )

    private class AssetHttpException(
        val statusCode: Int,
        message: String,
    ) : IOException(message)

    private class IncompleteAssetDownloadException(
        downloaded: Long,
        expected: Long,
    ) : IOException("Downloaded asset is incomplete ($downloaded/$expected bytes)")

    private fun IOException.isRetryableAssetFailure(): Boolean {
        if (message?.contains("checksum", ignoreCase = true) == true) return false
        if (message?.contains("size mismatch", ignoreCase = true) == true) return false
        val httpError = this as? AssetHttpException ?: return true
        return httpError.statusCode in RETRYABLE_HTTP_STATUS_CODES
    }

    private companion object {
        const val ASSET_DIR = "asset_delivery"
        const val SOURCE_MANIFEST_MARKER = ".source_manifest_sha256"
        const val PROGRESS_STEP_BYTES = 256L * 1024L
        const val ERROR_BODY_LIMIT = 240
        const val DOWNLOAD_ATTEMPTS = 3
        const val DOWNLOAD_RETRY_DELAY_MS = 750L
        const val DOWNLOAD_READ_TIMEOUT_MINUTES = 2L
        val RETRYABLE_HTTP_STATUS_CODES = setOf(408, 425, 429) + (500..599)
        val unsafeFileNameChars = Regex("[\\u0000-\\u001f\\\\/:*?\"<>|]")
    }
}
