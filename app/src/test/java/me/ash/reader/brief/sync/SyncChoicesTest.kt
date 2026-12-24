package me.ash.reader.brief.sync

import java.io.File
import java.net.URLClassLoader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Lede (owner, 24 Dec: "Fix it"): the three refresh choices (Wi-Fi only, charging only, how often) kept their
 * list and their default in fields that were filled while the class loaded. Code that named one value first
 * (`SyncOnlyOnWiFiPreference.Off`) made the classes load in the other order, and the default or an entry of the
 * list stayed empty for as long as the app ran; the next account built then stopped the app. Nothing in the app
 * names a value first today (a test did, and eight others failed after it).
 *
 * Each case loads the classes afresh, names one value first, then asks for the default and the list.
 */
class SyncChoicesTest {
    private val choices = mapOf(
        "SyncOnlyOnWiFiPreference" to listOf("On", "Off"),
        "SyncOnlyWhenChargingPreference" to listOf("On", "Off"),
        "SyncIntervalPreference" to listOf(
            "Manually", "Every15Minutes", "Every30Minutes", "Every1Hour", "Every2Hours", "Every3Hours", "Every6Hours", "Every12Hours", "Every1Day",
        ),
    )

    /** A class loader that has not loaded the app's classes yet, over the same files as this test run. */
    private fun fresh(): ClassLoader {
        val path = System.getProperty("java.class.path").split(File.pathSeparator).filter { it.isNotBlank() }.map { File(it).toURI().toURL() }
        val own = listOf(
            me.ash.reader.infrastructure.preference.SyncIntervalPreference::class.java,
            Unit::class.java,
            androidx.work.PeriodicWorkRequest::class.java,
            android.content.Context::class.java,
        ).mapNotNull { it.protectionDomain?.codeSource?.location }
        return URLClassLoader((path + own).distinct().toTypedArray(), ClassLoader.getSystemClassLoader().parent) // the JDK alone, so the app's classes load anew
    }

    @Test fun whicheverValueIsNamedFirst_thereIsADefault_andTheListIsWhole() {
        for ((name, values) in choices) for (first in values) {
            val loader = fresh()
            val base = "me.ash.reader.infrastructure.preference.$name"
            Class.forName("$base\$$first", true, loader) // what naming that value first does
            val companion = Class.forName(base, true, loader).getField("Companion").get(null)
            val default = companion.javaClass.getMethod("getDefault").invoke(companion)
            val list = companion.javaClass.getMethod("getValues").invoke(companion) as List<*>
            assertNotNull("$name has no default after $first was named first", default)
            assertEquals("$name's list after $first was named first", values.size, list.size)
            assertTrue("$name's list has an empty entry after $first was named first", list.none { it == null })
            assertEquals("$name's list is in its order", values, list.map { it!!.javaClass.simpleName })
        }
    }
}
