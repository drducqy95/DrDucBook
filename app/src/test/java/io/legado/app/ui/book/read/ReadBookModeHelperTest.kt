package io.legado.app.ui.book.read

import android.app.Application
import io.legado.app.domain.model.TranslationConstants
import io.legado.app.domain.model.ReaderContentMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35])
class ReadBookModeHelperTest {

    @Test
    fun mapsTranslationProvidersToReaderContentModes() {
        assertEquals(ReaderContentMode.GOOGLE, resolveProviderReaderContentMode(TranslationConstants.PROVIDER_GOOGLE))
        assertEquals(ReaderContentMode.ML_KIT, resolveProviderReaderContentMode(TranslationConstants.PROVIDER_ML_KIT))
        assertEquals(ReaderContentMode.QUICK_TRANSLATOR, resolveProviderReaderContentMode(TranslationConstants.PROVIDER_QUICK_TRANSLATOR))
        assertEquals(ReaderContentMode.LOCAL_AI, resolveProviderReaderContentMode(TranslationConstants.PROVIDER_LOCAL_AI))
        assertEquals(ReaderContentMode.NMT, resolveProviderReaderContentMode(TranslationConstants.PROVIDER_NMT))
        assertEquals(ReaderContentMode.VBOOK_TRANSLATOR, resolveProviderReaderContentMode(TranslationConstants.PROVIDER_VBOOK_TRANSLATOR))
        assertEquals(ReaderContentMode.AI, resolveProviderReaderContentMode("unknown_llm"))
    }

    @Test
    fun resolvesAvailableModesForVietnameseAndForeignBooks() {
        assertEquals(
            listOf(ReaderContentMode.RAW, ReaderContentMode.REWRITE),
            resolveAvailableReaderContentModes(
                isVietnamese = true,
                llmProvider = TranslationConstants.PROVIDER_LOCAL_AI,
                hasInstalledVbookTranslator = true,
            ),
        )
        assertEquals(
            listOf(
                ReaderContentMode.RAW,
                ReaderContentMode.TRANSLATION,
                ReaderContentMode.HAN_VIET,
                ReaderContentMode.QUICK_TRANSLATOR,
                ReaderContentMode.LOCAL_AI,
                ReaderContentMode.VBOOK_TRANSLATOR,
            ),
            resolveAvailableReaderContentModes(
                isVietnamese = false,
                llmProvider = TranslationConstants.PROVIDER_LOCAL_AI,
                hasInstalledVbookTranslator = true,
            ),
        )
        assertEquals(
            listOf(
                ReaderContentMode.RAW,
                ReaderContentMode.TRANSLATION,
                ReaderContentMode.HAN_VIET,
                ReaderContentMode.QUICK_TRANSLATOR,
            ),
            resolveAvailableReaderContentModes(
                isVietnamese = false,
                llmProvider = TranslationConstants.PROVIDER_QUICK_TRANSLATOR,
                hasInstalledVbookTranslator = false,
            ),
        )
    }

    @Test
    fun checksLuminanceSearchIndexAndHttpTtsImportUris() {
        assertTrue(isReadBgLightColor(0xFFC5B098.toInt()))
        assertFalse(isReadBgLightColor(0xFF121212.toInt()))

        assertEquals(0, (-1).coerceSearchResultIndex(0))
        assertEquals(0, (-2).coerceSearchResultIndex(5))
        assertEquals(4, 99.coerceSearchResultIndex(5))
        assertEquals(2, 2.coerceSearchResultIndex(5))

        assertTrue("legado://import/httpTTS?src=https://example.com/tts.json".isHttpTtsImportUri())
        assertTrue("yuedu://import/httptts?src=https://example.com/tts.json".isHttpTtsImportUri())
        assertFalse("legado://import/bookSource?src=https://example.com/src.json".isHttpTtsImportUri())
        assertFalse("https://example.com/httpTTS".isHttpTtsImportUri())
    }
}
