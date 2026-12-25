package me.ash.reader.brief.dev

import android.content.BroadcastReceiver
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.inspector.WindowInspector
import androidx.activity.ComponentActivity
import androidx.core.view.children
import androidx.lifecycle.lifecycleScope
import java.io.File
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import me.ash.reader.brief.list.openSettingsPage
import me.ash.reader.brief.search.SettingsSearch
import me.ash.reader.brief.search.resolve

/**
 * Lede (26 Dec), debug builds only: opens every setting the Settings search offers, as a tap on the result does, and writes
 * to files/search.txt whether it showed up on the page it is said to be on. Nothing is tapped or changed. Start it on Settings:
 *
 *     adb shell am broadcast -n com.ay.lede.dev/me.ash.reader.brief.dev.SearchWalk
 *     adb shell run-as com.ay.lede.dev cat files/search.txt
 */
class SearchWalk : BroadcastReceiver() {
    /** A window's own view doesn't know its activity; the views inside it do. */
    private fun activityOf(view: View): ComponentActivity? =
        generateSequence(view.context) { (it as? ContextWrapper)?.baseContext }.filterIsInstance<ComponentActivity>().firstOrNull()
            ?: (view as? ViewGroup)?.children?.firstNotNullOfOrNull(::activityOf)

    override fun onReceive(context: Context, intent: Intent) {
        val file = File(context.filesDir, "search.txt")
        val activity = WindowInspector.getGlobalWindowViews().firstNotNullOfOrNull(::activityOf) ?: return file.writeText("Lede isn't open\n")
        val all = resolve(context).filterNot { it.isPage }.distinctBy { it.route to it.title } // what the look in use offers
        val from = intent.getIntExtra("from", 0)
        activity.lifecycleScope.launch {
            activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            if (from == 0) file.writeText("${all.size} settings\n")
            all.drop(from).forEachIndexed { i, result ->
                val open = openSettingsPage ?: return@forEachIndexed
                SettingsSearch.lookFor(result)
                open(result.route, result.title)
                var found = false
                var waited = 0
                while (waited < 14000 && !found && SettingsSearch.target != null) { delay(40); waited += 40; found = SettingsSearch.found }
                val shown = SettingsSearch.target
                val how = when { found && shown != null && shown != result.title -> "its row '$shown'"; found -> "found"; shown == null -> "NOT ON THE PAGE"; else -> "NOTHING CAME UP" }
                file.appendText("${from + i}\t$how\t$waited ms\t${result.route}\t${result.title}\n")
                delay(if (found) 300 else 100)
                SettingsSearch.target = null
                SettingsSearch.instead = null
                SettingsSearch.found = false
                activity.onBackPressedDispatcher.onBackPressed()
                delay(650)
            }
            file.appendText("done\n")
            activity.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }
}
