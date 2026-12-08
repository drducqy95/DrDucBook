package io.legado.app.ui.game

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Group
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.legado.app.domain.game.core.model.PowerTier
import io.legado.app.domain.game.east.model.EastBranch
import io.legado.app.ui.game.asset.rememberGameMapSprites
import io.legado.app.ui.game.avatar.AvatarDna
import io.legado.app.ui.game.avatar.AvatarRenderMode
import io.legado.app.ui.game.avatar.LayeredAvatarCanvas
import io.legado.app.ui.game.avatar.ProceduralAvatarGenerator
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.text.AppText
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Bản đồ Cấp 4 (Nội Viện Cứ Điểm / Khuôn Viên Tông Môn / Tiên Phố).
 *
 * TÍNH NĂNG ĐỘNG LỰC HỌC QUỶ CỐC BÁT HOANG (P112 / MASTER_P112_P120):
 * 1. Nền Trận Đồ Âm Dương Bát Quái cổ kính, ngọc thạch quay thuận nghịch nhịp nhàng.
 * 2. Token Nhân vật hiển thị bằng LayeredAvatarCanvas (HEAD_ONLY) lơ lửng ngự phong 450ms.
 * 3. Rải NPC trực tiếp trên sân nội viện bằng LayeredAvatarCanvas, click vào nhân vật bay tới mở tương tác.
 * 4. Tiếp xúc công trình mở 4 Dialog Tông Môn chuyên sâu (Dược Viên, Tàng Kinh Các, Tụ Linh Trận, Nhiệm Vụ Đường).
 */
