package com.supernativecamera.settings

import android.content.Context
import android.content.SharedPreferences
import android.media.MediaRecorder
import android.os.Build
import com.supernativecamera.R

class SettingsRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("super_native_camera_prefs", Context.MODE_PRIVATE)

    // ---- Video Settings ----

    fun getVideoResolution(): String = prefs.getString("video_resolution", "1080p") ?: "1080p"

    fun setVideoResolution(resolution: String) {
        prefs.edit().putString("video_resolution", resolution).apply()
    }

    fun getVideoFps(): Int = prefs.getInt("video_fps", 30)

    fun setVideoFps(fps: Int) {
        prefs.edit().putInt("video_fps", fps).apply()
    }

    fun getVideoCodec(): String = prefs.getString("video_codec", "H265") ?: "H265"

    fun setVideoCodec(codec: String) {
        prefs.edit().putString("video_codec", codec).apply()
    }

    fun getBitDepth(): String = prefs.getString("bit_depth", "8BIT") ?: "8BIT"

    fun setBitDepth(depth: String) {
        prefs.edit().putString("bit_depth", depth).apply()
    }

    fun getCustomBitrate8Bit(): Int = prefs.getInt("custom_bitrate_8bit", 40)

    fun setCustomBitrate8Bit(bitrate: Int) {
        prefs.edit().putInt("custom_bitrate_8bit", bitrate).apply()
    }

    fun getCustomBitrate10Bit(): Int = prefs.getInt("custom_bitrate_10bit", 60)

    fun setCustomBitrate10Bit(bitrate: Int) {
        prefs.edit().putInt("custom_bitrate_10bit", bitrate).apply()
    }

    fun getStabilizationMode(): String =
        prefs.getString("stabilization_mode", "AUTO") ?: "AUTO"

    fun setStabilizationMode(mode: String) {
        prefs.edit().putString("stabilization_mode", mode).apply()
    }

    fun getAudioSource(): String = prefs.getString("audio_source", "INTERNAL") ?: "INTERNAL"

    fun setAudioSource(source: String) {
        prefs.edit().putString("audio_source", source).apply()
    }

    fun getAudioChannelMode(): String =
        prefs.getString("audio_channel_mode", "STEREO") ?: "STEREO"

    fun setAudioChannelMode(mode: String) {
        prefs.edit().putString("audio_channel_mode", mode).apply()
    }

    // ---- Photo Settings ----

    fun getPhotoAspectRatio(): String =
        prefs.getString("photo_aspect_ratio", "RATIO_4_3") ?: "RATIO_4_3"

    fun setPhotoAspectRatio(ratio: String) {
        prefs.edit().putString("photo_aspect_ratio", ratio).apply()
    }

    fun getPhotoResolution(): String =
        prefs.getString("photo_resolution", "MAX_HARDWARE") ?: "MAX_HARDWARE"

    fun setPhotoResolution(resolution: String) {
        prefs.edit().putString("photo_resolution", resolution).apply()
    }

    fun getPhotoOutputFormat(): String =
        prefs.getString("photo_output_format", "JPEG") ?: "JPEG"

    fun setPhotoOutputFormat(format: String) {
        prefs.edit().putString("photo_output_format", format).apply()
    }

    fun getFlashMode(): String = prefs.getString("flash_mode", "OFF") ?: "OFF"

    fun setFlashMode(mode: String) {
        prefs.edit().putString("flash_mode", mode).apply()
    }

    fun isRawCaptureEnabled(): Boolean = prefs.getBoolean("raw_capture_enabled", true)

    fun setRawCaptureEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("raw_capture_enabled", enabled).apply()
    }

    // ---- Manual Controls ----

    fun isManualIsoEnabled(): Boolean = prefs.getBoolean("manual_iso_enabled", false)

    fun setManualIsoEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("manual_iso_enabled", enabled).apply()
    }

    fun getIsoValue(): Int = prefs.getInt("iso_value", 100)

    fun setIsoValue(iso: Int) {
        prefs.edit().putInt("iso_value", iso).apply()
    }

    fun isManualShutterEnabled(): Boolean = prefs.getBoolean("manual_shutter_enabled", false)

    fun setManualShutterEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("manual_shutter_enabled", enabled).apply()
    }

    fun getShutterSpeedNs(): Long = prefs.getLong("shutter_speed_ns", 33333333L)

    fun setShutterSpeedNs(ns: Long) {
        prefs.edit().putLong("shutter_speed_ns", ns).apply()
    }

    fun getShutterTimeNs(): Long {
        if (!isManualShutterEnabled()) return 0L
        return getShutterSpeedNs()
    }

    fun isManualFocusEnabled(): Boolean = prefs.getBoolean("manual_focus_enabled", false)

    fun setManualFocusEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("manual_focus_enabled", enabled).apply()
    }

    fun getFocusDistance(): Float = prefs.getFloat("focus_distance", 0f)

    fun setFocusDistance(distance: Float) {
        prefs.edit().putFloat("focus_distance", distance).apply()
    }

    fun getEvCompensation(): Int = prefs.getInt("ev_compensation", 0)

    fun setEvCompensation(ev: Int) {
        prefs.edit().putInt("ev_compensation", ev).apply()
    }

    fun isManualWbEnabled(): Boolean = prefs.getBoolean("manual_wb_enabled", false)

    fun setManualWbEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("manual_wb_enabled", enabled).apply()
    }

    fun getWhiteBalanceKelvin(): Int = prefs.getInt("white_balance_kelvin", 5500)

    fun setWhiteBalanceKelvin(kelvin: Int) {
        prefs.edit().putInt("white_balance_kelvin", kelvin).apply()
    }

    // ---- UI Settings ----

    fun getGridType(): String = prefs.getString("grid_type", "NONE") ?: "NONE"

    fun setGridType(type: String) {
        prefs.edit().putString("grid_type", type).apply()
    }

    fun getGridOpacity(): Int = prefs.getInt("grid_opacity", 30)

    fun setGridOpacity(opacity: Int) {
        prefs.edit().putInt("grid_opacity", opacity).apply()
    }

    fun isZebraEnabled(): Boolean = prefs.getBoolean("zebra_enabled", false)

    fun setZebraEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("zebra_enabled", enabled).apply()
    }

    fun getZebraThreshold(): Int = prefs.getInt("zebra_threshold", 240)

    fun setZebraThreshold(threshold: Int) {
        prefs.edit().putInt("zebra_threshold", threshold).apply()
    }

    // ---- Advanced Settings ----

    fun getLensBindingMode(): String =
        prefs.getString("lens_binding_mode", "AUTO") ?: "AUTO"

    fun setLensBindingMode(mode: String) {
        prefs.edit().putString("lens_binding_mode", mode).apply()
    }

    fun isForceOverrideEnabled(): Boolean = prefs.getBoolean("force_override", false)

    fun setForceOverrideEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("force_override", enabled).apply()
    }

    fun isDetailedFilenames(): Boolean = prefs.getBoolean("detailed_filenames", true)

    fun setDetailedFilenames(enabled: Boolean) {
        prefs.edit().putBoolean("detailed_filenames", enabled).apply()
    }

    fun isPreviewQuality720p(): Boolean = prefs.getBoolean("preview_quality_720p", false)

    fun setPreviewQuality720p(enabled: Boolean) {
        prefs.edit().putBoolean("preview_quality_720p", enabled).apply()
    }

    fun getAntiFlickerSetting(): String =
        prefs.getString("anti_flicker_setting", "AUTO") ?: "AUTO"

    fun setAntiFlickerSetting(setting: String) {
        prefs.edit().putString("anti_flicker_setting", setting).apply()
    }

    fun getOrientationSetting(): String =
        prefs.getString("orientation_setting", "AUTO") ?: "AUTO"

    fun setOrientationSetting(setting: String) {
        prefs.edit().putString("orientation_setting", setting).apply()
    }

    fun getUiDetailLevel(): String =
        prefs.getString("ui_detail_level", "STANDARD") ?: "STANDARD"

    fun setUiDetailLevel(level: String) {
        prefs.edit().putString("ui_detail_level", level).apply()
    }

    fun isShutterSoundEnabled(): Boolean = prefs.getBoolean("shutter_sound_enabled", true)

    fun setShutterSoundEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("shutter_sound_enabled", enabled).apply()
    }

    fun isHdrPhotoEnabled(): Boolean = prefs.getBoolean("hdr_photo_enabled", false)

    fun setHdrPhotoEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("hdr_photo_enabled", enabled).apply()
    }

    fun isHdrVideoEnabled(): Boolean = prefs.getBoolean("hdr_video_enabled", false)

    fun setHdrVideoEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("hdr_video_enabled", enabled).apply()
    }

    fun isExperimentalFeaturesEnabled(): Boolean =
        prefs.getBoolean("experimental_features_enabled", false)

    fun setExperimentalFeaturesEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("experimental_features_enabled", enabled).apply()
    }

    // ---- Helpers ----

    fun getVideoBitrate(): Int {
        return if (getBitDepth() == "10BIT") {
            getCustomBitrate10Bit() * 1_000_000
        } else {
            getCustomBitrate8Bit() * 1_000_000
        }
    }

    fun getRecorderVideoSize(): android.util.Size {
        return when (getVideoResolution()) {
            "720p" -> android.util.Size(1280, 720)
            "1080p" -> android.util.Size(1920, 1080)
            "4K" -> android.util.Size(3840, 2160)
            else -> android.util.Size(1920, 1080)
        }
    }

    fun getRecorderAudioSource(): Int {
        return when (getAudioSource()) {
            "USB" -> MediaRecorder.AudioSource.UNPROCESSED
            "BT" -> MediaRecorder.AudioSource.VOICE_COMMUNICATION
            else -> MediaRecorder.AudioSource.CAMCORDER
        }
    }

    fun resetAll() {
        prefs.edit().clear().apply()
    }
}
