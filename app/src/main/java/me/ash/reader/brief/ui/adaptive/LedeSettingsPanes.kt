package me.ash.reader.brief.ui.adaptive

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import me.ash.reader.R
import me.ash.reader.brief.ui.LocalBackStack
import me.ash.reader.brief.ui.LocalSettingsSelected
import me.ash.reader.ui.page.nav3.key.Route

/*
 * Lede (adaptive UI, phase 3): Settings in two panes on Expanded windows (840 dp and up), the
 * owner's pick. The settings home stays on the left (400 dp) with the chosen row highlighted; the
 * chosen page fills the right, capped at the form width and centred. The right pane has a back stack
 * of its own, so a deeper page (a style page inside Colour & style) opens there and Back closes it
 * there first. On narrower windows Settings is the single page it always was.
 */

/** Opens the first page of the settings home when Settings opens. */
private val FirstPage: NavKey = Route.ColorAndStyle

/**
 * [home] draws the settings home; it is given what to call when a row is chosen. [onClose] closes
 * Settings; [toFeeds] goes to the Feeds page (Feeds & sync's "Feeds" button).
 */
@Composable
fun LedeSettingsPanes(
    onClose: () -> Unit,
    toFeeds: () -> Unit,
    home: @Composable (choose: (NavKey) -> Unit) -> Unit,
) {
    val stack = rememberNavBackStack(FirstPage)
    val choose: (NavKey) -> Unit = { route ->
        if (stack.size != 1 || stack.firstOrNull() != route) {
            stack.add(route)
            while (stack.size > 1) stack.removeAt(0)
        }
    }
    // The settings home's own rows open pages through the app's back stack; here they choose instead.
    val choosing = remember(stack) { ChoosingList(stack, choose) }
    val nav = SettingsNav(
        add = { stack.add(it) },
        onBack = { if (stack.size > 1) stack.removeAt(stack.lastIndex) else onClose() },
        toFeeds = toFeeds,
    )
    // Lede (25 Dec, phone check): the list and the story stay underneath, and TalkBack still read them through the line
    // between the panes. A pane with a name of its own covers them, and is announced when it opens.
    val name = stringResource(R.string.settings)
    Row(Modifier.fillMaxSize().semantics { isTraversalGroup = true; paneTitle = name }.background(MaterialTheme.colorScheme.surface)) {
        Box(Modifier.width(LedeWidth.SidePane).fillMaxHeight()) {
            CompositionLocalProvider(
                LocalBackStack provides choosing,
                LocalSettingsSelected provides stack.firstOrNull(),
            ) {
                ProvidePaneWidth(LedeWidth.SidePane) { home(choose) }
            }
        }
        VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Box(Modifier.weight(1f).fillMaxHeight()) {
            Box(Modifier.ledeContentWidth(LedeWidth.Form).fillMaxHeight()) {
                CompositionLocalProvider(LocalBackStack provides stack) {
                    NavDisplay(
                        backStack = stack,
                        modifier = Modifier.fillMaxSize(),
                        entryDecorators = listOf(
                            rememberSaveableStateHolderNavEntryDecorator(),
                            rememberViewModelStoreNavEntryDecorator(),
                        ),
                        onBack = { if (stack.size > 1) stack.removeAt(stack.lastIndex) },
                        entryProvider = { key ->
                            settingsEntry(key, nav, entry = { k, c -> NavEntry(k) { c(it) } })
                                ?: NavEntry(key) {}
                        },
                    )
                }
            }
        }
    }
}

/** The app's back stack as the settings home sees it in two panes: opening a page chooses it instead. */
private class ChoosingList(private val target: List<NavKey>, private val choose: (NavKey) -> Unit) : AbstractMutableList<Any>() {
    override val size: Int get() = target.size
    override fun get(index: Int): Any = target[index]
    override fun add(index: Int, element: Any) { (element as? NavKey)?.let(choose) }
    override fun removeAt(index: Int): Any = target[index]
    override fun set(index: Int, element: Any): Any = target[index]
}
