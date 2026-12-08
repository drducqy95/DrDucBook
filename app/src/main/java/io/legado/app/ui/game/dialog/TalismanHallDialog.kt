package io.legado.app.ui.game.dialog

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.legado.app.ui.game.FacilityInstanceUi
import io.legado.app.ui.game.TalismanRecipeUi
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.card.NormalCard
import io.legado.app.ui.widget.components.text.AppText
import kotlinx.collections.immutable.ImmutableList

@Composable
fun TalismanHallDialog(
    facility: FacilityInstanceUi,
    recipes: ImmutableList<TalismanRecipeUi>,
    playerSpiritStones: Long = 0L,
    onCraftTalisman: (recipeId: String) -> Unit,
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
                        imageVector = Icons.Default.Edit,
                        contentDescription = null,
                        tint = Color(0xFFEAB308),
                        modifier = Modifier.size(24.dp)
                    )
                    Column {
                        AppText(
                            facility.name,
                            style = LegadoTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFEAB308)
                        )
                        AppText(
                            "Điện Đường Chế Phù • Chu Sa Chu Bút • Thần Thông Phong Ấn",
                            style = LegadoTheme.typography.bodySmall,
                            color = Color(0xFFFDE047),
                            fontSize = 11.sp
                        )
                    }
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Đóng", tint = Color(0xFF94A3B8))
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header tài sản
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFF262006),
                    modifier = Modifier.fillMaxWidth().border(1.dp, Color(0xFF854D0E), RoundedCornerShape(8.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppText("Linh Thạch Hiện Có:", color = Color(0xFFFEF08A), fontSize = 11.sp)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.Diamond, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(14.dp))
                            AppText("$playerSpiritStones", color = Color(0xFF38BDF8), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(recipes) { recipe ->
                        NormalCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 10.dp) {
                            Column(
                                modifier = Modifier
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color(0xFF28230A), Color(0xFF141103))
                                        )
                                    )
                                    .border(1.dp, Color(0xFFCA8A04).copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = Color(0xFF713F12)
                                        ) {
                                            AppText(
                                                recipe.talismanType.title,
                                                color = Color(0xFFFEF08A),
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        AppText(recipe.name, fontWeight = FontWeight.Bold, color = Color(0xFFFEF9C3), fontSize = 13.sp)
                                    }

                                    // GIÁ LINH THẠCH HIỂN THỊ RÕ RÀNG TỪ ĐẦU
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Icon(Icons.Default.Diamond, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(13.dp))
                                        AppText("${recipe.costSpiritStones} Đ", color = Color(0xFF38BDF8), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                }

                                AppText("• Hiệu Quả: ${recipe.baseEffectDesc}", color = Color(0xFFE2E8F0), fontSize = 11.sp)
                                AppText("• Vật Liệu: ${recipe.materialsDesc}", color = Color(0xFFCBD5E1), fontSize = 11.sp)

                                // PHẦN THƯỞNG ẨN TRƯỚC KHI VẼ
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color(0xFF0C0A02),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        AppText("Linh Uy Phù Chú:", color = Color(0xFFFFD700), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        AppText(recipe.rewardMysteryHint, color = Color(0xFF94A3B8), fontSize = 10.sp)
                                    }
                                }

                                Button(
                                    onClick = { onCraftTalisman(recipe.id) },
                                    modifier = Modifier.fillMaxWidth().height(34.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFCA8A04)),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color.Black, modifier = Modifier.size(14.dp))
                                        AppText("Hạ Bút Vẽ Phù (${recipe.costSpiritStones} Linh Thạch)", fontWeight = FontWeight.Bold, color = Color.Black, fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                AppText("Rời Phù Đường", color = Color(0xFF94A3B8))
            }
        },
        containerColor = Color(0xFF141003)
    )
}
