package io.legado.app.ui.game.sheet

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.HistoryEdu
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlin.math.roundToInt
import coil.compose.AsyncImage
import io.legado.app.domain.game.core.model.AiArchetype
import io.legado.app.domain.game.core.model.PowerTier
import io.legado.app.domain.game.east.model.IncarnationType
import io.legado.app.domain.game.east.model.SixRealms
import io.legado.app.ui.game.CharacterUi
import io.legado.app.ui.game.InventoryItemUi
import io.legado.app.ui.game.ItemGrade
import io.legado.app.ui.game.StorageArtifactUi
import io.legado.app.ui.game.widget.GameAvatar
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.card.NormalCard
import io.legado.app.ui.widget.components.text.AppText
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CharacterProfileSheet(
    character: CharacterUi,
    inventoryItems: ImmutableList<InventoryItemUi> = persistentListOf(),
    equippedStorageArtifact: StorageArtifactUi? = null,
    baseInventoryCapacity: Int = 5,
    totalInventoryCapacity: Int = 5,
    initialTab: Int = 0,
    onItemClick: (InventoryItemUi) -> Unit = {},
    onManageStorageArtifact: () -> Unit = {},
    onRemoveStorageArtifact: () -> Unit = {},
    onSortInventory: () -> Unit = {},
    onMoveItem: (fromSlot: Int, toSlot: Int) -> Unit = { _, _ -> },
    onOpenAllocatePoints: () -> Unit = {},
    onOpenRespecPoints: () -> Unit = {},
    onOpenCharmAppraisal: () -> Unit = {},
    onOpenRenameDaoTitle: () -> Unit = {},
    onOpenFortuitousLog: () -> Unit = {},
    onOpenAttributeDetail: () -> Unit = {},
    onOpenPortraitShowcase: () -> Unit = {},
    onRerollCharacter: () -> Unit = {},
    onDismiss: () -> Unit,
) {
    var selectedTab by remember { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    val tabTitles = remember { listOf("Ngoại Hình", "Thuộc Tính", "Trữ Vật Giới") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color(0xFF0F172A),
    ) {
        CompositionLocalProvider(LocalContentColor provides Color(0xFFF1F5F9)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.88f)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
            // Header Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Face,
                        contentDescription = null,
                        tint = Color(0xFFFFD700),
                        modifier = Modifier.size(24.dp)
                    )
                    AppText(
                        text = "Hồ Sơ Đạo Hữu",
                        style = LegadoTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFAF0CA)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF1E293B)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Diamond, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(14.dp))
                        AppText(
                            text = "${character.spiritStones} Linh Thạch",
                            style = LegadoTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF38BDF8)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Navigation Tabs: [Ngoại Hình] [Thuộc Tính] [Trữ Vật Giới]
            SecondaryTabRow(
                selectedTabIndex = selectedTab,
                containerColor = Color(0xFF1E293B),
                contentColor = Color(0xFFFFD700),
                modifier = Modifier.clip(RoundedCornerShape(12.dp))
            ) {
                tabTitles.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = {
                            AppText(
                                text = title,
                                fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal,
                                color = if (selectedTab == index) Color(0xFFFFD700) else Color(0xFF94A3B8),
                                fontSize = 13.sp
                            )
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Tab Content
            when (selectedTab) {
                0 -> AppearanceTab(
                    character = character,
                    onOpenCharmAppraisal = onOpenCharmAppraisal,
                    onOpenRenameDaoTitle = onOpenRenameDaoTitle,
                    onOpenFortuitousLog = onOpenFortuitousLog,
                    onOpenPortraitShowcase = onOpenPortraitShowcase
                )
                1 -> AttributesTab(
                    character = character,
                    onOpenAllocatePoints = onOpenAllocatePoints,
                    onOpenRespecPoints = onOpenRespecPoints,
                    onOpenAttributeDetail = onOpenAttributeDetail
                )
                2 -> InventoryTab(
                    character = character,
                    inventoryItems = inventoryItems,
                    equippedStorageArtifact = equippedStorageArtifact,
                    baseInventoryCapacity = baseInventoryCapacity,
                    totalInventoryCapacity = totalInventoryCapacity,
                    onItemClick = onItemClick,
                    onManageStorageArtifact = onManageStorageArtifact,
                    onRemoveStorageArtifact = onRemoveStorageArtifact,
                    onSortInventory = onSortInventory,
                    onMoveItem = onMoveItem,
                )
            }
        }
        }
    }
}

