@file:OptIn(ExperimentalFoundationApi::class)

package me.ash.reader.ui.page.settings.color

import me.ash.reader.brief.ui.holdToReveal
import androidx.compose.material.icons.automirrored.outlined.ViewList

import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandIn
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import me.ash.reader.brief.ui.style.designChangeFade
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Home // Lede (19 Dec)
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.TextFields // Brief You
import androidx.compose.material.icons.outlined.ViewDay // Brief You
import androidx.compose.material.icons.outlined.ChromeReaderMode // Brief You
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import me.ash.reader.R
import me.ash.reader.infrastructure.preference.BasicFontsPreference
import me.ash.reader.infrastructure.preference.CustomPrimaryColorPreference
import me.ash.reader.infrastructure.preference.LocalBasicFonts
import me.ash.reader.infrastructure.preference.LocalCustomPrimaryColor
import me.ash.reader.infrastructure.preference.LocalDarkTheme
import me.ash.reader.infrastructure.preference.LocalThemeIndex
import me.ash.reader.infrastructure.preference.ThemeIndexPreference
import me.ash.reader.infrastructure.preference.not
import me.ash.reader.ui.component.base.BlockRadioButton
import me.ash.reader.ui.component.base.BlockRadioGroupButtonItem
import me.ash.reader.ui.component.base.DisplayText
import me.ash.reader.ui.component.base.DynamicSVGImage
import me.ash.reader.ui.component.base.FeedbackIconButton
import me.ash.reader.ui.component.base.RYScaffold
import me.ash.reader.ui.component.base.RYSwitch
import me.ash.reader.ui.component.base.RadioDialog
import me.ash.reader.ui.component.base.RadioDialogOption
import me.ash.reader.ui.component.base.Subtitle
import me.ash.reader.ui.component.base.TextFieldDialog
import me.ash.reader.ui.ext.ExternalFonts
import me.ash.reader.ui.ext.MimeType
import me.ash.reader.ui.ext.showToast
import me.ash.reader.ui.page.settings.SettingItem
import me.ash.reader.ui.svg.PALETTE
import me.ash.reader.ui.svg.SVGString
import me.ash.reader.ui.theme.palette.TonalPalettes
import me.ash.reader.ui.theme.palette.TonalPalettes.Companion.toTonalPalettes
import me.ash.reader.ui.theme.palette.checkColorHex
import me.ash.reader.ui.theme.palette.dynamic.extractTonalPalettesFromUserWallpaper
import me.ash.reader.ui.theme.palette.onDark
import me.ash.reader.ui.theme.palette.onLight
import me.ash.reader.ui.theme.palette.safeHexToColor
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.runtime.LaunchedEffect
import me.ash.reader.brief.search.SettingsLazyColumn
import me.ash.reader.brief.ui.Corner
import me.ash.reader.brief.ui.HoldOptions
import me.ash.reader.brief.ui.LocalBackStack
import me.ash.reader.brief.ui.RevealSubtitle
import me.ash.reader.brief.ui.SettingGroup
import me.ash.reader.brief.ui.glass.BriefGlass
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.ColourCard
import me.ash.reader.brief.ui.style.DesignPreviewPager
import me.ash.reader.brief.ui.style.DesignSlimStrip
import me.ash.reader.brief.ui.style.GlassHoldOptions
import me.ash.reader.brief.ui.style.GlassLookSlider
import me.ash.reader.brief.ui.style.MotionHoldOptions
import me.ash.reader.brief.ui.style.OwnLookButton
import me.ash.reader.brief.ui.style.ThemeModeCard

