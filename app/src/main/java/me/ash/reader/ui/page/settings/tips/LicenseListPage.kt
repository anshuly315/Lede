package me.ash.reader.ui.page.settings.tips

import androidx.compose.runtime.Composable
import me.ash.reader.brief.about.LicensesPage

/**
 * Lede (owner, 10 Dec): the licences page is now [me.ash.reader.brief.about.LicensesPage]: Lede's own
 * GPL-3.0 text, where it comes from, what is bundled with it, and every library (searchable). The
 * old top-bar star linked to a LICENSE file on GitHub that the public repo doesn't have.
 */
@Composable
fun LicenseListPage(
    onBack: () -> Unit,
) {
    LicensesPage(onBack = onBack)
}
