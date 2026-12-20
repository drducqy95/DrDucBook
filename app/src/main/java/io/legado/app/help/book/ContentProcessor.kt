package io.legado.app.help.book

import android.os.Build
import com.drducbook.app.R
import io.legado.app.constant.AppLog
import io.legado.app.constant.AppPattern
import io.legado.app.constant.AppPattern.spaceRegex
import io.legado.app.data.appDb
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookChapter
import io.legado.app.data.entities.BookContentProcess
import io.legado.app.data.entities.ReplaceRule
import io.legado.app.data.entities.SearchBook
import io.legado.app.exception.RegexTimeoutException
import io.legado.app.domain.model.BookContentProcessEngine
import io.legado.app.help.config.AppConfig
import io.legado.app.help.config.ReadBookConfig
import io.legado.app.model.localBook.EpubReaderContentFormatter
import io.legado.app.model.localBook.EpubReaderContentFormatter.textNodesDeep
import io.legado.app.nativecore.DrDucNativeBridge
import io.legado.app.utils.ChineseUtils
import io.legado.app.utils.escapeRegex
import io.legado.app.utils.replace
import io.legado.app.utils.stackTraceStr
import io.legado.app.utils.toastOnUi
import kotlinx.coroutines.CancellationException
import org.jsoup.Jsoup
import splitties.init.appCtx
import java.lang.ref.WeakReference
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger
import java.util.regex.Pattern

