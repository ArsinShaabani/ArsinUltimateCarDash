package ir.arsin.ultimatecardash.system

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import ir.arsin.ultimatecardash.BuildConfig
import ir.arsin.ultimatecardash.core.AppUpdateState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.BufferedReader
import java.io.File
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

/**
 * Pure-Kotlin Semantic Version Comparator & Smart ABI APK Asset Selector (unit-tested!).
 */
object AppVersionComparator {
    data class ReleaseAsset(val name: String, val downloadUrl: String, val sizeBytes: Long)

    fun parseVersionParts(version: String): List<Int> {
        val clean = version.trim().removePrefix("v").removePrefix("V").substringBefore("-")
        return clean.split(".").map { it.filter { c -> c.isDigit() }.toIntOrNull() ?: 0 }
    }

    fun isRemoteNewer(currentVersion: String, remoteTag: String): Boolean {
        val cur = parseVersionParts(currentVersion)
        val rem = parseVersionParts(remoteTag)
        val len = maxOf(cur.size, rem.size)
        for (i in 0 until len) {
            val c = cur.getOrElse(i) { 0 }
            val r = rem.getOrElse(i) { 0 }
            if (r > c) return true
            if (r < c) return false
        }
        return false
    }

    /** Matches the lightest exact ABI APK for this head unit (arm64-v8a -> armeabi-v7a -> x86_64 -> universal) */
    fun pickBestApkAsset(assets: List<ReleaseAsset>, supportedAbis: Array<String>): ReleaseAsset? {
        val apks = assets.filter { it.name.endsWith(".apk", ignoreCase = true) }
        if (apks.isEmpty()) return null
        for (abi in supportedAbis) {
            val match = apks.firstOrNull { it.name.contains(abi, ignoreCase = true) }
            if (match != null) return match
        }
        return apks.firstOrNull { it.name.contains("universal", ignoreCase = true) } ?: apks.first()
    }
}

/**
 * GitHub Releases OTA Self-Updater for ArsinUltimateCarDash (Android 8.0+ / API 26+):
 * - Automatically checks GitHub Releases for newer versions (never installs without user approval!)
 * - Matches exact CPU ABI (`arm64-v8a` / `armeabi-v7a` / `x86_64` / `universal`)
 * - Downloads with live progress bar to secure FileProvider cache
 * - Clean in-place overwrite (unified signing key from v2.1.0+!), auto-exits Kiosk LockTask if active,
 *   supports silent overwrite via Root/DeviceOwner when available, and offers 1-tap JSON prefs backup +
 *   legacy-signature clean migration when upgrading from pre-v2.1.0 debug builds!
 */
