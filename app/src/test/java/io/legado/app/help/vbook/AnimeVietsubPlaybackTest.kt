package io.legado.app.help.vbook

import android.app.Application
import okhttp3.OkHttpClient
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import splitties.init.injectAsAppCtx
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35])
class AnimeVietsubPlaybackTest {

    @Test
    fun testAnimeVietsubChapAndTrack() {
        val app = org.robolectric.RuntimeEnvironment.getApplication()
        app.injectAsAppCtx()

        var auditDir = File("scratch/vbook_audit/AnimeVietsub/c7b62cd16e6c3b0b14496f77")
        if (!auditDir.isDirectory) auditDir = File("../scratch/vbook_audit/AnimeVietsub/c7b62cd16e6c3b0b14496f77")
        if (!auditDir.isDirectory) auditDir = File("scratch/vbook_audit/AnimeVietsub_QuocBao")
        if (!auditDir.isDirectory) auditDir = File("../scratch/vbook_audit/AnimeVietsub_QuocBao")
        assumeTrue("Skipping: local scratch/vbook_audit fixture not present in CI", auditDir.isDirectory)

        val pluginId = "c7b62cd16e6c3b0b14496f77"
        val pluginsRoot = File(app.filesDir, "vbook_plugins").apply { mkdirs() }
        val destDir = File(pluginsRoot, pluginId)
        auditDir.copyRecursively(destDir, overwrite = true)

        val client = OkHttpClient()
        val executor = VbookExecutor(app, pluginId, client)

        val input = "avs:track:%7B%22url%22%3A%22https%3A%2F%2Fstream.googleapiscdn.com%2Fplayer%2Fce8474c1f0c6705e221cd60c92319fbc4b4bbfb8d3508e2a53ec2c9a0ced6d06%3FnextName%3D02%22%2C%22referer%22%3A%22https%3A%2F%2Fwww.animevietsub.sale%2Fphim%2Fkoori-no-jouheki-2nd-season-a6093%2Ftap-01-115958.html%22%7D"

        val t0 = System.currentTimeMillis()
        val result = executor.executeScript(
            scriptName = "track.js",
            functionName = "execute",
            args = arrayOf(input),
            configUrl = "",
            configValues = emptyMap(),
        )
        val duration = System.currentTimeMillis() - t0
        println("TRACK FINISHED IN: ${duration}ms")
        println("TRACK RESULT LENGTH: ${result.length}")
        println("TRACK RESULT PREVIEW: ${result.take(300)}")

        assertTrue("Result should be success with code 0", result.contains("\"code\":0"))
        assertTrue("Result should contain EXTM3U manifest", result.contains("#EXTM3U"))
        assertTrue("Result should contain AES-128 key", result.contains("METHOD=AES-128"))
        assertTrue("Result should contain segments", result.contains("https://lh3.googleusercontent.com/"))
    }
}