@Composable
private fun AppearanceTab(
    character: CharacterUi,
    onOpenCharmAppraisal: () -> Unit,
    onOpenRenameDaoTitle: () -> Unit,
    onOpenFortuitousLog: () -> Unit,
    onOpenPortraitShowcase: () -> Unit,
) {
    val realmBorderColor = when (character.realm.powerTier) {
        PowerTier.TIER_0_MORTAL -> Color(0xFF94A3B8)
        PowerTier.TIER_1_SUPERHUMAN_NOVICE -> Color(0xFF81C784)
        PowerTier.TIER_2_TRANSCENDENT_MASTER -> Color(0xFF38BDF8)
        PowerTier.TIER_3_GRANDMASTER -> Color(0xFFFFD700)
        PowerTier.TIER_4_DOMAIN_SOVEREIGN -> Color(0xFFA855F7)
        PowerTier.TIER_5_APEX_MORTAL -> Color(0xFFFF3D00)
        else -> Color(0xFFFF007F)
    }

    val charmTier = when {
        character.charm >= 700 -> "Tiên Tư"
        character.charm >= 550 -> "Xuất Chúng"
        character.charm >= 400 -> "Thanh Tú"
        else -> "Bình Phàm"
    }
    val charmColor = when {
        character.charm >= 700 -> Color(0xFFFFD700)
        character.charm >= 550 -> Color(0xFF38BDF8)
        character.charm >= 400 -> Color(0xFF10B981)
        else -> Color(0xFF94A3B8)
    }

    val personalityColor = when (character.personality) {
        AiArchetype.CAUTIOUS -> Color(0xFF10B981)
        AiArchetype.RIGHTEOUS -> Color(0xFFFFD700)
        AiArchetype.AMBITIOUS -> Color(0xFFEF4444)
        AiArchetype.SOCIABLE -> Color(0xFF38BDF8)
        AiArchetype.MARTIAL_MANIAC -> Color(0xFFA855F7)
        AiArchetype.MERCHANT_GREEDY -> Color(0xFFF59E0B)
    }
    val personalityIcon = when (character.personality) {
        AiArchetype.CAUTIOUS -> "🛡️"
        AiArchetype.RIGHTEOUS -> "⚖️"
        AiArchetype.AMBITIOUS -> "⚡"
        AiArchetype.SOCIABLE -> "🤝"
        AiArchetype.MARTIAL_MANIAC -> "⚔️"
        AiArchetype.MERCHANT_GREEDY -> "💎"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Chân Dung & Định Danh Thu Gọn Dạng Ngang (Horizontal Compact Header)
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color(0xFF131D31),
            border = BorderStroke(1.dp, Color(0xFF1E293B)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Avatar thu gọn 64dp - Hiển thị chuẩn ngũ quan & Click mở Pop-up Lập Hội Quỷ Cốc
                GameAvatar(
                    avatarUrl = character.avatarUrl,
                    modifier = Modifier.size(64.dp),
                    contentDescription = character.name,
                    borderColor = realmBorderColor,
                    borderWidth = 2.5.dp,
                    onClick = onOpenPortraitShowcase
                )

                // Cụm thông tin định danh
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AppText(
                            text = character.name,
                            style = LegadoTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = realmBorderColor.copy(alpha = 0.2f),
                            border = BorderStroke(0.5.dp, realmBorderColor.copy(alpha = 0.5f))
                        ) {
                            AppText(
                                text = character.realm.realmName,
                                style = LegadoTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = realmBorderColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    // Hàng 2: Đạo Hiệu + Khí Chất + Tính Cách
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFFFFD700).copy(alpha = 0.15f),
                            border = BorderStroke(0.5.dp, Color(0xFFFFD700).copy(alpha = 0.5f))
                        ) {
                            AppText(
                                text = "🏷️ ${character.daoTitle}",
                                color = Color(0xFFFFD700),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = charmColor.copy(alpha = 0.15f),
                            border = BorderStroke(0.5.dp, charmColor.copy(alpha = 0.5f))
                        ) {
                            AppText(
                                text = "✨ $charmTier (${character.charm})",
                                color = charmColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = personalityColor.copy(alpha = 0.15f),
                            border = BorderStroke(0.5.dp, personalityColor.copy(alpha = 0.5f))
                        ) {
                            AppText(
                                text = "$personalityIcon ${character.personality.displayName.take(8)}",
                                color = personalityColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }

                    // Hàng 3: Thọ Nguyên
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        AppText(
                            text = "⏳ Thọ Nguyên:",
                            color = Color(0xFF94A3B8),
                            fontSize = 10.sp
                        )
                        AppText(
                            text = if (character.maxLifespanYears == -1) "${character.currentLifespanYears} tuổi / Bất Tử"
                            else "${character.currentLifespanYears} / ${character.maxLifespanYears} tuổi",
                            color = Color(0xFFF1F5F9),
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }

        // 2. Lưới 4 Micro-Blocks Căn Cơ Thân Phận (2x2 Grid)
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color(0xFF131D31),
            border = BorderStroke(1.dp, Color(0xFF1E293B)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppText("Căn Cơ Thân Phận Túc Mệnh", fontWeight = FontWeight.Bold, color = Color(0xFFFFD700), fontSize = 12.sp)
                    AppText("Khóa Luân Hồi", color = Color(0xFF64748B), fontSize = 10.sp)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CompactIdentityTile(
                        modifier = Modifier.weight(1f),
                        icon = "🌌",
                        label = "Cõi Luân Hồi",
                        value = character.realmOfSamsara.displayName
                    )
                    CompactIdentityTile(
                        modifier = Modifier.weight(1f),
                        icon = "🧬",
                        label = "Chủng Tộc",
                        value = when (character.incarnationType) {
                            IncarnationType.HUMAN -> "Nhân Tộc"
                            IncarnationType.BEAST -> "Yêu Thú • ${character.monsterRaceName ?: "Dị Chủng"}"
                            IncarnationType.PLANT -> "Linh Thảo"
                            else -> character.incarnationType.name
                        }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CompactIdentityTile(
                        modifier = Modifier.weight(1f),
                        icon = "⭐",
                        label = "Khí Vận Tiên Thiên",
                        value = character.innateTalentName ?: "Phàm Nhân"
                    )
                    CompactIdentityTile(
                        modifier = Modifier.weight(1f),
                        icon = "📜",
                        label = "Xuất Thân",
                        value = character.origin.title
                    )
                }
            }
        }

        // 3. Thanh 3 Nút Thao Tác Ngang (1 Hàng Duy Nhất, Màu Tường Minh)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onOpenCharmAppraisal,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, Color(0xFFFFD700).copy(alpha = 0.6f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFFD700)),
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
            ) {
                AppText("🌟 Khí Chất", fontWeight = FontWeight.Bold, color = Color(0xFFFFD700), fontSize = 11.sp)
            }

            OutlinedButton(
                onClick = onOpenRenameDaoTitle,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.6f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF38BDF8)),
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
            ) {
                AppText("🏷️ Đạo Hiệu", fontWeight = FontWeight.Bold, color = Color(0xFF38BDF8), fontSize = 11.sp)
            }

            OutlinedButton(
                onClick = onOpenFortuitousLog,
                modifier = Modifier.weight(1.1f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, Color(0xFFA855F7).copy(alpha = 0.6f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFA855F7)),
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
            ) {
                AppText("📜 Luân Hồi Ký", fontWeight = FontWeight.Bold, color = Color(0xFFA855F7), fontSize = 11.sp)
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun AttributesTab(
    character: CharacterUi,
    onOpenAllocatePoints: () -> Unit,
    onOpenRespecPoints: () -> Unit,
    onOpenAttributeDetail: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = 84.dp)
    ) {
        // 1. Thanh Thao Tác Nhanh: Điểm Tự Do + Tẩy Tủy + Đạo Cảnh + Chiến Lực
        item {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFF131D31),
                border = BorderStroke(1.dp, Color(0xFF1E293B)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (character.freeAttributePoints > 0) {
                            Button(
                                onClick = onOpenAllocatePoints,
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFFFD700),
                                    contentColor = Color(0xFF0F172A)
                                ),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier.height(32.dp)
                            ) {
                                Icon(imageVector = Icons.Default.Add, contentDescription = null, tint = Color(0xFF0F172A), modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(2.dp))
                                AppText("+${character.freeAttributePoints} Điểm", fontWeight = FontWeight.Bold, color = Color(0xFF0F172A), fontSize = 11.sp)
                            }
                        } else {
                            OutlinedButton(
                                onClick = onOpenAllocatePoints,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, Color(0xFFFFD700).copy(alpha = 0.6f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFFD700)),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier.height(32.dp)
                            ) {
                                AppText("➕ Phân Phối", fontWeight = FontWeight.Bold, color = Color(0xFFFFD700), fontSize = 11.sp)
                            }
                        }

                        OutlinedButton(
                            onClick = onOpenRespecPoints,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.6f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF38BDF8)),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Icon(imageVector = Icons.Default.RestartAlt, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(2.dp))
                            AppText("Tẩy Tủy", fontWeight = FontWeight.Bold, color = Color(0xFF38BDF8), fontSize = 11.sp)
                        }

                        OutlinedButton(
                            onClick = onOpenAttributeDetail,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, Color(0xFFA855F7).copy(alpha = 0.6f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFA855F7)),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Icon(imageVector = Icons.Default.MenuBook, contentDescription = null, tint = Color(0xFFA855F7), modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(2.dp))
                            AppText("Đạo Cảnh", fontWeight = FontWeight.Bold, color = Color(0xFFA855F7), fontSize = 11.sp)
                        }
                    }

                    // Chiến lực tag
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xFF1E293B)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(imageVector = Icons.Default.FlashOn, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(13.dp))
                            AppText("${character.combatPower}", fontWeight = FontWeight.Bold, color = Color(0xFF38BDF8), fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        // 2. Sinh Tồn & 4 Chỉ Số Thực Chiến HUD (Compact Combat HUD)
        item {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFF131D31),
                border = BorderStroke(1.dp, Color(0xFF1E293B)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Row 1: 3 Mini Sinh Tồn Bars
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CompactMiniBar(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Default.Favorite,
                            label = "HP",
                            valueText = "${character.hp}/${character.maxHp}",
                            progress = (character.hp.toFloat() / character.maxHp.coerceAtLeast(1L)).coerceIn(0f, 1f),
                            color = Color(0xFFE11D48)
                        )
                        CompactMiniBar(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Default.FlashOn,
                            label = "MP",
                            valueText = "${character.currentSpiritQi.toInt()}/${character.maxSpiritQi.toInt()}",
                            progress = (character.currentSpiritQi / character.maxSpiritQi.coerceAtLeast(1f)).coerceIn(0f, 1f),
                            color = Color(0xFF38BDF8)
                        )
                        CompactMiniBar(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Default.Psychology,
                            label = "Niệm",
                            valueText = "${character.consciousness}/${character.maxConsciousness}",
                            progress = (character.consciousness.toFloat() / character.maxConsciousness.coerceAtLeast(1)).coerceIn(0f, 1f),
                            color = Color(0xFFA855F7)
                        )
                    }

                    // Row 2: 4 Ô Chỉ Số Thực Chiến
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MiniStatTag("⚔️ Công", "${character.attack}", Color(0xFFEF4444), Modifier.weight(1f))
                        MiniStatTag("🛡️ Thủ", "${character.defense}", Color(0xFF10B981), Modifier.weight(1f))
                        MiniStatTag("💥 Bạo", "${character.critRate}%", Color(0xFFFFD700), Modifier.weight(1f))
                        MiniStatTag("🔰 Kháng", "${character.critResist}%", Color(0xFF94A3B8), Modifier.weight(1f))
                    }
                }
            }
        }

        // 3. Nội Tại Căn Cốt & Đạo Vận (4 Micro-Blocks)
        item {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFF131D31),
                border = BorderStroke(1.dp, Color(0xFF1E293B)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(8.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CompactStatTile(
                        modifier = Modifier.weight(1f),
                        icon = "🦴",
                        label = "Căn Cốt",
                        value = "${character.rootBone}",
                        subText = "Gốc:${character.baseRootBone}",
                        color = Color(0xFFA855F7)
                    )
                    CompactStatTile(
                        modifier = Modifier.weight(1f),
                        icon = "🧠",
                        label = "Ngộ Tính",
                        value = "${character.comprehension}",
                        subText = "⭐+${character.encounterComprehensionBonus}",
                        color = Color(0xFFFFD700)
                    )
                    CompactStatTile(
                        modifier = Modifier.weight(1f),
                        icon = "🍀",
                        label = "Khí Vận",
                        value = "${character.fortune}",
                        subText = "Duyên:+${character.encounterFortuneBonus}",
                        color = Color(0xFF10B981)
                    )
                    CompactStatTile(
                        modifier = Modifier.weight(1f),
                        icon = "☯️",
                        label = "Đạo Tâm",
                        value = "${character.daoHeart}",
                        subText = "Ma:${character.innerDemon.toInt()}%",
                        color = Color(0xFF38BDF8)
                    )
                }
            }
        }

        // 4. Ma Trận Tư Chất (Võ Học & Ngũ Hành Linh Căn - 6 Icon Trên 1 Hàng)
        item {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFF131D31),
                border = BorderStroke(1.dp, Color(0xFF1E293B)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Header Võ Học
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppText("Lục Đại Võ Học", fontWeight = FontWeight.Bold, color = Color(0xFFFFD700), fontSize = 11.sp)
                        AppText("Tư Chất Bát Hoang", color = Color(0xFF64748B), fontSize = 9.sp)
                    }
                    // 6 Icons Võ Học
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        CompactElementBadge(name = "Kiếm", icon = "🗡️", color = Color(0xFF38BDF8), grade = "${character.swordAptitude}")
                        CompactElementBadge(name = "Đao", icon = "🔪", color = Color(0xFFEF4444), grade = "${character.bladeAptitude}")
                        CompactElementBadge(name = "Thương", icon = "🔱", color = Color(0xFFFFD700), grade = "${character.spearAptitude}")
                        CompactElementBadge(name = "Quyền", icon = "👊", color = Color(0xFFF59E0B), grade = "${character.fistAptitude}")
                        CompactElementBadge(name = "Chưởng", icon = "✋", color = Color(0xFF10B981), grade = "${character.palmAptitude}")
                        CompactElementBadge(name = "Chỉ", icon = "👉", color = Color(0xFFA855F7), grade = "${character.fingerAptitude}")
                    }

                    HorizontalDivider(color = Color(0xFF1E293B), thickness = 0.5.dp)

                    // Header Linh Căn
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppText("Ngũ Hành & Phong Lôi Linh Căn", fontWeight = FontWeight.Bold, color = Color(0xFFFAF0CA), fontSize = 11.sp)
                        AppText("Linh Khí Thiên Địa", color = Color(0xFF64748B), fontSize = 9.sp)
                    }
                    // 6 Icons Linh Căn
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        CompactElementBadge(name = "Mộc", icon = "🪵", color = Color(0xFF4ADE80), grade = "${character.woodRoot}")
                        CompactElementBadge(name = "Thủy", icon = "💧", color = Color(0xFF38BDF8), grade = "${character.waterRoot}")
                        CompactElementBadge(name = "Hỏa", icon = "🔥", color = Color(0xFFEF4444), grade = "${character.fireRoot}")
                        CompactElementBadge(name = "Thổ", icon = "⛰️", color = Color(0xFFF59E0B), grade = "${character.earthRoot}")
                        CompactElementBadge(name = "Lôi", icon = "⚡", color = Color(0xFFA855F7), grade = "${character.thunderRoot}")
                        CompactElementBadge(name = "Phong", icon = "🌪️", color = Color(0xFF38BDF8), grade = "${character.windRoot}")
                    }
                }
            }
        }

        // 5. Bát Hoang Kỹ Nghệ (6 Icon Compact)
        item {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFF131D31),
                border = BorderStroke(1.dp, Color(0xFF1E293B)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppText("Bát Hoang Kỹ Nghệ", fontWeight = FontWeight.Bold, color = Color(0xFFFAF0CA), fontSize = 11.sp)
                        AppText("Tu Chân Nghề Nghiệp", color = Color(0xFF64748B), fontSize = 9.sp)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        CompactElementBadge(name = "Đan", icon = "🧪", color = Color(0xFF38BDF8), grade = "${character.alchemySkill}")
                        CompactElementBadge(name = "Khí", icon = "⚒️", color = Color(0xFFFFD700), grade = "${character.forgingSkill}")
                        CompactElementBadge(name = "Thủy", icon = "🧭", color = Color(0xFF10B981), grade = "${character.fengshuiSkill}")
                        CompactElementBadge(name = "Phù", icon = "📜", color = Color(0xFFA855F7), grade = "${character.talismanSkill}")
                        CompactElementBadge(name = "Dược", icon = "🌿", color = Color(0xFF4ADE80), grade = "${character.herbalismSkill}")
                        CompactElementBadge(name = "Khoáng", icon = "⛏️", color = Color(0xFFF59E0B), grade = "${character.miningSkill}")
                    }
                }
            }
        }

        // 6. Công Pháp Đã Lĩnh Ngộ (Compact Chips)
        item {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFF131D31),
                border = BorderStroke(1.dp, Color(0xFF1E293B)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppText("Công Pháp Tu Luyện (Mở Khóa Thuộc Tính)", fontWeight = FontWeight.Bold, color = Color(0xFFFFD700), fontSize = 11.sp)
                        AppText("${character.kungfuList.size} Môn", color = Color(0xFF64748B), fontSize = 9.sp)
                    }

                    character.kungfuList.forEach { kungfu ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFF162238),
                            border = BorderStroke(0.5.dp, Color(0xFF2E3F5E)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                                    .fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    AppText(kungfu.name, fontWeight = FontWeight.Bold, color = Color(0xFFF8FAFC), fontSize = 11.sp)
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = Color(kungfu.grade.colorHex).copy(alpha = 0.2f),
                                        border = BorderStroke(0.5.dp, Color(kungfu.grade.colorHex).copy(alpha = 0.5f))
                                    ) {
                                        AppText(
                                            text = kungfu.typeName,
                                            color = Color(kungfu.grade.colorHex),
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                        )
                                    }
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    kungfu.supportedAttributes.forEach { attr ->
                                        Surface(
                                            shape = RoundedCornerShape(3.dp),
                                            color = Color(0xFF10B981).copy(alpha = 0.15f)
                                        ) {
                                            AppText(
                                                text = attr.displayName.take(4),
                                                color = Color(0xFF10B981),
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactIdentityTile(
    modifier: Modifier = Modifier,
    icon: String,
    label: String,
    value: String,
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = Color(0xFF162238),
        border = BorderStroke(0.5.dp, Color(0xFF2E3F5E)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AppText(icon, fontSize = 14.sp)
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                AppText(label, color = Color(0xFF94A3B8), fontSize = 9.sp)
                AppText(value, fontWeight = FontWeight.Bold, color = Color.White, fontSize = 11.sp, maxLines = 1)
            }
        }
    }
}

@Composable
private fun CompactMiniBar(
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    valueText: String,
    progress: Float,
    color: Color,
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = Color(0xFF162238),
        border = BorderStroke(0.5.dp, color.copy(alpha = 0.4f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(11.dp))
                    AppText(text = label, color = Color(0xFFCBD5E1), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
                AppText(text = valueText, fontWeight = FontWeight.Bold, color = color, fontSize = 9.sp)
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.5.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = color,
                trackColor = Color(0xFF1E293B)
            )
        }
    }
}

