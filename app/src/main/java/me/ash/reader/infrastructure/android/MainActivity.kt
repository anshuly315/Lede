package me.ash.reader.infrastructure.android

// Brief You
import me.ash.reader.brief.app.BriefActivity
import me.ash.reader.brief.app.BriefRoot
import android.Manifest
import android.content.Intent
import android.database.CursorWindow
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope // Brief You: Android 17
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.core.app.NotificationManagerCompat
import androidx.core.util.Consumer
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.profileinstaller.ProfileInstallerInitializer
import androidx.work.WorkManager
import coil3.ImageLoader // Brief You: Coil 3
import dagger.hilt.android.AndroidEntryPoint
import java.lang.reflect.Field
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import me.ash.reader.domain.data.FilterStateUseCase
import me.ash.reader.domain.service.AccountService
import me.ash.reader.domain.service.WidgetUpdateWorker
import me.ash.reader.infrastructure.compose.ProvideCompositionLocals
import me.ash.reader.infrastructure.preference.AccountSettingsProvider
import me.ash.reader.infrastructure.preference.InitialPagePreference
import me.ash.reader.infrastructure.preference.LanguagesPreference
import me.ash.reader.infrastructure.preference.LocalDarkTheme
import me.ash.reader.infrastructure.preference.SettingsProvider
import me.ash.reader.ui.ext.initialPage
import me.ash.reader.ui.ext.isFirstLaunch
import me.ash.reader.ui.ext.languages
import me.ash.reader.ui.page.common.ExtraName
import me.ash.reader.ui.page.home.feeds.subscribe.SubscribeViewModel
import me.ash.reader.ui.page.nav3.AppEntry
import me.ash.reader.ui.page.nav3.key.Route
import me.ash.reader.ui.page.nav3.key.Route.*
import me.ash.reader.ui.theme.AppTheme
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.Dispatchers
import me.ash.reader.brief.app.LocalNetwork
import me.ash.reader.brief.looks.NotificationAsk
import me.ash.reader.brief.motion.ThemeReveal
import me.ash.reader.brief.perf.PerfLog
import me.ash.reader.brief.player.PlayerIntents
import me.ash.reader.infrastructure.preference.LocalAmoledDarkTheme
import me.ash.reader.infrastructure.preference.LocalThemeIndex
import me.ash.reader.ui.widget.WidgetColourSync

/** The Single-Activity Architecture. */
@AndroidEntryPoint
class MainActivity : AppCompatActivity() {
    @Inject lateinit var imageLoader: ImageLoader

    @Inject lateinit var settingsProvider: SettingsProvider

    @Inject lateinit var accountService: AccountService

    @Inject lateinit var workManager: WorkManager

    @Inject lateinit var filterUseCase: FilterStateUseCase

