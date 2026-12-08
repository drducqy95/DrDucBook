package io.legado.app.model.localBook

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.ParcelFileDescriptor
import io.legado.app.constant.AppLog
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookChapter
import io.legado.app.help.book.BookHelp
import io.legado.app.utils.FileUtils
import io.legado.app.utils.GSON
import io.legado.app.utils.encodeURI
import io.legado.app.utils.isXml
import io.legado.app.utils.printOnDebug
import me.ag2s.epublib.domain.EpubBook
import me.ag2s.epublib.domain.Resource
import me.ag2s.epublib.domain.TOCReference
import me.ag2s.epublib.epub.EpubReader
import me.ag2s.epublib.util.zip.AndroidZipFile
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import org.jsoup.parser.Parser
import org.jsoup.select.Elements
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.net.URI
import java.net.URLDecoder
import java.nio.charset.Charset
import java.util.zip.ZipInputStream

class EpubFile(var book: Book) {

    companion object : BaseLocalBookParse {
        private const val MAX_EPUB_CSS_CHARS = 1_048_576
        private var eFile: EpubFile? = null

        @Synchronized
        private fun getEFile(book: Book): EpubFile {
            if (eFile == null || eFile?.book?.bookUrl != book.bookUrl) {
                eFile = EpubFile(book)
                //对于Epub文件默认不启用替换
                //io.legado.app.data.entities.Book getUseReplaceRule
                return eFile!!
            }
            eFile?.book = book
            return eFile!!
        }

        @Synchronized
        override fun getChapterList(book: Book): ArrayList<BookChapter> {
            return getEFile(book).getChapterList()
        }

        @Synchronized
        override fun getContent(book: Book, chapter: BookChapter): String? {
            return getEFile(book).getContent(chapter)
        }

        @Synchronized
        override fun getImage(
            book: Book,
            href: String
        ): InputStream? {
            return getEFile(book).getImage(href)
        }

        @Synchronized
        override fun upBookInfo(book: Book) {
            return getEFile(book).upBookInfo()
        }

        fun clear() {
            eFile = null
        }
    }

    private var mCharset: Charset = Charset.defaultCharset()

    /**
     *持有引用，避免被回收
     */
    private var fileDescriptor: ParcelFileDescriptor? = null
    private var zipFile: java.util.zip.ZipFile? = null
    private var epubBook: EpubBook? = null
        get() {
            if (field == null || (fileDescriptor == null && zipFile == null)) {
                field = readEpub()
            }
            return field
        }
    private var epubBookContents: List<Resource>? = null
        get() {
            if (field == null || (fileDescriptor == null && zipFile == null)) {
                field = epubBook?.contents
            }
            return field
        }

    init {
        upBookCover(true)
    }

    /**
     * 重写epub文件解析代码，直接读出压缩包文件生成Resources给epublib，这样的好处是可以逐一修改某些文件的格式错误
     */
    private fun readEpub(): EpubBook? {
        return kotlin.runCatching {
            runCatching { BookHelp.getEpubFile(book) }.getOrNull()?.let { zf ->
                this.zipFile = zf
                return@runCatching EpubReader().readEpubLazy(zf, "utf-8")
            }
            BookHelp.getBookPFD(book)?.let {
                fileDescriptor = it
                val zipFile = AndroidZipFile(it, book.originName)
                EpubReader().readEpubLazy(zipFile, "utf-8")
            }
        }.onFailure {
            AppLog.put("读取Epub文件失败\n${it.localizedMessage}", it)
            it.printOnDebug()
        }.getOrNull()
    }

