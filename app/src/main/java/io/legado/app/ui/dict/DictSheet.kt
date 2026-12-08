package io.legado.app.ui.dict

import android.text.method.LinkMovementMethod
import android.widget.TextView
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.text.HtmlCompat
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.res.painterResource
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.button.AppIconButton
import io.legado.app.ui.widget.components.icon.AppIcon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.drducbook.app.R
import io.legado.app.ui.widget.components.EmptyMessage
import io.legado.app.ui.widget.components.modalBottomSheet.AppModalBottomSheet
import io.legado.app.ui.widget.components.pager.pagerHeight
import io.legado.app.ui.widget.components.pager.rememberPagerAnimatedHeight
import io.legado.app.ui.widget.components.progressIndicator.AppCircularProgressIndicator
import io.legado.app.ui.widget.components.tabRow.AppTabRow
import io.legado.app.ui.widget.components.text.AppText
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

@Composable
fun DictSheet(
    show: Boolean,
    word: String,
    bookUrl: String? = null,
    onDismissRequest: () -> Unit,
    viewModel: DictViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(show, word, bookUrl) {
        if (show) {
            viewModel.onIntent(DictIntent.Load(word, bookUrl))
        }
    }

    AppModalBottomSheet(
        show = show,
        onDismissRequest = onDismissRequest,
        title = word,
        //内部pager管理高度，避免二次动画
        animateContentSize = false,
    ) {
        DictSheetContent(
            state = state,
            onIntent = viewModel::onIntent,
            effects = viewModel.effects,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
        )
    }
}

