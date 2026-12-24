package me.ash.reader.brief.app

import me.ash.reader.ui.ext.isFirstLaunch
import me.ash.reader.brief.motion.noteTaps
import me.ash.reader.brief.motion.sheetDepth
import android.app.UiModeManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.lifecycle.lifecycleScope
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import me.ash.reader.brief.notifications.NotificationHelper
import me.ash.reader.brief.ui.DialogHost
import me.ash.reader.infrastructure.preference.DarkThemePreference
import me.ash.reader.ui.ext.dataStore
import me.ash.reader.brief.backup.ledePrefs

/*
 * Brief You's additions to Read You's MainActivity, kept here so Read You's file only needs a few
 * calls: the animated splash, dialogs drawn in the app's window, the system splash following the
 * app's dark theme setting, and clearing the new-articles digest when the app is opened.
 */
object BriefActivity {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    internal interface Dependencies {
        fun notificationHelper(): NotificationHelper

        fun readLater(): me.ash.reader.brief.readlater.ReadLater

        fun summarizer(): me.ash.reader.brief.ai.GemmaSummarizer

        fun briefArticleDao(): me.ash.reader.brief.data.BriefArticleDao

        fun accountService(): me.ash.reader.domain.service.AccountService
    }

    /**
     * Call in onCreate. Returns whether the animated splash plays: on fresh launches only (not
     * when the activity is recreated). Its first frame is the system splash's (the straight card),
     * so the system splash is removed at once and the opening carries on.
     */
    @OptIn(kotlinx.coroutines.FlowPreview::class, kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    fun onCreate(activity: ComponentActivity, savedInstanceState: Bundle?): Boolean {
        // Lede: the opening animation follows its setting (every launch, after an update, or off).
        // Lede: every animation's speed follows Hidden settings → Animation; with motion off there is no opening animation.
        me.ash.reader.brief.ui.style.LedeMotion.install(activity)
        val playSplash = savedInstanceState == null && me.ash.reader.brief.ui.style.BriefStyle.shouldPlayOpening(activity) &&
            me.ash.reader.brief.ui.style.LedeMotion.level != me.ash.reader.brief.ui.style.MotionLevel.Off
        // The colour style, design style, glass and list look are read before the first frame, so
        // the theme never starts in the defaults and then jumps.
        me.ash.reader.brief.ui.style.BriefStyle.init(activity)
        me.ash.reader.brief.ui.style.BriefLook.init(activity)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && playSplash) {
            // Lede (owner, 24 Dec: "build the startup changes"): the launch screen now shows the opening's icon, and it
            // is faded away over the opening's first frames instead of being cut (measured on the phone: a blank page,
            // a one-frame cut, then the icon popping in). The opening draws the same icon in the same place under it.
            // On paper nothing fades.
            me.ash.reader.brief.splash.LaunchIcon.show()
            activity.splashScreen.setOnExitAnimationListener { view ->
                // The opening waits for [LaunchIcon.lifted], its icon held exactly under this one, so the two never show
                // apart (seen on the phone: the opening had already moved its icon up when this lifted).
                if (me.ash.reader.brief.ui.style.BriefStyle.paper) { view.remove(); me.ash.reader.brief.splash.LaunchIcon.lifted = true }
                else view.animate().alpha(0f).setDuration(240L).withEndAction { view.remove(); me.ash.reader.brief.splash.LaunchIcon.lifted = true }.start()
            }
        }
        syncSplashNightMode(activity)
        // Off the main thread: publishing shortcuts asks the system and can take a while.
        val appContext = activity.applicationContext
        activity.lifecycleScope.launch(kotlinx.coroutines.Dispatchers.Default) {
            BriefShortcuts.publish(appContext)
        }
        // The saved pages' feed with its current name and icon.
        activity.lifecycleScope.launch {
            EntryPointAccessors.fromApplication(appContext, Dependencies::class.java)
                .readLater()
                .refreshSavedFeed()
        }
        // Watched words, read once for lists and Triage, and counted per feed and group for home.
        me.ash.reader.brief.filters.WatchedWords.load(appContext)
        activity.lifecycleScope.launch {
            val deps = EntryPointAccessors.fromApplication(appContext, Dependencies::class.java)
            deps.accountService().currentAccountIdFlow
                .filterNotNull()
                .distinctUntilChanged()
                .flatMapLatest { deps.briefArticleDao().unreadTitles(it) }
                .combine(androidx.compose.runtime.snapshotFlow { me.ash.reader.brief.filters.WatchedWords.words }) { titles, _ -> titles }
                .debounce(300)
                .collect { me.ash.reader.brief.filters.WatchedWords.count(it) }
        }
        // A web view made ahead of time, so the first article opens without a stutter; freed
        // with the screen.
        me.ash.reader.brief.webview.WebViewPool.prepare(activity)
        // The AI model loads in the background while the app is open and unloads a few minutes
        // after you leave it (see GemmaSummarizer.onAppForeground).
        val summarizer =
            EntryPointAccessors.fromApplication(appContext, Dependencies::class.java).summarizer()
        activity.lifecycle.addObserver(
            androidx.lifecycle.LifecycleEventObserver { _, event ->
                when (event) {
                    androidx.lifecycle.Lifecycle.Event.ON_START -> summarizer.onAppForeground()
                    androidx.lifecycle.Lifecycle.Event.ON_STOP -> summarizer.onAppBackground()
                    androidx.lifecycle.Lifecycle.Event.ON_DESTROY ->
                        me.ash.reader.brief.webview.WebViewPool.clear()
                    else -> Unit
                }
            }
        )
        return playSplash
    }

