package ir.arsin.ultimatecardash.system

import android.app.Activity
import android.app.ActivityManager
import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import ir.arsin.ultimatecardash.core.DebloatCandidate
import ir.arsin.ultimatecardash.core.KioskOptimizerState
import ir.arsin.ultimatecardash.hardware.HeadUnitMcuBridge
import java.io.File

/**
 * Dedicated Automotive Kiosk Lock & Safe Android Service Optimizer.
 *
 * Designed specifically for aftermarket Chinese Android 8+ car head units (2GB-8GB RAM):
 * - Enforces a strict MCU & Hardware Safety Whitelist so audio DSP, reverse camera,
 *   Bluetooth MCU, CANBUS, and steering wheel controls are NEVER disabled.
 * - Supports in-app Kiosk Lock (Lock Task Mode / Home Launcher / Immersive Sticky),
 *   RAM trimming, and package disabling via Device Owner OR Root (`su`), plus exports
 *   1-click reversible ADB commands for non-rooted head units.
 */
object HeadUnitSafetyWhitelist {
    /**
     * Prefixes and packages that MUST NEVER be disabled on Chinese aftermarket head units.
     * Disabling these breaks MCU audio routing, reverse camera, steering wheel buttons, or boot!
     */
    val PROTECTED_PREFIXES = listOf(
        "com.syu.",          // FYT / UIS7862 / Mekede / Teyes MCU, audio, CAN, reverse cam
        "com.ts.",           // Topway TS10 / TS18 MCU, radio, CAN, camera
        "com.forfan.",       // Topway Forfan MCU & steering wheel controls
        "com.xyauto.",       // XYAuto / MTK AC8227L MCU services
        "com.atc.",          // AutoChips / MTK car audio & reverse trigger
        "com.tw.",           // Allwinner T3/T5/T8 MCU & radio
        "com.wits.ksw",      // Qualcomm KSW CAN/MCU bridge
        "com.microntek.",    // MTC / PX5 / PX6 MCU & radio
        "com.android.systemui",
        "com.android.settings",
        "com.android.bluetooth",
        "com.android.providers.",
        "com.android.inputmethod",
        "com.android.webview",
        "com.google.android.webview",
        "android",
        "ir.arsin.ultimatecardash"
    )

    fun isProtected(packageName: String): Boolean {
        val pkg = packageName.lowercase()
        return PROTECTED_PREFIXES.any { prefix ->
            if (prefix.endsWith(".")) pkg.startsWith(prefix) else pkg == prefix || pkg.startsWith("$prefix.")
        }
    }
}

