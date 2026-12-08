package io.legado.app.ui.game.dialog

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.legado.app.ui.game.AlchemyRecipeUi
import io.legado.app.ui.game.FacilityInstanceUi
import io.legado.app.ui.game.InventoryItemUi
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.card.NormalCard
import io.legado.app.ui.widget.components.text.AppText
import kotlinx.collections.immutable.ImmutableList

@Composable
fun AlchemyModalDialog(
    facility: FacilityInstanceUi,
    recipes: ImmutableList<AlchemyRecipeUi>,
    playerInventory: ImmutableList<InventoryItemUi>,
    playerStamina: Float,
    onRefineElixir: (AlchemyRecipeUi) -> Unit,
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
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(imageVector = Icons.Default.Science, contentDescription = null, tint = Color(0xFFA855F7), modifier = Modifier.size(24.dp))
                    Column {
                        AppText(facility.name, style = LegadoTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color(0xFFA855F7))
                        AppText("Luyện Đan Lô • Dẫn Địa Hỏa Ngưng Đan Dược", style = LegadoTheme.typography.bodySmall, color = Color(0xFF94A3B8), fontSize = 11.sp)
                    }
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Đóng", tint = Color(0xFF94A3B8))
                }
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AppText("Danh Sách Đan Phương Hiện Khả Dụng:", style = LegadoTheme.typography.labelSmall, color = Color(0xFFFFD700), fontWeight = FontWeight.Bold)

                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(recipes) { recipe ->
                        val count1 = playerInventory.firstOrNull { it.name == recipe.requiredHerbName1 }?.quantity ?: 0
                        val count2 = if (recipe.requiredHerbName2.isNotBlank()) {
                            playerInventory.firstOrNull { it.name == recipe.requiredHerbName2 }?.quantity ?: 0
                        } else 999
                        val hasIngredients = count1 >= recipe.requiredHerbCount1 && count2 >= recipe.requiredHerbCount2
                        val hasStamina = playerStamina >= recipe.costStamina
                        val canCraft = hasIngredients && hasStamina

                        NormalCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 10.dp) {
                            Column(
                                modifier = Modifier.background(Color(0xFF162238)).padding(10.dp).fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        AppText(recipe.name, fontWeight = FontWeight.Bold, color = Color(recipe.resultPillGrade.colorHex), fontSize = 13.sp)
                                        Surface(shape = RoundedCornerShape(4.dp), color = Color(recipe.resultPillGrade.colorHex).copy(alpha = 0.2f)) {
                                            AppText(recipe.resultPillGrade.displayName, color = Color(recipe.resultPillGrade.colorHex), fontSize = 9.sp, modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp))
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Icon(imageVector = Icons.Default.FlashOn, contentDescription = null, tint = Color(0xFF10B981), modifier = Modifier.size(11.dp))
                                        AppText("-${recipe.costStamina.toInt()} Khí Lực", fontSize = 10.sp, color = Color(0xFF10B981))
                                    }
                                }

                                AppText(recipe.description, style = LegadoTheme.typography.bodySmall, color = Color(0xFFCBD5E1), fontSize = 11.sp)

                                // Nguyên liệu yêu cầu
                                Surface(shape = RoundedCornerShape(6.dp), color = Color(0xFF0F172A), modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        AppText("Nguyên Liệu Yêu Cầu:", fontSize = 10.sp, color = Color(0xFF94A3B8), fontWeight = FontWeight.Bold)
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            val c1Color = if (count1 >= recipe.requiredHerbCount1) Color(0xFF10B981) else Color(0xFFEF4444)
                                            AppText("• ${recipe.requiredHerbName1}: $count1/${recipe.requiredHerbCount1}", fontSize = 11.sp, color = c1Color)
                                        }
                                        if (recipe.requiredHerbName2.isNotBlank()) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                val c2Color = if (count2 >= recipe.requiredHerbCount2) Color(0xFF10B981) else Color(0xFFEF4444)
                                                AppText("• ${recipe.requiredHerbName2}: $count2/${recipe.requiredHerbCount2}", fontSize = 11.sp, color = c2Color)
                                            }
                                        }
                                    }
                                }

                                Button(
                                    onClick = { onRefineElixir(recipe) },
                                    enabled = canCraft,
                                    modifier = Modifier.fillMaxWidth().height(34.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFA855F7), contentColor = Color.White)
                                ) {
                                    AppText(if (hasIngredients) "Bắt Đầu Luyện Chế (Tỷ lệ: ${(recipe.successRate * 100).toInt()}%)" else "Thiếu Nguyên Liệu Thảo Dược", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {},
        containerColor = Color(0xFF0F172A),
        shape = RoundedCornerShape(16.dp)
    )
}