@Composable
fun ColorAndStylePage(
    onBack: () -> Unit,
    navigateToDarkTheme: () -> Unit,
    navigateToFeedsPageStyle: () -> Unit,
    navigateToFlowPageStyle: () -> Unit,
    navigateToBottomBar: () -> Unit = {}, // Brief You
    navigateToReadingPageStyle: () -> Unit,
) {
    val context = LocalContext.current
    val darkTheme = LocalDarkTheme.current
    val darkThemeNot = !darkTheme
    val themeIndex = LocalThemeIndex.current
    val customPrimaryColor = LocalCustomPrimaryColor.current
    val fonts = LocalBasicFonts.current
    val scope = rememberCoroutineScope()

    val wallpaperTonalPalettes = extractTonalPalettesFromUserWallpaper()
    var radioButtonSelected by remember { mutableStateOf(if (themeIndex > 4) 0 else 1) }
    var fontsDialogVisible by remember { mutableStateOf(false) }
    var customColorDialog by remember { mutableStateOf(false) } // Lede
    val ledeBackStack = LocalBackStack.current // Lede
    val ledeList = androidx.compose.foundation.lazy.rememberLazyListState() // Lede: a slim preview is pinned once you scroll
    var customColorText by remember { mutableStateOf(customPrimaryColor) } // Lede

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let {
            ExternalFonts(context, it, ExternalFonts.FontType.BasicFont).copyToInternalStorage()
            BasicFontsPreference.External.put(context, scope)
        } ?: context.showToast("Cannot get activity result with launcher")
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
            Box(Modifier.designChangeFade()) { // Lede: fade when the design changes
            SettingsLazyColumn(state = ledeList) { // Brief You: scrolls to a setting picked in the settings search (Lede, 7 Dec: relaxed again)
                item {
                    DisplayText(text = stringResource(R.string.color_and_style), desc = "")
                }
                // Lede (9 Dec): the big preview is an ordinary item of a fixed height that scrolls with the page;
                // once it is half gone, a slim strip of it is pinned over the page (below). It used to be a
                // sticky header that folded itself: its own height changed the list's length, so near the end
                // (the colour grid opened) folding shortened the list, the list scrolled back, the preview
                // unfolded, and it ended up half-folded over the colours you had just opened.
                item {
                    // Lede (owner, 9 Dec): hold the design tiles for Motion (it was a fold in Advanced settings).
                    val motionOpen = me.ash.reader.brief.ui.rememberHoldOpen(listOf("Speed", "A story opens", "Held menus", "Start-up animation", "Tilt pictures", "Confetti", "Motion level", "Opening animation", "Hold menu", "Opening a story", "Tilt pictures with the phone", "Confetti when all caught up"))
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Lede (owner, 9 Dec): hold the words "Design style" for Motion
                        // Lede (owner, 21 Dec, notes 1 and 18): E-ink has no motion choices left, so there the heading is plain.
                        // Lede (owner, 24 Dec): E-ink has a choice of opening now, so the heading can be held there too (one row).
                        RevealSubtitle("Design style", open = motionOpen.value, onToggle = { motionOpen.value = !motionOpen.value })
                        DesignPreviewPager() // Lede: the preview is the design style picker
                        HoldOptions(motionOpen.value, if (BriefStyle.paper) "Start-up" else "Motion") { MotionHoldOptions() }
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
                item { // Lede: style sliders and the one theme mode card
                    ThemeModeCard()
                }
                // Lede: E-ink has no colours, so its colour choices are hidden (not just greyed out).
                // Brief You (Lede, owner, 6 Dec evening): every colour in one card: Lede, Wallpaper 1–3, then
                // Custom and the ten fixed colours. E-ink has no colours, so the card is hidden.
                if (!BriefStyle.paper) item {
                    ColourCard(
                        wallpaper = if (wallpaperTonalPalettes.size > 5) wallpaperTonalPalettes.subList(5, wallpaperTonalPalettes.size) else emptyList(),
                    )
                }
                // Brief You (Lede): colour scheme style and contrast moved to Advanced settings (owner, 5 Dec)
                item { // Lede: glass has its own page; here, one row with its switch
                    val ctx = LocalContext.current
                    val g = BriefGlass
                    g.init(ctx)
                    val glassOn = BriefStyle.glass
                    val style = BriefStyle
                    // Lede: glass is a layer on Classic and Expressive; E-ink (a design of its own, picked above) has none.
                    val glassOpen = me.ash.reader.brief.ui.rememberHoldOpen(listOf("Glass looks and fine-tuning", "Soft background"))
                    // Lede (owner, 9 Dec): hold the word "Surfaces" for the glass looks and fine-tuning
                    // Lede (owner, 21 Dec, note 16): the glass looks only matter with Glass on, so only then can it be held.
                    LaunchedEffect(glassOn) { if (!glassOn) glassOpen.value = false }
                    if (style.paper || !glassOn) Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "Surfaces")
                    else RevealSubtitle("Surfaces", open = glassOpen.value, onToggle = { glassOpen.value = !glassOpen.value })
                    SettingGroup {
                        if (!style.paper) SettingItem(
                            title = stringResource(R.string.glass_effect_title),
                            enabled = !style.paper,
                            // Lede: looks and fine-tuning are in Hidden settings; here, only on or off.
                            desc = when {
                                style.paper -> "Not available with the E-ink design"
                                glassOn -> "On · " + (g.currentLook()?.label ?: "Custom")
                                else -> "Off · frosted, see-through bars"
                            },
                            onClick = { if (!style.paper) BriefStyle.setGlass(ctx, !glassOn) },
                        ) {
                            RYSwitch(activated = glassOn && !style.paper, enable = !style.paper) { BriefStyle.setGlass(ctx, !glassOn) }
                        }
                    }
                    if (!style.paper && glassOn) HoldOptions(glassOpen.value, "Glass") { GlassHoldOptions() }
                    // Brief You (Lede, owner, 7 Dec): with glass on, the four looks as one slider, as on the Glass page.
                    androidx.compose.animation.AnimatedVisibility(visible = glassOn && !style.paper) {
                        Column { Spacer(Modifier.height(8.dp)); GlassLookSlider() }
                    }
                    if (style.paper) SettingGroup {
                        SettingItem( // Lede: E-ink's pictures
                            title = "Grey pictures",
                            desc = "Show pictures in shades of grey, like a printed page",
                            onClick = { style.setPaperGreyPictures(ctx, !style.paperGreyPictures) },
                        ) {
                            RYSwitch(activated = style.paperGreyPictures) { style.setPaperGreyPictures(ctx, !style.paperGreyPictures) }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(24.dp)) }
                item {
                    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "Pages and text") // Lede: the pages with their own settings, last (owner, 7 Dec: rows again)
                    SettingGroup {
                        SettingItem(
                            title = stringResource(R.string.basic_fonts),
                            desc = fonts.toDesc(context),
                            icon = Icons.Outlined.TextFields,
                            onClick = { fontsDialogVisible = true },
                        ) {}
                        // Lede (owner, 19 Dec, settings board): Feeds page and Bottom bar have their own entries on the settings
                        // home now (Feeds page; Bar & buttons), so they are not repeated here.
                        SettingItem(
                            title = stringResource(R.string.reading_page),
                            icon = Icons.Outlined.ChromeReaderMode,
                            onClick = navigateToReadingPageStyle,
                        ) {}
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }
                item { OwnLookButton() } // Lede (owner, 26 Dec, mock-up): back to how the style looks when Lede is new
                item {
                    Spacer(modifier = Modifier.height(24.dp))
                    Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
                }
            }
            // Lede: the slim strip, pinned over the page while the big preview is scrolled away.
            val previewGone by remember {
                androidx.compose.runtime.derivedStateOf {
                    val first = ledeList.firstVisibleItemIndex
                    first >= 2 || (first == 1 && ledeList.layoutInfo.visibleItemsInfo.firstOrNull { it.index == 1 }
                        ?.let { ledeList.firstVisibleItemScrollOffset > it.size / 2 } == true)
                }
            }
            androidx.compose.animation.AnimatedVisibility(
                visible = previewGone,
                enter = fadeIn() + androidx.compose.animation.slideInVertically { -it / 2 },
                exit = fadeOut() + androidx.compose.animation.slideOutVertically { -it / 2 },
            ) {
                Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface onLight MaterialTheme.colorScheme.inverseOnSurface).padding(bottom = 8.dp)) {
                    DesignSlimStrip()
                }
            }
            } // Lede: the fading box
        }
    )

    TextFieldDialog( // Lede: the Custom tile of the colour grid
        visible = customColorDialog,
        title = stringResource(R.string.primary_color),
        icon = Icons.Outlined.Palette,
        value = customColorText,
        placeholder = stringResource(R.string.primary_color_hint),
        onValueChange = { customColorText = it },
        onDismissRequest = { customColorDialog = false },
        onConfirm = {
            it.checkColorHex()?.let { hex ->
                CustomPrimaryColorPreference.put(context, scope, hex)
                ThemeIndexPreference.put(context, scope, 4)
                customColorDialog = false
            }
        },
    )

    RadioDialog(
        visible = fontsDialogVisible,
        title = stringResource(R.string.basic_fonts),
        options = BasicFontsPreference.values.map {
            RadioDialogOption(
                text = it.toDesc(context),
                style = TextStyle(fontFamily = it.asFontFamily(context)),
                selected = it == fonts,
                desc = it.tagline(), // Brief You
            ) {
                if (it.value == BasicFontsPreference.External.value) {
                    launcher.launch(arrayOf(MimeType.FONT))
                } else {
                    it.put(context, scope)
                }
            }
        }
    ) {
        fontsDialogVisible = false
    }
}

