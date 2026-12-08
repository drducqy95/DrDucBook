package io.legado.app.ui.assetdelivery.hf

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.legado.app.domain.model.asset.HuggingFacePackageInfo
import io.legado.app.domain.model.asset.HuggingFacePackageStatus
import io.legado.app.ui.widget.components.modalBottomSheet.AppModalBottomSheet

@Composable
fun AssetDownloadPromptSheet(
    visible: Boolean,
    packageInfo: HuggingFacePackageInfo?,
    status: HuggingFacePackageStatus,
    onStartDownload: (HuggingFacePackageInfo) -> Unit,
    onDismissRequest: () -> Unit,
) {
    if (packageInfo == null) return

    AppModalBottomSheet(
        show = visible,
        onDismissRequest = onDismissRequest,
        title = "Tải Gói Tài Nguyên Ngoại Tuyến",
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Text(
                text = packageInfo.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = packageInfo.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(12.dp))

            val compMB = "%.1f".format(packageInfo.sizeBytes / 1024f / 1024f)
            val uncompMB = "%.1f".format(packageInfo.uncompressedSizeBytes / 1024f / 1024f)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Dung lượng tải: $compMB MB (Giải nén: $uncompMB MB)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "💡 Để giữ kích thước ứng dụng siêu nhẹ (< 50 MB) theo chuẩn Micro-Kernel, các gói AI được nạp động từ Hugging Face Hub khi cần.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.outline,
            )

            Spacer(modifier = Modifier.height(16.dp))

            when (status) {
                is HuggingFacePackageStatus.Downloading -> {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        val speedMB = "%.2f".format(status.speedBytesPerSec / 1024f / 1024f)
                        val downloadedMB = "%.1f".format(status.bytesDownloaded / 1024f / 1024f)
                        val totalMB = "%.1f".format(status.totalBytes / 1024f / 1024f)
                        val percentInt = (status.percent * 100).toInt()

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Đang tải: $percentInt% ($downloadedMB / $totalMB MB)",
                                style = MaterialTheme.typography.labelMedium,
                            )
                            Text(
                                text = "$speedMB MB/s",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        LinearProgressIndicator(
                            progress = { status.percent },
                            modifier = Modifier.fillMaxWidth(),
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        OutlinedButton(
                            onClick = onDismissRequest,
                            modifier = Modifier.align(Alignment.End),
                        ) {
                            Text("Chạy nền")
                        }
                    }
                }
                is HuggingFacePackageStatus.Extracting -> {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Đang kiểm tra SHA-256 và giải nén bảo mật...",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }
                is HuggingFacePackageStatus.Installed -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        Button(onClick = onDismissRequest) {
                            Text("Đã sẵn sàng! Đóng")
                        }
                    }
                }
                is HuggingFacePackageStatus.Error -> {
                    Text(
                        text = "Lỗi: ${status.message}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        OutlinedButton(onClick = onDismissRequest) {
                            Text("Bỏ qua")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(onClick = { onStartDownload(packageInfo) }) {
                            Text("Thử lại")
                        }
                    }
                }
                else -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        OutlinedButton(onClick = onDismissRequest) {
                            Text("Để sau")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(onClick = { onStartDownload(packageInfo) }) {
                            Text("Tải ngay (1-Click)")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
