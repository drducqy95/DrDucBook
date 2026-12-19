package io.legado.app

import android.app.Application
import android.app.ActivityManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.res.Configuration
import android.graphics.BitmapFactory
import android.os.Build
import android.os.Process
import androidx.core.graphics.scale
import coil.ImageLoader
import coil.ImageLoaderFactory
import com.github.liuyueyi.quick.transfer.constants.TransType
import com.google.android.material.color.DynamicColors
import com.google.android.material.color.DynamicColorsOptions
import com.jeremyliao.liveeventbus.LiveEventBus
import com.jeremyliao.liveeventbus.logger.DefaultLogger
import com.script.rhino.ReadOnlyJavaObject
import com.script.rhino.RhinoScriptEngine
import com.script.rhino.RhinoWrapFactory
import com.drducbook.app.BuildConfig
import com.drducbook.app.R
import io.legado.app.constant.AppConst.channelIdDownload
import io.legado.app.constant.AppConst.channelIdBookUpdates
import io.legado.app.constant.AppConst.channelIdReadAloud
import io.legado.app.constant.AppConst.channelIdWeb
import io.legado.app.constant.FeatureFlags
import io.legado.app.constant.PreferKey
import io.legado.app.data.appDb
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookChapter
import io.legado.app.data.entities.BookSource
import io.legado.app.data.entities.HttpTTS
import io.legado.app.data.entities.RssSource
import io.legado.app.data.entities.rule.BookInfoRule
import io.legado.app.data.entities.rule.ContentRule
import io.legado.app.data.entities.rule.ExploreRule
import io.legado.app.data.entities.rule.SearchRule
import io.legado.app.data.repository.SettingsRepository
import io.legado.app.data.repository.TtsWordReplaceRepository
import io.legado.app.domain.gateway.AiSkillGateway
import io.legado.app.domain.gateway.QuickTranslationGateway
import io.legado.app.domain.gateway.SourceCookieGateway
import io.legado.app.domain.usecase.AppStartupMaintenanceUseCase
import io.legado.app.di.appDatabaseModule
import io.legado.app.di.appModule
import io.legado.app.di.appViewModelsModule
import io.legado.app.help.AppFreezeMonitor
import io.legado.app.help.AppWebDav
import io.legado.app.help.CrashHandler
import io.legado.app.help.DefaultData
import io.legado.app.help.DispatchersMonitor
import io.legado.app.help.LifecycleHelp
import io.legado.app.help.RuleBigDataHelp
import io.legado.app.help.book.BookHelp
import io.legado.app.help.config.AppConfig
import io.legado.app.help.config.ReadBookConfig
import io.legado.app.help.config.ThemeConfigStore
import io.legado.app.help.config.ThemeConfigStore.applyDayNightInit
import io.legado.app.help.coroutine.Coroutine
import io.legado.app.help.http.Cronet
import io.legado.app.help.http.ObsoleteUrlFactory
import io.legado.app.help.http.okHttpClient
import io.legado.app.help.rhino.NativeBaseSource
import io.legado.app.help.source.SourceHelp
import io.legado.app.help.storage.Backup
import io.legado.app.lib.theme.primaryColor
import io.legado.app.model.BookCover
import io.legado.app.service.BookshelfAutomationScheduler
import io.legado.app.ui.ai.bubble.ChatBubbleCoordinator
import io.legado.app.ui.book.read.page.entities.TextLine
import io.legado.app.utils.ChineseUtils
import io.legado.app.utils.LogUtils
import io.legado.app.utils.defaultSharedPreferences
import io.legado.app.utils.getPrefBoolean
import io.legado.app.utils.getPrefString
import io.legado.app.utils.isDebuggable
import io.legado.app.utils.putPrefBoolean
import io.legado.app.worker.BookSourceHealthWorker
import io.legado.app.worker.ModelDiscoveryWorker
import io.legado.app.worker.QuickDictionaryBootstrapWorker
import io.legado.app.worker.SourceHealthRetentionWorker
import io.legado.app.domain.gateway.AppearanceGateway
import io.legado.app.domain.usecase.AccountAuthUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collectLatest
import org.chromium.base.ThreadUtils
import org.koin.android.ext.android.get
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.GlobalContext.startKoin
import splitties.init.appCtx
import splitties.init.injectAsAppCtx
import splitties.systemservices.notificationManager
import java.io.File
import java.net.URL
import java.util.concurrent.TimeUnit
import java.util.logging.Level

open class App : Application(), ImageLoaderFactory {

    private val authBootstrapScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private lateinit var oldConfig: Configuration

    /** ONNX NMT runs in a deliberately minimal process; do not boot the app's DI/database there. */
    protected val isNmtOnnxProcess: Boolean
        get() = currentProcessName().endsWith(":nmt_onnx")

