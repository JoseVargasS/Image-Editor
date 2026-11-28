package com.tuapp.imageeditor.ml

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.tensorflow.lite.Interpreter
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.roundToInt

/**
 * MiGAN: entrada [1, 4, 512, 512] NCHW (máscara + RGB enmascarado),
 * salida [1, 3, 512, 512] NCHW.
 */
class MagicEraser(private val context: Context) {
    private val size = 512
    private val mutex = Mutex()
    private val interpreter: Interpreter by lazy { ModelLoader.load(context, "migan_fp16.tflite") }

    suspend fun eraseObject(original: Bitmap, mask: Bitmap): Bitmap = withContext(Dispatchers.Default) {
        mutex.withLock {
            val scaledImage = Bitmap.createScaledBitmap(original, size, size, true)
            val scaledMask = Bitmap.createScaledBitmap(mask, size, size, true)

            val imagePixels = IntArray(size * size)
            scaledImage.getPixels(imagePixels, 0, size, 0, 0, size, size)
            val maskPixels = IntArray(size * size)
            scaledMask.getPixels(maskPixels, 0, size, 0, 0, size, size)

            val maskValues = FloatArray(size * size)
            for (i in maskValues.indices) {
                maskValues[i] = if (luminance(maskPixels[i]) > 127) 1f else 0f
            }

            val planeSize = size * size
            val inputBuffer = ByteBuffer.allocateDirect(4 * planeSize * 4).order(ByteOrder.nativeOrder())

            // Canal 0: máscara
            for (value in maskValues) inputBuffer.putFloat(value)

            // Canales 1..3: RGB con relleno gris donde hay máscara
            for (channel in 0..2) {
                for (i in 0 until planeSize) {
                    val pixel = imagePixels[i]
                    val value = when (channel) {
                        0 -> Color.red(pixel)
                        1 -> Color.green(pixel)
                        else -> Color.blue(pixel)
                    } / 255f
                    inputBuffer.putFloat(value * (1f - maskValues[i]) + 0.5f * maskValues[i])
                }
            }

            val outputBuffer = ByteBuffer.allocateDirect(4 * planeSize * 3).order(ByteOrder.nativeOrder())
            interpreter.run(inputBuffer, outputBuffer)
            outputBuffer.rewind()
            val outputFloats = outputBuffer.asFloatBuffer()

            val generatedPixels = IntArray(planeSize)
            for (i in 0 until planeSize) {
                generatedPixels[i] = Color.rgb(
                    toByte(outputFloats.get(i)),
                    toByte(outputFloats.get(planeSize + i)),
                    toByte(outputFloats.get(2 * planeSize + i))
                )
            }
            val generated = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            generated.setPixels(generatedPixels, 0, size, 0, 0, size, size)

            val width = original.width
            val height = original.height
            val result = original.copy(Bitmap.Config.ARGB_8888, true)

            val generatedScaled = Bitmap.createScaledBitmap(generated, width, height, true)
            val maskFull = Bitmap.createScaledBitmap(mask, width, height, true)

            val resultPixels = IntArray(width * height)
            result.getPixels(resultPixels, 0, width, 0, 0, width, height)
            val generatedFull = IntArray(width * height)
            generatedScaled.getPixels(generatedFull, 0, width, 0, 0, width, height)
            val maskFullPixels = IntArray(width * height)
            maskFull.getPixels(maskFullPixels, 0, width, 0, 0, width, height)

            for (i in resultPixels.indices) {
                val maskLuminance = luminance(maskFullPixels[i])
                if (maskLuminance > 0) {
                    val alpha = (maskLuminance / 255f).coerceIn(0f, 1f)
                    resultPixels[i] = blend(resultPixels[i], generatedFull[i], alpha)
                }
            }
            result.setPixels(resultPixels, 0, width, 0, 0, width, height)

            scaledImage.recycle()
            scaledMask.recycle()
            generated.recycle()
            generatedScaled.recycle()
            maskFull.recycle()

            result
        }
    }

    private fun luminance(pixel: Int): Int =
        (0.299f * Color.red(pixel) + 0.587f * Color.green(pixel) + 0.114f * Color.blue(pixel)).toInt()

    private fun blend(base: Int, overlay: Int, alpha: Float): Int {
        val r = (Color.red(base) * (1f - alpha) + Color.red(overlay) * alpha).roundToInt().coerceIn(0, 255)
        val g = (Color.green(base) * (1f - alpha) + Color.green(overlay) * alpha).roundToInt().coerceIn(0, 255)
        val b = (Color.blue(base) * (1f - alpha) + Color.blue(overlay) * alpha).roundToInt().coerceIn(0, 255)
        return Color.rgb(r, g, b)
    }

    private fun toByte(value: Float): Int = (value * 255f).roundToInt().coerceIn(0, 255)
}
