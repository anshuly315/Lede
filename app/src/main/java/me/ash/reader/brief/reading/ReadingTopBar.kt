package me.ash.reader.brief.reading

// Brief You's copy of Read You's reading-page top bar (ui/page/home/reading/TopBar.kt), which it
// rewrote: tonal buttons, the article title and time left once scrolled, and a wavy progress bar.
// Read You's original stays untouched.

import androidx.compose.material.icons.automirrored.outlined.MenuOpen
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material.icons.outlined.Link
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.derivedStateOf
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.Text
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import me.ash.reader.brief.ui.TonalCircleButton
import me.ash.reader.brief.ui.TopBarAction
import me.ash.reader.brief.ui.TopBarButtonGroup
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.outlined.Web
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.setValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import me.ash.reader.R
import me.ash.reader.infrastructure.preference.LocalReadingPageTonalElevation
import me.ash.reader.infrastructure.preference.LocalSharedContent
import me.ash.reader.infrastructure.preference.ReadingPageTonalElevationPreference
import me.ash.reader.ui.component.base.FeedbackIconButton
import me.ash.reader.ui.page.adaptive.NavigationAction
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import me.ash.reader.brief.motion.LocalHoldHint
import me.ash.reader.brief.ui.BriefDropdownMenu
import me.ash.reader.brief.ui.BriefLinearProgress

