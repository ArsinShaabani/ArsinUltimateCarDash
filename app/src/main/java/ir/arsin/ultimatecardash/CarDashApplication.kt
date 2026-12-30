package ir.arsin.ultimatecardash

import android.app.ActivityManager
import android.app.Application
import android.content.Context
import org.maplibre.android.MapLibre
import org.osmdroid.config.Configuration
import java.io.File

class CarDashApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // 1. Initialize OSMDroid 2D offline SQLite road tile cache (works on ALL Android 8.0+ / GLES 2.0+ devices)
        runCatching {
            val cfg = Configuration.getInstance()
            cfg.userAgentValue = "ArsinUltimateCarDash/3.1 (Android Automotive Cockpit)"
            val baseDir = File(cacheDir, "osmdroid").apply { mkdirs() }
            cfg.osmdroidBasePath = baseDir
            cfg.osmdroidTileCache = File(baseDir, "tiles").apply { mkdirs() }
            cfg.tileFileSystemCacheMaxBytes = 128L * 1024L * 1024L // 128 MB automatic offline road cache
            cfg.tileDownloadThreads = 6
        }
        // 2. Initialize MapLibre Native 3D Vector Engine on OpenGL ES 3.0+ devices (smartphones & modern head units)
        runCatching {
            val am = getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            val glVer = am?.deviceConfigurationInfo?.reqGlEsVersion ?: 0
            if (glVer >= 0x30000) {
                MapLibre.getInstance(this)
            }
        }
    }
}
