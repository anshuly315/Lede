package me.ash.reader.brief.motion

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import me.ash.reader.brief.ui.LedeHaptics

/**
 * Lede (9 Dec, #39): the last thing you did to a story in a list (marked it read or unread, starred
 * or unstarred it), kept for a little while so a shake can undo it.
 */
object UndoLast {
    private var label: String? = null
    private var undo: (() -> Unit)? = null
    private var at = 0L

    fun set(label: String, undo: () -> Unit) {
        this.label = label; this.undo = undo; at = SystemClock.uptimeMillis()
    }

    /** Undoes it if it was done in the last 30 seconds. */
    fun run(): Boolean {
        val u = undo ?: return false
        if (SystemClock.uptimeMillis() - at > 30_000) { undo = null; return false }
        undo = null
        u()
        LedeHaptics.confirm()
        LedeToast.show("Undone: ${label.orEmpty()}", false)
        return true
    }
}

/**
 * #39 Shake to undo (Advanced settings → Motion, off by default). The shake is found the way Square's
 * seismic (Apache-2.0) finds it: the accelerometer's samples over the last half second, and a shake
 * when at least three quarters of them (and at least four) are accelerating harder than 13 m/s²
 * (seismic's SENSITIVITY_LIGHT; its window is 0.25 to 0.5 s). Listens only while the app is in front.
 */
@Composable
fun ShakeToUndo() {
    if (!MotionExtras.shakeUndo) return
    val context = LocalContext.current.applicationContext
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val times = ArrayDeque<Long>()
        val hard = ArrayDeque<Boolean>()
        var lastShake = 0L
        val listener = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                val (x, y, z) = Triple(e.values[0], e.values[1], e.values[2])
                val accelerating = (x * x + y * y + z * z) > 13f * 13f
                val now = e.timestamp / 1_000_000L
                times.addLast(now); hard.addLast(accelerating)
                while (times.isNotEmpty() && now - times.first() > 500) { times.removeFirst(); hard.removeFirst() }
                val span = if (times.isEmpty()) 0 else now - times.first()
                val count = hard.size
                val yes = hard.count { it }
                if (span >= 250 && count >= 4 && yes * 4 >= count * 3) {
                    times.clear(); hard.clear()
                    val t = SystemClock.uptimeMillis()
                    if (t - lastShake > 1500) { lastShake = t; UndoLast.run() }
                }
            }
            override fun onAccuracyChanged(s: Sensor?, a: Int) {}
        }
        fun start() { if (sensor != null) sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME) }
        fun stop() { sm?.unregisterListener(listener) }
        val obs = LifecycleEventObserver { _, ev ->
            when (ev) {
                Lifecycle.Event.ON_RESUME -> start()
                Lifecycle.Event.ON_PAUSE -> stop()
                else -> {}
            }
        }
        owner.lifecycle.addObserver(obs)
        if (owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) start()
        onDispose { owner.lifecycle.removeObserver(obs); stop() }
    }
}