    // Lede (24 Dec): the list's folder or feed is kept when Android closes the app in the background; see FilterStateUseCase.restore.
    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        val now = filterUseCase.filterStateFlow.value
        outState.putString("lede_list_feed", now.feed?.id)
        outState.putString("lede_list_group", now.group?.id)
        outState.putInt("lede_list_filter", now.filter.index)
        outState.putBoolean("lede_start_done", startDone)
    }

    /**
     * Lede (audit, 26 Dec, F14): what started Lede (a shared address, an alert's story, a shortcut) is done once. Android hands the
     * same start over again when it makes this screen anew (dark mode, memory needed elsewhere) and when Lede is picked
     * from the recent apps, and Add feeds then opened again with the old address.
     */
    private var startDone = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        savedInstanceState?.let { filterUseCase.restore(it.getString("lede_list_feed"), it.getString("lede_list_group"), it.getInt("lede_list_filter", -1)) }
        startDone = savedInstanceState?.getBoolean("lede_start_done") == true
        if (startDone || intent.fromRecents()) intent = Intent(this, MainActivity::class.java)
        Log.i("RLog", "onCreate: ${ProfileInstallerInitializer().create(this)}")

        enableEdgeToEdge()

        val playSplash = BriefActivity.onCreate(this, savedInstanceState) // Brief You
        PerfLog.attach(this) // Brief You: the stutter log, Nightly only

        // Set the language
        if (Build.VERSION.SDK_INT < 33) {
            LanguagesPreference.fromValue(languages).let { LanguagesPreference.setLocale(it) }
        }

        // Workaround for https://github.com/ReadYouApp/ReadYou/issues/312: increase cursor window
        // size
        try {
            val field: Field = CursorWindow::class.java.getDeclaredField("sCursorWindowSize")
            field.isAccessible = true
            field.set(null, 100 * 1024 * 1024) // 100MB is the new cursor window size
        } catch (e: Exception) {
            Log.e("RLog", "Unable to increase cursor window size: ${e.printStackTrace()}")
        }

        val requestPermissionLauncher =
            this.registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted
                ->
                if (isGranted) {} else { // Permission denied }
                }
            }

        // Lede (owner, 23 Dec): on a first start the request waits until the tour is over (it covered the opening).
        // Lede (24 Dec): the app asks once. The question came up on every start until it was answered, and closing it
        // with Back is no answer; after the one time, the Notifications page offers it. The note is kept outside
        // Android's backup, so a new phone asks again.
        val askedNote = java.io.File(noBackupFilesDir, "notifications_asked")
        val askNotifications = {
            if (
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    !NotificationManagerCompat.from(this).areNotificationsEnabled() &&
                    !askedNote.exists()
            ) {
                runCatching { askedNote.createNewFile() }
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        NotificationAsk.later = askNotifications // asked from the page below, once it knows whether this is a first start

        // Brief You: Android 17: reaching a server or feed on the home network needs the user's say-so.
        // Brief You: asked once, and only when an account or feed is on a local address.
        val localNetworkLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) {} // Brief You
        val askedPrefs = getSharedPreferences("brief_migration", MODE_PRIVATE) // Brief You
        if (LocalNetwork.isAsked && !LocalNetwork.isGranted(this) && !askedPrefs.getBoolean("local_network_asked", false)) { // Brief You
            lifecycleScope.launch { // Brief You
                if (accountService.usesLocalNetwork()) { // Brief You
                    askedPrefs.edit().putBoolean("local_network_asked", true).apply() // Brief You
                    localNetworkLauncher.launch(LocalNetwork.PERMISSION) // Brief You
                } // Brief You
            } // Brief You
        } // Brief You

        setContent {
            AccountSettingsProvider(accountService = accountService) {
                settingsProvider.ProvidesSettings {
                    val subscribeViewModel: SubscribeViewModel = hiltViewModel()

                    ProvideCompositionLocals {
                        ThemeReveal( // Brief You (Lede, 9 Dec): the new look spreads from your tap
                            dark = LocalDarkTheme.current.isDarkTheme(),
                            key = LocalThemeIndex.current to LocalAmoledDarkTheme.current.value, // Brief You
                        ) { revealDark -> // Brief You
                        AppTheme(useDarkTheme = revealDark) { // Brief You (Lede): see ThemeReveal
                            WidgetColourSync() // Lede (12 Dec fixes): widgets set to the app colour follow it (colour looks too)
                            // Lede (14 Dec): the first start is only for a phone with no feeds yet. If the
                            // "first start done" mark is missing but an account already has feeds (a server
                            // account, or more than the starter feed), go straight to them and set the mark.
                            // Nothing is created or changed in the accounts here.
                            val isFirstLaunch = remember {
                                isFirstLaunch && !runCatching {
                                    kotlinx.coroutines.runBlocking(Dispatchers.IO) {
                                        accountService.adoptSetUpAccount()
                                    }
                                }.getOrDefault(false)
                            }
                            LaunchedEffect(Unit) { if (!isFirstLaunch) { kotlinx.coroutines.delay(6000L); NotificationAsk.ask() } } // after the opening has played
                            val initialPage = remember { initialPage }
                            // On a first start it is left for NewIntentHandlerEffect below.
                            val launchAction = remember { if (isFirstLaunch) null else intent.getLaunchAction() }

                            val startDestination = remember {
                                if (isFirstLaunch) listOf(Route.Startup)
                                else
                                    when (launchAction) {
                                        is LaunchAction.OpenArticle -> {
                                            filterUseCase.init(
                                                launchAction.feedId,
                                                launchAction.groupId,
                                            )
                                            listOf(
                                                Route.Feeds,
                                                Route.Reading(launchAction.articleId),
                                            )
                                        }
                                        is LaunchAction.Subscribe -> {
                                            subscribeViewModel.handleSharedUrlFromIntent(
                                                launchAction.url
                                            )
                                            listOf(Route.Feeds)
                                        }
                                        else -> {
                                            if (
                                                initialPage == InitialPagePreference.FlowPage.value
                                            ) {
                                                listOf(Route.Feeds, Route.Reading(null))
                                            } else listOf(Route.Feeds)
                                        }
                                    }
                            }

                            val backStack = rememberNavBackStack(*startDestination.toTypedArray())

                            NewIntentHandlerEffect(backStack, subscribeViewModel)
                            // Lede (owner, 26 Dec): behind the app lock while it is on (brief/lock).
                            me.ash.reader.brief.lock.AppLockGate { BriefRoot(playSplash) { AppEntry(backStack) } } // Brief You
                        }
                        } // Brief You (Lede): ThemeReveal
                    }
                }
            }
        }
    }

    @Composable
    fun NewIntentHandlerEffect(
        backStack: NavBackStack<NavKey>,
        subscribeViewModel: SubscribeViewModel,
    ) {
        val scope = rememberCoroutineScope()
        DisposableEffect(backStack) {
            val listener =
                Consumer<Intent> { intent ->
                    val fromPlayer = PlayerIntents.fromPlayer(intent) // Brief You
                    intent.getLaunchAction()?.let { action ->
                        when (action) {
                            is LaunchAction.OpenArticle -> {
                                val (articleId, feedId, groupId) = action
                                // Brief You: from the player's or read aloud's notification, an article that is
                                // already open stays as it is, and the list keeps its filter.
                                if (fromPlayer && (backStack.lastOrNull() as? Route.Reading)?.articleId == articleId) return@Consumer
                                if (!fromPlayer) filterUseCase.init(feedId, groupId) // Brief You: only when not from the player
                                val readingIndex = backStack.indexOfFirst { it is Route.Reading }
                                if (readingIndex != -1) {
                                    repeat(backStack.size - readingIndex) {
                                        backStack.removeLastOrNull()
                                    }
                                }
                                scope.launch {
                                    delay(500L)
                                    backStack.add(Reading(articleId = articleId))
                                }
                            }

                            is LaunchAction.OpenArticleList -> {
                                val (accountId, feedId, groupId) = action
                                if (
                                    accountId != null &&
                                        accountId != accountService.getCurrentAccountId()
                                )
                                    return@Consumer
                                filterUseCase.init(feedId, groupId)
                                val readingIndex = backStack.indexOfFirst { it is Reading }
                                if (readingIndex != -1) {
                                    repeat(backStack.size - readingIndex) {
                                        backStack.removeLastOrNull()
                                    }
                                }
                                backStack.add(Reading(articleId = null))
                            }

                            is LaunchAction.Subscribe -> {
                                subscribeViewModel.handleSharedUrlFromIntent(action.url)
                                if (backStack.any { it == Route.Startup }) return@Consumer // the first-run pages first; the feed is offered after them
                                val feedsIndex = backStack.indexOf(Route.Feeds)
                                if (feedsIndex != -1) {
                                    repeat(backStack.size - (feedsIndex + 1)) {
                                        backStack.removeLastOrNull()
                                    }
                                } else {
                                    backStack.add(0, Route.Feeds)
                                    repeat(backStack.size - 1) { backStack.removeLastOrNull() }
                                }
                            }
                        }
                    }
                }
            listener.accept(intent) // consume the launch intent as well
            startDone = true
            addOnNewIntentListener(listener)
            onDispose { removeOnNewIntentListener(listener) }
        }
    }

    override fun onResume() {
        WidgetUpdateWorker.enqueueOneTimeWork(workManager)
        BriefActivity.onResume(this) // Brief You
        super.onResume()
    }
}