    /** Call in onResume: opening the app clears the new-articles digest. */
    fun onResume(context: Context) {
        EntryPointAccessors.fromApplication(context.applicationContext, Dependencies::class.java)
            .notificationHelper()
            .clearDigest()
    }

    /**
     * The system splash is drawn before the app runs, from the phone's light or dark mode. Tell
     * Android which one the app uses (its Dark theme setting), so the splash on the next launch
     * matches the app: a light splash for a light app on a dark phone, and the other way round.
     */
    private fun syncSplashNightMode(activity: ComponentActivity) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val uiModeManager = activity.getSystemService(UiModeManager::class.java) ?: return
        activity.lifecycleScope.launch {
            activity.dataStore.data
                .map { DarkThemePreference.fromPreferences(it) }
                .distinctUntilChanged()
                .collect { preference ->
                    val mode =
                        when (preference) {
                            DarkThemePreference.ON -> UiModeManager.MODE_NIGHT_YES
                            DarkThemePreference.OFF -> UiModeManager.MODE_NIGHT_NO
                            else -> UiModeManager.MODE_NIGHT_AUTO
                        }
                    // Lede (owner, 24 Dec): the launch screen takes Lede's own theme too. On this phone the app's night
                    // mode alone did not reach it: Light on a dark phone started on a dark blank page and then cut to
                    // light. The system keeps this choice for the next launches.
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        runCatching {
                            activity.splashScreen.setSplashScreenTheme(
                                when (preference) {
                                    DarkThemePreference.ON -> me.ash.reader.R.style.Theme_Lede_Launch_Dark
                                    DarkThemePreference.OFF -> me.ash.reader.R.style.Theme_Lede_Launch_Light
                                    else -> android.content.res.Resources.ID_NULL
                                }
                            )
                        }
                    }
                    // Only when it changed: setting it can restart the screen.
                    val prefs =
                        activity.ledePrefs("splash_night_mode")
                    if (prefs.getInt("mode", -1) != mode) {
                        prefs.edit().putInt("mode", mode).apply()
                        uiModeManager.setApplicationNightMode(mode)
                    }
                }
        }
    }
}

/**
 * Around the app's content: dialogs drawn in the app's window (see InWindowDialog), and the
 * animated splash over everything when [playSplash].
 */