@Composable
fun LocalFacilityCanvas(
    facilities: List<FacilityInstanceUi>,
    currentNodeName: String,
    character: CharacterUi,
    npcsAtNode: List<NpcUi>,
    onSelectFacility: (FacilityInstanceUi) -> Unit,
    onSelectNpc: (NpcUi) -> Unit,
    onExitToRegion: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val mapSprites = rememberGameMapSprites()
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current

    // Tọa độ người chơi trên sân nội viện (Chuẩn hóa [0f, 1f])
    val playerX = remember { Animatable(0.50f) }
    val playerY = remember { Animatable(0.82f) }
    var isMoving by remember { mutableStateOf(false) }

    // Diễn hoạt lơ lửng / ngự phong sin(t)
    val infiniteTransition = rememberInfiniteTransition(label = "daoist_floating")
    val floatPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "floatPhase"
    )

    // Hào quang cảnh giới của người chơi
    val realmAuraColor = when (character.realm.powerTier) {
        PowerTier.TIER_0_MORTAL -> Color(0xFF94A3B8)
        PowerTier.TIER_1_SUPERHUMAN_NOVICE -> Color(0xFF10B981)
        PowerTier.TIER_2_TRANSCENDENT_MASTER -> Color(0xFF38BDF8)
        PowerTier.TIER_3_GRANDMASTER -> Color(0xFFFFD700)
        PowerTier.TIER_4_DOMAIN_SOVEREIGN -> Color(0xFFA855F7)
        PowerTier.TIER_5_APEX_MORTAL -> Color(0xFFFF3D00)
        else -> Color(0xFFFF007F)
    }

    // Avatar DNA người chơi
    val playerDna: AvatarDna = remember(character.avatarDnaString, character.name) {
        if (character.avatarDnaString.isNotBlank()) {
            AvatarDna.deserialize(character.avatarDnaString)
        } else {
            val isMale = !character.avatarUrl.contains("female")
            ProceduralAvatarGenerator.generateDna(
                seed = character.name.hashCode().toLong(),
                isMale = isMale,
                age = 22,
                branch = character.branch,
                powerTier = character.realm.powerTier
            )
        }
    }

    // Avatar DNA cho từng NPC
    val npcDnaMap: Map<String, AvatarDna> = remember(npcsAtNode) {
        npcsAtNode.associate { npc ->
            val isMale = !npc.name.contains("Nữ") && !npc.avatarUrl.contains("female")
            npc.id to ProceduralAvatarGenerator.generateDna(
                seed = npc.id.hashCode().toLong(),
                isMale = isMale,
                age = npc.age,
                branch = EastBranch.IMMORTAL_QI,
                powerTier = npc.tier
            )
        }
    }

    // Rải tọa độ các NPC trên sân nội viện (tối đa 5 NPC xuất hiện thực địa trên sân)
    val fieldNpcs = remember(npcsAtNode) {
        val selected = npcsAtNode.take(5)
        selected.mapIndexed { idx, npc ->
            val rand = kotlin.random.Random(npc.id.hashCode())
            val baseAngle = (idx * (2 * PI / maxOf(1, selected.size))).toFloat()
            val angle = baseAngle + (rand.nextFloat() - 0.5f) * 0.35f
            val radius = 0.28f + (rand.nextFloat() * 0.08f)
            val nx = (0.50f + radius * cos(angle)).coerceIn(0.18f, 0.82f)
            val ny = (0.50f + radius * sin(angle) * 0.65f).coerceIn(0.25f, 0.72f)
            Triple(npc, nx, ny)
        }
    }

    val textOutlinePaint = remember {
        Paint().apply {
            color = android.graphics.Color.BLACK
            textSize = 28f
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            style = Paint.Style.STROKE
            strokeWidth = 6f
            strokeJoin = Paint.Join.ROUND
            typeface = Typeface.DEFAULT_BOLD
        }
    }
    val textFillPaint = remember {
        Paint().apply {
            color = android.graphics.Color.rgb(255, 215, 0)
            textSize = 28f
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            style = Paint.Style.FILL
            typeface = Typeface.DEFAULT_BOLD
        }
    }

    val charNamePaint = remember {
        Paint().apply {
            color = android.graphics.Color.WHITE
            textSize = 24f
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            style = Paint.Style.FILL
            typeface = Typeface.DEFAULT_BOLD
        }
    }

    val npcNamePaint = remember {
        Paint().apply {
            color = android.graphics.Color.rgb(224, 231, 255)
            textSize = 22f
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            style = Paint.Style.FILL
            typeface = Typeface.DEFAULT_BOLD
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0F172A))
    ) {
        val wPx = with(density) { maxWidth.toPx() }
        val hPx = with(density) { maxHeight.toPx() }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(facilities, fieldNpcs) {
                    detectTapGestures { tapOffset ->
                        val hitRadiusFac = 52.dp.toPx()
                        val hitRadiusNpc = 40.dp.toPx()

                        // 1. Kiểm tra nếu chạm vào một công trình
                        var hitFacility: FacilityInstanceUi? = null
                        for (fac in facilities) {
                            val fx = fac.x * wPx
                            val fy = fac.y * hPx
                            val dist = sqrt((tapOffset.x - fx) * (tapOffset.x - fx) + (tapOffset.y - fy) * (tapOffset.y - fy))
                            if (dist <= hitRadiusFac) {
                                hitFacility = fac
                                break
                            }
                        }

                        // 2. Kiểm tra nếu chạm vào NPC thực địa trên sân
                        var hitNpc: NpcUi? = null
                        var targetNpcX = 0f
                        var targetNpcY = 0f
                        if (hitFacility == null) {
                            for ((npc, nx, ny) in fieldNpcs) {
                                val npx = nx * wPx
                                val npy = ny * hPx
                                val dist = sqrt((tapOffset.x - npx) * (tapOffset.x - npx) + (tapOffset.y - npy) * (tapOffset.y - npy))
                                if (dist <= hitRadiusNpc) {
                                    hitNpc = npc
                                    targetNpcX = nx
                                    targetNpcY = ny
                                    break
                                }
                            }
                        }

                        if (hitFacility != null) {
                            val targetX = hitFacility.x
                            val targetY = (hitFacility.y + 0.08f).coerceAtMost(0.85f)
                            isMoving = true
                            coroutineScope.launch {
                                launch { playerX.animateTo(targetX, tween(450, easing = FastOutSlowInEasing)) }
                                playerY.animateTo(targetY, tween(450, easing = FastOutSlowInEasing))
                                isMoving = false
                                onSelectFacility(hitFacility)
                            }
                        } else if (hitNpc != null) {
                            val targetY = (targetNpcY + 0.06f).coerceAtMost(0.85f)
                            isMoving = true
                            coroutineScope.launch {
                                launch { playerX.animateTo(targetNpcX, tween(450, easing = FastOutSlowInEasing)) }
                                playerY.animateTo(targetY, tween(450, easing = FastOutSlowInEasing))
                                isMoving = false
                                onSelectNpc(hitNpc)
                            }
                        } else {
                            // Chạm vào sân nội viện -> Ngự phong di chuyển tới điểm đó
                            val targetX = (tapOffset.x / wPx).coerceIn(0.12f, 0.88f)
                            val targetY = (tapOffset.y / hPx).coerceIn(0.18f, 0.85f)
                            isMoving = true
                            coroutineScope.launch {
                                launch { playerX.animateTo(targetX, tween(450, easing = FastOutSlowInEasing)) }
                                playerY.animateTo(targetY, tween(450, easing = FastOutSlowInEasing))
                                isMoving = false
                            }
                        }
                    }
                }
        ) {
            val w = size.width
            val h = size.height

            // Nền giấy xuyến chỉ cổ phong
            if (mapSprites.bgParchment != null) {
                drawImage(
                    image = mapSprites.bgParchment,
                    dstOffset = IntOffset.Zero,
                    dstSize = IntSize(w.toInt(), h.toInt()),
                    alpha = 0.45f
                )
            }

            // ==========================================
            // TRẬN ĐỒ ÂM DƯƠNG BÁT QUÁI NỘI VIỆN TIÊN MÔN
            // ==========================================
            val cx = w / 2f
            val cy = h / 2f
            val taijiRadius = 72.dp.toPx()

            // Vòng Bát Quái ngoại vi
            drawCircle(
                color = Color(0xFF0D9488).copy(alpha = 0.25f),
                radius = taijiRadius * 1.25f,
                center = Offset(cx, cy),
                style = Stroke(width = 2.dp.toPx())
            )
            drawCircle(
                color = Color(0xFF38BDF8).copy(alpha = 0.15f),
                radius = taijiRadius,
                center = Offset(cx, cy)
            )

            // Vệt xoay Thái Cực ngọc thạch nhẹ nhàng
            val spinAngle = floatPhase * 360f
            val rad = Math.toRadians(spinAngle.toDouble()).toFloat()
            val dotOffset = taijiRadius * 0.45f
            val dot1X = cx + cos(rad) * dotOffset
            val dot1Y = cy + sin(rad) * dotOffset
            val dot2X = cx - cos(rad) * dotOffset
            val dot2Y = cy - sin(rad) * dotOffset

            drawCircle(color = Color(0xFF10B981).copy(alpha = 0.6f), radius = 6.dp.toPx(), center = Offset(dot1X, dot1Y))
            drawCircle(color = Color(0xFF38BDF8).copy(alpha = 0.6f), radius = 6.dp.toPx(), center = Offset(dot2X, dot2Y))

            // Đường gạch lát cổ kính nối từ tâm Bát Quái tới các công trình
            facilities.forEach { fac ->
                val fx = fac.x * w
                val fy = fac.y * h
                drawLine(
                    color = Color(0xFF64748B).copy(alpha = 0.35f),
                    start = Offset(cx, cy),
                    end = Offset(fx, fy),
                    strokeWidth = 2.dp.toPx(),
                    pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                )
            }

            // Vẽ các công trình (Facilities) với hào quang tiên gia đặc thù
            facilities.forEach { facility ->
                val fx = facility.x * w
                val fy = facility.y * h
                val spriteKey = facility.spriteAsset.substringAfterLast("/").substringBeforeLast(".")
                val bmp = mapSprites.getSprite(spriteKey)

                val facAuraColor = when (facility.typeEnum) {
                    FacilityType.PLEASURE_PAVILION -> Color(0xFFF43F5E)
                    FacilityType.GAMBLING_DEN -> Color(0xFFF59E0B)
                    FacilityType.RENTAL_CAVE_DWELLING -> Color(0xFF10B981)
                    FacilityType.FORGE_SMITHY -> Color(0xFFF97316)
                    FacilityType.TALISMAN_HALL -> Color(0xFFEAB308)
                    FacilityType.ARRAY_SANCTUM -> Color(0xFF06B6D4)
                    FacilityType.ALCHEMY_FURNACE -> Color(0xFF8B5CF6)
                    FacilityType.SECT_HALL -> Color(0xFFFFD700)
                    FacilityType.SECT_HERB_GARDEN -> Color(0xFF10B981)
                    FacilityType.SECT_SCRIPTURE -> Color(0xFFEAB308)
                    FacilityType.SECT_SPIRIT_ARRAY -> Color(0xFF06B6D4)
                    FacilityType.SECT_MISSION -> Color(0xFFF43F5E)
                    FacilityType.BOUNTY_BOARD -> Color(0xFFEF4444)
                    else -> Color(0xFF38BDF8)
                }

                // Hào quang tỏa sáng dưới chân công trình
                val auraPulse = 1f + 0.08f * sin(floatPhase * 2f * PI.toFloat()).toFloat()
                drawCircle(
                    color = facAuraColor.copy(alpha = 0.25f),
                    radius = 36.dp.toPx() * auraPulse,
                    center = Offset(fx, fy)
                )
                drawCircle(
                    color = facAuraColor.copy(alpha = 0.5f),
                    radius = 26.dp.toPx(),
                    center = Offset(fx, fy)
                )

                val spriteSize = 72.dp.toPx()
                if (bmp != null) {
                    drawImage(
                        image = bmp,
                        dstOffset = IntOffset((fx - spriteSize / 2f).toInt(), (fy - spriteSize / 2f).toInt()),
                        dstSize = IntSize(spriteSize.toInt(), spriteSize.toInt())
                    )
                } else {
                    drawCircle(
                        color = facAuraColor,
                        radius = 28.dp.toPx(),
                        center = Offset(fx, fy)
                    )
                }

                // Tên công trình
                drawIntoCanvas { canvas ->
                    val labelY = fy + spriteSize / 2f + 20f
                    canvas.nativeCanvas.drawText(facility.name, fx, labelY, textOutlinePaint)
                    canvas.nativeCanvas.drawText(facility.name, fx, labelY, textFillPaint)
                }
            }

            // Bóng đổ & Tên của các NPC trên sân
            fieldNpcs.forEach { (npc, nx, ny) ->
                val npx = nx * w
                val npy = ny * h
                drawOval(
                    color = Color.Black.copy(alpha = 0.35f),
                    topLeft = Offset(npx - 14.dp.toPx(), npy + 16.dp.toPx()),
                    size = Size(28.dp.toPx(), 10.dp.toPx())
                )
                drawIntoCanvas { canvas ->
                    val labelY = npy - 24.dp.toPx()
                    canvas.nativeCanvas.drawText(npc.name, npx, labelY, textOutlinePaint)
                    canvas.nativeCanvas.drawText(npc.name, npx, labelY, npcNamePaint)
                }
            }

            // ==========================================
            // HIỆU ỨNG CHÂN KHÍ DƯỚI CHÂN NGƯỜI CHƠI
            // ==========================================
            val px = playerX.value * w
            val py = playerY.value * h

            // 1. Bóng đổ dưới mặt đất
            drawOval(
                color = Color.Black.copy(alpha = 0.45f),
                topLeft = Offset(px - 18.dp.toPx(), py + 18.dp.toPx()),
                size = Size(36.dp.toPx(), 12.dp.toPx())
            )

            // 2. Vệt chân khí ngự phong khi di chuyển
            if (isMoving) {
                drawCircle(
                    color = realmAuraColor.copy(alpha = 0.5f),
                    radius = 4.dp.toPx(),
                    center = Offset(px - 12.dp.toPx(), py + 16.dp.toPx())
                )
                drawCircle(
                    color = realmAuraColor.copy(alpha = 0.3f),
                    radius = 3.dp.toPx(),
                    center = Offset(px + 12.dp.toPx(), py + 18.dp.toPx())
                )
            }

            // 3. Tên danh xưng tu sĩ
            val bobbing = if (isMoving) sin(floatPhase * 2 * PI.toFloat() * 4f) * 6.dp.toPx() else sin(floatPhase * 2 * PI.toFloat()) * 3.dp.toPx()
            val renderPy = py + bobbing
            drawIntoCanvas { canvas ->
                val nameY = renderPy - 28.dp.toPx()
                canvas.nativeCanvas.drawText("【${character.name}】", px, nameY, textOutlinePaint)
                canvas.nativeCanvas.drawText("【${character.name}】", px, nameY, charNamePaint)
            }
        }

        // ==========================================
        // TOKEN NPC THỰC ĐỊA TRÊN SÂN (LAYERED AVATAR)
        // ==========================================
        fieldNpcs.forEach { (npc, nx, ny) ->
            val npx = nx * wPx
            val npy = ny * hPx
            val npcBobbing = sin((floatPhase + (npc.id.hashCode() % 10) * 0.1f) * 2 * PI.toFloat()) * with(density) { 3.dp.toPx() }
            val renderNpy = npy + npcBobbing

            val npcAuraColor = when (npc.tier) {
                PowerTier.TIER_0_MORTAL -> Color(0xFF94A3B8)
                PowerTier.TIER_1_SUPERHUMAN_NOVICE -> Color(0xFF10B981)
                PowerTier.TIER_2_TRANSCENDENT_MASTER -> Color(0xFF38BDF8)
                PowerTier.TIER_3_GRANDMASTER -> Color(0xFFFFD700)
                PowerTier.TIER_4_DOMAIN_SOVEREIGN -> Color(0xFFA855F7)
                PowerTier.TIER_5_APEX_MORTAL -> Color(0xFFFF3D00)
                else -> Color(0xFFFF007F)
            }

            val dna: AvatarDna = npcDnaMap[npc.id] ?: playerDna
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (npx - with(density) { 20.dp.toPx() }).roundToInt(),
                            (renderNpy - with(density) { 20.dp.toPx() }).roundToInt()
                        )
                    }
                    .size(40.dp)
                    .clip(CircleShape)
                    .border(2.dp, npcAuraColor, CircleShape)
                    .clickable { onSelectNpc(npc) }
            ) {
                LayeredAvatarCanvas(
                    dna = dna,
                    modifier = Modifier.fillMaxSize(),
                    renderMode = AvatarRenderMode.HEAD_ONLY
                )
            }
        }

        // ==========================================
        // TOKEN NGƯỜI CHƠI (LAYERED AVATAR CANVAS HEAD_ONLY)
        // ==========================================
        val px = playerX.value * wPx
        val py = playerY.value * hPx
        val bobbing = if (isMoving) sin(floatPhase * 2 * PI.toFloat() * 4f) * with(density) { 6.dp.toPx() }
                      else sin(floatPhase * 2 * PI.toFloat()) * with(density) { 3.dp.toPx() }
        val renderPy = py + bobbing

        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        (px - with(density) { 23.dp.toPx() }).roundToInt(),
                        (renderPy - with(density) { 23.dp.toPx() }).roundToInt()
                    )
                }
                .size(46.dp)
                .clip(CircleShape)
                .border(2.5.dp, realmAuraColor, CircleShape)
        ) {
            LayeredAvatarCanvas(
                dna = playerDna,
                modifier = Modifier.fillMaxSize(),
                renderMode = AvatarRenderMode.HEAD_ONLY
            )
        }

        // ==========================================
        // HEADER ĐỈNH: THÔNG TIN KHUÔN VIÊN
        // ==========================================
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color(0xFF0F172A).copy(alpha = 0.92f),
            border = BorderStroke(1.dp, Color(0xFFFFD700).copy(alpha = 0.4f)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 16.dp, start = 16.dp, end = 16.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IconButton(
                    onClick = onExitToRegion,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Quay lại Đông Vực",
                        tint = Color(0xFFFFD700),
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column {
                    AppText(
                        text = "Khuôn Viên: $currentNodeName (Cấp 4)",
                        style = LegadoTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFFD700)
                    )
                    AppText(
                        text = "Chạm vào công trình hoặc NPC để ngự phong di chuyển tới",
                        style = LegadoTheme.typography.bodySmall,
                        color = Color(0xFF94A3B8),
                        fontSize = 11.sp
                    )
                }
            }
        }

        // ==========================================
        // ĐÁY: DANH SÁCH NPC CÓ MẶT TẠI CẤP 4 NÀY
        // ==========================================
        if (npcsAtNode.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
                color = Color(0xFF0F172A).copy(alpha = 0.95f),
                border = BorderStroke(1.dp, Color(0xFFA855F7).copy(alpha = 0.4f)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Group,
                                contentDescription = null,
                                tint = Color(0xFFA855F7),
                                modifier = Modifier.size(18.dp)
                            )
                            AppText(
                                text = "Tu Sĩ Đang Có Mặt (${npcsAtNode.size})",
                                style = LegadoTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFA855F7)
                            )
                        }
                        AppText(
                            text = "Chạm để tương tác",
                            style = LegadoTheme.typography.bodySmall,
                            color = Color(0xFF64748B),
                            fontSize = 11.sp
                        )
                    }

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(vertical = 4.dp)
                    ) {
                        items(npcsAtNode) { npc ->
                            val npcAuraColor = when (npc.tier) {
                                PowerTier.TIER_0_MORTAL -> Color(0xFF94A3B8)
                                PowerTier.TIER_1_SUPERHUMAN_NOVICE -> Color(0xFF10B981)
                                PowerTier.TIER_2_TRANSCENDENT_MASTER -> Color(0xFF38BDF8)
                                PowerTier.TIER_3_GRANDMASTER -> Color(0xFFFFD700)
                                PowerTier.TIER_4_DOMAIN_SOVEREIGN -> Color(0xFFA855F7)
                                PowerTier.TIER_5_APEX_MORTAL -> Color(0xFFFF3D00)
                                else -> Color(0xFFFF007F)
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clickable { onSelectNpc(npc) }
                                    .padding(4.dp)
                            ) {
                                val dna: AvatarDna = npcDnaMap[npc.id] ?: playerDna
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .border(2.dp, npcAuraColor, CircleShape)
                                ) {
                                    LayeredAvatarCanvas(
                                        dna = dna,
                                        modifier = Modifier.fillMaxSize(),
                                        renderMode = AvatarRenderMode.HEAD_ONLY
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                AppText(
                                    text = npc.name,
                                    style = LegadoTheme.typography.bodySmall,
                                    fontSize = 11.sp,
                                    color = Color(0xFFF1F5F9),
                                    maxLines = 1
                                )
                                AppText(
                                    text = npc.powerTierTitle,
                                    style = LegadoTheme.typography.bodySmall,
                                    fontSize = 9.sp,
                                    color = npcAuraColor,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
