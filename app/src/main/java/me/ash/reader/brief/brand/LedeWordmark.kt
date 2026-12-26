package me.ash.reader.brief.brand

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.graphics.vector.group
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import me.ash.reader.BuildConfig
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.runtime.LaunchedEffect
import me.ash.reader.brief.ui.style.BriefStyle

/** Lede's brand colours, from the wordmark (wordmark-light.svg / wordmark-dark.svg). */
val LedeOrange = Color(0xFFF25200)
val LedeNavy = Color(0xFF0E244D)

/** "Nightly" or "Dev" on test builds, null on Lede itself. */
fun ledeBuildTag(): String? = when {
    BuildConfig.APPLICATION_ID.endsWith(".nightly") -> "Nightly"
    BuildConfig.APPLICATION_ID.endsWith(".dev") -> "Dev"
    else -> null
}

// The brand wordmark's own paths (571 x 260 artboard): the letters, the two orange waves, the blue swish.
private const val LETTERS = "M60.374005497574025 190.0Q57.21624602334995 190.0 54.952204948600624 187.73595892525066Q52.6881638738513 185.47191785050134 52.6881638738513 182.31415837627728V60.2352550281268Q52.6881638738513 57.352555597657584 54.748171944805804 55.27807053550208Q56.8081800157603 53.20358547334658 59.66871219977606 53.20358547334658H80.60822701327633Q83.46875919729209 53.20358547334658 85.52876726824658 55.27807053550208Q87.58877533920109 57.352555597657584 87.58877533920109 60.2352550281268V158.10767630845308H139.17662559252662Q141.83448139102333 158.10767630845308 143.7298156166434 159.993509899027Q145.6251498422635 161.87934348960093 145.6251498422635 164.4865303573544V183.62114595109867Q145.6251498422635 186.22833281885215 143.7298156166434 188.11416640942608Q141.83448139102333 190.0 139.17662559252662 190.0ZM201.44952164154836 192.80246520996093Q177.5532536322996 192.80246520996093 162.77509472865611 178.03979621752865Q147.99693582501263 163.27712722509634 147.99693582501263 140.61694827131927Q147.99693582501263 117.97190407145769 162.782998901736 103.15191283797844Q177.56906197845936 88.33192160449921 200.53296199455858 88.33192160449921Q222.68379449881616 88.33192160449921 236.74375522235408 102.14818562801926Q250.80371594589204 115.96444965153933 250.80371594589204 136.50539900102396V142.8201606931678Q250.80371594589204 144.96772205365326 249.4105348474755 146.33556451732977Q248.017353749059 147.70340698100625 244.97314959727657 147.70340698100625H163.69885599583387V131.8192535476759H221.78054900020362Q220.99115031301977 123.81425151892006 215.4318439224176 118.69376928603276Q209.87253753181548 113.57328705314546 200.71504864089192 113.57328705314546Q190.77608338929713 113.57328705314546 184.33404347021133 120.71593802846968Q177.89200355112553 127.8585890037939 177.89200355112553 140.32407950866968Q177.89200355112553 153.43417918603868 185.07287810815498 161.070449597463Q192.25375266518444 168.70672000888734 203.87483347893098 168.70672000888734Q209.1996555446051 168.70672000888734 213.025469119755 167.40192608192572Q216.8512826949049 166.0971321549641 220.00507395528905 163.83994986446413Q223.15886521567316 161.5827675739642 226.51820569019054 157.25009604439813Q227.7849341498484 155.93448376827615 229.56604399419285 155.7419755580194Q231.34715383853728 155.54946734776263 232.91654605660852 156.58817294476788L245.0216680297336 164.50591819359505Q246.79871925747594 165.63103658735415 247.10183981520925 167.62432480524512Q247.40496037294255 169.61761302313613 246.22961639991547 171.29560058215026Q240.95657740128007 178.9525243735712 234.77525566397085 183.45305907136805Q228.59393392666163 187.95359376916485 220.80111019039686 190.3780294895629Q213.00828645413208 192.80246520996093 201.44952164154836 192.80246520996093ZM300.76822026636455 192.80246520996093Q280.86581479161975 192.80246520996093 267.9163753083162 178.58863525390626Q254.96693582501263 164.37480529785157 254.96693582501263 141.10551859490573Q254.96693582501263 117.9402473442629 268.2890140398406 103.15870393613353Q281.6110922546685 88.37716052800417 302.23399456374347 88.37716052800417Q311.1768215067224 88.37716052800417 319.027809941727 91.90860745066777Q326.8787983767316 95.44005437333136 331.2997222957015 101.63436533082276L331.40033715900034 101.41380987413227V59.7941583910781Q331.40033715900034 57.09830297920814 333.312860701089 55.169945496369664Q335.2253842431777 53.241588013531185 337.89228567264564 53.241588013531185H357.3471521645792Q360.0013869826398 53.241588013531185 361.9139105247285 55.169945496369664Q363.82643406681717 57.09830297920814 363.82643406681717 59.7941583910781V184.1839407679038Q363.82643406681717 186.78479546208627 361.95010246427074 188.71993584277791Q360.0737708617243 190.65507622346956 357.4218055416885 190.65507622346956H338.9175726421207Q336.44610585814837 190.65507622346956 334.71544840467413 189.1917813240043Q332.98479095119984 187.72848642453906 332.98479095119984 185.8053184413305V173.31067542903762L335.8437706458941 177.10444549427467L332.99388180953866 177.54555640765565Q328.4042209272325 184.64144600883125 319.90573482693435 188.7219556093961Q311.40724872663617 192.80246520996093 300.76822026636455 192.80246520996093ZM309.32884512957185 165.61932948723435Q319.2254184432328 165.61932948723435 325.71663132138553 158.59053695171588Q332.2078441995383 151.56174441619737 332.2078441995383 140.83749005958438Q332.2078441995383 129.9168321865797 325.6431144465506 123.01395229646937Q319.078384693563 116.11107240635901 309.32884512957185 116.11107240635901Q299.45376060139387 116.11107240635901 292.8647156482935 122.97153778556734Q286.2756706951931 129.83200316477567 286.2756706951931 140.85913733302306Q286.2756706951931 151.82827816288918 292.85906199090186 158.72380382506176Q299.44245328661054 165.61932948723435 309.32884512957185 165.61932948723435ZM428.1195216415484 192.80246520996093Q404.22325363229965 192.80246520996093 389.44509472865616 178.03979621752865Q374.6669358250127 163.27712722509634 374.6669358250127 140.61694827131927Q374.6669358250127 117.97190407145769 389.452998901736 103.15191283797844Q404.2390619784594 88.33192160449921 427.2029619945586 88.33192160449921Q449.35379449881617 88.33192160449921 463.4137552223541 102.14818562801926Q477.4737159458921 115.96444965153933 477.4737159458921 136.50539900102396V142.8201606931678Q477.4737159458921 144.96772205365326 476.0805348474755 146.33556451732977Q474.687353749059 147.70340698100625 471.6431495972766 147.70340698100625H390.3688559958339V131.8192535476759H448.45054900020364Q447.6611503130198 123.81425151892006 442.10184392241763 118.69376928603276Q436.54253753181547 113.57328705314546 427.3850486408919 113.57328705314546Q417.44608338929714 113.57328705314546 411.00404347021134 120.71593802846968Q404.56200355112554 127.8585890037939 404.56200355112554 140.32407950866968Q404.56200355112554 153.43417918603868 411.74287810815497 161.070449597463Q418.92375266518445 168.70672000888734 430.544833478931 168.70672000888734Q435.8696555446051 168.70672000888734 439.695469119755 167.40192608192572Q443.5212826949049 166.0971321549641 446.67507395528906 163.83994986446413Q449.8288652156732 161.5827675739642 453.18820569019056 157.25009604439813Q454.45493414984844 155.93448376827615 456.23604399419287 155.7419755580194Q458.0171538385373 155.54946734776263 459.58654605660854 156.58817294476788L471.6916680297336 164.50591819359505Q473.468719257476 165.63103658735415 473.77183981520926 167.62432480524512Q474.07496037294254 169.61761302313613 472.8996163999155 171.29560058215026Q467.6265774012801 178.9525243735712 461.4452556639709 183.45305907136805Q455.26393392666165 187.95359376916485 447.47111019039687 190.3780294895629Q439.6782864541321 192.80246520996093 428.1195216415484 192.80246520996093Z"
private const val WAVE_INNER = "M475.57 90 a40 40 0 0 1 40 40"
private const val WAVE_OUTER = "M475.57 58 a72 72 0 0 1 72 72"
private const val SWISH = "M110 236 C 260 196, 470 190, 467.57 214 C 470 204, 270 210, 110 236 Z"

