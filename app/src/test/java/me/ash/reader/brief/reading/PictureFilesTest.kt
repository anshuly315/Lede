package me.ash.reader.brief.reading

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Base64
import java.util.Date
import javax.imageio.ImageIO
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Lede (audit, 26 Dec, F104): what a picture saved from a story is and is called, and that a page saying "not found" isn't one. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // pictures are really read
class PictureFilesTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private fun file(bytes: ByteArray) = File.createTempFile("pic", null, context.cacheDir).apply { writeBytes(bytes) }

    private fun drawn(type: String) = ByteArrayOutputStream().also { ImageIO.write(BufferedImage(6, 4, BufferedImage.TYPE_INT_RGB), type, it) }.toByteArray()

    @Test fun aPictureIsKnownByItsContents() {
        val png = file(drawn("png"))
        assertEquals("image/png", PictureFiles.kind(png))
        assertTrue("the file is let go of", png.delete())
        assertEquals("image/jpeg", PictureFiles.kind(file(drawn("jpg"))))
        assertEquals("image/gif", PictureFiles.kind(file(drawn("gif"))))
        assertEquals("image/webp", PictureFiles.kind(file(Base64.getDecoder().decode("UklGRiIAAABXRUJQVlA4IBYAAAAwAQCdASoBAAEADsD+JaQAA3AAAAAA"))))
        assertEquals("image/svg+xml", PictureFiles.kind(file("""<?xml version="1.0"?><svg xmlns="http://www.w3.org/2000/svg"></svg>""".toByteArray())))
    }

    @Test fun aPageIsNoPicture() {
        assertNull(PictureFiles.kind(file("<!doctype html><html><body>Not found</body></html>".toByteArray())))
        assertNull(PictureFiles.kind(file(ByteArray(0))))
    }

    @Test fun aPictureInsideTheStory() {
        assertArrayEquals("hello".toByteArray(), PictureFiles.fromData("data:image/png;base64,aGVsbG8="))
        assertArrayEquals("<svg/>".toByteArray(), PictureFiles.fromData("data:image/svg+xml,%3Csvg/%3E"))
        assertNull(PictureFiles.fromData("https://news.example/a.png"))
    }

    @Test fun itsNameIsTheOneItHas_withTheRightEnding() {
        assertEquals("cat.png", PictureFiles.name("https://news.example/img/cat.png?w=100", null, "image/png", Date(0)))
        assertEquals("cat.webp", PictureFiles.name("https://news.example/img/cat.jpg", null, "image/webp", Date(0)))
        assertEquals("dog.jpg", PictureFiles.name("https://news.example/x", "attachment; filename=\"dog.jpg\"", "image/jpeg", Date(0)))
        assertTrue(PictureFiles.name("https://news.example/", null, "image/png", Date(0)).endsWith(".png"))
        assertTrue("a picture inside the story has no name of its own", PictureFiles.name("data:image/png;base64,aGVsbG8=", null, "image/png", Date(0)).length < 60)
    }
}
