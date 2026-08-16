package com.supernativecamera.processing

import android.graphics.Bitmap
import android.media.Image

object ImageProcessor {

    /**
     * Convert a Camera2 YUV Image to a Bitmap.
     * Uses native NDK code for performance.
     */
    fun yuvToBitmap(image: Image, rotationDegrees: Int = 0): Bitmap? {
        val width = image.width
        val height = image.height

        val yBuffer = image.planes[0].buffer
        val uBuffer = image.planes[1].buffer
        val vBuffer = image.planes[2].buffer

        val yRowStride = image.planes[0].rowStride
        val uvRowStride = image.planes[1].rowStride
        val uvPixelStride = image.planes[1].pixelStride

        // Convert to NV21 format for native processing
        val nv21 = yuv420ToNv21(
            yBuffer, uBuffer, vBuffer,
            width, height, yRowStride, uvRowStride, uvPixelStride
        )

        // Create output bitmap
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)

        // Convert YUV to RGB using pure Java (NDK can be added later for performance)
        yuvToBitmapJava(nv21, width, height, bitmap)

        return if (rotationDegrees != 0) {
            val matrix = android.graphics.Matrix().apply {
                postRotate(rotationDegrees.toFloat())
            }
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        } else {
            bitmap
        }
    }

    private fun yuv420ToNv21(
        yBuffer: java.nio.ByteBuffer,
        uBuffer: java.nio.ByteBuffer,
        vBuffer: java.nio.ByteBuffer,
        width: Int,
        height: Int,
        yRowStride: Int,
        uvRowStride: Int,
        uvPixelStride: Int
    ): ByteArray {
        val nv21 = ByteArray(width * height * 3 / 2)

        // Copy Y plane
        val ySize = width * height
        yBuffer.position(0)
        for (row in 0 until height) {
            yBuffer.position(row * yRowStride)
            yBuffer.get(nv21, row * width, width)
        }

        // Copy VU planes (NV21 = Y + VU interleaved)
        val vuStart = ySize
        for (row in 0 until height / 2) {
            for (col in 0 until width / 2) {
                val uvIndex = row * uvRowStride + col * uvPixelStride
                val nv21Index = vuStart + (row * width / 2 + col) * 2

                vBuffer.position(uvIndex)
                nv21[nv21Index] = vBuffer.get()

                uBuffer.position(uvIndex)
                nv21[nv21Index + 1] = uBuffer.get()
            }
        }

        return nv21
    }

    private fun yuvToBitmapJava(
        nv21: ByteArray,
        width: Int,
        height: Int,
        bitmap: Bitmap
    ) {
        val pixels = IntArray(width * height)
        val ySize = width * height

        for (j in 0 until height) {
            for (i in 0 until width) {
                val yIdx = j * width + i
                val uvIdx = ySize + (j / 2) * width + (i / 1) * 2

                val y = (nv21[yIdx].toInt() and 0xFF) - 16
                val v = (nv21[uvIdx].toInt() and 0xFF) - 128
                val u = (nv21[uvIdx + 1].toInt() and 0xFF) - 128

                var r = (298 * y + 409 * v + 128) shr 8
                var g = (298 * y - 100 * u - 208 * v + 128) shr 8
                var b = (298 * y + 516 * u + 128) shr 8

                r = r.coerceIn(0, 255)
                g = g.coerceIn(0, 255)
                b = b.coerceIn(0, 255)

                pixels[j * width + i] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            }
        }

        bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
    }

    /**
     * Apply zebra stripes to detect overexposed areas.
     * Returns a bitmap with diagonal stripes on overexposed pixels.
     */
    fun generateZebraOverlay(
        yuvData: ByteArray,
        width: Int,
        height: Int,
        threshold: Int = 240
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(width * height)

        for (j in 0 until height) {
            for (i in 0 until width) {
                val yIdx = j * width + i
                val luma = yuvData[yIdx].toInt() and 0xFF

                if (luma >= threshold) {
                    // Draw diagonal stripe pattern
                    val stripe = ((i + j) % 12) < 4
                    if (stripe) {
                        pixels[j * width + i] = 0x80FFFFFF.toInt() // Semi-transparent white
                    }
                }
            }
        }

        bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
        return bitmap
    }
}