@Composable
private fun CompactStatTile(
    modifier: Modifier = Modifier,
    icon: String,
    label: String,
    value: String,
    subText: String,
    color: Color,
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = Color(0xFF162238),
        border = BorderStroke(0.5.dp, color.copy(alpha = 0.3f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                AppText(icon, fontSize = 11.sp)
                AppText(label, color = Color(0xFF94A3B8), fontSize = 9.sp)
            }
            AppText(value, fontWeight = FontWeight.Bold, color = color, fontSize = 11.sp)
            AppText(subText, color = Color(0xFF64748B), fontSize = 8.sp)
        }
    }
}

@Composable
private fun CompactElementBadge(
    name: String,
    icon: String,
    color: Color,
    grade: String,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = 0.15f))
                .border(1.dp, color.copy(alpha = 0.7f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            AppText(name, fontWeight = FontWeight.Bold, color = color, fontSize = 10.sp)
        }
        AppText(grade, fontWeight = FontWeight.Bold, color = Color(0xFFF1F5F9), fontSize = 9.sp)
    }
}

@Composable
private fun MiniStatTag(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = Color(0xFF162238),
        border = BorderStroke(0.5.dp, color.copy(alpha = 0.4f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 3.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AppText(text = label, color = Color(0xFF94A3B8), fontSize = 9.sp)
            AppText(text = value, fontWeight = FontWeight.Bold, color = color, fontSize = 10.sp)
        }
    }
}

