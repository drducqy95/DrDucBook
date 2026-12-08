package io.legado.app.ui.game.dialog

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Hardware
import androidx.compose.material.icons.filled.LocalFireDepartment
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
import io.legado.app.ui.game.ForgingRecipeUi
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.card.NormalCard
import io.legado.app.ui.widget.components.text.AppText
import kotlinx.collections.immutable.ImmutableList

@Composable
fun ForgeSmithyDialog(
    facility: FacilityInstanceUi,
    recipes: ImmutableList<ForgingRecipeUi>,
    playerSpiritStones: Long = 0L,
    onCraftEquipment: (recipeId: String) -> Unit,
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
                        imageVector = Icons.Default.LocalFireDepartment,
                        contentDescription = null,
                        tint = Color(0xFFF97316),
                        modifier = Modifier.size(24.dp)
                    )
                    Column {
                        AppText(
                            facility.name,
                            style = LegadoTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFF97316)
                        )
                        AppText(
                            "Đúc Tôi Pháp Bảo • Khắc Trận Thần Binh • Khí Linh Thức Tỉnh",
                            style = LegadoTheme.typography.bodySmall,
                            color = Color(0xFFFDBA74),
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
                    color = Color(0xFF241006),
                    modifier = Modifier.fillMaxWidth().border(1.dp, Color(0xFF9A3412), RoundedCornerShape(8.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppText("Linh Thạch Hiện Có:", color = Color(0xFFFED7AA), fontSize = 11.sp)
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
                                            listOf(Color(0xFF261208), Color(0xFF140803))
                                        )
                                    )
                                    .border(1.dp, Color(0xFFF97316).copy(alpha = 0.4f), RoundedCornerShape(10.dp))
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
                                            color = Color(0xFF7C2D12)
                                        ) {
                                            AppText(
                                                recipe.weaponType.title,
                                                color = Color(0xFFFED7AA),
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        AppText(recipe.name, fontWeight = FontWeight.Bold, color = Color(0xFFFFF7ED), fontSize = 13.sp)
                                    }

                                    // GIÁ LINH THẠCH HIỂN THỊ RÕ RÀNG TỪ ĐẦU
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Icon(Icons.Default.Diamond, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(13.dp))
                                        AppText("${recipe.costSpiritStones} Đ", color = Color(0xFF38BDF8), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                }

                                AppText("• Thuộc Tính Cơ Bản: ${recipe.baseStatDesc}", color = Color(0xFFE2E8F0), fontSize = 11.sp)
                                AppText("• Nguyên Liệu Cần: ${recipe.requiredMaterialDesc}", color = Color(0xFFCBD5E1), fontSize = 11.sp)

                                // PHẦN THƯỞNG ẨN TRƯỚC KHI ĐÚC
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color(0xFF0C0502),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        AppText("Lực Đúc & Khí Linh:", color = Color(0xFFFFD700), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        AppText(recipe.rewardMysteryHint, color = Color(0xFF94A3B8), fontSize = 10.sp)
                                    }
                                }

                                Button(
                                    onClick = { onCraftEquipment(recipe.id) },
                                    modifier = Modifier.fillMaxWidth().height(34.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEA580C)),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon(Icons.Default.Hardware, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                        AppText("Khai Lò Rèn Đúc (${recipe.costSpiritStones} Linh Thạch)", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 11.sp)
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
                AppText("Rời Lò Rèn", color = Color(0xFF94A3B8))
            }
        },
        containerColor = Color(0xFF130803)
    )
}
