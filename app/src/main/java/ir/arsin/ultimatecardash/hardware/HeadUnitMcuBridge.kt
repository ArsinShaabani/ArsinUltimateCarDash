package ir.arsin.ultimatecardash.hardware

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import ir.arsin.ultimatecardash.core.InstalledAndroidApp

/**
 * Aftermarket Chinese Android Head Unit MCU Bridge.
 * Automatically identifies popular car unit platforms (FYT UIS7862/7870, Topway TS10/TS18,
 * Allwinner T3/T5, XYAuto/MTK AC8227L, Qualcomm KSW) and bridges native MCU apps
 * (FM Radio, BT Hands-Free, DSP Equalizer, Reverse/360 Cam, Car Info) + full App Drawer.
 */
class HeadUnitMcuBridge(private val context: Context) {

    enum class Platform(val displayName: String) {
        FYT("FYT / UIS7862 / Mekede / Teyes"),
        TOPWAY_TS("Topway TS10 / TS18 / Forfan"),
        XYAUTO_MTK("XYAuto / MTK AC8227L / Jitu"),
        ALLWINNER("Allwinner T3 / T5 / T8"),
        QUALCOMM_KSW("Qualcomm Snapdragon / KSW"),
        GENERIC("Generic Android Head Unit")
    }

    private val pm: PackageManager = context.packageManager

    fun detectPlatform(): Platform {
        val pkgs = getInstalledPackageNames()
        val board = "${Build.BOARD} ${Build.HARDWARE} ${Build.MANUFACTURER} ${Build.MODEL}".lowercase()
        return when {
            pkgs.any { it.startsWith("com.syu.") } || board.contains("uis7862") || board.contains("fyt") -> Platform.FYT
            pkgs.any { it.startsWith("com.ts.") || it.startsWith("com.forfan.") } || board.contains("ts10") || board.contains("ts18") -> Platform.TOPWAY_TS
            pkgs.any { it.startsWith("com.xyauto.") || it.startsWith("com.atc.") } || board.contains("ac8227") -> Platform.XYAUTO_MTK
            pkgs.any { it.startsWith("com.tw.") } || board.contains("allwinner") || board.contains("sun50i") -> Platform.ALLWINNER
            pkgs.any { it.startsWith("com.wits.ksw") } -> Platform.QUALCOMM_KSW
            else -> Platform.GENERIC
        }
    }

    fun launchNativeRadio(): Boolean = launchFirstAvailable(
        listOf(
            "com.syu.radio",
            "com.ts.MainUI",
            "com.tw.radio",
            "com.xyauto.radio",
            "com.forfan.radio",
            "com.microntek.radio",
            "com.android.fmradio"
        )
    )

    fun launchNativeBluetoothPhone(): Boolean = launchFirstAvailable(
        listOf(
            "com.syu.bt",
            "com.ts.bt",
            "com.tw.bt",
            "com.xyauto.bt",
            "com.forfan.bt",
            "com.microntek.bluetooth",
            "com.android.dialer"
        )
    )

    fun launchNativeDspEqualizer(): Boolean = launchFirstAvailable(
        listOf(
            "com.syu.eq",
            "com.ts.eq",
            "com.tw.eq",
            "com.xyauto.eq",
            "com.forfan.eq",
            "com.android.musicfx"
        )
    )

    fun launchNativeCameraOr360(): Boolean = launchFirstAvailable(
        listOf(
            "com.syu.avm",
            "com.syu.camera",
            "com.ts.avm",
            "com.xyauto.camera",
            "com.tw.camera",
            "com.android.camera2"
        )
    )

    fun launchNativeCarSettings(): Boolean = launchFirstAvailable(
        listOf(
            "com.syu.car",
            "com.syu.settings",
            "com.ts.carinfo",
            "com.xyauto.carinfo",
            "com.android.settings"
        )
    )

    fun launchApp(packageName: String): Boolean {
        val intent = pm.getLaunchIntentForPackage(packageName) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun loadLaunchableApps(): List<InstalledAndroidApp> {
        val mainIntent = Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
        val resolved = runCatching { pm.queryIntentActivities(mainIntent, 0) }.getOrDefault(emptyList())
        return resolved
            .mapNotNull { ri ->
                val pkg = ri.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == context.packageName) return@mapNotNull null
                val label = runCatching { ri.loadLabel(pm).toString() }.getOrDefault(pkg)
                val isSys = ((ri.activityInfo.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0)
                InstalledAndroidApp(packageName = pkg, label = label, isSystem = isSys)
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    private fun launchFirstAvailable(packages: List<String>): Boolean {
        for (pkg in packages) {
            if (launchApp(pkg)) return true
        }
        return false
    }

    private fun getInstalledPackageNames(): Set<String> {
        return runCatching {
            pm.getInstalledApplications(0).map { it.packageName }.toSet()
        }.getOrDefault(emptySet())
    }
}