    private fun getContent(chapter: BookChapter): String? {
        /*获取当前章节文本*/
        val contents = epubBookContents ?: return null
        val nextChapterFirstResourceHref = chapter.getVariable("nextUrl")?.substringBeforeLast("#").orEmpty()
        val currentChapterFirstResourceHref = chapter.url.substringBeforeLast("#")
        val isLastChapter = nextChapterFirstResourceHref.isBlank()
        val startFragmentId = chapter.startFragmentId
        val endFragmentId = chapter.endFragmentId
        val elements = Elements()
        var findChapterFirstSource = false
        val includeNextChapterResource = !endFragmentId.isNullOrBlank()
        /*一些书籍依靠href索引的resource会包含多个章节，需要依靠fragmentId来截取到当前章节的内容*/
        /*注:这里较大增加了内容加载的时间，所以首次获取内容后可存储到本地cache，减少重复加载*/
        for (res in contents) {
            if (!findChapterFirstSource) {
                if (currentChapterFirstResourceHref != res.href) continue
                findChapterFirstSource = true
                // 第一个xhtml文件
                elements.add(
                    getBody(res, startFragmentId, endFragmentId)
                )
                // 不是最后章节 且 已经遍历到下一章节的内容时停止
                if (!isLastChapter && res.href == nextChapterFirstResourceHref) break
                continue
            }
            if (nextChapterFirstResourceHref != res.href) {
                // 其余部分
                elements.add(getBody(res, null, null))
            } else {
                // 下一章节的第一个xhtml
                if (includeNextChapterResource) {
                    //有Fragment 则添加到上一章节
                    elements.add(getBody(res, null, endFragmentId))
                }
                break
            }
        }
        //title标签中的内容不需要显示在正文中，去除
        elements.select("title").remove()
        if (chapter.getVariable("epubTitleDerivedFromBody") == "true" &&
            !chapter.title.contains("mục lục", ignoreCase = true) &&
            !chapter.url.contains("toc", ignoreCase = true)
        ) {
            elements.select("h1, h2, h3, h4, h5, h6")
                .firstOrNull { it.text().trim().equals(chapter.title.trim(), ignoreCase = true) }
                ?.remove()
        }
        elements.select("[style*=display:none]").remove()
        elements.select("img[src=\"cover.jpeg\"]").forEachIndexed { i, it ->
            if (i > 0) it.remove()
        }
        elements.select("img").forEach { image ->
            image.attributes().asList()
                .filter { it.key.startsWith("on", ignoreCase = true) }
                .forEach { image.removeAttr(it.key) }
        }
        val tag = Book.rubyTag
        if (book.getDelTag(tag)) {
            elements.select("rp, rt").remove()
        }

        // Bóc tách chú thích chân trang (EPUB 3 in-page footnotes)
        runCatching {
            val footnoteMap = linkedMapOf<String, String>()
            val noterefLinks = elements.select("a[epub\\:type=noteref], a.noteref")
            noterefLinks.forEach { a ->
                val href = a.attr("href").trim()
                val noteId = a.text().trim()
                if (href.contains("#")) {
                    val targetFile = href.substringBefore("#")
                    val fragmentId = href.substringAfter("#")
                    val noteRes = if (targetFile.isNotEmpty()) {
                        val resolved = runCatching {
                            val base = chapter.url.encodeURI()
                            URLDecoder.decode(URI(base).resolve(targetFile.encodeURI()).toString(), "UTF-8")
                        }.getOrNull() ?: targetFile
                        epubBook?.resources?.getByHref(resolved)
                            ?: epubBook?.resources?.getByHref(targetFile)
                            ?: epubBook?.resources?.getAll()?.firstOrNull { it.href.endsWith(targetFile) }
                    } else {
                        null
                    }
                    if (noteRes != null) {
                        val noteDoc = Jsoup.parse(String(noteRes.data, mCharset))
                        val noteEl = noteDoc.getElementById(fragmentId)
                        val noteText = noteEl?.text()?.trim()
                        if (!noteText.isNullOrEmpty()) {
                            footnoteMap[noteId] = noteText
                        }
                    }
                }
                a.tagName("sup")
                a.addClass("noteref")
            }
            if (footnoteMap.isNotEmpty()) {
                chapter.putVariable("epub_footnotes", GSON.toJson(footnoteMap))
            }
        }

        return EpubReaderContentFormatter.format(elements)
    }

