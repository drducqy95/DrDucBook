package io.legado.app.ui.widget.components.explore

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.drducbook.app.R
import io.legado.app.data.entities.BookSourcePart
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.SearchBar
import io.legado.app.ui.widget.components.card.NormalCard
import io.legado.app.ui.widget.components.modalBottomSheet.AppModalBottomSheet
import io.legado.app.ui.widget.components.text.AppText
import io.legado.app.ui.widget.components.topbar.TopBarActionButton
import java.io.File
import kotlin.math.absoluteValue

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookSourceSelectSheet(
    show: Boolean,
    onDismissRequest: () -> Unit,
    sources: List<BookSourcePart>,
    sourceDisplayNames: Map<String, String>,
    selectedSourceUrl: String?,
    onSelectSource: (BookSourcePart) -> Unit,
    onManageSources: () -> Unit,
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedGroupFilter by remember { mutableStateOf("Tất cả") }

    val availableGroups = remember(sources) {
        val groups = linkedSetOf("Tất cả", "VBook", "Web")
        sources.forEach { source ->
            val group = source.bookSourceGroup?.trim()
            if (!group.isNullOrEmpty()) {
                groups.add(group)
            }
        }
        groups.toList()
    }

    val filteredSources = remember(sources, searchQuery, selectedGroupFilter, sourceDisplayNames) {
        sources.filter { source ->
            val isVBook = source.bookSourceUrl.startsWith("vbook://")
            val matchesGroup = when (selectedGroupFilter) {
                "Tất cả" -> true
                "VBook" -> isVBook
                "Web" -> !isVBook
                else -> source.bookSourceGroup == selectedGroupFilter
            }
            if (!matchesGroup) return@filter false

            if (searchQuery.isBlank()) return@filter true

            val displayName = sourceDisplayNames[source.bookSourceUrl] ?: source.bookSourceName
            displayName.contains(searchQuery, ignoreCase = true) ||
                source.bookSourceName.contains(searchQuery, ignoreCase = true) ||
                (source.bookSourceGroup?.contains(searchQuery, ignoreCase = true) == true) ||
                source.bookSourceUrl.contains(searchQuery, ignoreCase = true)
        }
    }

    AppModalBottomSheet(
        show = show,
        onDismissRequest = onDismissRequest,
        endAction = {
            TopBarActionButton(
                onClick = {
                    onDismissRequest()
                    onManageSources()
                },
                imageVector = Icons.Default.Tune,
                contentDescription = stringResource(R.string.book_source_manage),
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                AppText(
                    text = stringResource(R.string.select_source),
                    style = LegadoTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                TextButton(
                    onClick = {
                        onDismissRequest()
                        onManageSources()
                    }
                ) {
                    AppText(
                        text = stringResource(R.string.book_source_manage),
                        style = LegadoTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            SearchBar(
                query = searchQuery,
                backgroundColor = LegadoTheme.colorScheme.onSheetContent,
                onQueryChange = { searchQuery = it },
                placeholder = stringResource(R.string.search_source),
                autoFocus = false,
            )

            // Group Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                availableGroups.forEach { group ->
                    val isSelected = group == selectedGroupFilter
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedGroupFilter = group },
                        label = { AppText(group, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                    )
                }
            }

            // Sources List
            if (filteredSources.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    AppText(
                        text = "Không tìm thấy nguồn sách phù hợp",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = LegadoTheme.typography.bodyMedium,
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f, fill = false),
                ) {
                    items(
                        items = filteredSources,
                        key = { it.bookSourceUrl }
                    ) { source ->
                        val isSelected = source.bookSourceUrl == selectedSourceUrl
                        val displayName = sourceDisplayNames[source.bookSourceUrl] ?: source.bookSourceName
                        BookSourceItemCard(
                            source = source,
                            displayName = displayName,
                            isSelected = isSelected,
                            onClick = {
                                onSelectSource(source)
                                onDismissRequest()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BookSourceItemCard(
    source: BookSourcePart,
    displayName: String,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val isVBook = source.bookSourceUrl.startsWith("vbook://")

    NormalCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        containerColor = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Avatar
            BookSourceAvatar(
                source = source,
                displayName = displayName,
                isVBook = isVBook,
                modifier = Modifier.size(44.dp)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    AppText(
                        text = displayName,
                        style = LegadoTheme.typography.titleMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )

                    // Badge: VBook / Web
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = if (isVBook) {
                            MaterialTheme.colorScheme.tertiaryContainer
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer
                        },
                    ) {
                        AppText(
                            text = if (isVBook) "VBook" else "Web",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isVBook) {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            },
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                        )
                    }
                }

                // Subtitle: Group / Domain
                val subtitle = if (isVBook) {
                    source.bookSourceGroup?.takeIf(String::isNotBlank)
                        ?: "Tiện ích mở rộng VBook"
                } else {
                    val domain = runCatching {
                        android.net.Uri.parse(source.bookSourceUrl).host
                    }.getOrNull()
                    domain?.takeIf(String::isNotBlank)
                        ?: source.bookSourceGroup?.takeIf(String::isNotBlank)
                        ?: source.bookSourceUrl
                }

                AppText(
                    text = subtitle,
                    style = LegadoTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (isSelected) {
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Đang chọn",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
fun BookSourceAvatar(
    source: BookSourcePart,
    displayName: String,
    isVBook: Boolean,
    modifier: Modifier = Modifier,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(10.dp),
) {
    val context = LocalContext.current
    val iconFile = remember(source.bookSourceUrl) {
        if (isVBook) {
            val pluginId = source.bookSourceUrl
                .removePrefix("vbook://plugin/")
                .substringBefore('/')
                .trim()
            if (pluginId.isNotEmpty()) {
                val f = File(context.filesDir, "vbook_plugins/$pluginId/icon.png")
                if (f.isFile) f else null
            } else null
        } else null
    }

    if (iconFile != null) {
        AsyncImage(
            model = iconFile,
            contentDescription = displayName,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .clip(shape)
                .then(if (shape == CircleShape) Modifier.scale(1.18f) else Modifier),
        )
    } else {
        // Fallback Letter Avatar with consistent hash color
        val initials = displayName.trim().take(2).uppercase()
        val colorSeed = displayName.hashCode().absoluteValue
        val bgColors = listOf(
            Color(0xFF5C6BC0),
            Color(0xFF26A69A),
            Color(0xFF42A5F5),
            Color(0xFF7E57C2),
            Color(0xFFEC407A),
            Color(0xFF66BB6A),
            Color(0xFFFFA726),
            Color(0xFF8D6E63),
        )
        val bgColor = bgColors[colorSeed % bgColors.size]

        Box(
            modifier = modifier
                .clip(shape)
                .background(bgColor),
            contentAlignment = Alignment.Center,
        ) {
            AppText(
                text = initials,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}
