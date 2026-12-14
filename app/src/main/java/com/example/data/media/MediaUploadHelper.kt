package com.example.data.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max

data class PreparedUploadPayload(
    val bytes: ByteArray,
    val contentType: String,
    val extension: String,
    val fileName: String
)

object MediaUploadHelper {

    private const val MAX_IMAGE_DIM = 1440
    private const val MAX_IMAGE_BYTES = 12 * 1024 * 1024
    private const val MAX_AUDIO_BYTES = 45 * 1024 * 1024

    suspend fun prepareOptimizedWebPImage(context: Context, uri: Uri): Result<PreparedUploadPayload> =
        withContext(Dispatchers.IO) {
            runCatching {
                val resolver = context.contentResolver
                val mime = resolver.getType(uri)?.lowercase().orEmpty()
                if (mime.isNotBlank() && !mime.startsWith("image/")) {
                    error("El archivo seleccionado no es una imagen válida.")
                }

                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                resolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, boundsOpts)
                } ?: error("No se pudo leer la imagen.")

                val maxSide = max(boundsOpts.outWidth, boundsOpts.outHeight)
                var sampleSize = 1
                while (maxSide / sampleSize > MAX_IMAGE_DIM * 2) {
                    sampleSize *= 2
                }

                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val decoded = resolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                } ?: error("No se pudo procesar la imagen.")

                val scaled = scaleDownIfNeeded(decoded, MAX_IMAGE_DIM)
                val out = ByteArrayOutputStream()
                val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    Bitmap.CompressFormat.WEBP_LOSSY
                } else {
                    @Suppress("DEPRECATION")
                    Bitmap.CompressFormat.WEBP
                }
                scaled.compress(format, 84, out)
                if (scaled !== decoded) scaled.recycle()
                decoded.recycle()

                val bytes = out.toByteArray()
                if (bytes.size > MAX_IMAGE_BYTES) {
                    error("La imagen supera el límite de 12 MB permitido.")
                }

                PreparedUploadPayload(
                    bytes = bytes,
                    contentType = "image/webp",
                    extension = "webp",
                    fileName = "img_${System.currentTimeMillis()}.webp"
                )
            }
        }

    suspend fun prepareAudioFile(context: Context, uri: Uri): Result<PreparedUploadPayload> =
        withContext(Dispatchers.IO) {
            runCatching {
                val resolver = context.contentResolver
                val mime = resolver.getType(uri)?.lowercase().orEmpty()
                val name = resolveFileName(context, uri)
                val ext = name.substringAfterLast('.', "").lowercase()

                val resolvedExt = when {
                    ext in listOf("mp3", "wav", "m4a") -> ext
                    mime.contains("mpeg") || mime.contains("mp3") -> "mp3"
                    mime.contains("wav") -> "wav"
                    mime.contains("mp4") || mime.contains("m4a") || mime.contains("aac") -> "m4a"
                    else -> error("Formato no compatible. Usa MP3, WAV o M4A.")
                }

                val resolvedMime = when (resolvedExt) {
                    "mp3" -> "audio/mpeg"
                    "wav" -> "audio/wav"
                    else -> "audio/mp4"
                }

                val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: error("No se pudo leer el archivo de audio.")

                if (bytes.isEmpty() || bytes.size > MAX_AUDIO_BYTES) {
                    error("El archivo de audio debe pesar menos de 45 MB.")
                }

                PreparedUploadPayload(
                    bytes = bytes,
                    contentType = resolvedMime,
                    extension = resolvedExt,
                    fileName = "track_${System.currentTimeMillis()}.$resolvedExt"
                )
            }
        }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= maxDim && h <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / max(w, h).toFloat()
        val targetW = (w * ratio).toInt().coerceAtLeast(1)
        val targetH = (h * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    private fun resolveFileName(context: Context, uri: Uri): String {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) {
                return cursor.getString(idx) ?: "audio"
            }
        }
        return uri.lastPathSegment ?: "audio"
    }
}
