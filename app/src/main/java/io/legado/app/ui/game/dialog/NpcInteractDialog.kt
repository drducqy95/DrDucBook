package io.legado.app.ui.game.dialog

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SportsKabaddi
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.legado.app.ui.game.NpcUi
import io.legado.app.ui.game.widget.GameAvatar
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.text.AppText

@Composable
fun NpcInteractDialog(
    npc: NpcUi,
    onTalkWithNpc: (String) -> Unit,
    onChallengeNpc: (String) -> Unit,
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
                AppText("Kỳ Ngộ Tu Sĩ Bát Hoang", style = LegadoTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color(0xFFA855F7))
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Đóng", tint = Color(0xFF94A3B8))
                }
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Header Chân dung NPC
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF162238),
                    border = BorderStroke(1.dp, Color(0xFFA855F7).copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        GameAvatar(
                            avatarUrl = npc.avatarUrl,
                            modifier = Modifier.size(64.dp),
                            contentDescription = npc.name,
                            borderColor = Color(0xFFA855F7),
                            borderWidth = 2.dp
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                AppText(npc.name, fontWeight = FontWeight.Bold, color = Color.White, fontSize = 15.sp)
                                Surface(shape = RoundedCornerShape(4.dp), color = Color(0xFFA855F7).copy(alpha = 0.2f)) {
                                    AppText(npc.powerTierTitle, color = Color(0xFFC084FC), fontSize = 10.sp, modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp))
                                }
                            }
                            AppText("Thể loại: ${npc.archetypeTitle} • Tuổi: ${npc.age}/${npc.maxLifespan}", fontSize = 11.sp, color = Color(0xFF94A3B8))
                            AppText("Trạng thái: ${npc.locationDescription}", fontSize = 11.sp, color = Color(0xFFFFD700), fontWeight = FontWeight.Medium)
                        }
                    }
                }

                // Nút hành động
                Button(
                    onClick = { onTalkWithNpc(npc.id) },
                    modifier = Modifier.fillMaxWidth().height(40.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF38BDF8), contentColor = Color(0xFF0F172A))
                ) {
                    Icon(imageVector = Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    AppText("Đàm Đạo Luận Pháp (Tăng Hảo Cảm)", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }

                Button(
                    onClick = { onChallengeNpc(npc.id) },
                    modifier = Modifier.fillMaxWidth().height(40.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444), contentColor = Color.White)
                ) {
                    Icon(imageVector = Icons.Default.SportsKabaddi, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    AppText("Khiêu Chiến Luận Kiếm (So Tài)", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {},
        dismissButton = {},
        containerColor = Color(0xFF0F172A),
        shape = RoundedCornerShape(16.dp)
    )
}
