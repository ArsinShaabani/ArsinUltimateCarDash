package ir.arsin.ultimatecardash

import android.app.Application
import org.maplibre.android.MapLibre

class CarDashApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Safe one-time MapLibre Native initialization for Android 8.0+ (API 26+)
        runCatching { MapLibre.getInstance(this) }
    }
}
