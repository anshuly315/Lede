package me.ash.reader.brief.dev

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.view.View
import android.view.ViewGroup
import android.view.inspector.WindowInspector
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.TextLayoutResult
import java.io.File

/**
 * Lede (owner, 25 Dec: "some summaries and descriptions in the settings get cut off"), debug builds only: writes every
 * text on the screen that isn't shown whole to files/cut.txt, so a page can be checked without looking for each "…".
 *
 *     adb shell am broadcast -n com.ay.lede.dev/me.ash.reader.brief.dev.CutTexts
 *     adb shell run-as com.ay.lede.dev cat files/cut.txt
 *
 * With `--ez all true` it writes every text it looked at instead, with the lines it takes: to see that nothing is missed.
 */
class CutTexts : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val lines = WindowInspector.getGlobalWindowViews().filter { it.isShown }.flatMap(::owners)
            .flatMap { it.semanticsOwner.getAllSemanticsNodes(mergingEnabled = false) }
            .mapNotNull(if (intent.getBooleanExtra("all", false)) ::seen else ::cut).distinct()
        File(context.filesDir, "cut.txt").writeText(lines.joinToString("\n", postfix = "\n"))
    }

    private fun owners(view: View): List<ViewRootForTest> = listOfNotNull(view as? ViewRootForTest) +
        ((view as? ViewGroup)?.let { g -> (0 until g.childCount).flatMap { owners(g.getChildAt(it)) } } ?: emptyList())

    private fun laidOut(node: SemanticsNode): TextLayoutResult? = mutableListOf<TextLayoutResult>()
        .also { node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(it) }.firstOrNull()

    private fun seen(node: SemanticsNode): String? = laidOut(node)?.let { "text\t${it.lineCount} lines\t${node.boundsInRoot}\t${it.layoutInput.text.text.replace('\n', ' ')}" }

    private fun cut(node: SemanticsNode): String? {
        val seen = node.boundsInRoot
        if (seen.width <= 0f || seen.height <= 0f) return null
        val laid = laidOut(node) ?: return null
        val text = laid.layoutInput.text.text.replace('\n', ' ')
        val at = "${seen.center.x.toInt()},${seen.center.y.toInt()}"
        // (hasVisualOverflow won't do: a pixel of rounding makes it true for nearly every one-line text.)
        val shown = laid.getLineEnd(laid.lineCount - 1, visibleEnd = true).coerceAtMost(text.length)
        if (text.drop(shown).isNotBlank()) return "ends early\t${laid.lineCount} lines\t$at\t${text.take(shown)}|${text.drop(shown)}"
        // (A text free to be as tall as it likes is whole, though a tight line height makes its box less tall than its lines.)
        val squeezed = laid.multiParagraph.height > laid.size.height + 3 && laid.layoutInput.constraints.maxHeight < laid.multiParagraph.height
        if (squeezed || !laid.layoutInput.softWrap && laid.multiParagraph.width > laid.size.width + 3)
            return "cut by its box\t${laid.size.width}x${laid.size.height}\t$at\t$text"
        // Whole in itself, but a box around it is too small. (What a list has scrolled halfway out is not meant.)
        val missing = node.size.width - seen.width > 3f || node.size.height - seen.height > 3f
        return if (missing && !atEdgeOfAList(node, seen)) "hidden in part\t${node.size.width}x${node.size.height} of which ${seen.width.toInt()}x${seen.height.toInt()}\t$at\t$text" else null
    }

    private fun atEdgeOfAList(node: SemanticsNode, seen: Rect): Boolean = generateSequence(node.parent) { it.parent }
        .filter { SemanticsProperties.VerticalScrollAxisRange in it.config || SemanticsProperties.HorizontalScrollAxisRange in it.config }
        .map { it.boundsInRoot }
        .any { seen.top <= it.top + 1 || seen.bottom >= it.bottom - 1 || seen.left <= it.left + 1 || seen.right >= it.right - 1 }
}