@Composable
private fun InventoryTab(
    character: CharacterUi,
    inventoryItems: ImmutableList<InventoryItemUi>,
    equippedStorageArtifact: StorageArtifactUi?,
    baseInventoryCapacity: Int,
    totalInventoryCapacity: Int,
    onItemClick: (InventoryItemUi) -> Unit,
    onManageStorageArtifact: () -> Unit,
    onRemoveStorageArtifact: () -> Unit,
    onSortInventory: () -> Unit,
    onMoveItem: (fromSlot: Int, toSlot: Int) -> Unit,
) {
    val artifactGradeColor = equippedStorageArtifact?.let { Color(it.grade.colorHex) } ?: Color(0xFF94A3B8)
    var draggedSlotIndex by remember { mutableStateOf<Int?>(null) }
    var dragPointerWindowPosition by remember { mutableStateOf(Offset.Zero) }
    var currentHoverSlotIndex by remember { mutableStateOf<Int?>(null) }
    val slotBoundsInWindow = remember { mutableStateMapOf<Int, Rect>() }
    var containerBoundsInWindow by remember { mutableStateOf<Rect?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { coordinates ->
                containerBoundsInWindow = coordinates.boundsInWindow()
            }
    ) {

    LazyVerticalGrid(
        columns = GridCells.Fixed(5),
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = 84.dp)
    ) {
        // Header Card (Span full 5 columns)
        item(span = { GridItemSpan(5) }) {
            NormalCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 14.dp
            ) {
                Row(
                    modifier = Modifier
                        .background(Color(0xFF131D31))
                        .padding(12.dp)
                        .fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF1E293B))
                                .border(1.5.dp, artifactGradeColor, RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Inventory2,
                                contentDescription = null,
                                tint = artifactGradeColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            AppText(
                                text = equippedStorageArtifact?.name ?: "Túi Vải Thô (Phàm Phẩm)",
                                style = LegadoTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            AppText(
                                text = equippedStorageArtifact?.let { "${it.grade.displayName} • +${it.capacityBonus} Ô chứa" }
                                    ?: "Sức chứa cơ bản: 5 Ô",
                                style = LegadoTheme.typography.bodySmall,
                                color = artifactGradeColor,
                                fontSize = 11.sp
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFF1E293B),
                            border = BorderStroke(0.5.dp, Color(0xFF334155))
                        ) {
                            AppText(
                                text = "${inventoryItems.size} / $totalInventoryCapacity Ô",
                                style = LegadoTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (inventoryItems.size >= totalInventoryCapacity) Color(0xFFEF4444) else Color(0xFFFFD700),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                fontSize = 11.sp
                            )
                        }

                        if (equippedStorageArtifact != null) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFF7F1D1D).copy(alpha = 0.3f),
                                border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.6f)),
                                modifier = Modifier.clickable { onRemoveStorageArtifact() }
                            ) {
                                AppText(
                                    text = "Tháo",
                                    color = Color(0xFFFCA5A5),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Section Title: "Vật Phẩm Trong Túi" + Nút "Sắp Xếp" (Span full 5 columns)
        item(span = { GridItemSpan(5) }) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    AppText(
                        text = "Vật Phẩm Trong Túi",
                        style = LegadoTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFAF0CA)
                    )
                    AppText(
                        text = "Nhấp: Dùng/Ném • Giữ: Kéo thả đổi ô",
                        style = LegadoTheme.typography.labelSmall,
                        color = Color(0xFF64748B),
                        fontSize = 10.sp
                    )
                }

                // Nút Sắp Xếp Cổ Phong Hoàng Kim
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFF1E293B),
                    border = BorderStroke(1.dp, Color(0xFFFFD700).copy(alpha = 0.6f)),
                    modifier = Modifier.clickable { onSortInventory() }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Sort,
                            contentDescription = "Sắp Xếp",
                            tint = Color(0xFFFFD700),
                            modifier = Modifier.size(13.dp)
                        )
                        AppText(
                            text = "Sắp Xếp",
                            color = Color(0xFFFFD700),
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        // Grid cells: 1:1 square ratio, exactly totalInventoryCapacity items
        items(totalInventoryCapacity) { index ->
            val item = inventoryItems.firstOrNull { it.slotIndex == index }
            val isBeingDragged = (draggedSlotIndex == index)
            val isHovered = (currentHoverSlotIndex == index && draggedSlotIndex != null && draggedSlotIndex != index)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .onGloballyPositioned { coordinates ->
                        slotBoundsInWindow[index] = coordinates.boundsInWindow()
                    }
            ) {
                if (item != null) {
                    val itemGradeColor = Color(item.grade.colorHex)
                    val iconModel = if (item.iconAsset.startsWith("file:///android_asset/")) item.iconAsset else "file:///android_asset/${item.iconAsset}"

                    val borderStroke = when {
                        isHovered -> BorderStroke(2.dp, Color(0xFFFFD700))
                        isBeingDragged -> BorderStroke(1.dp, itemGradeColor.copy(alpha = 0.3f))
                        else -> BorderStroke(1.5.dp, itemGradeColor.copy(alpha = 0.75f))
                    }

                    val bgColor = when {
                        isHovered -> Color(0xFF2A3A55)
                        isBeingDragged -> Color(0xFF10192A)
                        else -> Color(0xFF162238)
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(8.dp))
                            .background(bgColor)
                            .border(borderStroke, RoundedCornerShape(8.dp))
                            .graphicsLayer {
                                alpha = if (isBeingDragged) 0.35f else 1f
                            }
                            .pointerInput(item.id, index) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = { offset ->
                                        draggedSlotIndex = index
                                        dragPointerWindowPosition = (slotBoundsInWindow[index]?.topLeft ?: Offset.Zero) + offset
                                        currentHoverSlotIndex = null
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        dragPointerWindowPosition += dragAmount
                                        currentHoverSlotIndex = slotBoundsInWindow.entries.firstOrNull {
                                            it.value.contains(dragPointerWindowPosition)
                                        }?.key
                                    },
                                    onDragEnd = {
                                        val target = currentHoverSlotIndex
                                        if (target != null && target != index && target in 0 until totalInventoryCapacity) {
                                            onMoveItem(index, target)
                                        }
                                        draggedSlotIndex = null
                                        currentHoverSlotIndex = null
                                        dragPointerWindowPosition = Offset.Zero
                                    },
                                    onDragCancel = {
                                        draggedSlotIndex = null
                                        currentHoverSlotIndex = null
                                        dragPointerWindowPosition = Offset.Zero
                                    }
                                )
                            }
                            .clickable {
                                if (draggedSlotIndex == null) {
                                    onItemClick(item)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        // Center Icon
                        AsyncImage(
                            model = iconModel,
                            contentDescription = item.name,
                            modifier = Modifier
                                .fillMaxSize(0.68f)
                                .clip(RoundedCornerShape(4.dp)),
                            contentScale = ContentScale.Fit
                        )

                        // Quantity badge in Bottom-Right corner
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .clip(RoundedCornerShape(topStart = 6.dp))
                                .background(Color(0xFF0F172A).copy(alpha = 0.88f))
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        ) {
                            AppText(
                                text = "${item.quantity}",
                                color = Color(0xFFFFD700),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else {
                    // Empty slot placeholder
                    val emptyBorder = if (isHovered) {
                        BorderStroke(2.dp, Color(0xFFFFD700))
                    } else {
                        BorderStroke(1.dp, Color(0xFF1E293B))
                    }

                    val emptyBg = if (isHovered) Color(0xFF1E2E48) else Color(0xFF0F172A).copy(alpha = 0.35f)

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(8.dp))
                            .background(emptyBg)
                            .border(emptyBorder, RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(if (isHovered) Color(0xFFFFD700) else Color(0xFF334155), CircleShape)
                        )
                    }
                }
            }
        }

        // Bottom Advice Hint (Span full 5 columns)
        item(span = { GridItemSpan(5) }) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color(0xFF131D31),
                border = BorderStroke(0.5.dp, Color(0xFF334155)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            ) {
                AppText(
                    text = "💡 Túi đồ mặc định 5 ô. Ghé Tiên Phố Phường Thị tại các thành trấn để mua Trang Bị Trữ Vật mở rộng thêm ô chứa. Trang bị tự động ẩn và không chiếm ô.",
                    style = LegadoTheme.typography.bodySmall,
                    color = Color(0xFF94A3B8),
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }
    }

    // Floating Dragging Overlay Card
    val currentDraggedSlot = draggedSlotIndex
    val containerBounds = containerBoundsInWindow
    if (currentDraggedSlot != null && containerBounds != null) {
        val draggingItem = inventoryItems.firstOrNull { it.slotIndex == currentDraggedSlot }
        val slotBounds = slotBoundsInWindow[currentDraggedSlot]
        if (draggingItem != null && slotBounds != null) {
            val density = LocalDensity.current
            val slotWidth = slotBounds.width
            val slotHeight = slotBounds.height
            val relX = dragPointerWindowPosition.x - containerBounds.left - (slotWidth / 2f)
            val relY = dragPointerWindowPosition.y - containerBounds.top - (slotHeight / 2f)
            val iconModel = if (draggingItem.iconAsset.startsWith("file:///android_asset/")) draggingItem.iconAsset else "file:///android_asset/${draggingItem.iconAsset}"

            Box(
                modifier = Modifier
                    .offset { IntOffset(relX.roundToInt(), relY.roundToInt()) }
                    .size(with(density) { slotWidth.toDp() }, with(density) { slotHeight.toDp() })
                    .zIndex(10f)
                    .graphicsLayer {
                        scaleX = 1.12f
                        scaleY = 1.12f
                        shadowElevation = 16f
                    }
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF1E293B))
                    .border(2.dp, Color(0xFFFFD700), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = iconModel,
                    contentDescription = draggingItem.name,
                    modifier = Modifier
                        .fillMaxSize(0.68f)
                        .clip(RoundedCornerShape(4.dp)),
                    contentScale = ContentScale.Fit
                )

                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .clip(RoundedCornerShape(topStart = 6.dp))
                        .background(Color(0xFF0F172A).copy(alpha = 0.92f))
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                ) {
                    AppText(
                        text = "${draggingItem.quantity}",
                        color = Color(0xFFFFD700),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
    }
}

@Composable
private fun ProfileRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppText(text = label, style = LegadoTheme.typography.bodySmall, color = Color(0xFF94A3B8))
        AppText(text = value, style = LegadoTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = Color(0xFFF1F5F9))
    }
}

@Composable
private fun StatBar(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    valueText: String,
    progress: Float,
    color: Color,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
                AppText(text = label, style = LegadoTheme.typography.labelSmall, color = Color(0xFFCBD5E1))
            }
            AppText(text = valueText, style = LegadoTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = color)
        }
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = color,
            trackColor = Color(0xFF1E293B)
        )
    }
}

@Composable
private fun ElementTag(name: String, color: Color, grade: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = 0.2f))
                .border(1.5.dp, color, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            AppText(name, fontWeight = FontWeight.Bold, color = color, fontSize = 12.sp)
        }
        AppText(grade, style = LegadoTheme.typography.labelSmall, color = Color(0xFF94A3B8), fontSize = 10.sp)
    }
}
