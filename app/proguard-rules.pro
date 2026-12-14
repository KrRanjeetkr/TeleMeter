# Add project specific ProGuard rules here.

# Keep Room entities / DAOs metadata
-keep class com.trident.telemetry.data.local.entity.** { *; }
-keepclassmembers class com.trident.telemetry.data.local.entity.** { *; }

# Hilt
-keep class dagger.hilt.** { *; }
-keep class javax.inject.** { *; }
-keep class * extends androidx.hilt.work.HiltWorker

# Kotlin coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}

# Keep Compose
-keep class androidx.compose.** { *; }

# Keep model classes used in serialization/StateFlow
-keep class com.trident.telemetry.domain.model.** { *; }
