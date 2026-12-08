package io.legado.app.ui.game.dialog

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.legado.app.ui.game.CharacterUi
import io.legado.app.ui.game.FacilityInstanceUi
import io.legado.app.ui.game.ItemGrade
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.card.NormalCard
import io.legado.app.ui.widget.components.text.AppText

data class SectScriptureItem(
    val id: String,
    val name: String,
    val grade: ItemGrade,
    val typeName: String,
    val costContribution: Int,
    val minRealmTier: Int,
    val description: String
)

@Composable
fun SectScriptureDialog(
    facility: FacilityInstanceUi,
    character: CharacterUi,
    scriptures: List<SectScriptureItem> = listOf(
        SectScriptureItem("kf_basic_qi", "Thanh Hư Khí Quyết", ItemGrade.MYSTIC, "Tâm Pháp Chủ Tu (Hoàng Phẩm)", 50, 0, "Dẫn khí quán đan điền, bổ dưỡng chân nguyên và thức hải."),
        SectScriptureItem("kf_cloud_sword", "Thanh Vân Kiếm Khí", ItemGrade.YELLOW, "Võ Kỹ Kiếm Pháp (Hoàng Phẩm)", 80, 1, "Phóng xuất kiếm mang sắc bén, phiêu dật du long trảm địch."),
        SectScriptureItem("kf_iron_bell", "Hộ Thể Kim Chung Tráo", ItemGrade.MYSTIC, "Luyện Thể Bí Thuật (Huyền Phẩm)", 150, 1, "Nung nấu thể phách như kim cương, đúc tủy cường cốt, giảm thiểu thương tích."),
        SectScriptureItem("kf_nine_thunder", "Cửu Tiêu Lôi Đình Quyết", ItemGrade.EARTH, "Thần Thông Lôi Hệ (Địa Phẩm)", 300, 2, "Triệu hoán lôi phạt giáng thế, sát phạt cực thịnh oanh sát ma quái.")
    ),
    onLearnScripture: (scriptureId: String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoStories,
                        contentDescription = null,
                        tint = Color(0xFFF59E0B),
                        modifier = Modifier.size(24.dp)
                    )
                    Column {
                        AppText(
                            facility.name,
                            style = LegadoTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFF59E0B)
                        )
                        AppText(
                            "Tàng Kinh Các • Bí Tịch Tông Môn & Thần Thông",
                            style = LegadoTheme.typography.bodySmall,
                            color = Color.Gray
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Đóng", tint = Color.Gray)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Điểm cống hiến hiện có
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppText(
                        "Điểm Cống Hiến: ${character.sectContribution}",
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFF59E0B)
                    )
                    AppText(
                        "Cảnh Giới: ${character.realm.realmName}",
                        style = LegadoTheme.typography.bodySmall,
                        color = Color(0xFF38BDF8)
                    )
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(scriptures) { scrip ->
                        val canAfford = character.sectContribution >= scrip.costContribution
                        val isRealmQualified = character.realm.powerTier.tierIndex >= scrip.minRealmTier
                        val isLearned = character.kungfuList.any { it.id == scrip.id }

                        NormalCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 8.dp
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AppText(scrip.name, fontWeight = FontWeight.Bold, color = Color.White)
                                    AppText(
                                        "${scrip.costContribution} Cống Hiến",
                                        fontWeight = FontWeight.Bold,
                                        color = if (canAfford) Color(0xFFF59E0B) else Color.Red
                                    )
                                }
                                AppText(
                                    scrip.typeName,
                                    style = LegadoTheme.typography.bodySmall,
                                    color = Color(0xFF38BDF8)
                                )
                                AppText(
                                    scrip.description,
                                    style = LegadoTheme.typography.bodySmall,
                                    color = Color.LightGray,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )

                                Button(
                                    onClick = { onLearnScripture(scrip.id) },
                                    enabled = canAfford && isRealmQualified && !isLearned,
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isLearned) Color.DarkGray else Color(0xFFD97706)
                                    )
                                ) {
                                    val buttonText = when {
                                        isLearned -> "Đã Lĩnh Ngộ"
                                        !isRealmQualified -> "Cảnh Giới Chưa Đủ"
                                        !canAfford -> "Thiếu Điểm Cống Hiến"
                                        else -> "Đổi & Lĩnh Ngộ Bí Tịch"
                                    }
                                    AppText(buttonText, color = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                AppText("Rời Tàng Kinh Các", color = Color.Gray)
            }
        }
    )
}
