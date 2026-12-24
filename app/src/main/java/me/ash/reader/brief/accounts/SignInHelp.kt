package me.ash.reader.brief.accounts

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import me.ash.reader.R
import me.ash.reader.brief.app.LocalNetwork
import me.ash.reader.brief.ui.isNoConnection
import me.ash.reader.brief.ui.isTimeout

/**
 * Lede (audit, 25 Dec): Android 17 lets an app reach the home network only after the reader agrees, and until then a
 * connection there hangs and times out. Lede asked at its start, when a home server was already set up; a new one could
 * not be added, as its first sign-in is that connection. This asks at the moment an address at home is about to be used.
 */
class HomeNetwork internal constructor(private val mustAsk: (String) -> Boolean) {
    internal var ask: () -> Unit = {}
    private var waiting: ((Boolean) -> Unit)? = null

    /** Runs [go] at once for an address out on the internet, or when Android has agreed already; else asks first. */
    fun before(url: String, refused: () -> Unit, go: () -> Unit) {
        if (!mustAsk(url.trim())) return go()
        waiting = { yes -> if (yes) go() else refused() }
        ask()
    }

    internal fun answered(yes: Boolean) {
        val then = waiting
        waiting = null
        then?.invoke(yes)
    }

    companion object {
        /** What the Add feeds box holds, as an address: "192.168.1.5/feed" is one, a word to search for is not. */
        fun typed(text: String): String = when {
            "://" in text -> text
            ' ' !in text && '.' in text -> "http://$text"
            else -> ""
        }
    }
}

@Composable
fun rememberHomeNetwork(): HomeNetwork {
    val context = LocalContext.current
    val home = remember(context) { HomeNetwork { LocalNetwork.mustAsk(context, it) } }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { home.answered(it) }
    SideEffect { home.ask = { launcher.launch(LocalNetwork.PERMISSION) } }
    return home
}

/**
 * Lede (audit, 25 Dec): what an account form says when signing in did not work. It was a message at the top of the app,
 * which the form covers, and it said "Unauthorized" whatever had gone wrong.
 */
class SignIn internal constructor(private val context: Context, private val home: HomeNetwork, val scroll: ScrollState) {
    var problem by mutableStateOf<String?>(null)
        internal set

    /** Clears the last problem and starts, once Android lets Lede reach [url]. */
    fun start(url: String, go: () -> Unit) {
        problem = null
        home.before(url, refused = { problem = context.getString(R.string.lede_t_home_network_blocked) }, go = go)
    }

    fun failed(e: Throwable?) {
        problem = context.getString(signInWords(e))
    }
}

@Composable
fun rememberSignIn(open: Boolean): SignIn {
    val context = LocalContext.current
    val home = rememberHomeNetwork()
    val scroll = rememberScrollState()
    val signIn = remember(context, home, scroll) { SignIn(context, home, scroll) }
    LaunchedEffect(open) { if (!open) signIn.problem = null }
    LaunchedEffect(signIn.problem) { if (signIn.problem != null) scroll.animateScrollTo(0) }
    return signIn
}

/** The line at the top of an account form; nothing at all until a sign-in fails. */
@Composable
fun SignInProblem(signIn: SignIn) {
    val words = signIn.problem ?: return
    Text(
        words,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.error,
        modifier = Modifier.padding(top = 4.dp).semantics { liveRegion = LiveRegionMode.Polite },
    )
}

/** Why a sign-in failed: no way to the server, a slow one, something else at that address, or a refused login. */
@StringRes
internal fun signInWords(e: Throwable?): Int = when {
    e == null -> R.string.lede_t_sign_in_refused
    e.isNoConnection() -> R.string.lede_t_sign_in_unreachable
    e.isTimeout() -> R.string.lede_t_sign_in_slow
    e is javax.net.ssl.SSLException -> R.string.lede_t_sign_in_certificate
    e is java.io.IOException -> R.string.lede_t_sign_in_unreachable
    "parse" in e.message.orEmpty() -> R.string.lede_t_sign_in_not_a_server
    else -> R.string.lede_t_sign_in_refused
}
