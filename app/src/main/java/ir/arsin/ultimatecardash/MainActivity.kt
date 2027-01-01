package ir.arsin.ultimatecardash

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import ir.arsin.ultimatecardash.core.ArsinDashTheme
import ir.arsin.ultimatecardash.core.DashViewModel
import ir.arsin.ultimatecardash.ui.HeadUnitScreen

class MainActivity : ComponentActivity() {

    private lateinit var vm: DashViewModel

    private val permLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        vm.onPermissionsGranted()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        vm = DashViewModel(applicationContext)
        vm.start()

        applyHeadUnitWindowFlags()
        requestEssentialPermissionsIfNeeded()

        if (vm.prefs.kioskLockRequested && vm.kioskManager.isDeviceOwner()) {
            vm.kioskManager.applyKioskLock(this, true)
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                // In automotive launcher / Kiosk mode, BACK navigates inside the dashboard instead of closing it
                val handled = vm.closeOverlays()
                if (!handled && !vm.state.value.kiosk.kioskLockActive && !vm.kioskManager.isDefaultHomeLauncher()) {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                    isEnabled = true
                }
            }
        })

        setContent {
            val uiState by vm.state.collectAsState()
            ArsinDashTheme(
                dark = uiState.darkTheme,
                accentPreset = uiState.accentPreset,
                persian = uiState.persian,
                fontScaleMultiplier = uiState.uiFontScale,
                uiDensityMultiplier = uiState.uiTouchScale
            ) {
                HeadUnitScreen(
                    state = uiState,
                    vm = vm,
                    activity = this
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        applyHeadUnitWindowFlags()
        vm.refreshSystemInfo()
        vm.refreshLocationBinding()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) applyHeadUnitWindowFlags()
    }

    override fun onDestroy() {
        vm.stop()
        super.onDestroy()
    }

    /**
     * Maps Steering Wheel Controls (SWC) and keyboard test keys directly to Godwit's dual-knob system!
     */
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_VOLUME_UP -> { vm.actKnob(0, "turn", +1); return true }
                KeyEvent.KEYCODE_VOLUME_DOWN -> { vm.actKnob(0, "turn", -1); return true }
                KeyEvent.KEYCODE_VOLUME_MUTE -> { vm.actKnob(0, "press"); return true }
                KeyEvent.KEYCODE_MEDIA_NEXT -> { vm.nextTrack(); return true }
                KeyEvent.KEYCODE_MEDIA_PREVIOUS -> { vm.prevTrack(); return true }
                KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> { vm.togglePlayPause(); return true }
                KeyEvent.KEYCODE_VOICE_ASSIST, KeyEvent.KEYCODE_ASSIST, KeyEvent.KEYCODE_HEADSETHOOK -> {
                    vm.startVoiceAssistant(); return true
                }
                // Desktop / USB Keyboard Godwit simulator bindings (a/d/s left knob, j/l/k right knob)
                KeyEvent.KEYCODE_A -> { vm.actKnob(0, "turn", -1); return true }
                KeyEvent.KEYCODE_D -> { vm.actKnob(0, "turn", +1); return true }
                KeyEvent.KEYCODE_S -> { vm.actKnob(0, if (event.isShiftPressed) "hold" else "press"); return true }
                KeyEvent.KEYCODE_J -> { vm.actKnob(1, "turn", -1); return true }
                KeyEvent.KEYCODE_L -> { vm.actKnob(1, "turn", +1); return true }
                KeyEvent.KEYCODE_K -> { vm.actKnob(1, if (event.isShiftPressed) "hold" else "press"); return true }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    @Suppress("DEPRECATION")
    private fun applyHeadUnitWindowFlags() {
        if (vm.prefs.keepScreenOn) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        if (vm.prefs.immersiveFullscreen || vm.prefs.kioskLockRequested) {
            window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_FULLSCREEN
                )
        }
    }

    private fun requestEssentialPermissionsIfNeeded() {
        val needed = mutableListOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.CAMERA,
            Manifest.permission.READ_CONTACTS,
            Manifest.permission.READ_CALL_LOG,
            Manifest.permission.CALL_PHONE
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            needed += Manifest.permission.READ_MEDIA_AUDIO
            needed += Manifest.permission.READ_MEDIA_VIDEO
            needed += Manifest.permission.READ_MEDIA_IMAGES
        } else {
            needed += Manifest.permission.READ_EXTERNAL_STORAGE
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            needed += Manifest.permission.BLUETOOTH_CONNECT
            needed += Manifest.permission.BLUETOOTH_SCAN
        }
        val missing = needed.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) {
            permLauncher.launch(missing.toTypedArray())
        }
    }
}
