package io.legado.app.model

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Size
import androidx.collection.LruCache
import com.drducbook.app.R
import io.legado.app.constant.AppLog.putDebug
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookSource
import io.legado.app.exception.NoStackTraceException
import io.legado.app.help.book.BookHelp
import io.legado.app.help.book.isEpub
import io.legado.app.help.book.isMobi
import io.legado.app.help.book.isPdf
import io.legado.app.help.config.AppConfig
import io.legado.app.model.localBook.EpubFile
import io.legado.app.model.localBook.MobiFile
import io.legado.app.model.localBook.PdfFile
import io.legado.app.utils.BitmapUtils
import io.legado.app.utils.FileUtils
import io.legado.app.utils.SvgUtils
import io.legado.app.utils.toastOnUi
import kotlinx.coroutines.Dispatchers.IO
import kotlinx.coroutines.withContext
import splitties.init.appCtx
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min

object ImageProvider {

    private val errorBitmap: Bitmap by lazy {
        BitmapFactory.decodeResource(appCtx.resources, R.drawable.image_loading_error)
    }

    /**
     * 缓存bitmap LruCache实现
     * filePath bitmap
     */
    private const val M = 1024 * 1024
    val cacheSize: Int
        get() {
            if (AppConfig.bitmapCacheSize !in 1..<2048) {
                AppConfig.bitmapCacheSize = 50
            }
            return AppConfig.bitmapCacheSize * M
        }

    val bitmapLruCache = BitmapLruCache()

    class BitmapLruCache : LruCache<String, Bitmap>(cacheSize) {

        private var removeCount = 0

        val count get() = putCount() + createCount() - evictionCount() - removeCount

        override fun sizeOf(key: String, value: Bitmap): Int {
            return value.byteCount
        }

        override fun entryRemoved(
            evicted: Boolean,
            key: String,
            oldValue: Bitmap,
            newValue: Bitmap?
        ) {
            if (!evicted) {
                synchronized(this) {
                    removeCount++
                }
            }
            // 移除 oldValue.recycle()。
            // 在 Android 8.0+ 像素内存由 GC 自动管理，手动回收容易导致 Canvas 绘制时崩溃。
            // 特别是在阅读页返回书架时，DisplayList 可能仍持有 Bitmap 引用。
        }

    }

    fun put(key: String, bitmap: Bitmap) {
        ensureLruCacheSize(bitmap)
        bitmapLruCache.put(key, bitmap)
    }

    fun get(key: String): Bitmap? {
        val bitmap = bitmapLruCache[key] ?: return null
        if (bitmap.isRecycled) {
            bitmapLruCache.remove(key)
            return null
        }
        return bitmap
    }

    fun remove(key: String): Bitmap? {
        return bitmapLruCache.remove(key)
    }

    private fun getNotRecycled(key: String): Bitmap? {
        val bitmap = bitmapLruCache[key] ?: return null
        if (bitmap.isRecycled) {
            bitmapLruCache.remove(key)
            return null
        }
        return bitmap
    }

    private fun ensureLruCacheSize(bitmap: Bitmap) {
        val lruMaxSize = bitmapLruCache.maxSize()
        val lruSize = bitmapLruCache.size()
        val byteCount = bitmap.byteCount
        val size = if (byteCount > lruMaxSize) {
            min(256 * M, (byteCount * 1.3).toInt())
        } else if (lruSize + byteCount > lruMaxSize && bitmapLruCache.count < 5) {
            min(256 * M, (lruSize + byteCount * 1.3).toInt())
        } else {
            lruMaxSize
        }
        if (size > lruMaxSize) {
            bitmapLruCache.resize(size)
        }
    }

