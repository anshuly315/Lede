package me.ash.reader.infrastructure.android

import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.CheckResult
import androidx.core.content.contentValuesOf
import coil3.imageLoader
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import me.ash.reader.R
import me.ash.reader.brief.net.copyAtMost
import me.ash.reader.brief.offline.OfflineCopies
import me.ash.reader.brief.reading.PictureFiles
import me.ash.reader.brief.reading.extractReferer
import me.ash.reader.infrastructure.di.IODispatcher
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * Saves a story's picture to the phone's pictures (folder Lede).
 *
 * Lede (audit, 26 Dec, F104): it used to be fetched from its site once more, although it was on the screen. Without a
 * connection that failed, and the failure closed the app; a site's "not found" page was saved as a picture. Now it is
 * taken from the phone when it is here (its own address, the offline copy, the picture store), and only a picture is
 * saved. A picture that can't be written leaves nothing half done in the gallery.
 */
class AndroidImageDownloader @Inject constructor(
    @ApplicationContext private val context: Context,
    @IODispatcher private val ioDispatcher: CoroutineDispatcher,
    private val okHttpClient: OkHttpClient,
) {
    @CheckResult
    suspend fun downloadImage(imageUrl: String): Result<Uri> =
        withContext(ioDispatcher) {
            runCatching {
                val file = File.createTempFile("picture", null, context.cacheDir)
                try {
                    val disposition = fetch(imageUrl, file)
                    val kind = PictureFiles.kind(file) ?: throw IOException("What came is not a picture")
                    keep(file, PictureFiles.name(imageUrl, disposition, kind), kind)
                } finally {
                    file.delete()
                }
            }
        }

    /** The picture into [file]; what its site calls it, if it says so. */
    private fun fetch(url: String, file: File): String? {
        PictureFiles.fromData(url)?.let { file.writeBytes(it); return null }
        OfflineCopies.imageFile(context, url)?.let { (kept, _) -> kept.copyTo(file, overwrite = true); return null }
        context.imageLoader.diskCache?.openSnapshot(url)?.use { shown -> shown.data.toFile().copyTo(file, overwrite = true); return null }
        val request = Request.Builder().url(url).apply { url.extractReferer()?.let { header("Referer", it) } }.build()
        okHttpClient.newCall(request).execute().use { answer ->
            if (!answer.isSuccessful) throw IOException("The site answered ${answer.code}")
            file.outputStream().use { out -> answer.body.byteStream().copyAtMost(out, MOST_BYTES) }
            return answer.header("Content-Disposition")
        }
    }

    private fun keep(file: File, name: String, kind: String): Uri {
        val resolver = context.contentResolver
        val details =
            contentValuesOf(
                MediaStore.Images.Media.DISPLAY_NAME to name,
                MediaStore.Images.Media.MIME_TYPE to kind,
                MediaStore.Images.Media.RELATIVE_PATH to Environment.DIRECTORY_PICTURES + "/" + context.getString(R.string.read_you),
                MediaStore.Images.Media.IS_PENDING to 1,
            )
        val uri =
            resolver.insert(MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY), details)
                ?: throw IOException("Cannot create image")
        try {
            val out = resolver.openOutputStream(uri, "w") ?: throw IOException("Cannot write image")
            out.use { file.inputStream().use { from -> from.copyTo(it) } }
            resolver.update(uri, contentValuesOf(MediaStore.Images.Media.IS_PENDING to 0), null, null)
            return uri
        } catch (e: Exception) {
            runCatching { resolver.delete(uri, null, null) }
            throw e
        }
    }

    private companion object {
        /** No picture in a story is larger; what goes on beyond this is something else. */
        const val MOST_BYTES = 80L * 1024 * 1024
    }
}
