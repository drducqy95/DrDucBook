package io.legado.app.di

import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.core.qualifier.named
import io.legado.app.ui.book.source.hub.BookSourceHubViewModel
import io.legado.app.data.repository.SettingsRepository
import io.legado.app.domain.gateway.AiTextGateway
import io.legado.app.domain.gateway.DictionaryGateway
import io.legado.app.ui.about.AboutViewModel
import io.legado.app.ui.account.AccountViewModel
import io.legado.app.ui.ai.agent.AgentDashboardViewModel
import io.legado.app.ui.ai.agent.tools.CustomAgentToolManagerViewModel
import io.legado.app.ui.ai.chat.AiChatViewModel
import io.legado.app.ui.assetdelivery.AssetDeliveryViewModel
import io.legado.app.ui.authoring.ebook.EbookEditorViewModel
import io.legado.app.ui.authoring.ebook.EbookPreviewViewModel
import io.legado.app.ui.authoring.writing.WritingViewModel
import io.legado.app.ui.book.bookmark.AllBookmarkViewModel
import io.legado.app.ui.book.cache.manage.BookCacheManageViewModel
import io.legado.app.ui.book.changecover.ChangeCoverViewModel
import io.legado.app.ui.book.changesource.ChangeBookSourceComposeViewModel
import io.legado.app.ui.book.changesource.ChangeBookSourceViewModel
import io.legado.app.ui.book.changesource.ChangeChapterSourceViewModel
import io.legado.app.ui.book.explore.ExploreShowViewModel
import io.legado.app.ui.translation.revision.TranslationRevisionViewModel
import io.legado.app.ui.book.read.manga.MangaTranslationEditorViewModel
import io.legado.app.ui.book.source.health.SourceHealthViewModel
import io.legado.app.ui.browser.BrowserViewModel
import io.legado.app.ui.vbook.importer.VbookImportViewModel
import io.legado.app.ui.book.entity.EntityAnalyzerViewModel
import io.legado.app.ui.book.group.GroupViewModel
import io.legado.app.ui.book.import.local.ImportBookViewModel
import io.legado.app.ui.book.import.remote.RemoteBookViewModel
import io.legado.app.ui.book.import.remote.ServerConfigViewModel
import io.legado.app.ui.book.import.remote.ServersViewModel
import io.legado.app.ui.book.info.BookInfoViewModel
import io.legado.app.ui.book.info.edit.BookInfoEditViewModel
import io.legado.app.ui.book.manage.BookshelfManageScreenViewModel
import io.legado.app.ui.book.manga.ReadMangaViewModel
import io.legado.app.ui.book.read.ReadBookViewModel
import io.legado.app.ui.book.readRecord.ReadRecordOverviewViewModel
import io.legado.app.ui.book.readRecord.ReadRecordViewModel
import io.legado.app.ui.book.search.SearchViewModel
import io.legado.app.ui.book.searchContent.SearchContentViewModel
import io.legado.app.ui.book.toc.TocViewModel
import io.legado.app.ui.book.toc.rule.TxtTocRuleViewModel
import io.legado.app.ui.book.toc.rule.preview.TxtTocRulePreviewViewModel
import io.legado.app.ui.config.ai.AiConfigViewModel
import io.legado.app.ui.config.ai.AiModelEditViewModel
import io.legado.app.ui.config.ai.AiProviderEditViewModel
import io.legado.app.ui.ai.router.AiRouterViewModel
import io.legado.app.ui.config.ai.prompt.AiPromptEditorViewModel
import io.legado.app.ui.config.ai.summary.AiSummaryConfigViewModel
import io.legado.app.ui.config.translation.prompt.TranslationPromptConfigViewModel
import io.legado.app.ui.config.translation.dictionary.QuickDictionaryManagerViewModel
import io.legado.app.ui.config.translation.mlkit.MlKitModelsViewModel
import io.legado.app.ui.config.tts.TtsModelManagerViewModel
import io.legado.app.ui.config.tts.replace.TtsWordReplaceViewModel
import io.legado.app.ui.config.backupConfig.BackupConfigViewModel
import io.legado.app.ui.config.coverConfig.CoverAlbumManageViewModel
import io.legado.app.ui.config.coverConfig.CoverConfigViewModel
import io.legado.app.ui.config.downloadCacheConfig.DownloadCacheConfigViewModel
import io.legado.app.ui.config.otherConfig.OtherConfigViewModel
import io.legado.app.ui.config.readConfig.ReadConfigViewModel
import io.legado.app.ui.config.themeConfig.ThemeConfigViewModel
import io.legado.app.ui.config.themeManage.ThemeManageViewModel
import io.legado.app.ui.config.media.MediaPlayerConfigViewModel
import io.legado.app.ui.personalization.PersonalizationViewModel
import io.legado.app.ui.dict.DictViewModel
import io.legado.app.ui.dict.rule.DictRuleViewModel
import io.legado.app.ui.highlightTagRule.HighlightTagRuleViewModel
import io.legado.app.ui.main.MainRouteSearchContent
import io.legado.app.ui.main.MainViewModel
import io.legado.app.ui.workspace.WorkspaceViewModel
import io.legado.app.ui.game.GameViewModel
import io.legado.app.ui.translation.memory.StoryWikiViewModel
import io.legado.app.ui.translation.memory.BookStoryMemoryViewModel
import io.legado.app.ui.translation.batch.BatchTranslationViewModel
import io.legado.app.ui.audiobook.studio.AudiobookStudioViewModel
import io.legado.app.ui.main.bookshelf.BookshelfViewModel
import io.legado.app.ui.main.explore.ExploreViewModel
import io.legado.app.ui.main.home.HomeViewModel
import io.legado.app.ui.main.homepage.HomepageViewModel
import io.legado.app.ui.main.my.MyViewModel
import io.legado.app.ui.main.rss.RssViewModel
import io.legado.app.ui.media.player.MediaPlayerViewModel
import io.legado.app.ui.media.download.MediaDownloadsViewModel
import io.legado.app.ui.download.center.DownloadCenterViewModel
import io.legado.app.ui.media.audiobook.AudiobookImportViewModel
import io.legado.app.ui.book.audio.tts.TtsAudiobookViewModel
import io.legado.app.ui.quickdict.QuickDictionaryEditorViewModel
import io.legado.app.ui.replace.ReplaceEditRoute
import io.legado.app.ui.replace.ReplaceRuleViewModel
import io.legado.app.ui.replace.edit.ReplaceEditViewModel
import io.legado.app.ui.rss.article.RssArticlesViewModel
import io.legado.app.ui.rss.article.RssSortViewModel
import io.legado.app.ui.rss.favorites.RssFavoritesViewModel
import io.legado.app.ui.rss.read.ReadRssViewModel
import io.legado.app.ui.rss.source.manage.RssSourceViewModel
import io.legado.app.ui.rss.subscription.RuleSubViewModel
import io.legado.app.ui.tagGroupRule.TagGroupRuleViewModel

