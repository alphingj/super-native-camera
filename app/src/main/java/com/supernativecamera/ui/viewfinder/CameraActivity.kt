package com.supernativecamera.ui.viewfinder

import android.content.Intent
import android.graphics.SurfaceTexture
import android.hardware.camera2.*
import android.hardware.camera2.params.MeteringRectangle
import android.os.Bundle
import android.os.Handler
import android.os.HandlerThread
import android.util.Log
import android.util.Size
import android.view.*
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.supernativecamera.R
import com.supernativecamera.camera.*
import com.supernativecamera.settings.SettingsActivity
import com.supernativecamera.settings.SettingsRepository
import com.supernativecamera.ui.overlays.FocusRingView
import com.supernativecamera.ui.overlays.GridView
import com.supernativecamera.ui.overlays.ZebraView
import com.supernativecamera.util.PermissionHelper
import java.util.concurrent.Semaphore
import java.util.concurrent.TimeUnit

class CameraActivity : AppCompatActivity() {

    private lateinit var cameraEngine: CameraEngine
    private lateinit var settings: SettingsRepository
    private lateinit var stillCaptureManager: StillCaptureManager
    private lateinit var videoCaptureManager: VideoCaptureManager

    private lateinit var textureView: TextureView
    private lateinit var gridView: GridView
    private lateinit var zebraView: ZebraView
    private lateinit var focusRingView: FocusRingView
    private lateinit var btnCapture: View
    private lateinit var btnRecord: View
    private lateinit var btnSwitchCamera: ImageButton
    private lateinit var btnSettings: ImageButton
    private lateinit var tvResolution: TextView
    private lateinit var tvStorageRemaining: TextView
    private lateinit var tvZoom: TextView
    private lateinit var tvRecordingTime: TextView
    private lateinit var recordingIndicator: LinearLayout
    private lateinit var modeToggle: LinearLayout
    private lateinit var tvVideoMode: TextView
    private lateinit var tvPhotoMode: TextView

    private var previewSurface: Surface? = null
    private var isVideoMode = false
    private var isRecording = false
    private var recordingStartTime = 0L

    private val cameraOpenCloseLock = Semaphore(1)
    private var backgroundThread: HandlerThread? = null
    private var backgroundHandler: Handler? = null

