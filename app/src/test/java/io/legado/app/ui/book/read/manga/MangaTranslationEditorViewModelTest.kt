package io.legado.app.ui.book.read.manga

import io.legado.app.domain.manga.MangaBubbleRegion
import io.legado.app.domain.manga.MangaOverlayStyle
import io.legado.app.domain.manga.MangaRect
import io.legado.app.domain.manga.MangaTranslationResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class MangaTranslationEditorViewModelTest {

    private lateinit var viewModel: MangaTranslationEditorViewModel

    private val sampleRegion = MangaBubbleRegion(
        id = "test-region-1",
        blockIds = listOf("blk-1"),
        sourceText = "こんにちは",
        boundingBox = MangaRect(100, 200, 300, 400),
        readingOrder = 2,
        userAdjustedOrder = null,
    )

    private val sampleResult = MangaTranslationResult(
        region = sampleRegion,
        translatedText = "Xin chào",
        style = MangaOverlayStyle(
            textSizeSp = 16f,
            textColor = 0xFF111111L,
            backgroundColor = 0xEFFFFFFF,
        ),
        userEdited = false,
        dependencyHash = "hash123",
    )

    @Before
    fun setUp() {
        viewModel = MangaTranslationEditorViewModel()
    }

    @Test
    fun loadSetsStateCorrectly() {
        viewModel.onIntent(MangaTranslationEditorIntent.Load(sampleResult))
        val state = viewModel.uiState.value

        assertTrue(state.visible)
        assertEquals("こんにちは", state.sourceText)
        assertEquals("Xin chào", state.translatedText)
        assertEquals(16f, state.fontSizeSp, 0.01f)
        assertEquals(2, state.order)
        assertEquals(0, state.offsetX)
        assertEquals(0, state.offsetY)
    }

    @Test
    fun nudgePositionUpdatesOffsetAndSavesUpdatedBounds() = runBlocking {
        viewModel.onIntent(MangaTranslationEditorIntent.Load(sampleResult))
        viewModel.onIntent(MangaTranslationEditorIntent.NudgePosition(15, -20))

        assertEquals(15, viewModel.uiState.value.offsetX)
        assertEquals(-20, viewModel.uiState.value.offsetY)

        val effects = mutableListOf<MangaTranslationEditorEffect>()
        val job = launch(Dispatchers.Unconfined) {
            viewModel.effects.collect { effects.add(it) }
        }

        viewModel.onIntent(MangaTranslationEditorIntent.Save)

        assertTrue(effects.isNotEmpty())
        val effect = effects.first()
        assertTrue(effect is MangaTranslationEditorEffect.Saved)
        val saved = (effect as MangaTranslationEditorEffect.Saved).result

        assertEquals(MangaRect(115, 180, 315, 380), saved.region.boundingBox)
        assertTrue(saved.userEdited)
        assertFalse(viewModel.uiState.value.visible)

        job.cancel()
    }

    @Test
    fun deleteEmitsDeletedEffectAndHidesSheet() = runBlocking {
        viewModel.onIntent(MangaTranslationEditorIntent.Load(sampleResult))

        val effects = mutableListOf<MangaTranslationEditorEffect>()
        val job = launch(Dispatchers.Unconfined) {
            viewModel.effects.collect { effects.add(it) }
        }

        viewModel.onIntent(MangaTranslationEditorIntent.Delete)

        assertTrue(effects.isNotEmpty())
        val effect = effects.first()
        assertTrue(effect is MangaTranslationEditorEffect.Deleted)
        assertEquals("test-region-1", (effect as MangaTranslationEditorEffect.Deleted).regionId)
        assertFalse(viewModel.uiState.value.visible)

        job.cancel()
    }

    @Test
    fun changeOrderUpdatesOrder() {
        viewModel.onIntent(MangaTranslationEditorIntent.Load(sampleResult))
        viewModel.onIntent(MangaTranslationEditorIntent.ChangeOrder(1))
        assertEquals(3, viewModel.uiState.value.order)

        viewModel.onIntent(MangaTranslationEditorIntent.ChangeOrder(-5))
        assertEquals(0, viewModel.uiState.value.order)
    }
}