import org.koin.dsl.module

/**
 * ViewModel bindings loaded only in the main UI process (omitted in :tts_onnx).
 */
val appViewModelsModule = module {
    viewModelOf(::DictRuleViewModel)
    viewModel { io.legado.app.ui.assetdelivery.hf.HuggingFaceAssetViewModel(get()) }
    viewModelOf(::HighlightTagRuleViewModel)
    viewModelOf(::TagGroupRuleViewModel)
    viewModelOf(::DictViewModel)
    viewModelOf(::QuickDictionaryEditorViewModel)
    viewModelOf(::RssSourceViewModel)
    viewModelOf(::RssSortViewModel)
    viewModelOf(::RssArticlesViewModel)
    viewModelOf(::ReadRssViewModel)
    viewModelOf(::RssFavoritesViewModel)
    viewModelOf(::RuleSubViewModel)
    viewModelOf(::ReadRecordViewModel)
    viewModelOf(::ReadRecordOverviewViewModel)
    viewModelOf(::ExploreShowViewModel)
    viewModelOf(::MyViewModel)
    viewModelOf(::BookshelfViewModel)
    viewModelOf(::MainViewModel)
    viewModelOf(::WorkspaceViewModel)
    viewModelOf(::StoryWikiViewModel)
    viewModel { (bookUrl: String) ->
        BookStoryMemoryViewModel(
            bookUrl = bookUrl,
            storyMemoryUseCase = get(),
            storyIllustrationUseCase = get(),
            cachedChapterGateway = get(),
            aiProfileGateway = get(),
            translateChapterUseCase = get(),
            quickTranslationGateway = get(),
        )
    }
    viewModelOf(::HomeViewModel)
    viewModelOf(::HomepageViewModel)
    viewModelOf(::AboutViewModel)
    viewModelOf(::AccountViewModel)
    viewModel { (rawUri: String) ->
        AssetDeliveryViewModel(
            rawUri = rawUri,
            assetDeliveryUseCase = get(),
        )
    }
    viewModel { (bookUrl: String) ->
        EntityAnalyzerViewModel(
            bookUrl = bookUrl,
            analyzeDownloadedEntities = get(),
            importEntityCandidates = get(),
            enrichEntitiesWithAi = get(),
            translateChapterUseCase = get(),
            cachedChapterGateway = get(),
            quickTranslationGateway = get(),
        )
    }
    viewModelOf(::GroupViewModel)
    viewModelOf(::ReplaceRuleViewModel)
    viewModelOf(::AllBookmarkViewModel)
    viewModelOf(::TxtTocRuleViewModel)
    viewModel { TxtTocRulePreviewViewModel(app = get(), repository = get()) }
    viewModelOf(::OtherConfigViewModel)
    viewModelOf(::ReadConfigViewModel)
    viewModelOf(::CoverConfigViewModel)
    viewModelOf(::CoverAlbumManageViewModel)
    viewModelOf(::DownloadCacheConfigViewModel)
    viewModelOf(::ThemeConfigViewModel)
    viewModelOf(::ThemeManageViewModel)
    viewModelOf(::PersonalizationViewModel)
    viewModelOf(::BackupConfigViewModel)
    viewModel {
        AiConfigViewModel(
            aiProfileGateway = get(),
            rawAiTextGateway = get(named(RAW_AI_TEXT_GATEWAY)),
            aiRouterGateway = get(),
            apiKeySyncRepository = getOrNull(),
            accountAuthGateway = getOrNull(),
        )
    }
    viewModelOf(::AiRouterViewModel)
    viewModelOf(::AgentDashboardViewModel)
    viewModelOf(::CustomAgentToolManagerViewModel)
    viewModelOf(::AiPromptEditorViewModel)
    viewModelOf(::AiSummaryConfigViewModel)
    viewModelOf(::TranslationPromptConfigViewModel)
    viewModelOf(::QuickDictionaryManagerViewModel)
    viewModelOf(::MlKitModelsViewModel)
    viewModelOf(::TtsModelManagerViewModel)
    viewModelOf(::TtsWordReplaceViewModel)
    viewModelOf(::TranslationRevisionViewModel)
    viewModelOf(::MangaTranslationEditorViewModel)
    viewModelOf(::SourceHealthViewModel)
    viewModelOf(::BookSourceHubViewModel)
    viewModelOf(::VbookImportViewModel)
    viewModelOf(::BrowserViewModel)
    viewModelOf(::AiChatViewModel)
    viewModelOf(::WritingViewModel)
    viewModelOf(::EbookEditorViewModel)
    viewModelOf(::EbookPreviewViewModel)
    viewModelOf(::MediaPlayerViewModel)
    viewModelOf(::MediaPlayerConfigViewModel)
    viewModelOf(::MediaDownloadsViewModel)
    viewModelOf(::DownloadCenterViewModel)
    viewModelOf(::AudiobookImportViewModel)
    viewModelOf(::TtsAudiobookViewModel)
    viewModel { (providerId: String?) ->
        AiProviderEditViewModel(
            initialProviderId = providerId,
            aiProfileGateway = get(),
            aiRouterGateway = get(),
            aiTextGateway = get(),
        )
    }
    viewModel { (providerId: String?, modelProfileId: String?) ->
        AiModelEditViewModel(
            initialProviderId = providerId,
            initialModelProfileId = modelProfileId,
            aiProfileGateway = get(),
            aiTextGateway = get()
        )
    }
    viewModelOf(::TocViewModel)
    viewModelOf(::ImportBookViewModel)
    viewModelOf(::RemoteBookViewModel)
    viewModelOf(::ServerConfigViewModel)
    viewModelOf(::ServersViewModel)
    viewModelOf(::BookInfoViewModel)
    viewModelOf(::BookInfoEditViewModel)
    viewModelOf(::BatchTranslationViewModel)
    viewModelOf(::AudiobookStudioViewModel)
    viewModel { GameViewModel(get()) }
    viewModelOf(::ReadMangaViewModel)
    viewModel {
        ReadBookViewModel(
            application = get(),
            getReadingProgressUseCase = get(),
            uploadReadingProgressUseCase = get(),
            translateChapterUseCase = get(),
            readSettingsRepository = get(),
            readBookStyleConfigRepository = get(),
            readAloudSettingsRepository = get(),
            localPreferencesRepository = get(),
            highlightRuleRepository = get(),
            uploadRepository = get(),
            changeBookSourceUseCase = get(),
            generateChapterSummaryUseCase = get(),
            cleanSelectedTextUseCase = get(),
            aiTextFactoryUseCase = get(),
            saveBookContentProcessUseCase = get(),
            bookContentProcessGateway = get(),
            aiArtifactGateway = get(),
            aiPromptPresetGateway = get(),
            aiProfileGateway = get(),
            aiRouterGateway = get(),
            dictionaryGateway = get(),
            quickDictionaryGateway = get(),
            quickTranslationGateway = get(),
            accountEntitlementUseCase = get(),
            translationCacheGateway = get(),
            translationStoryMemoryUseCase = get(),
        )
    }
    viewModelOf(::ChangeCoverViewModel)
    viewModelOf(::ChangeBookSourceComposeViewModel)
    viewModelOf(::ChangeBookSourceViewModel)
    viewModelOf(::ChangeChapterSourceViewModel)
    viewModelOf(::ExploreViewModel)
    viewModelOf(::RssViewModel)
    viewModelOf(::SearchViewModel)
    viewModelOf(::BookCacheManageViewModel)
    viewModel {
        BookshelfManageScreenViewModel(
            application = get(),
            bookRepository = get(),
            bookGroupRepository = get(),
            searchRepository = get(),
            bookshelfManageScreenConfig = get(),
            batchCacheDownloadUseCase = get(),
            cacheBookChaptersUseCase = get(),
            changeBookSourceUseCase = get(),
            clearBookCacheUseCase = get(),
            deleteBooksUseCase = get(),
            updateBooksGroupUseCase = get()
        )
    }

    viewModel { (route: ReplaceEditRoute) ->
        ReplaceEditViewModel(
            app = get(),
            replaceRuleDao = get(),
            route = route
        )
    }

    viewModel { (route: MainRouteSearchContent) ->
        SearchContentViewModel(
            bookUrl = route.bookUrl,
            initialSearchWord = route.searchWord,
            searchResultIndex = route.searchResultIndex,
            bookRepository = get(),
            searchContentRepository = get()
        )
    }

    viewModel { io.legado.app.ui.drive.DriveLibraryViewModel(get(), get(), get(), get()) }
}
