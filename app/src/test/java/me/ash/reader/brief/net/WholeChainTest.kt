package me.ash.reader.brief.net

import java.io.ByteArrayInputStream
import java.security.KeyStore
import java.security.cert.CertificateException
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.util.Base64
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509ExtendedTrustManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

/**
 * Lede (25 Dec): a site whose server leaves out a certificate opens, and nothing else does. The certificates are made up,
 * good for a hundred years: Known root > Upper > Middle > notices.example.org, and a second family nobody knows.
 */
class WholeChainTest {
    private val asked = mutableListOf<String>()
    private val shelf = mutableMapOf(
        "http://ca.example.org/middle.crt" to bytes(MIDDLE), "http://ca.example.org/upper.crt" to bytes(UPPER), "http://ca.example.org/root.crt" to bytes(ROOT),
        "http://ca.example.org/odd.crt" to bytes(ODD), "http://ca.example.org/stranger.crt" to bytes(STRANGER), "http://ca.example.org/site.crt" to bytes(SITE),
    )

    /** A phone that knows one authority. */
    private val phone = TrustManagerFactory.getInstance("PKIX").apply {
        init(KeyStore.getInstance(KeyStore.getDefaultType()).apply { load(null); setCertificateEntry("root", certificate(ROOT)) })
    }.trustManagers.filterIsInstance<X509ExtendedTrustManager>().single()

    private val trust = WholeChain(phone) { address -> asked += address; shelf[address] }

    private fun open(vararg sent: String) = trust.checkServerTrusted(sent.map(::certificate).toTypedArray(), "ECDHE_ECDSA")

    private fun refused(vararg sent: String) { assertThrows(CertificateException::class.java) { open(*sent) } }

    @Test fun theUsualSite_isCheckedAsBefore_andNothingIsAskedFor() {
        open(SITE, MIDDLE, UPPER)
        assertEquals(emptyList<String>(), asked)
    }

    @Test fun aSiteThatSendsOnlyItsOwn_opens() {
        open(SITE)
        assertEquals(listOf("http://ca.example.org/middle.crt", "http://ca.example.org/upper.crt"), asked)
        open(SITE)
        assertEquals("What was found is kept", 2, asked.size)
    }

    @Test fun aSiteThatLeavesOutTheUpperOne_opens() {
        open(SITE, MIDDLE)
        assertEquals(listOf("http://ca.example.org/upper.crt"), asked)
    }

    @Test fun withoutTheMissingOne_theSiteStaysClosed() {
        shelf.clear()
        refused(SITE)
    }

    @Test fun aCertificateThatOnlyHasTheRightName_vouchesForNothing() {
        shelf["http://ca.example.org/middle.crt"] = bytes(IMPOSTER)
        refused(SITE)
        shelf["http://ca.example.org/middle.crt"] = "<html>Not found</html>".toByteArray()
        refused(SITE)
    }

    @Test fun aWholeChainToAnAuthorityNobodyKnows_isStillRefused() {
        refused(ODDSITE)
        refused(ODDSITE, ODD, STRANGER)
        refused(STRANGER)
    }

    @Test fun anOrdinarySitesCertificate_cannotVouchForAnother() = refused(FAKESITE)

    @Test fun whereTheIssuerIs_isReadFromTheCertificate() {
        assertEquals("http://ca.example.org/middle.crt", WholeChain.addressOfIssuer(certificate(SITE)))
        assertEquals(null, WholeChain.addressOfIssuer(certificate(ROOT)))
    }

