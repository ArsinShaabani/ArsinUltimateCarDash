# ArsinUltimateCarDash ProGuard / R8 Rules
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Keep DeviceAdminReceiver & BroadcastReceivers
-keep public class ir.arsin.ultimatecardash.system.CarDeviceAdminReceiver { *; }
-keep public class ir.arsin.ultimatecardash.system.BootLaunchReceiver { *; }

# MapLibre 3D Native GL + OSMDroid Dual Map Engines
-keep class org.maplibre.** { *; }
-dontwarn org.maplibre.**
-keep class org.osmdroid.** { *; }
-dontwarn org.osmdroid.**

# Media3 / ExoPlayer
-dontwarn androidx.media3.**

# Keep Kotlin coroutines
-dontwarn kotlinx.coroutines.**
