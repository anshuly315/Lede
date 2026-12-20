package me.ash.reader.brief.ui

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.material3.Typography
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * Lede design tokens (LEDE_DESIGN_SYSTEM.md, 9 Dec 2026). Plain named values on top of what Lede already
 * has: colour roles stay in MaterialTheme.colorScheme (MaterialYouScheme.kt), corners stay in Corner and
 * Group (Groups.kt), motion speed stays in LedeMotion. Nothing here holds state or preferences, so the file
 * can be copied into the owner's other apps with only LedeBrand changed.
 */

/** Brand colours, for illustrations only (splash, opening, settings banner, tour, share art, the star). UI uses colour roles. */
object LedeBrand {
    val Blue = Color(0xFF2D7FF9)
    val Orange = Color(0xFFF25200)
    val OrangeLight = Color(0xFFFF9A3C)
    val Navy = Color(0xFF0E244D)
    val Paper = Color(0xFFF4EFE6)
    val Ink = Color(0xFF1A1A1A)
    val InkLight = Color(0xFFEDE8DD)
    val StarGold = Color(0xFFFFC107)
}

/** Transparency steps, so tints, scrims and photo gradients match from screen to screen. */
object LedeAlpha {
    const val Hairline = 0.12f
    const val Tint = 0.18f
    const val Disabled = 0.38f
    const val Muted = 0.60f
    /** A read story in a list: faded, but its small text still clears 4.5:1. */
    const val Read = 0.75f
    const val ScrimLight = 0.12f
    const val ScrimDark = 0.35f
    const val PhotoTop = 0.30f
    const val PhotoBottom = 0.78f
}

/** The spacing scale (4 dp grid: 2, 4, 8, 12, 16, 24, 32, 48) and its named uses. */
object LedeSpace {
    val XXS = 2.dp
    val XS = 4.dp
    val S = 8.dp
    val M = 12.dp
    val L = 16.dp
    val XL = 24.dp
    val XXL = 32.dp
    val XXXL = 48.dp

    /** Screen, sheet and dialog sides (house rule: 24 dp). */
    val Page = XL
    /** Inside cards and setting rows. */
    val Card = L
    /** Vertical padding inside a row. */
    val Row = M
    /** Between buttons, chips and tiles. */
    val Gap = S
    /** Between groups on a page. */
    val Section = XL
    /** The bottom of a sheet (house rule: 16 dp). */
    val SheetBottom = L
}

/**
 * Lede (design round 1, 20 Dec; docs/DESIGN-AUDIT.md): the smallest sizes anything may use. Text never goes
 * below [Floor]; a new screen picks a role from MaterialTheme.typography or the roles at the end of this file
 * rather than writing its own fontSize.
 */
object LedeText {
    /** The smallest text anywhere (badges, counts, a tile's caption). */
    val Floor = 11.sp
    /** Metadata under a headline: source, time, reading time. */
    val Meta = 13.sp
    /** A story headline in a list. */
    val Headline = 18.sp
    /** The reader's default body size (the reader's own setting still wins). */
    val Body = 17.sp
}

/** Icon sizes: in a row, in a bar, and the smallest area a finger gets. */
object LedeIcon {
    val Small = 18.dp
    val Row = 20.dp
    val Bar = 24.dp
    /** Compose stretches a smaller tap area to this by itself, as long as nothing clips it or sits closer. */
    val Touch = 48.dp
}

/** Three elevation levels: flat on pages, raised over photos, floating bars (glass replaces the shadow when on). */
object LedeElevation {
    val Flat = 0.dp
    val Raised = 2.dp
    val Floating = 6.dp
}

/** Animation durations in ms. LedeMotion's speed setting still scales every one of them. */
object LedeDuration {
    const val Quick = 150
    const val Standard = 250
    const val Emphasized = 400
    const val Long = 600
}

/** Spring damping, always through LedeMotion.bounce() so Classic and E-ink never bounce. */
object LedeSpring {
    const val Gentle = 0.9f
    const val Lively = 0.75f
    const val Playful = 0.6f
    const val LayoutStiffness = Spring.StiffnessMediumLow
    const val PressStiffness = Spring.StiffnessMedium
}

/** Easing for things arriving and leaving (Material's emphasized curves). */
object LedeEasing {
    val Enter = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
    val Exit = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)
}

// Type roles on top of the Material scale. They follow the user's font, weights and text direction like any other style.

/** A row's title: settings rows, folder rows, Feeds rows (16 sp, like every row). */
val Typography.rowTitle: TextStyle get() = titleLarge.copy(fontSize = 16.sp)

/** A collapsed top bar's title. */
val Typography.barTitle: TextStyle get() = titleLarge.merge(fontSize = 18.sp, fontWeight = FontWeight.Medium)

/** A bottom sheet's title (house rule: Title Large, normal weight). */
val Typography.sheetTitle: TextStyle get() = titleLarge.copy(fontWeight = FontWeight.Normal)

/** A half-width tile's title (Settings home). */
val Typography.tileTitle: TextStyle get() = titleSmall.copy(fontSize = 15.sp, lineHeight = 18.sp)

/** A big hero number (Reading stats). */
val Typography.heroNumber: TextStyle get() = displayLarge.copy(fontSize = 64.sp)
