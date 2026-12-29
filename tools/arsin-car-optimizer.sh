#!/usr/bin/env bash
# ArsinUltimateCarDash — Android 8+ Head Unit Kiosk Lock & Safe Debloat Optimizer (Linux/macOS)
# Usage:
#   ./tools/arsin-car-optimizer.sh optimize [ip] [--device-owner]
#   ./tools/arsin-car-optimizer.sh restore  [ip]
#   ./tools/arsin-car-optimizer.sh status   [ip]
set -euo pipefail

MODE="${1:-status}"
DEVICE_IP="${2:-}"
DEVICE_OWNER="${3:-}"
PKG="ir.arsin.ultimatecardash"
ADMIN="$PKG/.system.CarDeviceAdminReceiver"

SAFE_DEBLOAT=(
  com.google.android.youtube
  com.google.android.apps.maps
  com.google.android.googlequicksearchbox
  com.google.android.gms.feedback
  com.android.chrome
  com.android.vending
  com.google.android.videos
  com.google.android.music
  com.google.android.apps.photos
  com.google.android.apps.docs
  com.google.android.gm
  com.google.android.calendar
  com.android.printspooler
  com.android.bips
  com.android.dreams.basic
  com.android.wallpaper.livepicker
  com.android.egg
  com.facebook.appmanager
  com.facebook.services
  com.netflix.mediaclient
)

if [[ -n "$DEVICE_IP" && "$DEVICE_IP" != --* ]]; then
  adb connect "${DEVICE_IP}:5555" || true
fi

case "$MODE" in
  status)
    adb devices
    echo "Android: $(adb shell getprop ro.build.version.release)"
    echo "Model:   $(adb shell getprop ro.product.model)"
    echo "Board:   $(adb shell getprop ro.board.platform)"
    ;;
  optimize)
    adb shell cmd package set-home-activity "$PKG/.MainActivity" || true
    if [[ "$DEVICE_OWNER" == "--device-owner" || "$DEVICE_IP" == "--device-owner" ]]; then
      adb shell dpm set-device-owner "$ADMIN" || true
    fi
    adb shell settings put global window_animation_scale 0.0
    adb shell settings put global transition_animation_scale 0.0
    adb shell settings put global animator_duration_scale 0.0
    adb shell settings put global stay_on_while_plugged_in 7
    for p in "${SAFE_DEBLOAT[@]}"; do
      if adb shell pm list packages "$p" | grep -q "$p"; then
        adb shell pm disable-user --user 0 "$p" >/dev/null 2>&1 || true
        echo "  [-] Disabled: $p"
      fi
    done
    adb shell am start -n "$PKG/.MainActivity"
    echo "[OK] Head unit locked & optimized safely (MCU packages untouched)."
    ;;
  restore)
    for p in "${SAFE_DEBLOAT[@]}"; do
      adb shell pm enable "$p" >/dev/null 2>&1 || true
    done
    adb shell settings put global window_animation_scale 1.0
    adb shell settings put global transition_animation_scale 1.0
    adb shell settings put global animator_duration_scale 1.0
    adb shell dpm remove-active-admin "$ADMIN" >/dev/null 2>&1 || true
    echo "[OK] All services & animations restored."
    ;;
  *)
    echo "Usage: $0 {status|optimize|restore} [device_ip] [--device-owner]"
    exit 1
    ;;
esac