@Composable
private fun DictSheetContent(
    state: DictUiState,
    onIntent: (DictIntent) -> Unit,
    effects: Flow<DictEffect>,
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(effects) {
        effects.collect { effect ->
            when (effect) {
                is DictEffect.ShowToast -> Unit
            }
        }
    }

    Column(modifier = modifier) {
        if (state.word.isNotBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f, fill = false),
                ) {
                    AppText(
                        text = state.word,
                        style = LegadoTheme.typography.titleLarge,
                        color = LegadoTheme.colorScheme.onSurface,
                    )
                    val cleanPhonetic = state.phonetic?.trim()?.removeSurrounding("/")?.removeSurrounding("[", "]")
                    if (!cleanPhonetic.isNullOrBlank() && cleanPhonetic.length <= 40 && !cleanPhonetic.contains("<") && !cleanPhonetic.contains(">")) {
                        Spacer(modifier = Modifier.width(10.dp))
                        AppText(
                            text = "/$cleanPhonetic/",
                            style = LegadoTheme.typography.bodyLarge,
                            color = LegadoTheme.colorScheme.primary,
                        )
                    }
                }
                AppIconButton(
                    onClick = { onIntent(DictIntent.Pronounce) },
                    modifier = Modifier.size(36.dp),
                ) {
                    AppIcon(
                        painter = painterResource(R.drawable.ic_volume_up),
                        contentDescription = "Phát âm mẫu",
                        tint = LegadoTheme.colorScheme.primary,
                    )
                }
            }
        }

        DictContent(
            state = state,
            onIntent = onIntent,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun DictContent(
    state: DictUiState,
    onIntent: (DictIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val blankWordText = stringResource(R.string.cannot_empty)
    val emptyText = stringResource(R.string.empty)
    val searchEmptyText = stringResource(R.string.search_empty)
    val tabTitles = state.rules.map { rule ->
        rule.nameRes?.let { stringResource(it) } ?: rule.name
    }
    val emptyMessageFor: (DictEmptyReason?) -> String? = { reason ->
        when (reason) {
            DictEmptyReason.BlankWord -> blankWordText
            DictEmptyReason.NoRules -> emptyText
            DictEmptyReason.NoResult -> searchEmptyText
            null -> null
        }
    }
    val selectedIndex = state.selectedIndex.coerceIn(0, state.rules.lastIndex.coerceAtLeast(0))

    if (state.rules.size > 1) {
        DictPagerContent(
            state = state,
            tabTitles = tabTitles,
            selectedIndex = selectedIndex,
            emptyMessageFor = emptyMessageFor,
            onIntent = onIntent,
            modifier = modifier,
        )
    } else {
        val pageState = state.pages.getOrNull(selectedIndex)
            ?: DictPageUiState(emptyReason = state.emptyReason)
        DictPageContent(
            state = pageState,
            emptyMessage = emptyMessageFor(pageState.emptyReason),
            modifier = modifier,
        )
    }
}

@Composable
private fun DictPagerContent(
    state: DictUiState,
    tabTitles: List<String>,
    selectedIndex: Int,
    emptyMessageFor: (DictEmptyReason?) -> String?,
    onIntent: (DictIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val currentOnIntent by rememberUpdatedState(onIntent)
    val pagerState = rememberPagerState(initialPage = selectedIndex) { state.rules.size }
    val pageHeights = remember(state.word, state.rules) { mutableStateMapOf<Int, Int>() }
    val animatedHeight by rememberPagerAnimatedHeight(
        pagerState = pagerState,
        pageHeights = pageHeights,
        fallbackHeight = 200.dp,
        heightAnimationSpec = spring(),
    )

    Column(
        modifier = modifier,
    ) {
        AppTabRow(
            tabTitles = tabTitles,
            selectedTabIndex = pagerState.currentPage.coerceIn(0, state.rules.lastIndex),
            onTabSelected = { index ->
                currentOnIntent(DictIntent.SelectRule(index))
                scope.launch {
                    pagerState.animateScrollToPage(
                        page = index,
                        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
                    )
                }
            },
            modifier = Modifier.fillMaxWidth(),
            isScrollable = true,
        )

        HorizontalPager(
            state = pagerState,
            verticalAlignment = Alignment.Top,
            overscrollEffect = null,
            modifier = Modifier
                .weight(1f, fill = false)
                .clipToBounds()
                .pagerHeight(animatedHeight),
        ) { page ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { size ->
                        pageHeights[page] = size.height
                    }
            ) {
                val pageState = state.pages.getOrNull(page) ?: DictPageUiState()
                DictPageContent(
                    state = pageState,
                    emptyMessage = emptyMessageFor(pageState.emptyReason),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    LaunchedEffect(selectedIndex, state.rules.size) {
        if (pagerState.currentPage != selectedIndex) {
            pagerState.scrollToPage(selectedIndex)
        }
    }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .collect { page ->
                currentOnIntent(DictIntent.SelectRule(page))
            }
    }
}

@Composable
private fun DictPageContent(
    state: DictPageUiState,
    emptyMessage: String?,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
    ) {
        when {
            state.isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    AppCircularProgressIndicator()
                }
            }

            state.htmlContent.isNotBlank() -> {
                DictHtmlContent(
                    htmlContent = state.htmlContent,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            state.quickLookup != null -> {
                QuickLookupContent(
                    state = state.quickLookup,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            emptyMessage != null -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    EmptyMessage(message = emptyMessage)
                }
            }

            else -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    AppCircularProgressIndicator()
                }
            }
        }
    }
}

@Composable
private fun QuickLookupContent(
    state: QuickLookupUiState,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(horizontal = 24.dp, vertical = 12.dp),
    ) {
        if (state.translation.isNotBlank()) {
            AppText(
                text = stringResource(R.string.dict_translation_result),
                style = LegadoTheme.typography.labelMedium,
                color = LegadoTheme.colorScheme.primary,
            )
            AppText(
                text = state.translation,
                style = LegadoTheme.typography.bodyLarge,
                color = LegadoTheme.colorScheme.onSurface,
                modifier = Modifier.padding(top = 2.dp, bottom = 12.dp),
            )
        }
        if (state.hanViet.isNotBlank() && state.hanViet != state.translation) {
            AppText(
                text = stringResource(R.string.dict_han_viet_result),
                style = LegadoTheme.typography.labelMedium,
                color = LegadoTheme.colorScheme.primary,
            )
            AppText(
                text = state.hanViet,
                style = LegadoTheme.typography.bodyLarge,
                color = LegadoTheme.colorScheme.onSurface,
                modifier = Modifier.padding(top = 2.dp, bottom = 12.dp),
            )
        }
        if (state.scopedEntries.isNotEmpty()) {
            AppText(
                text = stringResource(R.string.dict_effective_scope),
                style = LegadoTheme.typography.labelMedium,
                color = LegadoTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 6.dp),
            )
            state.scopedEntries.forEach { entry ->
                AppText(
                    text = stringResource(
                        R.string.dict_scoped_entry,
                        entry.scope.displayName(),
                        entry.type.displayName(),
                        entry.raw,
                        entry.value,
                    ),
                    style = LegadoTheme.typography.bodyMedium,
                    color = LegadoTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 2.dp),
                )
            }
        }
    }
}