class AppUpdaterEngine(
    private val context: Context,
    private val scope: CoroutineScope,
    private val prefs: PrefsStore,
    private val onStateUpdate: (AppUpdateState) -> Unit
) {
    companion object {
        const val RELEASES_API_URL = "https://api.github.com/repos/ArsinShaabani/ArsinUltimateCarDash/releases/latest"
        const val RELEASES_WEB_URL = "https://github.com/ArsinShaabani/ArsinUltimateCarDash/releases/latest"
    }

    private var current = AppUpdateState(currentVersion = BuildConfig.VERSION_NAME)
    private var downloadJob: Job? = null

    fun currentState(): AppUpdateState = current

    fun checkForUpdates(manual: Boolean = false, onDone: (AppUpdateState) -> Unit = {}) {
        current = current.copy(checking = true, errorMessage = "", statusText = "در حال بررسی نسخه جدید از گیت‌هاب...")
        onStateUpdate(current)

        scope.launch(Dispatchers.IO) {
            val result = runCatching {
                val conn = (URL(RELEASES_API_URL).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 7000
                    readTimeout = 10000
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "ArsinUltimateCarDash/${BuildConfig.VERSION_NAME}")
                }
                val code = conn.responseCode
                if (code !in 200..299) {
                    throw IllegalStateException("GitHub API HTTP $code")
                }
                val raw = BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
                val json = JSONObject(raw)
                val tag = json.optString("tag_name", BuildConfig.VERSION_NAME)
                val notes = json.optString("body", "").take(900)
                val assetsArr = json.optJSONArray("assets")
                val assets = mutableListOf<AppVersionComparator.ReleaseAsset>()
                if (assetsArr != null) {
                    for (i in 0 until assetsArr.length()) {
                        val a = assetsArr.getJSONObject(i)
                        assets += AppVersionComparator.ReleaseAsset(
                            name = a.optString("name"),
                            downloadUrl = a.optString("browser_download_url"),
                            sizeBytes = a.optLong("size", 0L)
                        )
                    }
                }
                val best = AppVersionComparator.pickBestApkAsset(assets, Build.SUPPORTED_ABIS)
                val newer = AppVersionComparator.isRemoteNewer(BuildConfig.VERSION_NAME, tag)
                Triple(tag, notes, best to newer)
            }

            current = result.fold(
                onSuccess = { (tag, notes, pair) ->
                    val (bestAsset, newer) = pair
                    current.copy(
                        checking = false,
                        updateAvailable = newer && bestAsset != null,
                        latestVersion = tag,
                        releaseNotes = notes.ifBlank { "نسخه جدید ArsinUltimateCarDash آماده نصب روی نسخه فعلی است." },
                        apkAssetName = bestAsset?.name ?: "",
                        apkDownloadUrl = bestAsset?.downloadUrl ?: RELEASES_WEB_URL,
                        apkSizeMb = (bestAsset?.sizeBytes ?: 0L) / (1024f * 1024f),
                        bannerDismissed = false,
                        statusText = when {
                            newer && bestAsset != null -> "نسخه جدید $tag آماده دانلود و نصب است! (${bestAsset.name})"
                            newer -> "نسخه $tag منتشر شده اما بیلد APK هنوز در حال تکمیل است (چند دقیقه بعد چک کنید)."
                            manual -> "شما جدیدترین نسخه (${BuildConfig.VERSION_NAME}) را دارید ✓"
                            else -> "به‌روز است (${BuildConfig.VERSION_NAME})"
                        },
                        errorMessage = ""
                    )
                },
                onFailure = { ex ->
                    current.copy(
                        checking = false,
                        errorMessage = if (manual) "خطا در بررسی آپدیت: ${ex.message ?: "اینترنت را بررسی کنید"}" else "",
                        statusText = if (manual) "اتصال به گیت‌هاب برقرار نشد" else current.statusText
                    )
                }
            )
            onStateUpdate(current)
            onDone(current)
        }
    }

    fun dismissBanner() {
        current = current.copy(bannerDismissed = true)
        onStateUpdate(current)
    }

    /** Downloads the matched ABI APK with live percentage progress, then triggers smooth in-place installation */
    fun downloadAndInstallUpdate(activity: Activity?, kioskManager: KioskAndDebloatManager) {
        val urlStr = current.apkDownloadUrl
        if (urlStr.isBlank() || !urlStr.endsWith(".apk", ignoreCase = true)) {
            current = current.copy(errorMessage = "لینک فایل APK برای این نسخه آماده نیست")
            onStateUpdate(current)
            return
        }
        downloadJob?.cancel()
        downloadJob = scope.launch(Dispatchers.IO) {
            current = current.copy(
                downloading = true,
                downloadProgressPct = 0,
                errorMessage = "",
                statusText = "در حال دانلود ${current.apkAssetName}..."
            )
            onStateUpdate(current)

            // Export settings backup JSON before any upgrade for 100% safety
            exportSettingsBackupJson()

            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val tmpFile = File(updatesDir, "ArsinUpdate.tmp")
            val finalApk = File(updatesDir, "ArsinUltimateCarDash-${current.latestVersion}.apk")

            val ok = runCatching {
                val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = true
                    connectTimeout = 10000
                    readTimeout = 20000
                    setRequestProperty("User-Agent", "ArsinUltimateCarDash/${BuildConfig.VERSION_NAME}")
                }
                val total = conn.contentLengthLong.coerceAtLeast(1L)
                var copied = 0L
                var lastPct = -1
                conn.inputStream.use { input ->
                    FileOutputStream(tmpFile).use { output ->
                        val buf = ByteArray(16 * 1024)
                        while (true) {
                            val n = input.read(buf)
                            if (n <= 0) break
                            output.write(buf, 0, n)
                            copied += n
                            val pct = ((copied * 100L) / total).toInt().coerceIn(0, 100)
                            if (pct != lastPct) {
                                lastPct = pct
                                current = current.copy(
                                    downloadProgressPct = pct,
                                    statusText = "در حال دانلود آپدیت: $pct% (${"%.1f".format(copied / 1_048_576f)} MB)"
                                )
                                onStateUpdate(current)
                            }
                        }
                    }
                }
                if (finalApk.exists()) finalApk.delete()
                tmpFile.renameTo(finalApk)
                finalApk.exists() && finalApk.length() > 1_000_000L
            }.getOrDefault(false)

            if (!ok) {
                current = current.copy(
                    downloading = false,
                    errorMessage = "دانلود فایل آپدیت ناموفق بود — اتصال اینترنت را بررسی کنید"
                )
                onStateUpdate(current)
                return@launch
            }

            current = current.copy(
                downloading = false,
                downloadProgressPct = 100,
                downloadedApkPath = finalApk.absolutePath,
                statusText = "دانلود کامل شد! در حال شروع نصب روی نسخه فعلی..."
            )
            onStateUpdate(current)

            // Pause Kiosk LockTask if active so PackageInstaller UI is never blocked!
            if (activity != null) {
                runCatching { activity.runOnUiThread { runCatching { activity.stopLockTask() } } }
            }

            // Strategy 1: Silent seamless in-place overwrite via Root (`pm install -r -d`) if rooted head unit
            if (kioskManager.isRootAvailable()) {
                current = current.copy(statusText = "نصب خودکار و روان روی نسخه قبلی (حالت Root)...")
                onStateUpdate(current)
                val rootOk = runCatching {
                    val proc = Runtime.getRuntime().exec(
                        arrayOf("su", "-c", "pm install -r -d \"${finalApk.absolutePath}\" && am start -n ${context.packageName}/.MainActivity")
                    )
                    proc.waitFor() == 0
                }.getOrDefault(false)
                if (rootOk) return@launch
            }

            // Strategy 2: Standard Android 8+ (API 26+) FileProvider In-Place Overwrite Installer
            launchPackageInstallerUi(finalApk)
        }
    }

    fun launchPackageInstallerUi(apkFile: File): Boolean {
        if (!apkFile.exists()) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            current = current.copy(
                statusText = "لطفاً مجوز «نصب از این منبع» را برای Arsin CarDash روشن کنید و مجدد دکمه نصب را بزنید."
            )
            onStateUpdate(current)
            val permIntent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(permIntent) }
            return false
        }

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apkFile)
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val started = runCatching { context.startActivity(installIntent); true }.getOrDefault(false)
        current = current.copy(
            statusText = if (started) "پنجره نصب اندروید باز شد — روی «به‌روزرسانی / Update» بزنید (تنظیمات حفظ می‌شوند ✓)"
            else "اجرای نصاب اندروید با خطا مواجه شد"
        )
        onStateUpdate(current)
        return started
    }

    /**
     * One-time helper ONLY if migrating from an older v1.x/v2.0 random-debug-key build to the new
     * v2.1+ unified release keystore: exports settings JSON backup and opens uninstall dialog cleanly.
     */
    fun backupAndRequestCleanMigration() {
        val backupPath = exportSettingsBackupJson()
        current = current.copy(
            statusText = "بکاپ تنظیمات در $backupPath ذخیره شد — در حال باز کردن حذف نسخه قدیمی..."
        )
        onStateUpdate(current)
        val delIntent = Intent(Intent.ACTION_DELETE).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(delIntent) }
    }

    fun exportSettingsBackupJson(): String {
        val dir = File(context.getExternalFilesDir(null) ?: context.filesDir, "updates").apply { mkdirs() }
        val file = File(dir, "arsin_settings_backup.json")
        runCatching {
            val obj = JSONObject().apply {
                put("vehicle_name", prefs.vehicleName)
                put("obd_profile", prefs.obdProfile.id)
                put("coolant_alert_c", prefs.coolantAlertC)
                put("custom_disp_l", prefs.customDisplacementL)
                put("ve_pct", prefs.volumetricEfficiencyPct)
                put("speed_corr_pct", prefs.speedCorrectionPct)
                put("sport_mode", prefs.sportDriveMode.id)
                put("mass_kg", prefs.vehicleMassKg)
                put("redline_rpm", prefs.redlineRpm)
                put("trip_a", prefs.tripAKm)
                put("trip_b", prefs.tripBKm)
            }
            file.writeText(obj.toString(2))
        }
        return file.absolutePath
    }
}