class ContentProcessor private constructor(
    private val bookName: String,
    private val bookOrigin: String
) {

    companion object {
        private val processors = hashMapOf<String, WeakReference<ContentProcessor>>()
        private val isAndroid8 = Build.VERSION.SDK_INT in 26..27

        fun get(book: Book) = get(book.name, book.origin)

        fun get(bookName: String, bookOrigin: String): ContentProcessor {
            val processorWr = processors[bookName + bookOrigin]
            var processor: ContentProcessor? = processorWr?.get()
            if (processor == null) {
                processor = ContentProcessor(bookName, bookOrigin)
                processors[bookName + bookOrigin] = WeakReference(processor)
            }
            return processor
        }

        fun upReplaceRules() {
            processors.forEach {
                it.value.get()?.upReplaceRules()
            }
        }

        val WATERMARK_PREFIX_REGEX = Regex(
            """^(?:(?:Dịch|Biên dịch|Chuyển ngữ|Nguồn|Biên tập|Edit|Converter|Nguồn truyện|Đăng bởi|Website|Dịch giả|Shared by|Uploader|Nhóm dịch)\s*[:：].*|Từ chương\s+\d+.*?(?:Editor|Edit|Dịch|Biên dịch|Biên tập).*)$""",
            RegexOption.IGNORE_CASE
        )
        val STANDALONE_WATERMARK_REGEX = Regex(
            """^(?:Tầm Hoan Tác Lạc|TruyenYY|TruyenFull|Tangthuvien|Metruyenchu|Wikidich|Báo Lỗi|Ủng hộ tác giả|Chương trước|Mục lục|Chương sau)\s*${'$'}""",
            RegexOption.IGNORE_CASE
        )

    }

    private val titleReplaceRules = CopyOnWriteArrayList<ReplaceRule>()
    private val contentReplaceRules = CopyOnWriteArrayList<ReplaceRule>()
    val removeSameTitleCache = hashSetOf<String>()
    private val replacePlanLock = Any()
    private var cachedContentPlan: CompiledReplacePlan? = null
    private var cachedContentSignature: Int = 0
    private var cachedTitlePlan: CompiledReplacePlan? = null
    private var cachedTitleSignature: Int = 0

    init {
        upReplaceRules()
        upRemoveSameTitle()
    }

    fun upReplaceRules() {
        val nextTitleRules = appDb.replaceRuleDao.findEnabledByTitleScope(bookName, bookOrigin)
        val nextContentRules = appDb.replaceRuleDao.findEnabledByContentScope(bookName, bookOrigin)
        titleReplaceRules.run {
            clear()
            addAll(nextTitleRules)
        }
        contentReplaceRules.run {
            clear()
            addAll(nextContentRules)
        }
        val oldContent: CompiledReplacePlan?
        val oldTitle: CompiledReplacePlan?
        synchronized(replacePlanLock) {
            oldContent = cachedContentPlan
            cachedContentPlan = null
            cachedContentSignature = 0
            oldTitle = cachedTitlePlan
            cachedTitlePlan = null
            cachedTitleSignature = 0
        }
        oldContent?.release()
        oldTitle?.release()
    }

    private fun acquirePlan(
        rules: List<ReplaceRule>,
        isTitle: Boolean,
    ): CompiledReplacePlan {
        val sig = computeRulesSignature(rules)
        synchronized(replacePlanLock) {
            val existing = if (isTitle) cachedTitlePlan else cachedContentPlan
            val existingSig = if (isTitle) cachedTitleSignature else cachedContentSignature
            if (existing != null && existingSig == sig && existing.tryAcquire()) {
                return existing
            }
            val compiled = CompiledReplacePlan.compile(rules)
            if (compiled.tryAcquire()) {
                val retired = if (isTitle) cachedTitlePlan else cachedContentPlan
                if (isTitle) {
                    cachedTitlePlan = compiled
                    cachedTitleSignature = sig
                } else {
                    cachedContentPlan = compiled
                    cachedContentSignature = sig
                }
                retired?.release()
            }
            return compiled
        }
    }

    private fun upRemoveSameTitle() {
        val book = appDb.bookDao.getBookByOrigin(bookName, bookOrigin) ?: return
        removeSameTitleCache.clear()
        val files = BookHelp.getChapterFiles(book).filter {
            it.endsWith("nr")
        }
        removeSameTitleCache.addAll(files)
    }

    fun getTitleReplaceRules(): List<ReplaceRule> {
        return titleReplaceRules
    }

    @Suppress("MemberVisibilityCanBePrivate")
    fun getContentReplaceRules(): List<ReplaceRule> {
        return contentReplaceRules
    }

    fun getContent(
        book: Book,
        chapter: BookChapter,
        content: String,
        includeTitle: Boolean = true,
        useReplace: Boolean = true,
        chineseConvert: Boolean = true,
        reSegment: Boolean = true
    ): BookContent {
        var mContent = content
        var sameTitleRemoved = false
        var effectiveReplaceRules: ArrayList<ReplaceRule>? = null
        var effectiveContentProcesses: List<BookContentProcess> = emptyList()
        if (content != "null") {
            val isFullPageCoverOrEndpaper = book.isEpub && (
                chapter.url.contains("cover", ignoreCase = true) ||
                chapter.url.contains("endpaper", ignoreCase = true) ||
                chapter.title.contains("bìa", ignoreCase = true) ||
                chapter.title.contains("tờ gác", ignoreCase = true) ||
                (mContent.contains("<img", ignoreCase = true) && stripHtmlTags(mContent).isBlank())
            )
            // Khử trùng lặp tiêu đề đa dòng, nhận diện xuyên thấu tag HTML / EPUB
            val fileName = chapter.getFileName("nr")
            if (!isFullPageCoverOrEndpaper && !removeSameTitleCache.contains(fileName)) {
                try {
                    val (cleanedContent, titleWasRemoved) = removeDuplicateTitlesAware(
                        mContent,
                        book,
                        chapter,
                        includeTitle,
                        useReplace
                    )
                    mContent = cleanedContent
                    sameTitleRemoved = titleWasRemoved
                } catch (e: Exception) {
                    AppLog.put("Khử trùng lặp tiêu đề lỗi\n${e.localizedMessage}", e)
                }
            }
            if (reSegment && book.getReSegment() && !book.isEpub) {
                //重新分段 (Không áp dụng reSegment lên EPUB để bảo toàn cấu trúc HTML gốc)
                mContent = ContentHelp.reSegment(mContent, chapter.title)
            }
            if (chineseConvert) {
                //简繁转换
                try {
                    when (AppConfig.chineseConverterType) {
                        1 -> mContent = ChineseUtils.t2s(mContent)
                        2 -> mContent = ChineseUtils.s2t(mContent)
                    }
                } catch (_: Exception) {
                    appCtx.toastOnUi(R.string.chinese_conversion_failed)
                }
            }
            val useHtmlMap = mutableMapOf<String, String>()
            if (AppConfig.adaptSpecialStyle) { //html处理
                mContent = AppPattern.useHtmlRegex.replace(mContent) { matchResult ->
                    val placeholder = "特殊格式的占位不应该被看见${useHtmlMap.size}。"
                    useHtmlMap[placeholder] = "\n${matchResult.value.replace("\n", "")}\n"
                    placeholder
                }
            }
            val imgMap = mutableMapOf<String, String>()
            if (book.isEpub && mContent.contains("<img", ignoreCase = true)) {
                val matcher = AppPattern.imgPattern.matcher(mContent)
                val sb = StringBuffer()
                while (matcher.find()) {
                    val placeholder = "特殊格式图片占位不应该被看见${imgMap.size}。"
                    imgMap[placeholder] = matcher.group()
                    matcher.appendReplacement(sb, placeholder)
                }
                matcher.appendTail(sb)
                mContent = sb.toString()
            }
            if (useReplace && book.getUseReplaceRule()) {
                val replaceBook = book.toSearchBook()
                val rules = getContentReplaceRules()
                if (effectiveReplaceRules == null) {
                    effectiveReplaceRules = arrayListOf()
                }

                // 1. Áp dụng Replace Rules & lọc rác watermark xuyên thấu DOM cho từng khối HTML trong useHtmlMap
                if (useHtmlMap.isNotEmpty()) {
                    val placeholders = useHtmlMap.keys.toList()
                    for (placeholder in placeholders) {
                        val rawHtmlBlock = useHtmlMap[placeholder] ?: continue
                        val processedBlock = applyReplaceRulesToHtmlBlock(
                            rawHtmlBlock,
                            chapter,
                            replaceBook,
                            rules,
                            effectiveReplaceRules
                        )
                        useHtmlMap[placeholder] = processedBlock
                    }

                    // 1b. Hỗ trợ Replace Rules đa dòng vắt qua nhiều khối HTML liên tiếp
                    if (useHtmlMap.size >= 2) {
                        val texts = placeholders.map { p ->
                            stripHtmlTags(useHtmlMap[p] ?: "").replace('\u00A0', ' ')
                        }
                        rules.forEach { item ->
                            if (item.pattern.contains("\n") && item.replacement.isEmpty()) {
                                val normPat = item.pattern.replace('\u00A0', ' ')
                                val patLines = normPat.split("\n").map { it.trim() }.filter { it.isNotEmpty() }
                                if (patLines.size >= 2 && texts.size >= patLines.size) {
                                    for (i in 0..texts.size - patLines.size) {
                                        var match = true
                                        for (j in patLines.indices) {
                                            if (!texts[i + j].contains(patLines[j], ignoreCase = true)) {
                                                match = false
                                                break
                                            }
                                        }
                                        if (match) {
                                            for (idx in i until i + patLines.size) {
                                                useHtmlMap[placeholders[idx]] = ""
                                            }
                                            effectiveReplaceRules.add(item)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. Áp dụng Replace Rules lên các dòng text thuần trong mContent qua compiled Rust spans + Kotlin fallback
                mContent = mContent.lines().joinToString("\n") { it.trim() }
                if (rules.isNotEmpty()) {
                    val plan = acquirePlan(rules, isTitle = false)
                    try {
                        mContent = applyCompiledReplacePlan(
                            input = mContent,
                            plan = plan,
                            chapter = chapter,
                            replaceBook = replaceBook,
                            effectiveReplaceRules = effectiveReplaceRules,
                        )
                    } finally {
                        plan.release()
                    }
                }
            } else if (useHtmlMap.isNotEmpty()) {
                // Ngay cả khi chưa bật Replace Rules cá nhân, vẫn tự động dọn sạch watermark chuẩn tiếng Việt
                val placeholders = useHtmlMap.keys.toList()
                for (placeholder in placeholders) {
                    val rawHtmlBlock = useHtmlMap[placeholder] ?: continue
                    val processedBlock = purgeDefaultWatermarkFromHtmlBlock(rawHtmlBlock)
                    useHtmlMap[placeholder] = processedBlock
                }
            }
            useHtmlMap.forEach { (placeholder, originalContent) ->
                mContent = mContent.replace(placeholder, originalContent)
            }
            imgMap.forEach { (placeholder, originalImg) ->
                mContent = mContent.replace(placeholder, originalImg)
            }
            if (mContent.contains("\n\n\n")) {
                mContent = mContent.replace(Regex("""\n{3,}"""), "\n\n")
            }
            val contentProcesses = appDb.bookContentProcessDao.getForChapterSync(
                bookUrl = book.bookUrl,
                chapterIndex = chapter.index,
            )
            if (contentProcesses.isNotEmpty()) {
                val applyResult = BookContentProcessEngine.apply(mContent, contentProcesses)
                mContent = applyResult.text
                effectiveContentProcesses = applyResult.effectiveProcesses
            }
        }
        val hasOpenerHeading = book.isEpub && (
            mContent.contains("<h1", ignoreCase = true) ||
            mContent.contains("<h2", ignoreCase = true) ||
            mContent.contains("chapter-title", ignoreCase = true) ||
            mContent.contains("chapter-opener", ignoreCase = true)
        )
        val isFullPageImage = (
            chapter.title.contains("cover", ignoreCase = true) ||
            chapter.title.contains("endpaper", ignoreCase = true) ||
            (mContent.contains("<img") && stripHtmlTags(mContent).isBlank())
        )
        if (includeTitle && !hasOpenerHeading && !isFullPageImage) {
            //重新添加标题
            val dynamicTitle = io.legado.app.model.ReadBook.getDynamicChapterTitle(book.bookUrl, chapter.index)
            val finalTitle = if (!dynamicTitle.isNullOrBlank()) {
                dynamicTitle
            } else {
                chapter.getDisplayTitle(
                    getTitleReplaceRules(),
                    useReplace = useReplace && book.getUseReplaceRule()
                )
            }
            mContent = finalTitle + "\n" + mContent
        }
        if (isAndroid8) {
            mContent = mContent.replace('\u00A0', ' ')
        }
        val contents = arrayListOf<String>()
        mContent.split("\n").forEach { str ->
            val paragraph = str.trim {
                it.code <= 0x20 || it == '　'
            }
            if (paragraph.isNotEmpty()) {
                val isSpecialOrHtml = paragraph.startsWith("<usehtml>") ||
                    paragraph.startsWith("</usehtml>") ||
                    paragraph == "[newpage]" ||
                    (book.isEpub && paragraph.startsWith("<"))
                if (contents.isEmpty() && includeTitle) {
                    contents.add(paragraph)
                } else if (isSpecialOrHtml) {
                    // Tuyệt đối không chèn paragraphIndent (\u3000\u3000) vào khối HTML hoặc EPUB styled blocks
                    contents.add(paragraph)
                } else {
                    contents.add("${ReadBookConfig.paragraphIndent}$paragraph")
                }
            }
        }
        return BookContent(sameTitleRemoved, contents, effectiveReplaceRules, effectiveContentProcesses)
    }

    private fun removeDuplicateTitlesAware(
        content: String,
        book: Book,
        chapter: BookChapter,
        includeTitle: Boolean,
        useReplace: Boolean
    ): Pair<String, Boolean> {
        val targets = buildList {
            add(chapter.title.trim())
            io.legado.app.model.ReadBook.getDynamicChapterTitle(book.bookUrl, chapter.index)?.trim()?.let {
                if (it.isNotEmpty()) add(it)
            }
            if (useReplace && book.getUseReplaceRule()) {
                val displayTitle = chapter.getDisplayTitle(contentReplaceRules, chineseConvert = false).trim()
                if (displayTitle.isNotEmpty()) add(displayTitle)
            }
        }.distinct()

        val lines = content.lines()
        val newLines = ArrayList<String>(lines.size)
        var sameTitleRemoved = false
        var scanningHeader = true
        var nonBlankCount = 0

        for (line in lines) {
            if (!scanningHeader) {
                newLines.add(line)
                continue
            }

            if (line.contains("<img", ignoreCase = true) || line.contains("<image", ignoreCase = true)) {
                scanningHeader = false
                newLines.add(line)
                continue
            }

            val plain = stripHtmlTags(line)
            if (plain.isBlank()) {
                continue
            }

            nonBlankCount++
            if (nonBlankCount > 8) {
                scanningHeader = false
                newLines.add(line)
                continue
            }

            if (isTitleMatch(plain, targets, chapter.index, book.name)) {
                sameTitleRemoved = true
                continue
            }

            if (isVolumeLine(plain)) {
                newLines.add(line)
                continue
            }

            if (isWatermarkLine(plain)) {
                sameTitleRemoved = true
                continue
            }

            scanningHeader = false
            newLines.add(line)
        }

        return Pair(newLines.joinToString("\n"), sameTitleRemoved)
    }

    private fun isTitleMatch(
        plainText: String,
        targets: List<String>,
        chapterIndex: Int,
        bookName: String
    ): Boolean {
        if (plainText.isBlank()) return false
        val normPlain = normalizeForTitleMatch(plainText)
        if (normPlain.isEmpty()) return false

        val normBook = normalizeForTitleMatch(bookName)
        if (normBook.isNotEmpty() && normPlain == normBook) {
            return true
        }

        for (target in targets) {
            val normTarget = normalizeForTitleMatch(target)
            if (normTarget.isEmpty()) continue
            if (normPlain == normTarget) return true
            if (normPlain.length >= 4 && normTarget.length >= 4) {
                if (normPlain.startsWith(normTarget) || normTarget.startsWith(normPlain)) {
                    if (plainText.length < 120) return true
                }
            }
        }

        val chNum = chapterIndex + 1
        if (plainText.length < 120 && plainText.matches(Regex("""^(?:Chương|Hồi|Chapter|Tiết|第)\s*$chNum\b.*""", RegexOption.IGNORE_CASE))) {
            return true
        }

        return false
    }

    private fun normalizeForTitleMatch(s: String): String {
        return s.lowercase().replace(Regex("""[^\p{L}\p{Nd}]"""), "")
    }

    private fun isVolumeLine(plainText: String): Boolean {
        if (plainText.length >= 100) return false
        return plainText.matches(
            Regex("""^(?:Quyển|Tập|Volume|Vol|第)\s*(?:\d+|[IVXLCDM]+|[一二三四五六七八九十百千]+)\b.*""", RegexOption.IGNORE_CASE)
        )
    }

    private fun isWatermarkLine(plainText: String): Boolean {
        val trimmed = plainText.trim()
        if (trimmed.isEmpty()) return false
        if (WATERMARK_PREFIX_REGEX.matches(trimmed)) return true
        if (STANDALONE_WATERMARK_REGEX.matches(trimmed)) return true
        return false
    }

    private fun stripHtmlTags(line: String): String {
        var text = line.trim()
        if (text.startsWith("<usehtml>") && text.endsWith("</usehtml>")) {
            text = text.substring(9, text.length - 10)
        }
        text = text.replace(Regex("<[^>]+>"), "")
        return text.replace("&nbsp;", " ")
            .replace("&quot;", "\"")
            .replace("&apos;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&amp;", "&")
            .trim()
    }

    private fun applyReplaceRulesToHtmlBlock(
        htmlBlock: String,
        chapter: BookChapter,
        replaceBook: SearchBook,
        rules: List<ReplaceRule>,
        effectiveRules: ArrayList<ReplaceRule>
    ): String {
        val trimmed = htmlBlock.trim()
        if (!trimmed.startsWith("<usehtml>") || !trimmed.endsWith("</usehtml>")) {
            return htmlBlock
        }
        val innerHtml = trimmed.substring(9, trimmed.length - 10)
        if (innerHtml.isBlank()) return ""

        val doc = Jsoup.parseBodyFragment(innerHtml)
        val body = doc.body()
        val isHeading = body.select("h1, h2, h3, h4, h5, h6").isNotEmpty()

        // 1. Kiểm tra watermark trên toàn bộ block text
        val blockText = body.text().trim()
        if (!isHeading && isWatermarkLine(blockText)) {
            return ""
        }

        // 2. Duyệt qua từng TextNode để lọc rác và áp dụng replace rules
        var textChanged = false
        val textNodes = body.textNodesDeep().toList()
        val hasSpecialHtmlRule = rules.any { !it.isRegex && (it.pattern.contains('\n') || it.pattern.contains('\u00A0')) }
        val htmlPlan = if (rules.isNotEmpty() && !hasSpecialHtmlRule) acquirePlan(rules, isTitle = false) else null
        try {
            for (textNode in textNodes) {
                val originalText = textNode.text()
                if (originalText.isBlank()) continue
                var currentText = originalText

                val parentIsHeading = textNode.parent()?.normalName() in setOf("h1", "h2", "h3", "h4", "h5", "h6")
                if (!parentIsHeading && isWatermarkLine(currentText.trim())) {
                    currentText = ""
                } else if (rules.isNotEmpty()) {
                    if (htmlPlan != null && !currentText.contains('\u00A0')) {
                        currentText = applyCompiledReplacePlan(
                            input = currentText,
                            plan = htmlPlan,
                            chapter = chapter,
                            replaceBook = replaceBook,
                            effectiveReplaceRules = effectiveRules,
                            suppressUiToast = true,
                        )
                    } else {
                        for (item in rules) {
                            if (item.pattern.isEmpty()) continue
                            try {
                                val tmp = if (item.isRegex) {
                                    currentText.replace(
                                        item.regex,
                                        item.replacement,
                                        item.getValidTimeoutMillisecond(),
                                        chapter,
                                        replaceBook
                                    )
                                } else {
                                    if (item.pattern.contains("\n") && item.replacement.isEmpty()) {
                                        var textTemp = currentText
                                        val normText = textTemp.replace('\u00A0', ' ')
                                        for (subLine in item.pattern.lines()) {
                                            val normSub = subLine.trim().replace('\u00A0', ' ')
                                            if (normSub.isNotEmpty() && normText.contains(normSub, ignoreCase = true)) {
                                                textTemp = ""
                                                break
                                            }
                                        }
                                        textTemp
                                    } else if (item.pattern.contains('\u00A0') || currentText.contains('\u00A0')) {
                                        val normPat = item.pattern.replace('\u00A0', ' ')
                                        val normText = currentText.replace('\u00A0', ' ')
                                        if (normText.contains(normPat, ignoreCase = false)) {
                                            normText.replace(normPat, item.replacement)
                                        } else {
                                            currentText.replace(item.pattern, item.replacement)
                                        }
                                    } else {
                                        currentText.replace(item.pattern, item.replacement)
                                    }
                                }
                                if (tmp != currentText) {
                                    effectiveRules.add(item)
                                    currentText = tmp
                                }
                            } catch (_: Exception) {
                            }
                        }
                    }
                }

                if (currentText != originalText) {
                    textNode.text(currentText)
                    textChanged = true
                }
            }
        } finally {
            htmlPlan?.release()
        }

        val remainingText = body.text().trim()
        val hasImages = body.select("img").isNotEmpty()
        if (remainingText.isEmpty() && !hasImages) {
            return ""
        }

        return if (textChanged) {
            "\n<usehtml>${body.html()}</usehtml>\n"
        } else {
            htmlBlock
        }
    }

    private fun purgeDefaultWatermarkFromHtmlBlock(htmlBlock: String): String {
        val trimmed = htmlBlock.trim()
        if (!trimmed.startsWith("<usehtml>") || !trimmed.endsWith("</usehtml>")) {
            return htmlBlock
        }
        val innerHtml = trimmed.substring(9, trimmed.length - 10)
        if (innerHtml.isBlank()) return ""

        val doc = Jsoup.parseBodyFragment(innerHtml)
        val body = doc.body()
        val isHeading = body.select("h1, h2, h3, h4, h5, h6").isNotEmpty()
        val blockText = body.text().trim()
        if (!isHeading && isWatermarkLine(blockText)) {
            return ""
        }
        return htmlBlock
    }
}

internal sealed interface ReplaceRuleSegment {
    data class RustSpan(val rules: List<ReplaceRule>) : ReplaceRuleSegment
    data class KotlinRule(val rule: ReplaceRule) : ReplaceRuleSegment
}

internal sealed interface CompiledReplaceStep {
    data class RustCompiledSpan(val rules: List<ReplaceRule>, val handle: Long) : CompiledReplaceStep
    data class KotlinSingleRule(val rule: ReplaceRule) : CompiledReplaceStep
}

internal class CompiledReplacePlan(val steps: List<CompiledReplaceStep>) {
    private val refCount = AtomicInteger(1)

    fun tryAcquire(): Boolean {
        while (true) {
            val cur = refCount.get()
            if (cur <= 0) return false
            if (refCount.compareAndSet(cur, cur + 1)) return true
        }
    }

    fun release() {
        if (refCount.decrementAndGet() == 0) {
            steps.forEach { step ->
                if (step is CompiledReplaceStep.RustCompiledSpan && step.handle > 0L) {
                    DrDucNativeBridge.freeReplacePipeline(step.handle)
                }
            }
        }
    }

    companion object {
        fun compile(rules: List<ReplaceRule>): CompiledReplacePlan {
            val segments = partitionReplaceRuleSegments(rules)
            val steps = ArrayList<CompiledReplaceStep>(segments.size)
            val nativeReady = DrDucNativeBridge.isAvailable
            for (seg in segments) {
                when (seg) {
                    is ReplaceRuleSegment.KotlinRule ->
                        steps.add(CompiledReplaceStep.KotlinSingleRule(seg.rule))
                    is ReplaceRuleSegment.RustSpan -> {
                        val payload = if (nativeReady) encodeReplaceRulesBinary(seg.rules) else null
                        val handle = if (payload != null) DrDucNativeBridge.compileReplacePipeline(payload) else 0L
                        if (handle > 0L) {
                            steps.add(CompiledReplaceStep.RustCompiledSpan(seg.rules, handle))
                        } else {
                            seg.rules.forEach { steps.add(CompiledReplaceStep.KotlinSingleRule(it)) }
                        }
                    }
                }
            }
            return CompiledReplacePlan(steps)
        }
    }
}

internal fun computeRulesSignature(rules: List<ReplaceRule>): Int {
    var h = 17
    for (r in rules) {
        h = 31 * h + r.pattern.hashCode()
        h = 31 * h + r.replacement.hashCode()
        h = 31 * h + if (r.isRegex) 1 else 0
    }
    return h
}

internal fun isRustCompatibleReplaceRule(rule: ReplaceRule): Boolean {
    if (rule.pattern.isEmpty() || rule.replacement.startsWith("@js:")) return false
    if (!rule.isRegex) return true
    val pattern = rule.pattern
    var escaped = false
    var inCharClass = false
    var i = 0
    while (i < pattern.length) {
        val c = pattern[i]
        if (escaped) {
            if (!inCharClass && c in '1'..'9') return false
            escaped = false
            i++
            continue
        }
        when (c) {
            '\\' -> escaped = true
            '[' -> inCharClass = true
            ']' -> inCharClass = false
            '(' -> if (!inCharClass && i + 1 < pattern.length && pattern[i + 1] == '?') {
                if (i + 2 < pattern.length) {
                    val next = pattern[i + 2]
                    if (next == '=' || next == '!' || next == '>') return false
                    if (next == '<' && i + 3 < pattern.length &&
                        (pattern[i + 3] == '=' || pattern[i + 3] == '!')
                    ) return false
                }
            }
            '+', '*', '?' -> if (!inCharClass && i + 1 < pattern.length && pattern[i + 1] == '+') {
                return false
            }
        }
        i++
    }
    return true
}

internal fun partitionReplaceRuleSegments(rules: List<ReplaceRule>): List<ReplaceRuleSegment> {
    val result = ArrayList<ReplaceRuleSegment>()
    val rustBuffer = ArrayList<ReplaceRule>()
    fun flushRust() {
        if (rustBuffer.isNotEmpty()) {
            result.add(ReplaceRuleSegment.RustSpan(rustBuffer.toList()))
            rustBuffer.clear()
        }
    }
    for (rule in rules) {
        if (rule.pattern.isEmpty()) continue
        if (isRustCompatibleReplaceRule(rule)) {
            rustBuffer.add(rule)
        } else {
            flushRust()
            result.add(ReplaceRuleSegment.KotlinRule(rule))
        }
    }
    flushRust()
    return result
}

internal fun applyCompiledReplacePlan(
    input: String,
    plan: CompiledReplacePlan,
    chapter: BookChapter?,
    replaceBook: SearchBook?,
    effectiveReplaceRules: MutableList<ReplaceRule>?,
    suppressUiToast: Boolean = false,
): String {
    var current = input
    for (step in plan.steps) {
        when (step) {
            is CompiledReplaceStep.RustCompiledSpan -> {
                val res = DrDucNativeBridge.applyCompiledReplacePipeline(step.handle, current)
                if (res != null) {
                    if (res.text != current) {
                        current = res.text
                    }
                    if (effectiveReplaceRules != null) {
                        for (idx in res.matchedIndices) {
                            step.rules.getOrNull(idx)?.let { effectiveReplaceRules.add(it) }
                        }
                    }
                } else {
                    current = applyKotlinRulesSequentially(
                        input = current,
                        rules = step.rules,
                        chapter = chapter,
                        replaceBook = replaceBook,
                        effectiveReplaceRules = effectiveReplaceRules,
                        suppressUiToast = suppressUiToast,
                    )
                }
            }
            is CompiledReplaceStep.KotlinSingleRule -> {
                current = applyKotlinRulesSequentially(
                    input = current,
                    rules = listOf(step.rule),
                    chapter = chapter,
                    replaceBook = replaceBook,
                    effectiveReplaceRules = effectiveReplaceRules,
                    suppressUiToast = suppressUiToast,
                )
            }
        }
    }
    return current
}

private fun applyKotlinRulesSequentially(
    input: String,
    rules: List<ReplaceRule>,
    chapter: BookChapter?,
    replaceBook: SearchBook?,
    effectiveReplaceRules: MutableList<ReplaceRule>?,
    suppressUiToast: Boolean,
): String {
    var current = input
    for (item in rules) {
        if (item.pattern.isEmpty()) continue
        try {
            val tmp = if (item.isRegex) {
                current.replace(
                    item.regex,
                    item.replacement,
                    item.getValidTimeoutMillisecond(),
                    chapter,
                    replaceBook,
                )
            } else {
                current.replace(item.pattern, item.replacement)
            }
            if (current != tmp) {
                effectiveReplaceRules?.add(item)
                current = tmp
            }
        } catch (e: RegexTimeoutException) {
            item.isEnabled = false
            runCatching { appDb.replaceRuleDao.update(item) }
            if (!suppressUiToast) {
                current = item.name + e.stackTraceStr
            }
        } catch (_: CancellationException) {
        } catch (e: Exception) {
            if (!suppressUiToast) {
                AppLog.put("替换净化: 规则 ${item.name}替换出错.\n$current", e)
                appCtx.toastOnUi(appCtx.getString(R.string.replace_rule_failed, item.name))
            }
        }
    }
    return current
}

/**
 * Encodes a batch of [ReplaceRule]s into the little-endian binary format consumed by
 * `DrDucNativeBridge.nativeCompileReplacePipeline` / `nativeApplyReplaceRulesBatch`:
 * `[i32 count]` followed by `[i32 flags][i32 patLen][patUtf8][i32 repLen][repUtf8]`.
 * Returns `null` if any rule uses `@js:` so callers cleanly stay on Kotlin/Rhino.
 */
internal fun encodeReplaceRulesBinary(rules: List<ReplaceRule>): ByteArray? {
    val active = rules.filter { it.pattern.isNotEmpty() }
    if (active.isEmpty()) return null
    val bos = java.io.ByteArrayOutputStream(active.size * 32 + 4)
    fun writeLe32(v: Int) {
        bos.write(v and 0xFF)
        bos.write((v ushr 8) and 0xFF)
        bos.write((v ushr 16) and 0xFF)
        bos.write((v ushr 24) and 0xFF)
    }
    writeLe32(active.size)
    for (rule in active) {
        if (rule.replacement.startsWith("@js:")) return null
        val patBytes = rule.pattern.toByteArray(Charsets.UTF_8)
        val repBytes = rule.replacement.toByteArray(Charsets.UTF_8)
        writeLe32(if (rule.isRegex) 1 else 0)
        writeLe32(patBytes.size)
        bos.write(patBytes)
        writeLe32(repBytes.size)
        bos.write(repBytes)
    }
    return bos.toByteArray()
}
