package io.legado.app.ui.main

import android.content.Intent
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuOpen
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.RssFeed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.WideNavigationRail
import androidx.compose.material3.WideNavigationRailItem
import androidx.compose.material3.WideNavigationRailValue
import androidx.compose.material3.rememberWideNavigationRailState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.draw.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import com.drducbook.app.R
import io.legado.app.ui.config.themeConfig.ThemeConfig
import io.legado.app.domain.gateway.AppearanceGateway
import io.legado.app.domain.model.IconSlot
import io.legado.app.ui.main.bookshelf.BookshelfScreen
import io.legado.app.ui.main.bookshelf.BookshelfViewModel
import io.legado.app.ui.main.explore.ExploreScreen
import io.legado.app.ui.main.home.HomeRouteScreen
import io.legado.app.ui.main.my.MyScreen
import io.legado.app.ui.main.my.PrefClickEvent
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.ThemeResolver
import io.legado.app.ui.widget.components.AppScaffold
import io.legado.app.ui.widget.components.FloatingBottomBarAction
import io.legado.app.ui.widget.components.FloatingBottomBar
import io.legado.app.ui.widget.components.FloatingBottomBarItem
import io.legado.app.ui.widget.components.GlassDefaults
import io.legado.app.ui.widget.components.icon.AppIcon
import io.legado.app.ui.widget.components.icon.AppIcons
import io.legado.app.ui.widget.components.menuItem.RoundDropdownMenu
import io.legado.app.ui.widget.components.menuItem.RoundDropdownMenuItem
import io.legado.app.ui.widget.components.navigation.AppNavigationBar
import io.legado.app.ui.widget.components.navigation.AppNavigationBarItem
import io.legado.app.ui.widget.components.pager.rememberPagerFlingPassThroughConnection
import io.legado.app.ui.widget.components.text.AppText
import io.legado.app.ui.widget.dialog.TextDialog
import io.legado.app.ui.workspace.WorkspaceRouteScreen
import io.legado.app.utils.sendToClip
import io.legado.app.utils.showDialogFragment
import io.legado.app.utils.startActivityForBook
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import top.yukonga.miuix.kmp.basic.FloatingActionButton
import top.yukonga.miuix.kmp.basic.NavigationRailDefaults
import top.yukonga.miuix.kmp.basic.NavigationRailValue
import top.yukonga.miuix.kmp.basic.rememberNavigationRailState
import top.yukonga.miuix.kmp.basic.NavigationRail as MiuixNavigationRail
import top.yukonga.miuix.kmp.basic.NavigationRailItem as MiuixNavigationRailItem

