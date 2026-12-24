package me.ash.reader.brief.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import java.util.Calendar
import java.util.concurrent.TimeUnit
import me.ash.reader.brief.backup.ledePrefs

/** Lede (owner, 12 Dec): when notifications for new articles come. */
enum class AlertWhen(val label: String, val description: String) {
    Now("Right away", "One notification as new articles arrive"),
    Digest("Digest at set times", "One notification at the times below, with what came since the last one"),
    Watched("Only watched words", "Only articles whose titles have one of your watched words"),
}

/**
 * Lede (owner, 12 Dec, "Brief You ideas" phase 5): the Notifications page's WHEN choice and the
 * digest times. Prefs `lede_alerts`. The digest is posted by [DigestWorker], scheduled with
 * WorkManager (like the sync) for the next of the set times, and again after each post.
 */
object LedeAlerts {
    private const val PREFS = "lede_alerts"
    private const val KEY_WHEN = "when"
    private const val KEY_TIMES = "times"
    private const val WORK = "lede_digest"
    val DEFAULT_TIMES = listOf(8 * 60, 19 * 60) // 08:00 and 19:00, in minutes of the day

    private fun prefs(context: Context) = context.applicationContext.ledePrefs(PREFS)

    fun mode(context: Context): AlertWhen =
        AlertWhen.entries.firstOrNull { it.name == prefs(context).getString(KEY_WHEN, null) } ?: AlertWhen.Now

    fun setMode(context: Context, value: AlertWhen) {
        prefs(context).edit().putString(KEY_WHEN, value.name).apply()
        schedule(context)
    }

    /** The digest times, in minutes of the day, sorted. */
    fun times(context: Context): List<Int> =
        prefs(context).getString(KEY_TIMES, null)?.split(',')?.mapNotNull { it.toIntOrNull() }?.sorted()?.takeIf { it.isNotEmpty() }
            ?: DEFAULT_TIMES

    fun setTimes(context: Context, value: List<Int>) {
        prefs(context).edit().putString(KEY_TIMES, value.distinct().sorted().joinToString(",")).apply()
        schedule(context)
    }

    fun label(minutes: Int): String = "%02d:%02d".format(minutes / 60, minutes % 60)

    /** Schedules the next digest (Digest mode), or cancels it (the other modes). */
    fun schedule(context: Context, policy: ExistingWorkPolicy = ExistingWorkPolicy.REPLACE) {
        val wm = WorkManager.getInstance(context.applicationContext)
        if (mode(context) != AlertWhen.Digest) {
            wm.cancelUniqueWork(WORK)
            return
        }
        val now = Calendar.getInstance()
        val nowMin = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        val nextMin = times(context).firstOrNull { it > nowMin }
        val delayMin = if (nextMin != null) nextMin - nowMin else 24 * 60 - nowMin + times(context).first()
        val delayMs = delayMin * 60_000L - now.get(Calendar.SECOND) * 1000L
        wm.enqueueUniqueWork(
            WORK,
            policy,
            OneTimeWorkRequestBuilder<DigestWorker>().setInitialDelay(delayMs.coerceAtLeast(0L), TimeUnit.MILLISECONDS).build(),
        )
    }
}

@EntryPoint
@InstallIn(SingletonComponent::class)
interface DigestEntryPoint {
    fun notificationHelper(): NotificationHelper
}

/** Lede (12 Dec): posts the digest at one of the set times, then schedules the next. */
class DigestWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        EntryPointAccessors.fromApplication(applicationContext, DigestEntryPoint::class.java)
            .notificationHelper()
            .postScheduledDigest()
        LedeAlerts.schedule(applicationContext)
        return Result.success()
    }
}
