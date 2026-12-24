package me.ash.reader.brief.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalConfiguration
import java.util.Locale

/**
 * Lede (audit, 24 Dec, Lint): the phone's first language, read in a way Compose watches, so dates and month names
 * on screen follow a language change at once. `Locale.getDefault()` inside a composable is read once and kept.
 */
@Composable
@ReadOnlyComposable
fun ledeLocale(): Locale = LocalConfiguration.current.locales[0] ?: Locale.getDefault()
