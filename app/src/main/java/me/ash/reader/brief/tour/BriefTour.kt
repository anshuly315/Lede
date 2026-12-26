@file:Suppress("DEPRECATION") // Read You's DataStoreKey is deprecated; every preference here must still use it

package me.ash.reader.brief.tour

import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.RssFeed
import androidx.compose.material.icons.outlined.Palette


import me.ash.reader.brief.ui.groupShape
import me.ash.reader.brief.ui.Group
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.LaunchedEffect
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.LedeMotion
import me.ash.reader.brief.motion.holdHint
import androidx.compose.ui.layout.layout
import androidx.compose.foundation.combinedClickable
import androidx.compose.material.icons.outlined.Interests
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.toPath
import me.ash.reader.brief.ui.rememberPressFeel
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight // Lede (adaptive UI)
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.SettingsBackupRestore
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Newspaper
import me.ash.reader.brief.ui.Button // Brief You
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import me.ash.reader.brief.ui.FilledTonalButton // Brief You
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import me.ash.reader.brief.ui.TextButton // Brief You
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ireward.htmlcompose.HtmlText
import kotlinx.coroutines.launch
import me.ash.reader.R
import me.ash.reader.brief.ai.PhoneCheck
import me.ash.reader.brief.ui.GoogleSansWideFontFamily
import me.ash.reader.ui.component.base.RYDialog
import me.ash.reader.ui.ext.DataStoreKey
import me.ash.reader.ui.ext.dataStore
import me.ash.reader.ui.ext.fromJSONStringToDataStore
import me.ash.reader.ui.ext.put
import android.content.Context
import androidx.activity.result.contract.ActivityResultContracts
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.Dispatchers
import me.ash.reader.brief.backup.BackupService
import me.ash.reader.brief.looks.StartTourUi
import me.ash.reader.brief.looks.TourAgain
import me.ash.reader.brief.ui.style.DesignStyle
import me.ash.reader.ui.page.home.feeds.subscribe.SubscribeViewModel

/**
 * Lede (startup v2, 14 Dec): what the tour does, apart from how it looks: Restore (a backup file from Back up
 * everything, or a settings JSON from Troubleshooting), the picked topics and their feeds, and the terms. The
 * pages are drawn by [me.ash.reader.brief.looks.StyleTour] in the app's design style.
 */
