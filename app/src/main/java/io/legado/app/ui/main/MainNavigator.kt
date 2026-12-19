package io.legado.app.ui.main

import android.app.Activity
import android.content.Intent
import androidx.navigation3.runtime.NavKey
import io.legado.app.ui.rss.article.MainRouteRssSort
import io.legado.app.ui.rss.read.MainRouteRssRead
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

object MainNavigator {

    var backNavigationInProgress = false
        private set
    private val navigationScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var backNavigationResetJob: Job? = null

    fun initialBackStack(route: NavKey): List<NavKey> = when (route) {
        is MainRouteBrowser -> listOf(MainRouteHome, route)
        else -> listOf(route)
    }

    fun navigateToRoute(backStack: MutableList<NavKey>, route: NavKey) {
        val currentRoute = backStack.lastOrNull()
        if (currentRoute == route) return

        when (route) {
            MainRouteHome -> {
                backStack.clear()
                backStack.add(MainRouteHome)
            }

            MainRouteSettings -> {
                if (currentRoute == MainRouteHome) {
                    backStack.add(MainRouteSettings)
                } else {
                    backStack.clear()
                    backStack.add(MainRouteHome)
                    backStack.add(MainRouteSettings)
                }
            }

            MainRouteAiChat -> {
                if (currentRoute == MainRouteSettingsAi || currentRoute == MainRouteHome) {
                    backStack.add(route)
                } else {
                    backStack.clear()
                    backStack.add(MainRouteHome)
                    backStack.add(MainRouteSettings)
                    backStack.add(MainRouteSettingsAi)
                    backStack.add(route)
                }
            }

            MainRouteSettingsAiRouter -> navigateToRoute(backStack, MainRouteAiRouter)

            MainRouteAiAgentDashboard,
            MainRouteAiCustomTools,
            MainRouteAiRouter -> {
                if (
                    currentRoute == MainRouteHome ||
                    currentRoute == MainRouteSettingsAi ||
                    currentRoute == MainRouteAiAgentDashboard
                ) {
                    backStack.add(route)
                } else {
                    backStack.clear()
                    backStack.add(MainRouteHome)
                    backStack.add(route)
                }
            }

            MainRouteSettingsOther,
            MainRouteSettingsRead,
            MainRouteSettingsCover,
            MainRouteSettingsTheme,
            MainRouteSettingsBackup,
            MainRouteSettingsAccount,
            MainRouteSettingsAi,
            is MainRouteSettingsAiProviderEdit,
            is MainRouteSettingsAiModelEdit,
            MainRouteSettingsAiSummary,
            MainRouteSettingsAiPrompts,
            MainRouteSettingsCustomTheme,
            MainRouteSettingsThemeManage,
            MainRouteSettingsDownloadCache,
            MainRouteSettingsTranslation,
            MainRouteSettingsTranslationPrompts,
            is MainRouteSettingsHuggingFaceAssets,
            MainRouteSettingsMlKitModels,
            MainRouteVbookImport,
            is MainRouteSourceHealth -> {
                if (
                    currentRoute is MainRouteReadBook ||
                    currentRoute is MainRouteBookInfo ||
                    currentRoute == MainRouteAiChat ||
                    currentRoute == MainRouteSettings
                ) {
                    if (currentRoute != route) {
                        backStack.add(route)
                    }
                } else {
                    backStack.clear()
                    backStack.add(MainRouteHome)
                    backStack.add(MainRouteSettings)
                    backStack.add(route)
                }
            }

            MainRouteImportLocal,
            MainRouteImportRemote,
            is MainRouteCache,
            MainRouteBookCacheManage,
            is MainRouteReadBook,
            MainRouteMediaDownloads,
            MainRouteAudiobookImport -> {
                if (
                    currentRoute == MainRouteHome ||
                    currentRoute is MainRouteBookInfo
                ) {
                    backStack.add(route)
                } else {
                    backStack.clear()
                    backStack.add(MainRouteHome)
                    backStack.add(route)
                }
            }

            is MainRouteMediaPlayer -> {
                backStack.removeAll { it is MainRouteBrowser }
                val mediaCurrentRoute = backStack.lastOrNull()
                if (
                    mediaCurrentRoute == MainRouteHome ||
                    mediaCurrentRoute is MainRouteBookInfo ||
                    mediaCurrentRoute is MainRouteExploreShow
                ) {
                    backStack.add(route)
                } else {
                    backStack.clear()
                    backStack.add(MainRouteHome)
                    backStack.add(route)
                }
            }

            is MainRouteBrowser -> {
                backStack.add(route)
            }

            is MainRouteAssetDelivery -> {
                backStack.add(route)
            }

            is MainRouteTtsAudiobook -> {
                backStack.add(route)
            }

            is MainRouteSearchContent -> {
                backStack.add(route)
            }

            is MainRouteEntityAnalyzer -> {
                backStack.add(route)
            }

            MainRouteSettingsTtsWordReplace,
            MainRouteSettingsTtsModels,
            is MainRouteTranslationRevision -> {
                backStack.add(route)
            }

            is MainRouteSearch -> {
                if (
                    currentRoute == MainRouteHome ||
                    currentRoute is MainRouteBookInfo ||
                    currentRoute is MainRouteExploreShow ||
                    currentRoute is MainRouteSearch
                ) {
                    backStack.add(route)
                } else {
                    backStack.clear()
                    backStack.add(MainRouteHome)
                    backStack.add(route)
                }
            }

            is MainRouteBookInfo -> {
                if (
                    currentRoute == MainRouteHome ||
                    currentRoute is MainRouteSearch ||
                    currentRoute is MainRouteExploreShow ||
                    currentRoute is MainRouteBookInfo
                ) {
                    backStack.add(route)
                } else {
                    backStack.clear()
                    backStack.add(MainRouteHome)
                    backStack.add(route)
                }
            }

            is MainRouteQuickDictionaryManager -> {
                if (
                    currentRoute == MainRouteHome ||
                    currentRoute is MainRouteBookInfo ||
                    currentRoute is MainRouteExploreShow ||
                    currentRoute is MainRouteQuickDictionaryManager
                ) {
                    backStack.add(route)
                } else {
                    backStack.clear()
                    backStack.add(MainRouteHome)
                    backStack.add(route)
                }
            }

            is MainRouteExploreShow -> {
                if (
                    currentRoute == MainRouteHome ||
                    currentRoute is MainRouteBookInfo ||
                    currentRoute is MainRouteSearch ||
                    currentRoute is MainRouteExploreShow
                ) {
                    backStack.add(route)
                } else {
                    backStack.clear()
                    backStack.add(MainRouteHome)
                    backStack.add(route)
                }
            }

            is MainRouteRssSort -> {
                if (
                    currentRoute == MainRouteHome ||
                    currentRoute is MainRouteRssSort ||
                    currentRoute is MainRouteRssRead
                ) {
                    backStack.add(route)
                } else {
                    backStack.clear()
                    backStack.add(MainRouteHome)
                    backStack.add(route)
                }
            }

            is MainRouteRssRead -> {
                if (
                    currentRoute == MainRouteHome ||
                    currentRoute is MainRouteRssSort ||
                    currentRoute is MainRouteRssRead
                ) {
                    backStack.add(route)
                } else {
                    backStack.clear()
                    backStack.add(MainRouteHome)
                    backStack.add(route)
                }
            }

            MainRouteRssFavorites,
            MainRouteRuleSub -> {
                if (currentRoute == MainRouteHome) {
                    backStack.add(route)
                } else {
                    backStack.clear()
                    backStack.add(MainRouteHome)
                    backStack.add(route)
                }
            }

            MainRouteHighlightTagRule,
            MainRouteReadRecord,
            MainRouteWriting,
            MainRouteEbookEditor,
            MainRouteRss -> {
                if (currentRoute == MainRouteHome) {
                    backStack.add(route)
                } else {
                    backStack.clear()
                    backStack.add(MainRouteHome)
                    backStack.add(route)
                }
            }

            is MainRouteStoryWiki -> {
                if (currentRoute == MainRouteHome) {
                    backStack.add(route)
                } else {
                    backStack.clear()
                    backStack.add(MainRouteHome)
                    backStack.add(route)
                }
            }

            is MainRouteEbookPreview -> backStack.add(route)

            MainRouteBookSourceHub -> {
                if (currentRoute == MainRouteHome) {
                    backStack.add(route)
                } else {
                    backStack.clear()
                    backStack.add(MainRouteHome)
                    backStack.add(route)
                }
            }

            MainRouteAbout -> {
                if (currentRoute == MainRouteHome) {
                    backStack.add(route)
                } else {
                    backStack.clear()
                    backStack.add(MainRouteHome)
                    backStack.add(route)
                }
            }

            MainRouteReadRecordOverview -> {
                if (currentRoute == MainRouteHome || currentRoute == MainRouteReadRecord) {
                    backStack.add(route)
                } else {
                    backStack.clear()
                    backStack.add(MainRouteHome)
                    backStack.add(route)
                }
            }

            else -> {
                backStack.add(route)
            }
        }
    }