@Composable
private fun io.legado.app.domain.model.QuickDictionaryScope.displayName(): String = when (this) {
    io.legado.app.domain.model.QuickDictionaryScope.GLOBAL ->
        stringResource(R.string.quick_dictionary_scope_global)
    io.legado.app.domain.model.QuickDictionaryScope.UNIVERSE ->
        stringResource(R.string.quick_dictionary_scope_universe)
    io.legado.app.domain.model.QuickDictionaryScope.PROJECT ->
        stringResource(R.string.quick_dictionary_scope_project)
}

@Composable
private fun io.legado.app.domain.model.QuickDictionaryType.displayName(): String = when (this) {
    io.legado.app.domain.model.QuickDictionaryType.TERM ->
        stringResource(R.string.quick_dictionary_type_term)
    io.legado.app.domain.model.QuickDictionaryType.NAME ->
        stringResource(R.string.quick_dictionary_type_name)
    io.legado.app.domain.model.QuickDictionaryType.VIETPHRASE ->
        stringResource(R.string.quick_dictionary_type_vietphrase)
    io.legado.app.domain.model.QuickDictionaryType.PRONOUN ->
        stringResource(R.string.quick_dictionary_type_pronoun)
    io.legado.app.domain.model.QuickDictionaryType.PHONETIC ->
        stringResource(R.string.quick_dictionary_type_phonetic)
    io.legado.app.domain.model.QuickDictionaryType.LUAT_NHAN ->
        stringResource(R.string.quick_dictionary_type_luat_nhan)
    io.legado.app.domain.model.QuickDictionaryType.IGNORE ->
        stringResource(R.string.quick_dictionary_type_ignore)
}

@Composable
private fun DictHtmlContent(
    htmlContent: String,
    modifier: Modifier = Modifier,
) {
    val blocks = remember(htmlContent) { parseHtmlBlocks(htmlContent) }
    val textColor = LegadoTheme.colorScheme.onSurface

    Column(modifier = modifier.padding(horizontal = 24.dp, vertical = 12.dp)) {
        blocks.forEach { block ->
            when (block) {
                is HtmlBlock.Text -> {
                    val spanned = remember(block.content) {
                        HtmlCompat.fromHtml(block.content, HtmlCompat.FROM_HTML_MODE_LEGACY)
                    }
                    AndroidView(
                        factory = { ctx ->
                            TextView(ctx).apply {
                                movementMethod = LinkMovementMethod.getInstance()
                                setTextIsSelectable(true)
                                textSize = 15f
                                setLineSpacing(4f, 1.3f)
                            }
                        },
                        update = { tv ->
                            tv.setTextColor(textColor.toArgb())
                            tv.text = spanned
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                is HtmlBlock.Image -> {
                    AsyncImage(
                        model = block.url,
                        contentDescription = null,
                        modifier = Modifier.fillMaxWidth(),
                        contentScale = ContentScale.FillWidth,
                    )
                }
            }
        }
    }
}

private sealed interface HtmlBlock {
    data class Text(val content: String) : HtmlBlock
    data class Image(val url: String) : HtmlBlock
}

private val IMG_REGEX = Regex("""<img\s+[^>]*src\s*=\s*["']([^"']+)["'][^>]*/?>""")

private fun parseHtmlBlocks(html: String): List<HtmlBlock> {
    val blocks = mutableListOf<HtmlBlock>()
    var lastIndex = 0
    IMG_REGEX.findAll(html).forEach { match ->
        if (match.range.first > lastIndex) {
            val textPart = html.substring(lastIndex, match.range.first).trim()
            if (textPart.isNotBlank()) blocks.add(HtmlBlock.Text(textPart))
        }
        blocks.add(HtmlBlock.Image(match.groupValues[1]))
        lastIndex = match.range.last + 1
    }
    if (lastIndex < html.length) {
        val remaining = html.substring(lastIndex).trim()
        if (remaining.isNotBlank()) blocks.add(HtmlBlock.Text(remaining))
    }
    return blocks
}
