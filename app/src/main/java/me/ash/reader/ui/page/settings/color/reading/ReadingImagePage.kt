package me.ash.reader.ui.page.settings.color.reading

import kotlin.math.roundToInt // Brief You: the number sheet
import androidx.compose.foundation.background // Brief You
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import me.ash.reader.R
import me.ash.reader.infrastructure.preference.LocalReadingImageHorizontalPadding
import me.ash.reader.infrastructure.preference.LocalReadingImageMaximize
import me.ash.reader.infrastructure.preference.LocalReadingImageRoundedCorners
import me.ash.reader.infrastructure.preference.LocalReadingRenderer
import me.ash.reader.infrastructure.preference.LocalReadingTheme
import me.ash.reader.infrastructure.preference.ReadingImageHorizontalPaddingPreference
import me.ash.reader.infrastructure.preference.ReadingImageRoundedCornersPreference
import me.ash.reader.infrastructure.preference.ReadingRendererPreference
import me.ash.reader.infrastructure.preference.ReadingThemePreference
import me.ash.reader.infrastructure.preference.not
import me.ash.reader.ui.component.base.DisplayText
import me.ash.reader.ui.component.base.FeedbackIconButton
import me.ash.reader.ui.component.base.RYScaffold
import me.ash.reader.ui.component.base.RYSwitch
import me.ash.reader.ui.component.base.Subtitle
import me.ash.reader.ui.component.base.TextFieldDialog
import me.ash.reader.ui.page.settings.SettingItem
import me.ash.reader.ui.theme.palette.onLight
import androidx.compose.material.icons.outlined.RoundedCorner
import androidx.compose.material.icons.outlined.SpaceBar

