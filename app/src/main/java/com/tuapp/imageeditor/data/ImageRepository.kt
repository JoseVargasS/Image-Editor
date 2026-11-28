package com.tuapp.imageeditor.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import com.tuapp.imageeditor.ml.ImageEnhancer
import com.tuapp.imageeditor.ml.MagicEraser
import com.tuapp.imageeditor.ml.TextRecognizer
import com.tuapp.imageeditor.ml.Upscaler
import java.io.IOException
import kotlin.math.roundToInt

class ImageRepository(private val context: Context) {
    private val magicEraser = MagicEraser(context)
    private val upscaler = Upscaler(context)
    private val textRecognizer = TextRecognizer()
    private val imageEnhancer = ImageEnhancer()

    /**
     * Decodifica la imagen limitando el lado mayor a [MAX_DIMENSION] para no agotar memoria.
     * En API 28+ usa ImageDecoder, que además aplica la rotación EXIF.
     */
    fun loadBitmap(uri: Uri): Bitmap {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                decoder.isMutableRequired = true
                val width = info.size.width
                val height = info.size.height
                val largest = maxOf(width, height)
                if (largest > MAX_DIMENSION) {
                    val factor = MAX_DIMENSION.toFloat() / largest
                    decoder.setTargetSize(
                        (width * factor).roundToInt().coerceAtLeast(1),
                        (height * factor).roundToInt().coerceAtLeast(1)
                    )
                }
            }
        } else {
            decodeLegacy(uri)
        }
    }

    private fun decodeLegacy(uri: Uri): Bitmap {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IOException("No se pudo abrir la imagen")

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)

        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > MAX_DIMENSION) {
            sample *= 2
        }

        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
            ?: throw IOException("Formato de imagen no soportado")
    }

    suspend fun eraseObject(original: Bitmap, mask: Bitmap): Bitmap =
        magicEraser.eraseObject(original, mask)

    suspend fun upscaleImage(bitmap: Bitmap): Bitmap =
        upscaler.upscaleImage(bitmap)

    suspend fun recognizeText(bitmap: Bitmap): String =
        textRecognizer.recognize(bitmap)

    suspend fun enhance(bitmap: Bitmap): Bitmap =
        imageEnhancer.enhance(bitmap)

    private companion object {
        const val MAX_DIMENSION = 2048
    }
}
