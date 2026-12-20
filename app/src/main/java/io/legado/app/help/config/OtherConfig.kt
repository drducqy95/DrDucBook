package io.legado.app.help.config

import io.legado.app.constant.PreferKey
import io.legado.app.domain.webservice.WebServicePorts
import io.legado.app.help.config.DownloadCacheConfig
import io.legado.app.help.config.prefDelegate

object OtherConfig {

    var language by prefDelegate(
        PreferKey.language,
        "auto",
        sync = true
    )

    var updateToVariant by prefDelegate(
        PreferKey.updateToVariant,
        "official_version"
    )

    var autoCheckUpdateOnStart by prefDelegate(
        PreferKey.autoCheckUpdateOnStart,
        false
    )

    var webServiceAutoStart by prefDelegate(
        PreferKey.webServiceAutoStart,
        false
    )

    var autoRefresh by prefDelegate(
        PreferKey.autoRefresh,
        false
    )

    var defaultToRead by prefDelegate(
        PreferKey.defaultToRead,
        false
    )

    var notificationsPost by prefDelegate(
        PreferKey.notificationsPost,
        true
    )

    var ignoreBatteryPermission by prefDelegate(
        PreferKey.ignoreBatteryPermission,
        true
    )

    var defaultBookTreeUri by prefDelegate(
        PreferKey.defaultBookTreeUri,
        null as String?
    )

    var ebookExportTreeUri by prefDelegate(
        PreferKey.ebookExportTreeUri,
        null as String?
    )

    var kindleEmail by prefDelegate(
        PreferKey.kindleEmail,
        ""
    )

    var antiAlias by prefDelegate(
        PreferKey.antiAlias,
        false
    )

    var autoDetectClipboardUrl by prefDelegate(
        PreferKey.autoDetectClipboardUrl,
        true
    )

    var replaceEnableDefault by prefDelegate(
        PreferKey.replaceEnableDefault,
        true
    )

    var autoClearExpired by prefDelegate(
        PreferKey.autoClearExpired,
        true
    )

    var showAddToShelfAlert by prefDelegate(
        PreferKey.showAddToShelfAlert,
        true
    )

    var userAgent: String
        get() = DownloadCacheConfig.userAgent
        set(value) {
            DownloadCacheConfig.userAgent = value
        }

    var cronetEnable: Boolean
        get() = DownloadCacheConfig.cronetEnable
        set(value) {
            DownloadCacheConfig.cronetEnable = value
        }

    var webServiceWakeLock by prefDelegate(
        PreferKey.webServiceWakeLock,
        false
    )

    private var _sourceEditMaxLine by prefDelegate(
        PreferKey.sourceEditMaxLine,
        Int.MAX_VALUE
    )

    var sourceEditMaxLine: Int
        get() = if (_sourceEditMaxLine < 10) Int.MAX_VALUE else _sourceEditMaxLine
        set(value) {
            _sourceEditMaxLine = value
        }

    var webPort by prefDelegate(
        PreferKey.webPort,
        WebServicePorts.DEFAULT_HTTP_PORT
    )

    var threadCount: Int
        get() = DownloadCacheConfig.threadCount
        set(value) {
            DownloadCacheConfig.threadCount = value
        }

    var cacheBookThreadCount: Int
        get() = DownloadCacheConfig.cacheBookThreadCount
        set(value) {
            DownloadCacheConfig.cacheBookThreadCount = value
        }

    var preDownloadNum: Int
        get() = DownloadCacheConfig.preDownloadNum
        set(value) {
            DownloadCacheConfig.preDownloadNum = value
        }

    var bitmapCacheSize: Int
        get() = DownloadCacheConfig.bitmapCacheSize
        set(value) {
            DownloadCacheConfig.bitmapCacheSize = value
        }

    var imageRetainNum: Int
        get() = DownloadCacheConfig.imageRetainNum
        set(value) {
            DownloadCacheConfig.imageRetainNum = value
        }

    var processText by prefDelegate(
        PreferKey.processText,
        true
    )

    var recordLog by prefDelegate(
        PreferKey.recordLog,
        false
    )

    var recordHeapDump by prefDelegate(
        PreferKey.recordHeapDump,
        false
    )

    var showWorkspaceGameModule by prefDelegate(
        PreferKey.showWorkspaceGameModule,
        true
    )

}
