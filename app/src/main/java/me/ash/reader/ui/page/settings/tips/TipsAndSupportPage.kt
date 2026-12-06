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
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceAround,
            ) {
                item { me.ash.reader.ui.component.base.DisplayText(text = "Help & about", desc = "") } // Lede (owner, 6 Dec): was Tips & support
                item {
                    Column(
                        modifier = Modifier.pointerInput(Unit) {
                            detectTapGestures(
                                onPress = {
                                    me.ash.reader.brief.ui.LedeHaptics.tap() // Brief You (Lede): its own haptics
                                    scope.launch { morphProgress.animateTo(1f, morphSpec) }
                                    tryAwaitRelease()
                                    scope.launch { morphProgress.animateTo(0f, morphSpec) }
                                    me.ash.reader.brief.ui.LedeHaptics.tap() // Brief You (Lede): its own haptics
                                    view.playSoundEffect(SoundEffectConstants.CLICK)
                                },
                                onTap = {
                                    updateViewModel.checkUpdate(
                                        {
                                            context.showToast(context.getString(R.string.checking_updates))
                                            context.dataStore.put(
                                                DataStoreKey.skipVersionNumber,
                                                ""
                                            )
                                        },
                                        {
                                            if (!it) {
                                                context.showToast(
                                                    context.getString(R.string.is_latest_version)
                                                )
                                            }
                                        }
                                    )
                                }
                            )
                        },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        // Lede: a header card (app icon, name, version, what it is), like Smart RSS's.
                        androidx.compose.material3.Surface(
                            modifier = Modifier.padding(horizontal = 24.dp).fillMaxWidth(),
                            shape = RoundedCornerShape(me.ash.reader.brief.ui.Corner.Tile),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) {
                            Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                // Lede: the real app icon (its two layers), not Read You's tinted glyph, which drew as a black square.
                                Box(
                                    modifier = Modifier.size(96.dp).clip(bgShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Image(
                                        modifier = Modifier.matchParentSize(),
                                        painter = painterResource(R.drawable.ic_launcher_background_art),
                                        contentDescription = null,
                                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                    )
                                    Image(
                                        // An adaptive icon's foreground is 108 units with the art in the middle 72.
                                        modifier = Modifier.requiredSize(144.dp),
                                        painter = painterResource(R.drawable.ic_launcher_foreground),
                                        contentDescription = "Lede",
                                    )
                                }
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(text = "Lede", style = MaterialTheme.typography.headlineMedium)
                                Text(
                                    text = "Version $currentVersion",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Your own RSS reader: feeds kept on this phone, with on-device AI.\nBased on Read You and Brief You (GPL-3.0).",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                )
                                // Lede (round 7): a clear button; the whole card still checks when tapped.
                                androidx.compose.material3.FilledTonalButton(onClick = {
                                    updateViewModel.checkUpdate(
                                        { context.showToast(context.getString(R.string.checking_updates)); context.dataStore.put(DataStoreKey.skipVersionNumber, "") },
                                        { if (!it) context.showToast(context.getString(R.string.is_latest_version)) },
                                    )
                                }, modifier = Modifier.padding(top = 12.dp)) { Text("Check for updates") }
                            }
                        }
                    }
                }
                // Lede (owner, 6 Dec, round 7, after Smart RSS's Tips & Support): plain grouped lists
                // instead of round buttons; Report a bug moved here from Troubleshooting.
                item {
                    Column(Modifier.fillMaxWidth()) {
                        Spacer(modifier = Modifier.height(20.dp))
                        me.ash.reader.ui.component.base.Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "About")
                        me.ash.reader.brief.ui.SettingGroup {
                            me.ash.reader.ui.page.settings.SettingItem(
                                title = "What's new in Lede",
                                desc = "The cards shown after the last update",
                                icon = Icons.Outlined.NewReleases,
                                onClick = { me.ash.reader.brief.tour.LedeTour.showWhatsNew() },
                            ) {}
                            me.ash.reader.ui.page.settings.SettingItem(
                                title = "Take the tour",
                                desc = "A short walk through Lede",
                                icon = Icons.Rounded.TouchApp,
                                onClick = { showTour = true },
                            ) {}
                            me.ash.reader.ui.page.settings.SettingItem(
                                title = "Show hints again",
                                desc = "The first-time tips on each page",
                                icon = Icons.Rounded.TipsAndUpdates,
                                onClick = {
                                    me.ash.reader.brief.tour.BriefHints.reset(context)
                                    context.showToast(context.getString(R.string.hint_reset_done))
                                },
                            ) {}
                            me.ash.reader.ui.page.settings.SettingItem(
                                title = "Report a bug",
                                desc = "Opens the issues page of the project",
                                icon = Icons.Outlined.BugReport,
                                onClick = { context.openURL(context.getString(R.string.issue_tracer_url), OpenLinkPreference.AutoPreferCustomTabs) },
                            ) {}
                            me.ash.reader.ui.page.settings.SettingItem(
                                title = "Source code",
                                desc = "The project on GitHub",
                                iconPainter = painterResource(R.drawable.ic_github),
                                onClick = { context.openURL(context.getString(R.string.github_link), OpenLinkPreference.AutoPreferCustomTabs) },
                            ) {}
                            me.ash.reader.ui.page.settings.SettingItem(
                                title = stringResource(R.string.open_source_licenses),
                                desc = "Open-source parts Lede uses",
                                icon = Icons.Rounded.Balance,
                                onClick = navigateToLicenseList,
                            ) {}
                        }
                        if (me.ash.reader.ui.ext.isGitHub) {
                            Spacer(modifier = Modifier.height(20.dp))
                            me.ash.reader.ui.component.base.Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "Updates")
                            me.ash.reader.brief.ui.SettingGroup { me.ash.reader.brief.update.UpdateCheckSetting() }
                        }
                        Spacer(modifier = Modifier.height(20.dp))
                        me.ash.reader.ui.component.base.Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "Storage")
                        me.ash.reader.brief.ui.SettingGroup {
                            var cacheBytes by remember { mutableStateOf(context.cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }) }
                            me.ash.reader.ui.page.settings.SettingItem(
                                title = "Clear cache",
                                desc = "Pictures and pages kept for speed · " + android.text.format.Formatter.formatShortFileSize(context, cacheBytes),
                                icon = Icons.Outlined.CleaningServices,
                                onClick = {
                                    context.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
                                    cacheBytes = context.cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
                                    context.showToast("Cache cleared")
                                },
                            ) {}
                            var summaries by remember { mutableStateOf(me.ash.reader.brief.ai.SummaryCache.usage(context)) }
                            me.ash.reader.ui.page.settings.SettingItem(
                                title = "Saved AI summaries",
                                desc = "${summaries.first} saved · ${android.text.format.Formatter.formatShortFileSize(context, summaries.second)}. Tap to clear; they are written again when you ask.",
                                icon = Icons.Outlined.AutoAwesome,
                                onClick = {
                                    me.ash.reader.brief.ai.SummaryCache.clear(context)
                                    summaries = me.ash.reader.brief.ai.SummaryCache.usage(context)
                                    context.showToast("Saved summaries cleared")
                                },
                            ) {}
                        }
                        me.ash.reader.brief.perf.PerfLogButton() // Brief You: Nightly only
                        Text(
                            "Lede · GPL-3.0",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.align(Alignment.CenterHorizontally).padding(vertical = 24.dp),
                        )
                    }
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
