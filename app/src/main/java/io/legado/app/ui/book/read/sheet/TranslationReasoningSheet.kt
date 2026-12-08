package io.legado.app.ui.book.read.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import io.legado.app.ui.widget.components.SplicedColumnGroup
import io.legado.app.ui.widget.components.modalBottomSheet.AppModalBottomSheet
import io.legado.app.ui.widget.components.settingItem.SettingItem

/**
 * BottomSheet dialog displaying Chain-of-Thought (CoT) / reasoning text
 * extracted from DeepSeek R1, Qwen Thinking, and reasoning models.
 */
@Composable
fun TranslationReasoningSheet(
    show: Boolean,
    modelName: String,
    reasoningText: String,
    onDismissRequest: () -> Unit,
) {
    if (!show) return

    val clipboardManager = LocalClipboardManager.current

    AppModalBottomSheet(
        show = show,
        onDismissRequest = onDismissRequest,
        title = "Suy luận dịch thuật (CoT) · $modelName",
        endAction = {
            TextButton(
                onClick = {
                    clipboardManager.setText(AnnotatedString(reasoningText))
                }
            ) {
                Text("Sao chép")
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SplicedColumnGroup(title = "Nội dung phân tích & lý giải") {
                if (reasoningText.isBlank()) {
                    SettingItem(
                        title = "Không có dữ liệu suy luận",
                        description = "Mô hình này không phát sinh khối thẻ <think> hoặc reasoning_content."
                    )
                } else {
                    Text(
                        text = reasoningText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                    )
                }
            }
        }
    }
}