@Composable
fun Palettes(
    context: Context,
    palettes: List<TonalPalettes>,
    themeIndex: Int = 0,
    themeIndexPrefix: Int = 0,
    customPrimaryColor: String = "",
) {
    val scope = rememberCoroutineScope()
    val tonalPalettes = customPrimaryColor.safeHexToColor().toTonalPalettes()
    var addDialogVisible by remember { mutableStateOf(false) }
    var customColorValue by remember { mutableStateOf(customPrimaryColor) }

    if (palettes.isEmpty()) {
        Row(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .fillMaxWidth()
                .height(80.dp)
                .clip(RoundedCornerShape(Corner.Small))
                .background(
                    MaterialTheme.colorScheme.inverseOnSurface
                            onLight MaterialTheme.colorScheme.surfaceContainer,
                )
                .clickable {},
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1)
                    stringResource(R.string.no_palettes)
                else stringResource(R.string.only_android_8_1_plus),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.inverseSurface,
            )
        }
    } else {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            palettes.forEachIndexed { index, palette ->
                val isCustom = index == palettes.lastIndex && themeIndexPrefix == 0
                val i = themeIndex - themeIndexPrefix
                SelectableMiniPalette(
                    selected = if (i >= palettes.size) i == 0 else i == index,
                    isCustom = isCustom,
                    onClick = {
                        if (isCustom) {
                            customColorValue = customPrimaryColor
                            addDialogVisible = true
                        } else {
                            ThemeIndexPreference.put(context, scope, themeIndexPrefix + index)
                        }
                    },
                    palette = if (isCustom) tonalPalettes else palette
                )
            }
        }
    }

    TextFieldDialog(
        visible = addDialogVisible,
        title = stringResource(R.string.primary_color),
        icon = Icons.Outlined.Palette,
        value = customColorValue,
        placeholder = stringResource(R.string.primary_color_hint),
        onValueChange = {
            customColorValue = it
        },
        onDismissRequest = {
            addDialogVisible = false
        },
        onConfirm = {
            it.checkColorHex()?.let {
                CustomPrimaryColorPreference.put(context, scope, it)
                ThemeIndexPreference.put(context, scope, 4)
                addDialogVisible = false
            }
        }
    )
}

