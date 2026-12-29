package ir.arsin.ultimatecardash.ui

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.arsin.ultimatecardash.core.DashAppId
import ir.arsin.ultimatecardash.core.DashUiState
import ir.arsin.ultimatecardash.core.DashViewModel
import ir.arsin.ultimatecardash.core.LocalDashPalette
import ir.arsin.ultimatecardash.ui.apps.AircraftScopeApp
import ir.arsin.ultimatecardash.ui.apps.AmbientApp
import ir.arsin.ultimatecardash.ui.apps.AndroidAppDrawerApp
import ir.arsin.ultimatecardash.ui.apps.CamerasApp
import ir.arsin.ultimatecardash.ui.apps.ClimateApp
import ir.arsin.ultimatecardash.ui.apps.EnergyObdApp
import ir.arsin.ultimatecardash.ui.apps.LevelingApp
import ir.arsin.ultimatecardash.ui.apps.LightsApp
import ir.arsin.ultimatecardash.ui.apps.MediaMusicApp
import ir.arsin.ultimatecardash.ui.apps.NavMapApp
import ir.arsin.ultimatecardash.ui.apps.PhoneApp
import ir.arsin.ultimatecardash.ui.apps.PicturesApp
import ir.arsin.ultimatecardash.ui.apps.RadioApp
import ir.arsin.ultimatecardash.ui.apps.SettingsAndOptimizerApp
import ir.arsin.ultimatecardash.ui.apps.ShipsScopeApp
import ir.arsin.ultimatecardash.ui.apps.TrackDragApp
import ir.arsin.ultimatecardash.ui.apps.TrailsApp
import ir.arsin.ultimatecardash.ui.apps.VideosApp
import ir.arsin.ultimatecardash.ui.apps.WaterTanksApp
import ir.arsin.ultimatecardash.ui.apps.WeatherApp
import ir.arsin.ultimatecardash.ui.chrome.AssistantBannerOverlay
import ir.arsin.ultimatecardash.ui.chrome.BottomBar
import ir.arsin.ultimatecardash.ui.chrome.KnobPanelPopup
import ir.arsin.ultimatecardash.ui.chrome.LauncherGrid
import ir.arsin.ultimatecardash.ui.chrome.SafetyNoticeOverlay
import ir.arsin.ultimatecardash.ui.chrome.StatusBar
import ir.arsin.ultimatecardash.ui.chrome.VolumeHudOverlay

/**
 * Root automotive cockpit layout inspired directly by TrailCurrent Godwit's `HeadUnit.qml`:
 * Full-bleed Map/Video behind translucent StatusBar (42dp) & BottomBar (74dp),
 * card-framed content for all other apps, pop-up Dual Rotary Knob panels, and zero-GPU dim layer.
 */
