package io.legado.app.model

import android.app.Application
import io.legado.app.data.appDb
import io.legado.app.data.entities.HttpTTS
import io.legado.app.service.HttpReadAloudService
import io.legado.app.service.TTSReadAloudService
import io.legado.app.ui.config.readConfig.ReadConfig
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import splitties.init.injectAsAppCtx

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35])
class ReadAloudEngineSelectionTest {

    private val application: Application
        get() = RuntimeEnvironment.getApplication()

    @Before
    fun setUp() {
        application.injectAsAppCtx()
        ReadConfig.ttsEngine = null
        ReadConfig.ttsFollowSys = true
        ReadBook.book = null
    }

    @After
    fun tearDown() {
        ReadConfig.ttsEngine = null
        ReadConfig.ttsFollowSys = true
        ReadBook.book = null
    }

    @Test
    fun getReadAloudClass_defaultsToSystemTts() {
        ReadConfig.ttsEngine = null
        ReadConfig.ttsFollowSys = true
        assertEquals(TTSReadAloudService::class.java, ReadAloud.getReadAloudClass())

        ReadConfig.ttsFollowSys = false
        assertEquals(TTSReadAloudService::class.java, ReadAloud.getReadAloudClass())
    }

    @Test
    fun getReadAloudClass_routesToHttpReadAloudService_evenWhenTtsFollowSysIsTrue() {
        val testHttpTts = HttpTTS(
            id = 999123456789L,
            name = "Test VBook TTS Voice",
            url = "vbook-tts://test-plugin?voice=vi-VN",
        )
        appDb.httpTTSDao.insert(testHttpTts)

        ReadConfig.ttsEngine = testHttpTts.id.toString()
        ReadConfig.ttsFollowSys = true // Critical regression check: ttsFollowSys must not hijack engine

        val clazz = ReadAloud.getReadAloudClass()
        assertEquals(HttpReadAloudService::class.java, clazz)
        assertNotNull(ReadAloud.httpTTS)
        assertEquals(testHttpTts.id, ReadAloud.httpTTS?.id)
        assertEquals("vbook-tts://test-plugin?voice=vi-VN", ReadAloud.httpTTS?.url)

        // Clean up
        appDb.httpTTSDao.delete(testHttpTts)
    }
}
