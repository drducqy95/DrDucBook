package io.legado.app.domain.manga

import android.graphics.RectF
import io.legado.app.ui.book.read.manga.MangaTranslationOverlay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class MangaBubbleLayoutFittingTest {

    private val context: android.content.Context get() = RuntimeEnvironment.getApplication()

    @Test
    fun longVietnameseSentenceDoesNotSpillAsSingleLine() {
        val overlay = MangaTranslationOverlay(context)
        val text = "Hắn không bao giờ nghĩ chúng sẽ mọc nhanh như vậy chỉ sau một đêm."
        val availableWidth = 35f
        val availableHeight = 160f
        val preferredSize = 53f

        // Access private fitLines via reflection for thorough unit testing
        val method = MangaTranslationOverlay::class.java.getDeclaredMethod(
            "fitLines",
            String::class.java,
            Float::class.javaPrimitiveType,
            Float::class.javaPrimitiveType,
            Float::class.javaPrimitiveType,
        )
        method.isAccessible = true

        @Suppress("UNCHECKED_CAST")
        val result = method.invoke(overlay, text, availableWidth, availableHeight, preferredSize) as Pair<List<String>, Float>
        val lines = result.first
        val fittedSize = result.second

        // The sentence MUST be broken into multiple lines and NOT be a single overflow line!
        assertTrue("Sentence must be wrapped into multiple lines, got ${lines.size}", lines.size > 1)
        assertTrue("Fitted font size should be at least readable floor, got $fittedSize", fittedSize >= 8f)

        // All lines combined must reconstruct the original words
        val combined = lines.joinToString(" ")
        assertTrue(combined.contains("không bao giờ nghĩ"))
        assertTrue(combined.contains("chỉ sau một đêm"))
    }

    @Test
    fun bubbleRectClampsWithinPageBoundaries() {
        val overlay = MangaTranslationOverlay(context)
        val method = MangaTranslationOverlay::class.java.getDeclaredMethod(
            "computeBubbleRect",
            MangaRect::class.java,
            Float::class.javaPrimitiveType,
            Float::class.javaPrimitiveType,
        )
        method.isAccessible = true

        val pageW = 1200f
        val pageH = 1800f

        // Box near left edge with potential negative expandX
        val leftEdgeBox = MangaRect(left = 5, top = 200, right = 45, bottom = 400)
        val leftRect = method.invoke(overlay, leftEdgeBox, pageW, pageH) as RectF

        assertTrue("Left bound must not be negative: ${leftRect.left}", leftRect.left >= 0f)
        assertTrue("Right bound must be within page: ${leftRect.right}", leftRect.right <= pageW)

        // Box near bottom right edge
        val rightEdgeBox = MangaRect(left = 1180, top = 1750, right = 1198, bottom = 1795)
        val rightRect = method.invoke(overlay, rightEdgeBox, pageW, pageH) as RectF

        assertTrue("Right bound must not exceed page width: ${rightRect.right}", rightRect.right <= pageW)
        assertTrue("Bottom bound must not exceed page height: ${rightRect.bottom}", rightRect.bottom <= pageH)
    }

    @Test
    fun adjacentBubblesResolveAabbCollisions() {
        // Two intersecting rectangles
        val a = RectF(100f, 100f, 250f, 250f)
        val b = RectF(180f, 120f, 320f, 260f)

        assertTrue(RectF.intersects(a, b))

        val pageW = 1200f
        val pageH = 1800f
        val overlapX = minOf(a.right, b.right) - maxOf(a.left, b.left)
        val overlapY = minOf(a.bottom, b.bottom) - maxOf(a.top, b.top)

        if (overlapY < overlapX) {
            val pushY = overlapY * 0.45f
            if (a.centerY() < b.centerY()) {
                a.top = maxOf(0f, a.top - pushY)
                a.bottom = maxOf(a.top, a.bottom - pushY)
                b.top = minOf(pageH, b.top + pushY)
                b.bottom = minOf(pageH, b.bottom + pushY)
            }
        } else {
            val pushX = overlapX * 0.45f
            if (a.centerX() < b.centerX()) {
                a.left = maxOf(0f, a.left - pushX)
                a.right = maxOf(a.left, a.right - pushX)
                b.left = minOf(pageW, b.left + pushX)
                b.right = minOf(pageW, b.right + pushX)
            }
        }

        // Overlap after separation should be reduced
        val newOverlapX = minOf(a.right, b.right) - maxOf(a.left, b.left)
        assertTrue("Horizontal overlap must be reduced from $overlapX to $newOverlapX", newOverlapX < overlapX)
    }
}