@Composable
fun ReadingImagePage(
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val readingTheme = LocalReadingTheme.current
    val roundedCorners = LocalReadingImageRoundedCorners.current
    val horizontalPadding = LocalReadingImageHorizontalPadding.current
    val maximize = LocalReadingImageMaximize.current
    val renderer = LocalReadingRenderer.current

    var roundedCornersDialogVisible by remember { mutableStateOf(false) }
    var horizontalPaddingDialogVisible by remember { mutableStateOf(false) }

    var roundedCornersValue: Int? by remember { mutableStateOf(roundedCorners) }
    var horizontalPaddingValue: Int? by remember { mutableStateOf(horizontalPadding) }

    RYScaffold(
        containerColor = MaterialTheme.colorScheme.surface onLight MaterialTheme.colorScheme.inverseOnSurface,
        navigationIcon = {
            FeedbackIconButton(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.back),
                tint = MaterialTheme.colorScheme.onSurface,
                onClick = onBack
            )
        },
        content = {
            me.ash.reader.brief.ui.LedeSettingsPage(gap = 6.dp) { // Brief You (Lede, 6 Dec evening): fills the page // Brief You: scrolls to a setting picked in the settings search
                item {
                    DisplayText(text = "Pictures & videos", desc = "") // Lede (owner, 13 Dec): one page for both
                }

                // Lede: a live sample of an image in an article, pinned at the top (owner, 7 Dec)
                stickyHeader {
                    androidx.compose.foundation.layout.Column(Modifier.background(MaterialTheme.colorScheme.surface onLight MaterialTheme.colorScheme.inverseOnSurface)) {
                        me.ash.reader.brief.ui.style.MediaPreview(roundedCorners, horizontalPadding, maximize.value, video = false)
                        Spacer(modifier = Modifier.height(16.dp)) // Brief You
                    }
                }

                // Images
                item {
                    Subtitle(
                        modifier = Modifier.padding(horizontal = 24.dp),
                        text = "Pictures"
                    )
                    // Lede: sliders with their numbers, changing the sample above as they move
                    androidx.compose.foundation.layout.Column(Modifier.padding(horizontal = 16.dp)) {
                        me.ash.reader.brief.ui.style.LookSlider(
                            icon = androidx.compose.material.icons.Icons.Outlined.RoundedCorner,
                            label = stringResource(R.string.rounded_corners),
                            value = roundedCorners.toFloat(), range = 0f..48f, steps = 11,
                            onChange = {
                                ReadingImageRoundedCornersPreference.put(context, scope, it.roundToInt())
                                ReadingThemePreference.Custom.put(context, scope)
                            },
                        )
                        Spacer(Modifier.height(2.dp))
                        me.ash.reader.brief.ui.style.LookSlider(
                            icon = androidx.compose.material.icons.Icons.Outlined.SpaceBar,
                            label = stringResource(R.string.horizontal_padding),
                            value = horizontalPadding.toFloat(), range = 0f..64f, steps = 15,
                            onChange = {
                                ReadingImageHorizontalPaddingPreference.put(context, scope, it.roundToInt())
                                ReadingThemePreference.Custom.put(context, scope)
                            },
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    me.ash.reader.brief.ui.SettingGroup { // Brief You: the section as one joined card
                    SettingItem(
                        title = stringResource(R.string.maximize) + " pictures", // Brief You: works in the web view too
                        onClick = {
                            (!maximize).put(context, scope)
                            ReadingThemePreference.Custom.put(context, scope)
                        },
                    ) {
                        RYSwitch(activated = maximize.value) {
                            (!maximize).put(context, scope)
                            ReadingThemePreference.Custom.put(context, scope)
                        }
                    }
                    // Lede (owner, 21 Dec): Classic only. Off: the article's top picture starts below the bar.
                    if (me.ash.reader.brief.reading.editionLook() && !me.ash.reader.brief.ui.style.BriefStyle.paper) {
                        me.ash.reader.brief.reading.ReaderHero.init(context)
                        val behind = me.ash.reader.brief.reading.ReaderHero.behindBar
                        SettingItem(
                            title = "Picture behind the top bar",
                            desc = if (behind) "The article's top picture starts at the very top, with the buttons over it" else "The article's top picture starts below the top bar",
                            onClick = { me.ash.reader.brief.reading.ReaderHero.setBehindBar(context, !behind) },
                        ) {
                            RYSwitch(activated = behind) { me.ash.reader.brief.reading.ReaderHero.setBehindBar(context, !behind) }
                        }
                        // Lede (owner, 21 Dec): the top picture inside the margins, rounded, instead of edge to edge.
                        val edge = me.ash.reader.brief.reading.ReaderHero.edgeToEdge
                        SettingItem(
                            title = "Top picture edge to edge",
                            desc = if (edge) "The article's top picture runs the full width of the screen" else "The article's top picture sits inside the page's margins, with rounded corners",
                            onClick = { me.ash.reader.brief.reading.ReaderHero.setEdgeToEdge(context, !edge) },
                        ) {
                            RYSwitch(activated = edge) { me.ash.reader.brief.reading.ReaderHero.setEdgeToEdge(context, !edge) }
                        }
                    }
                    } // Brief You
                }

                // Lede (owner, 13 Dec): the Videos settings on the same page
                item {
                    Spacer(Modifier.height(16.dp))
                    // Lede (13 Dec): a video sample here (not pinned at the top, where two samples left no room
                    // for the controls), shown only when videos look different from pictures
                    val vCorners = me.ash.reader.infrastructure.preference.LocalReadingVideoRoundedCorners.current
                    val vPadding = me.ash.reader.infrastructure.preference.LocalReadingVideoHorizontalPadding.current
                    val vMax = me.ash.reader.infrastructure.preference.LocalReadingVideoMaximize.current
                    val same = me.ash.reader.infrastructure.preference.SAME_AS_IMAGES
                    if (vCorners != same || vPadding != same || vMax != maximize.value) {
                        me.ash.reader.brief.ui.style.MediaPreview(
                            if (vCorners == same) roundedCorners else vCorners,
                            if (vPadding == same) horizontalPadding else vPadding,
                            vMax, video = true,
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                    ReadingVideoRows(showTitle = true)
                }

                item {
                    Spacer(modifier = Modifier.height(24.dp))
                    Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
                }
            }
        }
    )

    // Brief You: number settings are a slider sheet (NumberSheet)
    if (roundedCornersDialogVisible) me.ash.reader.brief.ui.NumberSheet(
        title = stringResource(R.string.rounded_corners),
        value = roundedCorners.toFloat(),
        range = 0f..48f,
        step = 4f,
        default = ReadingImageRoundedCornersPreference.default.toFloat(),
        suffix = "dp",
        onSave = {
            ReadingImageRoundedCornersPreference.put(context, scope, it.roundToInt())
            ReadingThemePreference.Custom.put(context, scope)
        },
        onDismiss = { roundedCornersDialogVisible = false },
    )

    if (horizontalPaddingDialogVisible) me.ash.reader.brief.ui.NumberSheet( // Brief You
        title = stringResource(R.string.horizontal_padding),
        value = horizontalPadding.toFloat(),
        range = 0f..64f,
        step = 4f,
        default = ReadingImageHorizontalPaddingPreference.default.toFloat(),
        suffix = "dp",
        onSave = {
            ReadingImageHorizontalPaddingPreference.put(context, scope, it.roundToInt())
            ReadingThemePreference.Custom.put(context, scope)
        },
        onDismiss = { horizontalPaddingDialogVisible = false },
    )
}
