package io.legado.app.ui.game.sheet

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.legado.app.domain.game.core.model.PowerTier
import io.legado.app.domain.game.east.engine.AsymmetricBreakthroughEngine
import io.legado.app.domain.game.east.engine.KungfuCompatibilityEngine
import io.legado.app.domain.game.east.model.EastBranch
import io.legado.app.ui.game.CharacterUi
import io.legado.app.ui.game.CultivatedKungfuUi
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.card.NormalCard
import io.legado.app.ui.widget.components.text.AppText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CultivationPanelSheet(
    character: CharacterUi,
    initialTab: Int = 0,
    onAttemptBreakthrough: () -> Unit,
    onMeditateOneMonth: () -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedTab by remember { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    val tabTitles = remember { listOf("Tu Luyện", "Đột Phá", "Công Pháp Kỹ Năng") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color(0xFF0F172A),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            // Header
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
                        imageVector = Icons.Default.SelfImprovement,
                        contentDescription = null,
                        tint = Color(0xFFFFD700),
                        modifier = Modifier.size(24.dp)
                    )
                    Column {
                        AppText(
                            text = "Động Phủ Tu Luyện",
                            style = LegadoTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFAF0CA)
                        )
                        AppText(
                            text = character.branch.displayName,
                            style = LegadoTheme.typography.bodySmall,
                            color = Color(0xFF94A3B8),
                            fontSize = 11.sp
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF1E293B)
                ) {
                    AppText(
                        text = character.realm.realmName,
                        style = LegadoTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFFD700),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Navigation Tabs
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

            when (selectedTab) {
                0 -> MeditateTab(character = character, onMeditate = onMeditateOneMonth)
                1 -> BreakthroughTab(character = character, onBreakthrough = onAttemptBreakthrough)
                2 -> SkillsTab(character = character)
            }
        }
    }
}

@Composable
private fun MeditateTab(character: CharacterUi, onMeditate: () -> Unit) {
    val canonical = character.branch.canonical()
    val resourceName = canonical.coreResourceName
    val resourceAmount = when (canonical) {
        EastBranch.IMMORTAL_QI -> character.currentSpiritQi.toLong()
        EastBranch.BUDDHIST_MERIT -> character.meritPoints
        EastBranch.DIVINE_FAITH -> character.faithPoints
        EastBranch.PRIMAL_BODY -> character.vitalBloodQi
        EastBranch.DEMONIC_BLOOD -> character.slaughterQi
        EastBranch.CONFUCIAN_RIGHTEOUS -> character.righteousQi
        else -> character.currentStamina.toLong()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            NormalCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 14.dp
            ) {
                Column(
                    modifier = Modifier
                        .background(Color(0xFF131D31))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AppText("Tài Nguyên Tu Luyện Cốt Lõi", style = LegadoTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color(0xFFFFD700))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        AppText(resourceName, style = LegadoTheme.typography.bodyMedium, color = Color(0xFF94A3B8))
                        AppText("$resourceAmount Điểm", style = LegadoTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = Color(0xFF38BDF8))
                    }

                    AppText(
                        text = "• Nguồn gốc sức mạnh: ${character.branch.powerSource}",
                        style = LegadoTheme.typography.bodySmall,
                        color = Color(0xFFCBD5E1)
                    )
                    AppText(
                        text = "• Hiệu ứng đặc thù: ${character.branch.primaryCombatBonus}",
                        style = LegadoTheme.typography.bodySmall,
                        color = Color(0xFF4ADE80)
                    )
                }
            }
        }

        item {
            NormalCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 14.dp
            ) {
                Column(
                    modifier = Modifier
                        .background(Color(0xFF131D31))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppText("Tâm Cảnh & Trạng Thái", style = LegadoTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color(0xFFFAF0CA))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        AppText("Đạo Tâm: ${character.daoHeart}/100", style = LegadoTheme.typography.bodySmall, color = Color(0xFF10B981))
                        AppText("Tâm Ma: ${character.innerDemon.toInt()}/100", style = LegadoTheme.typography.bodySmall, color = if (character.innerDemon >= 30) Color(0xFFEF4444) else Color(0xFF94A3B8))
                    }
                    AppText(
                        text = "Đả tọa có thể ngẫu nhiên kích hoạt ĐỐN NGỘ bí kíp hoặc thần thông mới theo Ngộ tính (${character.comprehension}).",
                        style = LegadoTheme.typography.bodySmall,
                        color = Color(0xFFF59E0B)
                    )
                }
            }
        }

        item {
            Button(
                onClick = onMeditate,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981), contentColor = Color.White)
            ) {
                Icon(imageVector = Icons.Default.SelfImprovement, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                AppText("Tĩnh Tọa Đả Tọa (1 Tháng • Tìm Kiếm Đốn Ngộ)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
        }
    }
}

