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
            // Brief You (Lede, owner, 6 Dec evening): one page, no scrolling, nothing left blank: the header card
            // with Source code and Licences in its corners, About as three tiles and a thin Report a bug row,
            // Updates, and Storage as two tiles that take the spare height.
            var cacheBytes by remember { mutableStateOf(context.cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }) }
            var summaries by remember { mutableStateOf(me.ash.reader.brief.ai.SummaryCache.usage(context)) }
            me.ash.reader.brief.ui.LedeAdvanced.init(context)
            val growAt = if (me.ash.reader.ui.ext.isGitHub) 4 else 3
            me.ash.reader.brief.ui.LedeFillColumn(Modifier.fillMaxSize().navigationBarsPadding(), gap = 10.dp, grow = growAt, growMin = 120.dp) {
                me.ash.reader.ui.component.base.DisplayText(text = "Help & about", desc = "")
                Box(Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
                    androidx.compose.material3.Surface(
                        modifier = Modifier.fillMaxWidth().pointerInput(Unit) {
                            detectTapGestures(
                                onPress = {
                                    me.ash.reader.brief.ui.LedeHaptics.tap() // Brief You (Lede): its own haptics
                                    scope.launch { morphProgress.animateTo(1f, morphSpec) }
                                    tryAwaitRelease()
                                    scope.launch { morphProgress.animateTo(0f, morphSpec) }
                                    view.playSoundEffect(SoundEffectConstants.CLICK)
                                },
                            )
                        },
                        shape = RoundedCornerShape(me.ash.reader.brief.ui.Corner.Tile),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(modifier = Modifier.size(72.dp).clip(bgShape), contentAlignment = Alignment.Center) {
                                Image(
                                    modifier = Modifier.matchParentSize(),
                                    painter = painterResource(R.drawable.ic_launcher_background_art),
                                    contentDescription = null,
                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                )
                                Image(
                                    // An adaptive icon's foreground is 108 units with the art in the middle 72.
                                    modifier = Modifier.requiredSize(108.dp),
                                    painter = painterResource(R.drawable.ic_launcher_foreground),
                                    contentDescription = "Lede",
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(text = "Lede", style = MaterialTheme.typography.headlineSmall)
                            // Brief You (Lede): seven taps on the version show Advanced settings, like Android's developer options.
                            Text(
                                text = "Version $currentVersion",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable {
                                    versionToast?.cancel()
                                    if (me.ash.reader.brief.ui.LedeAdvanced.unlocked) {
                                        versionToast = android.widget.Toast.makeText(context, "Advanced settings are already in Settings", android.widget.Toast.LENGTH_SHORT).also { it.show() }
                                        return@clickable
                                    }
                                    versionTaps++
                                    val left = 7 - versionTaps
                                    versionToast = when {
                                        left <= 0 -> { me.ash.reader.brief.ui.LedeAdvanced.set(context, true); versionTaps = 0
                                            android.widget.Toast.makeText(context, "Advanced settings are now in Settings → Help", android.widget.Toast.LENGTH_SHORT) }
                                        left <= 4 -> android.widget.Toast.makeText(context, "$left more ${if (left == 1) "tap" else "taps"} to show Advanced settings", android.widget.Toast.LENGTH_SHORT)
                                        else -> null
                                    }?.also { it.show() }
                                }.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                            Text(
                                text = "Your own RSS reader: feeds kept on this phone, with on-device AI. Based on Read You and Brief You (GPL-3.0).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                            androidx.compose.material3.FilledTonalButton(onClick = {
                                updateViewModel.checkUpdate(
                                    { context.showToast(context.getString(R.string.checking_updates)); context.dataStore.put(DataStoreKey.skipVersionNumber, "") },
                                    { if (!it) context.showToast(context.getString(R.string.is_latest_version)) },
                                )
                            }, modifier = Modifier.padding(top = 8.dp)) { Text("Check for updates") }
                        }
                    }
                    // Source code and Licences as small round buttons in the card's top corners.
                    androidx.compose.material3.FilledTonalIconButton(
                        onClick = { context.openURL(context.getString(R.string.github_link), OpenLinkPreference.AutoPreferCustomTabs) },
                        modifier = Modifier.align(Alignment.TopStart).padding(8.dp).size(40.dp),
                    ) { Icon(painterResource(R.drawable.ic_github), contentDescription = "Source code", modifier = Modifier.size(20.dp)) }
                    androidx.compose.material3.FilledTonalIconButton(
                        onClick = navigateToLicenseList,
                        modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).size(40.dp),
                    ) { Icon(Icons.Rounded.Balance, contentDescription = stringResource(R.string.open_source_licenses), modifier = Modifier.size(20.dp)) }
                }
                Column(Modifier.fillMaxWidth()) {
                    me.ash.reader.ui.component.base.Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "About")
                    me.ash.reader.brief.ui.LedeTileGrid(
                        columns = 3,
                        tiles = listOf(
                            me.ash.reader.brief.ui.LedeTile(Icons.Outlined.NewReleases, "What's new", "What changed in this version, with pictures") { me.ash.reader.brief.tour.LedeTour.showWhatsNew() },
                            me.ash.reader.brief.ui.LedeTile(Icons.Rounded.TouchApp, "Take the tour", "Lede's main features in a few short steps") { showTour = true },
                            me.ash.reader.brief.ui.LedeTile(Icons.Rounded.TipsAndUpdates, "Hints again", "Bring back the first-time tips on each page") {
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
                    }
                }
                if (me.ash.reader.ui.ext.isGitHub) Column(Modifier.fillMaxWidth()) {
                    me.ash.reader.ui.component.base.Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "Updates")
                    me.ash.reader.brief.ui.SettingGroup { me.ash.reader.brief.update.UpdateCheckSetting() }
                }
                Column(Modifier.fillMaxWidth()) {
                    me.ash.reader.ui.component.base.Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "Storage")
                    Row(Modifier.weight(1f).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StorageTile(
                            icon = Icons.Outlined.CleaningServices,
                            title = "Cache · " + android.text.format.Formatter.formatShortFileSize(context, cacheBytes),
                            desc = "Pictures and pages kept so lists and articles open quickly. Clearing it keeps your feeds, saved and starred articles; pictures load again when needed.",
                            modifier = Modifier.weight(1f),
                        ) {
                            context.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
                            cacheBytes = context.cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
                            context.showToast("Cache cleared")
                        }
                        StorageTile(
                            icon = Icons.Outlined.AutoAwesome,
                            title = "Summaries · ${summaries.first}",
                            desc = "AI summaries kept so they open at once (" + android.text.format.Formatter.formatShortFileSize(context, summaries.second) + "). Cleared ones are written again when you ask.",
                            modifier = Modifier.weight(1f),
                        ) {
                            me.ash.reader.brief.ai.SummaryCache.clear(context)
                            summaries = me.ash.reader.brief.ai.SummaryCache.usage(context)
                            context.showToast("Saved summaries cleared")
                        }
                    }
                }
                Column(Modifier.fillMaxWidth()) { me.ash.reader.brief.perf.PerfLogButton() } // Brief You: Nightly only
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

/** Brief You (Lede, 6 Dec evening): a Storage tile: what is kept and what clearing does, with its Clear button. */
@Composable
private fun StorageTile(icon: ImageVector, title: String, desc: String, modifier: Modifier = Modifier, onClear: () -> Unit) {
    val (fill, border) = me.ash.reader.brief.ui.lookCardFill()
    androidx.compose.material3.Surface(color = fill, border = border, shape = RoundedCornerShape(16.dp), modifier = modifier.fillMaxHeight()) {
        Column(Modifier.padding(12.dp)) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(6.dp))
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f, fill = false).padding(top = 2.dp))
            Spacer(Modifier.weight(1f))
            androidx.compose.material3.FilledTonalButton(onClick = onClear, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp)) { Text("Clear") }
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