// The part of the artboard that is drawn: the empty margin around the mark is cut away.
private const val CROP_X = 40f
private const val CROP_Y = 34f
private const val CROP_W = 520f
private const val CROP_H_SWISH = 210f // down to below the swish
private const val CROP_H_PLAIN = 162f // letters and waves only

/** Lede: which parts of the mark a vector draws (the sync animation draws each wave on its own). */
private enum class Part { Letters, Inner, Outer, Swish }

private fun wordmarkVector(ink: Color, swish: Boolean, parts: Set<Part> = Part.entries.toSet(), waveColour: Color? = null): ImageVector {
    val h = if (swish) CROP_H_SWISH else CROP_H_PLAIN
    return ImageVector.Builder(
        name = (if (swish) "LedeWordmark" else "LedeWordmarkSmall") + parts.joinToString("") { it.name.take(1) },
        defaultWidth = CROP_W.dp,
        defaultHeight = h.dp,
        viewportWidth = CROP_W,
        viewportHeight = h,
    ).apply {
        group(translationX = -CROP_X, translationY = -CROP_Y) {
            if (Part.Letters in parts) addPath(pathData = addPathNodes(LETTERS), fill = SolidColor(ink))
            val orange = if (waveColour != null) SolidColor(waveColour) else Brush.linearGradient(
                listOf(Color(0xFFFF931E), Color(0xFFF25200)),
                start = Offset(475.57f, 58f),
                end = Offset(547.57f, 130f),
            )
            for ((part, wave) in listOf(Part.Inner to WAVE_INNER, Part.Outer to WAVE_OUTER)) {
                if (part !in parts) continue
                addPath(
                    pathData = addPathNodes(wave),
                    fill = null,
                    stroke = orange,
                    strokeLineWidth = 16f,
                    strokeLineCap = StrokeCap.Round,
                )
            }
            if (swish && Part.Swish in parts) {
                addPath(
                    pathData = addPathNodes(SWISH),
                    fill = Brush.horizontalGradient(
                        0f to Color(0x002D7FF9),
                        0.35f to Color(0xFF2D7FF9),
                        1f to Color(0x330A4EC4),
                        startX = 110f,
                        endX = 470f,
                    ),
                )
            }
        }
    }.build()
}

