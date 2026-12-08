package io.legado.app.ui.book.read

import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.filled.Warning
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.drducbook.app.R
import io.legado.app.data.repository.ReadPreferences
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.AppTextField
import io.legado.app.ui.book.read.sheet.AiRewritePresetConfigSheet
import io.legado.app.ui.book.read.sheet.AiTextCleanSheet
import io.legado.app.ui.book.read.sheet.AiTextRewriteSheet
import io.legado.app.ui.book.read.sheet.BgTextConfigSheet
import io.legado.app.ui.book.read.sheet.ChangeChapterSourceSheet
import io.legado.app.ui.book.read.sheet.ChapterContextCopySheet
import io.legado.app.ui.book.read.sheet.ChapterSummarySheet
import io.legado.app.ui.book.read.sheet.CharsetConfigSheet
import io.legado.app.ui.book.read.sheet.ClickActionConfigSheet
import io.legado.app.ui.book.read.sheet.ContentEditSheet
import io.legado.app.ui.book.read.sheet.ContentProcessesSheet
import io.legado.app.ui.book.read.sheet.DownloadSheet
import io.legado.app.ui.book.read.sheet.EffectiveReplacesSheet
import io.legado.app.ui.book.read.sheet.HighlightRuleConfigSheet
import io.legado.app.ui.book.read.sheet.HttpTtsEditSheet
import io.legado.app.ui.book.read.sheet.MoreConfigSheet
import io.legado.app.ui.book.read.sheet.PageAnimConfigSheet
import io.legado.app.ui.book.read.sheet.PageKeyConfigSheet
import io.legado.app.ui.book.read.sheet.PhotoSheet
import io.legado.app.ui.book.read.sheet.ReadAloudConfigSheet
import io.legado.app.ui.book.read.sheet.ReadAloudNumberConfigSheet
import io.legado.app.ui.book.read.sheet.ShadowSetSheet
import io.legado.app.ui.book.read.sheet.SimulatedReadingSheet
import io.legado.app.ui.book.read.sheet.SpeakEngineConfigSheet
import io.legado.app.ui.book.read.sheet.TitleBarIconSheet
import io.legado.app.ui.book.read.sheet.ToolButtonConfigSheet
import io.legado.app.ui.book.read.sheet.TranslationProgressSheet
import io.legado.app.ui.book.read.sheet.QuickDictionarySheet
import io.legado.app.ui.book.read.sheet.UnderlineConfigSheet
import io.legado.app.ui.dict.DictSheet
import io.legado.app.ui.widget.components.FontFolderState
import io.legado.app.ui.widget.components.FontSelectSheet
import io.legado.app.ui.widget.components.alert.AppAlertDialog
import io.legado.app.ui.widget.components.bookmark.BookmarkEditSheet
import io.legado.app.ui.widget.components.changeSource.ChangeSourceSheet
import io.legado.app.ui.widget.components.log.AppLogSheet
import io.legado.app.utils.toastOnUi
import kotlinx.coroutines.flow.collectLatest

/**
 * Stateless ReadBook screen — renders BackHandler + dialogs + sheets.
 * ReadView is hosted in the XML layout, not here.
 */
