package me.ash.reader.ui.page.settings.tips

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.clickable
import android.view.SoundEffectConstants
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.NewReleases
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.border
import androidx.compose.material.icons.rounded.TipsAndUpdates
import androidx.compose.material.icons.rounded.TouchApp // Brief You
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.navigationBarsPadding // Brief You
import androidx.compose.foundation.layout.fillMaxHeight // Brief You
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import kotlinx.coroutines.launch
import me.ash.reader.R
import me.ash.reader.infrastructure.preference.OpenLinkPreference
import me.ash.reader.ui.component.base.FeedbackIconButton
import me.ash.reader.ui.component.base.RYScaffold
import me.ash.reader.ui.ext.DataStoreKey
import me.ash.reader.ui.ext.dataStore
import me.ash.reader.ui.ext.getCurrentVersion
import me.ash.reader.ui.ext.openURL
import me.ash.reader.ui.ext.put
import me.ash.reader.ui.ext.showToast
import me.ash.reader.ui.graphics.MorphPolygonShape
import me.ash.reader.ui.theme.palette.alwaysLight
import me.ash.reader.ui.theme.palette.onLight

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private val ShapeGacha by lazy {
    buildList {
        MaterialShapes.run {
            add(Cookie12Sided)
            add(Cookie4Sided)
            add(Cookie6Sided)
            add(Cookie7Sided)
            add(Cookie9Sided)
            add(Clover8Leaf)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TipsAndSupportPage(
    updateViewModel: UpdateViewModel = hiltViewModel(),
    onBack: () -> Unit,
    navigateToLicenseList: () -> Unit,
    navigateToAiModel: () -> Unit = {}, // Brief You
    navigateToHidden: () -> Unit = {}, // Lede
    navigateToPrivacy: () -> Unit = {}, // Lede (owner, 10 Dec): Privacy policy
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    var currentVersion by remember { mutableStateOf("") }
    var showSponsorDialog by remember { mutableStateOf(false) }
    var showTour by remember { mutableStateOf(false) } // Brief You
    var versionTaps by remember { mutableStateOf(0) } // Lede: seven taps unlock Hidden settings
    var versionToast by remember { mutableStateOf<android.widget.Toast?>(null) }
    me.ash.reader.brief.ui.style.BriefStyle.init(context)

    val morphProgress = remember { Animatable(0f) }

    val polygonShape = remember { ShapeGacha.random() }
    val circle = MaterialShapes.Circle
    val morph = Morph(polygonShape, circle)

    val shadowShape by remember {
        derivedStateOf {
            MorphPolygonShape(morph, morphProgress.value)
        }
    }

    val bgShape by remember {
        derivedStateOf {
            MorphPolygonShape(morph, morphProgress.value)
        }
    }

    val morphSpec = MaterialTheme.motionScheme.slowEffectsSpec<Float>()
    val colorScheme = MaterialTheme.colorScheme

    val colorGacha = remember {
        listOf(
            colorScheme.primaryFixed,
            colorScheme.secondaryFixed,
            colorScheme.tertiaryFixed
        )
    }

    val logoBGColor = remember { colorGacha.random() }


    LaunchedEffect(Unit) {
        currentVersion = context.getCurrentVersion().toString()
    }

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
            // Lede (owner, 12 Dec, ideas board): one header per design style (Expressive sparkle picture,
            // Classic icon card with the double rule, E-ink masthead), the four tiles, Report a bug and
            // Privacy, Storage as two bars, and the GPL footer. Seven taps on the version still unlock
            // Advanced settings, and the update check stays.
            var cacheBytes by remember { mutableStateOf(context.cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }) }
            var summaries by remember { mutableStateOf(me.ash.reader.brief.ai.SummaryCache.usage(context)) }
            var updateFound by remember { mutableStateOf<Boolean?>(null) }
            me.ash.reader.brief.ui.LedeAdvanced.init(context)
            val paper = me.ash.reader.brief.ui.style.BriefStyle.paper
            val classic = !paper && me.ash.reader.brief.ui.style.BriefStyle.design == me.ash.reader.brief.ui.style.DesignStyle.Classic
            val newVersion = me.ash.reader.infrastructure.preference.LocalNewVersionNumber.current
            val status = when {
                !me.ash.reader.ui.ext.isGitHub || currentVersion.isEmpty() -> null
                updateFound == true -> "update available"
                updateFound == false -> "up to date"
                newVersion > me.ash.reader.domain.model.general.Version(currentVersion) -> "update available"
                else -> "up to date"
            }
            val checkUpdate: () -> Unit = {
                me.ash.reader.brief.ui.LedeHaptics.tap()
                updateViewModel.checkUpdate(
                    { context.showToast(context.getString(R.string.checking_updates)); context.dataStore.put(DataStoreKey.skipVersionNumber, "") },
                    { updateFound = it; if (!it) context.showToast(context.getString(R.string.is_latest_version)) },
                )
            }
            // Brief You (Lede): seven taps on the version show Advanced settings, like Android's developer options.
            val versionTap: () -> Unit = tap@{
                versionToast?.cancel()
                if (me.ash.reader.brief.ui.LedeAdvanced.unlocked) {
                    versionToast = android.widget.Toast.makeText(context, "Advanced settings are already in Settings", android.widget.Toast.LENGTH_SHORT).also { it.show() }
                    return@tap
                }
                versionTaps++
                val left = 7 - versionTaps
                // Lede (9 Dec): a tick per counted tap, a reveal when Advanced opens
                if (left <= 0) me.ash.reader.brief.ui.LedeHaptics.reveal() else if (left <= 4) me.ash.reader.brief.ui.LedeHaptics.tick()
                versionToast = when {
                    left <= 0 -> { me.ash.reader.brief.ui.LedeAdvanced.set(context, true); versionTaps = 0
                        android.widget.Toast.makeText(context, "Advanced settings are now in Settings \u2192 Help", android.widget.Toast.LENGTH_SHORT) }
                    left <= 4 -> android.widget.Toast.makeText(context, "$left more ${if (left == 1) "tap" else "taps"} to show Advanced settings", android.widget.Toast.LENGTH_SHORT)
                    else -> null
                }?.also { it.show() }
            }
            val openSource: () -> Unit = { context.openURL(context.getString(R.string.github_link), OpenLinkPreference.AutoPreferCustomTabs) }
            val variant = when { paper -> AboutVariant.Ink; classic -> AboutVariant.Classic; else -> AboutVariant.Expressive }
            me.ash.reader.brief.ui.LedeFillColumn(Modifier.fillMaxSize().navigationBarsPadding(), gap = 14.dp) { // Brief You (Lede, owner, 7 Dec): relaxed, nothing cut off; scrolls a little if needed
                me.ash.reader.ui.component.base.DisplayText(text = androidx.compose.ui.res.stringResource(me.ash.reader.R.string.tips_and_support), desc = "")
                when (variant) {
                    AboutVariant.Expressive -> Box(Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
                        androidx.compose.material3.Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(me.ash.reader.brief.ui.Corner.Tile),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) {
                            Column(Modifier.padding(horizontal = 16.dp, vertical = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                // The full sparkle picture with a soft blue glow; a tap checks for updates.
                                Box(
                                    Modifier.size(150.dp).drawBehind {
                                        drawCircle(
                                            brush = androidx.compose.ui.graphics.Brush.radialGradient(
                                                listOf(Color(0x662D7FF9), Color(0x002D7FF9)),
                                                center = center, radius = size.minDimension / 2f,
                                            ),
                                        )
                                    },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Box(
                                        modifier = Modifier.size(108.dp).clip(bgShape).pointerInput(Unit) {
                                            detectTapGestures(
                                                onPress = {
                                                    scope.launch { morphProgress.animateTo(1f, morphSpec) }
                                                    tryAwaitRelease()
                                                    scope.launch { morphProgress.animateTo(0f, morphSpec) }
                                                    view.playSoundEffect(SoundEffectConstants.CLICK)
                                                },
                                                onTap = { checkUpdate() },
                                            )
                                        },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Image(
                                            modifier = Modifier.matchParentSize(),
                                            painter = painterResource(R.drawable.lede_hero_art),
                                            contentDescription = "Lede: check for updates",
                                            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                        )
                                    }
                                }
                                Text(text = "Lede", style = MaterialTheme.typography.headlineSmall)
                                Spacer(Modifier.height(8.dp))
                                AboutChip(variant, "Version $currentVersion" + (status?.let { " \u00b7 $it" } ?: ""), null, onClick = versionTap)
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    AboutChip(variant, "Source", painterResource(R.drawable.ic_github), onClick = openSource)
                                    AboutChip(variant, "Licences", androidx.compose.ui.graphics.vector.rememberVectorPainter(Icons.Rounded.Balance), onClick = navigateToLicenseList)
                                }
                            }
                        }
                    }
                    AboutVariant.Classic -> Column(Modifier.padding(horizontal = 24.dp).fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            // The icon card: the flat launcher icon, not the sparkle picture.
                            androidx.compose.material3.Surface(
                                shape = RoundedCornerShape(me.ash.reader.brief.ui.Corner.Card),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                onClick = checkUpdate,
                            ) {
                                Image(painterResource(R.drawable.ic_launcher_pure), contentDescription = "Lede: check for updates", modifier = Modifier.padding(6.dp).size(76.dp))
                            }
                            Spacer(Modifier.width(18.dp))
                            Column {
                                Text("Lede", style = MaterialTheme.typography.displaySmall.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Serif))
                                // Lede's ink and orange as a double rule.
                                Box(Modifier.width(132.dp).height(2.dp).background(MaterialTheme.colorScheme.onSurface))
                                Spacer(Modifier.height(3.dp))
                                Box(Modifier.width(132.dp).height(2.dp).background(me.ash.reader.brief.brand.LedeOrange))
                                Text(
                                    "Version $currentVersion" + (status?.let { " \u00b7 $it" } ?: ""),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 8.dp).clip(RoundedCornerShape(4.dp)).clickable(onClick = versionTap).padding(vertical = 2.dp),
                                )
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (me.ash.reader.ui.ext.isGitHub) AboutChip(variant, "Check", null, onClick = checkUpdate)
                            AboutChip(variant, "Source", painterResource(R.drawable.ic_github), onClick = openSource)
                            AboutChip(variant, "Licences", androidx.compose.ui.graphics.vector.rememberVectorPainter(Icons.Rounded.Balance), onClick = navigateToLicenseList)
                        }
                    }
                    AboutVariant.Ink -> Column(Modifier.padding(horizontal = 24.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        val ink = MaterialTheme.colorScheme.onSurface
                        // The masthead: thin rule, the monochrome icon beside Lede's wordmark (all ink, no swish), double rule.
                        Box(Modifier.fillMaxWidth().height(1.dp).background(ink))
                        Row(Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                painterResource(R.drawable.ic_launcher_monochrome),
                                contentDescription = "Lede: check for updates",
                                colorFilter = ColorFilter.tint(ink),
                                modifier = Modifier.size(52.dp).clickable(onClick = checkUpdate),
                            )
                            Spacer(Modifier.width(10.dp))
                            me.ash.reader.brief.brand.LedeWordmark(height = 40.dp, swish = false, showTag = false)
                        }
                        Box(Modifier.fillMaxWidth().height(2.dp).background(ink))
                        Spacer(Modifier.height(2.dp))
                        Box(Modifier.fillMaxWidth().height(1.dp).background(ink))
                        val today = remember { java.text.SimpleDateFormat("EEE d MMM yyyy", java.util.Locale.UK).format(java.util.Date()).uppercase(java.util.Locale.UK) }
                        Text(
                            "$today \u00b7 VERSION $currentVersion \u00b7 FREE \u00b7 GPL-3.0",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = androidx.compose.ui.unit.TextUnit(1.2f, androidx.compose.ui.unit.TextUnitType.Sp)),
                            color = ink,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 8.dp).clickable(onClick = versionTap).padding(vertical = 2.dp),
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (me.ash.reader.ui.ext.isGitHub) AboutChip(variant, "Check" + if (status == "update available") " \u00b7 update" else "", null, onClick = checkUpdate)
                            AboutChip(variant, "Source", painterResource(R.drawable.ic_github), onClick = openSource)
                            AboutChip(variant, "Licences", androidx.compose.ui.graphics.vector.rememberVectorPainter(Icons.Rounded.Balance), onClick = navigateToLicenseList)
                        }
                    }
                }
                Column(Modifier.fillMaxWidth()) {
                    me.ash.reader.ui.component.base.Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "About")
                    // Lede (owner, 9 Dec): one matching set of four tiles (same size, icon, title and line).
                    AboutTiles(
                        variant,
                        listOf(
                            AboutTileItem(Icons.Outlined.AutoAwesome, "What Lede can do", "Its features, one card each") { me.ash.reader.brief.tour.LedeTour.showFeatures() },
                            AboutTileItem(Icons.Outlined.StarOutline, "What's new", "In this version") { me.ash.reader.brief.tour.LedeTour.showWhatsNew() },
                            AboutTileItem(Icons.Outlined.Explore, "Take the tour", "Topics, a look, holds") { showTour = true },
                            AboutTileItem(Icons.Outlined.Lightbulb, "Hints again", "Show the tips once more") {
                                me.ash.reader.brief.tour.BriefHints.reset(context)
                                context.showToast(context.getString(R.string.hint_reset_done))
                            },
                        ),
                    )
                    Spacer(Modifier.height(6.dp))
                    me.ash.reader.brief.ui.SettingGroup {
                        me.ash.reader.ui.page.settings.SettingItem(
                            title = "Report a bug",
                            desc = "Opens GitHub's issue page; add what happened and your phone",
                            icon = Icons.Outlined.BugReport,
                            onClick = { context.openURL(context.getString(R.string.issue_tracer_url), OpenLinkPreference.AutoPreferCustomTabs) },
                        ) {}
                        me.ash.reader.ui.page.settings.SettingItem(
                            title = "Privacy policy",
                            desc = "No account, no ads, no analytics; what Lede connects to and why",
                            icon = Icons.Outlined.Shield,
                            onClick = navigateToPrivacy,
                        ) {}
                    }
                }
                if (me.ash.reader.ui.ext.isGitHub) Column(Modifier.fillMaxWidth()) {
                    me.ash.reader.ui.component.base.Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "Updates")
                    me.ash.reader.brief.ui.SettingGroup { me.ash.reader.brief.update.UpdateCheckSetting() }
                }
                Column(Modifier.fillMaxWidth()) {
                    me.ash.reader.ui.component.base.Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "Storage")
                    val total = (cacheBytes + summaries.second).coerceAtLeast(1L)
                    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(if (variant == AboutVariant.Expressive) 8.dp else 0.dp)) {
                        StorageBar(
                            variant,
                            title = "Cache",
                            value = android.text.format.Formatter.formatShortFileSize(context, cacheBytes),
                            line = "Pictures and pages; feeds and saved articles stay",
                            share = cacheBytes.toFloat() / total,
                        ) {
                            context.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
                            cacheBytes = context.cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
                            context.showToast("Cache cleared")
                        }
                        StorageBar(
                            variant,
                            title = "Summaries",
                            value = "${summaries.first} \u00b7 " + android.text.format.Formatter.formatShortFileSize(context, summaries.second),
                            line = "AI summaries kept so they open at once",
                            share = summaries.second.toFloat() / total,
                        ) {
                            me.ash.reader.brief.ai.SummaryCache.clear(context)
                            summaries = me.ash.reader.brief.ai.SummaryCache.usage(context)
                            context.showToast("Saved summaries cleared")
                        }
                    }
                }
                Column(Modifier.fillMaxWidth()) {
                    Text(
                        "Built on Read You and Brief You \u00b7 free under the GPL-3.0",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Serif,
                            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                    )
                    me.ash.reader.brief.perf.PerfLogButton(); Spacer(Modifier.height(16.dp)) // Brief You: Nightly only
                }
            }
        }
    )

    UpdateDialog()
    if (showSponsorDialog) {
        SponsorDialog { showSponsorDialog = false }
    }
    if (showTour) { // Brief You
        me.ash.reader.brief.tour.BriefTourDialog(onDismiss = { showTour = false }, onSetUpAi = navigateToAiModel)
    }
}