    private var captureSession: CameraCaptureSession? = null
    private var previewRequestBuilder: CaptureRequest.Builder? = null
    private var previewRequest: CaptureRequest? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_camera)

        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_FULLSCREEN or
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
        )

        settings = SettingsRepository(this)
        cameraEngine = CameraEngine(this)
        stillCaptureManager = StillCaptureManager(this, settings)
        videoCaptureManager = VideoCaptureManager(this, settings)
        videoCaptureManager.initialize()

        initViews()
        setupClickListeners()

        if (PermissionHelper.hasAllPermissions(this)) {
            startCamera()
        } else {
            PermissionHelper.requestPermissions(this, REQUEST_PERMISSIONS)
        }
    }

    private fun initViews() {
        textureView = findViewById(R.id.textureView)
        gridView = findViewById(R.id.gridView)
        zebraView = findViewById(R.id.zebraView)
        focusRingView = findViewById(R.id.focusRingView)
        btnCapture = findViewById(R.id.btnCapture)
        btnRecord = findViewById(R.id.btnRecord)
        btnSwitchCamera = findViewById(R.id.btnSwitchCamera)
        btnSettings = findViewById(R.id.btnSettings)
        tvResolution = findViewById(R.id.tvResolution)
        tvStorageRemaining = findViewById(R.id.tvStorageRemaining)
        tvZoom = findViewById(R.id.tvZoom)
        tvRecordingTime = findViewById(R.id.tvRecordingTime)
        recordingIndicator = findViewById(R.id.recordingIndicator)
        modeToggle = findViewById(R.id.modeToggle)
        tvVideoMode = findViewById(R.id.tvVideoMode)
        tvPhotoMode = findViewById(R.id.tvPhotoMode)

        gridView.configure(settings)
        if (settings.isZebraEnabled()) {
            zebraView.visibility = View.VISIBLE
            zebraView.configure(settings)
        }
    }

    private fun setupClickListeners() {
        btnCapture.setOnClickListener {
            if (isVideoMode) {
                toggleVideoRecording()
            } else {
                captureStillImage()
            }
        }

        tvVideoMode.setOnClickListener { switchToVideoMode() }
        tvPhotoMode.setOnClickListener { switchToPhotoMode() }
        btnSwitchCamera.setOnClickListener { switchCamera() }
        btnSettings.setOnClickListener { openSettings() }

        val scaleDetector = ScaleGestureDetector(this,
            object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
                override fun onScale(detector: ScaleGestureDetector): Boolean {
                    val currentZoom = cameraEngine.zoomRatio.value
                    val newZoom = currentZoom * detector.scaleFactor
                    cameraEngine.setZoom(newZoom)
                    updateZoomDisplay()
                    return true
                }
            })

        textureView.setOnTouchListener { _, event ->
            scaleDetector.onTouchEvent(event)
            if (event.action == MotionEvent.ACTION_DOWN) {
                handleTouchFocus(event.x, event.y)
            }
            true
        }
    }

    private fun startCamera() {
        backgroundThread = HandlerThread("CameraBackground").also { it.start() }
        backgroundHandler = Handler(backgroundThread!!.looper)

        textureView.surfaceTextureListener = object : TextureView.SurfaceTextureListener {
            override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
                openCamera()
            }

            override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
                configureTransform(width, height)
            }

            override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean = true
            override fun onSurfaceTextureUpdated(surface: SurfaceTexture) {}
        }
    }

    private fun openCamera() {
        if (!PermissionHelper.hasAllPermissions(this)) return

        cameraEngine.initialize()
        val cameraId = cameraEngine.availableCameras.firstOrNull {
            it.facing == CameraCharacteristics.LENS_FACING_BACK
        }?.id ?: cameraEngine.availableCameras.firstOrNull()?.id ?: return

        cameraEngine.openCamera(cameraId, object : CameraStateCallback {
            override fun onCameraOpened(camera: CameraDevice) {
                runOnUiThread {
                    tvResolution.text = getResolutionLabel()
                    updateStorageDisplay()
                }
                createCameraSession()
            }

            override fun onCameraDisconnected() {
                runOnUiThread { finish() }
            }

            override fun onCameraError(errorCode: Int) {
                Log.e(TAG, "Camera error: $errorCode")
                runOnUiThread {
                    Toast.makeText(this@CameraActivity, "Camera error: $errorCode", Toast.LENGTH_SHORT).show()
                }
            }
        })
    }

    private fun createCameraSession() {
        val surfaceTexture = textureView.surfaceTexture ?: return
        surfaceTexture.setDefaultBufferSize(1920, 1080)
        previewSurface = Surface(surfaceTexture)

        val surfaces = mutableListOf(previewSurface!!)
        if (!isVideoMode) {
            surfaces.addAll(stillCaptureManager.getSurfaces(cameraEngine))
        }

        cameraEngine.createCaptureSession(surfaces, object : CameraCaptureSession.StateCallback() {
            override fun onConfigured(session: CameraCaptureSession) {
                captureSession = session
                updatePreview()
            }

            override fun onConfigureFailed(session: CameraCaptureSession) {
                Log.e(TAG, "Capture session configuration failed")
                createPreviewOnlySession()
            }
        })
    }

    private fun createPreviewOnlySession() {
        val surfaceTexture = textureView.surfaceTexture ?: return
        surfaceTexture.setDefaultBufferSize(1920, 1080)
        previewSurface = Surface(surfaceTexture)

        cameraEngine.createCaptureSession(listOf(previewSurface!!), object : CameraCaptureSession.StateCallback() {
            override fun onConfigured(session: CameraCaptureSession) {
                captureSession = session
                updatePreview()
            }

            override fun onConfigureFailed(session: CameraCaptureSession) {
                Log.e(TAG, "Preview session configuration failed")
            }
        })
    }

    private fun updatePreview() {
        val session = captureSession ?: return
        val surface = previewSurface ?: return

        previewRequestBuilder = cameraEngine.getCameraDevice()?.let {
            it.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW).apply {
                addTarget(surface)
                set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE)
                set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON)
            }
        }

        previewRequest = previewRequestBuilder?.build()
        session.setRepeatingRequest(previewRequest!!, object : CameraCaptureSession.CaptureCallback() {
            override fun onCaptureCompleted(
                session: CameraCaptureSession,
                request: CaptureRequest,
                result: TotalCaptureResult
            ) {
                val iso = result.get(CaptureResult.SENSOR_SENSITIVITY)
                val exposure = result.get(CaptureResult.SENSOR_EXPOSURE_TIME)
                val focus = result.get(CaptureResult.LENS_FOCUS_DISTANCE)
                val ev = result.get(CaptureResult.CONTROL_AE_EXPOSURE_COMPENSATION)

                runOnUiThread {
                    updateManualIndicators(iso, exposure, focus, ev)
                }
            }
        }, backgroundHandler)
    }

    private fun handleTouchFocus(x: Float, y: Float) {
        val session = captureSession ?: return
        val surface = previewSurface ?: return

        focusRingView.show(x, y, false)

        val builder = cameraEngine.getCameraDevice()?.let {
            it.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW).apply {
                addTarget(surface)

                val meteringRect = MeteringRectangle(
                    (x - 50).toInt().coerceAtLeast(0),
                    (y - 50).toInt().coerceAtLeast(0),
                    100, 100,
                    MeteringRectangle.METERING_WEIGHT_MAX
                )
                set(CaptureRequest.CONTROL_AF_REGIONS, arrayOf(meteringRect))
                set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_AUTO)
                set(CaptureRequest.CONTROL_AE_REGIONS, arrayOf(meteringRect))
            }
        } ?: return

        session.capture(builder.build(), object : CameraCaptureSession.CaptureCallback() {
            override fun onCaptureCompleted(
                session: CameraCaptureSession,
                request: CaptureRequest,
                result: TotalCaptureResult
            ) {
                val afState = result.get(CaptureResult.CONTROL_AF_STATE)
                val aeState = result.get(CaptureResult.CONTROL_AE_STATE)

                val locked = afState == CaptureResult.CONTROL_AF_STATE_FOCUSED_LOCKED ||
                    afState == CaptureResult.CONTROL_AF_STATE_NOT_FOCUSED_LOCKED ||
                    aeState == CaptureResult.CONTROL_AE_STATE_LOCKED

                runOnUiThread {
                    focusRingView.show(x, y, locked)
                }

                previewRequestBuilder?.let {
                    it.set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE)
                    session.setRepeatingRequest(it.build(), null, backgroundHandler)
                }
            }
        }, backgroundHandler)
    }

    private fun captureStillImage() {
        val session = captureSession ?: return

        val request = stillCaptureManager.buildCaptureRequest(cameraEngine) ?: return

        session.capture(request, object : CameraCaptureSession.CaptureCallback() {
            override fun onCaptureCompleted(
                session: CameraCaptureSession,
                request: CaptureRequest,
                result: TotalCaptureResult
            ) {
                stillCaptureManager.setPendingCaptureResult(result)

                runOnUiThread {
                    Toast.makeText(this@CameraActivity, "Photo captured!", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onCaptureFailed(
                session: CameraCaptureSession,
                request: CaptureRequest,
                failure: CaptureFailure
            ) {
                runOnUiThread {
                    Toast.makeText(this@CameraActivity, "Capture failed", Toast.LENGTH_SHORT).show()
                }
            }
        }, backgroundHandler)
    }

    private fun toggleVideoRecording() {
        if (isRecording) {
            stopVideoRecording()
        } else {
            startVideoRecording()
        }
    }

    private fun startVideoRecording() {
        val session = captureSession ?: return
        val surface = previewSurface ?: return

        val recorderSurface = videoCaptureManager.getRecorderSurface() ?: return

        cameraEngine.createCaptureSession(
            listOf(surface, recorderSurface),
            object : CameraCaptureSession.StateCallback() {
                override fun onConfigured(session: CameraCaptureSession) {
                    captureSession = session

                    val request = cameraEngine.createVideoRecordRequest(
                        listOf(surface, recorderSurface),
                        settings
                    ) ?: return

                    session.setRepeatingRequest(request, null, backgroundHandler)
                    videoCaptureManager.startRecording()

                    isRecording = true
                    recordingStartTime = System.currentTimeMillis()

                    runOnUiThread {
                        recordingIndicator.visibility = View.VISIBLE
                        btnRecord.setBackgroundResource(R.drawable.btn_record_active_bg)
                        updateRecordingTime()
                    }
                }

                override fun onConfigureFailed(session: CameraCaptureSession) {
                    runOnUiThread {
                        Toast.makeText(this@CameraActivity, "Failed to start recording", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        )
    }

    private fun stopVideoRecording() {
        videoCaptureManager.stopRecording()
        isRecording = false

        runOnUiThread {
            recordingIndicator.visibility = View.GONE
            btnRecord.setBackgroundResource(R.drawable.btn_record_bg)
        }

        createCameraSession()
        Toast.makeText(this, "Video saved!", Toast.LENGTH_SHORT).show()
    }

    private fun updateRecordingTime() {
        if (!isRecording) return

        val elapsed = System.currentTimeMillis() - recordingStartTime
        val seconds = (elapsed / 1000) % 60
        val minutes = (elapsed / 60000) % 60
        val hours = elapsed / 3600000

        tvRecordingTime.text = if (hours > 0) {
            String.format("%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format("%02d:%02d", minutes, seconds)
        }

        Handler(mainLooper).postDelayed({ updateRecordingTime() }, 1000)
    }

    private fun switchToVideoMode() {
        if (isVideoMode) return
        isVideoMode = true

        tvVideoMode.setTextColor(getColor(android.R.color.white))
        tvPhotoMode.setTextColor(getColor(R.color.camera_text_dim))

        btnRecord.visibility = View.VISIBLE
        btnCapture.visibility = View.GONE

        createCameraSession()
    }

    private fun switchToPhotoMode() {
        if (!isVideoMode) return
        isVideoMode = false

        tvPhotoMode.setTextColor(getColor(android.R.color.white))
        tvVideoMode.setTextColor(getColor(R.color.camera_text_dim))

        btnRecord.visibility = View.GONE
        btnCapture.visibility = View.VISIBLE

        createCameraSession()
    }

    private fun switchCamera() {
        cameraEngine.switchCamera(object : CameraStateCallback {
            override fun onCameraOpened(camera: CameraDevice) {
                runOnUiThread {
                    tvResolution.text = getResolutionLabel()
                }
                createCameraSession()
            }

            override fun onCameraDisconnected() {
                runOnUiThread { finish() }
            }

            override fun onCameraError(errorCode: Int) {
                runOnUiThread {
                    Toast.makeText(this@CameraActivity, "Camera switch failed", Toast.LENGTH_SHORT).show()
                }
            }
        })
    }

    private fun openSettings() {
        startActivity(Intent(this, SettingsActivity::class.java))
    }

    private fun getResolutionLabel(): String {
        val info = cameraEngine.getCameraInfo(cameraEngine.currentCameraId.value ?: return "N/A")
        val bestSize = info?.bestResolution ?: return "N/A"
        val megapixels = (bestSize.width.toLong() * bestSize.height.toLong()) / 1_000_000.0
        return String.format("%.0fMP (%dx%d)", megapixels, bestSize.width, bestSize.height)
    }

    private fun updateStorageDisplay() {
        val dir = getExternalFilesDir(null)
        if (dir != null) {
            val freeBytes = dir.freeSpace
            val freeGB = freeBytes / (1024.0 * 1024.0 * 1024.0)
            tvStorageRemaining.text = String.format("REMAIN: %.1fGB", freeGB)
        }
    }

    private fun updateZoomDisplay() {
        val zoom = cameraEngine.zoomRatio.value
        tvZoom.text = String.format("%.1fx", zoom)
        tvZoom.visibility = if (zoom > 1.0f) View.VISIBLE else View.GONE
    }

    private fun updateManualIndicators(iso: Int?, exposure: Long?, focus: Float?, ev: Int?) {
        // Update manual control indicators based on current capture result
    }

    private fun configureTransform(viewWidth: Int, viewHeight: Int) {
        @Suppress("DEPRECATION")
        val rotation = windowManager.defaultDisplay.rotation
        val matrix = android.graphics.Matrix()
        matrix.setRotate(rotation.toFloat(), viewWidth / 2f, viewHeight / 2f)
        textureView.setTransform(matrix)
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_PERMISSIONS) {
            if (PermissionHelper.hasAllPermissions(this)) {
                startCamera()
            } else {
                Toast.makeText(this, R.string.permission_required, Toast.LENGTH_LONG).show()
                finish()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (PermissionHelper.hasAllPermissions(this) && textureView.isAvailable) {
            openCamera()
        }
    }

    override fun onPause() {
        if (isRecording) {
            stopVideoRecording()
        }
        cameraEngine.closeCamera()
        super.onPause()
    }

    override fun onDestroy() {
        videoCaptureManager.release()
        cameraEngine.destroy()
        backgroundThread?.quitSafely()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "CameraActivity"
        private const val REQUEST_PERMISSIONS = 10
    }
}
