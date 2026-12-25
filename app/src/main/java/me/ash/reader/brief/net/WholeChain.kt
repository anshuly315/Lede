package me.ash.reader.brief.net

import android.annotation.SuppressLint
import android.net.http.X509TrustManagerExtensions
import androidx.annotation.Keep
import java.net.InetAddress
import java.net.Socket
import java.net.URL
import java.security.KeyStore
import java.security.cert.CertificateException
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.util.concurrent.ConcurrentHashMap
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLEngine
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509ExtendedTrustManager
import me.ash.reader.brief.app.LocalNetwork
import okhttp3.OkHttpClient
import okio.buffer
import okio.source

/**
 * Lede (owner, 25 Dec, following the notices of a site): some offices' servers send their own certificate without the
 * one that vouches for it (PGIMER, JIPMER, the Dental Council, NCERT: 6 of 173 sites tried), and Lede could open nothing
 * there: no list, no paper, no picture. A browser gets the missing one from the address written in the site's own
 * certificate, and so does this.
 *
 * What is trusted stays the phone's decision: the longer chain goes through the same check as any other ([phone]), and
 * one that doesn't lead to an authority the phone knows is refused as before.
 */
@SuppressLint("CustomX509TrustManager")
class WholeChain(
    private val phone: X509ExtendedTrustManager,
    private val fetch: (address: String) -> ByteArray? = ::download,
) : X509ExtendedTrustManager() {
    private val byName by lazy { X509TrustManagerExtensions(phone) }
    private val found = ConcurrentHashMap<String, X509Certificate>()

    override fun checkServerTrusted(chain: Array<X509Certificate>, authType: String, socket: Socket?) =
        whole(chain) { phone.checkServerTrusted(it, authType, socket) }

    override fun checkServerTrusted(chain: Array<X509Certificate>, authType: String, engine: SSLEngine?) =
        whole(chain) { phone.checkServerTrusted(it, authType, engine) }

    override fun checkServerTrusted(chain: Array<X509Certificate>, authType: String) = whole(chain) { phone.checkServerTrusted(it, authType) }

    /** Android's own helper, which OkHttp asks for the chain it keeps, looks for this one by its name and shape. */
    @Keep
    @Suppress("unused")
    fun checkServerTrusted(chain: Array<X509Certificate>, authType: String, host: String): List<X509Certificate> =
        whole(chain) { byName.checkServerTrusted(it, authType, host) }

    override fun checkClientTrusted(chain: Array<X509Certificate>, authType: String, socket: Socket?) = phone.checkClientTrusted(chain, authType, socket)
    override fun checkClientTrusted(chain: Array<X509Certificate>, authType: String, engine: SSLEngine?) = phone.checkClientTrusted(chain, authType, engine)
    override fun checkClientTrusted(chain: Array<X509Certificate>, authType: String) = phone.checkClientTrusted(chain, authType)
    override fun getAcceptedIssuers(): Array<X509Certificate> = phone.acceptedIssuers

    /** [check] of [chain], and when that is refused, of the chain with what is missing at its end. */
    private inline fun <T> whole(chain: Array<X509Certificate>, check: (Array<X509Certificate>) -> T): T {
        val refused = try { return check(chain) } catch (e: CertificateException) { e }
        var longer = chain
        repeat(MOST) {
            longer += issuerOf(end(longer)) ?: throw refused
            try { return check(longer) } catch (_: CertificateException) { /* one step may not be enough */ }
        }
        throw refused
    }

    /** Where the way up from the site's own certificate, the first, ends. Servers send the others in any order. */
    private fun end(chain: Array<X509Certificate>): X509Certificate {
        var at = chain.first()
        repeat(chain.size) { at = chain.firstOrNull { it != at && it.subjectX500Principal == at.issuerX500Principal } ?: return at }
        return at
    }

    private fun issuerOf(cert: X509Certificate): X509Certificate? {
        if (cert.subjectX500Principal == cert.issuerX500Principal) return null // an authority's own: nothing stands above it
        val address = addressOfIssuer(cert) ?: return null
        found[address]?.let { if (vouches(it, cert)) return it }
        val bytes = runCatching { fetch(address) }.getOrNull() ?: return null
        return read(bytes).firstOrNull { vouches(it, cert) }?.also { found[address] = it }
    }

    companion object {
        /** From a site to its authority there are one or two between, rarely three. */
        private const val MOST = 4
        private const val WAIT = 4_000
        private const val MAX_BYTES = 64L * 1024

        private fun vouches(issuer: X509Certificate, cert: X509Certificate) =
            issuer.basicConstraints >= 0 && issuer.subjectX500Principal == cert.issuerX500Principal && runCatching { cert.verify(issuer.publicKey) }.isSuccess

        /** "CA issuers" (1.3.6.1.5.5.7.48.2) and the sign that a web address follows, as they stand in a certificate. */
        private val ISSUER = byteArrayOf(0x06, 0x08, 0x2B, 0x06, 0x01, 0x05, 0x05, 0x07, 0x30, 0x02, 0x86.toByte())

        /** Where [cert] says its issuer's certificate can be had. */
        internal fun addressOfIssuer(cert: X509Certificate): String? {
            val said = cert.getExtensionValue("1.3.6.1.5.5.7.1.1") ?: return null
            for (at in 0..said.size - ISSUER.size - 2) {
                if (ISSUER.indices.any { said[at + it] != ISSUER[it] }) continue
                val first = said[at + ISSUER.size].toInt() and 0xFF
                val from = at + ISSUER.size + if (first == 0x81) 2 else 1
                val length = if (first == 0x81) said[from - 1].toInt() and 0xFF else first
                if (first > 0x81 || from + length > said.size) continue
                String(said, from, length, Charsets.ISO_8859_1).takeIf { it.startsWith("http://", ignoreCase = true) }?.let { return it }
            }
            return null
        }

        /** One certificate, or a bundle of them (".p7c"). */
        private fun read(bytes: ByteArray): List<X509Certificate> =
            runCatching { CertificateFactory.getInstance("X.509").generateCertificates(bytes.inputStream()).filterIsInstance<X509Certificate>() }.getOrDefault(emptyList())

        /**
         * A certificate is a kilobyte or two, and its signature is what is checked, so it comes over plain http, as these
         * addresses always are. A site can write any address into its certificate: none of the home network's is asked.
         */
        private fun download(address: String): ByteArray? {
            val url = URL(address)
            if (url.port !in setOf(-1, 80) || LocalNetwork.isLocalAddress(address)) return null
            if (InetAddress.getAllByName(url.host).any { it.isSiteLocalAddress || it.isLoopbackAddress || it.isLinkLocalAddress || it.isAnyLocalAddress }) return null
            val connection = LedeHttp.open(address, connectMs = WAIT, readMs = WAIT).apply { instanceFollowRedirects = false }
            try {
                if (connection.responseCode != 200) return null
                return connection.inputStream.source().buffer().use { it.request(MAX_BYTES); it.readByteArray(minOf(it.buffer.size, MAX_BYTES)) }
            } finally {
                connection.disconnect()
            }
        }

        /** The phone's own check, with the missing certificate looked for. */
        val forPhone: WholeChain? by lazy {
            runCatching {
                val phones = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm()).apply { init(null as KeyStore?) }
                WholeChain(phones.trustManagers.filterIsInstance<X509ExtendedTrustManager>().first())
            }.getOrNull()
        }

        private val sockets by lazy { forPhone?.let { trust -> SSLContext.getInstance("TLS").apply { init(null, arrayOf(trust), null) }.socketFactory } }

        fun OkHttpClient.Builder.completingChains(): OkHttpClient.Builder = apply { sockets?.let { sslSocketFactory(it, forPhone!!) } }
    }
}
