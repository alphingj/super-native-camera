# Proguard rules for Super Native Camera

# Keep Camera2 API classes
-keep class android.hardware.camera2.** { *; }

# Keep Compose
-keep class androidx.compose.** { *; }

# Keep native methods
-keepclasseswithmembernames class * {
    native <methods>;
}

# Keep JNI bridge
-keep class com.supernativecamera.processing.NativeLib { *; }

# Keep data classes
-keep class com.supernativecamera.camera.** { *; }
-keep class com.supernativecamera.settings.** { *; }

# Material 3
-keep class com.google.android.material.** { *; }

# Coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
