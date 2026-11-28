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
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * EDSR x4: entrada [1, 3, 128, 128] NCHW, salida [1, 3, 512, 512] NCHW.
 * La imagen se procesa en mosaicos de 128x128 para no perder detalle.
 */
class Upscaler(private val context: Context) {
    private val tileSize = 128
    private val scale = 4
    private val maxInputDimension = 768
    private val mutex = Mutex()
    private val interpreter: Interpreter by lazy { ModelLoader.load(context, "edsr.tflite") }

    suspend fun upscaleImage(bitmap: Bitmap): Bitmap = withContext(Dispatchers.Default) {
        mutex.withLock {
            val input = limitSize(bitmap, maxInputDimension)
            try {
                runTiles(input)
            } finally {
                if (input !== bitmap) input.recycle()
            }
        }
    }

    private fun limitSize(source: Bitmap, maxDim: Int): Bitmap {
        val largest = maxOf(source.width, source.height)
        if (largest <= maxDim) return source
        val factor = maxDim.toFloat() / largest
        return Bitmap.createScaledBitmap(
            source,
            (source.width * factor).roundToInt().coerceAtLeast(1),
            (source.height * factor).roundToInt().coerceAtLeast(1),
            true
        )
    }

    private fun runTiles(input: Bitmap): Bitmap {
        val width = input.width
        val height = input.height
        val pixels = IntArray(width * height)
        input.getPixels(pixels, 0, width, 0, 0, width, height)

        val output = Bitmap.createBitmap(width * scale, height * scale, Bitmap.Config.ARGB_8888)

        val planeSize = tileSize * tileSize
        val inputBuffer = ByteBuffer.allocateDirect(4 * planeSize * 3).order(ByteOrder.nativeOrder())
        val outputBuffer = ByteBuffer.allocateDirect(4 * planeSize * 3).order(ByteOrder.nativeOrder())
        val outputFloats = outputBuffer.asFloatBuffer()

        var tileY = 0
        while (tileY < height) {
            var tileX = 0
            while (tileX < width) {
                // Entrada NCHW
                inputBuffer.rewind()
                for (channel in 0..2) {
                    for (y in 0 until tileSize) {
                        val sourceY = (tileY + y).coerceAtMost(height - 1)
                        for (x in 0 until tileSize) {
                            val sourceX = (tileX + x).coerceAtMost(width - 1)
                            val pixel = pixels[sourceY * width + sourceX]
                            val value = when (channel) {
                                0 -> Color.red(pixel)
                                1 -> Color.green(pixel)
                                else -> Color.blue(pixel)
                            }
                            inputBuffer.putFloat(value / 255f)
                        }
                    }
                }

                outputBuffer.rewind()
                interpreter.run(inputBuffer, outputBuffer)
                outputFloats.rewind()

                val tileWidth = min(tileSize, width - tileX)
                val tileHeight = min(tileSize, height - tileY)
                val outWidth = tileWidth * scale
                val outHeight = tileHeight * scale
                val tilePixels = IntArray(outWidth * outHeight)

                for (y in 0 until outHeight) {
                    val rowOffset = y * tileSize * scale
                    for (x in 0 until outWidth) {
                        val r = outputFloats.get(rowOffset + x)
                        val g = outputFloats.get(planeSize + rowOffset + x)
                        val b = outputFloats.get(2 * planeSize + rowOffset + x)
                        tilePixels[y * outWidth + x] = Color.rgb(toByte(r), toByte(g), toByte(b))
                    }
                }

                output.setPixels(
                    tilePixels, 0, outWidth,
                    tileX * scale, tileY * scale,
                    outWidth, outHeight
                )

                tileX += tileSize
            }
            tileY += tileSize
        }

        return output
    }

    private fun toByte(value: Float): Int =
        (value * 255f).roundToInt().coerceIn(0, 255)
}
