package me.ash.reader.brief.sync

import android.content.Context
import android.util.Log
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.NetworkType
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import java.util.concurrent.TimeUnit
import me.ash.reader.domain.model.account.Account
import me.ash.reader.domain.model.account.AccountType
import me.ash.reader.domain.service.SyncWorker
import me.ash.reader.infrastructure.preference.SyncIntervalPreference
import me.ash.reader.infrastructure.preference.SyncOnlyOnWiFiPreference
import me.ash.reader.infrastructure.preference.SyncOnlyWhenChargingPreference
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Lede (audit, 24 Dec, TEST-01): how the background refresh is scheduled. Android's own job system is asked for
 * the job afterwards, so this checks what was really handed over: how often, on which network, whether only
 * while charging, and that a change of settings replaces the job instead of adding a second one.
 * The refresh itself (fetching feeds) is not run here.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class RefreshScheduleTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    private fun workManager(): WorkManager {
        if (!WorkManager.isInitialized()) WorkManager.initialize(context, Configuration.Builder().setMinimumLoggingLevel(Log.ERROR).build())
        return WorkManager.getInstance(context)
    }

    // The choices are looked up through their lists, never named directly (`SyncOnlyOnWiFiPreference.Off`): in this
    // inherited code, naming one before its list has been read leaves the list's default empty for the whole run.
    private fun account(minutes: Long, wifiOnly: Boolean, chargingOnly: Boolean) = Account(
        id = 7, name = "test", type = AccountType.Local,
        syncInterval = SyncIntervalPreference.values.first { it.value == minutes },
        syncOnlyOnWiFi = SyncOnlyOnWiFiPreference.values.first { it.value == wifiOnly },
        syncOnlyWhenCharging = SyncOnlyWhenChargingPreference.values.first { it.value == chargingOnly },
    )

    private fun periodic(wm: WorkManager): List<WorkInfo> =
        wm.getWorkInfosByTag(SyncWorker.PERIODIC_WORK_TAG).get(20, TimeUnit.SECONDS).filter { !it.state.isFinished }

    @Test fun theRefreshJob_followsTheAccountsSettings_andIsReplacedNotDoubled() {
        val wm = workManager()
        wm.cancelAllWork().result.get(20, TimeUnit.SECONDS)

        SyncWorker.enqueuePeriodicWork(account(60, wifiOnly = true, chargingOnly = false), wm)
        var jobs = periodic(wm)
        assertEquals(1, jobs.size)
        assertEquals(WorkInfo.State.ENQUEUED, jobs[0].state)
        assertTrue(SyncWorker.SYNC_TAG in jobs[0].tags)
        assertEquals(NetworkType.UNMETERED, jobs[0].constraints.requiredNetworkType)
        assertFalse(jobs[0].constraints.requiresCharging())
        assertEquals(60 * 60_000L, jobs[0].periodicityInfo?.repeatIntervalMillis)
        assertEquals(60 * 60_000L, jobs[0].initialDelayMillis) // the first run waits one interval; a start refresh is separate

        // The owner changes the settings: any network, only while charging, every 3 hours.
        SyncWorker.enqueuePeriodicWork(account(180, wifiOnly = false, chargingOnly = true), wm)
        jobs = periodic(wm)
        assertEquals("one refresh job, not two", 1, jobs.size)
        assertEquals(NetworkType.CONNECTED, jobs[0].constraints.requiredNetworkType)
        assertTrue(jobs[0].constraints.requiresCharging())
        assertEquals(3 * 60 * 60_000L, jobs[0].periodicityInfo?.repeatIntervalMillis)

        SyncWorker.cancelPeriodicWork(wm)
        assertEquals(0, periodic(wm).size)
        wm.cancelAllWork().result.get(20, TimeUnit.SECONDS) // leave nothing running under the tests that follow
    }

    @Test fun refreshNow_isOneJob_howeverOftenItIsAsked() {
        val wm = workManager()
        wm.cancelAllWork().result.get(20, TimeUnit.SECONDS)
        repeat(3) { SyncWorker.enqueueOneTimeWork(wm, workDataOf("accountId" to 7)) }
        val jobs = wm.getWorkInfosByTag(SyncWorker.ONETIME_WORK_TAG).get(20, TimeUnit.SECONDS).filter { SyncWorker.SYNC_TAG in it.tags }
        // Each new ask replaces the one before, so one job is left, not three.
        assertEquals(1, jobs.size)
        wm.cancelAllWork().result.get(20, TimeUnit.SECONDS) // leave nothing running under the tests that follow
    }
}
