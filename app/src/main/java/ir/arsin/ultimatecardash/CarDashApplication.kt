package ir.arsin.ultimatecardash

import android.app.Application
import org.osmdroid.config.Configuration
import java.io.File

class CarDashApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Initialize OSMDroid automotive offline tile cache & compliant User-Agent (Android 8.0+ / API 26+)
        runCatching {
            val cfg = Configuration.getInstance()
            cfg.userAgentValue = "ArsinUltimateCarDash/3.0 (Android Automotive Cockpit)"
            val baseDir = File(cacheDir, "osmdroid").apply { mkdirs() }
            cfg.osmdroidBasePath = baseDir
            cfg.osmdroidTileCache = File(baseDir, "tiles").apply { mkdirs() }
            cfg.tileFileSystemCacheMaxBytes = 128L * 1024L * 1024L // 128 MB automatic offline road cache
            cfg.tileDownloadThreads = 6
        }
    }
}
