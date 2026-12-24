package me.ash.reader.brief.motion

import android.annotation.SuppressLint
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.animation.core.animateFloat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.LedeMotion
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode

/**
 * Lede (9 Dec, #28, idea from YouXianMing's OffsetCell demo; Lede's own code): a list picture
 * slides a little inside its frame as the list scrolls: a picture near the bottom of the screen
 * shows more of its top, one near the top more of its bottom, so the list seems to have depth.
 * Put it after the picture's clip. Still with motion off and in E-ink.
 */
@Composable
fun Modifier.listParallax(): Modifier {
    if (LedeMotion.factor <= 0f || LedeMotion.still) return this
    val centre = remember { mutableFloatStateOf(Float.NaN) }
    val screenH = with(LocalDensity.current) { LocalConfiguration.current.screenHeightDp.dp.toPx() }
    return this
        .onGloballyPositioned { c -> centre.floatValue = c.positionInWindow().y + c.size.height / 2f }
        .graphicsLayer {
            val y = centre.floatValue
            if (y.isNaN()) return@graphicsLayer
            val f = (y / screenH - 0.5f).coerceIn(-0.5f, 0.5f) // -0.5 top … 0.5 bottom
            scaleX = 1.18f
            scaleY = 1.18f
            translationY = -f * size.height * 0.18f
        }
}

/**
 * Lede (9 Dec, #29, after TLMotionEffect by Javier Venegas, MIT, the iOS motion effect behind
 * YouXianMing's MotionEffect demo): a big picture shifts slightly against the way the phone tilts,
 * like looking through a window. TLMotionEffect's relative values (±[maxDp] on each axis) are
 * fed by the rotation sensor here. Off by default (Advanced settings → Motion → Tilt pictures);
 * the sensor is only listened to while a tilting picture is on screen.
 */
object Tilt {
    val x = mutableFloatStateOf(0f)
    val y = mutableFloatStateOf(0f)
    private var users = 0
    private var listener: SensorEventListener? = null
    private var base: FloatArray? = null

    @SuppressLint("NewApi")
    internal fun start(context: Context) {
        users++
        if (listener != null) return
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager ?: return
        val sensor = sm.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR) ?: sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) ?: return
        val m = FloatArray(9)
        val o = FloatArray(3)
        val l = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                SensorManager.getRotationMatrixFromVector(m, e.values)
                SensorManager.getOrientation(m, o)
                val b = base ?: o.copyOf().also { base = it }
                // Ease the resting angle toward how the phone is held, so only quick tilts show.
                b[1] += (o[1] - b[1]) * 0.02f
                b[2] += (o[2] - b[2]) * 0.02f
                x.floatValue = ((o[2] - b[2]) / 0.35f).coerceIn(-1f, 1f) // roll
                y.floatValue = ((o[1] - b[1]) / 0.35f).coerceIn(-1f, 1f) // pitch
            }
            override fun onAccuracyChanged(s: Sensor?, a: Int) {}
        }
        listener = l
        sm.registerListener(l, sensor, SensorManager.SENSOR_DELAY_UI)
    }

    internal fun stop(context: Context) {
        users = (users - 1).coerceAtLeast(0)
        if (users > 0) return
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        listener?.let { sm?.unregisterListener(it) }
        listener = null
        base = null
        x.floatValue = 0f; y.floatValue = 0f
    }
}

/** #29: the picture moves up to [maxDp] against the tilt (put it after the picture's clip). */
@Composable
fun Modifier.tiltWithPhone(maxDp: Int = 14): Modifier {
    if (!MotionExtras.tilt || LedeMotion.factor <= 0f || LedeMotion.still) return this
    val context = LocalContext.current.applicationContext
    DisposableEffect(Unit) {
        Tilt.start(context)
        onDispose { Tilt.stop(context) }
    }
    val max = with(LocalDensity.current) { maxDp.dp.toPx() }
    return graphicsLayer {
        val s = 1f + 2f * max / size.width.coerceAtLeast(1f) + 0.02f
        scaleX = s
        scaleY = s
        translationX = -Tilt.x.floatValue * max
        translationY = -Tilt.y.floatValue * max
    }
}

/**
 * Lede (9 Dec, #30, after JSAnimatedImagesView by Javier Soto, MIT, behind YouXianMing's LiveImage
 * demo): a big picture drifts slowly: it zooms in a little and pans across over 18 s, then back,
 * like a photo on television. Lede's pictures change by swiping, so the library's automatic switch
 * to the next picture is left out. Still with motion off and in E-ink. Put it after the clip.
 */
@Composable
fun Modifier.slowDrift(): Modifier {
    if (LedeMotion.factor <= 0f || LedeMotion.still) return this
    val t = androidx.compose.animation.core.rememberInfiniteTransition(label = "drift")
    val p = t.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            androidx.compose.animation.core.tween(18000, easing = LinearEasing),
            RepeatMode.Reverse,
        ),
        label = "drift",
    )
    return graphicsLayer {
        val v = p.value
        val s = 1.04f + 0.10f * v
        scaleX = s
        scaleY = s
        translationX = (v - 0.5f) * size.width * 0.06f
        translationY = (0.5f - v) * size.height * 0.04f
    }
}