    /** Local TTS needs the app DI/database, but must not run UI/WebView startup in its process. */
    protected val isTtsOnnxProcess: Boolean
        get() = currentProcessName().endsWith(":tts_onnx")

    private fun currentProcessName(): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) return Application.getProcessName()
        val manager = getSystemService(ACTIVITY_SERVICE) as? ActivityManager
        return manager?.runningAppProcesses
            ?.firstOrNull { it.pid == Process.myPid() }
            ?.processName
            .orEmpty()
    }

    override fun newImageLoader(): ImageLoader {
        return get()
    }

    override fun onCreate() {
        runCatching {
            val cache = cacheDir
            if (!cache.exists()) cache.mkdirs()
            android.system.Os.setenv("TMPDIR", cache.absolutePath, true)
        }
        // App Startup does not initialize splitties-appctx in non-default processes such as
        // :tts_onnx. Inject the Application context explicitly before any shared config, Koin,
        // or service code touches appCtx.
        injectAsAppCtx()
        if (isNmtOnnxProcess) {
            super.onCreate()
            return
        }
        if (isTtsOnnxProcess) {
            super.onCreate()
            if (org.koin.core.context.GlobalContext.getOrNull() == null) {
                startKoin {
                    androidContext(this@App)
                    modules(appDatabaseModule, appModule)
                }
            }
            ReadBookConfig.ensureSnapshotStateInitialized()
            Coroutine.async {
                runCatching { io.legado.app.help.text.TtsWordProcessor.ensureInitialized() }
            }
            return
        }
        if (org.koin.core.context.GlobalContext.getOrNull() == null) {
            startKoin {
                androidContext(this@App)
                modules(appDatabaseModule, appModule, appViewModelsModule)
            }
        }
        // Defer 17,719-row CSV parse + DB rules read off the cold-start main thread (P205 Phase 04)
        Coroutine.async {
            runCatching { io.legado.app.help.text.TtsWordProcessor.ensureInitialized() }
        }
        // Pref delegates own Compose snapshot state. Build the reader config on the main thread
        // before an Activity can start a composition while background startup is still running.
        ReadBookConfig.ensureSnapshotStateInitialized()
        get<AppearanceGateway>().initialize()
        applyDayNightInit(this)
        if (getPrefString("app_theme", "0") == "12") {
            if (AppConfig.customMode == "accent")
                setTheme(R.style.ThemeOverlay_WhiteBackground)

            val colorImagePath = getPrefString(PreferKey.colorImage)
            if (!colorImagePath.isNullOrBlank()) {
                Coroutine.async {
                    val file = File(colorImagePath)
                    if (file.exists()) {
                        val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                        val bitmap = BitmapFactory.decodeFile(file.absolutePath, opts)
                        if (bitmap != null) {
                            val targetWidth = bitmap.width.coerceIn(1, 256)
                            val targetHeight = bitmap.height.coerceIn(1, 256)
                            val scaledBitmap = bitmap.scale(targetWidth, targetHeight, false)
                            val options = DynamicColorsOptions.Builder()
                                .setContentBasedSource(scaledBitmap)
                                .build()
                            DynamicColors.applyToActivitiesIfAvailable(this@App, options)
                            bitmap.recycle()
                        }
                    }
                }
            }else{
                DynamicColors.applyToActivitiesIfAvailable(
                    this,
                    DynamicColorsOptions.Builder()
                        .setContentBasedSource(this.primaryColor)
                        .build()
                )
            }
        }
        super.onCreate()
        io.legado.app.domain.model.AccountDebugBypass.configure {
            BuildConfig.DEBUG && AppConfig.temporaryAuthBypass
        }
        authBootstrapScope.launch {
            get<AccountAuthUseCase>().observeSession().collectLatest { session ->
                if (session != null) QuickDictionaryBootstrapWorker.schedule(this@App)
            }
        }
        Coroutine.async {
            runCatching { get<QuickTranslationGateway>().warmUp() }
                .onFailure { LogUtils.e("App", "QT warm-up failed: ${it.message}") }
        }
        CrashHandler(this)
        if (isDebuggable) {
            ThreadUtils.setThreadAssertsDisabledForTesting(true)
        }
        oldConfig = Configuration(resources.configuration)
        registerActivityLifecycleCallbacks(LifecycleHelp)
        if (FeatureFlags.chatBubble) {
            ChatBubbleCoordinator.install(this)
        }
        defaultSharedPreferences.registerOnSharedPreferenceChangeListener(AppConfig)
        Coroutine.async {
            AppWebDav.upConfig()
        }
        Coroutine.async {
            LogUtils.init(this@App)
            LogUtils.d("App", "onCreate")
            LogUtils.logDeviceInfo()
            runCatching {
                val maintenance = get<AppStartupMaintenanceUseCase>()
                val migration = maintenance.migrateAiProviderApiKeys()
                val repair = maintenance.repairAiRouteBindings()
                if (
                    migration.migratedProviderCount > 0 ||
                    repair.repairedTargets > 0 ||
                    repair.repairedPresets > 0
                ) {
                    LogUtils.d(
                        "App",
                        "AI startup maintenance migrated=${migration.migratedProviderCount}, " +
                            "repairedTargets=${repair.repairedTargets}, " +
                            "repairedPresets=${repair.repairedPresets}"
                    )
                }
            }.onFailure { error ->
                LogUtils.e(
                    "App",
                    "AI startup maintenance failed: ${error.message ?: error.javaClass.simpleName}"
                )
            }
            // 确保 DataStore 迁移后 SP 中的主题配置值未丢失
            kotlin.runCatching {
                val settingsRepository = get<SettingsRepository>()
                settingsRepository.postMigrationSync()
                migrateAgentToolFeaturePolicy(settingsRepository)
            }
            kotlin.runCatching {
                get<AiSkillGateway>().ensureDefaultSkills()
            }.onFailure { error ->
                LogUtils.e("App", "Ensure default skills failed: ${error.message}")
            }
            kotlin.runCatching {
                get<TtsWordReplaceRepository>().initDefaultRulesIfEmpty()
            }.onFailure { error ->
                LogUtils.e("App", "Ensure default TTS rules failed: ${error.message}")
            }
            kotlin.runCatching {
                val migratedCookies = get<SourceCookieGateway>().migrateLegacyCookies()
                if (migratedCookies > 0) {
                    LogUtils.d("App", "Migrated legacy cookies: $migratedCookies")
                }
            }.onFailure { error ->
                LogUtils.e(
                    "App",
                    "Cookie vault migration failed: ${error.message ?: error.javaClass.simpleName}"
                )
            }
            //预下载Cronet so
            Cronet.preDownload()
            createNotificationChannels()
            BookshelfAutomationScheduler.applyConfig(this@App)
            ModelDiscoveryWorker.schedule(this@App, AppConfig.modelDiscoveryIntervalHours)
            ModelDiscoveryWorker.runOnce(this@App)
            if (FeatureFlags.sourceDailyHealth) {
                BookSourceHealthWorker.schedulePeriodic(this@App)
                SourceHealthRetentionWorker.schedulePeriodic(this@App)
            } else {
                BookSourceHealthWorker.cancelPeriodic(this@App)
                SourceHealthRetentionWorker.cancelPeriodic(this@App)
            }
            LiveEventBus.config()
                .lifecycleObserverAlwaysActive(true)
                .autoClear(false)
                .enableLogger(BuildConfig.DEBUG || AppConfig.recordLog)
                .setLogger(EventLogger())
            DefaultData.upVersion()
            AppFreezeMonitor.init(this@App)
            DispatchersMonitor.init()
            URL.setURLStreamHandlerFactory(ObsoleteUrlFactory(okHttpClient))
            launch { installGmsTlsProvider(appCtx) }
            initRhino()
            //初始化封面
            BookCover.toString()
            //清除过期数据
            appDb.cacheDao.clearDeadline(System.currentTimeMillis())
            if (getPrefBoolean(PreferKey.autoClearExpired, true)) {
                val clearTime = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(1)
                appDb.searchBookDao.clearExpired(clearTime)
            }
            RuleBigDataHelp.clearInvalid()
            BookHelp.clearInvalidCache()
            Backup.clearCache()
            ReadBookConfig.clearBgAndCache()
            ThemeConfigStore.clearBg()
            //初始化简繁转换引擎
            when (AppConfig.chineseConverterType) {
                1 -> {
                    ChineseUtils.fixT2sDict()
                    ChineseUtils.preLoad(true, TransType.TRADITIONAL_TO_SIMPLE)
                }

                2 -> ChineseUtils.preLoad(true, TransType.SIMPLE_TO_TRADITIONAL)
            }
            //调整排序序号
            SourceHelp.adjustSortNumber()
            //同步阅读记录
            if (AppConfig.syncBookProgress) {
                AppWebDav.upConfig()
                AppWebDav.downloadAllBookProgress()
            }
        }
    }

    private suspend fun migrateAgentToolFeaturePolicy(settingsRepository: SettingsRepository) {
        val prefs = defaultSharedPreferences
        val flagKeys = listOf(
            PreferKey.featureAgentMutation,
            PreferKey.featureAgentSkill,
            PreferKey.featureAgentPlugin,
        )
        val alreadyEnabled = prefs.getBoolean(PreferKey.featureAgentToolPolicyUpgrade, false) &&
            flagKeys.all { prefs.getBoolean(it, true) }
        if (alreadyEnabled) return
        flagKeys.forEach { key ->
            settingsRepository.putBoolean(key, true)
            putPrefBoolean(key, true)
        }
        settingsRepository.putBoolean(PreferKey.featureAgentToolPolicyUpgrade, true)
        putPrefBoolean(PreferKey.featureAgentToolPolicyUpgrade, true)
        LogUtils.d("App", "Agent tool feature policy enabled")
    }