/** Lede (12 Dec): the About page's look follows the design style: Expressive cards, Classic hairlines, E-ink outlines in ink. */
private enum class AboutVariant { Expressive, Classic, Ink }

private class AboutTileItem(val icon: ImageVector, val title: String, val line: String, val onClick: () -> Unit)

/** Lede (12 Dec): a small chip under the About header (version, Source, Licences, Check). */
@Composable
private fun AboutChip(variant: AboutVariant, text: String, icon: androidx.compose.ui.graphics.painter.Painter?, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val shape = when (variant) {
        AboutVariant.Ink -> RoundedCornerShape(0.dp)
        AboutVariant.Classic -> RoundedCornerShape(me.ash.reader.brief.ui.Corner.Card)
        AboutVariant.Expressive -> CircleShape
    }
    androidx.compose.material3.Surface(
        onClick = onClick,
        shape = shape,
        color = if (variant == AboutVariant.Expressive) scheme.secondaryContainer else Color.Transparent,
        contentColor = if (variant == AboutVariant.Expressive) scheme.onSecondaryContainer else scheme.onSurface,
        border = when (variant) {
            AboutVariant.Ink -> androidx.compose.foundation.BorderStroke(1.dp, scheme.onSurface)
            AboutVariant.Classic -> androidx.compose.foundation.BorderStroke(1.dp, scheme.outline)
            AboutVariant.Expressive -> null
        },
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
    }
}