    fun navigateBack(activity: Activity, backStack: MutableList<NavKey>) {
        if (backNavigationInProgress) {
            return
        }
        if (backStack.size > 1) {
            backNavigationInProgress = true
            backStack.removeLastOrNull()
        } else {
            activity.finish()
        }
    }

    fun onBackStackChanged() {
        backNavigationResetJob?.cancel()
        backNavigationResetJob = navigationScope.launch {
            delay(500)
            backNavigationInProgress = false
        }
    }

    fun resolveStartRoute(intent: Intent?): NavKey {
        val route = intent?.getStringExtra(MainIntent.EXTRA_START_ROUTE)
        resolveRssStartRoute(route, intent)?.let { return it }
        return resolveStartRoute(route, intent)
    }

    private fun resolveRssStartRoute(route: String?, intent: Intent?): NavKey? {
        return when (route) {
            MainRouteConst.ROUTE_RSS_SORT -> {
                val sourceUrl = intent?.getStringExtra(MainIntent.EXTRA_RSS_SOURCE_URL)
                if (sourceUrl.isNullOrBlank()) {
                    null
                } else {
                    MainRouteRssSort(
                        sourceUrl = sourceUrl,
                        sortUrl = intent.getStringExtra(MainIntent.EXTRA_RSS_SORT_URL),
                        key = intent.getStringExtra(MainIntent.EXTRA_RSS_KEY)
                    )
                }
            }

            MainRouteConst.ROUTE_RSS_READ -> {
                val origin = intent?.getStringExtra(MainIntent.EXTRA_RSS_READ_ORIGIN)
                if (origin.isNullOrBlank()) {
                    null
                } else {
                    MainRouteRssRead(
                        title = intent.getStringExtra(MainIntent.EXTRA_RSS_READ_TITLE),
                        origin = origin,
                        link = intent.getStringExtra(MainIntent.EXTRA_RSS_READ_LINK),
                        openUrl = intent.getStringExtra(MainIntent.EXTRA_RSS_READ_OPEN_URL)
                    )
                }
            }

            MainRouteConst.ROUTE_RSS_FAVORITES -> MainRouteRssFavorites

            MainRouteConst.ROUTE_RULE_SUB -> MainRouteRuleSub

            else -> null
        }
    }

