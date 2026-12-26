package me.ash.reader.infrastructure.di

import android.util.Log
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import javax.inject.Singleton

/**
 * [CoroutineScope] for the application consisting of [SupervisorJob]
 * and [DefaultDispatcher] context.
 */
@Module
@InstallIn(SingletonComponent::class)
object CoroutineScopeModule {

    @Provides
    @Singleton
    @ApplicationScope
    fun provideCoroutineScope(
        @DefaultDispatcher defaultDispatcher: CoroutineDispatcher,
    ): CoroutineScope = CoroutineScope(SupervisorJob() + defaultDispatcher + backgroundFaults)

    /**
     * Lede (audit, 26 Dec, F07 and F08): work that goes on in the background and fails used to close the app: renaming a feed
     * of a server account without a connection did. Such a failure is written to the log and that piece of work ends; the
     * places a reader starts work from say what went wrong themselves. The program's own breakdowns (out of memory, a
     * part that is missing) still close the app as before: going on after one would not be safe.
     */
    internal val backgroundFaults = CoroutineExceptionHandler { _, fault ->
        if (fault is Exception) Log.e("RLog", "background work failed", fault)
        else Thread.currentThread().let { t -> (t.uncaughtExceptionHandler ?: Thread.getDefaultUncaughtExceptionHandler())?.uncaughtException(t, fault) }
    }
}
