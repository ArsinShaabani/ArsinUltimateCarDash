# ArsinUltimateCarDash ProGuard / R8 Rules
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Keep DeviceAdminReceiver & BroadcastReceivers
-keep public class ir.arsin.ultimatecardash.system.CarDeviceAdminReceiver { *; }
-keep public class ir.arsin.ultimatecardash.system.BootLaunchReceiver { *; }

# MapLibre Native Android
-keep class org.maplibre.android.** { *; }
-dontwarn org.maplibre.android.**

# Media3 / ExoPlayer
-dontwarn androidx.media3.**

# Keep Kotlin coroutines
-dontwarn kotlinx.coroutines.**
