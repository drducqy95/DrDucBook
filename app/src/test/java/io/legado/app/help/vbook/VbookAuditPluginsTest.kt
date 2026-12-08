package io.legado.app.help.vbook

import android.app.Application
import okhttp3.OkHttpClient
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import splitties.init.injectAsAppCtx
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35])
class VbookAuditPluginsTest {

    @Test
    fun auditPluginsValidation() {
        var auditDir = File("scratch/vbook_audit")
        if (!auditDir.isDirectory) {
            auditDir = File("../scratch/vbook_audit")
        }
        if (!auditDir.isDirectory) {
            println("No audit directory found at ${auditDir.absolutePath}")
            return
        }

        for (pluginFolder in auditDir.listFiles() ?: emptyArray()) {
            if (!pluginFolder.isDirectory) continue
            val pluginJson = File(pluginFolder, "plugin.json")
            if (!pluginJson.isFile) continue

            println("==================================================")
            println("AUDITING: ${pluginFolder.name}")
            try {
                val manifest = VbookPluginImporter.validatePlugin(pluginFolder)
                val meta = manifest.getJSONObject("metadata")
                println("SUCCESS validatePlugin: ${meta.optString("name")} by ${meta.optString("author")}")
            } catch (t: Throwable) {
                println("FAILED validatePlugin ${pluginFolder.name}: ${t.javaClass.simpleName} - ${t.message}")
                t.printStackTrace()
            }
        }
    }

    @Test
    fun auditPluginsGenExecution() {
        val app = org.robolectric.RuntimeEnvironment.getApplication()
        app.injectAsAppCtx()

        var auditDir = File("scratch/vbook_audit")
        if (!auditDir.isDirectory) {
            auditDir = File("../scratch/vbook_audit")
        }
        if (!auditDir.isDirectory) return

        val filesDir = app.filesDir ?: File("build/tmp/test_files")
        val pluginsRoot = File(filesDir, "vbook_plugins").apply { mkdirs() }
        val client = OkHttpClient.Builder().build()

        val testVectors = mapOf(
            "AnimeVsub_kychi" to Pair("gen.js", "https://animevsub.app/"),
            "Bilibili_Meo" to Pair("homecontent.encrypted.js", "https://www.bilibili.tv/vi/anime"),
            "Bilibili_QuocBao" to Pair("gen.js", "bili:recommend"),
            "Douyin_DuongDen" to Pair("search.js", "/follow"),
            "PhimFun_kychi" to Pair("gen.js", "https://phimfun.net/the-loai/phim-cap-nhat-1"),
            "TramB_DuongDen" to Pair("search.js", "index:order=2"),
        )

        for ((pluginName, vector) in testVectors) {
            val pluginFolder = File(auditDir, pluginName)
            if (!pluginFolder.isDirectory) continue

            val destDir = File(pluginsRoot, pluginName)
            pluginFolder.copyRecursively(destDir, overwrite = true)

            val (scriptName, input) = vector
            println("==================================================")
            println("EXECUTING $scriptName FOR: $pluginName with input='$input'")
            val executor = VbookExecutor(app, pluginName, client)

            try {
                val result = executor.executeScript(
                    scriptName = scriptName,
                    functionName = "execute",
                    args = arrayOf(input, "1"),
                    configUrl = "",
                    configValues = emptyMap(),
                )
                println("SUCCESS execution of $scriptName for $pluginName:")
                println("Result: ${result.take(500)}")
            } catch (t: Throwable) {
                println("FAILED execution of $scriptName for $pluginName: ${t.javaClass.simpleName} - ${t.message}")
                var cause: Throwable? = t.cause
                while (cause != null) {
                    println("  Caused by: ${cause.javaClass.simpleName} - ${cause.message}")
                    cause = cause.cause
                }
            }
        }
    }
}
