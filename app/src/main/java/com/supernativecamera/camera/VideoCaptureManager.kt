package com.supernativecamera.camera

import android.content.Context
import android.media.*
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.util.Log
import android.util.Size
import android.view.Surface
import com.supernativecamera.settings.SettingsRepository
import com.supernativecamera.util.FileUtils
import java.io.File

class VideoCaptureManager(
    private val context: Context,
    private val settings: SettingsRepository
) {

    private var mediaRecorder: MediaRecorder? = null
    private var recorderThread: HandlerThread? = null
    private var recorderHandler: Handler? = null
    private var currentVideoFile: File? = null

    private var isRecording = false

    var onRecordingStarted: ((File) -> Unit)? = null
    var onRecordingStopped: ((File, Long) -> Unit)? = null
    var onRecordingError: ((String) -> Unit)? = null

    fun initialize() {
        recorderThread = HandlerThread("VideoRecorder").also { it.start() }
        recorderHandler = Handler(recorderThread!!.looper)
    }

    fun getRecorderSurface(): Surface? {
        return try {
            setupMediaRecorder()
            mediaRecorder?.surface
        } catch (e: Exception) {
            Log.e(TAG, "Failed to create recorder surface", e)
            null
        }
    }

    private fun setupMediaRecorder() {
        mediaRecorder?.release()

        val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }

        currentVideoFile = FileUtils.createVideoFile(context, settings)

        val videoSize = settings.getRecorderVideoSize()
        val fps = settings.getVideoFps()
        val bitrate = settings.getVideoBitrate()

        if (settings.getBitDepth() == "10BIT") {
            configureForHlgHdr(recorder, videoSize, fps, bitrate)
        } else {
            configureForSdr(recorder, videoSize, fps, bitrate)
        }

        recorder.setOutputFile(currentVideoFile!!.absolutePath)
        recorder.setAudioSource(settings.getRecorderAudioSource())

        val audioChannels = if (settings.getAudioChannelMode() == "MONO") 1 else 2
        recorder.setAudioChannels(audioChannels)
        recorder.setAudioSamplingRate(48000)
        recorder.setAudioEncodingBitRate(256000)

        try {
            recorder.prepare()
        } catch (e: Exception) {
            Log.e(TAG, "MediaRecorder prepare failed", e)
            onRecordingError?.invoke("Failed to prepare recorder: ${e.message}")
        }

        mediaRecorder = recorder
    }

    private fun configureForSdr(
        recorder: MediaRecorder,
        videoSize: Size,
        fps: Int,
        bitrate: Int
    ) {
        recorder.setVideoSource(MediaRecorder.VideoSource.SURFACE)
        recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)

        val codec = when (settings.getVideoCodec()) {
            "H264" -> MediaRecorder.VideoEncoder.H264
            else -> MediaRecorder.VideoEncoder.HEVC
        }

        recorder.setVideoEncoder(codec)
        recorder.setVideoSize(videoSize.width, videoSize.height)
        recorder.setVideoFrameRate(fps)
        recorder.setVideoEncodingBitRate(bitrate)
    }

    private fun configureForHlgHdr(
        recorder: MediaRecorder,
        videoSize: Size,
        fps: Int,
        bitrate: Int
    ) {
        recorder.setVideoSource(MediaRecorder.VideoSource.SURFACE)
        recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)

        recorder.setVideoEncoder(MediaRecorder.VideoEncoder.HEVC)
        recorder.setVideoSize(videoSize.width, videoSize.height)
        recorder.setVideoFrameRate(fps)

        val hdrBitrate = bitrate.coerceAtLeast(40_000_000)
        recorder.setVideoEncodingBitRate(hdrBitrate)
    }

    fun startRecording() {
        if (isRecording) return

        try {
            mediaRecorder?.start()
            isRecording = true
            currentVideoFile?.let { onRecordingStarted?.invoke(it) }
            Log.d(TAG, "Recording started: ${currentVideoFile?.absolutePath}")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start recording", e)
            onRecordingError?.invoke("Failed to start recording: ${e.message}")
        }
    }

    fun stopRecording(): Pair<File, Long>? {
        if (!isRecording) return null

        val startTime = System.currentTimeMillis()
        return try {
            mediaRecorder?.stop()
            isRecording = false
            val file = currentVideoFile ?: return null
            val duration = System.currentTimeMillis() - startTime
            onRecordingStopped?.invoke(file, duration)
            Log.d(TAG, "Recording stopped: ${file.absolutePath}")
            Pair(file, duration)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to stop recording", e)
            onRecordingError?.invoke("Failed to stop recording: ${e.message}")
            isRecording = false
            null
        }
    }

    fun getVideoSize(): Size {
        return settings.getRecorderVideoSize()
    }

    fun isRecordingActive(): Boolean = isRecording

    fun release() {
        try {
            if (isRecording) {
                mediaRecorder?.stop()
                isRecording = false
            }
            mediaRecorder?.release()
            mediaRecorder = null
            recorderThread?.quitSafely()
            recorderThread?.join()
            recorderThread = null
            recorderHandler = null
        } catch (e: Exception) {
            Log.e(TAG, "Error releasing recorder", e)
        }
    }

    companion object {
        private const val TAG = "VideoCaptureManager"
    }
}
