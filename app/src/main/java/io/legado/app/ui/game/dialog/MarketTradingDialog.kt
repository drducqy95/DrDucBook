package io.legado.app.ui.game.dialog

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import io.legado.app.ui.game.FacilityInstanceUi
import io.legado.app.ui.game.InventoryItemUi
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.card.NormalCard
import io.legado.app.ui.widget.components.text.AppText
import kotlinx.collections.immutable.ImmutableList

@Composable
fun MarketTradingDialog(
    facility: FacilityInstanceUi,
    itemsForSale: ImmutableList<InventoryItemUi>,
    playerInventory: ImmutableList<InventoryItemUi>,
    playerSpiritStones: Long,
    inventoryUsed: Int,
    inventoryMax: Int,
    onBuyItem: (InventoryItemUi) -> Unit,
    onSellItem: (InventoryItemUi) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(imageVector = Icons.Default.ShoppingCart, contentDescription = null, tint = Color(0xFF10B981), modifier = Modifier.size(24.dp))
                    Column {
                        AppText(facility.name, style = LegadoTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color(0xFF10B981))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                Icon(imageVector = Icons.Default.Diamond, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(11.dp))
                                AppText("$playerSpiritStones Linh Thạch", fontSize = 11.sp, color = Color(0xFF38BDF8))
                            }
                            AppText("• Túi đồ: $inventoryUsed/$inventoryMax ô", fontSize = 11.sp, color = Color(0xFF94A3B8))
                        }
                    }
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Đóng", tint = Color(0xFF94A3B8))
                }
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = Color(0xFF1E293B),
                    contentColor = Color(0xFF10B981)
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { AppText("Mua Vật Phẩm", color = if (selectedTab == 0) Color(0xFF10B981) else Color(0xFF94A3B8), fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { AppText("Bán Đồ Trong Túi (${playerInventory.size})", color = if (selectedTab == 1) Color(0xFF10B981) else Color(0xFF94A3B8), fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                    )
                }

                if (selectedTab == 0) {
                    // Danh sách mua
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 280.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(itemsForSale) { item ->
                            val cost = when (item.id) {
                                "item_herb_uan_linh" -> 10L
                                "item_herb_huyet_tinh" -> 15L
                                "item_herb_thien_huyet" -> 25L
                                "item_pill_tu_khi" -> 50L
                                "item_pill_hoi_xuan" -> 30L
                                "item_pill_tay_tuy" -> 150L
                                else -> 40L
                            }
                            val canBuy = playerSpiritStones >= cost && inventoryUsed < inventoryMax

                            NormalCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 10.dp) {
                                Row(
                                    modifier = Modifier.background(Color(0xFF162238)).padding(8.dp).fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = Color(0xFF0F172A),
                                            border = BorderStroke(1.dp, Color(item.grade.colorHex)),
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            AsyncImage(model = item.iconAsset, contentDescription = item.name, modifier = Modifier.fillMaxSize().padding(4.dp))
                                        }
                                        Column {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                AppText(item.name, fontWeight = FontWeight.Bold, color = Color(item.grade.colorHex), fontSize = 12.sp)
                                                AppText("(${item.grade.displayName})", fontSize = 10.sp, color = Color(0xFF94A3B8))
                                            }
                                            AppText(item.description, style = LegadoTheme.typography.bodySmall, color = Color(0xFFCBD5E1), fontSize = 10.sp, maxLines = 1)
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Icon(imageVector = Icons.Default.Diamond, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(10.dp))
                                                AppText("$cost Linh Thạch", fontSize = 10.sp, color = Color(0xFF38BDF8))
                                            }
                                        }
                                    }

                                    Button(
                                        onClick = { onBuyItem(item) },
                                        enabled = canBuy,
                                        modifier = Modifier.height(32.dp),
                                        shape = RoundedCornerShape(6.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981), contentColor = Color(0xFF0F172A)),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        AppText("Mua", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Danh sách bán
                    if (playerInventory.isEmpty()) {
                        Surface(shape = RoundedCornerShape(8.dp), color = Color(0xFF162238), modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                            Box(modifier = Modifier.padding(16.dp), contentAlignment = Alignment.Center) {
                                AppText("Túi đồ hiện đang trống, không có vật phẩm để bán!", color = Color(0xFF94A3B8), fontSize = 12.sp)
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth().heightIn(max = 280.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(playerInventory) { item ->
                                val sellPrice = when (item.grade) {
                                    io.legado.app.ui.game.ItemGrade.MORTAL -> 5L
                                    io.legado.app.ui.game.ItemGrade.YELLOW -> 15L
                                    io.legado.app.ui.game.ItemGrade.MYSTIC -> 45L
                                    io.legado.app.ui.game.ItemGrade.EARTH -> 120L
                                    io.legado.app.ui.game.ItemGrade.HEAVEN -> 350L
                                    io.legado.app.ui.game.ItemGrade.APEX -> 1000L
                                }

                                NormalCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 10.dp) {
                                    Row(
                                        modifier = Modifier.background(Color(0xFF162238)).padding(8.dp).fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = Color(0xFF0F172A),
                                                border = BorderStroke(1.dp, Color(item.grade.colorHex)),
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                AsyncImage(model = item.iconAsset, contentDescription = item.name, modifier = Modifier.fillMaxSize().padding(4.dp))
                                            }
                                            Column {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    AppText(item.name, fontWeight = FontWeight.Bold, color = Color(item.grade.colorHex), fontSize = 12.sp)
                                                    AppText("x${item.quantity}", color = Color(0xFFFFD700), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                }
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Icon(imageVector = Icons.Default.Diamond, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(10.dp))
                                                    AppText("Bán thu về +$sellPrice Linh Thạch", fontSize = 10.sp, color = Color(0xFF38BDF8))
                                                }
                                            }
                                        }

                                        Button(
                                            onClick = { onSellItem(item) },
                                            modifier = Modifier.height(32.dp),
                                            shape = RoundedCornerShape(6.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444), contentColor = Color.White),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            AppText("Bán", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                        }
                                    }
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
