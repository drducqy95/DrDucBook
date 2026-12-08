package io.legado.app.nativecore

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class DrDucNativeBridgeTest {

    @Test
    fun `missing native library safely falls back without crashing JVM tests`() {
        if (!DrDucNativeBridge.isAvailable) {
            assertFalse(DrDucNativeBridge.isAvailable)
            assertNull(DrDucNativeBridge.pingVersionOrNull())
            assertNull(DrDucNativeBridge.qtNormalizeRawChinese("萬剑歸宗"))
            assertNull(DrDucNativeBridge.qtTranslateChapter(0L, 0L, "测试", 0))
            assertNull(DrDucNativeBridge.qtTranslateChapterMapped(0L, 0L, "测试", 0))
        }
    }
}
