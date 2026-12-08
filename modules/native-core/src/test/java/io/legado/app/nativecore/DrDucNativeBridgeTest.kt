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
        }
    }
}