class KioskAndDebloatManager(
    private val context: Context,
    private val prefs: PrefsStore,
    private val mcuBridge: HeadUnitMcuBridge
) {
    private val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
    private val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
    private val pm = context.packageManager

    data class BloatRule(val pkg: String, val label: String, val category: String)

    /**
     * Curated list of non-essential background/bloatware Android services safe to suspend
     * once the user decides to lock the head unit solely onto ArsinUltimateCarDash.
     */
    val knownDebloatRules = listOf(
        BloatRule("com.google.android.youtube", "YouTube (Background)", "Media Bloat"),
        BloatRule("com.google.android.apps.maps", "Google Maps (Heavy RAM)", "Heavy Navigation"),
        BloatRule("com.google.android.googlequicksearchbox", "Google Search App", "Google Background"),
        BloatRule("com.google.android.gms.feedback", "Google Feedback Agent", "Telemetry"),
        BloatRule("com.android.chrome", "Chrome Browser", "Browser"),
        BloatRule("com.android.vending", "Google Play Store (Auto-updates)", "Store Background"),
        BloatRule("com.google.android.videos", "Google TV / Play Movies", "Media Bloat"),
        BloatRule("com.google.android.music", "Play Music", "Media Bloat"),
        BloatRule("com.google.android.apps.photos", "Google Photos Sync", "Cloud Sync"),
        BloatRule("com.google.android.apps.docs", "Google Drive Sync", "Cloud Sync"),
        BloatRule("com.google.android.gm", "Gmail Background Sync", "Cloud Sync"),
        BloatRule("com.google.android.calendar", "Google Calendar Sync", "Cloud Sync"),
        BloatRule("com.android.printspooler", "Print Spooler Service", "Unused OS Service"),
        BloatRule("com.android.bips", "Built-in Print Service", "Unused OS Service"),
        BloatRule("com.android.dreams.basic", "Screensaver Daydreams", "Unused OS Service"),
        BloatRule("com.android.wallpaper.livepicker", "Live Wallpaper Picker", "Unused OS Service"),
        BloatRule("com.android.egg", "Android Easter Egg", "Unused OS Service"),
        BloatRule("com.android.partnerbrowsercustomizations.tmobile", "Browser Customizations", "Bloat"),
        BloatRule("com.facebook.appmanager", "Facebook App Manager", "Telemetry"),
        BloatRule("com.facebook.services", "Facebook Background Services", "Telemetry"),
        BloatRule("com.netflix.mediaclient", "Netflix Background", "Media Bloat")
    )

    fun isDeviceOwner(): Boolean =
        runCatching { dpm?.isDeviceOwnerApp(context.packageName) == true }.getOrDefault(false)

    fun isRootAvailable(): Boolean {
        val paths = listOf("/system/bin/su", "/system/xbin/su", "/sbin/su", "/su/bin/su", "/vendor/bin/su")
        return paths.any { File(it).exists() }
    }

    fun isDefaultHomeLauncher(): Boolean {
        val intent = Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_HOME) }
        val res = runCatching { pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY) }.getOrNull()
        return res?.activityInfo?.packageName == context.packageName
    }

    fun readMemoryMb(): Pair<Int, Int> {
        val info = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(info)
        val total = (info.totalMem / (1024L * 1024L)).toInt()
        val avail = (info.availMem / (1024L * 1024L)).toInt()
        return total to avail
    }

    fun inspectState(lastMsg: String = ""): KioskOptimizerState {
        val (totalMb, availMb) = readMemoryMb()
        val platform = mcuBridge.detectPlatform().displayName
        val candidates = knownDebloatRules.mapNotNull { rule ->
            val appInfo = runCatching { pm.getApplicationInfo(rule.pkg, PackageManager.MATCH_UNINSTALLED_PACKAGES) }.getOrNull()
                ?: return@mapNotNull null
            val disabled = !appInfo.enabled ||
                runCatching {
                    val state = pm.getApplicationEnabledSetting(rule.pkg)
                    state == PackageManager.COMPONENT_ENABLED_STATE_DISABLED ||
                        state == PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER
                }.getOrDefault(false)
            DebloatCandidate(
                packageName = rule.pkg,
                label = rule.label,
                category = rule.category,
                isInstalled = true,
                isDisabled = disabled,
                isProtectedMcu = HeadUnitSafetyWhitelist.isProtected(rule.pkg)
            )
        }
        return KioskOptimizerState(
            isDefaultHomeLauncher = isDefaultHomeLauncher(),
            isDeviceOwner = isDeviceOwner(),
            isRootAvailable = isRootAvailable(),
            kioskLockActive = prefs.kioskLockRequested,
            autoStartOnBoot = prefs.autoStartOnBoot,
            keepScreenOn = prefs.keepScreenOn,
            immersiveFullscreen = prefs.immersiveFullscreen,
            detectedHeadUnitPlatform = platform,
            totalRamMb = totalMb,
            availRamMb = availMb,
            debloatCandidates = candidates,
            lastActionMessage = lastMsg
        )
    }

    /** Opens Android Home Settings so the user can pick Arsin CarDash as permanent default Home Launcher */
    fun openHomeLauncherPicker() {
        val intent = Intent(Settings.ACTION_HOME_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    /** Enables or disables Android Lock Task (Kiosk) mode cleanly */
    fun applyKioskLock(activity: Activity, enable: Boolean): String {
        prefs.kioskLockRequested = enable
        return if (enable) {
            if (isDeviceOwner()) {
                runCatching {
                    val admin = CarDeviceAdminReceiver.componentName(context)
                    dpm?.setLockTaskPackages(admin, arrayOf(context.packageName))
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        dpm?.setLockTaskFeatures(admin, DevicePolicyManager.LOCK_TASK_FEATURE_NONE)
                    }
                    activity.startLockTask()
                }
                "Dedicated Device-Owner Kiosk Lock ACTIVE"
            } else {
                // Standard Android Screen Pinning + Immersive Sticky Home Launcher lock (works without root/ADB!)
                runCatching { activity.startLockTask() }
                "Kiosk Screen-Pinning & Launcher Lock enabled (Use ADB Device Owner script for silent boot lock)"
            }
        } else {
            runCatching { activity.stopLockTask() }
            "Kiosk Lock released — Android navigation restored"
        }
    }

    /** Trims non-protected background processes to free RAM on 2GB/3GB Chinese head units */
    fun trimBackgroundRam(): String {
        val (_, beforeMb) = readMemoryMb()
        val mgr = am ?: return "ActivityManager unavailable"
        val installed = runCatching { pm.getInstalledApplications(0) }.getOrDefault(emptyList())
        var trimmed = 0
        for (app in installed) {
            if (HeadUnitSafetyWhitelist.isProtected(app.packageName)) continue
            runCatching {
                mgr.killBackgroundProcesses(app.packageName)
                trimmed++
            }
        }
        val (_, afterMb) = readMemoryMb()
        val delta = (afterMb - beforeMb).coerceAtLeast(0)
        return "Trimmed $trimmed background apps · Available RAM: ${afterMb} MB (+${delta} MB freed)"
    }

    /**
     * Safely disables or re-enables a single non-MCU package using Device Owner API or Root (`su`).
     * Enforces HeadUnitSafetyWhitelist so critical MCU/car services can NEVER be touched.
     */
    fun setPackageSuspended(packageName: String, disable: Boolean): Pair<Boolean, String> {
        if (HeadUnitSafetyWhitelist.isProtected(packageName)) {
            return false to "BLOCKED: $packageName is protected by Head Unit MCU Safety Whitelist!"
        }
        if (isDeviceOwner()) {
            val ok = runCatching {
                dpm?.setApplicationHidden(CarDeviceAdminReceiver.componentName(context), packageName, disable) == true
            }.getOrDefault(false)
            return ok to if (ok) {
                "${if (disable) "Disabled" else "Restored"} $packageName via Device Owner"
            } else {
                "Device Owner could not modify $packageName"
            }
        }
        if (isRootAvailable()) {
            val cmd = if (disable) {
                "pm disable-user --user 0 $packageName"
            } else {
                "pm enable $packageName"
            }
            val ok = runRootShell(cmd)
            return ok to if (ok) {
                "${if (disable) "Disabled" else "Restored"} $packageName via Root"
            } else {
                "Root command failed for $packageName"
            }
        }
        return false to "Requires Device Owner or Root — run tools/arsin-car-optimizer.ps1 over ADB once!"
    }

    /**
     * One-click "Full Dedicated Head Unit Turbo Optimize":
     * Disables all installed non-MCU debloat candidates + disables window animations (via root/ADB).
     */
    fun applyFullDedicatedOptimization(disable: Boolean): String {
        val state = inspectState()
        var changed = 0
        for (c in state.debloatCandidates) {
            if (c.isProtectedMcu) continue
            val (ok, _) = setPackageSuspended(c.packageName, disable)
            if (ok) changed++
        }
        if (isRootAvailable()) {
            val scale = if (disable) "0.0" else "1.0"
            runRootShell("settings put global window_animation_scale $scale")
            runRootShell("settings put global transition_animation_scale $scale")
            runRootShell("settings put global animator_duration_scale $scale")
            runRootShell("settings put global stay_on_while_plugged_in 7")
        }
        return if (changed > 0) {
            "${if (disable) "Optimized & suspended" else "Restored"} $changed background services safely (MCU protected)"
        } else {
            "No root/Device-Owner privilege yet — connect PC/ADB and run arsin-car-optimizer script for 1-click lock!"
        }
    }

    fun generateAdbLockCommand(): String =
        "adb shell dpm set-device-owner ${context.packageName}/.system.CarDeviceAdminReceiver"

    private fun runRootShell(command: String): Boolean {
        return runCatching {
            val proc = Runtime.getRuntime().exec(arrayOf("su", "-c", command))
            proc.waitFor() == 0
        }.getOrDefault(false)
    }
}
