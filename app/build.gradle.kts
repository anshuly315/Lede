import java.io.FileInputStream
import java.util.Properties
import org.jetbrains.kotlin.compose.compiler.gradle.ComposeFeatureFlag

plugins {
    // Brief You: no Kotlin Android plugin: AGP 9 has Kotlin built in.
    alias(libs.plugins.android.application)
    alias(libs.plugins.ksp)
    alias(libs.plugins.aboutlibraries)
    alias(libs.plugins.room)
    alias(libs.plugins.hilt)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.kotlinx.serialization)
    alias(libs.plugins.kotlin.parcelize)
}

fun fetchGitCommitHash(): String {
    val process =
        ProcessBuilder("git", "rev-parse", "--verify", "--short", "HEAD")
            .redirectErrorStream(true)
            .start()
    return process.inputStream.bufferedReader().use { it.readText().trim() }
}

val gitCommitHash = fetchGitCommitHash()
val keyProps = Properties()
val releaseKeyPropsFile: File = rootProject.file("signature/keystore_release.properties")
val debugKeyPropsFile: File = rootProject.file("signature/keystore.properties")


if (releaseKeyPropsFile.exists()) {
    println("Loading keystore properties from ${releaseKeyPropsFile.absolutePath}")
    keyProps.load(FileInputStream(releaseKeyPropsFile))
} else if (debugKeyPropsFile.exists()) {
    // Lede (audit, 24 Dec, SEC-01): signature/keystore.properties is Read You's PUBLIC key: anyone can sign an
    // "update" with it. Lede has its own key now (signature/keystore_release.properties, never in git; see
    // tools/sign_rotated.py). A release or nightly build without it stops here instead of quietly using the public
    // key. Debug builds may still fall back to it, but such a build will not install over a Lede signed with the
    // private key. -PallowPublicKey=true is the way round, for someone building their own copy.
    val wantsRelease = gradle.startParameter.taskNames.any { Regex("(?i)release|nightly").containsMatchIn(it) }
    if (wantsRelease && !providers.gradleProperty("allowPublicKey").isPresent) {
        throw GradleException(
            "No signature/keystore_release.properties: a release or nightly build would be signed with Read You's " +
                "public key. Put the private key's properties file there, or pass -PallowPublicKey=true."
        )
    }
    keyProps.load(FileInputStream(debugKeyPropsFile))
}