private val topBarSizeSpec = spring<IntSize>(stiffness = 700f)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BriefTopBar(
    isShow: Boolean,
    isScrolled: Boolean = false,
    title: String? = "",
    /** How far the article has been scrolled, 0 to 1 (a thin wavy bar under the top bar). */
    progress: () -> Float = { 0f },
    /** "3 min left", under the small title once you scrolled past the header. */
    timeLeft: String? = null,
    link: String? = "",
    navigationAction: NavigationAction,
    onClick: (() -> Unit)? = null,
    onNavButtonClick: (NavigationAction) -> Unit = {},
    onNavigateToStylePage: () -> Unit,
    onSummarize: (() -> Unit)? = null,
    /** Translate the article: a tap translates or flips to the original, a long press picks the language. */
    onTranslate: (() -> Unit)? = null,
    onTranslateLong: (() -> Unit)? = null,
    translateSelected: Boolean = false,
    /** Lede (owner, 6 Dec): translate into a chosen language (the menu offers English, the usual language and Other…). */
    onTranslateTo: ((String) -> Unit)? = null,
    /** Lede: Translate sits in the bar only for an article in another language; else in the menu. */
    showTranslate: Boolean = true,
    /** A long press on Share: the article as a newspaper. */
    onShareNewspaper: (() -> Unit)? = null,
    /** Lede: Learn a language from this article. */
    onLearn: (() -> Unit)? = null,
    /** Lede (owner, 6 Dec): the read aloud button, left of Translate (it was in the reading bar). */
    readAloud: (@Composable () -> Unit)? = null,
    /** Lede (owner, 21 Dec, mock-up "open-mode"): whether the site's page is showing, and the flip between it and the reader. */
    pageShown: Boolean? = null,
    onTogglePage: (() -> Unit)? = null,
) {
    CompositionLocalProvider(LocalHoldHint provides false) { // Lede (owner, 9 Dec): no hold rings on the article's top bar
    val context = LocalContext.current
    val sharedContent = LocalSharedContent.current
    val uriHandler = LocalUriHandler.current // Lede
    var menu by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) } // Lede: survives the screen restart a Day/Night pick causes, so the menu stays open
    var shareMenu by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) } // Lede
    var translateMenu by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) } // Lede
    val isOutlined =
        LocalReadingPageTonalElevation.current == ReadingPageTonalElevationPreference.Outlined

    val toTop = stringResource(R.string.lede_t_top_of_the_article)
    val containerColor by
        animateColorAsState(
            with(MaterialTheme.colorScheme) {
                if (isOutlined || !isScrolled) surface else surfaceContainer
            },
            label = "",
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        )

    Box(modifier = Modifier.fillMaxSize().zIndex(1f), contentAlignment = Alignment.TopCenter) {
        // Lede (owner, 21 Dec, design round 3): over the article's picture the bar is a soft fade of the page colour, so
        // the picture shows through and the buttons stay readable; once the page scrolls it is the solid bar again.
        val overPicture = ReaderHero.over && !isScrolled
        val fadeTop = MaterialTheme.colorScheme.surface.copy(alpha = 0.30f) // only enough for the clock; the buttons have their own backing
        // Lede (round 8 review, 21 Dec): with the bar hidden, the text was cut off sharp under the clock; it now fades out
        // over a short band below the status bar.
        var barHeight by androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(0) }
        if (!isShow && !overPicture) {
            Box(
                Modifier.fillMaxWidth().height(20.dp).offset { IntOffset(0, barHeight) }
                    .drawBehind { drawRect(Brush.verticalGradient(listOf(containerColor, containerColor.copy(alpha = 0f)))) }
            )
        }
        Column(modifier = Modifier.onSizeChanged { barHeight = it.height }.drawBehind {
            if (overPicture) drawRect(Brush.verticalGradient(listOf(fadeTop, fadeTop.copy(alpha = 0f))))
            else drawRect(containerColor)
        }) {
            Spacer(
                modifier =
                    Modifier.fillMaxWidth()
                        .height(WindowInsets.statusBars.asPaddingValues().calculateTopPadding())
            )
            AnimatedVisibility(
                visible = isShow,
                enter = expandVertically(expandFrom = Alignment.Bottom, animationSpec = topBarSizeSpec),
                exit = shrinkVertically(shrinkTowards = Alignment.Bottom, animationSpec = topBarSizeSpec),
            ) {
                CompositionLocalProvider(LocalOverPicture provides overPicture) {
                TopAppBar(
                    // Past the header: the article's title, small, with the time left under it.
                    title = {
                        androidx.compose.animation.AnimatedVisibility(
                            visible = isScrolled && !title.isNullOrBlank(),
                            enter = fadeIn(),
                            exit = fadeOut(),
                        ) {
                            Column {
                                Text(
                                    text = title.orEmpty(),
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                timeLeft?.let {
                                    Text(
                                        text = it,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    },
                    modifier =
                        if (onClick == null) Modifier
                        else
                            Modifier.clickable(
                                onClick = onClick,
                                onClickLabel = toTop.takeIf { isScrolled },
                                indication = null,
                                interactionSource = remember { MutableInteractionSource() },
                            ).then(if (isScrolled) Modifier else Modifier.semantics { contentDescription = toTop }), // Lede (25 Dec, TalkBack): with no title on it the bar had no name
                    windowInsets = WindowInsets(0.dp),
                    navigationIcon = {
                        val imageVector =
                            when (navigationAction) {
                                NavigationAction.Close -> Icons.Outlined.Close
                                NavigationAction.HideList -> Icons.AutoMirrored.Outlined.MenuOpen
                                NavigationAction.ExpandList -> Icons.Outlined.Menu
                            }
                        val contentDescription =
                            when (navigationAction) {
                                NavigationAction.Close -> stringResource(R.string.close)
                                NavigationAction.HideList -> "Hide list"
                                NavigationAction.ExpandList -> "Expand list"
                            }
                        // Material 3 Expressive: tonal buttons, like the list's top bar.
                        TonalCircleButton(icon = imageVector, description = contentDescription) {
                            onNavButtonClick(navigationAction)
                        }
                    },
                    actions = {
                        // Lede (21 Dec): on the site's page, "Reader" flips back to Lede's own page.
                        if (pageShown == true && onTogglePage != null) OutlinedButton(
                            onClick = onTogglePage, shape = me.ash.reader.brief.ui.ledeButtonShape(),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier.height(34.dp).padding(end = 6.dp),
                        ) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_reader), style = MaterialTheme.typography.labelLarge) }
                        TopBarButtonGroup(
                            buildList {
                                if (onSummarize != null) {
                                    add(
                                        TopBarAction(
                                            Icons.Outlined.AutoAwesome,
                                            stringResource(R.string.ai_summarize),
                                        ) {
                                            onSummarize()
                                        }
                                    )
                                }
                            }
                        )
                        me.ash.reader.brief.reading.ArticleButtons.init(context) // Lede (owner, 21 Dec, note 9): each button can be switched off
                        // Lede (bar-button-picker): this bar's actions, for the bottom bar's buttons.
                        SideEffect {
                            val a = ArticleActions
                            a.share = if (!link.isNullOrBlank()) { { sharedContent.share(context, title, link) } } else null
                            a.copyLink = if (!link.isNullOrBlank()) { {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("link", link))
                            } } else null
                            a.picture = onShareNewspaper
                            a.translate = if (onTranslate != null && (showTranslate || translateSelected)) { { onTranslate() } } else null
                            a.readingSettings = onNavigateToStylePage
                        }
                        if (me.ash.reader.brief.reading.ArticleButtons.on(me.ash.reader.brief.reading.ArticleButtons.Button.ReadAloud) && me.ash.reader.brief.reading.ArticleButtons.Item.ReadAloud !in me.ash.reader.brief.reading.ArticleButtons.bar) readAloud?.invoke() // Lede (22 Dec): not at the top when it sits in the bar // Lede (owner, 6 Dec): read aloud sits left of Translate
                        // Lede (owner, 6 Dec): one Translate button, only for an article in another language.
                        // A tap translates into the language set in Languages; a long press offers English or another language.
                        if (onTranslate != null && (showTranslate || translateSelected) && me.ash.reader.brief.reading.ArticleButtons.on(me.ash.reader.brief.reading.ArticleButtons.Button.Translate)) Box {
                            TonalCircleButton(
                                icon = Icons.Outlined.Translate,
                                description = stringResource(R.string.translate_action),
                                selected = translateSelected,
                                onLongClick = { translateMenu = true },
                            ) { onTranslate() }
                            BriefDropdownMenu(expanded = translateMenu, onDismissRequest = { translateMenu = false }) {
                                DropdownMenuItem(
                                    text = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_translate_to_english)) },
                                    leadingIcon = { Icon(Icons.Outlined.Translate, null) },
                                    onClick = { translateMenu = false; if (onTranslateTo != null) onTranslateTo("en") else onTranslate() },
                                )
                                if (onTranslateLong != null) DropdownMenuItem(
                                    text = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_translate_to_another_language)) },
                                    leadingIcon = { Icon(Icons.Outlined.Translate, null) },
                                    onClick = { translateMenu = false; onTranslateLong() },
                                )
                            }
                        }
                        // Lede (owner, 5 Dec): Share has its own button and menu; the rest is under the dots.
                        if ((!link.isNullOrBlank() || onShareNewspaper != null) && me.ash.reader.brief.reading.ArticleButtons.on(me.ash.reader.brief.reading.ArticleButtons.Button.Share)) Box {
                            TonalCircleButton(icon = Icons.Outlined.IosShare, description = "Share") { shareMenu = true }
                            BriefDropdownMenu(expanded = shareMenu, onDismissRequest = { shareMenu = false }) { // Lede: the jelly menu
                                if (!link.isNullOrBlank()) DropdownMenuItem(
                                    text = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_share_link)) },
                                    leadingIcon = { Icon(Icons.Outlined.Link, null) },
                                    onClick = { shareMenu = false; sharedContent.share(context, title, link) },
                                )
                                if (onShareNewspaper != null) DropdownMenuItem(
                                    text = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_share_as_a_picture)) },
                                    leadingIcon = { Icon(Icons.Outlined.Image, null) },
                                    onClick = { shareMenu = false; onShareNewspaper() },
                                )
                                if (!link.isNullOrBlank()) DropdownMenuItem(
                                    text = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_copy_link)) },
                                    leadingIcon = { Icon(Icons.Outlined.ContentCopy, null) },
                                    onClick = {
                                        shareMenu = false
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("link", link))
                                    },
                                )
                            }
                        }
                        Box {
                            TonalCircleButton(icon = Icons.Outlined.MoreVert, description = "More") { menu = true }
                            BriefDropdownMenu(expanded = menu, onDismissRequest = { menu = false }) { // Lede: the jelly menu
                                DayNightMenuRow() // Lede (owner, 11 Dec): Day / Night at the top of ⋮
                                // Lede (bar-button-picker, mock-up C): a bar button taken out of the bar is still here.
                                run {
                                    val a = ArticleActions
                                    val inBar = me.ash.reader.brief.reading.ArticleButtons.bar
                                    @Composable fun extra(item: me.ash.reader.brief.reading.ArticleButtons.Item, text: String, run: (() -> Unit)?) {
                                        if (item !in inBar && run != null) DropdownMenuItem(
                                            text = { Text(text) },
                                            leadingIcon = { Icon(item.icon(), null) },
                                            onClick = { menu = false; run() },
                                        )
                                    }
                                    extra(ArticleButtons.Item.Ai, "AI summary", a.summarize)
                                    extra(ArticleButtons.Item.Star, if (a.isStarred) "Remove the star" else "Star", a.star)
                                    // Lede (owner, 22 Dec): no Mark as unread here (hold the star) and no Open in browser (hold the full-article button).
                                    extra(ArticleButtons.Item.FullText, if (a.isFull) "Back to the feed's text" else "Full article", a.fullText)
                                }
                                // Lede (owner, 21 Dec, note 9): with the Share button switched off, sharing lives here.
                                if (!me.ash.reader.brief.reading.ArticleButtons.on(me.ash.reader.brief.reading.ArticleButtons.Button.Share)) {
                                    if (!link.isNullOrBlank()) DropdownMenuItem(
                                        text = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_share_link)) },
                                        leadingIcon = { Icon(Icons.Outlined.IosShare, null) },
                                        onClick = { menu = false; sharedContent.share(context, title, link) },
                                    )
                                    if (onShareNewspaper != null) DropdownMenuItem(
                                        text = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_share_as_a_picture)) },
                                        leadingIcon = { Icon(Icons.Outlined.Image, null) },
                                        onClick = { menu = false; onShareNewspaper() },
                                    )
                                }
                                // Lede: open in the browser, first in ⋮.
                                if (onTogglePage != null) DropdownMenuItem(
                                    text = { Text(if (pageShown == true) "Show the reader" else "Show the page") },
                                    leadingIcon = { Icon(if (pageShown == true) Icons.AutoMirrored.Outlined.Article else Icons.Outlined.Web, null) },
                                    onClick = { menu = false; onTogglePage() },
                                )
                                // Lede (owner, 6 Dec): Translate left this menu for its own button in the bar.
                                if (onLearn != null) DropdownMenuItem(
                                    text = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_learn_a_language)) },
                                    leadingIcon = { Icon(Icons.Outlined.School, null) },
                                    onClick = { menu = false; onLearn() },
                                )
                                // Lede (owner, 19 Dec): the text size row left this menu; pinch the article instead (Settings → Gestures).
                                DropdownMenuItem(
                                    text = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_reading_settings)) },
                                    leadingIcon = { Icon(Icons.Outlined.TextFields, null) },
                                    onClick = { menu = false; onNavigateToStylePage() },
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                )
                } // Lede: LocalOverPicture
            }
            // Reading progress: exact, from how far the article is scrolled.
            val started by remember { derivedStateOf { progress() > 0.01f } }
            if (started) {
                BriefLinearProgress(
                    progress = progress,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(6.dp),
                )
            }
            // No divider line under the bar here: the progress bar already marks its edge.
        }
    }
    } // Lede: LocalHoldHint
}