/**
 * Lede (owner, 9 Dec; 12 Dec per style): the four About tiles, two by two. Expressive: filled tiles with
 * an icon tile. Classic: no cards, a hairline grid, plain orange outline icons and serif titles. E-ink:
 * outlined in ink with square corners.
 */
@Composable
private fun AboutTiles(variant: AboutVariant, items: List<AboutTileItem>) {
    val scheme = MaterialTheme.colorScheme
    if (variant == AboutVariant.Classic) {
        Column(Modifier.padding(horizontal = 16.dp)) {
            androidx.compose.material3.HorizontalDivider(color = scheme.outlineVariant)
            items.chunked(2).forEach { row ->
                Row(Modifier.height(androidx.compose.foundation.layout.IntrinsicSize.Min)) {
                    row.forEachIndexed { i, item ->
                        if (i > 0) androidx.compose.material3.VerticalDivider(color = scheme.outlineVariant)
                        Column(
                            Modifier.weight(1f).clickable { me.ash.reader.brief.ui.LedeHaptics.tap(); item.onClick() }.padding(horizontal = 12.dp, vertical = 14.dp),
                        ) {
                            Icon(item.icon, contentDescription = null, tint = me.ash.reader.brief.brand.LedeOrange, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.height(10.dp))
                            Text(item.title, style = MaterialTheme.typography.titleMedium.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Serif), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                            Text(item.line, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        }
                    }
                }
                androidx.compose.material3.HorizontalDivider(color = scheme.outlineVariant)
            }
        }
        return
    }
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { item -> AboutTile(variant, item, Modifier.weight(1f)) }
            }
        }
    }
}