@OptIn(
    ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalFoundationApi::class, ExperimentalSharedTransitionApi::class
)
@Composable
fun MainScreen(
    viewModel: MainViewModel = koinViewModel(),
    useRail: Boolean,
    onOpenSettings: () -> Unit,
    onOpenAccount: () -> Unit,
    onNavigateToChat: () -> Unit,
    onNavigateToAiRouter: () -> Unit,
    onNavigateToAgent: () -> Unit,
    onNavigateToWriting: () -> Unit,
    onNavigateToEbookEditor: () -> Unit,
    onNavigateToRss: () -> Unit,
    onNavigateToStoryWiki: () -> Unit,
    onNavigateToBookSourceHub: () -> Unit = {},
    onNavigateToBatchTranslation: () -> Unit = {},
    onNavigateToGame: () -> Unit = {},
    onNavigateToAudiobookStudio: () -> Unit = {},
    onNavigateToSearch: (String?) -> Unit,
    onNavigateToRemoteImport: () -> Unit,
    onNavigateToLocalImport: () -> Unit,
    onNavigateToCache: (Long) -> Unit,
    onNavigateToBookCacheManage: () -> Unit,
    onNavigateToDownloadCacheSettings: () -> Unit = onNavigateToBookCacheManage,
    onNavigateToAudiobookImport: () -> Unit = {},
    onNavigateToBackupSettings: () -> Unit,
    onNavigateToBookInfo: (name: String, author: String, bookUrl: String, origin: String?, coverPath: String?, sharedCoverKey: String?) -> Unit,
    onNavigateToExploreShow: (title: String?, sourceUrl: String, exploreUrl: String?) -> Unit,
    onNavigateToReadRecord: () -> Unit,
    onNavigateToReadRecordOverview: () -> Unit,
    onNavigateToHighlightTagRule: () -> Unit,
    onNavigateToReplaceRule: () -> Unit = {},
    onNavigateToTxtTocRule: () -> Unit = {},
    onNavigateToDictRule: () -> Unit = {},
    onNavigateToAllBookmark: () -> Unit = {},
    onNavigateToAbout: () -> Unit,
    onNavigateToQuickDictionary: (projectKey: String, initialText: String) -> Unit,
    onNavigateToTranslation: () -> Unit,
    onNavigateToBrowser: (sourceUrl: String?, initialUrl: String?) -> Unit,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val mainUiState by viewModel.uiState.collectAsStateWithLifecycle()
    val defaultHelpTitle = stringResource(R.string.help)

    LaunchedEffect(viewModel, context) {
        viewModel.effects.collectLatest { effect ->
            when (effect) {
                is MainEffect.OpenUrl -> {
                    context.startActivity(
                        Intent(Intent.ACTION_VIEW, effect.url.toUri())
                    )
                }

                is MainEffect.CopyUrl -> context.sendToClip(effect.url)
                is MainEffect.ShowMarkdown -> {
                    val activity = context as? AppCompatActivity ?: return@collectLatest
                    val title = effect.title.ifBlank { defaultHelpTitle }
                    val mdText = withContext(Dispatchers.IO) {
                        context.assets
                            .open("web/help/md/${effect.path}.md")
                            .bufferedReader()
                            .use { it.readText() }
                    }
                    activity.showDialogFragment(TextDialog(title, mdText, TextDialog.Mode.MD))
                }

                is MainEffect.StartActivity -> {
                    context.startActivity(Intent(context, effect.destination).apply {
                        effect.configTag?.let { putExtra("configTag", it) }
                    })
                }

                MainEffect.ExitApp -> (context as? ComponentActivity)?.finish()
                MainEffect.NavigateToReadRecord -> onNavigateToReadRecord()
                MainEffect.NavigateToHighlightTagRule -> onNavigateToHighlightTagRule()
                MainEffect.NavigateToReplaceRule -> onNavigateToReplaceRule()
                MainEffect.NavigateToTxtTocRule -> onNavigateToTxtTocRule()
                MainEffect.NavigateToDictRule -> onNavigateToDictRule()
                MainEffect.NavigateToAllBookmark -> onNavigateToAllBookmark()
                MainEffect.NavigateToAbout -> onNavigateToAbout()
            }
        }
    }

    val hazeState = remember { HazeState() }
    val floatingBarSurfaceColor = GlassDefaults.secondaryColorOr {
        LegadoTheme.colorScheme.surface
    }
    val floatingBarBackdrop = rememberLayerBackdrop {
        drawRect(floatingBarSurfaceColor)
        drawContent()
    }
    val destinations = mainUiState.destinations

    val initialPage = remember(destinations, mainUiState.defaultHomePage) {
        val index = destinations.indexOfFirst {
            it.route == mainUiState.defaultHomePage
        }
        if (index != -1) index else 0
    }
    val pagerState = rememberPagerState(initialPage = initialPage) { destinations.size }
    val pagerNestedScrollConnection = rememberPagerFlingPassThroughConnection(
        state = pagerState,
        orientation = Orientation.Horizontal,
    )
    var bookshelfScrollToTopRequest by remember { mutableLongStateOf(0L) }
    var homeOverflowMenuRequest by remember { mutableLongStateOf(0L) }
    var showQuickActions by remember { mutableStateOf(false) }
    fun requestBookshelfScrollToTop() {
        bookshelfScrollToTopRequest++
    }

    fun handleMainDestinationClick(index: Int, destination: MainDestination) {
        if (
            destination == MainDestination.Home &&
            pagerState.currentPage == index &&
            pagerState.targetPage == index
        ) {
            homeOverflowMenuRequest++
            return
        }
        if (
            destination == MainDestination.Bookshelf &&
            pagerState.currentPage == index &&
            pagerState.targetPage == index
        ) {
            requestBookshelfScrollToTop()
            return
        }
        coroutineScope.launch {
            pagerState.animateScrollToPage(index)
        }
    }
    LaunchedEffect(destinations) {
        if (destinations.isNotEmpty() && pagerState.currentPage !in destinations.indices) {
            pagerState.scrollToPage(destinations.lastIndex)
        }
    }
    val labelVisibilityMode = mainUiState.labelVisibilityMode
    val isUnlabeled = labelVisibilityMode == "unlabeled"
    val useFloatingBottomBar =
        !useRail && mainUiState.showBottomView && mainUiState.useFloatingBottomBar
    val useLiquidGlass = useFloatingBottomBar &&
            mainUiState.useFloatingBottomBarLiquidGlass &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    val alwaysShowLabel = labelVisibilityMode == "labeled"
    val showLabel = !isUnlabeled

    val navState = rememberWideNavigationRailState(
        initialValue = if (mainUiState.navExtended)
            WideNavigationRailValue.Expanded
        else
            WideNavigationRailValue.Collapsed
    )

    Row(modifier = Modifier.fillMaxSize()) {
        if (useRail && mainUiState.showBottomView) {
            if (ThemeResolver.isMiuixEngine(LegadoTheme.composeEngine)) {
                val miuixNavState = rememberNavigationRailState(
                    initialValue = if (mainUiState.navExtended) {
                        NavigationRailValue.Expanded
                    } else {
                        NavigationRailValue.Collapsed
                    }
                )
                LaunchedEffect(miuixNavState.currentValue) {
                    viewModel.setNavExtended(miuixNavState.isExpanded)
                }
                MiuixNavigationRail(
                    state = miuixNavState,
                    header = {
                        FloatingActionButton(
                            modifier = Modifier
                                .align(Alignment.Start)
                                .padding(start = NavigationRailDefaults.ExpandedItemHorizontalMargin),
                            onClick = { onNavigateToSearch(null) },
                        ) {
                            AppIcon(
                                Icons.Default.Search,
                                contentDescription = null,
                                tint = Color.White
                            )
                        }
                    }
                ) {
                    destinations.forEachIndexed { index, destination ->
                        val selected = pagerState.targetPage == index
                        var showGroupMenu by remember { mutableStateOf(false) }
                        val haptic = LocalHapticFeedback.current
                        val destinationLabel = stringResource(destination.labelId)
                        Box {
                            MiuixNavigationRailItem(
                                modifier = Modifier
                                    .semantics(mergeDescendants = true) {
                                        contentDescription = destinationLabel
                                    }
                                    .then(
                                        if (destination == MainDestination.Bookshelf) {
                                            Modifier.combinedClickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null,
                                                onClick = {
                                                    handleMainDestinationClick(
                                                        index,
                                                        destination
                                                    )
                                                },
                                                onLongClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    showGroupMenu = true
                                                }
                                            )
                                        } else Modifier
                                    ),
                                selected = selected,
                                onClick = { handleMainDestinationClick(index, destination) },
                                icon = AppIcons.mainDestination(destination, selected),
                                label = if (showLabel) destinationLabel else "",
                            )
                            if (destination == MainDestination.Bookshelf && showGroupMenu) {
                                BookshelfRailGroupMenu(
                                    expanded = showGroupMenu,
                                    onDismissRequest = { showGroupMenu = false },
                                    onBeforeSelectGroup = {
                                        if (pagerState.currentPage != index) {
                                            pagerState.scrollToPage(index)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            } else WideNavigationRail(
                state = navState,
                header = {
                    val expanded = navState.targetValue == WideNavigationRailValue.Expanded

                    Column {
                        IconButton(
                            modifier = Modifier.padding(start = 24.dp),
                            onClick = {
                                coroutineScope.launch {
                                    val targetExpanded = !expanded
                                    if (targetExpanded) navState.expand()
                                    else navState.collapse()
                                    viewModel.setNavExtended(targetExpanded)
                                }
                            }
                        ) {
                            Icon(
                                if (expanded)
                                    Icons.AutoMirrored.Filled.MenuOpen
                                else
                                    Icons.Default.Menu,
                                contentDescription = stringResource(
                                    if (expanded) R.string.collapse else R.string.expand
                                )
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        ExtendedFloatingActionButton(
                            modifier = Modifier.padding(start = 20.dp),
                            onClick = { onNavigateToSearch(null) },
                            expanded = expanded,
                            icon = { AppIcon(Icons.Default.Search, contentDescription = null) },
                            text = { AppText(stringResource(R.string.search)) }
                        )
                    }
                }
            ) {
                destinations.forEachIndexed { index, destination ->
                    val selected = pagerState.targetPage == index
                    var showGroupMenu by remember { mutableStateOf(false) }
                    val haptic = LocalHapticFeedback.current
                    val destinationLabel = stringResource(destination.labelId)

                    WideNavigationRailItem(
                        modifier = Modifier.semantics(mergeDescendants = true) {
                            contentDescription = destinationLabel
                        },
                        railExpanded = navState.targetValue == WideNavigationRailValue.Expanded,
                        selected = selected,
                        onClick = {
                            handleMainDestinationClick(index, destination)
                        },
                        icon = {
                            Box {
                                NavigationIcon(
                                    destination = destination,
                                    selected = selected,
                                    downloadBadgeCount = mainUiState.downloadActiveCount + mainUiState.downloadRecoverableCount,
                                    modifier = if (destination == MainDestination.Bookshelf) {
                                        Modifier.combinedClickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            onClick = {
                                                handleMainDestinationClick(index, destination)
                                            },
                                            onLongClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                showGroupMenu = true
                                            }
                                        )
                                    } else Modifier
                                )

                                if (destination == MainDestination.Bookshelf && showGroupMenu) {
                                    BookshelfRailGroupMenu(
                                        expanded = showGroupMenu,
                                        onDismissRequest = { showGroupMenu = false },
                                        onBeforeSelectGroup = {
                                            if (pagerState.currentPage != index) {
                                                pagerState.scrollToPage(index)
                                            }
                                        }
                                    )
                                }
                            }
                        },
                        label = if (showLabel) {
                            { AppText(stringResource(destination.labelId)) }
                        } else null
                    )
                }
            }
        }

        AppScaffold(
            modifier = Modifier.weight(1f),
            hasFloatingBottomBar = true,
            bottomBar = {
                if (!useRail && mainUiState.showBottomView && !useFloatingBottomBar) {
                    AppNavigationBar(
                        showLabel = showLabel,
                        alwaysShowLabel = alwaysShowLabel
                    ) {
                        destinations.forEachIndexed { index, destination ->
                            val selected = pagerState.targetPage == index
                            val customIconPath = destination.customIconPath
                            val destinationLabel = stringResource(destination.labelId)
                            AppNavigationBarItem(
                                modifier = Modifier.semantics(mergeDescendants = true) {
                                    contentDescription = destinationLabel
                                },
                                selected = selected,
                                onClick = {
                                    handleMainDestinationClick(index, destination)
                                },
                                labelString = stringResource(destination.labelId),
                                iconVector = AppIcons.mainDestination(destination, selected),
                                m3Icon = {
                                    NavigationIcon(
                                        destination = destination,
                                        selected = selected,
                                        downloadBadgeCount = mainUiState.downloadActiveCount + mainUiState.downloadRecoverableCount,
                                    )
                                },
                                m3IndicatorColor = GlassDefaults.glassColor(
                                    noBlurColor = LegadoTheme.colorScheme.secondaryContainer,
                                    blurAlpha = GlassDefaults.ThickBlurAlpha
                                ),
                                m3ShowLabel = showLabel,
                                m3AlwaysShowLabel = alwaysShowLabel,
                                useCustomIcon = customIconPath.isNotEmpty()
                            )
                        }
                    }
                }
            },
            contentWindowInsets = WindowInsets(0)
        ) { _ ->
            Box(
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier.then(
                        if (useLiquidGlass) {
                            Modifier
                                .hazeSource(hazeState)
                                .layerBackdrop(floatingBarBackdrop)
                        } else {
                            Modifier
                        }
                    )
                ) {
                    HorizontalPager(
                        state = pagerState,
                        pageNestedScrollConnection = pagerNestedScrollConnection,
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                with(sharedTransitionScope) {
                                    if (this != null) Modifier.skipToLookaheadSize() else Modifier
                                }
                            ),
                        userScrollEnabled = true,
                        beyondViewportPageCount = 4
                    ) { page ->
                        val destination = destinations.getOrNull(page) ?: return@HorizontalPager
                        val pageLifecycleOwner = rememberMainPageLifecycleOwner(
                            isActive = page == pagerState.currentPage
                        )
                        CompositionLocalProvider(LocalLifecycleOwner provides pageLifecycleOwner) {
                            when (destination) {
                            MainDestination.Home -> HomeRouteScreen(
                                showOverflowMenuRequest = homeOverflowMenuRequest,
                                onOpenBook = { book ->
                                    context.startActivityForBook(book)
                                },
                                onNavigateToBookInfo = { name, author, bookUrl, origin, coverPath, sharedCoverKey ->
                                    onNavigateToBookInfo(
                                        name ?: "",
                                        author ?: "",
                                        bookUrl,
                                        origin,
                                        coverPath,
                                        sharedCoverKey,
                                    )
                                },
                                onOpenExploreShow = onNavigateToExploreShow,
                                onOpenBackupSettings = onNavigateToBackupSettings,
                                onNavigateToReadRecord = onNavigateToReadRecord,
                                onNavigateToReadRecordOverview = onNavigateToReadRecordOverview,
                                onNavigateToAiRouter = onNavigateToAiRouter,
                                sharedTransitionScope = sharedTransitionScope,
                                animatedVisibilityScope = animatedVisibilityScope,
                            )

                            MainDestination.Bookshelf -> BookshelfScreen(
                                scrollToTopRequest = bookshelfScrollToTopRequest,
                                onScrollToTopRequestHandled = { handledRequest ->
                                    if (bookshelfScrollToTopRequest == handledRequest) {
                                        bookshelfScrollToTopRequest = 0L
                                    }
                                },
                                onBookClick = { book ->
                                    context.startActivityForBook(book)
                                },
                                onBookLongClick = { book, sharedCoverKey ->
                                    onNavigateToBookInfo(
                                        book.name,
                                        book.author,
                                        book.bookUrl,
                                        book.origin,
                                        book.getDisplayCover(),
                                        sharedCoverKey
                                    )
                                },
                                onBookVeryLongClick = { bookUi ->
                                    val display = bookUi.displayBook
                                    onNavigateToQuickDictionary(
                                        bookUi.book.bookUrl,
                                        listOfNotNull(
                                            display.name,
                                            display.author,
                                            display.originName,
                                            display.durChapterTitle,
                                            display.latestChapterTitle,
                                            display.kind,
                                            display.intro,
                                        ).filter(String::isNotBlank).joinToString("\n")
                                    )
                                },
                                onNavigateToSearch = { query -> onNavigateToSearch(query) },
                                onNavigateToRemoteImport = onNavigateToRemoteImport,
                                onNavigateToLocalImport = onNavigateToLocalImport,
                                onNavigateToCache = onNavigateToCache,
                                onNavigateToBookCacheManage = onNavigateToBookCacheManage,
                                onNavigateToAiRouter = onNavigateToAiRouter,
                                sharedTransitionScope = sharedTransitionScope,
                                animatedVisibilityScope = animatedVisibilityScope,
                            )

                            MainDestination.Explore -> ExploreScreen(
                                onOpenExploreShow = onNavigateToExploreShow,
                                onOpenBookInfo = { name, author, bookUrl, origin, coverPath ->
                                    onNavigateToBookInfo(
                                        name,
                                        author,
                                        bookUrl,
                                        origin,
                                        coverPath,
                                        null,
                                    )
                                },
                                onOpenTranslationSettings = onNavigateToTranslation,
                                onOpenAiRouter = onNavigateToAiRouter,
                                onOpenBrowser = onNavigateToBrowser,
                            )

                            MainDestination.Downloads -> io.legado.app.ui.download.center.DownloadCenterScreen(
                                onOpenDownloadSettings = onNavigateToDownloadCacheSettings,
                                onImportAudiobook = onNavigateToAudiobookImport,
                                onBack = {
                                    coroutineScope.launch {
                                        val bookshelfIndex = destinations.indexOf(MainDestination.Bookshelf)
                                        if (bookshelfIndex >= 0) {
                                            pagerState.animateScrollToPage(bookshelfIndex)
                                        }
                                    }
                                }
                            )

                            MainDestination.Workspace -> WorkspaceRouteScreen(
                                onOpenWriting = onNavigateToWriting,
                                onOpenEbookEditor = onNavigateToEbookEditor,
                                onOpenAgent = onNavigateToAgent,
                                onOpenRss = onNavigateToRss,
                                onOpenStoryWiki = onNavigateToStoryWiki,
                                onOpenBookSourceHub = onNavigateToBookSourceHub,
                                onOpenBatchTranslation = onNavigateToBatchTranslation,
                                onOpenGame = onNavigateToGame,
                                onOpenAudiobookStudio = onNavigateToAudiobookStudio,
                            )
                            MainDestination.My -> MyScreen(
                                onOpenSettings = onOpenSettings,
                                onOpenAccount = onOpenAccount,
                                onNavigateToChat = onNavigateToChat,
                                onNavigateToAiRouter = onNavigateToAiRouter,
                                onNavigateToDownloads = {
                                    destinations.indexOf(MainDestination.Downloads)
                                        .takeIf { it >= 0 }
                                        ?.let { handleMainDestinationClick(it, MainDestination.Downloads) }
                                },
                                onNavigate = { event ->
                                    when (event) {
                                        PrefClickEvent.OpenBookCacheManage -> onNavigateToBookCacheManage()
                                        PrefClickEvent.OpenReadRecord -> onNavigateToReadRecord()
                                        else -> viewModel.onPrefClickEvent(event)
                                    }
                                }
                            )
                        }
                        }
                    }
                }

                if (!useRail && mainUiState.showBottomView && useFloatingBottomBar) {
                    val floatingTabMinWidth = when {
                        destinations.size > 5 && alwaysShowLabel -> 44.dp
                        destinations.size > 5 -> 40.dp
                        else -> 76.dp
                    }
                    Row(
                        modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(
                            bottom = 12.dp + WindowInsets.navigationBars
                                .asPaddingValues()
                                .calculateBottomPadding()
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        FloatingBottomBar(
                            modifier = Modifier
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {}
                                )
                                .padding(horizontal = 16.dp),
                            widthFraction = if (showLabel) 0.84f else 0.66f,
                            selectedIndex = { pagerState.targetPage },
                            onSelected = { index ->
                                destinations.getOrNull(index)?.let { destination ->
                                    handleMainDestinationClick(index, destination)
                                }
                            },
                            onReselected = { index ->
                                destinations.getOrNull(index)?.let { destination ->
                                    handleMainDestinationClick(index, destination)
                                }
                            },
                            backdrop = floatingBarBackdrop,
                            tabsCount = destinations.size,
                            isBlurEnabled = useLiquidGlass,
                            hasCustomIcons = destinations.any { dest ->
                                dest.customIconPath.isNotEmpty()
                            }
                        ) {
                            destinations.forEachIndexed { index, destination ->
                                val selected = pagerState.targetPage == index
                                val destinationLabel = stringResource(destination.labelId)
                                FloatingBottomBarItem(
                                    onClick = {
                                        handleMainDestinationClick(index, destination)
                                    },
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = floatingTabMinWidth)
                                        .semantics(mergeDescendants = true) {
                                            contentDescription = destinationLabel
                                        }
                                ) {
                                    val showFloatingLabel = showLabel && (selected || alwaysShowLabel)
                                    NavigationIcon(
                                        destination = destination,
                                        selected = selected,
                                        downloadBadgeCount = mainUiState.downloadActiveCount + mainUiState.downloadRecoverableCount,
                                        iconSize = if (showFloatingLabel) 26.dp else 32.dp,
                                    )
                                    if (showFloatingLabel) {
                                        AppText(
                                            text = destinationLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .padding(start = 8.dp),
                        ) {
                            FloatingBottomBarAction(
                                modifier = Modifier.semantics(mergeDescendants = true) {},
                                onClick = { showQuickActions = true },
                                backdrop = floatingBarBackdrop,
                                isBlurEnabled = useLiquidGlass,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = stringResource(R.string.quick_actions),
                                    tint = LegadoTheme.colorScheme.primary,
                                )
                            }
                            RoundDropdownMenu(
                                expanded = showQuickActions,
                                onDismissRequest = { showQuickActions = false },
                            ) { dismiss ->
                                RoundDropdownMenuItem(
                                    text = stringResource(R.string.search),
                                    onClick = {
                                        dismiss()
                                        onNavigateToSearch(null)
                                    },
                                )
                                RoundDropdownMenuItem(
                                    text = stringResource(R.string.import_book),
                                    onClick = {
                                        dismiss()
                                        onNavigateToLocalImport()
                                    },
                                )
                                RoundDropdownMenuItem(
                                    text = stringResource(R.string.ai_chat),
                                    onClick = {
                                        dismiss()
                                        onNavigateToChat()
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun rememberMainPageLifecycleOwner(isActive: Boolean): LifecycleOwner {
    val parentLifecycle = LocalLifecycleOwner.current.lifecycle
    val currentActive by rememberUpdatedState(isActive)
    val owner = remember(parentLifecycle) { MainPageLifecycleOwner() }

    DisposableEffect(parentLifecycle) {
        val observer = LifecycleEventObserver { _, _ ->
            owner.update(parentLifecycle.currentState, currentActive)
        }
        parentLifecycle.addObserver(observer)
        owner.update(parentLifecycle.currentState, currentActive)
        onDispose {
            parentLifecycle.removeObserver(observer)
            owner.destroy()
        }
    }

    LaunchedEffect(isActive, parentLifecycle) {
        owner.update(parentLifecycle.currentState, isActive)
    }

    return owner
}

internal class MainPageLifecycleOwner : LifecycleOwner {

    private val registry = LifecycleRegistry.createUnsafe(this)

    override val lifecycle: Lifecycle = registry

    fun update(parentState: Lifecycle.State, isActive: Boolean) {
        if (registry.currentState == Lifecycle.State.DESTROYED) return
        moveToState(when {
            parentState == Lifecycle.State.DESTROYED -> Lifecycle.State.DESTROYED
            parentState == Lifecycle.State.INITIALIZED -> Lifecycle.State.INITIALIZED
            parentState == Lifecycle.State.CREATED -> Lifecycle.State.CREATED
            isActive -> parentState
            else -> Lifecycle.State.STARTED
        })
    }

    fun destroy() {
        if (registry.currentState != Lifecycle.State.DESTROYED) {
            moveToState(Lifecycle.State.DESTROYED)
        }
    }

    private fun moveToState(target: Lifecycle.State) {
        if (
            target == Lifecycle.State.DESTROYED &&
            registry.currentState == Lifecycle.State.INITIALIZED
        ) {
            registry.currentState = Lifecycle.State.CREATED
        }
        registry.currentState = target
    }
}

@Composable
private fun BookshelfRailGroupMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    onBeforeSelectGroup: suspend () -> Unit,
    viewModel: BookshelfViewModel = koinViewModel()
) {
    val groupState by viewModel.groupSelectorState.collectAsStateWithLifecycle()
    val coroutineScope = rememberCoroutineScope()

    RoundDropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest
    ) { dismiss ->
        groupState.groups.forEachIndexed { groupIndex, group ->
            RoundDropdownMenuItem(
                text = group.groupName,
                onClick = {
                    coroutineScope.launch {
                        onBeforeSelectGroup()
                        viewModel.changeGroup(group.groupId)
                        dismiss()
                    }
                },
                trailingIcon = {
                    if (groupState.selectedGroupIndex == groupIndex) {
                        Icon(
                            Icons.Default.Check,
                            null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            )
        }
    }
}

@Composable
private fun NavigationIcon(
    destination: MainDestination,
    selected: Boolean,
    downloadBadgeCount: Int = 0,
    iconSize: androidx.compose.ui.unit.Dp = 40.dp,
    modifier: Modifier = Modifier
) {
    val customIconPath = destination.customIconPath
    val appearanceGateway = koinInject<AppearanceGateway>()
    val appearanceState by appearanceGateway.state.collectAsStateWithLifecycle()
    val spec = destination.iconSlot()?.let { appearanceState.activeProfile.iconSlots[it.key] }
    val iconModifier = modifier
        .size(iconSize)
        .then(
            if (spec?.backgroundColor != null) {
                Modifier.background(Color(spec.backgroundColor), RoundedCornerShape(8.dp))
            } else {
                Modifier
            }
        )
        .padding(((spec?.paddingPercent ?: 0) * 0.4f).dp)
        .scale((spec?.scale ?: 1f).coerceIn(0.5f, 1f))
    BadgedBox(
        badge = {
            if (destination == MainDestination.Downloads && downloadBadgeCount > 0) {
                Badge { AppText(downloadBadgeCount.coerceAtMost(99).toString()) }
            }
        },
    ) {
        if (customIconPath.isNotEmpty()) {
            if (customIconPath.startsWith("bundled://")) {
                Icon(
                    imageVector = io.legado.app.ui.widget.components.icon.BundledIconRegistry.getVector(
                        customIconPath.removePrefix("bundled://")
                    ),
                    contentDescription = null,
                    modifier = iconModifier,
                    tint = spec?.tintColor?.let(::Color) ?: LegadoTheme.colorScheme.primary,
                )
            } else {
                AsyncImage(
                    model = customIconPath,
                    contentDescription = null,
                    modifier = iconModifier,
                    colorFilter = spec?.tintColor?.let { ColorFilter.tint(Color(it)) },
                )
            }
        } else {
            val icon = AppIcons.mainDestination(destination, selected)
            AppIcon(
                icon,
                contentDescription = null,
                modifier = iconModifier,
                tint = spec?.tintColor?.let(::Color) ?: LegadoTheme.colorScheme.primary,
            )
        }
    }
}

private fun MainDestination.iconSlot(): IconSlot? = when (this) {
    MainDestination.Home -> IconSlot.NAV_HOME
    MainDestination.Bookshelf -> IconSlot.NAV_BOOKSHELF
    MainDestination.Explore -> IconSlot.NAV_EXPLORE
    MainDestination.Downloads -> null
    MainDestination.Workspace -> IconSlot.NAV_WORKSPACE
    MainDestination.My -> IconSlot.NAV_MY
}