@Composable
private fun BreakthroughTab(character: CharacterUi, onBreakthrough: () -> Unit) {
    val eval = remember(character) { AsymmetricBreakthroughEngine.evaluateBreakthrough(character) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            NormalCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 14.dp
            ) {
                Column(
                    modifier = Modifier
                        .background(Color(0xFF131D31))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppText("Cảnh Giới Mục Tiêu: ${eval.nextRealm?.realmName ?: "Đã Đạt Đạo Tổ"}", style = LegadoTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color(0xFFFFD700))
                    AppText(
                        text = eval.tribulationDescription,
                        style = LegadoTheme.typography.bodyMedium,
                        color = Color(0xFFCBD5E1)
                    )

                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        AppText("Tài Nguyên: ${eval.resourceName}", style = LegadoTheme.typography.bodySmall, color = Color(0xFF94A3B8))
                        AppText("${eval.currentResourceAmount} / ${eval.requiredResourceAmount}", style = LegadoTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = if (eval.canAttempt) Color(0xFF4ADE80) else Color(0xFFEF4444))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        AppText("Tỷ Lệ Đột Phá Dự Kiến", style = LegadoTheme.typography.bodySmall, color = Color(0xFF94A3B8))
                        AppText("${eval.baseSuccessRatePercent}%", style = LegadoTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = if (eval.baseSuccessRatePercent >= 60) Color(0xFF4ADE80) else Color(0xFFF59E0B))
                    }
                }
            }
        }

        item {
            NormalCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 14.dp
            ) {
                Column(
                    modifier = Modifier
                        .background(Color(0xFF1E1428))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Warning, contentDescription = null, tint = Color(0xFFEF4444), modifier = Modifier.size(16.dp))
                        AppText(eval.tribulationChallengeName, style = LegadoTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color(0xFFEF4444))
                    }
                    AppText(
                        text = eval.failureRiskDescription,
                        style = LegadoTheme.typography.bodySmall,
                        color = Color(0xFFCBD5E1)
                    )
                }
            }
        }

        item {
            Button(
                onClick = onBreakthrough,
                enabled = eval.canAttempt,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (eval.canAttempt) Color(0xFFEF4444) else Color.DarkGray,
                    contentColor = Color.White
                )
            ) {
                Icon(imageVector = Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                val btnText = if (eval.canAttempt) "Bắt Đầu Độ Kiếp Phá Cảnh" else "Tài Nguyên Chưa Đủ Để Độ Kiếp"
                AppText(btnText, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
        }
    }
}

@Composable
private fun SkillsTab(character: CharacterUi) {
    val isCrossDao = remember(character) { KungfuCompatibilityEngine.hasCrossDaoScripture(character) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (isCrossDao) {
            item {
                NormalCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 10.dp
                ) {
                    Column(
                        modifier = Modifier
                            .background(Color(0xFF3B185F))
                            .padding(10.dp)
                    ) {
                        AppText(
                            text = "✨ Đang Tu Luyện Đạo Điển Song Tu Xuyên Đạo Thống",
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFFD700),
                            fontSize = 12.sp
                        )
                        AppText(
                            text = "Miễn nhiễm phản phệ khi tu luyện các chi nhánh đặc thù hoặc dung hợp đa hệ thống.",
                            style = LegadoTheme.typography.bodySmall,
                            color = Color(0xFFE2E8F0),
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }

        item {
            AppText("Công Pháp & Kỹ Năng Đã Lĩnh Ngộ (${character.kungfuList.size})", style = LegadoTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color(0xFFFFD700))
        }

        if (character.kungfuList.isEmpty()) {
            item {
                NormalCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 12.dp
                ) {
                    Column(
                        modifier = Modifier
                            .background(Color(0xFF131D31))
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AppText(
                            text = "Chưa lĩnh ngộ công pháp nào.",
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF94A3B8)
                        )
                        Spacer(Modifier.height(4.dp))
                        AppText(
                            text = "Nhân vật xuất phát là Phàm nhân thuần túy. Hãy bái nhập Tông Môn (Tàng Kinh Các) hoặc đả tọa, du ngoạn tầm tiên để tìm kiếm ĐỐN NGỘ bí kíp!",
                            style = LegadoTheme.typography.bodySmall,
                            color = Color.Gray,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        } else {
            items(character.kungfuList) { kungfu ->
                NormalCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 12.dp
                ) {
                    Column(
                        modifier = Modifier
                            .background(Color(0xFF131D31))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AppText(kungfu.name, fontWeight = FontWeight.Bold, color = Color(0xFFF8FAFC), fontSize = 14.sp)
                            Surface(shape = RoundedCornerShape(6.dp), color = Color(kungfu.grade.colorHex).copy(alpha = 0.2f)) {
                                AppText(
                                    text = kungfu.grade.displayName,
                                    color = Color(kungfu.grade.colorHex),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        AppText(
                            text = "${kungfu.typeName} • ${kungfu.description}",
                            style = LegadoTheme.typography.bodySmall,
                            color = Color(0xFF94A3B8),
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }
}