sealed interface LaunchAction {
    data class Subscribe(val url: String) : LaunchAction

    data class OpenArticle(val articleId: String, val feedId: String?, val groupId: String?) :
        LaunchAction

    data class OpenArticleList(val accountId: Int?, val feedId: String?, val groupId: String?) :
        LaunchAction
}

/** Picked from the recent apps after it was closed: Android starts it with what started it the last time. */
internal fun Intent.fromRecents(): Boolean = flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0

/** What this start asks for. It is taken out, so asking again brings nothing. */
internal fun Intent.getLaunchAction(): LaunchAction? {
    return when (action) {
        Intent.ACTION_VIEW -> {
            dataString?.also { data = null }?.let { LaunchAction.Subscribe(it) }
        }

        Intent.ACTION_SEND -> {
            getStringExtra(Intent.EXTRA_TEXT)
                ?.also { removeExtra(Intent.EXTRA_TEXT) }
                ?.let { LaunchAction.Subscribe(it) }
        }

        else -> {
            val articleId =
                getStringExtra(ExtraName.ARTICLE_ID)?.also { removeExtra(ExtraName.ARTICLE_ID) }
            val feedId = getStringExtra(ExtraName.FEED_ID)?.also { removeExtra(ExtraName.FEED_ID) }
            val groupId =
                getStringExtra(ExtraName.GROUP_ID)?.also { removeExtra(ExtraName.GROUP_ID) }
            val accountId = getIntExtra(ExtraName.ACCOUNT_ID, -1)

            if (accountId != -1) {
                removeExtra(ExtraName.ACCOUNT_ID)
            }

            if (articleId != null) {
                LaunchAction.OpenArticle(articleId, feedId, groupId)
            } else if (feedId != null || groupId != null || accountId != -1) {
                LaunchAction.OpenArticleList(
                    accountId = if (accountId != -1) accountId else null,
                    feedId = feedId,
                    groupId = groupId,
                )
            } else {
                null
            }
        }
    }
}