/**
 * Lede: the brand wordmark, drawn from the same vector as the mockups and the README. Navy letters on
 * light themes, white on dark and AMOLED; orange waves; the blue swish when [swish] is on (the big logo
 * at the top of Feeds), left off for the small logo in the top bar. [height] is the height of the
 * drawn mark. A small "Nightly" / "Dev" pill follows on test builds when [showTag] is on.
 */
@Composable
fun LedeWordmark(
    height: Dp,
    swish: Boolean,
    modifier: Modifier = Modifier,
    showTag: Boolean = true,
    /** Lede: while pulling to sync, 0..1: the inner then the outer wave light up with the pull. Null: no pull feedback. */
    pull: (() -> Float)? = null,
    /** Lede: while syncing, the waves light in turn and the whole mark pulses. */
    syncing: Boolean = false,
    /** Lede: the last sync failed: the waves go grey for a moment. */
    failed: Boolean = false,
) {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    // Lede (owner, 12 Dec): in E-ink the whole mark is ink: letters and both waves, no colour and no swish.
    // The letters keep their size: the mark is drawn without the swish's band, a little shorter.
    val paper = BriefStyle.paper
    val ink = if (paper) MaterialTheme.colorScheme.onSurface else if (dark) Color.White else LedeNavy
    val waves = if (paper) ink else null
    val drawSwish = swish && !paper
    val drawnHeight = if (swish && paper) height * (CROP_H_PLAIN / CROP_H_SWISH) else height
    val ratio = CROP_W / (if (drawSwish) CROP_H_SWISH else CROP_H_PLAIN)
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        if (pull == null && !syncing) {
            val vector = remember(ink, drawSwish, waves) { wordmarkVector(ink, drawSwish, waveColour = waves) }
            Image(vector, contentDescription = "Lede", modifier = Modifier.height(drawnHeight).aspectRatio(ratio))
        } else {
            SyncingMark(ink, drawSwish, drawnHeight, ratio, pull, syncing, failed, waves)
        }
        val tag = if (showTag) ledeBuildTag() else null
        if (tag != null) {
            Spacer(Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(50),
                color = if (dark) Color(0xFF1F2F4D) else Color(0xFFE3ECFA),
                modifier = Modifier.padding(bottom = if (swish) height * 0.18f else 0.dp),
            ) {
                Text(
                    tag,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (dark) Color(0xFFD5E2F7) else Color(0xFF3A5A8C),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
        }
    }
}

/**
 * Lede: the mark as the sync indicator (instead of the RSS signal disc). The letters and swish are
 * one layer and each wave its own, so the waves can light in turn: with the pull (inner, then outer),
 * then in a loop while syncing while the whole mark pulses, then one flash when it's done; grey if
 * the sync failed.
 */
@Composable
private fun SyncingMark(ink: Color, swish: Boolean, height: Dp, ratio: Float, pull: (() -> Float)?, syncing: Boolean, failed: Boolean, waves: Color? = null) {
    val base = remember(ink, swish) { wordmarkVector(ink, swish, setOf(Part.Letters, Part.Swish)) }
    val inner = remember(swish, waves) { wordmarkVector(ink, swish, setOf(Part.Inner), waves) }
    val outer = remember(swish, waves) { wordmarkVector(ink, swish, setOf(Part.Outer), waves) }
    val greyInner = remember(swish) { wordmarkVector(ink, swish, setOf(Part.Inner), Color(0xFF9E9E9E)) }
    val greyOuter = remember(swish) { wordmarkVector(ink, swish, setOf(Part.Outer), Color(0xFF9E9E9E)) }

    // Lede (audit, 26 Dec, F89): the waves' loop runs only while a refresh does. It was an endless transition, and it
    // kept the main thread busy on every page with the name on top, refresh or not: 62 to 82 ms of work each second
    // on the phone with nothing drawn (simpleperf, Feeds page left alone).
    val phaseClock = remember { Animatable(0f) }
    LaunchedEffect(syncing) {
        if (!syncing) {
            phaseClock.snapTo(0f)
            return@LaunchedEffect
        }
        while (true) {
            phaseClock.snapTo(0f)
            phaseClock.animateTo(3f, androidx.compose.animation.core.tween(1200, easing = LinearEasing))
        }
    }
    val phase by phaseClock.asState()
    val glow = remember { Animatable(0f) }
    var wasSyncing by remember { androidx.compose.runtime.mutableStateOf(syncing) }
    LaunchedEffect(syncing) {
        if (wasSyncing && !syncing && !failed) {
            // The one flash when a sync is done.
            glow.snapTo(1f)
            glow.animateTo(0f, androidx.compose.animation.core.tween(800))
        }
        wasSyncing = syncing
    }
    // A failed sync greys the waves for a few seconds, then the logo is back to normal.
    var showFailed by remember { androidx.compose.runtime.mutableStateOf(false) }
    LaunchedEffect(syncing, failed) {
        if (!syncing && failed) {
            showFailed = true
            kotlinx.coroutines.delay(3000)
        }
        showFailed = false
    }
    // How lit each wave is (0 = faint, 1 = full), and how bright the mark is.
    fun lit(i: Int): Float {
        val g = glow.value
        val b = when {
            syncing -> if (phase < 2f) (phase - i).coerceIn(0f, 1f) else (3f - phase).coerceIn(0f, 1f)
            pull != null -> (pull.invoke() * 2f - i).coerceIn(0f, 1f)
            else -> 1f
        }
        return maxOf(b, g)
    }
    val markAlpha = if (syncing) 0.7f + 0.3f * (kotlin.math.abs(phase - 1.5f) / 1.5f) else 1f
    val pulling = !syncing && (pull?.invoke() ?: 0f) > 0f
    val sizeMod = Modifier.height(height).aspectRatio(ratio)
    Box(sizeMod, contentAlignment = Alignment.Center) {
        Image(base, contentDescription = "Lede", modifier = Modifier.matchParentSize().graphicsLayer { alpha = markAlpha })
        if (showFailed && !syncing) {
            Image(greyInner, null, Modifier.matchParentSize())
            Image(greyOuter, null, Modifier.matchParentSize())
        } else {
            // Idle and not pulling: both waves fully lit, as in the plain logo.
            val faint = if (syncing || pulling || glow.value > 0f) 0.18f else 1f
            Image(inner, null, Modifier.matchParentSize().graphicsLayer { alpha = faint + (1f - faint) * lit(0) })
            Image(outer, null, Modifier.matchParentSize().graphicsLayer { alpha = faint + (1f - faint) * lit(1) })
        }
    }
}

/** Lede: the parts of the mark for the opening animation: letters (in [ink]) and the swish. */
internal fun ledeLettersVector(ink: Color): ImageVector = wordmarkVector(ink, true, setOf(Part.Letters))
/** Lede (23 Dec): the mark without the swish, letters and waves apart, for the E-ink masthead (which prints the letters, then the curves). */
internal fun ledeMastLetters(ink: Color): ImageVector = wordmarkVector(ink, false, setOf(Part.Letters))
internal fun ledeMastWaves(colour: Color?): ImageVector = wordmarkVector(Color.White, false, setOf(Part.Inner, Part.Outer), waveColour = colour)
internal const val MAST_RATIO = CROP_W / CROP_H_PLAIN
internal fun ledeSwishVector(): ImageVector = wordmarkVector(Color.White, true, setOf(Part.Swish))

/** Lede: the drawn area of the mark with the swish, in the artboard's units (for placing the waves). */
/** Lede: the mark's path data, for the opening animation (which draws the L, "ede" and the swish apart). */
internal val LEDE_LETTERS_PATH: String get() = LETTERS
internal val LEDE_SWISH_PATH: String get() = SWISH
internal const val MARK_X = CROP_X
internal const val MARK_Y = CROP_Y
internal const val MARK_W = CROP_W
internal const val MARK_H = CROP_H_SWISH

/**
 * Lede: where the small logo sits in the Feeds top bar (window coordinates), so the opening
 * animation can land on it; and whether the opening animation is still on screen (the bar's logo
 * waits, hidden, until the animated one has landed).
 */
object LogoAnchor {
    var bounds by androidx.compose.runtime.mutableStateOf<androidx.compose.ui.geometry.Rect?>(null)
    var splashShowing by androidx.compose.runtime.mutableStateOf(false)
    /**
     * Lede (owner, 8 Dec): true while a page without the Feeds logo covers the app (first run: the account page
     * and the tour). The opening then lets its mark fade where it stands instead of flying to a corner where
     * no logo waits (the place the Feeds page left behind in [bounds]).
     */
    var away by androidx.compose.runtime.mutableStateOf(false)
}