/** Lede (owner, 9 Dec): one About tile; all four share its size, icon and type. */
@Composable
private fun AboutTile(variant: AboutVariant, item: AboutTileItem, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val ink = variant == AboutVariant.Ink
    val (fill, border) = me.ash.reader.brief.ui.lookCardFill()
    androidx.compose.material3.Surface(
        onClick = { me.ash.reader.brief.ui.LedeHaptics.tap(); item.onClick() },
        color = if (ink) Color.Transparent else fill,
        border = if (ink) androidx.compose.foundation.BorderStroke(1.dp, scheme.onSurface) else border,
        shape = RoundedCornerShape(if (ink) 0.dp else me.ash.reader.brief.ui.Corner.Tile),
        modifier = modifier.height(112.dp),
    ) {
        Column(Modifier.padding(14.dp)) {
            if (ink) {
                Icon(item.icon, contentDescription = null, tint = scheme.onSurface, modifier = Modifier.size(24.dp))
            } else {
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(scheme.secondaryContainer), contentAlignment = Alignment.Center) {
                    Icon(item.icon, contentDescription = null, tint = scheme.onSecondaryContainer, modifier = Modifier.size(22.dp))
                }
            }
            Spacer(Modifier.weight(1f))
            Text(
                item.title,
                style = if (ink) MaterialTheme.typography.titleSmall.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Serif) else MaterialTheme.typography.titleSmall,
                maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )
            Text(item.line, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        }
    }
}

