package me.ash.reader.infrastructure.android

import android.content.Context
import android.util.Log
import java.io.File // Brief You
import java.lang.Thread.UncaughtExceptionHandler

/**
 * The uncaught exception handler for the application.
 *
 * Brief You (Lede, from Brief You 9d8e623): Read You's handler only started its report screen and then
 * returned, so a crash on the main thread ended that thread but not the app: the window stayed, froze,
 * and Android reported "not responding" five seconds later with nothing about the real error. This one
 * keeps the trace in a file (last-crash.txt, in the app's files) and then hands the crash on to
 * Android's own handler, so the app closes at once and the crash report carries the real exception.
 */
class CrashHandler(private val context: Context) : UncaughtExceptionHandler {

    private val previous: UncaughtExceptionHandler? = Thread.getDefaultUncaughtExceptionHandler() // Brief You

    init {
        Thread.setDefaultUncaughtExceptionHandler(this)
    }

    override fun uncaughtException(thread: Thread, throwable: Throwable) { // Brief You
        Log.e("RLog", "uncaughtException on ${thread.name}", throwable) // Brief You
        runCatching { // Brief You
            File(context.filesDir, "last-crash.txt").writeText("${thread.name}\n${throwable.stackTraceToString()}") // Brief You
        } // Brief You
        previous?.uncaughtException(thread, throwable) // Brief You
    }
}
