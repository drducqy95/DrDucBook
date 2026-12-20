package io.legado.app.help.config

import android.app.Application
import android.net.Uri
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import splitties.init.injectAsAppCtx
import java.io.ByteArrayInputStream
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35])
class ThemeImportExportTest {

    private val app: Application
        get() = RuntimeEnvironment.getApplication()

    @Before
    fun setup() {
        app.injectAsAppCtx()
    }

    @Test
    fun readAssetBytesReadsRegularFilesAndRespectsSizeCap() {
        val file = File(app.cacheDir, "theme_asset_ok.bin").apply {
            writeBytes(byteArrayOf(1, 2, 3, 4))
        }
        assertArrayEquals(byteArrayOf(1, 2, 3, 4), ThemeImportExport.readAssetBytes(file.absolutePath))
        assertNull(ThemeImportExport.readAssetBytes(File(app.cacheDir, "missing.bin").absolutePath))
    }

    @Test
    fun readAssetBytesReadsContentUriAndDropsOversizedStreams() {
        val smallUri = Uri.parse("content://theme.test/small")
        val smallBytes = "theme-bg-bytes".toByteArray(Charsets.UTF_8)
        shadowOf(app.contentResolver).registerInputStream(smallUri, ByteArrayInputStream(smallBytes))
        assertArrayEquals(smallBytes, ThemeImportExport.readAssetBytes(smallUri.toString()))

        val oversizedUri = Uri.parse("content://theme.test/huge")
        val hugeBytes = ByteArray(16 * 1024 * 1024)
        shadowOf(app.contentResolver).registerInputStream(oversizedUri, ByteArrayInputStream(hugeBytes))
        assertNull(ThemeImportExport.readAssetBytes(oversizedUri.toString()))
    }
}
