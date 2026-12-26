package me.ash.reader.brief.lock

import android.app.Activity
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import me.ash.reader.R
import me.ash.reader.brief.looks.StartStyle
import me.ash.reader.brief.splash.InStyle
import me.ash.reader.brief.splash.LocalOpeningQuiet
import me.ash.reader.brief.splash.OpeningKind
import me.ash.reader.brief.splash.OpeningPlay
import me.ash.reader.brief.splash.StyleOpening
import me.ash.reader.brief.ui.Button
import me.ash.reader.brief.ui.Corner
import me.ash.reader.brief.ui.ledeButtonShape
import me.ash.reader.ui.ext.findActivity

/**
 * Lede's pages, behind the lock page while [AppLock.locked]. The pages stay as they were (the story being read is
 * still open after unlocking), but nothing of them is drawn, touched or read out. The lock page is a window of its
 * own, so a menu or sheet that was open when Lede was left is behind it too.
 */
@Composable
fun AppLockGate(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val activity = context.findActivity()
    remember { AppLock.init(context); 0 }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val watch = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> if (activity?.isChangingConfigurations != true) AppLock.left()
                Lifecycle.Event.ON_START -> AppLock.cameBack()
                else -> {}
            }
        }
        owner.lifecycle.addObserver(watch)
        onDispose { owner.lifecycle.removeObserver(watch) }
    }
    LaunchedEffect(AppLock.on) { activity?.hideInRecents(AppLock.on) }
    val locked = AppLock.locked && AppLock.canLock(context)
    if (AppLock.locked && !locked) SideEffect { AppLock.unlocked() } // the phone has no screen lock any more: nothing to ask

    Box(Modifier.fillMaxSize()) {
        Box(if (locked) Modifier.fillMaxSize().clearAndSetSemantics { } else Modifier.fillMaxSize()) { content() }
        if (locked) {
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface).pointerInput(Unit) { detectTapGestures { } })
            Dialog(
                onDismissRequest = {},
                properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = false, dismissOnClickOutside = false, decorFitsSystemWindows = false),
            ) {
                BackHandler { activity?.moveTaskToBack(true) }
                // The window is new: its status bar's clock and icons must be dark on a light page, as in the app.
                val view = LocalView.current
                val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
                SideEffect {
                    (view.parent as? DialogWindowProvider)?.window?.let { window ->
                        WindowCompat.getInsetsController(window, view).apply { isAppearanceLightStatusBars = !dark; isAppearanceLightNavigationBars = !dark }
                    }
                }
                LockPage(onUnlock = { activity?.let(::askToUnlock) })
                LaunchedEffect(Unit) { activity?.let(::askToUnlock) }
            }
        }
    }
}

/** The resting picture of the style's own opening, a few words, and Unlock (the phone's box opens by itself the first time). */
@Composable
internal fun LockPage(onUnlock: () -> Unit) {
    val style = StartStyle.current()
    InStyle(style) {
        val scheme = MaterialTheme.colorScheme
        Box(Modifier.fillMaxSize().background(scheme.surface)) {
            Box(Modifier.fillMaxSize().clearAndSetSemantics { }) {
                // Without its figures ("5 new since you last read"): they are for whoever has unlocked.
                CompositionLocalProvider(LocalOpeningQuiet provides true) { StyleOpening(style, OpeningKind.Style, onFinished = {}, play = OpeningPlay.Still) }
            }
            Column(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                when (style) {
                    StartStyle.Eink -> Text(stringResource(R.string.lede_t_edition_locked), style = MaterialTheme.typography.titleMedium, fontFamily = FontFamily.Serif, fontStyle = FontStyle.Italic, color = scheme.onSurface)
                    StartStyle.Expressive -> Surface(shape = Corner.Full, color = scheme.tertiaryContainer, contentColor = scheme.onTertiaryContainer) {
                        Row(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(stringResource(R.string.lede_t_locked), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    StartStyle.Classic -> Text(stringResource(R.string.lede_t_lede_is_locked), style = MaterialTheme.typography.bodyLarge, color = scheme.onSurface)
                }
                Spacer(Modifier.height(28.dp))
                Button(onClick = onUnlock, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = ledeButtonShape()) { Text(stringResource(R.string.lede_t_unlock)) }
            }
        }
    }
}

private var asking = false

/** The phone's own box: fingerprint or face where it has them, else its PIN, pattern or password. */
internal fun askToUnlock(activity: Activity) = confirmItIsYou(activity, activity.getString(R.string.lede_t_unlock_lede)) { AppLock.unlocked() }

internal fun confirmItIsYou(activity: Activity, title: String, onYes: () -> Unit) {
    if (asking) return
    asking = true
    runCatching {
        val prompt = BiometricPrompt.Builder(activity).setTitle(title).apply {
            if (Build.VERSION.SDK_INT >= 30) setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL)
            else @Suppress("DEPRECATION") setDeviceCredentialAllowed(true)
        }.build()
        prompt.authenticate(CancellationSignal(), activity.mainExecutor, object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) { asking = false; onYes() }
            override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) { asking = false }
        })
    }.onFailure { asking = false }
}

/** While the lock is on, the recent apps view has no picture of Lede (before Android 13 that also stops screenshots). */
private fun Activity.hideInRecents(hide: Boolean) {
    if (Build.VERSION.SDK_INT >= 33) setRecentsScreenshotEnabled(!hide)
    else if (hide) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE) else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
}
