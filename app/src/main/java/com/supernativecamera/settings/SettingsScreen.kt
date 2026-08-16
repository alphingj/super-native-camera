package com.supernativecamera.settings

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.supernativecamera.ui.theme.SuperNativeCameraTheme

class SettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            SuperNativeCameraTheme {
                SettingsScreen(onBack = { finish() })
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val settings = remember { SettingsRepository(context) }

    var videoResolution by remember { mutableStateOf(settings.getVideoResolution()) }
    var videoFps by remember { mutableIntStateOf(settings.getVideoFps()) }
    var videoCodec by remember { mutableStateOf(settings.getVideoCodec()) }
    var bitDepth by remember { mutableStateOf(settings.getBitDepth()) }
    var customBitrate8Bit by remember { mutableIntStateOf(settings.getCustomBitrate8Bit()) }
    var customBitrate10Bit by remember { mutableIntStateOf(settings.getCustomBitrate10Bit()) }
    var stabilizationMode by remember { mutableStateOf(settings.getStabilizationMode()) }
    var audioSource by remember { mutableStateOf(settings.getAudioSource()) }
    var audioChannelMode by remember { mutableStateOf(settings.getAudioChannelMode()) }
    var photoAspectRatio by remember { mutableStateOf(settings.getPhotoAspectRatio()) }
    var photoResolution by remember { mutableStateOf(settings.getPhotoResolution()) }
    var photoOutputFormat by remember { mutableStateOf(settings.getPhotoOutputFormat()) }
    var flashMode by remember { mutableStateOf(settings.getFlashMode()) }
    var rawCaptureEnabled by remember { mutableStateOf(settings.isRawCaptureEnabled()) }
    var gridType by remember { mutableStateOf(settings.getGridType()) }
    var gridOpacity by remember { mutableIntStateOf(settings.getGridOpacity()) }
    var zebraEnabled by remember { mutableStateOf(settings.isZebraEnabled()) }
    var zebraThreshold by remember { mutableIntStateOf(settings.getZebraThreshold()) }
    var antiFlicker by remember { mutableStateOf(settings.getAntiFlickerSetting()) }
    var orientationSetting by remember { mutableStateOf(settings.getOrientationSetting()) }
    var shutterSoundEnabled by remember { mutableStateOf(settings.isShutterSoundEnabled()) }
    var detailedFilenames by remember { mutableStateOf(settings.isDetailedFilenames()) }
    var experimentalEnabled by remember { mutableStateOf(settings.isExperimentalFeaturesEnabled()) }
    var lensBindingMode by remember { mutableStateOf(settings.getLensBindingMode()) }
    var forceOverride by remember { mutableStateOf(settings.isForceOverrideEnabled()) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .background(MaterialTheme.colorScheme.surface)
        ) {
            // Video Section
            SettingsSection("Video") {
                SettingsOption(
                    title = "Resolution",
                    options = listOf("720p", "1080p", "4K"),
                    currentValue = videoResolution,
                    onSelect = {
                        videoResolution = it
                        settings.setVideoResolution(it)
                    }
                )
                SettingsOption(
                    title = "Frame Rate",
                    options = listOf("24", "25", "30", "60"),
                    currentValue = videoFps.toString(),
                    onSelect = {
                        videoFps = it.toInt()
                        settings.setVideoFps(videoFps)
                    }
                )
                SettingsOption(
                    title = "Codec",
                    options = listOf("H264", "H265", "AV1"),
                    currentValue = videoCodec,
                    onSelect = {
                        videoCodec = it
                        settings.setVideoCodec(it)
                    }
                )
                SettingsOption(
                    title = "Bit Depth",
                    options = listOf("8BIT", "10BIT"),
                    currentValue = bitDepth,
                    onSelect = {
                        bitDepth = it
                        settings.setBitDepth(it)
                    }
                )
                SettingsSlider(
                    title = if (bitDepth == "10BIT") "Bitrate (10-bit)" else "Bitrate (8-bit)",
                    value = if (bitDepth == "10BIT") customBitrate10Bit.toFloat() else customBitrate8Bit.toFloat(),
                    valueRange = 10f..100f,
                    onValueChange = {
                        if (bitDepth == "10BIT") {
                            customBitrate10Bit = it.toInt()
                            settings.setCustomBitrate10Bit(it.toInt())
                        } else {
                            customBitrate8Bit = it.toInt()
                            settings.setCustomBitrate8Bit(it.toInt())
                        }
                    },
                    valueText = if (bitDepth == "10BIT") "${customBitrate10Bit} Mbps" else "${customBitrate8Bit} Mbps"
                )
                SettingsOption(
                    title = "Stabilization",
                    options = listOf("AUTO", "NONE", "OIS_ONLY", "EIS_ONLY", "OIS_AND_EIS"),
                    currentValue = stabilizationMode,
                    onSelect = {
                        stabilizationMode = it
                        settings.setStabilizationMode(it)
                    }
                )
                SettingsOption(
                    title = "Audio Source",
                    options = listOf("INTERNAL", "USB", "BT"),
                    currentValue = audioSource,
                    onSelect = {
                        audioSource = it
                        settings.setAudioSource(it)
                    }
                )
                SettingsOption(
                    title = "Audio Channels",
                    options = listOf("STEREO", "MONO"),
                    currentValue = audioChannelMode,
                    onSelect = {
                        audioChannelMode = it
                        settings.setAudioChannelMode(it)
                    }
                )
            }

            // Photo Section
            SettingsSection("Photo") {
                SettingsOption(
                    title = "Aspect Ratio",
                    options = listOf("RATIO_4_3", "RATIO_16_9"),
                    currentValue = photoAspectRatio,
                    onSelect = {
                        photoAspectRatio = it
                        settings.setPhotoAspectRatio(it)
                    }
                )
                SettingsOption(
                    title = "Resolution",
                    options = listOf("OPTIMISED", "MAX_HARDWARE"),
                    currentValue = photoResolution,
                    onSelect = {
                        photoResolution = it
                        settings.setPhotoResolution(it)
                    }
                )
                SettingsOption(
                    title = "Format",
                    options = listOf("JPEG", "PNG", "WEBP"),
                    currentValue = photoOutputFormat,
                    onSelect = {
                        photoOutputFormat = it
                        settings.setPhotoOutputFormat(it)
                    }
                )
                SettingsOption(
                    title = "Flash",
                    options = listOf("OFF", "AUTO", "ON"),
                    currentValue = flashMode,
                    onSelect = {
                        flashMode = it
                        settings.setFlashMode(it)
                    }
                )
                SettingsToggle(
                    title = "RAW Capture",
                    subtitle = "Save DNG files alongside JPEG",
                    checked = rawCaptureEnabled,
                    onCheckedChange = {
                        rawCaptureEnabled = it
                        settings.setRawCaptureEnabled(it)
                    }
                )
            }

            // UI Section
            SettingsSection("UI") {
                SettingsOption(
                    title = "Grid Overlay",
                    options = listOf("NONE", "THIRDS", "FOURTHS", "GOLDEN", "CROSS"),
                    currentValue = gridType,
                    onSelect = {
                        gridType = it
                        settings.setGridType(it)
                    }
                )
                SettingsSlider(
                    title = "Grid Opacity",
                    value = gridOpacity.toFloat(),
                    valueRange = 0f..100f,
                    onValueChange = {
                        gridOpacity = it.toInt()
                        settings.setGridOpacity(it.toInt())
                    },
                    valueText = "$gridOpacity%"
                )
                SettingsToggle(
                    title = "Zebra Stripes",
                    subtitle = "Highlight overexposed areas",
                    checked = zebraEnabled,
                    onCheckedChange = {
                        zebraEnabled = it
                        settings.setZebraEnabled(it)
                    }
                )
                SettingsToggle(
                    title = "Shutter Sound",
                    checked = shutterSoundEnabled,
                    onCheckedChange = {
                        shutterSoundEnabled = it
                        settings.setShutterSoundEnabled(it)
                    }
                )
                SettingsToggle(
                    title = "Detailed Filenames",
                    subtitle = "Include resolution/codec in filenames",
                    checked = detailedFilenames,
                    onCheckedChange = {
                        detailedFilenames = it
                        settings.setDetailedFilenames(it)
                    }
                )
            }

            // Advanced Section
            SettingsSection("Advanced") {
                SettingsOption(
                    title = "Anti-Flicker",
                    options = listOf("AUTO", "50HZ", "60HZ", "OFF"),
                    currentValue = antiFlicker,
                    onSelect = {
                        antiFlicker = it
                        settings.setAntiFlickerSetting(it)
                    }
                )
                SettingsOption(
                    title = "Orientation",
                    options = listOf("AUTO", "LANDSCAPE", "PORTRAIT"),
                    currentValue = orientationSetting,
                    onSelect = {
                        orientationSetting = it
                        settings.setOrientationSetting(it)
                    }
                )
                SettingsOption(
                    title = "Lens Binding",
                    options = listOf("AUTO", "DIRECT", "COMPATIBILITY"),
                    currentValue = lensBindingMode,
                    onSelect = {
                        lensBindingMode = it
                        settings.setLensBindingMode(it)
                    }
                )
                SettingsToggle(
                    title = "Force Override",
                    subtitle = "Bypass resolution validation",
                    checked = forceOverride,
                    onCheckedChange = {
                        forceOverride = it
                        settings.setForceOverrideEnabled(it)
                    }
                )
                SettingsToggle(
                    title = "Experimental Features",
                    checked = experimentalEnabled,
                    onCheckedChange = {
                        experimentalEnabled = it
                        settings.setExperimentalFeaturesEnabled(it)
                    }
                )
            }

            // Reset button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Button(
                    onClick = {
                        settings.resetAll()
                        // Reset all local states
                        videoResolution = settings.getVideoResolution()
                        videoFps = settings.getVideoFps()
                        videoCodec = settings.getVideoCodec()
                        bitDepth = settings.getBitDepth()
                        customBitrate8Bit = settings.getCustomBitrate8Bit()
                        customBitrate10Bit = settings.getCustomBitrate10Bit()
                        stabilizationMode = settings.getStabilizationMode()
                        audioSource = settings.getAudioSource()
                        audioChannelMode = settings.getAudioChannelMode()
                        photoAspectRatio = settings.getPhotoAspectRatio()
                        photoResolution = settings.getPhotoResolution()
                        photoOutputFormat = settings.getPhotoOutputFormat()
                        flashMode = settings.getFlashMode()
                        rawCaptureEnabled = settings.isRawCaptureEnabled()
                        gridType = settings.getGridType()
                        gridOpacity = settings.getGridOpacity()
                        zebraEnabled = settings.isZebraEnabled()
                        zebraThreshold = settings.getZebraThreshold()
                        antiFlicker = settings.getAntiFlickerSetting()
                        orientationSetting = settings.getOrientationSetting()
                        shutterSoundEnabled = settings.isShutterSoundEnabled()
                        detailedFilenames = settings.isDetailedFilenames()
                        experimentalEnabled = settings.isExperimentalFeaturesEnabled()
                        lensBindingMode = settings.getLensBindingMode()
                        forceOverride = settings.isForceOverrideEnabled()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Reset to Defaults")
                }
            }
        }
    }
}

@Composable
fun SettingsSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(8.dp)
        ) {
            content()
        }
    }
}

@Composable
fun SettingsOption(
    title: String,
    options: List<String>,
    currentValue: String,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = true }
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = currentValue,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = option,
                            color = if (option == currentValue) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurface
                        )
                    },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
fun SettingsSlider(
    title: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    valueText: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = valueText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun SettingsToggle(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            subtitle?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}
