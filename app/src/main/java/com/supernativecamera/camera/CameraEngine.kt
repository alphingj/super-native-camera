package com.supernativecamera.camera

import android.content.Context
import android.graphics.ImageFormat
import android.graphics.SurfaceTexture
import android.hardware.camera2.*
import android.hardware.camera2.params.OutputConfiguration
import android.hardware.camera2.params.SessionConfiguration
import android.hardware.camera2.params.StreamConfigurationMap
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.util.Log
import android.util.Size
import android.view.Surface
import com.supernativecamera.settings.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class CameraEngine(private val context: Context) {

    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    private var cameraDevice: CameraDevice? = null
    private var captureSession: CameraCaptureSession? = null
    private var cameraThread: HandlerThread? = null
    private var cameraHandler: Handler? = null

    private val _cameraState = MutableStateFlow(CameraState.CLOSED)
    val cameraState: StateFlow<CameraState> = _cameraState.asStateFlow()

    private val _currentCameraId = MutableStateFlow<String?>(null)
    val currentCameraId: StateFlow<String?> = _currentCameraId.asStateFlow()

    private val _cameraCharacteristics = MutableStateFlow<CameraCharacteristics?>(null)
    val cameraCharacteristics: StateFlow<CameraCharacteristics?> = _cameraCharacteristics.asStateFlow()

    private val _streamConfigMap = MutableStateFlow<StreamConfigurationMap?>(null)
    val streamConfigMap: StateFlow<StreamConfigurationMap?> = _streamConfigMap.asStateFlow()

    private val _isFrontCamera = MutableStateFlow(false)
    val isFrontCamera: StateFlow<Boolean> = _isFrontCamera.asStateFlow()

    private val _zoomRatio = MutableStateFlow(1.0f)
    val zoomRatio: StateFlow<Float> = _zoomRatio.asStateFlow()

    private val _maxZoom = MutableStateFlow(1.0f)
    val maxZoom: StateFlow<Float> = _maxZoom.asStateFlow()

    val availableCameras: MutableList<CameraInfo> = mutableListOf()

    fun getCameraDevice(): CameraDevice? = cameraDevice

    fun getCameraHandler(): Handler? = cameraHandler

    fun initialize() {
        cameraThread = HandlerThread("CameraThread").also { it.start() }
        cameraHandler = Handler(cameraThread!!.looper)
        enumerateCameras()
    }

    private fun enumerateCameras() {
        availableCameras.clear()
        for (id in cameraManager.cameraIdList) {
            val chars = cameraManager.getCameraCharacteristics(id)
            val facing = chars.get(CameraCharacteristics.LENS_FACING)
            val map = chars.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
            val jpegSizes = map?.getOutputSizes(ImageFormat.JPEG)
            val rawSizes = map?.getOutputSizes(ImageFormat.RAW_SENSOR)
            val maxJpeg = jpegSizes?.maxByOrNull { it.width * it.height }
            val maxRaw = rawSizes?.maxByOrNull { it.width * it.height }

            val highResJpeg = map?.getHighResolutionOutputSizes(ImageFormat.JPEG)
            val maxHighRes = highResJpeg?.maxByOrNull { it.width * it.height }

            var maxUltraRes: Size? = null
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val maxResMap = chars.get(
                    CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP_MAXIMUM_RESOLUTION
                )
                val ultraSizes = maxResMap?.getOutputSizes(ImageFormat.JPEG)
                maxUltraRes = ultraSizes?.maxByOrNull { it.width * it.height }
            }

            val bestResolution = maxUltraRes ?: maxHighRes ?: maxJpeg

            availableCameras.add(
                CameraInfo(
                    id = id,
                    facing = facing,
                    maxJpegSize = maxJpeg,
                    maxRawSize = maxRaw,
                    maxHighResJpeg = maxHighRes,
                    maxUltraResJpeg = maxUltraRes,
                    bestResolution = bestResolution,
                    streamConfigMap = map
                )
            )
        }
    }

    fun openCamera(cameraId: String, callback: CameraStateCallback) {
        _currentCameraId.value = cameraId
        val chars = cameraManager.getCameraCharacteristics(cameraId)
        _cameraCharacteristics.value = chars
        _streamConfigMap.value = chars.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)

        val facing = chars.get(CameraCharacteristics.LENS_FACING)
        _isFrontCamera.value = facing == CameraCharacteristics.LENS_FACING_FRONT

        // Get max digital zoom (default 1.0 if not available)
        val maxZoomVal = try {
            val key = CameraCharacteristics::class.java.getField("SCALER_AVAILABLE_DIGITAL_ZOOM")
            key.getFloat(chars) ?: 1.0f
        } catch (e: Exception) {
            1.0f
        }
        _maxZoom.value = maxZoomVal
        _zoomRatio.value = 1.0f

        try {
            cameraManager.openCamera(cameraId, object : CameraDevice.StateCallback() {
                override fun onOpened(camera: CameraDevice) {
                    cameraDevice = camera
                    _cameraState.value = CameraState.OPENED
                    callback.onCameraOpened(camera)
                }

                override fun onDisconnected(camera: CameraDevice) {
                    camera.close()
                    cameraDevice = null
                    _cameraState.value = CameraState.CLOSED
                    callback.onCameraDisconnected()
                }

                override fun onError(camera: CameraDevice, error: Int) {
                    camera.close()
                    cameraDevice = null
                    _cameraState.value = CameraState.ERROR
                    callback.onCameraError(error)
                }
            }, cameraHandler)
        } catch (e: SecurityException) {
            Log.e(TAG, "Camera permission not granted", e)
            callback.onCameraError(-1)
        }
    }

    fun createCaptureSession(
        surfaces: List<Surface>,
        callback: CameraCaptureSession.StateCallback
    ) {
        val device = cameraDevice ?: return
        try {
            val outputConfigs = surfaces.map { OutputConfiguration(it) }
            val config = SessionConfiguration(
                SessionConfiguration.SESSION_REGULAR,
                outputConfigs,
                { cameraHandler!! },
                callback
            )
            device.createCaptureSession(config)
        } catch (e: CameraAccessException) {
            Log.e(TAG, "Failed to create capture session", e)
        }
    }

    fun createPreviewRequest(surface: Surface): CaptureRequest? {
        val device = cameraDevice ?: return null
        return try {
            device.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW).apply {
                addTarget(surface)
                set(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_AUTO)
                set(CaptureRequest.CONTROL_AF_MODE,
                    CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE)
                set(CaptureRequest.CONTROL_AE_MODE,
                    CaptureRequest.CONTROL_AE_MODE_ON)
            }.build()
        } catch (e: CameraAccessException) {
            Log.e(TAG, "Failed to create preview request", e)
            null
        }
    }

    fun createStillCaptureRequest(
        surfaces: List<Surface>,
        settings: SettingsRepository
    ): CaptureRequest? {
        val device = cameraDevice ?: return null
        return try {
            device.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE).apply {
                surfaces.forEach { addTarget(it) }

                set(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_AUTO)
                set(CaptureRequest.CONTROL_AF_MODE,
                    CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE)
                set(CaptureRequest.CONTROL_AE_MODE,
                    CaptureRequest.CONTROL_AE_MODE_ON)
                set(CaptureRequest.JPEG_QUALITY, 100.toByte())
                set(CaptureRequest.CONTROL_ENABLE_ZSL, false)

                if (settings.isManualIsoEnabled()) {
                    set(CaptureRequest.SENSOR_SENSITIVITY, settings.getIsoValue())
                }
                if (settings.isManualShutterEnabled()) {
                    set(CaptureRequest.SENSOR_EXPOSURE_TIME, settings.getShutterTimeNs())
                }
                if (settings.isManualFocusEnabled()) {
                    set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_OFF)
                    set(CaptureRequest.LENS_FOCUS_DISTANCE, settings.getFocusDistance())
                }

                val ev = settings.getEvCompensation()
                if (ev != 0) {
                    set(CaptureRequest.CONTROL_AE_EXPOSURE_COMPENSATION, ev)
                }

                if (settings.isManualWbEnabled()) {
                    set(CaptureRequest.CONTROL_AWB_MODE, CaptureRequest.CONTROL_AWB_MODE_OFF)
                    set(CaptureRequest.COLOR_CORRECTION_MODE,
                        CaptureRequest.COLOR_CORRECTION_MODE_TRANSFORM_MATRIX)
                }
            }.build()
        } catch (e: CameraAccessException) {
            Log.e(TAG, "Failed to create capture request", e)
            null
        }
    }

    fun createVideoRecordRequest(
        surfaces: List<Surface>,
        settings: SettingsRepository
    ): CaptureRequest? {
        val device = cameraDevice ?: return null
        return try {
            device.createCaptureRequest(CameraDevice.TEMPLATE_RECORD).apply {
                surfaces.forEach { addTarget(it) }

                set(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_AUTO)
                set(CaptureRequest.CONTROL_AF_MODE,
                    CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_VIDEO)
                set(CaptureRequest.CONTROL_AE_MODE,
                    CaptureRequest.CONTROL_AE_MODE_ON)

                when (settings.getStabilizationMode()) {
                    "OIS_ONLY" -> {
                        set(CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE,
                            CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE_OFF)
                        set(CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE,
                            CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE_ON)
                    }
                    "EIS_ONLY" -> {
                        set(CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE,
                            CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE_ON)
                        set(CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE,
                            CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE_OFF)
                    }
                    "OIS_AND_EIS" -> {
                        set(CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE,
                            CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE_ON)
                        set(CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE,
                            CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE_ON)
                    }
                    "NONE" -> {
                        set(CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE,
                            CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE_OFF)
                        set(CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE,
                            CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE_OFF)
                    }
                    else -> { /* AUTO */ }
                }

                if (settings.isManualIsoEnabled()) {
                    set(CaptureRequest.SENSOR_SENSITIVITY, settings.getIsoValue())
                }
                if (settings.isManualShutterEnabled()) {
                    set(CaptureRequest.SENSOR_EXPOSURE_TIME, settings.getShutterTimeNs())
                }
                if (settings.isManualFocusEnabled()) {
                    set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_OFF)
                    set(CaptureRequest.LENS_FOCUS_DISTANCE, settings.getFocusDistance())
                }
            }.build()
        } catch (e: CameraAccessException) {
            Log.e(TAG, "Failed to create video request", e)
            null
        }
    }

    fun setRepeatingRequest(request: CaptureRequest, callback: CameraCaptureSession.CaptureCallback? = null) {
        try {
            captureSession?.setRepeatingRequest(request, callback, cameraHandler)
        } catch (e: CameraAccessException) {
            Log.e(TAG, "Failed to set repeating request", e)
        }
    }

    fun capture(request: CaptureRequest, callback: CameraCaptureSession.CaptureCallback) {
        try {
            captureSession?.capture(request, callback, cameraHandler)
        } catch (e: CameraAccessException) {
            Log.e(TAG, "Failed to capture", e)
        }
    }

    fun setZoom(ratio: Float) {
        val device = cameraDevice ?: return
        val chars = _cameraCharacteristics.value ?: return
        val maxZoomVal = _maxZoom.value
        val clampedRatio = ratio.coerceIn(1.0f, maxZoomVal)

        _zoomRatio.value = clampedRatio

        try {
            val builder = device.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW)
            builder.set(CaptureRequest.CONTROL_ZOOM_RATIO, clampedRatio)
            setRepeatingRequest(builder.build())
        } catch (e: Exception) {
            Log.e(TAG, "Failed to set zoom", e)
        }
    }

    fun switchCamera(callback: CameraStateCallback) {
        val currentId = _currentCameraId.value ?: return
        val currentIndex = availableCameras.indexOfFirst { it.id == currentId }
        val nextIndex = (currentIndex + 1) % availableCameras.size
        val nextCamera = availableCameras[nextIndex]

        closeCamera()
        openCamera(nextCamera.id, callback)
    }

    fun closeCamera() {
        try {
            captureSession?.close()
            captureSession = null
            cameraDevice?.close()
            cameraDevice = null
            _cameraState.value = CameraState.CLOSED
        } catch (e: Exception) {
            Log.e(TAG, "Error closing camera", e)
        }
    }

    fun destroy() {
        closeCamera()
        cameraThread?.quitSafely()
        try {
            cameraThread?.join()
        } catch (e: InterruptedException) {
            Log.e(TAG, "Camera thread join interrupted", e)
        }
        cameraThread = null
        cameraHandler = null
    }

    fun getCameraInfo(cameraId: String): CameraInfo? {
        return availableCameras.find { it.id == cameraId }
    }

    fun getActiveArraySize(): android.graphics.Rect? {
        return _cameraCharacteristics.value?.get(CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE)
    }

    fun getOutputSizes(format: Int): Array<Size>? {
        return _streamConfigMap.value?.getOutputSizes(format)
    }

    fun getHighResOutputSizes(format: Int): Array<Size>? {
        return _streamConfigMap.value?.getHighResolutionOutputSizes(format)
    }

    fun getMaxResolution(format: Int): Size? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val maxResMap = _cameraCharacteristics.value?.get(
                CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP_MAXIMUM_RESOLUTION
            )
            val ultraSizes = maxResMap?.getOutputSizes(format)
            val maxUltra = ultraSizes?.maxByOrNull { it.width * it.height }
            if (maxUltra != null) return maxUltra
        }

        val highResSizes = _streamConfigMap.value?.getHighResolutionOutputSizes(format)
        val maxHighRes = highResSizes?.maxByOrNull { it.width * it.height }
        if (maxHighRes != null) return maxHighRes

        val standardSizes = _streamConfigMap.value?.getOutputSizes(format)
        return standardSizes?.maxByOrNull { it.width * it.height }
    }

    companion object {
        private const val TAG = "CameraEngine"
    }
}

enum class CameraState {
    CLOSED, OPENED, ERROR
}

data class CameraInfo(
    val id: String,
    val facing: Int?,
    val maxJpegSize: Size?,
    val maxRawSize: Size?,
    val maxHighResJpeg: Size?,
    val maxUltraResJpeg: Size?,
    val bestResolution: Size?,
    val streamConfigMap: StreamConfigurationMap?
)

interface CameraStateCallback {
    fun onCameraOpened(camera: CameraDevice)
    fun onCameraDisconnected()
    fun onCameraError(errorCode: Int)
}