    private companion object {
        fun bytes(said: String): ByteArray = Base64.getDecoder().decode(said)
        fun certificate(said: String) = CertificateFactory.getInstance("X.509").generateCertificate(ByteArrayInputStream(bytes(said))) as X509Certificate

        private const val ROOT =
            "MIIBmTCCAT6gAwIBAgIUetPZu6eeN4NLTMBvI0afsy8TptAwCgYIKoZIzj0EAwIwKTESMBAGA1UECgwJTGVkZSB0ZXN0MRMwEQYDVQQDDApLbm93biByb290MCAXDTI2MTIyNTExMzQzOFoYDzIxMjYxMjAxMTEzNDM4WjApMRIwEAYDVQQKDAlMZWRlIHRlc3QxEzARBgNVBAMMCktub3duIHJvb3QwWTATBgcqhkjOPQIBBggqhkjOPQMBBwNCAATfDlcz400mM25oiT5ZTKLa4jcfejFnYBsle8x6RU+he2OOq5bt4NQ2dctCwn4D1GMNhyV/5u8YR/pJOaHXg+b4o0IwQDAdBgNVHQ4EFgQU+PAWu3NaoK8il+0+EBoHmzaBC2UwDwYDVR0TAQH/BAUwAwEB/zAOBgNVHQ8BAf8EBAMCAQYwCgYIKoZIzj0EAwIDSQAwRgIhAKdwGbDZ4iH5G1RvLsb6ajCAZeGQiWKzaW5iL6JCHTEpAiEAuqbalZPLFakE0Ploiob/8zlGI2DTYwOVpQjpLmAQBUo="
        private const val UPPER =
            "MIIBrzCCAVagAwIBAgIUZIPFtlhdXiehPGUhpLAYm0m9bCkwCgYIKoZIzj0EAwIwKTESMBAGA1UECgwJTGVkZSB0ZXN0MRMwEQYDVQQDDApLbm93biByb290MCAXDTI2MTIyNTExMzQzOVoYDzIxMjYxMjAxMTEzNDM5WjAkMRIwEAYDVQQKDAlMZWRlIHRlc3QxDjAMBgNVBAMMBVVwcGVyMFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAEwxrkskyVXCBfa8C1eTWcCxCRckOcWDB4n4H+pz2DzmaZi/XPqJnrjtnqUOonOzyUiGoakO56EfVeSzQn0FZPCaNfMF0wDwYDVR0TAQH/BAUwAwEB/zAOBgNVHQ8BAf8EBAMCAQYwOgYIKwYBBQUHAQEELjAsMCoGCCsGAQUFBzAChh5odHRwOi8vY2EuZXhhbXBsZS5vcmcvcm9vdC5jcnQwCgYIKoZIzj0EAwIDRwAwRAIgS2lYS8hGSCkK6XFx/K46XWZo3cnf2OJ+rhvxyz5g0OICICBePy0zTR7AgFzIXr9/rK+ZP6Vz9VL2hJXUwU4QSBK8"
        private const val MIDDLE =
            "MIIBrTCCAVOgAwIBAgIUND/8KPLP5hp5mYZBUPVnI0jWCd4wCgYIKoZIzj0EAwIwJDESMBAGA1UECgwJTGVkZSB0ZXN0MQ4wDAYDVQQDDAVVcHBlcjAgFw0yNjEyMjUxMTM0MzlaGA8yMTI2MTIwMTExMzQzOVowJTESMBAGA1UECgwJTGVkZSB0ZXN0MQ8wDQYDVQQDDAZNaWRkbGUwWTATBgcqhkjOPQIBBggqhkjOPQMBBwNCAASwIaMCgJbu+qYMdysYk4qqit10tDMS7MLbeFWw1MZuGHInHlihBoekmF15YA14TIr6OJtUJWsgTHRltxhKyJRwo2AwXjAPBgNVHRMBAf8EBTADAQH/MA4GA1UdDwEB/wQEAwIBBjA7BggrBgEFBQcBAQQvMC0wKwYIKwYBBQUHMAKGH2h0dHA6Ly9jYS5leGFtcGxlLm9yZy91cHBlci5jcnQwCgYIKoZIzj0EAwIDSAAwRQIgTNqu3IL4x3zHkzBOgoYXlLFp1q3eZsnHe7oRHUNc2CkCIQDGb4Dh6PFRKlmeK/xurRaZR14v0JE7Ez8ZoVQCzpErjQ=="
        private const val SITE =
            "MIICFzCCAbygAwIBAgIUCf5tMUaIJU3DLYOl5dV9liQi5lQwCgYIKoZIzj0EAwIwJTESMBAGA1UECgwJTGVkZSB0ZXN0MQ8wDQYDVQQDDAZNaWRkbGUwIBcNMjYxMjI1MTEzNDM5WhgPMjEyNjEyMDExMTM0MzlaMDIxEjAQBgNVBAoMCUxlZGUgdGVzdDEcMBoGA1UEAwwTbm90aWNlcy5leGFtcGxlLm9yZzBZMBMGByqGSM49AgEGCCqGSM49AwEHA0IABHKYk8atZCncZyDBN5aKy25hP8kG+CQFsDkFeGZfatnnrWUcvU+N23E/KU4C2TM1Db60y9Mvuo0VZbi5nWwwm+GjgbowgbcwDAYDVR0TAQH/BAIwADAOBgNVHQ8BAf8EBAMCB4AwEwYDVR0lBAwwCgYIKwYBBQUHAwEwHgYDVR0RBBcwFYITbm90aWNlcy5leGFtcGxlLm9yZzBiBggrBgEFBQcBAQRWMFQwJAYIKwYBBQUHMAGGGGh0dHA6Ly9vY3NwLmV4YW1wbGUub3JnLzAsBggrBgEFBQcwAoYgaHR0cDovL2NhLmV4YW1wbGUub3JnL21pZGRsZS5jcnQwCgYIKoZIzj0EAwIDSQAwRgIhAIE1vVWI5xSEWGZMzXzGkRsH71p6E4ozFYsj8n320r6pAiEA9yG/k3HqoFgOHvDv42H3v4sF0eXaHNC0koB3klRkR8c="
        private const val IMPOSTER =
            "MIIBdzCCAR2gAwIBAgIUe4sXpcMtvp/wIO6qZEPKkH9xBxcwCgYIKoZIzj0EAwIwKzESMBAGA1UECgwJTGVkZSB0ZXN0MRUwEwYDVQQDDAxVbmtub3duIHJvb3QwIBcNMjYxMjI1MTEzNDQwWhgPMjEyNjEyMDExMTM0NDBaMCUxEjAQBgNVBAoMCUxlZGUgdGVzdDEPMA0GA1UEAwwGTWlkZGxlMFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAEB36iyiP41/seghbD+Duz9ZyJxtfbyBQ5jRGXIhqSQHiycdc+3ELXzYsrleudpN+Xh9U81CQiVb/jb237yXmIsqMjMCEwDwYDVR0TAQH/BAUwAwEB/zAOBgNVHQ8BAf8EBAMCAQYwCgYIKoZIzj0EAwIDSAAwRQIhAKTZ0UbRY5XcHQmf6NAcOh4uZ5nwNHzySzdCAS/tAEFKAiAYW/oOkfX1ohyCi9FxNC/k72cKY75Kwq69Ac8Qve224A=="
        private const val STRANGER =
            "MIIBnDCCAUKgAwIBAgIURgqU8mfb7yZXU47mnw76ab7A/ZswCgYIKoZIzj0EAwIwKzESMBAGA1UECgwJTGVkZSB0ZXN0MRUwEwYDVQQDDAxVbmtub3duIHJvb3QwIBcNMjYxMjI1MTEzNDM4WhgPMjEyNjEyMDExMTM0MzhaMCsxEjAQBgNVBAoMCUxlZGUgdGVzdDEVMBMGA1UEAwwMVW5rbm93biByb290MFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAEVO6wpmd8c7+G8k8dc25RpPxVizXa8ijfQ1ksys44S1ehwmEX+myinlVgYpl+PUUqi17Nx8Y/I8yySla4A6O7EKNCMEAwHQYDVR0OBBYEFH5cF84HEOUj92moC7Yw1mVXD1wVMA8GA1UdEwEB/wQFMAMBAf8wDgYDVR0PAQH/BAQDAgEGMAoGCCqGSM49BAMCA0gAMEUCICuISAqxMOK/7POtkMGFgfH7Vber0iePZndU5PvS77spAiEAsWUpshtxPUZbE6+uKotSfIimfFaEjfESC8B/k0S/vbE="
        private const val ODD =
            "MIIBszCCAVqgAwIBAgIUe4sXpcMtvp/wIO6qZEPKkH9xBxgwCgYIKoZIzj0EAwIwKzESMBAGA1UECgwJTGVkZSB0ZXN0MRUwEwYDVQQDDAxVbmtub3duIHJvb3QwIBcNMjYxMjI1MTEzNDQwWhgPMjEyNjEyMDExMTM0NDBaMCIxEjAQBgNVBAoMCUxlZGUgdGVzdDEMMAoGA1UEAwwDT2RkMFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAEdP1ssSu70RC3YSwu3ML3Ov/fR1IN/uElLPiM8wcAptzVRsYgXX0+m21i46G6uaNyZivEGEg+FyYOBb3y+g/uxaNjMGEwDwYDVR0TAQH/BAUwAwEB/zAOBgNVHQ8BAf8EBAMCAQYwPgYIKwYBBQUHAQEEMjAwMC4GCCsGAQUFBzAChiJodHRwOi8vY2EuZXhhbXBsZS5vcmcvc3RyYW5nZXIuY3J0MAoGCCqGSM49BAMCA0cAMEQCIAt1kj6a/72Dtl64NdzUVzYLulWg4VchiTlwzTShxi03AiAOd+naPvB2DUD3irgOqwZAg63C35jQH/ntwBlyxyWDOw=="
        private const val ODDSITE =
            "MIIB6TCCAZCgAwIBAgIUO8Lkg4SGl6Z8bNCB/ozZkiFjPfQwCgYIKoZIzj0EAwIwIjESMBAGA1UECgwJTGVkZSB0ZXN0MQwwCgYDVQQDDANPZGQwIBcNMjYxMjI1MTEzNDQxWhgPMjEyNjEyMDExMTM0NDFaMDIxEjAQBgNVBAoMCUxlZGUgdGVzdDEcMBoGA1UEAwwTbm90aWNlcy5leGFtcGxlLm9yZzBZMBMGByqGSM49AgEGCCqGSM49AwEHA0IABGlCd7+hDck4mJlcZhx7Db/XR41NaUqGGHccUkvHNllkU4ygCZzSlCgmN5GlQ338kCh2EPrJU6tO4A2rVS0WuMKjgZEwgY4wDAYDVR0TAQH/BAIwADAOBgNVHQ8BAf8EBAMCB4AwEwYDVR0lBAwwCgYIKwYBBQUHAwEwHgYDVR0RBBcwFYITbm90aWNlcy5leGFtcGxlLm9yZzA5BggrBgEFBQcBAQQtMCswKQYIKwYBBQUHMAKGHWh0dHA6Ly9jYS5leGFtcGxlLm9yZy9vZGQuY3J0MAoGCCqGSM49BAMCA0cAMEQCIBJduPeiHsmIdcCcklG54/o0C0AU6ZHPh6PkAiDJ0HLzAiA+jmMy37r+O6mRS0dxPNZ1O9RnovQp5hUgsBxBOIZbuA=="
        private const val FAKESITE =
            "MIIB+jCCAaGgAwIBAgIUBiuQY7DZ19ooqgzIfpLZ8xS7WCkwCgYIKoZIzj0EAwIwMjESMBAGA1UECgwJTGVkZSB0ZXN0MRwwGgYDVQQDDBNub3RpY2VzLmV4YW1wbGUub3JnMCAXDTI2MTIyNTExMzQ0MVoYDzIxMjYxMjAxMTEzNDQxWjAyMRIwEAYDVQQKDAlMZWRlIHRlc3QxHDAaBgNVBAMME25vdGljZXMuZXhhbXBsZS5vcmcwWTATBgcqhkjOPQIBBggqhkjOPQMBBwNCAAQuGwpGafw8mcHWWoCNHhWlR76kktVVBQ9+z0QXE3Y0FFbs3y39aEozKvq+5gjMvVFoDjC5wrWB6YEX5aymW44go4GSMIGPMAwGA1UdEwEB/wQCMAAwDgYDVR0PAQH/BAQDAgeAMBMGA1UdJQQMMAoGCCsGAQUFBwMBMB4GA1UdEQQXMBWCE25vdGljZXMuZXhhbXBsZS5vcmcwOgYIKwYBBQUHAQEELjAsMCoGCCsGAQUFBzAChh5odHRwOi8vY2EuZXhhbXBsZS5vcmcvc2l0ZS5jcnQwCgYIKoZIzj0EAwIDRwAwRAIgE3LGHFP0fJIrWVqqtje2KRVLD+645Garq+YtihMC/xcCIDlmjfV7DAsCSg0xx7P8BFK0/TpEjBKEOo7LPwXnrKcw"
    }
}
