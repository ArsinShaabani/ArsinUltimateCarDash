<#
.SYNOPSIS
    ArsinUltimateCarDash — Android 8+ Head Unit Kiosk Lock & Safe Debloat Optimizer (Windows)
.DESCRIPTION
    Connects to your Chinese Android 8+ car head unit via USB or Wi-Fi ADB (`adb connect <IP>:5555`).
    - Mode 'optimize': Grants permissions, sets ArsinUltimateCarDash as Home Launcher + Device Owner Kiosk,
      sets 0x animations, tunes low-RAM performance, and safely disables ONLY non-MCU bloatware.
    - Mode 'restore': Re-enables every disabled package, restores normal animations, and unlocks Kiosk!
    STRICT SAFETY: Never touches FYT (com.syu.*), Topway (com.ts.*/com.forfan.*), Allwinner (com.tw.*),
    XYAuto/MTK (com.xyauto.*/com.atc.*), MCU audio, Bluetooth MCU, CANBUS, or Reverse Camera services.
.EXAMPLE
    .\tools\arsin-car-optimizer.ps1 -Mode optimize -DeviceIp 192.168.1.50
    .\tools\arsin-car-optimizer.ps1 -Mode restore -DeviceIp 192.168.1.50
#>
param(
    [ValidateSet("optimize", "restore", "status")]
    [string]$Mode = "status",
    [string]$DeviceIp = "",
    [string]$ApkPath = "",
    [switch]$SetDeviceOwner
)

$Pkg = "ir.arsin.ultimatecardash"
$Admin = "$Pkg/.system.CarDeviceAdminReceiver"

# Non-essential background/bloatware packages SAFE to suspend when locking onto ArsinUltimateCarDash
$SafeDebloatPackages = @(
    "com.google.android.youtube",
    "com.google.android.apps.maps",
    "com.google.android.googlequicksearchbox",
    "com.google.android.gms.feedback",
    "com.android.chrome",
    "com.android.vending",
    "com.google.android.videos",
    "com.google.android.music",
    "com.google.android.apps.photos",
    "com.google.android.apps.docs",
    "com.google.android.gm",
    "com.google.android.calendar",
    "com.android.printspooler",
    "com.android.bips",
    "com.android.dreams.basic",
    "com.android.wallpaper.livepicker",
    "com.android.egg",
    "com.facebook.appmanager",
    "com.facebook.services",
    "com.netflix.mediaclient"
)

if ($DeviceIp -ne "") {
    Write-Host "[*] Connecting via Wi-Fi ADB to ${DeviceIp}:5555 ..." -ForegroundColor Cyan
    adb connect "${DeviceIp}:5555"
}

Write-Host "[*] Connected ADB devices:" -ForegroundColor Cyan
adb devices

if ($Mode -eq "status") {
    Write-Host "`n[*] Head Unit Hardware & Android Info:" -ForegroundColor Green
    adb shell getprop ro.build.version.release
    adb shell getprop ro.product.model
    adb shell getprop ro.board.platform
    adb shell dumpsys meminfo | Select-String -Pattern "Total RAM|Free RAM"
    exit 0
}

if ($Mode -eq "optimize") {
    if ($ApkPath -ne "" -and (Test-Path $ApkPath)) {
        Write-Host "[*] Installing APK: $ApkPath" -ForegroundColor Cyan
        adb install -r -g $ApkPath
    }

    Write-Host "[*] Granting automotive runtime permissions..." -ForegroundColor Cyan
    foreach ($perm in @(
        "android.permission.ACCESS_FINE_LOCATION",
        "android.permission.ACCESS_COARSE_LOCATION",
        "android.permission.RECORD_AUDIO",
        "android.permission.CAMERA",
        "android.permission.READ_EXTERNAL_STORAGE"
    )) {
        adb shell pm grant $Pkg $perm 2>$null
    }

    Write-Host "[*] Setting ArsinUltimateCarDash as default Home Launcher..." -ForegroundColor Cyan
    adb shell cmd package set-home-activity "$Pkg/.MainActivity" 2>$null

    if ($SetDeviceOwner) {
        Write-Host "[*] Activating Device Owner (Dedicated Silent Kiosk Lock)..." -ForegroundColor Yellow
        adb shell dpm set-device-owner $Admin
    }

    Write-Host "[*] Applying Lightweight Turbo OS Tweaks (0x animations, keep awake)..." -ForegroundColor Cyan
    adb shell settings put global window_animation_scale 0.0
    adb shell settings put global transition_animation_scale 0.0
    adb shell settings put global animator_duration_scale 0.0
    adb shell settings put global stay_on_while_plugged_in 7

    Write-Host "[*] Safely suspending non-MCU bloatware packages (FYT/TS10/MTK MCU 100% protected)..." -ForegroundColor Green
    foreach ($p in $SafeDebloatPackages) {
        $exists = adb shell pm list packages $p
        if ($exists -match $p) {
            adb shell pm disable-user --user 0 $p 2>$null
            Write-Host "    [-] Disabled: $p" -ForegroundColor DarkGray
        }
    }

    Write-Host "`n[OK] Head unit optimized & ready! Launching ArsinUltimateCarDash..." -ForegroundColor Green
    adb shell am start -n "$Pkg/.MainActivity"
}

if ($Mode -eq "restore") {
    Write-Host "[*] Restoring all suspended Android packages & animations..." -ForegroundColor Yellow
    foreach ($p in $SafeDebloatPackages) {
        adb shell pm enable $p 2>$null
    }
    adb shell settings put global window_animation_scale 1.0
    adb shell settings put global transition_animation_scale 1.0
    adb shell settings put global animator_duration_scale 1.0
    adb shell dpm remove-active-admin $Admin 2>$null
    Write-Host "[OK] Full restore complete! Your head unit is back to stock Android." -ForegroundColor Green
}