//    override fun onConfigurationChanged(newConfig: Configuration) {
//        super.onConfigurationChanged(newConfig)
//        val diff = newConfig.diff(oldConfig)
//        if ((diff and ActivityInfo.CONFIG_UI_MODE) != 0) {
//            applyDayNight(this)
//        }
//        oldConfig = Configuration(newConfig)
//    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        // The NMT process deliberately skips the main app bootstrap. Android may still deliver
        // memory callbacks to this Application instance; touching reader globals here would force
        // their static initializers and crash before the IPC service can answer the request.
        if (isNmtOnnxProcess) return
        TextLine.trimCaches(level)
    }

    /**
     * 尝试在安装了GMS的设备上(GMS或者MicroG)使用GMS内置的Conscrypt
     * 作为首选JCE提供程序，而使Okhttp在低版本Android上
     * 能够启用TLSv1.3
     * https://f-droid.org/zh_Hans/2020/05/29/android-updates-and-tls-connections.html
     * https://developer.android.google.cn/reference/javax/net/ssl/SSLSocket
     *
     * @param context
     * @return
     */
    private fun installGmsTlsProvider(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return
        }
        try {
            val gmsPackageName = "com.google.android.gms"
            val appInfo = packageManager.getApplicationInfo(gmsPackageName, 0)
            if ((appInfo.flags and ApplicationInfo.FLAG_SYSTEM) == 0) {
                return
            }
            val gms = context.createPackageContext(
                gmsPackageName,
                CONTEXT_INCLUDE_CODE or CONTEXT_IGNORE_SECURITY
            )
            gms.classLoader
                .loadClass("com.google.android.gms.common.security.ProviderInstallerImpl")
                .getMethod("insertProvider", Context::class.java)
                .invoke(null, gms)
        } catch (e: java.lang.Exception) {
            e.printStackTrace()
        }
    }

    /**
     * 创建通知ID
     */
    private fun createNotificationChannels() {
        val downloadChannel = NotificationChannel(
            channelIdDownload,
            getString(R.string.action_download),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            enableLights(false)
            enableVibration(false)
            setSound(null, null)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        val readAloudChannel = NotificationChannel(
            channelIdReadAloud,
            getString(R.string.read_aloud),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            enableLights(false)
            enableVibration(false)
            setSound(null, null)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        val webChannel = NotificationChannel(
            channelIdWeb,
            getString(R.string.web_service),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            enableLights(false)
            enableVibration(false)
            setSound(null, null)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        val bookUpdatesChannel = NotificationChannel(
            channelIdBookUpdates,
            getString(R.string.bookshelf_automation_notification_channel),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        //向notification manager 提交channel
        notificationManager.createNotificationChannels(
            listOf(
                downloadChannel,
                readAloudChannel,
                webChannel,
                bookUpdatesChannel,
            )
        )
    }

    private fun initRhino() {
        RhinoScriptEngine
        RhinoWrapFactory.register(BookSource::class.java, NativeBaseSource.factory)
        RhinoWrapFactory.register(RssSource::class.java, NativeBaseSource.factory)
        RhinoWrapFactory.register(HttpTTS::class.java, NativeBaseSource.factory)
        RhinoWrapFactory.register(ExploreRule::class.java, ReadOnlyJavaObject.factory)
        RhinoWrapFactory.register(SearchRule::class.java, ReadOnlyJavaObject.factory)
        RhinoWrapFactory.register(BookInfoRule::class.java, ReadOnlyJavaObject.factory)
        RhinoWrapFactory.register(ContentRule::class.java, ReadOnlyJavaObject.factory)
        RhinoWrapFactory.register(BookChapter::class.java, ReadOnlyJavaObject.factory)
        RhinoWrapFactory.register(Book.ReadConfig::class.java, ReadOnlyJavaObject.factory)
    }

    class EventLogger : DefaultLogger() {

        override fun log(level: Level, msg: String) {
            super.log(level, msg)
            LogUtils.d(TAG, msg)
        }

        override fun log(level: Level, msg: String, th: Throwable?) {
            super.log(level, msg, th)
            LogUtils.d(TAG, "$msg\n${th?.stackTraceToString()}")
        }

        companion object {
            private const val TAG = "[LiveEventBus]"
        }
    }

    companion object {
        init {
            if (BuildConfig.DEBUG) {
                System.setProperty("kotlinx.coroutines.debug", "on")
            }
        }
    }

}
