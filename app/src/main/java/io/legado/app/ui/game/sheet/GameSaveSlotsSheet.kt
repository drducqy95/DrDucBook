package io.legado.app.ui.game.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.legado.app.data.entities.game.GameSaveSlotEntity
import io.legado.app.domain.gateway.GameSaveSlotMeta
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.card.NormalCard
import io.legado.app.ui.widget.components.modalBottomSheet.AppModalBottomSheet
import io.legado.app.ui.widget.components.text.AppText
import kotlinx.collections.immutable.ImmutableList
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val MANUAL_SLOT_IDS = listOf(
    "manual_1" to "Ô lưu 1",
    "manual_2" to "Ô lưu 2",
    "manual_3" to "Ô lưu 3",
)

@Composable
fun GameSaveSlotsSheet(
    show: Boolean,
    slots: ImmutableList<GameSaveSlotMeta>,
    onDismissRequest: () -> Unit,
    onSaveSlot: (slotId: String, label: String) -> Unit,
    onLoadSlot: (slotId: String) -> Unit,
    onDeleteSlot: (slotId: String) -> Unit,
) {
    AppModalBottomSheet(
        show = show,
        onDismissRequest = onDismissRequest,
        title = "Quản lý lưu tiến trình",
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val autoMeta = slots.firstOrNull { it.slotId == GameSaveSlotEntity.AUTO_SLOT_ID }
            SaveSlotCard(
                title = "Lưu tự động",
                meta = autoMeta,
                allowSave = true,
                allowDelete = autoMeta != null,
                onSave = { onSaveSlot(GameSaveSlotEntity.AUTO_SLOT_ID, "Lưu tự động") },
                onLoad = { onLoadSlot(GameSaveSlotEntity.AUTO_SLOT_ID) },
                onDelete = { onDeleteSlot(GameSaveSlotEntity.AUTO_SLOT_ID) },
            )
            MANUAL_SLOT_IDS.forEach { (slotId, label) ->
                val meta = slots.firstOrNull { it.slotId == slotId }
                SaveSlotCard(
                    title = label,
                    meta = meta,
                    allowSave = true,
                    allowDelete = meta != null,
                    onSave = { onSaveSlot(slotId, label) },
                    onLoad = { onLoadSlot(slotId) },
                    onDelete = { onDeleteSlot(slotId) },
                )
            }
        }
    }
}

@Composable
private fun SaveSlotCard(
    title: String,
    meta: GameSaveSlotMeta?,
    allowSave: Boolean,
    allowDelete: Boolean,
    onSave: () -> Unit,
    onLoad: () -> Unit,
    onDelete: () -> Unit,
) {
    NormalCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            AppText(text = title, style = LegadoTheme.typography.titleSmall)
            if (meta == null) {
                AppText(
                    text = "Chưa có dữ liệu lưu.",
                    style = LegadoTheme.typography.bodySmall,
                )
            } else {
                val timeText = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
                    .format(Date(meta.updatedAt))
                AppText(
                    text = "${meta.characterName} · ${meta.realmTitle}",
                    style = LegadoTheme.typography.bodyMedium,
                )
                AppText(
                    text = "Năm ${meta.gameYear} Tháng ${meta.gameMonth} · Lưu lúc $timeText",
                    style = LegadoTheme.typography.bodySmall,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (allowSave) {
                    Button(onClick = onSave) {
                        Text("Lưu")
                    }
                }
                if (meta != null) {
                    OutlinedButton(onClick = onLoad) {
                        Text("Tải")
                    }
                }
                if (allowDelete) {
                    TextButton(onClick = onDelete) {
                        Text("Xóa")
                    }
                }
            }
        }
    }
}
