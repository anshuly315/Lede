package me.ash.reader.brief.notifications

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import me.ash.reader.R
import me.ash.reader.domain.model.feed.Feed
import me.ash.reader.domain.service.AccountService
import me.ash.reader.domain.service.RssService
import me.ash.reader.infrastructure.di.IODispatcher
import me.ash.reader.ui.component.base.Banner
import me.ash.reader.ui.component.base.DisplayText
import me.ash.reader.ui.component.base.FeedbackIconButton
import me.ash.reader.ui.component.base.RYScaffold
import me.ash.reader.ui.component.base.RYSwitch
import me.ash.reader.ui.component.base.Subtitle
import me.ash.reader.ui.component.base.Tips
import me.ash.reader.ui.ext.collectAsStateValue
import me.ash.reader.ui.page.settings.SettingItem
import me.ash.reader.ui.theme.palette.onLight
import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import me.ash.reader.brief.data.BriefArticleDao
import me.ash.reader.brief.filters.WatchedWords
import me.ash.reader.brief.search.SettingsLazyColumn
import me.ash.reader.brief.ui.SettingGroup
import me.ash.reader.domain.model.group.GroupWithFeed
import me.ash.reader.ui.page.settings.interaction.StartFeedsTriageSections

/** A feed with the name of its folder. */
data class NotifyRow(val feed: Feed, val group: String)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class NotificationsViewModel
@Inject
constructor(
    private val accountService: AccountService,
    private val rssService: RssService,
    @param:IODispatcher private val ioDispatcher: CoroutineDispatcher,
    private val articleDao: BriefArticleDao, // Lede (12 Dec): the preview
    private val notificationHelper: NotificationHelper, // Lede (12 Dec)
) : ViewModel() {

    /** Every feed of the account (null while it is read). */
    val rows: StateFlow<List<NotifyRow>?> =
        accountService.currentAccountFlow
            .filterNotNull()
            .flatMapLatest { rssService.get(it.type.id).pullFeeds() }
            .map<List<GroupWithFeed>, List<NotifyRow>?> { groups ->
                groups.flatMap { g -> g.feeds.map { NotifyRow(it, g.group.name) } }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun set(feed: Feed, on: Boolean) {
        viewModelScope.launch(ioDispatcher) { rssService.get().updateFeed(feed.copy(isNotification = on)) }
    }

    /** Lede (12 Dec): a folder's bell: every feed in it on or off. */
    fun setAll(feeds: List<Feed>, on: Boolean) {
        viewModelScope.launch(ioDispatcher) { feeds.filter { it.isNotification != on }.forEach { rssService.get().updateFeed(it.copy(isNotification = on)) } }
    }

    private val _preview = MutableStateFlow<Pair<String, List<String>>?>(null)
    /** Lede (12 Dec): the next notification's title and lines, from the unread articles of feeds that notify. */
    val preview: StateFlow<Pair<String, List<String>>?> = _preview

    fun loadPreview(watchedOnly: Boolean) {
        viewModelScope.launch(ioDispatcher) {
            val accountId = accountService.getCurrentAccountId()
            val items = articleDao.queryForGist(accountId, true, false, 60)
                .filter { it.feed.isNotification }
                .map { it.feed.name to it.article.title }
                .let { list ->
                    if (!watchedOnly) list
                    else list.filter { WatchedWords.match(it.second) != null }
                }
            _preview.value = if (items.isEmpty()) "" to emptyList() else notificationHelper.previewOf(items)
        }
    }

    fun sendTest() {
        val p = _preview.value
        if (p == null || p.second.isEmpty()) notificationHelper.postTest("Lede", listOf("A test notification. New articles from feeds that notify arrive like this."))
        else notificationHelper.postTest(p.first, p.second)
    }
}

/**
 * Lede (from Brief You a0248da): Settings → Notifications. The feeds that notify, each with its switch, a
 * red card when Android blocks Lede's notifications, and a way into Android's own settings for them (sound,
 * vibration, lock screen). A feed switched off stays in the list until you leave, so it can be switched on
 * again.
 */
@Suppress("DEPRECATION") // RYScaffold, like every other settings page
@Composable
fun NotificationsPage(onBack: () -> Unit, onOpenNotifications: () -> Unit = {}, onOpenTriage: () -> Unit = {}, viewModel: NotificationsViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val rows = viewModel.rows.collectAsStateValue()

    // Whether Android lets Lede notify at all, checked again on coming back from its settings.
    var allowed by remember { mutableStateOf(NotificationManagerCompat.from(context).areNotificationsEnabled()) }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) allowed = NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    RYScaffold(
        containerColor = MaterialTheme.colorScheme.surface onLight MaterialTheme.colorScheme.inverseOnSurface,
        navigationIcon = {
            FeedbackIconButton(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.back),
                tint = MaterialTheme.colorScheme.onSurface,
                onClick = onBack,
            )
        },
        content = {
            SettingsLazyColumn { // Lede (26 Dec): scrolls to a setting picked in the settings search
                item {
                    DisplayText(text = stringResource(R.string.start_and_feeds), desc = "") // Lede (owner, 7 Dec): On start, Feeds page and Triage join the notification settings
                    Spacer(Modifier.height(8.dp))
                    me.ash.reader.brief.lock.AppLockSection() // Lede (owner, 26 Dec)
                    Spacer(Modifier.height(16.dp))
                    StartFeedsTriageSections(onOpenTriage)
                    Spacer(Modifier.height(24.dp))
                    // Lede (owner, 12 Dec): notifications have their own page now (Notifications → When, preview, feeds).
                    if (!allowed) {
                        Banner(
                            modifier = Modifier.padding(bottom = 12.dp),
                            title = "Notifications are off",
                            desc = "Android blocks Lede's notifications. Tap to allow them.",
                            backgroundColor = if (dark) Color(0xFF4A2620) else Color(0xFFFBE3DC),
                            icon = Icons.Outlined.NotificationsOff,
                        ) { openAndroidSettings(context) }
                    }
                    SettingGroup {
                        SettingItem(
                            title = "Notifications",
                            desc = when (LedeAlerts.mode(context)) {
                                AlertWhen.Now -> "Right away"
                                AlertWhen.Digest -> "Digest at " + LedeAlerts.times(context).joinToString(", ") { LedeAlerts.label(it) }
                                AlertWhen.Watched -> "Only watched words"
                            } + " · " + (rows?.count { it.feed.isNotification }?.let { n -> if (n == 1) "1 feed" else "$n feeds" } ?: "…"),
                            icon = Icons.Outlined.Notifications,
                            onClick = onOpenNotifications,
                        ) {}
                    }
                    Spacer(Modifier.height(24.dp))
                    Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
                }
            }
        },
    )
}

private fun openAndroidSettings(context: Context) {
    runCatching {
        context.startActivity(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
