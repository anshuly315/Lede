@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package me.ash.reader.brief.readlater

import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ErrorOutline
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import me.ash.reader.brief.ui.Button // Brief You
import me.ash.reader.brief.ui.FilledTonalButton // Brief You
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.EntryPointAccessors
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.ash.reader.brief.app.GoesOnDependencies
import me.ash.reader.brief.motion.ledeToast
import me.ash.reader.R
import me.ash.reader.domain.service.AccountService
import me.ash.reader.infrastructure.android.MainActivity
import me.ash.reader.infrastructure.compose.ProvideCompositionLocals
import me.ash.reader.infrastructure.preference.AccountSettingsProvider
import me.ash.reader.infrastructure.preference.LocalDarkTheme
import me.ash.reader.infrastructure.preference.SettingsProvider
import me.ash.reader.ui.component.base.RYAsyncImage
import me.ash.reader.ui.page.common.ExtraName
import me.ash.reader.ui.theme.AppTheme
import me.ash.reader.brief.ui.openOrSay
import android.net.Uri
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.ui.layout.ContentScale
import me.ash.reader.brief.ui.BriefLoading
import me.ash.reader.brief.ui.Corner
import me.ash.reader.brief.ui.tapCloses

/**
 * Read later's sheet: Brief You in the Share menu as "Read later". Sharing a link saves the page
 * (see [ReadLater]) and a small sheet says so over the app it came from, with Read now and Done;
 * it closes by itself after a few seconds, leaving you where you were.
 */
@AndroidEntryPoint
class ReadLaterActivity : ComponentActivity() {

    @Inject lateinit var readLater: ReadLater
    @Inject lateinit var settingsProvider: SettingsProvider
    @Inject lateinit var accountService: AccountService

    private sealed interface State {
        data object Saving : State

        data class Saved(val saved: ReadLater.Saved) : State

        data class Failed(val message: Int) : State
    }

    private var state by mutableStateOf<State>(State.Saving)

    override fun onDestroy() {
        sheets.decrementAndGet()
        super.onDestroy()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        sheets.incrementAndGet()
        val url = ReadLater.findUrl(intent?.getStringExtra(Intent.EXTRA_TEXT))
        if (url == null) {
            state = State.Failed(R.string.read_later_no_link)
        } else {
            // Nothing of this sheet goes into the save: it outlives the sheet.
            val app = applicationContext
            val readLater = readLater
            val subject = intent?.getStringExtra(Intent.EXTRA_SUBJECT)
            val text = intent?.getStringExtra(Intent.EXTRA_TEXT)
            val saving = saves.start(
                scope = EntryPointAccessors.fromApplication(app, GoesOnDependencies::class.java).scope(),
                key = url,
                sheetGone = { sheets.get() <= 0 },
                say = { result ->
                    val words = result.fold({ R.string.read_later_saved }, ::failure)
                    withContext(Dispatchers.Main) { ledeToast(app, app.getString(words), long = result.isFailure) }
                },
            ) { readLater.save(url, subject, sharedText = text) }
            lifecycleScope.launch { state = saving.await().fold({ State.Saved(it) }, { State.Failed(failure(it)) }) }
        }
        setContent {
            AccountSettingsProvider(accountService = accountService) {
                settingsProvider.ProvidesSettings {
                    ProvideCompositionLocals {
                        AppTheme(useDarkTheme = LocalDarkTheme.current.isDarkTheme()) {
                            Sheet(state = state, onReadNow = ::readNow, onClose = ::finishQuietly)
                        }
                    }
                }
            }
        }
    }

    private fun readNow(saved: ReadLater.Saved) {
        // Lede (owner, 21 Dec, board 4 item 2): a link-only save opens the page itself, in your browser.
        if (!saved.fetched && saved.link != null) {
            openOrSay { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(saved.link)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            finishQuietly()
            return
        }
        startActivity(
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                putExtra(ExtraName.ARTICLE_ID, saved.articleId)
                putExtra(ExtraName.FEED_ID, saved.feedId)
            }
        )
        finishQuietly()
    }

    private fun finishQuietly() {
        finish()
        @Suppress("DEPRECATION") overridePendingTransition(0, 0)
    }

