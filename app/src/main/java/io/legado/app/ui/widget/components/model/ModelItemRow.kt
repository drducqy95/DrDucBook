package io.legado.app.ui.widget.components.model

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.card.NormalCard
import io.legado.app.ui.widget.components.text.AppText

enum class ModelItemStatus {
    NOT_DOWNLOADED,
    DOWNLOADING,
    INSTALLED,
    DEFAULT,
}

/**
 * Unified DrDucBook Model & Voice Hub row component (Figure 3 specification).
 * Compact layout (56dp-72dp) with language badge, standardized tags, concise metrics,
 * and unified action buttons.
 */
@Composable
fun ModelItemRow(
    title: String,
    badgeText: String,
    tags: List<String>,
    subtitle: String,
    status: ModelItemStatus = ModelItemStatus.NOT_DOWNLOADED,
    progress: Float? = null,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    onDownloadClick: (() -> Unit)? = null,
    onPlayClick: (() -> Unit)? = null,
    onDeleteClick: (() -> Unit)? = null,
    onSetDefaultClick: (() -> Unit)? = null,
) {
    // Filter out alien VMODEL tags to enforce DrDucBook UI standard
    val filteredTags = tags.filterNot { it.equals("VMODEL", ignoreCase = true) }

    NormalCard(
        modifier = modifier.fillMaxWidth(),
        onClick = onClick,
        containerColor = if (selected) LegadoTheme.colorScheme.surfaceContainerHigh else null,
        border = if (selected) BorderStroke(1.dp, LegadoTheme.colorScheme.primary) else null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Left column: 46x46 Language Badge
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(LegadoTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center,
                ) {
                    AppText(
                        text = badgeText.uppercase().take(2).ifEmpty { "VI" },
                        style = LegadoTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = LegadoTheme.colorScheme.onSurfaceVariant,
                    )
                }

                // Middle column: Title, tags, concise metrics
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    AppText(
                        text = title,
                        style = LegadoTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    if (filteredTags.isNotEmpty()) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            filteredTags.take(3).forEachIndexed { index, tag ->
                                val isFirst = index == 0
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(
                                            if (isFirst) {
                                                LegadoTheme.colorScheme.surfaceContainerHighest
                                            } else {
                                                LegadoTheme.colorScheme.surface
                                            }
                                        )
                                        .then(
                                            if (!isFirst) {
                                                Modifier.border(
                                                    width = 0.5.dp,
                                                    color = LegadoTheme.colorScheme.outlineVariant,
                                                    shape = RoundedCornerShape(4.dp),
                                                )
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .padding(horizontal = 6.dp, vertical = 1.dp),
                                ) {
                                    AppText(
                                        text = tag,
                                        style = LegadoTheme.typography.labelSmall,
                                        fontWeight = if (isFirst) FontWeight.Medium else FontWeight.Normal,
                                        color = if (isFirst) {
                                            LegadoTheme.colorScheme.onSurface
                                        } else {
                                            LegadoTheme.colorScheme.onSurfaceVariant
                                        },
                                    )
                                }
                            }
                        }
                    }

                    if (subtitle.isNotBlank()) {
                        AppText(
                            text = subtitle,
                            style = LegadoTheme.typography.bodySmall,
                            color = LegadoTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                // Right column: Circular action controls
                when (status) {
                    ModelItemStatus.DOWNLOADING -> {
                        Box(
                            modifier = Modifier.size(44.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            val p = progress
                            if (p != null && p in 0f..1f) {
                                CircularProgressIndicator(
                                    progress = { p },
                                    modifier = Modifier.size(28.dp),
                                    strokeWidth = 3.dp,
                                    color = LegadoTheme.colorScheme.primary,
                                )
                            } else {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(28.dp),
                                    strokeWidth = 3.dp,
                                    color = LegadoTheme.colorScheme.primary,
                                )
                            }
                        }
                    }

                    ModelItemStatus.INSTALLED, ModelItemStatus.DEFAULT -> {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (onPlayClick != null) {
                                IconButton(
                                    onClick = onPlayClick,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(LegadoTheme.colorScheme.surfaceContainerHigh),
                                ) {
                                    Icon(
                                        Icons.Default.PlayArrow,
                                        contentDescription = "Thử giọng",
                                        modifier = Modifier.size(20.dp),
                                        tint = LegadoTheme.colorScheme.primary,
                                    )
                                }
                            }

                            if (status == ModelItemStatus.DEFAULT) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(LegadoTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        Icons.Default.Check,
                                        contentDescription = "Mặc định",
                                        modifier = Modifier.size(20.dp),
                                        tint = LegadoTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                            } else if (onSetDefaultClick != null) {
                                IconButton(
                                    onClick = onSetDefaultClick,
                                    modifier = Modifier.size(36.dp),
                                ) {
                                    Icon(
                                        Icons.Default.Check,
                                        contentDescription = "Đặt mặc định",
                                        modifier = Modifier.size(20.dp),
                                        tint = LegadoTheme.colorScheme.outline,
                                    )
                                }
                            }

                            if (onDeleteClick != null) {
                                IconButton(
                                    onClick = onDeleteClick,
                                    modifier = Modifier.size(36.dp),
                                ) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Xóa",
                                        modifier = Modifier.size(20.dp),
                                        tint = LegadoTheme.colorScheme.error,
                                    )
                                }
                            }
                        }
                    }

                    ModelItemStatus.NOT_DOWNLOADED -> {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(LegadoTheme.colorScheme.primaryContainer)
                                .clickable { onDownloadClick?.invoke() },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Default.Download,
                                contentDescription = "Tải về",
                                modifier = Modifier.size(22.dp),
                                tint = LegadoTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                }
            }

            // Optional linear progress indicator below content when downloading
            if (status == ModelItemStatus.DOWNLOADING) {
                val p = progress
                if (p != null && p in 0f..1f) {
                    LinearProgressIndicator(
                        progress = { p },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp),
                        strokeCap = StrokeCap.Round,
                    )
                } else {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp),
                        strokeCap = StrokeCap.Round,
                    )
                }
            }
        }
    }
}
