@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package me.ash.reader.ui.page.settings.color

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
import androidx.compose.material.icons.outlined.Palette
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
    var openingDialogVisible by remember { mutableStateOf(false) } // Lede: opening animation choice
    var barMotionDialogVisible by remember { mutableStateOf(false) } // Lede: bottom bar motion choice
    var customColorDialog by remember { mutableStateOf(false) } // Lede
    val ledeBackStack = me.ash.reader.brief.ui.LocalBackStack.current // Lede
    val ledeList = androidx.compose.foundation.lazy.rememberLazyListState() // Lede: the preview shrinks as you scroll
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
            androidx.compose.foundation.layout.Box(Modifier.designChangeFade()) { // Lede: fade when the design changes
            me.ash.reader.brief.search.SettingsLazyColumn(state = ledeList) { // Brief You: scrolls to a setting picked in the settings search
                item {
                    DisplayText(text = stringResource(R.string.color_and_style), desc = "")
                }
                // Brief You: the preview stays on screen while you scroll, so every change shows at once.
                stickyHeader {
                    Column(modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)) {
                        val slim by androidx.compose.runtime.remember { androidx.compose.runtime.derivedStateOf { ledeList.firstVisibleItemIndex >= 3 } }
                        me.ash.reader.brief.ui.style.DesignPreviewPager(slim = slim) // Lede: the preview is the design style picker; slim once you scroll
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
                item {
                    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = stringResource(R.string.appearance)) // Lede: the ways onward come first
                    me.ash.reader.brief.ui.SettingGroup {
                        SettingItem(
                            title = stringResource(R.string.basic_fonts),
                            desc = fonts.toDesc(context),
                            onClick = { fontsDialogVisible = true },
                        ) {}
                        SettingItem(
                            title = stringResource(R.string.lists_page),
                            desc = stringResource(R.string.lists_page_desc),
                            onClick = navigateToFlowPageStyle,
                        ) {}
                        SettingItem(
                            title = stringResource(R.string.bottom_bar),
                            desc = stringResource(R.string.bottom_bar_page_desc),
                            onClick = navigateToBottomBar,
                        ) {}
                        SettingItem(
                            title = stringResource(R.string.reading_page),
                            onClick = navigateToReadingPageStyle,
                        ) {}
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }
                item { // Lede: style sliders and the one theme mode card
                    me.ash.reader.brief.ui.style.ThemeModeCard()
                }
                item { // Lede: named colours, with the custom colour dialog
                    me.ash.reader.brief.ui.style.NamedColourGrid(onCustom = { customColorDialog = true })
                }
                item { // Lede: wallpaper colours only (the fixed colours are the grid above)
                    if (wallpaperTonalPalettes.size > 5) {
                        Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = stringResource(R.string.wallpaper_colors))
                        Palettes(
                            context = context,
                            palettes = wallpaperTonalPalettes.subList(5, wallpaperTonalPalettes.size),
                            themeIndex = themeIndex,
                            themeIndexPrefix = 5,
                            customPrimaryColor = customPrimaryColor,
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                    }
                }
                item { // Lede: colour scheme style (a popup, like Basic fonts) and contrast
                    me.ash.reader.brief.ui.style.SchemeStyleItem()
                    Spacer(modifier = Modifier.height(8.dp))
                    me.ash.reader.brief.ui.style.ContrastSlider()
                    Spacer(modifier = Modifier.height(24.dp))
                }
                item { // Lede: glass has its own page; here, one row with its switch
                    val ctx = LocalContext.current
                    val g = me.ash.reader.brief.ui.glass.BriefGlass
                    g.init(ctx)
                    val glassOn = me.ash.reader.brief.ui.style.BriefStyle.glass
                    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = stringResource(R.string.glass_effect))
                    me.ash.reader.brief.ui.SettingGroup {
                        SettingItem(
                            title = stringResource(R.string.glass_effect_title),
                            desc = if (glassOn) "On · " + (g.currentLook()?.label ?: "Custom") + " · tap for looks and fine-tuning" else "Off · frosted, see-through bars",
                            onClick = {
                                @Suppress("UNCHECKED_CAST")
                                (ledeBackStack as? MutableList<Any>)?.add(me.ash.reader.ui.page.nav3.key.Route.Glass)
                            },
                        ) {
                            RYSwitch(activated = glassOn) { me.ash.reader.brief.ui.style.BriefStyle.setGlass(ctx, !glassOn) }
                        }
                    }
                }
                item { // Lede: animation (opening book, bar motion) and the e-ink look
                    val ctx = LocalContext.current
                    val style = me.ash.reader.brief.ui.style.BriefStyle
                    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = stringResource(R.string.animation_section))
                    me.ash.reader.brief.ui.SettingGroup {
                        SettingItem(
                            title = stringResource(R.string.opening_animation),
                            desc = stringResource(style.opening.title),
                            onClick = { openingDialogVisible = true },
                        ) {}
                        SettingItem(
                            title = stringResource(R.string.bar_motion),
                            desc = stringResource(style.barMotion.title),
                            onClick = { barMotionDialogVisible = true },
                        ) {}
                        SettingItem(
                            title = stringResource(R.string.show_logo),
                            desc = stringResource(R.string.show_logo_desc),
                            onClick = { style.setShowLogo(ctx, !style.showLogo) },
                        ) {
                            RYSwitch(activated = style.showLogo) { style.setShowLogo(ctx, !style.showLogo) }
                        }
                        SettingItem(
                            title = stringResource(R.string.eink_look),
                            desc = stringResource(R.string.eink_look_desc),
                            onClick = { style.setPaper(ctx, !style.paper) },
                        ) {
                            RYSwitch(activated = style.paper) { style.setPaper(ctx, !style.paper) }
                        }
                    }
                }
                item {
                    Spacer(modifier = Modifier.height(24.dp))
                    Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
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
        visible = openingDialogVisible,
        title = stringResource(R.string.opening_animation),
        options = me.ash.reader.brief.ui.style.OpeningMode.entries.map {
            RadioDialogOption(
                text = stringResource(it.title),
                selected = it == me.ash.reader.brief.ui.style.BriefStyle.opening,
            ) { me.ash.reader.brief.ui.style.BriefStyle.setOpening(context, it) }
        },
    ) { openingDialogVisible = false }

    RadioDialog(
        visible = barMotionDialogVisible,
        title = stringResource(R.string.bar_motion),
        options = me.ash.reader.brief.ui.style.BarMotion.entries.map {
            RadioDialogOption(
                text = stringResource(it.title),
                selected = it == me.ash.reader.brief.ui.style.BriefStyle.barMotion,
            ) { me.ash.reader.brief.ui.style.BriefStyle.setBarMotion(context, it) }
        },
    ) { barMotionDialogVisible = false }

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
                .clip(RoundedCornerShape(me.ash.reader.brief.ui.Corner.Small))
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
        shape = RoundedCornerShape(me.ash.reader.brief.ui.Corner.Small),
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
