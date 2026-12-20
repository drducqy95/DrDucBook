# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.kts.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
#-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile
# 混合时不使用大小写混合，混合后的类名为小写
-dontusemixedcaseclassnames

# 这句话能够使我们的项目混淆后产生映射文件
# 包含有类名->混淆后类名的映射关系
-verbose

# 保留Annotation不混淆
-keepattributes *Annotation*,InnerClasses

# Keep Cultivation Game save snapshot DTOs intact under R8
-keep class io.legado.app.domain.game.** { *; }
-keep class io.legado.app.ui.game.*Ui { *; }
-keep class io.legado.app.ui.game.GameScreenMode { *; }
-keep class io.legado.app.ui.game.NodeFogState { *; }
-keep class io.legado.app.data.entities.game.** { *; }

# 避免混淆泛型
-keepattributes Signature

# 指定混淆是采用的算法，后面的参数是一个过滤器
# 这个过滤器是谷歌推荐的算法，一般不做更改
-optimizations !code/simplification/cast,!field/*,!class/merging/*

-flattenpackagehierarchy

#############################################
#
# Android开发中一些需要保留的公共部分
#
#############################################
# 屏蔽错误Unresolved class name
#noinspection ShrinkerUnresolvedReference

# 移除Log类打印各个等级日志的代码，打正式包的时候可以做为禁log使用，这里可以作为禁止log打印的功能使用
# 记得proguard-android.txt中一定不要加-dontoptimize才起作用
# 另外的一种实现方案是通过BuildConfig.DEBUG的变量来控制
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int i(...);
    public static int w(...);
    public static int d(...);
    public static int e(...);
}

# 保持js引擎调用的java类
-keep class * extends io.legado.app.help.JsExtensions{*;}
# 数据类
-keep,allowoptimization class io.legado.app.data.entities.** { *; }
# Gson反序列化用的数据传输类
-keep class io.legado.app.model.translation.**{*;}
-keep class io.legado.app.domain.webservice.** { *; }
-keep class io.legado.app.domain.model.DictPair{*;}
-keep class io.legado.app.domain.gateway.NmtDecodeConfig { *; }
-keep class io.legado.app.domain.gateway.NmtTranslationResult { *; }
-keep class io.legado.app.service.NmtOnnxService { *; }
-keep class io.legado.app.service.NmtOnnxIpc { *; }
# The reply crosses the Messenger boundary as a Parcelable ResultReceiver. Keep the
# concrete receiver class emitted inside NmtTranslationRepository so R8 cannot inline
# or remove the class before the isolated NMT process unmarshals it.
-keep class io.legado.app.data.repository.NmtTranslationRepository { *; }
-keep class io.legado.app.data.repository.NmtTranslationRepository$* { *; }
# Local AI Native Bridge and JNI callbacks
-keep class io.legado.app.data.repository.LocalAiNativeBridge { *; }
-keep class io.legado.app.data.repository.LocalAiNativeBridge$* { *; }
-keep interface io.legado.app.data.repository.LocalAiNativeBridge$Callback { *; }
-keep class io.legado.app.domain.gateway.LocalAi* { *; }
-keep class io.legado.app.data.repository.LocalAi* { *; }
-keep class io.legado.app.domain.model.TranslationRevision{*;}
-keep class io.legado.app.domain.model.RevisionStatus{*;}
-keep class io.legado.app.domain.model.AiTranslationStoryEntity{*;}
-keep class io.legado.app.domain.model.AiTranslationStoryRelationship{*;}
-keep class io.legado.app.domain.model.AiTranslationWorldEntry{*;}
-keep class io.legado.app.domain.model.AiTranslationStoryTimeline{*;}
-keep class io.legado.app.domain.model.AiTranslationTimelineCharacter{*;}
-keep class io.legado.app.domain.model.AiTranslationStoryMemoryDelta{*;}
-keep class io.legado.app.domain.model.VbookCapabilityProfile{*;}
-keep class io.legado.app.domain.model.VbookCapability{*;}
-keep class io.legado.app.domain.model.VbookCapabilityEvidence{*;}
-keep class io.legado.app.domain.model.VbookCapabilityEvidenceKind{*;}
-keep class io.legado.app.domain.model.VbookPluginKind{*;}
-keep class io.legado.app.domain.model.BookDictionary{*;}
-keep class io.legado.app.domain.model.TextChunk{*;}
-keep class io.legado.app.domain.model.ModuleDef{*;}
-keep class io.legado.app.domain.model.ModuleItem{*;}
-keep class io.legado.app.domain.model.CustomSetItem{*;}
-keep class io.legado.app.data.repository.GoogleTranslateResponse{*;}
-keep class io.legado.app.data.repository.GoogleSentence{*;}
-keep class io.legado.app.data.repository.GoogleSpell{*;}
-keep class io.legado.app.data.repository.OpenAIResponse{*;}
-keep class io.legado.app.data.repository.OpenAIChoice{*;}
-keep class io.legado.app.data.repository.OpenAIMessage{*;}

# sherpa-onnx JNI resolves Kotlin bridge classes and configuration fields by name.
# Renaming any of them makes GetFieldID return null and aborts the whole process.
-keep class com.k2fsa.sherpa.onnx.** { *; }

# ONNX Runtime's JNI bridge materializes TensorInfo/OnnxValue implementations by
# name while validating imported Valtec models. R8 can otherwise remove or rename
# TensorInfo, leaving a pending ClassNotFoundException inside native OrtSession.run
# and aborting the release process with SIGABRT.
-keep class ai.onnxruntime.** { *; }

# hutool-core hutool-crypto
-keep class
!cn.hutool.core.util.RuntimeUtil,
!cn.hutool.core.util.ClassLoaderUtil,
!cn.hutool.core.util.ReflectUtil,
!cn.hutool.core.util.SerializeUtil,
!cn.hutool.core.util.ClassUtil,
cn.hutool.core.codec.**,
cn.hutool.core.util.**{*;}
-keep class cn.hutool.crypto.**{*;}
-dontwarn cn.hutool.**
# 缓存 Cookie
-keep class **.help.http.CookieStore{*;}
-keep class **.help.CacheManager{*;}
# StrResponse
-keep class **.help.http.StrResponse{*;}

# markwon
-dontwarn org.commonmark.ext.gfm.**

-keep class okhttp3.*{*;}
-keep class okio.*{*;}
-keep class com.jayway.jsonpath.*{*;}

# LiveEventBus
-keepclassmembers class androidx.lifecycle.LiveData {
    *** mObservers;
    *** mActiveCount;
}
-keepclassmembers class androidx.arch.core.internal.SafeIterableMap {
    *** size();
    *** putIfAbsent(...);
}

## ChangeBookSourceDialog initNavigationView
-keepclassmembers class androidx.appcompat.widget.Toolbar {
    *** mNavButtonView;
}

# FileDocExtensions.kt treeDocumentFileConstructor
-keep class androidx.documentfile.provider.TreeDocumentFile {
    <init>(...);
}

# JsoupXpath
-keep,allowobfuscation class * implements org.seimicrawler.xpath.core.AxisSelector{*;}
-keep,allowobfuscation class * implements org.seimicrawler.xpath.core.NodeTest{*;}
-keep,allowobfuscation class * implements org.seimicrawler.xpath.core.Function{*;}

## JSOUP
-keep class org.jsoup.**{*;}
-dontwarn org.jspecify.annotations.NullMarked

## ExoPlayer 反射设置ua 保证该私有变量不被混淆
-keepclassmembers class androidx.media3.datasource.cache.CacheDataSource$Factory {
    *** upstreamDataSourceFactory;
}
## ExoPlayer 如果还不能播放就取消注释这个
# -keep class com.google.android.exoplayer2.** {*;}

## 对外提供api
-keep class io.legado.app.api.ReturnData{*;}

# Cronet
-keepclassmembers class org.chromium.net.X509Util {
    *** sDefaultTrustManager;
    *** sTestTrustManager;
}

# Throwable
-keepnames class * extends java.lang.Throwable
-keepclassmembernames,allowobfuscation class * extends java.lang.Throwable{*;}
# 忽略 Ktor 在 Android 上对 Java SE 管理类的引用
-dontwarn java.lang.management.**
-dontwarn io.ktor.util.debug.IntellijIdeaDebugDetector
-keep,allowobfuscation class io.ktor.util.debug.** { *; }

# AI Models, Entities, and Handlers
-keep class io.legado.app.domain.model.** { *; }
-keep class io.legado.app.domain.gateway.** { *; }
-keep class io.legado.app.domain.gateway.AiStreamEvent$* { *; }
-keep class io.legado.app.data.entities.Ai* { *; }
-keep class io.legado.app.data.repository.ai.** { *; }
-keep class com.google.gson.JsonElement { *; }
-keep class com.google.gson.JsonObject { *; }
-keep class com.google.gson.JsonArray { *; }
-keep class com.google.gson.JsonNull { *; }
-keep class com.google.gson.JsonPrimitive { *; }

# Go / Gomobile WebDAV runtime (protects JNI bindings from R8 stripping - ref: ERR_0006)
-keep class go.** { *; }
-keep interface go.** { *; }
-keep class io.legado.app.gowebdav.** { *; }
-keep interface io.legado.app.gowebdav.** { *; }

# Suppress missing classes from Apache POI, Log4j, Desktop Java AWT, OSGi, FindBugs, aQute
-dontwarn java.awt.**
-dontwarn org.osgi.framework.**
-dontwarn aQute.bnd.**
-dontwarn edu.umd.cs.findbugs.annotations.**
-dontwarn org.apache.logging.log4j.**
-dontwarn org.apache.poi.**

# VBook DRM Crypto runtime (protects JNI bindings from R8 stripping - ref: ERR_0006)
-keep class com.reader.crypto.** { *; }

# Unified DrDuc Rust Native Core (protects JNI bindings from R8 stripping - ref: ERR_0006)
-keep class io.legado.app.nativecore.** { *; }
-keep interface io.legado.app.nativecore.** { *; }

# Additional JNI Bridges (PaddleOCR, SenseVoice SpeechASR, Sea-G2P - ref: ERR_0006)
-keep class com.paddle.ocr.PaddleOcrNative { *; }
-keep class com.reader.speech.SpeechRecognizerNative { *; }
-keep class io.legado.app.model.tts.SeaG2PNative { *; }