    @Composable
    private fun Sheet(
        state: State,
        onReadNow: (ReadLater.Saved) -> Unit,
        onClose: () -> Unit,
    ) {
        val haptics = LocalHapticFeedback.current
        val visible = remember { MutableTransitionState(false).apply { targetState = true } }
        val scope = rememberCoroutineScope()
        fun close() {
            visible.targetState = false
            scope.launch {
                delay(250)
                onClose()
            }
        }
        BackHandler { close() }

        // Saved: a tick of feedback, then a countdown; touching the sheet keeps it open.
        var secondsLeft by remember { mutableIntStateOf(AUTO_CLOSE_SECONDS) }
        var held by remember { mutableStateOf(false) }
        LaunchedEffect(state is State.Saved) {
            if (state is State.Saved) {
                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                while (secondsLeft > 0) {
                    delay(1_000)
                    if (held) return@LaunchedEffect
                    secondsLeft--
                }
                close()
            }
        }

        Box(
            modifier =
                Modifier.fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.32f))
                    .tapCloses { close() },
            contentAlignment = Alignment.BottomCenter,
        ) {
            AnimatedVisibility(
                visibleState = visible,
                enter = slideInVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) { it } + fadeIn(),
                exit = slideOutVertically(MaterialTheme.motionScheme.fastSpatialSpec()) { it } + fadeOut(),
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                    modifier =
                        Modifier.fillMaxWidth().clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClickLabel = stringResource(R.string.lede_t_keep_it_open),
                        ) {
                            held = true
                        },
                ) {
                    Column(
                        modifier =
                            Modifier.navigationBarsPadding()
                                .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Box(
                            Modifier.align(Alignment.CenterHorizontally)
                                .size(width = 36.dp, height = 4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
                        )
                        when (state) {
                            State.Saving -> Saving()
                            is State.Saved -> SavedContent(state.saved, secondsLeft, held, { onReadNow(state.saved) }, ::close)
                            is State.Failed -> FailedContent(state.message, ::close)
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun ColumnScope.Saving() {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.padding(vertical = 18.dp),
        ) {
            BriefLoading(modifier = Modifier.size(40.dp))
            Text(
                text = stringResource(R.string.read_later_saving),
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }

    @Composable
    private fun ColumnScope.SavedContent(
        saved: ReadLater.Saved,
        secondsLeft: Int,
        held: Boolean,
        onReadNow: () -> Unit,
        onDone: () -> Unit,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                modifier =
                    Modifier.size(40.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.Check, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
            }
            Column {
                Text(
                    text = if (!saved.fetched) "Saved the link" else stringResource(if (saved.alreadySaved) R.string.read_later_already else R.string.read_later_saved),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = if (saved.fetched) stringResource(R.string.read_later_where) else if (saved.offline) stringResource(R.string.lede_t_saved_link_no_internet) else "${saved.site} didn't let Lede load the text. The link is in Starred.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            shape = RoundedCornerShape(Corner.Card),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (saved.image != null) {
                    RYAsyncImage(
                        modifier = Modifier.size(64.dp).clip(RoundedCornerShape(14.dp)),
                        data = saved.image,
                        contentScale = ContentScale.Crop,
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = saved.site,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = saved.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    saved.minutes?.let {
                        Text(
                            text = stringResource(R.string.reading_time_min, it),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(onClick = onReadNow, modifier = Modifier.weight(1f).height(52.dp)) {
                Text(if (!saved.fetched) "Open the page" else stringResource(R.string.read_later_read_now))
            }
            Button(onClick = onDone, modifier = Modifier.weight(1f).height(52.dp)) {
                Text(stringResource(R.string.read_later_done))
            }
        }
        if (!held && secondsLeft > 0) {
            Text(
                text = stringResource(R.string.read_later_closes, secondsLeft),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
    }

    @Composable
    private fun ColumnScope.FailedContent(message: Int, onDone: () -> Unit) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(top = 4.dp),
        ) {
            Icon(
                Icons.Outlined.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(28.dp),
            )
            Text(
                text = stringResource(message),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
        }
        Button(onClick = onDone, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Text(stringResource(R.string.read_later_done))
        }
    }

    private companion object {
        const val AUTO_CLOSE_SECONDS = 3

        /** Lede (audit, 26 Dec, F58): saves go on when their sheet is closed; see [SavesGoOn]. */
        val saves = SavesGoOn<ReadLater.Saved>()
        /** How many sheets are up: with none, the save's end is said by a toast. */
        val sheets = AtomicInteger(0)

        fun failure(e: Throwable) = if (e is ReadLater.NotLocalAccount) R.string.read_later_not_local else R.string.read_later_failed
    }
}