/**
 * Lede (12 Dec): a Storage bar: what is kept, how much, its share of what Lede keeps, and Clear (the same
 * clearing as before). Expressive in a card; Classic and E-ink as plain rows between hairlines.
 */
@Composable
private fun StorageBar(variant: AboutVariant, title: String, value: String, line: String, share: Float, onClear: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val (fill, border) = me.ash.reader.brief.ui.lookCardFill()
    val body: @Composable () -> Unit = {
        Row(Modifier.padding(start = 14.dp, end = 8.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f, fill = false))
                    Spacer(Modifier.width(8.dp))
                    Text(value, style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                }
                val track = when (variant) { AboutVariant.Ink -> RoundedCornerShape(0.dp); else -> CircleShape }
                Box(
                    Modifier.padding(vertical = 6.dp).fillMaxWidth().height(6.dp).clip(track)
                        .then(if (variant == AboutVariant.Ink) Modifier.border(1.dp, scheme.onSurface, track) else Modifier.background(scheme.surfaceContainerHighest)),
                ) {
                    Box(
                        Modifier.fillMaxHeight().fillMaxWidth(share.coerceIn(0.02f, 1f)).background(
                            when (variant) {
                                AboutVariant.Ink -> scheme.onSurface
                                AboutVariant.Classic -> me.ash.reader.brief.brand.LedeOrange
                                AboutVariant.Expressive -> scheme.primary
                            },
                        ),
                    )
                }
                Text(line, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(8.dp))
            androidx.compose.material3.TextButton(onClick = onClear, shape = me.ash.reader.brief.ui.ledeButtonShape()) { Text("Clear") }
        }
    }
    if (variant == AboutVariant.Expressive) {
        androidx.compose.material3.Surface(color = fill, border = border, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) { body() }
    } else {
        Column(Modifier.fillMaxWidth()) {
            body()
            androidx.compose.material3.HorizontalDivider(color = if (variant == AboutVariant.Ink) scheme.onSurface else scheme.outlineVariant)
        }
    }
}

