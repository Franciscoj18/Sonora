package com.sonora.player.playback

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.provider.MediaStore
import android.util.Size
import androidx.annotation.OptIn
import androidx.media3.common.util.BitmapLoader
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSourceBitmapLoader
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.ListeningExecutorService
import com.google.common.util.concurrent.MoreExecutors
import java.util.concurrent.Executors

/**
 * Carga las carátulas para la notificación, la pantalla de bloqueo y otras apps
 * (como el launcher Calma). Las canciones sin carátula propia usan una dirección
 * "sonora-art://song/<id>" y aquí se lee la imagen incluida en el MP3, solo de la
 * canción que está sonando y en tamaño reducido.
 */
@OptIn(UnstableApi::class)
class SonoraBitmapLoader(private val context: Context) : BitmapLoader {

    private val fallback = DataSourceBitmapLoader(context)
    private val executor: ListeningExecutorService =
        MoreExecutors.listeningDecorator(Executors.newSingleThreadExecutor())

    @Volatile private var lastUri: Uri? = null
    @Volatile private var lastBitmap: Bitmap? = null

    override fun supportsMimeType(mimeType: String): Boolean = fallback.supportsMimeType(mimeType)

    override fun decodeBitmap(data: ByteArray): ListenableFuture<Bitmap> = fallback.decodeBitmap(data)

    override fun loadBitmap(uri: Uri): ListenableFuture<Bitmap> {
        if (uri.scheme != SCHEME) return fallback.loadBitmap(uri)
        return executor.submit<Bitmap> {
            val cached = lastBitmap
            if (uri == lastUri && cached != null) return@submit cached
            val id = uri.lastPathSegment?.toLongOrNull() ?: throw IllegalArgumentException("Sin id")
            val audio = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
            val bitmap = context.contentResolver.loadThumbnail(audio, Size(512, 512), null)
            lastUri = uri
            lastBitmap = bitmap
            bitmap
        }
    }

    companion object {
        const val SCHEME = "sonora-art"

        fun uriFor(songId: Long): Uri = Uri.parse("$SCHEME://song/$songId")
    }
}
