package io.legado.app.utils

import com.script.ScriptBindings
import com.script.rhino.RhinoScriptEngine
import io.legado.app.data.appDb
import io.legado.app.data.entities.BookChapter
import io.legado.app.data.entities.SearchBook
import io.legado.app.exception.RegexTimeoutException
import io.legado.app.help.CrashHandler

/**
 * Character sequence wrapper enforcing cooperative regex timeout without spawning threads,
 * using `runBlocking`, or killing/restarting the host application process.
 */
private class DeadlineCharSequence(
    private val delegate: CharSequence,
    private val deadlineNanos: Long,
    private val regexDescription: String,
) : CharSequence {
    private var checks: Int = 0

    override val length: Int get() = delegate.length

    override fun get(index: Int): Char {
        if ((++checks and 0x3FF) == 0 && System.nanoTime() > deadlineNanos) {
            throw RegexTimeoutException(
                "Regex replacement timed out ($regexDescription) on input length=${delegate.length}"
            )
        }
        return delegate[index]
    }

    override fun subSequence(startIndex: Int, endIndex: Int): CharSequence =
        DeadlineCharSequence(delegate.subSequence(startIndex, endIndex), deadlineNanos, regexDescription)

    override fun toString(): String = delegate.toString()
}

/**
 * Cooperative timeout-guarded regex replacement (no `runBlocking` or process restart).
 */
fun CharSequence.replace(
    regex: Regex,
    replacement: String,
    timeout: Long,
    chapter: BookChapter? = null,
    book: SearchBook? = null
): String {
    val charSequence = this@replace
    val isJs = replacement.startsWith("@js:")
    val replacement1 = if (isJs) replacement.substring(4) else replacement
    val resolvedBook = if (isJs) {
        book ?: chapter?.bookUrl?.let {
            appDb.searchBookDao.getSearchBook(it) ?: appDb.bookDao.getBook(it)?.toSearchBook()
        }
    } else {
        null
    }
    val safeTimeoutMs = timeout.coerceAtLeast(100L)
    val deadlineNanos = System.nanoTime() + safeTimeoutMs * 1_000_000L
    val guardedInput = DeadlineCharSequence(charSequence, deadlineNanos, regex.pattern)
    return try {
        val pattern = regex.toPattern()
        val matcher = pattern.matcher(guardedInput)
        val stringBuffer = StringBuffer()
        while (matcher.find()) {
            if (System.nanoTime() > deadlineNanos) {
                throw RegexTimeoutException(
                    "Regex replacement timed out (${regex.pattern}) on input length=${charSequence.length}"
                )
            }
            if (isJs) {
                val jsResult = RhinoScriptEngine.run {
                    val bindings = ScriptBindings()
                    bindings["result"] = matcher.group()
                    bindings["chapter"] = chapter
                    bindings["book"] = resolvedBook
                    eval(replacement1, bindings)
                }.toString()
                val quotedResult = jsResult.quoteReplacementJs()
                matcher.appendReplacement(stringBuffer, quotedResult)
            } else {
                matcher.appendReplacement(stringBuffer, replacement1)
            }
        }
        matcher.appendTail(stringBuffer)
        stringBuffer.toString()
    } catch (e: RegexTimeoutException) {
        runCatching { CrashHandler.saveCrashInfo2File(e) }
        throw e
    }
}
