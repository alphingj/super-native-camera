package com.supernativecamera.util

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.supernativecamera.settings.SettingsRepository
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

object FileUtils {

    fun createPhotoFile(
        context: Context,
        settings: SettingsRepository,
        extension: String
    ): File {
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val prefix = if (settings.isDetailedFilenames()) {
            val resolution = settings.getPhotoResolution()
            "SNC_${timestamp}_${resolution}"
        } else {
            "SNC_${timestamp}"
        }

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            // Use MediaStore
            val dir = Environment.DIRECTORY_DCIM
            val subDir = File(context.getExternalFilesDir(null), "SuperNativeCamera")
            subDir.mkdirs()
            File(subDir, "${prefix}.${extension}")
        } else {
            val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM)
            val subDir = File(dir, "SuperNativeCamera")
            subDir.mkdirs()
            File(subDir, "${prefix}.${extension}")
        }
    }

    fun createVideoFile(
        context: Context,
        settings: SettingsRepository
    ): File {
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val codec = settings.getVideoCodec()
        val resolution = settings.getVideoResolution()
        val prefix = if (settings.isDetailedFilenames()) {
            "SNC_${timestamp}_${resolution}_${codec}"
        } else {
            "SNC_${timestamp}"
        }

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val subDir = File(context.getExternalFilesDir(null), "SuperNativeCamera")
            subDir.mkdirs()
            File(subDir, "${prefix}.mp4")
        } else {
            val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM)
            val subDir = File(dir, "SuperNativeCamera")
            subDir.mkdirs()
            File(subDir, "${prefix}.mp4")
        }
    }

    fun createOutputDir(context: Context): File {
        val dir = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            File(context.getExternalFilesDir(null), "SuperNativeCamera")
        } else {
            val dcim = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM)
            File(dcim, "SuperNativeCamera")
        }
        dir.mkdirs()
        return dir
    }

    fun scanMediaFile(context: Context, file: File) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val mimeType = when {
                file.extension == "mp4" -> "video/mp4"
                file.extension == "jpg" || file.extension == "jpeg" -> "image/jpeg"
                file.extension == "dng" -> "image/x-adobe-dng"
                else -> "application/octet-stream"
            }

            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, file.name)
                put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                put(MediaStore.MediaColumns.RELATIVE_PATH,
                    Environment.DIRECTORY_DCIM + "/SuperNativeCamera")
            }

            context.contentResolver.insert(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                contentValues
            )
        }
    }
}
