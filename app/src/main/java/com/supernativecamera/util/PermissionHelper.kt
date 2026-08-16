package com.supernativecamera.util

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

object PermissionHelper {

    const val CAMERA_PERMISSION = Manifest.permission.CAMERA
    const val AUDIO_PERMISSION = Manifest.permission.RECORD_AUDIO
    const val LOCATION_PERMISSION = Manifest.permission.ACCESS_FINE_LOCATION

    val REQUIRED_PERMISSIONS = arrayOf(
        CAMERA_PERMISSION,
        AUDIO_PERMISSION
    )

    fun hasCameraPermission(activity: Activity): Boolean {
        return ContextCompat.checkSelfPermission(
            activity, CAMERA_PERMISSION
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun hasAudioPermission(activity: Activity): Boolean {
        return ContextCompat.checkSelfPermission(
            activity, AUDIO_PERMISSION
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun hasAllPermissions(activity: Activity): Boolean {
        return REQUIRED_PERMISSIONS.all {
            ContextCompat.checkSelfPermission(activity, it) ==
                PackageManager.PERMISSION_GRANTED
        }
    }

    fun requestPermissions(activity: Activity, requestCode: Int) {
        ActivityCompat.requestPermissions(activity, REQUIRED_PERMISSIONS, requestCode)
    }

    fun shouldShowRationale(activity: Activity): Boolean {
        return REQUIRED_PERMISSIONS.any {
            ActivityCompat.shouldShowRequestPermissionRationale(activity, it)
        }
    }
}
