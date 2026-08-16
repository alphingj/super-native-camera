package com.supernativecamera.camera

import android.content.Context
import android.graphics.ImageFormat
import android.hardware.camera2.*
import android.hardware.camera2.DngCreator
import android.media.ImageReader
import android.util.Log
import android.util.Size
import android.view.Surface
import com.supernativecamera.settings.SettingsRepository
import com.supernativecamera.util.FileUtils
import java.io.FileOutputStream

class StillCaptureManager(
    private val context: Context,
    private val settings: SettingsRepository
) {

    private var jpegReader: ImageReader? = null
    private var rawReader: ImageReader? = null
    private var cameraCharacteristics: CameraCharacteristics? = null

    private var pendingCaptureResult: TotalCaptureResult? = null

    var onImageCaptured: ((CaptureInfo) -> Unit)? = null
    var onCaptureError: ((String) -> Unit)? = null

    fun getSurfaces(cameraEngine: CameraEngine): List<Surface> {
        val surfaces = mutableListOf<Surface>()

        cameraCharacteristics = cameraEngine.cameraCharacteristics.value

        val jpegSize = getJpegSize(cameraEngine)
        jpegReader = ImageReader.newInstance(
            jpegSize.width, jpegSize.height,
            ImageFormat.JPEG, 2
        )
        jpegReader?.setOnImageAvailableListener({ reader ->
            handleJpegImage(reader)
        }, cameraEngine.getCameraHandler())

        surfaces.add(jpegReader!!.surface)

        if (settings.isRawCaptureEnabled() && isRawSupported(cameraEngine)) {
            val rawSize = getRawSize(cameraEngine)
            rawReader = ImageReader.newInstance(
                rawSize.width, rawSize.height,
                ImageFormat.RAW_SENSOR, 2
            )
            rawReader?.setOnImageAvailableListener({ reader ->
                handleRawImage(reader)
            }, cameraEngine.getCameraHandler())

            surfaces.add(rawReader!!.surface)
        }

        return surfaces
    }

    private fun getJpegSize(cameraEngine: CameraEngine): Size {
        if (settings.getPhotoResolution() == "MAX_HARDWARE") {
            val maxSize = cameraEngine.getMaxResolution(ImageFormat.JPEG)
            if (maxSize != null) return maxSize
        }

        val sizes = cameraEngine.getOutputSizes(ImageFormat.JPEG)
        return sizes?.maxByOrNull { it.width * it.height }
            ?: Size(4000, 3000)
    }

    private fun getRawSize(cameraEngine: CameraEngine): Size {
        val maxSize = cameraEngine.getMaxResolution(ImageFormat.RAW_SENSOR)
        if (maxSize != null) return maxSize

        val sizes = cameraEngine.getOutputSizes(ImageFormat.RAW_SENSOR)
        return sizes?.maxByOrNull { it.width * it.height }
            ?: Size(4000, 3000)
    }

    private fun isRawSupported(cameraEngine: CameraEngine): Boolean {
        val chars = cameraEngine.cameraCharacteristics.value ?: return false
        val capabilities = chars.get(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES)
        return capabilities?.contains(
            CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_RAW
        ) == true
    }

    private fun handleJpegImage(reader: ImageReader) {
        val image = reader.acquireLatestImage() ?: return
        try {
            val buffer = image.planes[0].buffer
            val bytes = ByteArray(buffer.remaining())
            buffer.get(bytes)

            val file = FileUtils.createPhotoFile(context, settings, "jpg")
            FileOutputStream(file).use { it.write(bytes) }

            val info = CaptureInfo(
                jpegFile = file,
                width = image.width,
                height = image.height,
                isRaw = false
            )
            onImageCaptured?.invoke(info)
            Log.d(TAG, "JPEG saved: ${file.absolutePath} (${image.width}x${image.height})")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save JPEG", e)
            onCaptureError?.invoke("Failed to save JPEG: ${e.message}")
        } finally {
            image.close()
        }
    }

    private fun handleRawImage(reader: ImageReader) {
        val image = reader.acquireLatestImage() ?: return
        try {
            val dngFile = FileUtils.createPhotoFile(context, settings, "dng")
            val captureResult = pendingCaptureResult
            val chars = cameraCharacteristics

            if (captureResult != null && chars != null) {
                val dngCreator = DngCreator(chars, captureResult)
                FileOutputStream(dngFile).use { outputStream ->
                    dngCreator.writeImage(outputStream, image)
                }
                dngCreator.close()

                val info = CaptureInfo(
                    dngFile = dngFile,
                    width = image.width,
                    height = image.height,
                    isRaw = true
                )
                onImageCaptured?.invoke(info)
                Log.d(TAG, "RAW/DNG saved: ${dngFile.absolutePath}")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save RAW", e)
            onCaptureError?.invoke("Failed to save RAW: ${e.message}")
        } finally {
            image.close()
        }
    }

    fun setPendingCaptureResult(result: TotalCaptureResult) {
        pendingCaptureResult = result
    }

    fun buildCaptureRequest(
        cameraEngine: CameraEngine
    ): CaptureRequest? {
        val surfaces = mutableListOf<Surface>()
        jpegReader?.let { surfaces.add(it.surface) }
        rawReader?.let { surfaces.add(it.surface) }

        return cameraEngine.createStillCaptureRequest(surfaces, settings)
    }

    fun close() {
        jpegReader?.close()
        jpegReader = null
        rawReader?.close()
        rawReader = null
    }

    companion object {
        private const val TAG = "StillCaptureManager"
    }
}

data class CaptureInfo(
    val jpegFile: java.io.File? = null,
    val dngFile: java.io.File? = null,
    val width: Int = 0,
    val height: Int = 0,
    val isRaw: Boolean = false
)
