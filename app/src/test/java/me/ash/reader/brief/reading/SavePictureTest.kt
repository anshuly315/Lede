package me.ash.reader.brief.reading

import android.content.Context
import android.graphics.Bitmap
import androidx.test.core.app.ApplicationProvider
import coil3.imageLoader
import com.sun.net.httpserver.HttpServer
import java.io.ByteArrayOutputStream
import java.net.InetSocketAddress
import java.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import me.ash.reader.brief.ui.isNoConnection
import me.ash.reader.infrastructure.android.AndroidImageDownloader
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Lede (audit, 26 Dec, F104): "Save" on a story's picture without a connection closed Lede, and whatever a site answered, a page
 * saying "not found" too, was put into the gallery as a picture.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // pictures are really read
class SavePictureTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private lateinit var server: HttpServer
    private lateinit var saver: AndroidImageDownloader
    private val base get() = "http://127.0.0.1:${server.address.port}"
    private val picture = ByteArrayOutputStream().also { Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()

    @Before fun start() {
        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/") { x ->
            val (code, type, bytes) = when (x.requestURI.path) {
                "/cat.png" -> Triple(200, "image/png", picture)
                "/page.png" -> Triple(200, "text/html", "<!doctype html><html><body>Sign in first</body></html>".toByteArray())
                else -> Triple(404, "text/html", "<html><body>Not found</body></html>".toByteArray())
            }
            x.responseHeaders.add("Content-Type", type)
            x.sendResponseHeaders(code, bytes.size.toLong()); x.responseBody.use { it.write(bytes) }
        }
        server.start()
        saver = AndroidImageDownloader(context, Dispatchers.IO, OkHttpClient())
    }

    @After fun stop() { server.stop(0) }

    private fun save(url: String) = runBlocking { saver.downloadImage(url) }
    private fun saved() = shadowOf(context.contentResolver).insertStatements.map { it.contentValues }

    @Test fun aPicture_isSavedUnderItsName() {
        assertTrue(save("$base/cat.png").toString(), save("$base/cat.png").isSuccess)
        assertEquals("cat.png", saved().last().getAsString("_display_name"))
        assertEquals("image/png", saved().last().getAsString("mime_type"))
    }

    @Test fun aPageOrAnError_isNotSaved() {
        assertTrue(save("$base/page.png").isFailure)
        assertTrue(save("$base/gone.png").isFailure)
        assertEquals(0, saved().size)
    }

    @Test fun noConnection_isAnAnswer_notAnEnd() {
        val fault = save("http://127.0.0.1:9/cat.png").exceptionOrNull()!!
        assertTrue(fault.toString(), fault.isNoConnection())
        assertEquals(0, saved().size)
    }

    @Test fun aPictureAlreadyOnThePhone_needsNoConnection() {
        val shown = "http://127.0.0.1:9/dog.png"
        context.imageLoader.diskCache!!.openEditor(shown)!!.run { data.toFile().writeBytes(picture); commit() }
        assertTrue(save(shown).toString(), save(shown).isSuccess)
        assertTrue(save("data:image/png;base64," + Base64.getEncoder().encodeToString(picture)).isSuccess)
        val left = context.cacheDir.listFiles()!!.filter { it.isFile && it.name.startsWith("picture") }
        assertTrue("nothing is left lying about: $left", left.isEmpty())
    }
}