@Composable
fun SelectableMiniPalette(
    modifier: Modifier = Modifier,
    selected: Boolean,
    isCustom: Boolean = false,
    onClick: () -> Unit,
    palette: TonalPalettes,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(Corner.Small),
        color = if (isCustom) {
            MaterialTheme.colorScheme.primaryContainer
                .copy(0.5f) onDark MaterialTheme.colorScheme.onPrimaryContainer.copy(0.3f)
        } else {
            MaterialTheme.colorScheme
                .inverseOnSurface onLight MaterialTheme.colorScheme.surfaceContainer
        },
    ) {
        Surface(
            modifier = Modifier
                .clickable { onClick() }
                .padding(16.dp)
                .size(48.dp),
            shape = CircleShape,
            color = palette primary 90,
        ) {
            Box {
                Surface(
                    modifier = Modifier
                        .size(48.dp)
                        .offset((-24).dp, 24.dp),
                    color = palette tertiary 90,
                ) {}
                Surface(
                    modifier = Modifier
                        .size(48.dp)
                        .offset(24.dp, 24.dp),
                    color = palette secondary 60,
                ) {}
                AnimatedVisibility(
                    visible = selected,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    enter = fadeIn() + expandIn(expandFrom = Alignment.Center),
                    exit = shrinkOut(shrinkTowards = Alignment.Center) + fadeOut()
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = "Checked",
                        modifier = Modifier
                            .padding(8.dp)
                            .size(16.dp),
                        tint = MaterialTheme.colorScheme.surface
                    )
                }
            }
        }
    }
}