    /**
     *缓存网络图片和epub图片
     */
    suspend fun cacheImage(
        book: Book,
        src: String,
        bookSource: BookSource?
    ): File {
        return withContext(IO) {
            val vFile = BookHelp.getImage(book, src)
            android.util.Log.e("LegadoImg", "cacheImage ENTER: src=$src vFile=${vFile.absolutePath} exists=${vFile.exists()}")
            if (!BookHelp.isImageExist(book, src)) {
                val isCover = book.isEpub && (src.contains("cover", ignoreCase = true) || src.contains("bìa", ignoreCase = true))
                // 1. Cover copy from book.coverUrl has highest priority (already available on disk)
                if (isCover) {
                    book.coverUrl?.let { coverPath ->
                        val cf = File(coverPath)
                        if (cf.exists() && cf.length() > 0) {
                            runCatching {
                                val parent = vFile.parentFile
                                if (parent != null && !parent.exists()) parent.mkdirs()
                                cf.copyTo(vFile, overwrite = true)
                                android.util.Log.e("LegadoImg", "cacheImage cover copy OK: size=${vFile.length()}")
                            }
                        }
                    }
                }
                // 2. Try EpubFile.getImage directly for EPUB images (endpaper, illustrations, etc.)
                if ((!vFile.exists() || vFile.length() == 0L) && book.isEpub) {
                    runCatching {
                        EpubFile.getImage(book, src)?.use { input ->
                            val parent = vFile.parentFile
                            if (parent != null && !parent.exists()) parent.mkdirs()
                            FileOutputStream(vFile).use { output ->
                                input.copyTo(output)
                            }
                            android.util.Log.e("LegadoImg", "cacheImage EpubFile.getImage OK: src=$src size=${vFile.length()}")
                        }
                    }.onFailure {
                        android.util.Log.e("LegadoImg", "cacheImage EpubFile.getImage FAIL: src=$src", it)
                    }
                }
                // Fallback: generic non-epub
                if (!vFile.exists()) {
                    val inputStream = when {
                        book.isEpub -> {
                            putDebug("ImageProvider.cacheImage epub retry: $src")
                            EpubFile.getImage(book, src)
                        }
                        book.isPdf -> PdfFile.getImage(book, src)
                        book.isMobi -> MobiFile.getImage(book, src)
                        else -> {
                            BookHelp.saveImage(bookSource, book, src)
                            null
                        }
                    }
                    android.util.Log.e("LegadoImg", "cacheImage fallback: $src -> hasStream=${inputStream != null}")
                    inputStream?.use { input ->
                        val parent = vFile.parentFile
                        if (parent != null && !parent.exists()) parent.mkdirs()
                        FileOutputStream(vFile).use { output ->
                            input.copyTo(output)
                        }
                    }
                }
            }
            android.util.Log.e("LegadoImg", "cacheImage EXIT: src=$src exists=${vFile.exists()} size=${if (vFile.exists()) vFile.length() else -1}")
            return@withContext vFile
        }
    }

    /**
     *获取图片宽度高度信息
     */
    suspend fun getImageSize(
        book: Book,
        src: String,
        bookSource: BookSource?
    ): Size {
        val file = cacheImage(book, src, bookSource)
        val op = BitmapFactory.Options()
        // inJustDecodeBounds如果设置为true,仅仅返回图片实际的宽和高,宽和高是赋值给opts.outWidth,opts.outHeight;
        op.inJustDecodeBounds = true
        if (file.exists() && file.length() > 0) {
            BitmapFactory.decodeFile(file.absolutePath, op)
        }
        if (op.outWidth < 1 && op.outHeight < 1) {
            if (book.isEpub) {
                runCatching {
                    EpubFile.getImage(book, src)?.use { stream ->
                        BitmapFactory.decodeStream(stream, null, op)
                    }
                }
            }
        }
        if (op.outWidth < 1 && op.outHeight < 1) {
            // Sơ cua cho Bìa và Tờ gác để TextChapterLayout không bao giờ bỏ qua ảnh
            if (src.contains("cover", ignoreCase = true) || src.contains("endpaper", ignoreCase = true)) {
                return Size(io.legado.app.ui.book.read.page.provider.ChapterProvider.visibleWidth.coerceAtLeast(1080), io.legado.app.ui.book.read.page.provider.ChapterProvider.visibleHeight.coerceAtLeast(1920))
            }
            //svg size
            val size = SvgUtils.getSize(file.absolutePath)
            if (size != null) return size
            putDebug("ImageProvider: $src Unsupported image type")
            android.util.Log.e("LegadoImg", "getImageSize: $src failed, fileExists=${file.exists()}, path=${file.absolutePath}")
            //file.delete() 重复下载
            return Size(errorBitmap.width, errorBitmap.height)
        }
        return Size(op.outWidth, op.outHeight)
    }

