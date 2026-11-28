package com.tuapp.imageeditor.ml

import android.graphics.Bitmap
import android.graphics.Color
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ImageEnhancer {

    suspend fun enhance(bitmap: Bitmap): Bitmap = withContext(Dispatchers.Default) {
        val width = bitmap.width
        val height = bitmap.height
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)

        val total = pixels.size

        // 1. Histograma de luminancia con recorte del 1%
        val histogram = IntArray(256)
        for (pixel in pixels) histogram[luminance(pixel)]++

        var minLevel = 0
        var maxLevel = 255
        val clip = total * 0.01

        var accumulated = 0
        for (level in 0..255) {
            accumulated += histogram[level]
            if (accumulated > clip) {
                minLevel = level
                break
            }
        }
        accumulated = 0
        for (level in 255 downTo 0) {
            accumulated += histogram[level]
            if (accumulated > clip) {
                maxLevel = level
                break
            }
        }

        val range = (maxLevel - minLevel).coerceAtLeast(1)
        val lut = IntArray(256) { level ->
            ((level - minLevel) * 255 / range).coerceIn(0, 255)
        }

        // 2. Balance de blancos (gray world)
        var rSum = 0.0
        var gSum = 0.0
        var bSum = 0.0
        for (pixel in pixels) {
            rSum += Color.red(pixel)
            gSum += Color.green(pixel)
            bSum += Color.blue(pixel)
        }
        val rAvg = (rSum / total).coerceAtLeast(1.0)
        val gAvg = (gSum / total).coerceAtLeast(1.0)
        val bAvg = (bSum / total).coerceAtLeast(1.0)
        val average = (rAvg + gAvg + bAvg) / 3.0
        val rScale = (average / rAvg).coerceIn(0.5, 2.0)
        val gScale = (average / gAvg).coerceIn(0.5, 2.0)
        val bScale = (average / bAvg).coerceIn(0.5, 2.0)

        for (i in pixels.indices) {
            val pixel = pixels[i]
            pixels[i] = Color.rgb(
                (lut[Color.red(pixel)] * rScale).toInt().coerceIn(0, 255),
                (lut[Color.green(pixel)] * gScale).toInt().coerceIn(0, 255),
                (lut[Color.blue(pixel)] * bScale).toInt().coerceIn(0, 255)
            )
        }

        // 3. Enfoque con kernel 3x3 (unsharp)
        sharpen(pixels, width, height)

        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, width, 0, 0, width, height)
        }
    }

    private fun sharpen(pixels: IntArray, width: Int, height: Int) {
        val source = pixels.copyOf()
        for (y in 0 until height) {
            val row = y * width
            val rowAbove = (if (y > 0) y - 1 else y) * width
            val rowBelow = (if (y < height - 1) y + 1 else y) * width
            for (x in 0 until width) {
                val left = if (x > 0) x - 1 else x
                val right = if (x < width - 1) x + 1 else x
                val center = source[row + x]
                val around = (
                    Color.red(source[row + left]) + Color.red(source[row + right]) +
                        Color.red(source[rowAbove + x]) + Color.red(source[rowBelow + x])
                    ) / 4
                val gAround = (
                    Color.green(source[row + left]) + Color.green(source[row + right]) +
                        Color.green(source[rowAbove + x]) + Color.green(source[rowBelow + x])
                    ) / 4
                val bAround = (
                    Color.blue(source[row + left]) + Color.blue(source[row + right]) +
                        Color.blue(source[rowAbove + x]) + Color.blue(source[rowBelow + x])
                    ) / 4

                pixels[row + x] = Color.rgb(
                    (Color.red(center) + (Color.red(center) - around) * 0.6f).toInt().coerceIn(0, 255),
                    (Color.green(center) + (Color.green(center) - gAround) * 0.6f).toInt().coerceIn(0, 255),
                    (Color.blue(center) + (Color.blue(center) - bAround) * 0.6f).toInt().coerceIn(0, 255)
                )
            }
        }
    }

    private fun luminance(pixel: Int): Int =
        (0.299f * Color.red(pixel) + 0.587f * Color.green(pixel) + 0.114f * Color.blue(pixel)).toInt().coerceIn(0, 255)
}