    private fun getBody(res: Resource, startFragmentId: String?, endFragmentId: String?): Element {
        /**
         * <image width="1038" height="670" xlink:href="..."/>
         * ...titlepage.xhtml
         * 大多数epub文件的封面页都会带有cover，可以一定程度上解决封面读取问题
         */
        val rawHtml = String(res.data, mCharset)
        if ((res.href.contains("titlepage.xhtml") || res.href.contains("cover")) &&
            !rawHtml.contains("<img", ignoreCase = true) &&
            !rawHtml.contains("<image", ignoreCase = true)
        ) {
            return Jsoup.parseBodyFragment("<img src=\"cover.jpeg\" />")
        }

        // Jsoup可能会修复不规范的xhtml文件 解析处理后再获取
        val document = Jsoup.parse(rawHtml)
        var bodyElement = document.body()
        val styleSheets = collectStyleSheets(document, res)
        bodyElement.select("script").remove()
        // 获取body对应的文本
        var bodyString = bodyElement.outerHtml()
        val originBodyString = bodyString
        /**
         * 某些xhtml文件 章节标题和内容不在一个节点或者不是兄弟节点
         * <div>
         *    <a class="mulu1>目录1</a>
         * </div>
         * <p>....</p>
         * <div>
         *    <a class="mulu2>目录2</a>
         * </div>
         * <p>....</p>
         * 先找到FragmentId对应的Element 然后直接截取之间的html
         */
        if (!startFragmentId.isNullOrBlank()) {
            bodyElement.getElementById(startFragmentId)?.outerHtml()?.let {
                val tagStart = it.substringBefore("\n")
                bodyString = tagStart + bodyString.substringAfter(tagStart)
            }
        }
        if (!endFragmentId.isNullOrBlank() && endFragmentId != startFragmentId) {
            bodyElement.getElementById(endFragmentId)?.outerHtml()?.let {
                val tagStart = it.substringBefore("\n")
                bodyString = bodyString.substringBefore(tagStart)
            }
        }
        //截取过再重新解析
        if (bodyString != originBodyString) {
            bodyElement = Jsoup.parse(bodyString).body()
        }
        styleSheets.takeIf(String::isNotBlank)?.let { css ->
            bodyElement.prependElement("style").appendText(css)
        }
        /*选择去除正文中的H标签，部分书籍标题与阅读标题重复待优化*/
        val tag = Book.hTag
        if (book.getDelTag(tag)) {
            bodyElement.run {
                select("h1, h2, h3, h4, h5, h6").remove()
                //getElementsMatchingOwnText(chapter.title)?.remove()
            }
        }
        bodyElement.select("image").forEach {
            it.tagName("img", Parser.NamespaceHtml)
            it.attr("src", it.attr("xlink:href"))
        }
        bodyElement.select("img").forEach {
            val src = it.attr("src").trim().encodeURI()
            val href = res.href.encodeURI()
            val resolvedHref = URLDecoder.decode(URI(href).resolve(src).toString(), "UTF-8")
            it.attr("src", resolvedHref)
        }
        bodyElement.select("a[href]").forEach { a ->
            val href = a.attr("href").trim()
            if (!href.startsWith("http://") && !href.startsWith("https://") && !href.startsWith("mailto:") && !href.startsWith("tel:")) {
                runCatching {
                    val baseHref = res.href.encodeURI()
                    val targetUri = href.encodeURI()
                    val resolved = URLDecoder.decode(URI(baseHref).resolve(targetUri).toString(), "UTF-8")
                    a.attr("href", resolved)
                }
            }
        }
        return bodyElement
    }

    private fun collectStyleSheets(document: Document, res: Resource): String {
        val css = StringBuilder()
        document.select("style").forEach { style ->
            if (css.length < MAX_EPUB_CSS_CHARS) css.append(style.data()).append('\n')
        }
        document.select("link[rel~=(?i)stylesheet][href]").forEach { link ->
            if (css.length >= MAX_EPUB_CSS_CHARS) return@forEach
            val linkedHref = runCatching {
                val base = res.href.encodeURI()
                val href = link.attr("href").trim().encodeURI()
                URLDecoder.decode(URI(base).resolve(href).toString(), "UTF-8")
            }.getOrNull() ?: return@forEach
            val linkedResource = epubBook?.resources?.getByHref(linkedHref) ?: return@forEach
            val remaining = MAX_EPUB_CSS_CHARS - css.length
            css.append(String(linkedResource.data, mCharset).take(remaining)).append('\n')
        }
        return css.toString()
    }