android {
    compileSdk {
        version = release(37) { minorApiLevel = 1 } // Compose 1.13 needs 37.1
    }

    defaultConfig {
        applicationId = "me.ash.reader"
        minSdk = 29 // Lede (owner, 25 Dec): Android 10 and newer only; it was 26 (Android 8.0)
        targetSdk = 37 // Brief You: Android 17
        versionCode = 48
        versionName = "1.1.0" // Lede 1.1 (based on Read You 0.16.2)

        buildConfigField(
            "String",
            "USER_AGENT_STRING",
            "\"ReadYou/${versionName}(${versionCode})\"",
        )

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables.useSupportLibrary = true

        // Brief You ships for 64-bit ARM phones only (smaller APK; LiteRT-LM targets arm64).
        ndk { abiFilters += listOf("arm64-v8a") }

        room { schemaDirectory("$projectDir/schemas") }

        ksp { arg("room.incremental", "true") }
    }

    flavorDimensions.add("channel")
    productFlavors {
        create("github") {
            isDefault = true
            dimension = "channel"
            // Lede (built on Brief You, a fork of Read You) has its own app ID, so it installs next to both.
            applicationId = "com.ay.lede"
            // Brief You: Lede's own name in the network user agent.
            buildConfigField(
                "String",
                "USER_AGENT_STRING",
                "\"Lede/${defaultConfig.versionName}(${defaultConfig.versionCode})\"",
            )
            // CI builds get a rising version so each release installs as an update. Kept here,
            // away from the upstream version lines, so Read You's version bumps merge cleanly.
            System.getenv("CI_BUILD_NUMBER")?.toIntOrNull()?.let { build ->
                versionCode = build
                versionNameSuffix = ".$build"
            }
        }
        create("fdroid") { dimension = "channel" }
        create("googlePlay") {
            dimension = "channel"
            applicationIdSuffix = ".google.play"
        }
    }
    signingConfigs {
        create("release") {
            keyAlias = keyProps["keyAlias"] as String?
            keyPassword = keyProps["keyPassword"] as String?
            storeFile = keyProps["storeFile"]?.let { file(it as String) }
            storePassword = keyProps["storePassword"] as String?
        }
    }
    lint { disable.addAll(listOf("MissingTranslation", "ExtraTranslation")) }
    buildTypes {
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            signingConfig = signingConfigs.getByName("release")
        }
        // Lede: builds run from Android Studio ("Lede Dev") get their own app ID, name and icon
        // (app/src/debug), so they install next to Lede and Lede Nightly without touching their data.
        getByName("debug") {
            applicationIdSuffix = ".dev"
            versionNameSuffix = "-dev"
        }
        // Brief You: test builds ("Lede Nightly"), the same as release but with their own
        // app ID, name and icon (app/src/nightly), so they install next to Lede.
        create("nightly") {
            initWith(getByName("release"))
            // Lede (audit, 24 Dec, PERF-01): -PperfAsDev=true builds this release-type variant under Lede Dev's app
            // ID, so speed and memory can be measured on a real release build without touching the owner's Lede.
            // Install the ordinary debug build over it afterwards.
            applicationIdSuffix = if (providers.gradleProperty("perfAsDev").isPresent) ".dev" else ".nightly"
            versionNameSuffix = "-nightly"
            proguardFile("proguard-nightly.pro") // Brief You: readable names for the stutter log
            matchingFallbacks += listOf("release")
        }
        all { signingConfig = signingConfigs.getByName("release") }
    }
    // Brief You: the APK's name (Lede-<version>-<commit>.apk) is given by the build workflow:
    // AGP 9 removed the old variant API that named it here.
    // Brief You: Kotlin's options are set in kotlin { compilerOptions } below (kotlinOptions is
    // deprecated).
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures { buildConfig = true }
    // Lede (owner, 24 Dec, pick 17): the screen tests draw real composables on the laptop and need the app's resources.
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            // Robolectric 4.17 reaches into Java's own file handles; Java 25 (Android Studio's) refuses unless told.
            // Mockito's Byte Buddy (5.11) does not know Java 25 by name; it works on it when told to go ahead (Read You's tests).
            all {
                it.jvmArgs("--add-exports=java.base/jdk.internal.access=ALL-UNNAMED", "--add-opens=java.base/java.io=ALL-UNNAMED")
                it.systemProperty("net.bytebuddy.experimental", "true")
            }
        }
    }
    packaging {
        resources.excludes.add("/META-INF/{AL2.0,LGPL2.1}")
        resources.excludes.add("rome-utils-*.jar")
        // Brief You: a jar inside Rome's jar and the libraries' licence and change notes, none read
        // by the app (the licences are shown from AboutLibraries' own data).
        resources.excludes.add("/*.jar")
        resources.excludes.add("/META-INF/**/LICENSE.txt")
        resources.excludes.add("/META-INF/CHANGES")
        // Brief You: the on-device AI library (22 MB) is compressed in the APK (about 12 MB smaller
        // to download); Android unpacks it when the app is installed.
        jniLibs.useLegacyPackaging = true
        // Lede (owner, 25 Dec: "what if i want it to be store compressed only"): the code is zipped in the APK too. Since the app
        // asks for Android 10 (minSdk 29) it was stored unzipped by default, which made the file about 20 MB larger.
        dex.useLegacyPackaging = true
    }
    androidResources {
        generateLocaleConfig = true
        // Brief You: English only (Brief You's own text is English; about 1 MB smaller).
        localeFilters += listOf("en")
    }
    composeCompiler { featureFlags = setOf(ComposeFeatureFlag.PausableComposition) }
    namespace = "me.ash.reader"
}

aboutLibraries { export { excludeFields.add("generated") } } // Brief You: AboutLibraries 15

// Brief You: the compilerOptions DSL, in place of the deprecated kotlinOptions.
kotlin {
    compilerOptions {
        optIn.add("kotlin.RequiresOptIn")
        // LiteRT-LM is built with a newer Kotlin than this project.
        freeCompilerArgs.add("-Xskip-metadata-version-check")
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11)
    }
}

