package me.ash.reader.brief.accounts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Lede (audit, 24 Dec, SEC-04): when the account form warns that a login would travel unencrypted. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class HttpLoginRiskTest {
    @Test fun https_orNothingTypedYet_saysNothing() {
        assertNull(HttpLoginRisk.of("https://rss.example.org/api/fever.php"))
        assertNull(HttpLoginRisk.of(""))
        assertNull(HttpLoginRisk.of("rss.example.org"))
        assertNull(HttpLoginRisk.of("htt"))
    }

    @Test fun httpOnTheInternet_isTheStrongWarning() {
        assertEquals(HttpLoginRisk.Open, HttpLoginRisk.of("http://rss.example.org/api/fever.php"))
        assertEquals(HttpLoginRisk.Open, HttpLoginRisk.of("  HTTP://Rss.Example.org  "))
    }

    @Test fun httpAtHome_isTheQuietOne() {
        assertEquals(HttpLoginRisk.Home, HttpLoginRisk.of("http://192.168.1.20:8080/api/greader.php"))
        assertEquals(HttpLoginRisk.Home, HttpLoginRisk.of("http://localhost/fever"))
    }
}