    /**
     *获取bitmap 使用LruCache缓存
     */
    fun getImage(
        book: Book,
        src: String,
        width: Int,
        height: Int? = null
    ): Bitmap {
        //src为空白时 可能被净化替换掉了 或者规则失效
        if (book.getUseReplaceRule() && src.isBlank()) {
            book.setUseReplaceRule(false)
            appCtx.toastOnUi(R.string.error_image_url_empty)
        }
        val vFile = BookHelp.getImage(book, src)
        android.util.Log.e("LegadoImg", "getImage ENTER: src=$src vFile=${vFile.absolutePath} exists=${vFile.exists()} size=${if (vFile.exists()) vFile.length() else -1}")
        
        val isCover = book.isEpub && (src.contains("cover", ignoreCase = true) || src.contains("bìa", ignoreCase = true))
        if (isCover) {
            book.coverUrl?.let { coverPath ->
                val cf = File(coverPath)
                if (cf.exists() && cf.length() > 0) {
                    val cached = getNotRecycled(coverPath) ?: getNotRecycled(vFile.absolutePath)
                    if (cached != null) return cached
                    runCatching {
                        if (!vFile.exists() || vFile.length() == 0L) {
                            vFile.parentFile?.mkdirs()
                            cf.copyTo(vFile, overwrite = true)
                        }
                        val bmp = BitmapUtils.decodeBitmap(coverPath, width.takeIf { it > 0 } ?: 1080, height?.takeIf { it > 0 })
                        if (bmp != null) {
                            put(vFile.absolutePath, bmp)
                            put(coverPath, bmp)
                            return bmp
                        }
                    }
                }
            }
        }

        if (!vFile.exists() || vFile.length() == 0L) {
            // Try EpubFile.getImage directly
            if (book.isEpub) {
                runCatching {
                    EpubFile.getImage(book, src)?.use { input ->
                        val bytes = input.readBytes()
                        if (bytes.isNotEmpty()) {
                            runCatching {
                                vFile.parentFile?.mkdirs()
                                vFile.writeBytes(bytes)
                            }
                            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                            if (bmp != null) {
                                put(vFile.absolutePath, bmp)
                                return bmp
                            }
                        }
                    }
                }.onFailure {
                    android.util.Log.e("LegadoImg", "getImage EpubFile FAIL: src=$src", it)
                }
            }
            // Fallback: PDF/MOBI
            if ((!vFile.exists() || vFile.length() == 0L) && (book.isPdf || book.isMobi)) {
                runCatching {
                    val stream = when {
                        book.isPdf -> PdfFile.getImage(book, src)
                        book.isMobi -> MobiFile.getImage(book, src)
                        else -> null
                    }
                    stream?.use { input ->
                        val parent = vFile.parentFile
                        if (parent != null && !parent.exists()) parent.mkdirs()
                        FileOutputStream(vFile).use { output ->
                            input.copyTo(output)
                        }
                    }
                }
            }
        }
        val cacheBitmap = getNotRecycled(vFile.absolutePath)
        if (cacheBitmap != null) return cacheBitmap
        return kotlin.runCatching {
            val bitmap = (if (vFile.exists() && vFile.length() > 0) BitmapUtils.decodeBitmap(vFile.absolutePath, width, height) else null)
                ?: (if (vFile.exists()) SvgUtils.createBitmap(vFile.absolutePath, width, height) else null)
                ?: (if (book.isEpub) {
                    EpubFile.getImage(book, src)?.use { stream ->
                        BitmapFactory.decodeStream(stream)
                    }
                } else null)
                ?: (if (book.isEpub && (src.contains("cover", ignoreCase = true) || src.contains("bìa", ignoreCase = true))) {
                    book.coverUrl?.takeIf { File(it).exists() }?.let { coverPath ->
                        BitmapUtils.decodeBitmap(coverPath, width, height)
                    }
                } else null)
                ?: throw NoStackTraceException(appCtx.getString(R.string.error_decode_bitmap))
            put(vFile.absolutePath, bitmap)
            bitmap
        }.onFailure {
            android.util.Log.e("LegadoImg", "decodeBitmap failed for $src at ${vFile.absolutePath}", it)
            // Lỗi thông thường thì lưu placeholder, riêng cover/endpaper thì không cache error để reader có thể nạp lại
            val isCoverOrEndpaper = src.contains("cover", ignoreCase = true) || src.contains("endpaper", ignoreCase = true)
            if (!isCoverOrEndpaper) {
                put(vFile.absolutePath, errorBitmap)
            }
        }.getOrDefault(errorBitmap)
    }

    suspend fun clear() {
        withContext(IO) {
            bitmapLruCache.evictAll()
        }
    }

}