@Composable
fun HeadUnitScreen(
    state: DashUiState,
    vm: DashViewModel,
    activity: Activity
) {
    val p = LocalDashPalette.current
    val fullBleed = !state.launcherOpen && (state.activeApp == DashAppId.NAV || (state.activeApp == DashAppId.VIDEOS && state.videoFullscreen))

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(p.bg)
    ) {
        // Main app canvas
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (fullBleed) Modifier
                    else Modifier.padding(top = 42.dp, bottom = 74.dp)
                )
        ) {
            if (state.launcherOpen) {
                LauncherGrid(
                    selectedIndex = state.launcherSelectedIndex,
                    onOpenApp = { vm.openApp(it) }
                )
            } else {
                when (state.activeApp) {
                    DashAppId.NAV -> NavMapApp(state, vm)
                    DashAppId.TRAILS -> TrailsApp(state, vm)
                    DashAppId.MEDIA -> MediaMusicApp(state, vm)
                    DashAppId.RADIO -> RadioApp(state, vm)
                    DashAppId.AIRCRAFT -> AircraftScopeApp(state)
                    DashAppId.SHIPS -> ShipsScopeApp(state)
                    DashAppId.WEATHER -> WeatherApp(state)
                    DashAppId.CLIMATE -> ClimateApp(state, vm)
                    DashAppId.PHONE -> PhoneApp(state, vm)
                    DashAppId.ENERGY -> EnergyObdApp(state, vm)
                    DashAppId.WATER -> WaterTanksApp(state, vm)
                    DashAppId.LEVEL -> LevelingApp(state, vm)
                    DashAppId.TRACK -> TrackDragApp(state, vm)
                    DashAppId.LIGHTS -> LightsApp(state, vm)
                    DashAppId.AMBIENT -> AmbientApp(state, vm)
                    DashAppId.CAMS -> CamerasApp(state, vm)
                    DashAppId.PICTURES -> PicturesApp(state, vm)
                    DashAppId.VIDEOS -> VideosApp(state, vm)
                    DashAppId.ANDROID_APPS -> AndroidAppDrawerApp(state, vm)
                    DashAppId.SETTINGS -> SettingsAndOptimizerApp(state, vm, activity)
                }
            }
        }

        // Top StatusBar & Bottom Bar (hidden only during fullscreen video)
        if (!state.videoFullscreen) {
            StatusBar(
                state = state,
                onToggleBlackout = { vm.toggleScreenBlackout() },
                onToggleTheme = { vm.setDarkTheme(!state.darkTheme) },
                onStartVoice = { vm.startVoiceAssistant() },
                onOpenKiosk = { vm.openApp(DashAppId.SETTINGS) },
                onEndCall = { vm.endPhoneCall() },
                modifier = Modifier.align(Alignment.TopCenter)
            )

            BottomBar(
                state = state,
                onOpenApp = { vm.openApp(it) },
                onToggleLauncher = { vm.toggleLauncher() },
                onToggleKnobPanel = { vm.toggleKnobPanel(it) },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }

        // Left / Right Rotary Knob tactile popup panels
        if (state.knobPanelSide == 0) {
            KnobPanelPopup(
                knob = state.leftKnob,
                physicalConnected = state.leftDialConnected,
                onTurn = { vm.actKnob(0, "turn", it) },
                onPress = { vm.actKnob(0, "press") },
                onHold = { vm.actKnob(0, "hold") },
                onClose = { vm.toggleKnobPanel(-1) },
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 12.dp, bottom = 84.dp)
            )
        } else if (state.knobPanelSide == 1) {
            KnobPanelPopup(
                knob = state.rightKnob,
                physicalConnected = state.rightDialConnected,
                onTurn = { vm.actKnob(1, "turn", it) },
                onPress = { vm.actKnob(1, "press") },
                onHold = { vm.actKnob(1, "hold") },
                onClose = { vm.toggleKnobPanel(-1) },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 12.dp, bottom = 84.dp)
            )
        }

        // Voice Assistant Banner
        if (state.assistantListening || state.assistantTranscript.isNotBlank() || state.assistantReply.isNotBlank()) {
            AssistantBannerOverlay(
                state = state,
                onQuickVoiceCommand = { vm.submitVoiceText(it) },
                onDismiss = { vm.dismissAssistant() },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 50.dp)
            )
        }

        // Volume HUD
        if (state.volumeHudVisible) {
            VolumeHudOverlay(
                state = state,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 52.dp)
            )
        }

        // Toast Pill
        if (state.toastMessage.isNotBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 86.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(p.tx)
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Text(
                    text = state.toastMessage,
                    color = p.bg,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Optional Driver Safety Notice
        if (state.safetyNoticeVisible) {
            SafetyNoticeOverlay(onAccept = { vm.acceptSafetyNotice() })
        }

        // Software Screen Dimmer (night comfort)
        val dimAlpha = ((100 - state.screenDimPercent) / 100f) * 0.65f
        if (dimAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = dimAlpha))
            )
        }

        // Manual Screen-Off Blackout (tap anywhere or turn knob to wake)
        if (state.screenBlackout) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .clickable { vm.toggleScreenBlackout() },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Display Off · Tap anywhere to wake",
                    color = Color(0xFF333333),
                    fontSize = 14.sp
                )
            }
        }
    }
}
