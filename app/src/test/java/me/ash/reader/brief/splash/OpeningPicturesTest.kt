package me.ash.reader.brief.splash

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import me.ash.reader.R
import me.ash.reader.brief.feeds.NewSinceRefresh
import me.ash.reader.brief.looks.EinkEdition
import me.ash.reader.brief.looks.StartStyle
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.DesignStyle
import me.ash.reader.ui.ext.currentAccountId
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.math.abs

/**
 * Lede (owner, 26 Dec): Classic's and Expressive's openings "By style" grow out of the launch page's icon. Drawn here
 * frame by frame: the first frame is the launch page itself, and nothing jumps where one drawing hands over to another.
 * The window is an even number of pixels wide, as phones are, so that the launch page's icon stands on whole pixels.
 * With LEDE_FRAMES set to a folder it also writes film strips there, to be looked at.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], application = android.app.Application::class, qualifiers = "w406dp-h880dp-xxhdpi")
class OpeningPicturesTest {
    @get:Rule val compose = createComposeRule()
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private var topics: Int? = null

    private var style by mutableStateOf(StartStyle.Classic)
    private var dark by mutableStateOf(false)
    private var at by mutableStateOf<Float?>(null) // null: the launch page itself

    @Before fun set() {
        topics = EinkEdition.topics
        EinkEdition.topics = 8
        NewSinceRefresh.set(context, context.currentAccountId, 12)
        BriefStyle.setPaper(context, false)
        BriefStyle.setDesign(context, DesignStyle.Expressive)
        compose.setContent {
            MaterialTheme(if (dark) darkColorScheme() else lightColorScheme()) {
                val ms = at
                if (ms != null) StyleOpening(style, OpeningKind.Style, {}, play = OpeningPlay.Still, moment = ms)
                else Box(Modifier.fillMaxSize().background(if (dark) Color(0xFF0A1A3A) else Color(0xFFF3F6FB)), contentAlignment = Alignment.Center) {
                    Image(painterResource(if (dark) R.drawable.lede_splash_icon_dark else R.drawable.lede_splash_icon_light), null, Modifier.size(288.dp))
                }
            }
        }
    }

    @After fun putBack() { EinkEdition.topics = topics }

    private fun frame(ms: Float?): ImageBitmap {
        compose.runOnIdle { at = ms }
        compose.waitForIdle()
        return compose.onRoot().captureToImage()
    }

    private fun pixels(image: ImageBitmap): IntArray = image.asAndroidBitmap().copy(Bitmap.Config.ARGB_8888, false).let { b ->
        IntArray(b.width * b.height).also { b.getPixels(it, 0, b.width, 0, 0, b.width, b.height) }
    }

    /** With LEDE_FRAMES set: [a], [b] and where they differ, side by side, to be looked at. */
    private fun show(name: String, a: IntArray, b: IntArray) {
        val to = System.getenv("LEDE_FRAMES")?.takeIf { it.isNotBlank() }?.let(::File) ?: return
        val w = 406 * 3; val h = a.size / w
        val sheet = Bitmap.createBitmap(w * 3, h, Bitmap.Config.ARGB_8888)
        sheet.setPixels(a, 0, w, 0, 0, w, h)
        sheet.setPixels(b, 0, w, w, 0, w, h)
        sheet.setPixels(IntArray(a.size) { i ->
            val p = a[i]; val q = b[i]
            val d = maxOf(abs((p shr 16 and 255) - (q shr 16 and 255)), abs((p shr 8 and 255) - (q shr 8 and 255)), abs((p and 255) - (q and 255)))
            (255 shl 24) or (d shl 16) or (d shl 8) or d
        }, 0, w, w * 2, 0, w, h)
        to.mkdirs()
        File(to, "$name.png").outputStream().use { sheet.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    /** The share of pixels (in ten thousands) that differ by more than [by] of 255 in a colour. */
    private fun differ(a: IntArray, b: IntArray, by: Int): Float {
        var n = 0
        for (i in a.indices) {
            val p = a[i]; val q = b[i]
            if (abs((p shr 16 and 255) - (q shr 16 and 255)) > by || abs((p shr 8 and 255) - (q shr 8 and 255)) > by || abs((p and 255) - (q and 255)) > by) n++
        }
        return n * 10000f / a.size
    }

    @Test fun theFirstFrame_isTheLaunchPage() {
        val wrong = mutableListOf<String>()
        for (night in listOf(false, true)) {
            compose.runOnIdle { dark = night }
            val launch = pixels(frame(null))
            for (s in listOf(StartStyle.Classic, StartStyle.Expressive)) {
                compose.runOnIdle { style = s }
                val first = pixels(frame(0f))
                val off = differ(launch, first, 40)
                show("first-${s.name}-${if (night) "dark" else "light"}", launch, first)
                println("FIRST ${s.name} dark=$night: ${differ(launch, first, 12)} over 12, $off over 40, of 10000")
                if (off >= 6f) wrong += "$s, dark $night: $off of 10000 pixels are not the launch page's"
            }
        }
        assertEquals(emptyList<String>(), wrong)
    }

    @Test fun nothingJumps_whereTheIconsPartsHandOver() {
        val wrong = mutableListOf<String>()
        for ((s, seam) in listOf(StartStyle.Classic to QuietIcon.HOME, StartStyle.Expressive to PARTS_WHOLE * 1000f)) for (night in listOf(false, true)) {
            compose.runOnIdle { style = s; dark = night }
            val before = pixels(frame(seam - .5f)); val after = pixels(frame(seam + .5f))
            val off = differ(before, after, 24)
            show("seam-${s.name}-${if (night) "dark" else "light"}", before, after)
            println("SEAM ${s.name} dark=$night: $off of 10000")
            if (off >= 5f) wrong += "$s, dark $night: $off of 10000 pixels jump"
        }
        assertEquals(emptyList<String>(), wrong)
    }

    @Test fun strips() {
        val to = System.getenv("LEDE_FRAMES")?.takeIf { it.isNotBlank() }?.let(::File) ?: return
        to.mkdirs()
        val times = mapOf(
            StartStyle.Classic to listOf(0f, 160f, 280f, 400f, 520f, 640f, 760f, 880f, 1000f, 1120f, 1240f, 1400f, 1600f, 2050f, 3700f, 4300f, 4600f),
            StartStyle.Expressive to listOf(0f, 120f, 200f, 280f, 360f, 440f, 520f, 600f, 700f, 800f, 900f, 1000f, 1160f, 1500f, 2100f, 3500f, 4200f),
        )
        for ((s, list) in times) for (night in listOf(false, true)) {
            compose.runOnIdle { style = s; dark = night }
            val shots = list.map { frame(it).asAndroidBitmap().copy(Bitmap.Config.ARGB_8888, false).let { b -> Bitmap.createScaledBitmap(b, b.width / 3, b.height / 3, true).also { b.recycle() } } }
            val w = shots[0].width; val h = shots[0].height
            val sheet = Bitmap.createBitmap((w + 8) * shots.size, h, Bitmap.Config.ARGB_8888)
            val c = Canvas(sheet).apply { drawColor(0xFF888888.toInt()) }
            shots.forEachIndexed { i, b -> c.drawBitmap(b, (w + 8f) * i, 0f, null) }
            File(to, "${s.name}-${if (night) "dark" else "light"}.png").outputStream().use { sheet.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }
}