@Immutable
sealed class RoundIconButtonType(
    val iconResource: Int? = null,
    val iconVector: ImageVector? = null,
    val descResource: Int? = null,
    val descString: String? = null,
    open val size: Dp = 24.dp,
    open val offset: Modifier = Modifier.offset(),
    open val backgroundColor: Color = Color.Unspecified,
    open val onClick: () -> Unit = {},
) {

    @Immutable
    data class Sponsor(
        val desc: Int = R.string.sponsor,
        override val backgroundColor: Color,
        override val onClick: () -> Unit = {},
    ) : RoundIconButtonType(
        iconVector = Icons.Rounded.VolunteerActivism,
        descResource = desc,
        backgroundColor = backgroundColor,
        onClick = onClick,
    )

    @Immutable
    data class GitHub(
        val desc: String = "GitHub",
        override val backgroundColor: Color,
        override val onClick: () -> Unit = {},
    ) : RoundIconButtonType(
        iconResource = R.drawable.ic_github,
        descString = desc,
        backgroundColor = backgroundColor,
        onClick = onClick,
    )

    @Immutable
    data class Telegram(
        val desc: String = "Telegram",
        override val offset: Modifier = Modifier.offset(x = (-1).dp),
        override val backgroundColor: Color,
        override val onClick: () -> Unit = {},
    ) : RoundIconButtonType(
        iconResource = R.drawable.ic_telegram,
        descString = desc,
        backgroundColor = backgroundColor,
        onClick = onClick,
    )

    @Immutable
    data class Help(
        val desc: Int = R.string.help,
        override val offset: Modifier = Modifier.offset(x = (3).dp),
        override val backgroundColor: Color,
        override val onClick: () -> Unit = {},
    ) : RoundIconButtonType(
        iconVector = Icons.Rounded.TipsAndUpdates,
        descResource = desc,
        backgroundColor = backgroundColor,
        onClick = onClick,
    )

    // Brief You: the tour again
    @Immutable
    data class Tour(
        val desc: Int = R.string.tour_settings,
        override val backgroundColor: Color,
        override val onClick: () -> Unit = {},
    ) : RoundIconButtonType(
        iconVector = Icons.Rounded.TouchApp,
        descResource = desc,
        backgroundColor = backgroundColor,
        onClick = onClick,
    )
}

@Composable
private fun RoundIconButton(type: RoundIconButtonType) {
    IconButton(
        modifier = Modifier
            .size(70.dp)
            .background(
                color = type.backgroundColor,
                shape = CircleShape,
            ),
        onClick = { type.onClick() }
    ) {
        when (type) {
            is RoundIconButtonType.Sponsor, is RoundIconButtonType.Help, is RoundIconButtonType.Tour -> { // Brief You: Tour
                Icon(
                    modifier = type.offset.size(type.size),
                    imageVector = type.iconVector!!,
                    contentDescription = stringResource(type.descResource!!),
                    tint = MaterialTheme.colorScheme.onSurface alwaysLight true,
                )
            }

            is RoundIconButtonType.GitHub, is RoundIconButtonType.Telegram -> {
                Icon(
                    modifier = type.offset.size(type.size),
                    painter = painterResource(type.iconResource!!),
                    contentDescription = type.descString,
                    tint = MaterialTheme.colorScheme.onSurface alwaysLight true,
                )
            }
        }
    }
}