@Composable
internal fun rememberTourUi(firstRun: Boolean, onRestored: () -> Unit): StartTourUi {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    var restored by rememberSaveable { mutableStateOf<Boolean?>(null) } // null: not tried; false: the file couldn't be read
    var restoredWhat by rememberSaveable { mutableStateOf<String?>(null) } // "Restored: subscriptions, …"
    var restoring by remember { mutableStateOf(false) } // a big backup takes a few seconds
    val restoreLauncher =
        androidx.activity.compose.rememberLauncherForActivityResult(
            ActivityResultContracts.OpenDocument()
        ) { uri ->
            if (uri == null) return@rememberLauncherForActivityResult
            val appContext = context.applicationContext
            restoring = true
            scope.launch {
                val outcome =
                    kotlinx.coroutines.withContext(Dispatchers.IO) {
                        runCatching {
                                val bytes =
                                    appContext.contentResolver.openInputStream(uri)!!.use {
                                        BackupService.readBackupFile(it)
                                    }
                                if ((bytes.size > 1 && bytes[0] == 'P'.code.toByte() && bytes[1] == 'K'.code.toByte()) || me.ash.reader.brief.backup.BackupLock.isSealed(bytes)) {
                                    // A zip: the full backup (Lede, 26 Dec: or one behind a backup password).
                                    val result =
                                        EntryPointAccessors.fromApplication(appContext, TourEntryPoint::class.java)
                                            .backupService()
                                            .restore(bytes)
                                    check(result.restored.isNotEmpty()) { "nothing restored" }
                                    me.ash.reader.brief.backup.restoreMessage(appContext, result)
                                } else {
                                    importSettings(appContext, String(bytes))
                                    null
                                }
                            }
                    }
                restoring = false
                restoredWhat = outcome.getOrNull()
                val ok = outcome.isSuccess
                restored = ok
                // Lede (owner, 26 Dec): a new phone doesn't have the backup's password, and these pages don't ask for one.
                if (outcome.exceptionOrNull() is me.ash.reader.brief.backup.BackupPasswordNeeded)
                    me.ash.reader.brief.motion.ledeToast(appContext, appContext.getString(me.ash.reader.R.string.lede_t_backup_password_first_run), long = true)
                if (ok) {
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    onRestored()
                } else {
                    haptic.performHapticFeedback(HapticFeedbackType.Reject)
                }
            }
        }
    // Lede: the topics picked (interest keys, see Interests.kt), and feeds unticked among their suggestions.
    var topicsChosen by rememberSaveable { mutableStateOf(setOf<String>()) }
    var feedsUnticked by rememberSaveable { mutableStateOf(setOf<String>()) }
    var topicsApplied by rememberSaveable { mutableStateOf(false) }
    val subscribe: SubscribeViewModel = androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel()
    var termsVisible by remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme
    RYDialog(
        visible = termsVisible,
        onDismissRequest = { termsVisible = false },
        title = { Text(text = stringResource(R.string.terms_of_service)) },
        text = {
            SelectionContainer {
                HtmlText(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    text = stringResource(R.string.brief_tos_content),
                    style = MaterialTheme.typography.bodySmall.copy(color = scheme.onSurfaceVariant),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { termsVisible = false }) { Text(text = stringResource(R.string.tour_close)) }
        },
    )
    return StartTourUi(
        firstRun = firstRun,
        restoring = restoring,
        restored = restored,
        restoredWhat = restoredWhat,
        chosen = topicsChosen,
        applied = topicsApplied,
        onRestore = {
            haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
            if (!restoring) restoreLauncher.launch(arrayOf("*/*"))
        },
        onToggle = { k -> topicsChosen = if (k in topicsChosen) topicsChosen - k else topicsChosen + k },
        onTerms = {
            haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
            termsVisible = true
        },
        // Lede: follow the ticked feeds of the picked topics, once.
        followPicked = {
            if (topicsChosen.isNotEmpty() && !topicsApplied) {
                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                val picked = Interests.all(context).filter { it.key in topicsChosen }
                Interests.apply(context, picked, feedsUnticked) { folder, url, done ->
                    subscribe.quickFollow(url, null, folderName = folder) { problem, _ -> done(problem) }
                }
                topicsApplied = true
            }
        },
        // Lede (8 Dec 22:02): the count and Review stay put above the buttons.
        summary = {
            InterestSummary(
                chosen = topicsChosen,
                flipped = feedsUnticked,
                onFlip = { m -> feedsUnticked = if (m in feedsUnticked) feedsUnticked - m else feedsUnticked + m },
            )
        },
    )
}

/** The tour again, from Help & info: the same three pages in the app's style (Restore included), without the agreement. */
@Composable
fun BriefTourDialog(onDismiss: () -> Unit, onSetUpAi: () -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        TourAgain(onDone = onDismiss)
    }
}

/** A settings backup read into the app's settings; throws if the file isn't one. */
private suspend fun importSettings(context: Context, json: String) {
    require(json.trimStart().startsWith("{")) { "not a settings backup" }
    json.fromJSONStringToDataStore(context)
}

/** The backup service, for the tour's Restore (it isn't a screen with a view model). */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface TourEntryPoint {
    fun backupService(): BackupService
}

/** Lede (wide screens): how many topic tiles sit in a row: 2 on phones, 3 on an open foldable, 4 on a tablet. */
internal val LocalTourColumns = androidx.compose.runtime.compositionLocalOf { 2 }

/** The tour's one card surface (also the topic tiles' and the sample list's). */
internal val TourCardShape @Composable get() = RoundedCornerShape(if (BriefStyle.paper) 6.dp else if (BriefStyle.design == DesignStyle.Classic) 12.dp else 22.dp)
