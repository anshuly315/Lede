# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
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
-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
-renamesourcefileattribute SourceFile

-dontobfuscate

# Disable ServiceLoader reproducibility-breaking optimizations
-keep class kotlinx.coroutines.CoroutineExceptionHandler
-keep class kotlinx.coroutines.internal.MainDispatcherFactory

# Rome
-keep class com.rometools.** { *; }

# Lede (owner, 25 Dec: "do properly for the code so that the app isnt too large"): the app's own code is shrunk and
# optimised like everything else. One line here (Read You's "-keep class me.ash.reader.** { *; }", there for the
# server accounts' JSON) kept all of it as written: every unused function, and nothing joined or inlined.
# Only what is found by its NAME while the app runs is kept now; each line says who looks for it.
# ShrinkRulesTest fails when a new file uses Gson, so that a class read by its field names is added here first.
#
# Gson fills these by field name: the server accounts' answers, the saved logins, read/unread notes, the update check.
-keep class me.ash.reader.infrastructure.rss.provider.fever.FeverDTO$* { *; }
-keep class me.ash.reader.infrastructure.rss.provider.greader.GoogleReaderDTO$* { *; }
-keep class * extends me.ash.reader.domain.model.account.security.SecurityKey { *; }
-keep class me.ash.reader.domain.data.Diff { *; }
-keep class me.ash.reader.infrastructure.net.LatestRelease { *; }
-keep class me.ash.reader.infrastructure.net.AssetsItem { *; }
# The open pages are saved by class name when Android closes the app in the background, and found again by it.
-keep class * implements androidx.navigation3.runtime.NavKey { *; }
# Home screen widgets are told apart by their class. Joined into one class (which saves nothing worth having), all
# seven showed whichever was drawn last: seen on the emulator, 25 Dec.
-keep class * extends androidx.glance.appwidget.GlanceAppWidget

# https://github.com/flutter/flutter/issues/127388
-dontwarn org.kxml2.io.KXml**

# https://youtrack.jetbrains.com/issue/KTOR-5528
-dontwarn org.slf4j.impl.StaticLoggerBinder

-keep class me.ash.reader.R$font { *; }
# Brief You: LiteRT-LM classes are called from native code via JNI
-keep class com.google.ai.edge.litertlm.** { *; }
-dontwarn com.google.ai.edge.litertlm.**
# Lede: sherpa-onnx (Piper voices) is reached from native code by class and field names.
-keep class com.k2fsa.sherpa.onnx.** { *; }

# Lede (19 Dec): NewPipeExtractor (YouTube search) and the Rhino engine it runs YouTube's player code in.
# From NewPipe's own app/proguard-rules.pro.
-keep class org.schabi.newpipe.extractor.timeago.patterns.** { *; }
-keep class org.mozilla.javascript.* { *; }
-keep class org.mozilla.javascript.** { *; }
-keep class org.mozilla.javascript.engine.** { *; }
-keep class org.mozilla.classfile.ClassFileWriter
-dontwarn org.mozilla.javascript.JavaToJSONConverters
-dontwarn org.mozilla.javascript.tools.**
-keep class javax.script.** { *; }
-dontwarn javax.script.**
-keep class jdk.dynalink.** { *; }
-dontwarn jdk.dynalink.**
-keepclassmembers class * extends com.google.protobuf.GeneratedMessageLite { <fields>; }
-keep class org.ocpsoft.prettytime.i18n.Resources* { *; }
