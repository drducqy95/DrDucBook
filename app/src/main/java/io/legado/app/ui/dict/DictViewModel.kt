package io.legado.app.ui.dict

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.legado.app.help.dict.DictAudioPronouncer
import io.legado.app.help.dict.DictdManager
import io.legado.app.help.dict.DictLookupResult
import io.legado.app.help.dict.HanVietCharacterHelper
import io.legado.app.data.repository.DictRuleRepository
import io.legado.app.data.repository.BookRepository
import io.legado.app.domain.gateway.DictionaryGateway
import io.legado.app.domain.gateway.QuickDictionaryGateway
import io.legado.app.domain.gateway.QuickTranslationGateway
import io.legado.app.domain.model.QUICK_DICTIONARY_IGNORE_TARGET
import io.legado.app.domain.model.QuickDictionaryType
import io.legado.app.domain.model.toQuickPhoneticPair
import io.legado.app.domain.model.toQuickTranslationPair
import com.drducbook.app.R
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class DictViewModel(
    private val dictRuleRepository: DictRuleRepository,
    private val bookRepository: BookRepository,
    private val dictionaryGateway: DictionaryGateway,
    private val quickDictionaryGateway: QuickDictionaryGateway,
    private val quickTranslationGateway: QuickTranslationGateway,
) : ViewModel() {

    private val _uiState = MutableStateFlow(DictUiState())
    val uiState = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<DictEffect>(extraBufferCapacity = 16)
    val effects = _effects.asSharedFlow()

    private var dictRules: List<io.legado.app.data.entities.DictRule> = emptyList()
    private val onlineRuleMap = mutableMapOf<Int, io.legado.app.data.entities.DictRule>()
    private var dictJob: Job? = null

    fun onIntent(intent: DictIntent) {
        when (intent) {
            is DictIntent.Load -> load(intent.word, intent.bookUrl)
            is DictIntent.SelectRule -> selectRule(intent.index)
            is DictIntent.Pronounce -> DictAudioPronouncer.pronounce(_uiState.value.word)
        }
    }

    private data class DictLoadBundle(
        val rules: List<io.legado.app.data.entities.DictRule>,
        val quickLookup: QuickLookupUiState,
        val offlineResults: List<DictLookupResult>,
        val hanDetail: String?,
    )

    private fun load(word: String, bookUrl: String?) {
        dictJob?.cancel()
        val query = word.trim()
        _uiState.value = DictUiState(
            word = query,
            emptyReason = if (query.isBlank()) DictEmptyReason.BlankWord else null,
        )
        if (query.isBlank()) return

        viewModelScope.launch {
            val bundle = withContext(Dispatchers.IO) {
                DictdManager.ensureIndexed()
                val off = DictdManager.lookup(query)
                val han = if (query.any { it.code in 0x4E00..0x9FFF || it.code in 0x3400..0x4DBF }) {
                    HanVietCharacterHelper.fetchHanCharacterDetails(query)
                } else null
                val rules = dictRuleRepository.getEnabled()
                val ql = loadQuickLookup(query, bookUrl)
                DictLoadBundle(rules, ql, off, han)
            }
            dictRules = bundle.rules
            onlineRuleMap.clear()

            val locale = DictAudioPronouncer.detectLocale(query)
            val isChinese = locale == java.util.Locale.CHINESE
            val isEnglish = locale == java.util.Locale.US

            val sortedRules = bundle.rules.sortedBy { rule ->
                when {
                    isChinese -> when {
                        rule.name.contains("Hán Việt") -> 0
                        rule.name.contains("百度") -> 1
                        rule.name.contains("VDict") -> 2
                        else -> 3
                    }
                    isEnglish -> when {
                        rule.name.contains("Anh - Việt") -> 0
                        rule.name.contains("海词") -> 1
                        rule.name.contains("VDict") -> 2
                        else -> 3
                    }
                    else -> when {
                        rule.name.contains("Tiếng Việt") -> 0
                        rule.name.contains("VDict") -> 1
                        rule.name.contains("Hán Việt") -> 2
                        rule.name.contains("Anh - Việt") -> 3
                        else -> 4
                    }
                }
            }

            val tabRules = mutableListOf<DictRuleUi>()
            val tabPages = mutableListOf<DictPageUiState>()

            if (isChinese) {
                // 1. Han Viet character details (if available for single char)
                if (!bundle.hanDetail.isNullOrBlank()) {
                    tabRules.add(DictRuleUi(name = "Hán Việt"))
                    tabPages.add(DictPageUiState(htmlContent = bundle.hanDetail))
                }

                // 2. Quick Translator (always available offline)
                tabRules.add(DictRuleUi(nameRes = R.string.dict_quick_translator))
                tabPages.add(DictPageUiState(quickLookup = bundle.quickLookup))

                // 3. Offline dictionaries (StarDict, SPDict, Wikipedia)
                for (res in bundle.offlineResults) {
                    tabRules.add(DictRuleUi(name = res.title))
                    tabPages.add(DictPageUiState(htmlContent = res.formattedHtml))
                }

                // 4. Online rules
                for (rule in sortedRules) {
                    val tabIdx = tabRules.size
                    onlineRuleMap[tabIdx] = rule
                    tabRules.add(DictRuleUi(name = rule.name))
                    tabPages.add(DictPageUiState())
                }
            } else {
                // 1. Offline dictionaries (SPDict Anh-Việt, Wikipedia) with instant results
                for (res in bundle.offlineResults) {
                    tabRules.add(DictRuleUi(name = res.title))
                    tabPages.add(DictPageUiState(htmlContent = res.formattedHtml))
                }

                // 2. Quick Translator (always available offline with immediate translation)
                tabRules.add(DictRuleUi(nameRes = R.string.dict_quick_translator))
                tabPages.add(DictPageUiState(quickLookup = bundle.quickLookup))

                // 3. Online rules
                for (rule in sortedRules) {
                    val tabIdx = tabRules.size
                    onlineRuleMap[tabIdx] = rule
                    tabRules.add(DictRuleUi(name = rule.name))
                    tabPages.add(DictPageUiState())
                }

                // 4. Han Viet character details (if available)
                if (!bundle.hanDetail.isNullOrBlank()) {
                    tabRules.add(DictRuleUi(name = "Hán Việt"))
                    tabPages.add(DictPageUiState(htmlContent = bundle.hanDetail))
                }
            }

            val phonetic = bundle.offlineResults.firstOrNull { !it.phonetic.isNullOrBlank() }?.phonetic

            _uiState.update { state ->
                state.copy(
                    rules = tabRules.toImmutableList(),
                    pages = tabPages.toImmutableList(),
                    phonetic = phonetic,
                    emptyReason = if (tabPages.isEmpty()) DictEmptyReason.NoResult else null,
                )
            }

            val firstOnlineRule = onlineRuleMap[0]
            if (firstOnlineRule != null && tabPages.isNotEmpty() && tabPages[0].htmlContent.isBlank() && tabPages[0].quickLookup == null) {
                searchRule(0, query, firstOnlineRule)
            }
        }
    }

    private suspend fun loadQuickLookup(word: String, bookUrl: String?): QuickLookupUiState {
        val book = bookUrl?.let { bookRepository.getBook(it) }
        val scopedEntries = book
            ?.let { quickDictionaryGateway.getEffectiveEntries(it, word) }
            .orEmpty()
        val quickPairs = scopedEntries.mapNotNull { it.toQuickTranslationPair() }
        val ignored = quickPairs
            .filter { it.translation == QUICK_DICTIONARY_IGNORE_TARGET }
            .map { it.original }
        val bookPairs = book?.let(dictionaryGateway::getBookDictionaries)?.pairs.orEmpty()
        val phonetics = scopedEntries.mapNotNull { it.toQuickPhoneticPair() }
        val sourceText = ignored.asSequence()
            .map(String::trim)
            .filter(String::isNotEmpty)
            .distinct()
            .sortedByDescending(String::length)
            .fold(word) { text, term -> text.replace(term, "") }
        val translation = quickTranslationGateway.translate(
            text = sourceText,
            projectTerms = (quickPairs.filterNot {
                it.translation == QUICK_DICTIONARY_IGNORE_TARGET
            } + bookPairs).distinctBy { it.original.trim().lowercase() },
            customPhonetics = phonetics,
        )
        val relevantEntries = scopedEntries.asSequence()
            .filter { entry ->
                entry.raw.isNotBlank() &&
                    (word.contains(entry.raw, ignoreCase = true) ||
                        entry.raw.contains(word, ignoreCase = true))
            }
            .map { entry ->
                QuickLookupEntryUi(
                    raw = entry.raw,
                    value = when (entry.type) {
                        QuickDictionaryType.PHONETIC -> entry.hanViet.ifBlank { entry.target }
                        QuickDictionaryType.IGNORE -> "—"
                        else -> entry.target.ifBlank { entry.hanViet }
                    },
                    type = entry.type,
                    scope = entry.scope,
                )
            }
            .toImmutableList()
        return QuickLookupUiState(
            hanViet = quickTranslationGateway.hanViet(word, phonetics),
            translation = translation,
            scopedEntries = relevantEntries,
        )
    }

    private fun selectRule(index: Int) {
        val state = _uiState.value
        if (index !in state.pages.indices) return
        val page = state.pages[index]
        if (page.isLoading || page.htmlContent.isNotBlank() || page.quickLookup != null || page.emptyReason != null) {
            _uiState.update { it.copy(selectedIndex = index) }
            return
        }
        val onlineRule = onlineRuleMap[index]
        if (onlineRule != null) {
            searchRule(index = index, word = state.word, rule = onlineRule)
        } else {
            _uiState.update { it.copy(selectedIndex = index) }
        }
    }

    private fun searchRule(index: Int, word: String, rule: io.legado.app.data.entities.DictRule) {
        dictJob?.cancel()
        _uiState.update {
            it.copy(
                selectedIndex = index,
                emptyReason = null,
            ).updatePage(index) { page ->
                page.copy(
                    isLoading = true,
                    htmlContent = "",
                    emptyReason = null,
                )
            }
        }
        dictJob = viewModelScope.launch {
            val result = try {
                withContext(Dispatchers.IO) {
                    rule.search(word)
                }
            } catch (error: CancellationException) {
                _uiState.update { state ->
                    if (state.word == word && onlineRuleMap[index] === rule) {
                        state.updatePage(index) { page ->
                            if (page.isLoading) {
                                page.copy(isLoading = false)
                            } else {
                                page
                            }
                        }
                    } else {
                        state
                    }
                }
                throw error
            } catch (error: Throwable) {
                error.localizedMessage ?: "ERROR"
            }
            _uiState.update {
                if (it.word != word || onlineRuleMap[index] !== rule) {
                    return@update it
                }
                if (result.isBlank()) {
                    it.updatePage(index) { page ->
                        page.copy(
                            isLoading = false,
                            htmlContent = "",
                            emptyReason = DictEmptyReason.NoResult,
                        )
                    }
                } else {
                    it.updatePage(index) { page ->
                        page.copy(
                            isLoading = false,
                            htmlContent = result,
                            emptyReason = null,
                        )
                    }
                }
            }
        }
    }

    override fun onCleared() {
        dictJob?.cancel()
        DictAudioPronouncer.stop()
    }
}

private fun DictUiState.updatePage(
    index: Int,
    transform: (DictPageUiState) -> DictPageUiState,
): DictUiState {
    if (index !in pages.indices) return this
    return copy(
        pages = pages.mapIndexed { pageIndex, page ->
            if (pageIndex == index) transform(page) else page
        }.toImmutableList()
    )
}