@Composable
fun ReadBookScreen(
    state: ReadBookUiState,
    preferences: ReadPreferences,
    onIntent: (ReadBookIntent) -> Unit,
    onBack: () -> Unit,
    onOpenTextSelectMenuConfig: () -> Unit,
) {
    BackHandler {
        when {
            state.isShowingSearchResult -> onIntent(ReadBookIntent.ExitSearch)
            state.menuVisible -> onIntent(ReadBookIntent.ReadMenuBack)
            state.isAutoPage -> onIntent(ReadBookIntent.StopAutoPage)
            else -> onIntent(ReadBookIntent.CloseReadBook())
        }
    }

    // Dialogs driven by activeDialog state
    val restoreDialog = state.activeDialog as? ReadBookDialog.ConfirmRestoreProgress
    val syncDialog = state.activeDialog as? ReadBookDialog.SureSyncProgress
    val restoreLastProgressDialog = state.activeDialog as? ReadBookDialog.RestoreLastBookProgress
    val skipDialog = state.activeDialog as? ReadBookDialog.ConfirmSkipToChapter
    val payDialog = state.activeDialog as? ReadBookDialog.ConfirmChapterPay
    val addToBookshelfDialog = state.activeDialog as? ReadBookDialog.ConfirmAddToBookshelf
    val editTitleDialog = state.activeDialog as? ReadBookDialog.EditChapterTitle
    val ttsPronounceDialog = state.activeDialog as? ReadBookDialog.AddTtsPronounce
    val cleanSpamDialog = state.activeDialog as? ReadBookDialog.ConfirmQuickCleanSpam

    if (ttsPronounceDialog != null) {
        var word by remember(ttsPronounceDialog) { mutableStateOf(ttsPronounceDialog.word) }
        var replacement by remember(ttsPronounceDialog) { mutableStateOf("") }
        AppAlertDialog(
            show = true,
            onDismissRequest = { onIntent(ReadBookIntent.DismissDialog) },
            title = "Thêm từ điển phát âm TTS",
            content = {
                Column(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppTextField(
                        value = word,
                        onValueChange = { word = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = "Từ/Cụm từ gốc",
                        singleLine = true,
                    )
                    AppTextField(
                        value = replacement,
                        onValueChange = { replacement = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = "Cách đọc/phiên âm thay thế",
                        singleLine = true,
                    )
                }
            },
            confirmText = stringResource(R.string.save),
            onConfirm = {
                if (word.isNotBlank()) {
                    onIntent(ReadBookIntent.SaveTtsPronounce(word.trim(), replacement.trim()))
                }
                onIntent(ReadBookIntent.DismissDialog)
            },
            dismissText = stringResource(R.string.cancel),
            onDismiss = { onIntent(ReadBookIntent.DismissDialog) },
        )
    }

    if (cleanSpamDialog != null) {
        var cleanScopeGlobal by remember(cleanSpamDialog) { mutableStateOf(false) }
        AppAlertDialog(
            show = true,
            onDismissRequest = { onIntent(ReadBookIntent.DismissDialog) },
            title = "Lọc rác / Xoá nội dung thừa",
            content = {
                Column(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Bạn có chắc muốn tự động xóa bỏ cụm từ/đoạn rác này khỏi nội dung?",
                        style = LegadoTheme.typography.bodyMedium,
                    )
                    Text(
                        text = "\"${cleanSpamDialog.text.take(120)}${if (cleanSpamDialog.text.length > 120) "..." else ""}\"",
                        style = LegadoTheme.typography.bodySmall,
                        color = LegadoTheme.colorScheme.primary,
                        modifier = Modifier.padding(vertical = 4.dp),
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { cleanScopeGlobal = !cleanScopeGlobal }
                    ) {
                        androidx.compose.material3.Checkbox(
                            checked = cleanScopeGlobal,
                            onCheckedChange = { cleanScopeGlobal = it },
                        )
                        Text(
                            text = "Áp dụng toàn cục (tất cả các sách)",
                            style = LegadoTheme.typography.bodyMedium,
                        )
                    }
                }
            },
            confirmText = "Lọc rác ngay",
            onConfirm = {
                onIntent(ReadBookIntent.SaveQuickCleanSpam(cleanSpamDialog.text, cleanScopeGlobal))
                onIntent(ReadBookIntent.DismissDialog)
            },
            dismissText = stringResource(R.string.cancel),
            onDismiss = { onIntent(ReadBookIntent.DismissDialog) },
        )
    }

    if (editTitleDialog != null) {
        var editedTitle by remember(editTitleDialog) { mutableStateOf(editTitleDialog.currentTitle) }
        AppAlertDialog(
            show = true,
            onDismissRequest = { onIntent(ReadBookIntent.DismissDialog) },
            title = stringResource(R.string.edit_chapter_title),
            content = {
                AppTextField(
                    value = editedTitle,
                    onValueChange = { editedTitle = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    label = stringResource(R.string.edit_chapter_title_hint),
                    singleLine = true,
                )
            },
            confirmText = stringResource(R.string.ok),
            onConfirm = {
                if (editedTitle.isNotBlank()) {
                    onIntent(ReadBookIntent.SaveUserChapterTitle(editTitleDialog.chapterIndex, editedTitle))
                }
                onIntent(ReadBookIntent.DismissDialog)
            },
            dismissText = stringResource(R.string.cancel),
            onDismiss = { onIntent(ReadBookIntent.DismissDialog) },
        )
    }

    AppAlertDialog(
        show = restoreDialog != null,
        onDismissRequest = { onIntent(ReadBookIntent.DismissDialog) },
        title = stringResource(R.string.restore_progress),
        text = stringResource(R.string.found_cloud_progress),
        confirmText = stringResource(R.string.ok),
        onConfirm = {
            restoreDialog?.let { onIntent(ReadBookIntent.SureNewProgress(it.progress)) }
            onIntent(ReadBookIntent.DismissDialog)
        },
        dismissText = stringResource(R.string.cancel),
        onDismiss = { onIntent(ReadBookIntent.DismissDialog) },
    )
    AppAlertDialog(
        show = syncDialog != null,
        onDismissRequest = { onIntent(ReadBookIntent.DismissDialog) },
        title = stringResource(R.string.sync_progress),
        text = stringResource(R.string.progress_exceeds_cloud),
        confirmText = stringResource(R.string.ok),
        onConfirm = {
            syncDialog?.let { onIntent(ReadBookIntent.SureSyncProgress(it.progress)) }
            onIntent(ReadBookIntent.DismissDialog)
        },
        dismissText = stringResource(R.string.cancel),
        onDismiss = { onIntent(ReadBookIntent.DismissDialog) },
    )
    AppAlertDialog(
        show = restoreLastProgressDialog != null,
        onDismissRequest = { onIntent(ReadBookIntent.KeepCurrentBookProgress) },
        title = stringResource(R.string.draw),
        text = stringResource(R.string.restore_last_book_process),
        confirmText = stringResource(R.string.ok),
        onConfirm = { onIntent(ReadBookIntent.RestoreLastBookProgress) },
        dismissText = stringResource(R.string.cancel),
        onDismiss = { onIntent(ReadBookIntent.KeepCurrentBookProgress) },
    )
    AppAlertDialog(
        show = skipDialog != null,
        onDismissRequest = { onIntent(ReadBookIntent.DismissDialog) },
        title = stringResource(R.string.chapter_list),
        text = stringResource(R.string.confirm_skip_to_chapter),
        confirmText = stringResource(R.string.ok),
        onConfirm = { onIntent(ReadBookIntent.DismissDialog) },
        dismissText = stringResource(R.string.cancel),
        onDismiss = { onIntent(ReadBookIntent.DismissDialog) },
    )
    AppAlertDialog(
        show = payDialog != null,
        onDismissRequest = { onIntent(ReadBookIntent.DismissDialog) },
        title = stringResource(R.string.chapter_pay),
        text = payDialog?.chapterTitle ?: "",
        confirmText = stringResource(R.string.ok),
        onConfirm = {
            onIntent(ReadBookIntent.DismissDialog)
            onIntent(ReadBookIntent.ConfirmPayAction)
        },
        dismissText = stringResource(R.string.cancel),
        onDismiss = { onIntent(ReadBookIntent.DismissDialog) },
    )
    AppAlertDialog(
        show = addToBookshelfDialog != null,
        onDismissRequest = { onIntent(ReadBookIntent.ExitWithoutAddingCurrentBookToBookshelf) },
        title = stringResource(R.string.add_to_bookshelf),
        text = stringResource(
            R.string.check_add_bookshelf,
            addToBookshelfDialog?.bookName.orEmpty()
        ),
        confirmText = stringResource(R.string.ok),
        onConfirm = { onIntent(ReadBookIntent.ConfirmAddCurrentBookToBookshelf) },
        dismissText = stringResource(R.string.cancel),
        onDismiss = { onIntent(ReadBookIntent.ExitWithoutAddingCurrentBookToBookshelf) },
    )

    // AppModalBottomSheet-based sheets — always composed, controlled by show flag
    // for proper enter/exit animations
    val dismissSheet = { onIntent(ReadBookIntent.DismissSheet) }

    ShadowSetSheet(
        show = state.activeSheet is ReadBookSheet.ShadowSet,
        onDismissRequest = dismissSheet,
        onIntent = onIntent,
    )
    EffectiveReplacesSheet(
        show = state.activeSheet is ReadBookSheet.EffectiveReplaces,
        chineseConverterType = preferences.chineseConverterType,
        onDismissRequest = dismissSheet,
        onOpenReplaceEditor = { id, pattern ->
            onIntent(ReadBookIntent.OpenReplaceEditor(id, pattern))
        },
        onReplaceRuleChanged = { onIntent(ReadBookIntent.ReplaceRuleChanged) },
        onNavigateToTextEffects = {
            onIntent(ReadBookIntent.DismissSheet)
            onIntent(ReadBookIntent.OpenReadMenuRoute(ReadBookMenuRoute.TextTitle))
        },
        onOpenContentProcesses = {
            onIntent(ReadBookIntent.ShowSheet(ReadBookSheet.ContentProcesses))
        },
    )
    ContentProcessesSheet(
        show = state.activeSheet is ReadBookSheet.ContentProcesses,
        state = state.contentProcessConfig,
        onIntent = onIntent,
        onDismissRequest = dismissSheet,
    )
    UnderlineConfigSheet(
        show = state.activeSheet is ReadBookSheet.UnderlineConfig,
        onDismissRequest = dismissSheet,
        onIntent = onIntent,
    )
    val fontSelectFolderState = remember(preferences.fontFolder) {
        FontFolderState.Loaded(preferences.fontFolder.takeIf { it.isNotEmpty() }?.toUri())
    }
    val fontSelectSystemTypefaces = stringArrayResource(R.array.system_typefaces)
    FontSelectSheet(
        show = state.activeSheet is ReadBookSheet.FontSelect,
        title = stringResource(R.string.select_font),
        folderState = fontSelectFolderState,
        selectedFontPath = state.styleConfig.textFont,
        onDismissRequest = dismissSheet,
        onSelectFont = { onIntent(ReadBookIntent.SelectFont(it.uri.toString())) },
        onSelectSystemTypeface = { onIntent(ReadBookIntent.SelectSystemTypeface(it)) },
        onOpenFolderPicker = { onIntent(ReadBookIntent.OpenFontFolderPicker) },
        onImportFont = { onIntent(ReadBookIntent.OpenFontFilePicker(isTitleFont = false)) },
        systemTypefaces = fontSelectSystemTypefaces,
    )
    FontSelectSheet(
        show = state.activeSheet is ReadBookSheet.TitleFontSelect,
        title = stringResource(R.string.read_config_title_settings),
        folderState = fontSelectFolderState,
        selectedFontPath = state.styleConfig.titleFont,
        onDismissRequest = dismissSheet,
        onSelectFont = { onIntent(ReadBookIntent.SelectTitleFont(it.uri.toString())) },
        onSelectSystemTypeface = { onIntent(ReadBookIntent.SelectTitleSystemTypeface(it)) },
        onOpenFolderPicker = { onIntent(ReadBookIntent.OpenFontFolderPicker) },
        onImportFont = { onIntent(ReadBookIntent.OpenFontFilePicker(isTitleFont = true)) },
        systemTypefaces = fontSelectSystemTypefaces,
    )
    ToolButtonConfigSheet(
        show = state.activeSheet is ReadBookSheet.ToolButtonConfig,
        items = state.menuConfig.bottomBarButtons,
        customIcons = state.menuConfig.readMenuCustomIcons,
        onDismissRequest = dismissSheet,
        onIntent = onIntent,
    )
    TitleBarIconSheet(
        show = state.activeSheet is ReadBookSheet.TitleBarIconConfig,
        items = state.menuConfig.titleBarButtons,
        customIcons = state.menuConfig.titleBarCustomIcons,
        onDismissRequest = dismissSheet,
        onIntent = onIntent,
    )
    HighlightRuleConfigSheet(
        show = state.activeSheet is ReadBookSheet.HighlightRuleConfig,
        state = state.highlightRuleConfig,
        onDismissRequest = dismissSheet,
        onIntent = onIntent,
    )
    ContentEditSheet(
        show = state.activeSheet is ReadBookSheet.ContentEdit,
        state = state,
        onIntent = onIntent,
        onDismissRequest = dismissSheet,
    )
    ChapterSummarySheet(
        show = state.activeSheet is ReadBookSheet.ChapterSummary,
        state = state.chapterSummary,
        onIntent = onIntent,
        onDismissRequest = dismissSheet,
    )
    TranslationProgressSheet(
        show = state.activeSheet is ReadBookSheet.Translation,
        state = state.translationProgress,
        onIntent = onIntent,
        onDismissRequest = dismissSheet,
    )
    ChapterContextCopySheet(
        show = state.activeSheet is ReadBookSheet.ChapterContextCopy,
        state = state.chapterContextCopy,
        onIntent = onIntent,
        onDismissRequest = dismissSheet,
    )
    QuickDictionarySheet(
        show = state.activeSheet is ReadBookSheet.QuickDictionary,
        state = state.quickDictionary,
        onIntent = onIntent,
        onDismissRequest = dismissSheet,
    )
    AiTextCleanSheet(
        show = state.activeSheet is ReadBookSheet.AiTextClean,
        state = state.aiTextClean,
        onIntent = onIntent,
        onDismissRequest = dismissSheet,
    )
    AiTextRewriteSheet(
        show = state.activeSheet is ReadBookSheet.AiTextRewrite,
        state = state.aiTextRewrite,
        onIntent = onIntent,
        onDismissRequest = dismissSheet,
    )
    AiRewritePresetConfigSheet(
        show = state.activeSheet is ReadBookSheet.AiRewritePresetConfig,
        state = state.aiRewritePresetConfig,
        onIntent = onIntent,
        onDismissRequest = { onIntent(ReadBookIntent.CloseAiRewritePresetConfig) },
    )
    MoreConfigSheet(
        show = state.activeSheet is ReadBookSheet.MoreConfig,
        onDismissRequest = dismissSheet,
        onIntent = onIntent,
        onOpenClickRegionalConfig = {
            onIntent(ReadBookIntent.DismissSheet)
            onIntent(ReadBookIntent.ShowSheet(ReadBookSheet.ClickActionConfig))
        },
        onOpenPageKeyConfig = {
            onIntent(ReadBookIntent.DismissSheet)
            onIntent(ReadBookIntent.ShowSheet(ReadBookSheet.PageKeyConfig))
        },
        onOpenTextSelectMenuConfig = onOpenTextSelectMenuConfig,
    )
    ReadAloudConfigSheet(
        show = state.activeSheet is ReadBookSheet.ReadAloudConfig,
        state = state,
        onIntent = onIntent,
        onDismissRequest = dismissSheet,
    )
    SpeakEngineConfigSheet(
        show = state.activeSheet is ReadBookSheet.SpeakEngineConfig,
        state = state,
        onIntent = onIntent,
        onDismissRequest = {
            onIntent(ReadBookIntent.ShowSheet(ReadBookSheet.ReadAloudConfig))
        },
    )
    HttpTtsEditSheet(
        show = state.activeSheet is ReadBookSheet.HttpTtsEdit,
        httpTTS = state.editingHttpTts,
        onIntent = onIntent,
        onDismissRequest = {
            onIntent(ReadBookIntent.ShowSheet(ReadBookSheet.SpeakEngineConfig))
        },
    )
    ReadAloudNumberConfigSheet(
        show = state.activeSheet is ReadBookSheet.PreDownloadConfig,
        title = stringResource(R.string.read_aloud_preload),
        description = stringResource(R.string.read_aloud_preload_summary, state.preDownloadNum),
        value = state.preDownloadNum,
        defaultValue = 10,
        valueRange = 0f..100f,
        onValueChange = { onIntent(ReadBookIntent.ApplyPreDownloadNum(it)) },
        onDismissRequest = {
            onIntent(ReadBookIntent.ShowSheet(ReadBookSheet.ReadAloudConfig))
        },
    )
    ReadAloudNumberConfigSheet(
        show = state.activeSheet is ReadBookSheet.AudioCacheCleanConfig,
        title = stringResource(R.string.audio_cache_clean_time),
        description = stringResource(
            R.string.audio_cache_clean_time_summary,
            state.audioCacheCleanTime
        ),
        value = state.audioCacheCleanTime,
        defaultValue = 10,
        valueRange = 0f..10080f,
        onValueChange = { onIntent(ReadBookIntent.ApplyAudioCacheCleanTime(it)) },
        onDismissRequest = {
            onIntent(ReadBookIntent.ShowSheet(ReadBookSheet.ReadAloudConfig))
        },
    )
    ReadAloudNumberConfigSheet(
        show = state.activeSheet is ReadBookSheet.ParagraphIntervalConfig,
        title = stringResource(R.string.tts_paragraph_interval),
        description = stringResource(
            R.string.tts_paragraph_interval_summary,
            state.readAloudParagraphInterval
        ),
        value = state.readAloudParagraphInterval,
        defaultValue = 0,
        valueRange = 0f..5000f,
        onValueChange = { onIntent(ReadBookIntent.ApplyParagraphInterval(it)) },
        onDismissRequest = {
            onIntent(ReadBookIntent.ShowSheet(ReadBookSheet.ReadAloudConfig))
        },
    )
    AppLogSheet(
        show = state.activeSheet is ReadBookSheet.AppLog,
        onDismissRequest = dismissSheet,
    )
    BgTextConfigSheet(
        show = state.activeSheet is ReadBookSheet.BgTextConfig,
        onDismissRequest = dismissSheet,
        onIntent = onIntent,
        onSelectImage = { onIntent(ReadBookIntent.OpenReadStyleImagePicker) },
        onSelectImageForMode = { isNight ->
            onIntent(ReadBookIntent.OpenReadStyleImagePickerForMode(isNight))
        },
        onImportConfig = { onIntent(ReadBookIntent.OpenReadStyleImport) },
        onExportConfig = { onIntent(ReadBookIntent.OpenReadStyleExport) },
        styleConfig = state.styleConfig,
    )
    val dictSheet = state.activeSheet as? ReadBookSheet.Dict
    DictSheet(
        show = dictSheet != null,
        word = dictSheet?.word ?: "",
        bookUrl = state.book?.bookUrl,
        onDismissRequest = dismissSheet,
    )
    val photoSheet = state.activeSheet as? ReadBookSheet.Photo
    PhotoSheet(
        show = photoSheet != null,
        src = photoSheet?.src ?: "",
        sourceOrigin = photoSheet?.sourceOrigin,
        onDismissRequest = dismissSheet,
    )
    val bookmarkSheet = state.activeSheet as? ReadBookSheet.Bookmark
    bookmarkSheet?.let { sheet ->
        BookmarkEditSheet(
            show = true,
            bookmark = sheet.bookmark,
            onDismiss = dismissSheet,
            onSave = { onIntent(ReadBookIntent.SaveBookmark(it)) },
            onDelete = { onIntent(ReadBookIntent.DeleteBookmark(it)) },
        )
    }

    // AlertDialog-based sheets and special cases — conditionally composed
    when (state.activeSheet) {
        is ReadBookSheet.ClickActionConfig -> {
            ClickActionConfigSheet(
                onDismissRequest = dismissSheet,
            )
        }

        is ReadBookSheet.PageKeyConfig -> {
            PageKeyConfigSheet(
                onDismissRequest = dismissSheet,
            )
        }



        is ReadBookSheet.PageAnim -> {
            PageAnimConfigSheet(
                onDismissRequest = dismissSheet,
                onAnimChanged = { onIntent(ReadBookIntent.PageAnimChanged) },
            )
        }

        is ReadBookSheet.Download -> {
            DownloadSheet(
                onDismissRequest = dismissSheet,
                onDownload = { start, end ->
                    onIntent(ReadBookIntent.DismissSheet)
                    onIntent(ReadBookIntent.DownloadChapters(start, end))
                },
            )
        }

        is ReadBookSheet.Charset -> {
            CharsetConfigSheet(
                onDismissRequest = dismissSheet,
            )
        }

        is ReadBookSheet.SimulatedReading -> {
            SimulatedReadingSheet(
                onDismissRequest = dismissSheet,
                onApply = { onIntent(ReadBookIntent.ApplySimulatedReading) },
            )
        }

        is ReadBookSheet.Bookmark -> Unit

        is ReadBookSheet.InfoConfig -> {
            // Integrated into ReadStyleSheet's HeaderFooterPage
            LaunchedEffect(state.activeSheet) {
                onIntent(ReadBookIntent.DismissSheet)
            }
        }

        is ReadBookSheet.ChangeChapterSource -> {
            val sheet = state.activeSheet
            val book = state.book
            if (book != null) {
                var showSheet by remember { mutableStateOf(true) }
                LaunchedEffect(showSheet) {
                    if (!showSheet) {
                        kotlinx.coroutines.delay(300)
                        onIntent(ReadBookIntent.SetActiveSheet(null))
                    }
                }
                val viewModel = androidx.compose.runtime.key(
                    "chapter-source-${book.bookUrl}-${sheet.chapterIndex}"
                ) {
                    org.koin.androidx.compose.koinViewModel<io.legado.app.ui.book.changesource.ChangeChapterSourceViewModel>()
                }
                androidx.compose.runtime.DisposableEffect(viewModel) {
                    onDispose { viewModel.dispose() }
                }
                LaunchedEffect(book.bookUrl, sheet.chapterIndex) {
                    viewModel.initData(
                        book,
                        sheet.chapterIndex,
                        sheet.chapterTitle
                    )
                }
                val context = androidx.compose.ui.platform.LocalContext.current
                ChangeChapterSourceSheet(
                    state = viewModel.uiState.collectAsStateWithLifecycle().value,
                    onIntent = viewModel::onIntent,
                    show = showSheet,
                    onDismissRequest = { showSheet = false },
                    onAnimationFinish = { onIntent(ReadBookIntent.SetActiveSheet(null)) },
                    bookScoreFlow = viewModel::bookScoreFlow,
                    onBookScoreClick = viewModel::onBookScoreClick,
                    onEditSource = { sourceUrl ->
                        onIntent(ReadBookIntent.OpenSourceEditByUrl(sourceUrl))
                    },
                )
                // Handle ReplaceContent effect
                LaunchedEffect(viewModel) {
                    viewModel.effects.collectLatest { effect ->
                        when (effect) {
                            is io.legado.app.ui.book.changesource.ChangeChapterSourceEffect.ReplaceContent -> {
                                showSheet = false
                                onIntent(ReadBookIntent.SaveChapterContent(effect.content, sheet.chapterIndex))
                            }

                            is io.legado.app.ui.book.changesource.ChangeChapterSourceEffect.ShowToast -> {
                                context.toastOnUi(effect.message)
                            }

                            is io.legado.app.ui.book.changesource.ChangeChapterSourceEffect.Dismiss -> {
                                // Handled by showSheet animation — no-op
                            }
                        }
                    }
                }
            } else {
                LaunchedEffect(sheet) {
                    onIntent(ReadBookIntent.DismissSheet)
                }
            }
        }

        is ReadBookSheet.ChangeBookSource -> {
            val changeSourceSheet = state.activeSheet
            val changeSourceBook = state.book
            if (changeSourceBook == null) {
                LaunchedEffect(changeSourceSheet) {
                    onIntent(ReadBookIntent.DismissSheet)
                }
            }
            if (changeSourceBook != null) {
                ChangeSourceSheet(
                    show = true,
                    oldBook = changeSourceBook,
                    fromReadBookActivity = true,
                    allowAddAsNew = false,
                    dismissOnReplaceStart = true,
                    onDismissRequest = { onIntent(ReadBookIntent.DismissSheet) },
                    onReplace = { _, newBook, toc, _ ->
                        onIntent(ReadBookIntent.DismissSheet)
                        onIntent(ReadBookIntent.ChangeSource(newBook, toc))
                    },
                    onReplaceBook = { newBook ->
                        onIntent(ReadBookIntent.ChangeSourceBook(newBook))
                    },
                    onAddAsNew = { newBook, toc ->
                        onIntent(ReadBookIntent.DismissSheet)
                        onIntent(ReadBookIntent.AddSourceAsNewBook(newBook, toc))
                    },
                )
            }
        }

        null -> {}

        // Sheets using AppModalBottomSheet are composed unconditionally above
        else -> {}
    }

    ActionReminder(
        reminder = if (state.menuVisible) null else state.activeReminder,
        onAction = { reminder -> reminder.actionIntent?.let { onIntent(it) } },
        onDismiss = { onIntent(ReadBookIntent.DismissReminder) },
    )

    if (state.isInitFinish && state.curTextChapter == null && !state.msg.isNullOrBlank()) {
        androidx.compose.foundation.layout.Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            androidx.compose.material3.Card(
                modifier = Modifier.fillMaxWidth(),
                colors = androidx.compose.material3.CardDefaults.cardColors(
                    containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerHigh
                ),
                elevation = androidx.compose.material3.CardDefaults.cardElevation(defaultElevation = 6.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    androidx.compose.material3.Icon(
                        imageVector = androidx.compose.material.icons.Icons.Default.Warning,
                        contentDescription = null,
                        tint = androidx.compose.material3.MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                    Text(
                        text = stringResource(R.string.load_book_content_error, state.msg.orEmpty()),
                        style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                        color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)
                    ) {
                        androidx.compose.material3.OutlinedButton(
                            onClick = onBack
                        ) {
                            Text(stringResource(R.string.back))
                        }
                        androidx.compose.material3.Button(
                            onClick = { onIntent(ReadBookIntent.RefreshCurrentChapter) }
                        ) {
                            Text(stringResource(R.string.retry))
                        }
                    }
                }
            }
        }
    }
}
