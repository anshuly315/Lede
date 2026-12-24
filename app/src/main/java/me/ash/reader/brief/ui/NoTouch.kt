package me.ash.reader.brief.ui

import android.view.accessibility.AccessibilityManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInputModeManager

/** Lede (audit, 25 Dec): the page is being worked with keys (a keyboard's Tab, a remote's arrows); a touch ends it at once. */
@Composable
fun byKeyboard(): Boolean = LocalInputModeManager.current.inputMode == InputMode.Keyboard

/**
 * Lede (audit, 25 Dec): bars that hide while a story scrolls stay on the page for someone who reaches buttons one by
 * one, with keys or with TalkBack: a hidden bar has no buttons to reach, and moving down the story is what hid it.
 */
@Composable
fun barsStay(): Boolean {
    val context = LocalContext.current
    val manager = remember(context) { context.getSystemService(AccessibilityManager::class.java) }
    var exploring by remember(manager) { mutableStateOf(manager?.isTouchExplorationEnabled == true) }
    DisposableEffect(manager) {
        val listener = AccessibilityManager.TouchExplorationStateChangeListener { exploring = it }
        manager?.addTouchExplorationStateChangeListener(listener)
        onDispose { manager?.removeTouchExplorationStateChangeListener(listener) }
    }
    return exploring || byKeyboard()
}