@Composable
fun BriefRoot(playSplash: Boolean, content: @Composable () -> Unit) {
    // Lede (owner, 6 Dec evening): once per app start, even if the screen is recreated (theme, dark mode).
    // Lede (startup v2): on the first start the Startup page plays the Night edition opening itself.
    val firstStart = androidx.compose.ui.platform.LocalContext.current.let { c -> remember { c.isFirstLaunch } }
    var showSplash by remember { mutableStateOf(playSplash && !firstStart && !me.ash.reader.brief.splash.OpeningPrefs.playedThisRun) }
    if (showSplash) me.ash.reader.brief.splash.OpeningPrefs.playedThisRun = true
    Box(modifier = Modifier.fillMaxSize()) {
        // Video full screen and picture-in-picture are drawn over the app (see VideoHost).
        // Lede (owner, 6 Dec): every haptic request in the app goes through Lede's own vibration engine.
        val hapticCtx = androidx.compose.ui.platform.LocalContext.current
        androidx.compose.runtime.remember { me.ash.reader.brief.ui.LedeHaptics.init(hapticCtx); me.ash.reader.brief.feeds.MediaFolders.init(hapticCtx); me.ash.reader.brief.motion.MotionExtras.init(hapticCtx); me.ash.reader.brief.motion.GestureHaptics.init(hapticCtx); true }
        androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalHapticFeedback provides me.ash.reader.brief.ui.LedeHaptics.feedback) {
        // Lede (owner, 6 Dec): the app grows to full size while the opening reveals it.
        Box(Modifier.fillMaxSize().noteTaps().graphicsLayer {
            val k = me.ash.reader.brief.splash.OpeningApp.scale
            scaleX = k; scaleY = k
        }.sheetDepth()) { // Lede (8 Dec motion batch): touches noted for sheets that grow from a button; the page steps back behind sheets
        me.ash.reader.brief.ui.adaptive.ProvideLedeWindow { me.ash.reader.brief.player.VideoHost { DialogHost { content() } } } // Lede (adaptive UI): the window's size class, hinge and posture for every screen
        }
        me.ash.reader.brief.ui.adaptive.ProvideLedeWindow { me.ash.reader.brief.motion.PictureFlightHost() } // Lede (8 Dec motion batch): the story's picture grows into the article
        me.ash.reader.brief.motion.LedeToastHost() // Lede (8 Dec motion batch): messages drop in from the top
        }
        // Lede: "Play opening" in Advanced settings plays it again.
        val replay = me.ash.reader.brief.splash.OpeningPrefs.replay
        // Lede (owner, 6 Dec evening): only a new press plays it again; a theme change recreates this screen
        // and must not replay it.
        androidx.compose.runtime.LaunchedEffect(replay) {
            if (replay > me.ash.reader.brief.splash.OpeningPrefs.replayShown) { me.ash.reader.brief.splash.OpeningPrefs.replayShown = replay; showSplash = true }
        }
        if (showSplash) androidx.compose.runtime.key(replay) { me.ash.reader.brief.splash.LedeSplash(onFinished = { showSplash = false }) } // Lede: its own mark
        me.ash.reader.brief.looks.StartupBridgeHost() // Lede (startup v2): the style's opening from the first start into Feeds
        // Lede: the first-run tour / what's-new cards, once the opening animation is done (roadmap item 20).
        val ctx = androidx.compose.ui.platform.LocalContext.current
        androidx.compose.runtime.LaunchedEffect(showSplash) {
            if (!showSplash && playSplash) me.ash.reader.brief.tour.LedeTour.checkOnLaunch(ctx)
        }
        androidx.compose.runtime.LaunchedEffect(Unit) {
            if (!playSplash) me.ash.reader.brief.tour.LedeTour.checkOnLaunch(ctx)
        }
        // Lede (owner, 24 Dec: "play it once after the first-run pages"): Everything Lede does, once, on a new install,
        // when the first start's pages have gone and its ending has played out over Feeds (or, if the app was closed
        // before that, after the next opening).
        androidx.compose.runtime.LaunchedEffect(Unit) { me.ash.reader.brief.tour.LedeTour.loadPlan(ctx) }
        val tourDue = me.ash.reader.brief.tour.LedeTour.afterFirstStart
        val startEnding = me.ash.reader.brief.looks.StartupBridge.pending != null
        val startPages = me.ash.reader.brief.brand.LogoAnchor.away
        androidx.compose.runtime.LaunchedEffect(tourDue, startEnding, startPages, showSplash) {
            if (tourDue && !startEnding && !startPages && !showSplash) {
                kotlinx.coroutines.delay(900L) // Feeds is seen for a moment first
                me.ash.reader.brief.tour.LedeTour.playAfterFirstStart(ctx)
            }
        }
        me.ash.reader.brief.tour.LedeTourHost()
        me.ash.reader.brief.tour.WhatsNewHost() // Lede (9 Dec): What's new, its own page
    }
}

