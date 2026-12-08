package io.legado.app.ui.ai.router

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import io.legado.app.utils.CookieJsonParser
import io.legado.app.utils.toastOnUi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.legado.app.data.repository.ai.AiAccountPoolManager
import io.legado.app.domain.model.AccountStatus
import io.legado.app.domain.model.UpstreamAccount
import io.legado.app.ui.widget.components.AppTextField
import io.legado.app.ui.widget.components.SplicedColumnGroup
import io.legado.app.ui.widget.components.modalBottomSheet.AppModalBottomSheet
import io.legado.app.ui.widget.components.settingItem.ClickableSettingItem
import io.legado.app.ui.widget.components.settingItem.SettingItem

/**
 * BottomSheet dialog for managing multi-account pools, viewing cooldowns,
 * and bulk pasting credentials (label----credential).
 */
@Composable
fun AccountMatrixSheet(
    show: Boolean,
    providerId: String,
    providerName: String,
    onDismissRequest: () -> Unit,
) {
    if (!show) return

    val pool = remember(providerId) { AiAccountPoolManager.getPool(providerId) }
    var accounts by remember(providerId) { mutableStateOf(pool.accounts) }
    var bulkText by remember { mutableStateOf("") }
    var isBulkInputVisible by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val jsonCookiePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val fileText = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                val resolved = CookieJsonParser.resolveCredentialForProtocol(providerId, fileText)
                val parsed = CookieJsonParser.parse(fileText)
                if (!resolved.isNullOrBlank()) {
                    AiAccountPoolManager.upsertAccount(
                        providerId,
                        UpstreamAccount(
                            providerId = providerId,
                            label = "JSON Import (${parsed?.count ?: 1} cookies)",
                            credential = resolved,
                            status = AccountStatus.ACTIVE,
                        )
                    )
                    accounts = AiAccountPoolManager.getPool(providerId).accounts
                    val count = parsed?.count ?: 1
                    context.toastOnUi("Đã thêm tài khoản với $count cookies/token vào Pool")
                } else {
                    context.toastOnUi("Không tìm thấy cookies hoặc token hợp lệ trong file JSON đã chọn")
                }
            }.onFailure {
                context.toastOnUi("Lỗi đọc file: ${it.localizedMessage}")
            }
        }
    }

    AppModalBottomSheet(
        show = show,
        onDismissRequest = onDismissRequest,
        title = "Quản lý Pool · $providerName",
        endAction = {
            TextButton(onClick = onDismissRequest) {
                Text("Đóng")
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SplicedColumnGroup(title = "Trạng thái Pool") {
                val activeCount = accounts.count { it.status == AccountStatus.ACTIVE }
                val cooldownCount = accounts.count { it.status == AccountStatus.COOLING_DOWN }
                val expiredCount = accounts.count { it.status == AccountStatus.EXPIRED }

                SettingItem(
                    title = "Tổng số tài khoản: ${accounts.size}",
                    description = "🟢 Hoạt động: $activeCount  |  🟡 Hồi chiêu: $cooldownCount  |  🔴 Hết hạn: $expiredCount",
                )
            }

            SplicedColumnGroup(title = "Danh sách tài khoản trong Pool") {
                if (accounts.isEmpty()) {
                    SettingItem(
                        title = "Chưa có tài khoản nào trong Pool",
                        description = "Dán danh sách token/cookie bên dưới để nạp hàng loạt.",
                    )
                } else {
                    accounts.forEachIndexed { index, account ->
                        val statusLabel = when (account.status) {
                            AccountStatus.ACTIVE -> "🟢 Hoạt động"
                            AccountStatus.COOLING_DOWN -> {
                                val remainingSec = account.remainingCooldownSeconds()
                                "🟡 Cooldown ${remainingSec}s"
                            }
                            AccountStatus.EXPIRED -> "🔴 Hết hạn"
                            AccountStatus.DISABLED -> "⚪ Đã tắt"
                        }

                        val credPreview = if (account.credential.length > 24) {
                            account.credential.take(12) + "..." + account.credential.takeLast(8)
                        } else {
                            account.credential
                        }

                        ClickableSettingItem(
                            title = "${index + 1}. ${account.label}",
                            description = "Credential: $credPreview | Thất bại: ${account.failureCount}",
                            option = statusLabel,
                            onClick = {
                                // Toggle status or remove
                                AiAccountPoolManager.removeAccount(providerId, account.id)
                                accounts = AiAccountPoolManager.getPool(providerId).accounts
                            }
                        )
                    }
                }
            }

            if (!isBulkInputVisible) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        modifier = Modifier.weight(1f),
                        onClick = { isBulkInputVisible = true }
                    ) {
                        Text("+ Bulk Paste")
                    }
                    OutlinedButton(
                        modifier = Modifier.weight(1f),
                        onClick = {
                            runCatching { jsonCookiePickerLauncher.launch("*/*") }
                                .onFailure { context.toastOnUi("Không thể mở trình chọn file: ${it.localizedMessage}") }
                        }
                    ) {
                        Text("📁 Nạp File JSON")
                    }
                }
            } else {
                SplicedColumnGroup(title = "Nhập danh sách tài khoản") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Định dạng mỗi dòng:\n• TênTàiKhoản----Credential\n• Hoặc chỉ dán Credential (Token/Cookie)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        AppTextField(
                            value = bulkText,
                            onValueChange = { bulkText = it },
                            label = "Dán danh sách tài khoản vào đây...",
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 120.dp, max = 240.dp)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    isBulkInputVisible = false
                                    bulkText = ""
                                }
                            ) {
                                Text("Hủy")
                            }
                            Button(
                                modifier = Modifier.weight(1f),
                                enabled = bulkText.isNotBlank(),
                                onClick = {
                                    val count = AiAccountPoolManager.bulkUpsert(providerId, bulkText)
                                    accounts = AiAccountPoolManager.getPool(providerId).accounts
                                    isBulkInputVisible = false
                                    bulkText = ""
                                }
                            ) {
                                Text("Thêm vào Pool")
                            }
                        }
                    }
                }
            }
        }
    }
}