    private fun resolveStartRoute(route: String?, intent: Intent?): MainRoute {
        return when (route) {
            MainRouteConst.ROUTE_MAIN -> MainRouteHome
            MainRouteConst.ROUTE_DOWNLOADS -> MainRouteDownloads
            MainRouteConst.ROUTE_SETTINGS -> MainRouteSettings
            MainRouteConst.ROUTE_SETTINGS_OTHER -> MainRouteSettingsOther
            MainRouteConst.ROUTE_SETTINGS_READ -> MainRouteSettingsRead
            MainRouteConst.ROUTE_SETTINGS_TTS_MODELS -> MainRouteSettingsTtsModels
            MainRouteConst.ROUTE_SETTINGS_TTS_WORD_REPLACE -> MainRouteSettingsTtsWordReplace
            MainRouteConst.ROUTE_SETTINGS_COVER -> MainRouteSettingsCover
            MainRouteConst.ROUTE_SETTINGS_THEME -> MainRouteSettingsTheme
            MainRouteConst.ROUTE_SETTINGS_BACKUP -> MainRouteSettingsBackup
            MainRouteConst.ROUTE_SETTINGS_ACCOUNT -> MainRouteSettingsAccount
            MainRouteConst.ROUTE_ASSET_DELIVERY -> intent?.getStringExtra(MainIntent.EXTRA_ASSET_URI)
                ?.takeIf { it.isNotBlank() }
                ?.let(::MainRouteAssetDelivery)
                ?: MainRouteHome
            MainRouteConst.ROUTE_SETTINGS_AI -> MainRouteSettingsAi
            MainRouteConst.ROUTE_SETTINGS_AI_ROUTER,
            MainRouteConst.ROUTE_AI_ROUTER -> MainRouteAiRouter
            MainRouteConst.ROUTE_AI_CHAT -> MainRouteAiChat
            MainRouteConst.ROUTE_AI_AGENT_DASHBOARD -> MainRouteAiAgentDashboard
            MainRouteConst.ROUTE_AI_CUSTOM_TOOLS -> MainRouteAiCustomTools
            MainRouteConst.ROUTE_WRITING -> MainRouteWriting
            MainRouteConst.ROUTE_EBOOK_EDITOR -> MainRouteEbookEditor
            MainRouteConst.ROUTE_RSS -> MainRouteRss
            MainRouteConst.ROUTE_STORY_WIKI -> MainRouteStoryWiki(
                bookUrl = intent?.getStringExtra(MainIntent.EXTRA_BOOK_URL)
            )
            MainRouteConst.ROUTE_SETTINGS_CUSTOM_THEME -> MainRouteSettingsCustomTheme
            MainRouteConst.ROUTE_SETTINGS_DOWNLOAD_CACHE -> MainRouteSettingsDownloadCache
            MainRouteConst.ROUTE_SETTINGS_TRANSLATION -> MainRouteSettingsTranslation
            MainRouteConst.ROUTE_SETTINGS_HUGGING_FACE_ASSETS -> MainRouteSettingsHuggingFaceAssets(
                initialCategory = intent?.getStringExtra("initial_category")
            )
            MainRouteConst.ROUTE_SETTINGS_MLKIT_MODELS -> MainRouteSettingsMlKitModels
            MainRouteConst.ROUTE_VBOOK_IMPORT -> MainRouteVbookImport
            MainRouteConst.ROUTE_SOURCE_HEALTH -> MainRouteSourceHealth(
                sourceUrl = intent?.getStringExtra(MainIntent.EXTRA_SOURCE_URL)
            )
            MainRouteConst.ROUTE_BROWSER -> MainRouteBrowser(
                url = intent?.getStringExtra(MainIntent.EXTRA_BROWSER_URL)
            )
            MainRouteConst.ROUTE_IMPORT_LOCAL -> MainRouteImportLocal
            MainRouteConst.ROUTE_IMPORT_REMOTE -> MainRouteImportRemote
            MainRouteConst.ROUTE_CACHE -> MainRouteCache(
                intent?.getLongExtra(
                    MainIntent.EXTRA_CACHE_GROUP_ID,
                    -1L
                ) ?: -1L
            )

            MainRouteConst.ROUTE_BOOK_CACHE_MANAGE -> MainRouteBookCacheManage
            MainRouteConst.ROUTE_READ_BOOK -> MainRouteReadBook(
                bookUrl = intent?.getStringExtra(MainIntent.EXTRA_BOOK_URL),
                readAloud = intent?.getBooleanExtra(MainIntent.EXTRA_READ_ALOUD, false) == true,
                inBookshelf = intent?.getBooleanExtra(MainIntent.EXTRA_IN_BOOKSHELF, true) != false,
                chapterChanged = intent?.getBooleanExtra(
                    MainIntent.EXTRA_CHAPTER_CHANGED,
                    false
                ) == true,
            )
            MainRouteConst.ROUTE_MEDIA_PLAYER -> intent
                ?.getStringExtra(MainIntent.EXTRA_BOOK_URL)
                ?.takeIf { it.isNotBlank() }
                ?.let { bookUrl ->
                    MainRouteMediaPlayer(
                        bookUrl = bookUrl,
                        chapterIndex = intent.getIntExtra(
                            MainIntent.EXTRA_CHAPTER_INDEX,
                            -1,
                        ).takeIf { it >= 0 },
                    )
                } ?: MainRouteHome
            MainRouteConst.ROUTE_MEDIA_DOWNLOADS -> MainRouteMediaDownloads
            MainRouteConst.ROUTE_AUDIOBOOK_IMPORT -> MainRouteAudiobookImport
            MainRouteConst.ROUTE_SEARCH -> MainRouteSearch(
                key = intent?.getStringExtra(MainIntent.EXTRA_SEARCH_KEY),
                scopeRaw = intent?.getStringExtra(MainIntent.EXTRA_SEARCH_SCOPE)
            )

            MainRouteConst.ROUTE_BOOK_INFO -> intent?.getStringExtra(MainIntent.EXTRA_BOOK_URL)
                ?.takeIf { it.isNotBlank() }
                ?.let { bookUrl ->
                    MainRouteBookInfo(
                        name = intent.getStringExtra(MainIntent.EXTRA_BOOK_NAME),
                        author = intent.getStringExtra(MainIntent.EXTRA_BOOK_AUTHOR),
                        bookUrl = bookUrl,
                        origin = intent.getStringExtra(MainIntent.EXTRA_BOOK_ORIGIN),
                        coverPath = intent.getStringExtra(MainIntent.EXTRA_BOOK_COVER)
                    )
                } ?: MainRouteHome

            MainRouteConst.ROUTE_EXPLORE_SHOW -> intent?.getStringExtra(MainIntent.EXTRA_SOURCE_URL)
                ?.takeIf { it.isNotBlank() }
                ?.let { sourceUrl ->
                    MainRouteExploreShow(
                        title = intent.getStringExtra(MainIntent.EXTRA_EXPLORE_NAME),
                        sourceUrl = sourceUrl,
                        exploreUrl = intent.getStringExtra(MainIntent.EXTRA_EXPLORE_URL),
                    )
                } ?: MainRouteHome

            MainRouteConst.ROUTE_ABOUT -> MainRouteAbout
            MainRouteConst.ROUTE_BOOK_SOURCE_HUB -> MainRouteBookSourceHub

            else -> MainRouteHome
        }
    }
}