    private fun getImage(href: String): InputStream? {
        val decoded = runCatching { URLDecoder.decode(href, "UTF-8") }.getOrNull() ?: href
        val abHref = decoded.substringBefore('?').substringBefore('#').trim()
        val strippedHref = abHref.removePrefix("/").removePrefix("OEBPS/").removePrefix("OPS/").removePrefix("../")
        val fileName = abHref.substringAfterLast('/')
        AppLog.putDebug("EpubFile.getImage href=$href abHref=$abHref stripped=$strippedHref fn=$fileName")

        // 1. If explicit cover.jpeg
        if (abHref == "cover.jpeg") {
            val coverData = runCatching { epubBook?.coverImage?.data }.getOrNull()
            if (coverData != null && coverData.isNotEmpty()) {
                return ByteArrayInputStream(coverData)
            }
        }

        // 2. Search resources in epubBook
        val resources = epubBook?.resources
        if (resources != null) {
            val candidateHrefs = listOf(
                abHref,
                strippedHref,
                "OEBPS/$strippedHref",
                "OPS/$strippedHref"
            )
            for (cand in candidateHrefs) {
                val res = resources.getByHref(cand)
                val streamBytes = runCatching { res?.inputStream?.use { it.readBytes() } }.getOrNull()
                if (streamBytes != null && streamBytes.isNotEmpty()) {
                    return ByteArrayInputStream(streamBytes)
                }
                val data = runCatching { res?.data }.getOrNull()
                if (data != null && data.isNotEmpty()) {
                    return ByteArrayInputStream(data)
                }
            }

            val matchedRes = resources.getAll().firstOrNull {
                it.href.substringAfterLast('/').equals(fileName, ignoreCase = true)
            } ?: if (fileName.contains("cover", ignoreCase = true)) {
                epubBook?.coverImage ?: resources.getAll().firstOrNull {
                    it.mediaType?.name?.startsWith("image/") == true &&
                        (it.href.contains("cover", ignoreCase = true) || it.id.contains("cover", ignoreCase = true))
                }
            } else if (fileName.contains("endpaper", ignoreCase = true)) {
                resources.getAll().firstOrNull {
                    it.mediaType?.name?.startsWith("image/") == true &&
                        (it.href.contains("endpaper", ignoreCase = true) || it.id.contains("endpaper", ignoreCase = true))
                }
            } else null

            if (matchedRes != null) {
                val streamBytes = runCatching { matchedRes.inputStream?.use { it.readBytes() } }.getOrNull()
                if (streamBytes != null && streamBytes.isNotEmpty()) {
                    return ByteArrayInputStream(streamBytes)
                }
                val matchedData = runCatching { matchedRes.data }.getOrNull()
                if (matchedData != null && matchedData.isNotEmpty()) {
                    return ByteArrayInputStream(matchedData)
                }
            }
        }

        // 3. Direct ZipFile access via BookHelp.getEpubFile
        runCatching {
            val zf = runCatching { BookHelp.getEpubFile(book) }.getOrNull()
            if (zf != null) {
                val candidateNames = listOf(
                    abHref,
                    strippedHref,
                    "OEBPS/$strippedHref",
                    "OPS/$strippedHref"
                )
                for (cand in candidateNames) {
                    val entry = zf.getEntry(cand)
                    if (entry != null) {
                        val bytes = zf.getInputStream(entry).use { it.readBytes() }
                        if (bytes.isNotEmpty()) {
                            return ByteArrayInputStream(bytes)
                        }
                    }
                }
                val matchedEntry = zf.entries().asSequence().firstOrNull { e ->
                    val n = e.name
                    !e.isDirectory && (
                        n.substringAfterLast('/').equals(fileName, ignoreCase = true) ||
                        n.endsWith("/$strippedHref", ignoreCase = true) ||
                        (fileName.contains("cover", ignoreCase = true) && n.contains("cover", ignoreCase = true) && !n.endsWith(".xhtml", ignoreCase = true) && !n.endsWith(".html", ignoreCase = true)) ||
                        (fileName.contains("endpaper", ignoreCase = true) && n.contains("endpaper", ignoreCase = true) && !n.endsWith(".xhtml", ignoreCase = true) && !n.endsWith(".html", ignoreCase = true))
                    )
                }
                if (matchedEntry != null) {
                    val bytes = zf.getInputStream(matchedEntry).use { it.readBytes() }
                    if (bytes.isNotEmpty()) {
                        return ByteArrayInputStream(bytes)
                    }
                }
            }
        }

        // 4. Fallback: Stream-based Zip extraction from book file
        runCatching {
            val pfd = BookHelp.getBookPFD(book)
            val stream = if (pfd != null) ParcelFileDescriptor.AutoCloseInputStream(pfd)
                         else runCatching { LocalBook.getBookInputStream(book) }.getOrNull()
            stream?.use { inputStream ->
                ZipInputStream(inputStream).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        if (!entry.isDirectory) {
                            val name = entry.name
                            val isMatch = name.equals(abHref, ignoreCase = true) ||
                                name.equals(strippedHref, ignoreCase = true) ||
                                name.endsWith("/$strippedHref", ignoreCase = true) ||
                                name.substringAfterLast('/').equals(fileName, ignoreCase = true) ||
                                (fileName.contains("cover", ignoreCase = true) && name.contains("cover", ignoreCase = true) && !name.endsWith(".xhtml", ignoreCase = true) && !name.endsWith(".html", ignoreCase = true)) ||
                                (fileName.contains("endpaper", ignoreCase = true) && name.contains("endpaper", ignoreCase = true) && !name.endsWith(".xhtml", ignoreCase = true) && !name.endsWith(".html", ignoreCase = true))
                            if (isMatch) {
                                val bytes = zis.readBytes()
                                if (bytes.isNotEmpty()) {
                                    android.util.Log.e("LegadoImg", "Fallback extracted image $name (${bytes.size} bytes)")
                                    return ByteArrayInputStream(bytes)
                                }
                            }
                        }
                        entry = zis.nextEntry
                    }
                }
            }
        }.onFailure {
            android.util.Log.e("LegadoImg", "Direct zip fallback failed for $href", it)
            it.printOnDebug()
        }

        return null
    }

    private fun upBookCover(fastCheck: Boolean = false) {
        try {
            epubBook?.let {
                if (book.coverUrl.isNullOrEmpty()) {
                    book.coverUrl = LocalBook.getCoverPath(book)
                }
                if (fastCheck && File(book.coverUrl!!).exists()) {
                    return
                }
                /*部分书籍DRM处理后，封面获取异常，待优化*/
                var coverStream = it.coverImage?.inputStream
                if (coverStream == null) {
                    val coverRes = it.resources?.getAll()?.firstOrNull { res ->
                        res.properties?.contains("cover-image", ignoreCase = true) == true ||
                            (res.mediaType?.name?.startsWith("image/") == true &&
                                (res.id.contains("cover", ignoreCase = true) || res.href.contains("cover", ignoreCase = true)))
                    }
                    coverStream = coverRes?.inputStream
                }
                coverStream?.use { input ->
                    val cover = BitmapFactory.decodeStream(input)
                    if (cover != null) {
                        val out = FileOutputStream(FileUtils.createFileIfNotExist(book.coverUrl!!))
                        cover.compress(Bitmap.CompressFormat.JPEG, 90, out)
                        out.flush()
                        out.close()
                    }
                } ?: AppLog.putDebug("Epub: 封面获取为空. path: ${book.bookUrl}")
            }
        } catch (e: Exception) {
            AppLog.put("加载书籍封面失败\n${e.localizedMessage}", e)
            e.printOnDebug()
        }
    }

    private fun upBookInfo() {
        if (epubBook == null) {
            eFile = null
            book.intro = "书籍导入异常"
        } else {
            upBookCover()
            val metadata = epubBook!!.metadata
            book.name = metadata.firstTitle
            if (book.name.isEmpty()) {
                book.name = book.originName.replace(".epub", "")
            }

            if (metadata.authors.isNotEmpty()) {
                val author =
                    metadata.authors[0].toString().replace("^, |, $".toRegex(), "")
                book.author = author
            }
            if (metadata.descriptions.isNotEmpty()) {
                val desc = metadata.descriptions[0]
                book.intro = if (desc.isXml()) {
                    Jsoup.parse(metadata.descriptions[0]).text()
                } else {
                    desc
                }
            }
        }
    }

    private fun getChapterList(): ArrayList<BookChapter> {
        val chapterList = ArrayList<BookChapter>()
        epubBook?.let { eBook ->
            val refs = eBook.tableOfContents.tocReferences
            if (refs == null || refs.isEmpty()) {
                AppLog.putDebug("Epub: NCX file parse error, check the file: ${book.bookUrl}")
                val spineReferences = eBook.spine.spineReferences
                var i = 0
                val size = spineReferences.size
                while (i < size) {
                    val resource = spineReferences[i].resource
                    val html = String(resource.data, mCharset)
                    val resolvedTitle = EpubTitleResolver.resolve(
                        resourceTitle = resource.title,
                        html = html,
                        fallback = if (i == 0) "封面" else "--卷首--",
                    )
                    val chapter = BookChapter()
                    chapter.index = i
                    chapter.bookUrl = book.bookUrl
                    chapter.url = resource.href
                    chapter.title = resolvedTitle.value
                    if (resolvedTitle.derivedFromBody) {
                        chapter.putVariable("epubTitleDerivedFromBody", "true")
                    }
                    chapterList.lastOrNull()?.putVariable("nextUrl", chapter.url)
                    chapterList.add(chapter)
                    i++
                }
            } else {
                parseFirstPage(chapterList, refs)
                parseMenu(chapterList, refs, 0)
                for (i in chapterList.indices) {
                    chapterList[i].index = i
                }
            }
        }
        return chapterList
    }

    /*获取书籍起始页内容。部分书籍第一章之前存在封面，引言，扉页等内容*/
    /*tile获取不同书籍风格杂乱，格式化处理待优化*/
    private var durIndex = 0
    private fun parseFirstPage(
        chapterList: ArrayList<BookChapter>,
        refs: List<TOCReference>?
    ) {
        val contents = epubBook?.contents
        if (epubBook == null || contents == null || refs == null) return
        val firstRef = refs.firstOrNull { it.resource != null } ?: return
        var i = 0
        durIndex = 0
        while (i < contents.size) {
            val content = contents[i]
            if (!content.mediaType.toString().contains("htm")) {
                i++
                continue
            }
            /**
             * 检索到第一章href停止
             * completeHref可能有fragment(#id) 必须去除
             * fix https://github.com/gedoor/legado/issues/1932
             */
            if (firstRef.completeHref.substringBeforeLast("#") == content.href) break
            val chapter = BookChapter()
            val html = String(epubBook!!.resources.getByHref(content.href).data, mCharset)
            val resolvedTitle = EpubTitleResolver.resolve(
                resourceTitle = content.title,
                html = html,
                fallback = "--卷首--",
            )
            chapter.bookUrl = book.bookUrl
            chapter.title = resolvedTitle.value
            if (resolvedTitle.derivedFromBody) {
                chapter.putVariable("epubTitleDerivedFromBody", "true")
            }
            chapter.url = content.href
            chapter.startFragmentId =
                if (content.href.substringAfter("#") == content.href) null
                else content.href.substringAfter("#")

            chapterList.lastOrNull()?.endFragmentId = chapter.startFragmentId
            chapterList.lastOrNull()?.putVariable("nextUrl", chapter.url)
            chapterList.add(chapter)
            durIndex++
            i++
        }
    }

    private fun parseMenu(
        chapterList: ArrayList<BookChapter>,
        refs: List<TOCReference>?,
        level: Int
    ) {
        refs?.forEach { ref ->
            if (ref.resource != null) {
                val chapter = BookChapter()
                chapter.bookUrl = book.bookUrl
                chapter.title = ref.title
                chapter.url = ref.completeHref
                chapter.startFragmentId = ref.fragmentId
                chapterList.lastOrNull()?.endFragmentId = chapter.startFragmentId
                chapterList.lastOrNull()?.putVariable("nextUrl", chapter.url)
                chapterList.add(chapter)
                durIndex++
            }
            if (ref.children != null && ref.children.isNotEmpty()) {
                chapterList.lastOrNull()?.isVolume = true
                parseMenu(chapterList, ref.children, level + 1)
            }
        }
    }


    protected fun finalize() {
        runCatching { fileDescriptor?.close() }
        runCatching { zipFile?.close() }
    }

}