dependencies {
    constraints {
        // Lede (audit, 24 Dec, dependency scan): the media library brings Guava 33.5.0, which has the advisory
        // GHSA-xxph-c9ww-hj94 (reading Java-serialized Guava collections can be made to exhaust memory). Lede never
        // reads serialized objects, so it cannot be reached here; the fixed version is pinned all the same.
        implementation("com.google.guava:guava:33.7.2-android") { because("GHSA-xxph-c9ww-hj94") }
    }
    // AboutLibraries
    // Read aloud: the system media notification and controls. // Brief You
    implementation(libs.androidx.media)
    implementation(libs.media3.exoplayer) // Brief You: the podcast and video player
    implementation(libs.media3.session) // Brief You
    implementation(libs.media3.ui.compose) // Brief You
    implementation(libs.aboutlibraries.core)
    implementation(libs.aboutlibraries.compose)

    // Compose
    implementation(libs.compose.html)
    implementation(platform(libs.compose.bom.stable)) // Brief You: Compose 1.11.1 (Material 3 is pinned in libs.versions.toml)
    implementation(libs.androidx.ui.graphics)
    androidTestImplementation(platform(libs.compose.bom.stable))
    implementation(libs.compose.animation.graphics)
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.util)
    implementation(libs.compose.material)
    implementation(libs.compose.material.icons.extended)
    implementation(libs.material.kolor) // Brief You
    implementation(libs.kyant.backdrop) // Brief You: glass effect
    implementation(libs.compose.ui.tooling)
    implementation(libs.compose.ui.tooling.preview)
    androidTestImplementation(libs.compose.ui.test.junit4)
    implementation(libs.compose.material3)

    // Coil
    implementation(libs.coil.base)
    implementation(libs.coil.network) // Brief You: Coil 3 fetches through OkHttp with this
    implementation(libs.coil.compose)
    implementation(libs.coil.svg)
    implementation(libs.coil.gif)

    // Hilt
    implementation(libs.hilt.work)
    implementation(libs.hilt.android)
    androidTestImplementation(platform(libs.compose.bom.stable))
    debugImplementation(libs.compose.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
    ksp(libs.hilt.android.compiler)
    ksp(libs.hilt.compiler)
    implementation(libs.hilt.viewmodel)

    // AndroidX
    implementation(libs.android.svg)
    // Lede (owner, 25 Dec, a smaller app): without the XML reader it brings. Android has the same one built in and always
    // uses its own, and the second copy kept the release build's shrinker out of its full mode. Laptop tests still need it.
    implementation(libs.opml.parser) { exclude(group = "net.sf.kxml", module = "kxml2") }
    testImplementation("net.sf.kxml:kxml2:2.3.0")
    implementation(libs.readability4j)
    // Lede (25 Dec): not another library, only its version. Readability4J asks for jsoup 1.11, NewPipe Extractor for a newer
    // one: the app was compiled against the first and shipped with the second, so a class gone since then would build and crash.
    constraints { implementation(libs.jsoup) }
    implementation(libs.rome)
    implementation(libs.newpipe.extractor) // Lede (19 Dec): YouTube search (channels, videos, playlists) and a fallback when a channel's RSS fails
    implementation(libs.rome.modules)
    implementation(libs.telephoto)
    implementation(libs.okhttp)
    implementation(libs.okhttp.coroutines)
    implementation(libs.retrofit)
    implementation(libs.retrofit.gson)
    implementation(libs.profileinstaller)
    implementation(libs.work.runtime.ktx)
    implementation(libs.datastore.preferences)
    implementation(libs.room.paging)
    implementation(libs.room.common)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
    implementation(libs.paging.common.ktx)
    implementation(libs.paging.runtime.ktx)
    implementation(libs.paging.compose)
    implementation(libs.browser)
    implementation(libs.navigation.compose)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.lifecycle.runtime.ktx)
    implementation(libs.core.ktx)
    implementation(libs.activity.compose)
    implementation(libs.appcompat)
    implementation(libs.glance.appwidget)
    implementation(libs.glance.appwidget.preview)
    implementation(libs.glance.material3)
    implementation(libs.glance.preview)

    implementation(libs.navigation3.runtime)
    implementation(libs.navigation3.ui)
    //    implementation(libs.compose.material3.adaptive.navigation3)
    implementation(libs.lifecycle.viewmodel.navigation3)
    implementation(libs.navigationevent)
    implementation(libs.compose.material3.adaptive.navigation)
    implementation(libs.compose.material3.adaptive.layout)

    implementation(libs.kotlinx.serialization.core)
    implementation(libs.kotlinx.serialization.json)

    implementation(libs.timber)

    // On-device AI summaries (LiteRT-LM + Gemma) // Brief You
    implementation(libs.litertlm.android)

    // Lede: Piper voices for read aloud. The sherpa-onnx engine (Apache-2.0, v1.12.21) cut down to
    // its arm64 TTS libraries; the voices themselves are downloaded only when picked.
    implementation(files("libs/sherpa-onnx-tts-arm64-1.12.21.aar"))

    // Testing
    testImplementation(libs.junit)
    androidTestImplementation(libs.junit.ext)
    androidTestImplementation(libs.espresso)
    testImplementation(libs.mockito.core)
    testImplementation(libs.mockito.junit.jupiter)
    testImplementation(libs.mockito.kotlin)
    // Lede (owner, 24 Dec, pick 17): screen tests that run on the laptop (Robolectric), never on a phone.
    testImplementation("org.robolectric:robolectric:4.17")
    testImplementation(platform(libs.compose.bom.stable))
    testImplementation(libs.compose.ui.test.junit4)
    testImplementation(libs.junit.ext)
}
