package io.legado.app.data.entities

import android.os.Parcelable
import io.legado.app.help.book.applyTagGroupRulesForBook
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Ignore
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import io.legado.app.constant.AppPattern
import io.legado.app.constant.BookType
import io.legado.app.constant.PageAnim
import io.legado.app.data.appDb
import io.legado.app.domain.model.QuickTranslationPronounMode
import io.legado.app.domain.model.ReaderContentMode
import io.legado.app.help.book.BookHelp
import io.legado.app.help.book.ContentProcessor
import io.legado.app.help.book.getFolderNameNoCache
import io.legado.app.help.book.isEpub
import io.legado.app.help.book.isImage
import io.legado.app.help.book.simulatedTotalChapterNum
import io.legado.app.help.config.AppConfig
import io.legado.app.help.config.ReadBookConfig
import io.legado.app.model.ReadBook
import io.legado.app.utils.GSON
import io.legado.app.utils.fromJsonObject
import kotlinx.parcelize.IgnoredOnParcel
import kotlinx.parcelize.Parcelize
import java.nio.charset.Charset
import java.time.LocalDate
import kotlin.math.max

@Parcelize
@TypeConverters(Book.Converters::class)
@Entity(
    tableName = "books",
    indices = [
        Index(value = ["name", "author"], unique = false),
        Index(value = ["durChapterTime"], unique = false)
    ]
)
data class Book(
    // 详情页Url(本地书源存储完整文件路径)
    @PrimaryKey
    @ColumnInfo(defaultValue = "")
    override var bookUrl: String = "",
    // 目录页Url (toc=table of Contents)
    @ColumnInfo(defaultValue = "")
    var tocUrl: String = "",
    // 书源URL(默认BookType.local)
    @ColumnInfo(defaultValue = BookType.localTag)
    var origin: String = BookType.localTag,
    //书源名称 or 本地书籍文件名
    @ColumnInfo(defaultValue = "")
    var originName: String = "",
    // 书籍名称(书源获取)
    @ColumnInfo(defaultValue = "")
    override var name: String = "",
    // 作者名称(书源获取)
    @ColumnInfo(defaultValue = "")
    override var author: String = "",
    // 分类信息(书源获取)
    override var kind: String? = null,
    // 分类信息(用户修改)
    var customTag: String? = null,
    // 封面Url(书源获取)
    var coverUrl: String? = null,
    // 封面Url(用户修改)
    var customCoverUrl: String? = null,
    // 简介内容(书源获取)
    var intro: String? = null,
    // 简介内容(用户修改)
    var customIntro: String? = null,
    var remark: String? = null,
    // 自定义字符集名称(仅适用于本地书籍)
    var charset: String? = null,
    // 类型,详见BookType
    @ColumnInfo(defaultValue = "0")
    var type: Int = BookType.text,
    // 自定义分组索引号
    @ColumnInfo(defaultValue = "0")
    var group: Long = 0,
    // 最新章节标题
    var latestChapterTitle: String? = null,
    // 最新章节标题更新时间
    @ColumnInfo(defaultValue = "0")
    var latestChapterTime: Long = System.currentTimeMillis(),
    // 最近一次更新书籍信息的时间
    @ColumnInfo(defaultValue = "0")
    var lastCheckTime: Long = System.currentTimeMillis(),
    // 最近一次发现新章节的数量
    @ColumnInfo(defaultValue = "0")
    var lastCheckCount: Int = 0,
    // 书籍目录总数
    @ColumnInfo(defaultValue = "0")
    var totalChapterNum: Int = 0,
    // 当前章节名称
    var durChapterTitle: String? = null,
    // 当前章节索引
    @ColumnInfo(defaultValue = "0")
    var durChapterIndex: Int = 0,
    // 当前阅读的进度(首行字符的索引位置)
    @ColumnInfo(defaultValue = "0")
    var durChapterPos: Int = 0,
    // 最近一次阅读书籍的时间(打开正文的时间)
    @ColumnInfo(defaultValue = "0")
    var durChapterTime: Long = System.currentTimeMillis(),
    //字数
    override var wordCount: String? = null,
    // 刷新书架时更新书籍信息
    @ColumnInfo(defaultValue = "1")
    var canUpdate: Boolean = true,
    // 手动排序
    @ColumnInfo(defaultValue = "0")
    var order: Int = 0,
    //书源排序
    @ColumnInfo(defaultValue = "0")
    var originOrder: Int = 0,
    // 自定义书籍变量信息(用于书源规则检索书籍信息)
    override var variable: String? = null,
    //阅读设置
    var readConfig: ReadConfig? = null,
    //同步时间
    @ColumnInfo(defaultValue = "0")
    var syncTime: Long = 0L
) : Parcelable, BaseBook {

    init {
        bookUrl = io.legado.app.utils.UrlSanitizer.sanitizeBookUrl(bookUrl)
        kind = kind?.take(1000)
        intro = intro?.take(5000)
        customTag = customTag?.take(1000)
        customIntro = customIntro?.take(5000)
        remark = remark?.take(1000)
        latestChapterTitle = latestChapterTitle?.take(200)
        durChapterTitle = durChapterTitle?.take(200)
    }

    @delegate:Transient
    @delegate:Ignore
    @IgnoredOnParcel
    override val variableMap: HashMap<String, String> by lazy {
        GSON.fromJsonObject<HashMap<String, String>>(variable).getOrNull() ?: hashMapOf()
    }

    @Ignore
    @IgnoredOnParcel
    override var infoHtml: String? = null

    @Ignore
    @IgnoredOnParcel
    override var tocHtml: String? = null

    @Ignore
    @IgnoredOnParcel
    var downloadUrls: List<String>? = null

    @Ignore
    @IgnoredOnParcel
    private var folderName: String? = null

    @get:Ignore
    @IgnoredOnParcel
    val lastChapterIndex get() = totalChapterNum - 1

    fun getRealAuthor() = author.replace(AppPattern.authorRegex, "")

    fun getUnreadChapterNum() = max(simulatedTotalChapterNum() - durChapterIndex - 1, 0)

    fun getDisplayCover() = if (customCoverUrl.isNullOrEmpty()) coverUrl else customCoverUrl

    fun getDisplayIntro() = if (customIntro.isNullOrEmpty()) intro else customIntro

    fun getQuickTranslationPronounModeOverride(): QuickTranslationPronounMode? =
        getVariable(QUICK_TRANSLATION_PRONOUN_MODE_KEY)
            .takeIf(String::isNotBlank)
            ?.let(QuickTranslationPronounMode::from)

    fun getQuickTranslationPronounModeOverrideValue(): String =
        getVariable(QUICK_TRANSLATION_PRONOUN_MODE_KEY).takeIf(String::isNotBlank).orEmpty()

    fun putQuickTranslationPronounModeOverride(value: String?) {
        val clean = value
            ?.takeIf(String::isNotBlank)
            ?.takeIf { QuickTranslationPronounMode.from(it).value == it }
        putVariable(QUICK_TRANSLATION_PRONOUN_MODE_KEY, clean)
    }

    fun getMlKitSourceLanguage(): String? = config.mlKitSourceLanguage
    fun setMlKitSourceLanguage(lang: String?) { config.mlKitSourceLanguage = lang?.takeIf(String::isNotBlank) }
    fun getMlKitTargetLanguage(): String? = config.mlKitTargetLanguage
    fun setMlKitTargetLanguage(lang: String?) { config.mlKitTargetLanguage = lang?.takeIf(String::isNotBlank) }

    //自定义简介有自动更新的需求时，可通过更新intro再调用upCustomIntro()完成
    @Suppress("unused")
    fun upCustomIntro() {
        customIntro = intro
    }

    fun fileCharset(): Charset {
        return charset(charset ?: "UTF-8")
    }

    @IgnoredOnParcel
    val config: ReadConfig
        get() {
            if (readConfig == null) {
                readConfig = ReadConfig()
            }
            return readConfig!!
        }

    fun setReverseToc(reverseToc: Boolean) {
        config.reverseToc = reverseToc
    }

    fun getReverseToc(): Boolean {
        return config.reverseToc
    }

    fun setUseReplaceRule(useReplaceRule: Boolean) {
        config.useReplaceRule = useReplaceRule
    }

    fun getUseReplaceRule(): Boolean {
        val useReplaceRule = config.useReplaceRule
        if (useReplaceRule != null) {
            return useReplaceRule
        }
        //图片类书源默认关闭净化，EPUB tôn trọng cấu hình toàn cục AppConfig.replaceEnableDefault
        if (isImage) {
            return false
        }
        return AppConfig.replaceEnableDefault
    }

    fun setReSegment(reSegment: Boolean) {
        config.reSegment = reSegment
    }

    fun getReSegment(): Boolean {
        return config.reSegment
    }

    fun setPageAnim(pageAnim: Int?) {
        config.pageAnim = pageAnim
    }

    fun getPageAnim(): Int {
        var pageAnim = config.pageAnim
            ?: if (type and BookType.image > 0) PageAnim.scrollPageAnim else ReadBookConfig.pageAnim
        if (pageAnim < 0) {
            pageAnim = ReadBookConfig.pageAnim
        }
        return pageAnim
    }

    fun setImageStyle(imageStyle: String?) {
        config.imageStyle = imageStyle
    }

    fun getImageStyle(): String? {
        return config.imageStyle
    }

    fun setTtsEngine(ttsEngine: String?) {
        config.ttsEngine = ttsEngine
    }

    fun getTtsEngine(): String? {
        return config.ttsEngine
    }

    fun setSplitLongChapter(limitLongContent: Boolean) {
        config.splitLongChapter = limitLongContent
    }

    fun getSplitLongChapter(): Boolean {
        return config.splitLongChapter
    }

    // readSimulating 的 setter 和 getter
    fun setReadSimulating(readSimulating: Boolean) {
        config.readSimulating = readSimulating
    }

    fun getReadSimulating(): Boolean {
        return config.readSimulating
    }

    // startDate 的 setter 和 getter
    fun setStartDate(startDate: LocalDate?) {
        config.startDate = startDate?.toString()
    }

    fun getStartDate(): LocalDate? {
        if (!config.readSimulating || config.startDate == null) {
            return LocalDate.now()
        }
        return try {
            LocalDate.parse(config.startDate)
        } catch (e: Exception) {
            println("解析日期失败: ${config.startDate}, 错误: ${e.message}")
            LocalDate.now()
        }
    }

    // startChapter 的 setter 和 getter
    fun setStartChapter(startChapter: Int) {
        config.startChapter = startChapter
    }

    fun getStartChapter(): Int {
        if (config.readSimulating) return config.startChapter ?: 0
        return this.durChapterIndex
    }

    fun setTranslationMode(enabled: Boolean) {
        config.translationMode = enabled
        if (!enabled) config.readerContentMode = ReaderContentMode.RAW.name
    }

    fun getTranslationMode(): Boolean {
        return config.translationMode
    }

    fun setReaderContentMode(mode: ReaderContentMode) {
        config.readerContentMode = mode.name
        config.translationMode = mode != ReaderContentMode.RAW
    }

    fun getReaderContentMode(fallback: ReaderContentMode = ReaderContentMode.RAW): ReaderContentMode {
        return config.readerContentMode
            ?.let { stored -> ReaderContentMode.entries.firstOrNull { it.name == stored } }
            ?: if (config.translationMode) fallback else ReaderContentMode.RAW
    }

    fun setBilingualMode(enabled: Boolean) {
        config.bilingualMode = enabled
    }

    fun getBilingualMode(): Boolean {
        return config.bilingualMode
    }

    fun setBilingualStyle(style: String?) {
        config.bilingualStyle = style
    }

    fun getBilingualStyle(): String {
        return config.bilingualStyle ?: io.legado.app.help.book.BilingualContentHelper.BilingualStyle.RUBY_FLOW.id
    }

    fun setInheritSeriesMemory(enabled: Boolean) {
        config.inheritSeriesMemory = enabled
    }

    fun getInheritSeriesMemory(): Boolean {
        return config.inheritSeriesMemory
    }

    fun setDetectedSourceLanguage(lang: String?) {
        config.detectedSourceLanguage = lang
    }

    fun getDetectedSourceLanguage(): String? {
        return config.detectedSourceLanguage
    }

    fun setRewritePresetId(presetId: String?) {
        config.rewritePresetId = presetId
    }

    fun getRewritePresetId(): String? {
        return config.rewritePresetId
    }

    fun setCustomTranslationPrompt(prompt: String?, sourcePresetId: String? = null) {
        config.customTranslationPrompt = prompt?.trim()?.ifBlank { null }
        config.translationPromptSourcePresetId = if (prompt.isNullOrBlank()) null else sourcePresetId
    }

    fun getCustomTranslationPrompt(): String? =
        config.customTranslationPrompt

    fun getTranslationPromptSourcePresetId(): String? =
        config.translationPromptSourcePresetId

    fun hasPerBookTranslationPrompt(): Boolean =
        !config.customTranslationPrompt.isNullOrBlank()

    fun clearPerBookTranslationPrompt() {
        config.customTranslationPrompt = null
        config.translationPromptSourcePresetId = null
    }

    fun setCustomRewritePrompt(prompt: String?, sourcePresetId: String? = null) {
        config.customRewritePrompt = prompt?.trim()?.ifBlank { null }
        config.rewritePromptSourcePresetId = if (prompt.isNullOrBlank()) null else sourcePresetId
    }

    fun getCustomRewritePrompt(): String? =
        config.customRewritePrompt

    fun getRewritePromptSourcePresetId(): String? =
        config.rewritePromptSourcePresetId

    fun hasPerBookRewritePrompt(): Boolean =
        !config.customRewritePrompt.isNullOrBlank()

    fun clearPerBookRewritePrompt() {
        config.customRewritePrompt = null
        config.rewritePromptSourcePresetId = null
    }

    fun setTranslationModelProfileId(id: String?) {
        config.translationModelProfileId = id?.trim()?.ifBlank { null }
    }

    fun getTranslationModelProfileId(): String? = config.translationModelProfileId

    fun setTranslationRouteProfileId(id: String?) {
        config.translationRouteProfileId = id?.trim()?.ifBlank { null }
    }

    fun getTranslationRouteProfileId(): String? = config.translationRouteProfileId

    fun setTranslationPresetId(id: String?) {
        config.translationPresetId = id?.trim()?.ifBlank { null }
    }

    fun getTranslationPresetId(): String? = config.translationPresetId

    fun isVietnameseSource(): Boolean {
        val detected = config.detectedSourceLanguage
        if (detected != null) {
            return detected.equals("vi", ignoreCase = true)
        }
        if (name.hasCjkChars() || author.hasCjkChars()) return false
        if (name.hasVietnameseDiacritics() || author.hasVietnameseDiacritics()) return true
        return false
    }

    fun detectAndCacheSourceLanguage(sampleText: String): String {
        val lang = when {
            sampleText.hasCjkChars() -> "zh"
            sampleText.hasVietnameseDiacritics() -> "vi"
            else -> "other"
        }
        config.detectedSourceLanguage = lang
        kotlin.runCatching { save() }
        return lang
    }

    // dailyChapters 的 setter 和 getter
    fun setDailyChapters(dailyChapters: Int) {
        config.dailyChapters = dailyChapters
    }

    fun getDailyChapters(): Int {
        return config.dailyChapters
    }

    fun getDelTag(tag: Long): Boolean {
        return config.delTag and tag == tag
    }

    fun addDelTag(tag: Long) {
        config.delTag = config.delTag and tag
    }

    fun removeDelTag(tag: Long) {
        config.delTag = config.delTag and tag.inv()
    }

    fun getFolderName(): String {
        folderName?.let {
            return it
        }
        //防止书名过长,只取9位
        folderName = getFolderNameNoCache()
        return folderName!!
    }

    fun toSearchBook() = SearchBook(
        name = name,
        author = author,
        kind = kind,
        bookUrl = bookUrl,
        origin = origin,
        originName = originName,
        type = type,
        wordCount = wordCount,
        latestChapterTitle = latestChapterTitle,
        coverUrl = coverUrl,
        intro = intro,
        tocUrl = tocUrl,
        originOrder = originOrder,
        variable = variable
    ).apply {
        this.infoHtml = this@Book.infoHtml
        this.tocHtml = this@Book.tocHtml
    }

    /**
     * 迁移旧的书籍的一些信息到新的书籍中
     */
    fun migrateTo(newBook: Book, toc: List<BookChapter>): Book {
        newBook.durChapterIndex = BookHelp
            .getDurChapter(durChapterIndex, durChapterTitle, toc, totalChapterNum)
        newBook.durChapterTitle = toc[newBook.durChapterIndex].getDisplayTitle(
            ContentProcessor.get(newBook.name, newBook.origin).getTitleReplaceRules(),
            getUseReplaceRule()
        )
        newBook.durChapterPos = durChapterPos
        newBook.durChapterTime = durChapterTime
        newBook.group = group
        newBook.order = order
        newBook.customCoverUrl = customCoverUrl
        newBook.customIntro = customIntro
        newBook.customTag = customTag
        newBook.canUpdate = canUpdate
        if (config.fixedType) {
            newBook.type = type
        }
        newBook.readConfig = readConfig
        if (newBook.wordCount.isNullOrBlank()) {
            newBook.wordCount = wordCount
        }
        return newBook
    }

    fun createBookMark(): Bookmark {
        return Bookmark(
            bookName = name,
            bookAuthor = author,
        )
    }

    fun save() {
        applyTagGroupRulesForBook(this)
        if (appDb.bookDao.has(bookUrl)) {
            appDb.bookDao.update(this)
        } else {
            appDb.bookDao.insert(this)
        }
    }

    fun delete() {
        if (ReadBook.book?.bookUrl == bookUrl) {
            ReadBook.book = null
        }
        appDb.bookChapterDao.delByBook(bookUrl)
        appDb.bookDao.delete(this)
    }

    @Suppress("ConstPropertyName")
    companion object {
        const val QUICK_TRANSLATION_PRONOUN_MODE_KEY = "quickTranslationPronounMode"
        const val hTag = 2L
        const val rubyTag = 4L
        const val imgStyleDefault = "DEFAULT"
        const val imgStyleFull = "FULL"
        const val imgStyleText = "TEXT"
        const val imgStyleSingle = "SINGLE"
    }

    @Parcelize
    data class ReadConfig(
        var reverseToc: Boolean = false,
        var pageAnim: Int? = null,
        var reSegment: Boolean = false,
        var imageStyle: String? = null,
        var useReplaceRule: Boolean? = null,// 正文使用净化替换规则
        var delTag: Long = 0L,//去除标签
        var ttsEngine: String? = null,
        var splitLongChapter: Boolean = true,
        var readSimulating: Boolean = false,
        var startDate: String? = null,
        var startChapter: Int? = null,     // 用户设置的起始章节
        var dailyChapters: Int = 3,    // 用户设置的每日更新章节数

        val mangaColorFilter: String? = null,
        var mangaScrollMode: Int? = null,
        var webtoonSidePaddingDp: Int? = null,
        var mangaBackground: String? = null,

        var fixedType: Boolean = false, // 固定书籍类型,不随书源更新

        var translationMode: Boolean = false, // 是否启用翻译阅读模式
        var bilingualMode: Boolean = false, // Chế độ đọc song ngữ (câu gốc trên câu dịch)
        var bilingualStyle: String? = null, // RUBY_FLOW, RUBY_LINE, PARALLEL_COLUMN, BLOCK_CARD, TARGET_ONLY
        var readerContentMode: String? = null,
        var inheritSeriesMemory: Boolean = false, // Kế thừa bộ nhớ bộ truyện từ các sách cùng nhóm
        var detectedSourceLanguage: String? = null, // Ngôn ngữ nguồn tự động nhận diện ("vi", "zh", "en", ...)
        var rewritePresetId: String? = null, // ID preset viết lại AI đã chọn cho sách
        var customTranslationPrompt: String? = null, // Prompt dịch đã chỉnh sửa riêng cho sách
        var translationPromptSourcePresetId: String? = null, // ID preset gốc mà prompt được copy từ (UI only)
        var customRewritePrompt: String? = null, // Prompt viết lại AI đã chỉnh sửa riêng cho sách
        var rewritePromptSourcePresetId: String? = null, // ID preset gốc của rewrite prompt (UI only)
        var mlKitSourceLanguage: String? = null, // Ngôn ngữ nguồn ML Kit riêng cho sách ("auto", "zh", "ja", "ko", "en", ...)
        var mlKitTargetLanguage: String? = null, // Ngôn ngữ đích ML Kit riêng cho sách ("vi", "en", "ja", ...)
        var translationModelProfileId: String? = null, // Model AI riêng cho sách
        var translationRouteProfileId: String? = null, // Combo AI (Route Profile) riêng cho sách
        var translationPresetId: String? = null, // Preset dịch thuật riêng cho sách
    ) : Parcelable

    class Converters {

        @TypeConverter
        fun readConfigToString(config: ReadConfig?): String = GSON.toJson(config)

        @TypeConverter
        fun stringToReadConfig(json: String?) = GSON.fromJsonObject<ReadConfig>(json).getOrNull()
    }
}

private fun String.hasCjkChars(): Boolean {
    for (ch in this) {
        val code = ch.code
        if (code in 0x4E00..0x9FFF || code in 0x3400..0x4DBF || code in 0x20000..0x2A6DF ||
            code in 0xF900..0xFAFF || code in 0x3040..0x309F || code in 0x30A0..0x30FF ||
            code in 0xAC00..0xD7AF || code in 0x3100..0x312F
        ) {
            return true
        }
    }
    return false
}

private fun String.hasVietnameseDiacritics(): Boolean {
    val vnChars = "àáảãạăắằẳẵặâấầẩẫậđèéẻẽẹêếềểễệìíỉĩịòóỏõọôốồổỗộơớờởỡợùúủũụưứừửữựỳýỷỹỵ"
    var count = 0
    for (ch in this) {
        if (ch.lowercaseChar() in vnChars) count++
    }
    return count >= 1
}
