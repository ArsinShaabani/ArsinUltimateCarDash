package ir.arsin.ultimatecardash.ui

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import ir.arsin.ultimatecardash.core.DashAppId
import ir.arsin.ultimatecardash.core.DashUiState
import ir.arsin.ultimatecardash.core.DashViewModel
import ir.arsin.ultimatecardash.core.LocalDashPalette
import ir.arsin.ultimatecardash.core.OnScreenKnobsMode
import ir.arsin.ultimatecardash.ui.apps.AircraftScopeApp
import ir.arsin.ultimatecardash.ui.apps.AmbientApp
import ir.arsin.ultimatecardash.ui.apps.AndroidAppDrawerApp
import ir.arsin.ultimatecardash.ui.apps.AudioDspApp
import ir.arsin.ultimatecardash.ui.apps.CamerasApp
import ir.arsin.ultimatecardash.ui.apps.CarDiagProApp
import ir.arsin.ultimatecardash.ui.apps.CarPlayHubApp
import ir.arsin.ultimatecardash.ui.apps.ClimateApp
import ir.arsin.ultimatecardash.ui.apps.EnergyObdApp
import ir.arsin.ultimatecardash.ui.apps.HomeCockpitApp
import ir.arsin.ultimatecardash.ui.apps.LevelingApp
import ir.arsin.ultimatecardash.ui.apps.LightsApp
import ir.arsin.ultimatecardash.ui.apps.MediaMusicApp
import ir.arsin.ultimatecardash.ui.apps.NavMapApp
import ir.arsin.ultimatecardash.ui.apps.PhoneApp
import ir.arsin.ultimatecardash.ui.apps.PicturesApp
import ir.arsin.ultimatecardash.ui.apps.RadioApp
import ir.arsin.ultimatecardash.ui.apps.SettingsAndOptimizerApp
import ir.arsin.ultimatecardash.ui.apps.ShipsScopeApp
import ir.arsin.ultimatecardash.ui.apps.SportTuneProApp
import ir.arsin.ultimatecardash.ui.apps.TpmsAndHealthApp
import ir.arsin.ultimatecardash.ui.apps.TrackDragApp
import ir.arsin.ultimatecardash.ui.apps.TrailsApp
import ir.arsin.ultimatecardash.ui.apps.TripComputerApp
import ir.arsin.ultimatecardash.ui.apps.VideosApp
import ir.arsin.ultimatecardash.ui.apps.WaterTanksApp
import ir.arsin.ultimatecardash.ui.apps.WeatherApp
import ir.arsin.ultimatecardash.ui.apps.WindshieldHudApp
import ir.arsin.ultimatecardash.ui.chrome.AppUpdateBannerOverlay
import ir.arsin.ultimatecardash.ui.chrome.AssistantBannerOverlay
import ir.arsin.ultimatecardash.ui.chrome.BottomBar
import ir.arsin.ultimatecardash.ui.chrome.DashCard
import ir.arsin.ultimatecardash.ui.chrome.DashPill
import ir.arsin.ultimatecardash.ui.chrome.KnobPanelPopup
import ir.arsin.ultimatecardash.ui.chrome.LauncherGrid
import ir.arsin.ultimatecardash.ui.chrome.OnScreenRotaryDial
import ir.arsin.ultimatecardash.ui.chrome.SafetyNoticeOverlay
import ir.arsin.ultimatecardash.ui.chrome.StatusBar
import ir.arsin.ultimatecardash.ui.chrome.VehicleBodySilhouetteCanvas
import ir.arsin.ultimatecardash.ui.chrome.VolumeHudOverlay
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width

/**
 * Root automotive cockpit layout for ArsinUltimateCarDash v1.1:
 * Full-bleed Map/Video behind translucent StatusBar (42dp) & BottomBar (74dp),
 * 23 integrated automotive apps, optional Always-Floating On-Screen Haptic Rotary Dials,
 * speed/voltage alert banners, and zero-GPU night dimmer.
 */
@Composable
fun HeadUnitScreen(
    state: DashUiState,
    vm: DashViewModel,
    activity: Activity
) {
    val p = LocalDashPalette.current
    val isHud = !state.launcherOpen && state.activeApp == DashAppId.HUD
    val isCarPlayFullscreen = !state.launcherOpen && state.activeApp == DashAppId.CARPLAY && state.carPlay.airCastFullscreen
    val fullBleed = !state.launcherOpen &&
        (state.activeApp == DashAppId.NAV || isHud || isCarPlayFullscreen || (state.activeApp == DashAppId.VIDEOS && state.videoFullscreen))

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
                    DashAppId.HOME -> HomeCockpitApp(state, vm)
                    DashAppId.NAV -> NavMapApp(state, vm)
                    DashAppId.TRAILS -> TrailsApp(state, vm)
                    DashAppId.MEDIA -> MediaMusicApp(state, vm)
                    DashAppId.RADIO -> RadioApp(state, vm)
                    DashAppId.AIRCRAFT -> AircraftScopeApp(state, vm)
                    DashAppId.SHIPS -> ShipsScopeApp(state)
                    DashAppId.WEATHER -> WeatherApp(state, vm)
                    DashAppId.CLIMATE -> ClimateApp(state, vm)
                    DashAppId.PHONE -> PhoneApp(state, vm)
                    DashAppId.TPMS -> TpmsAndHealthApp(state, vm)
                    DashAppId.TRIP -> TripComputerApp(state, vm)
                    DashAppId.ENERGY -> EnergyObdApp(state, vm)
                    DashAppId.DIAG -> CarDiagProApp(state, vm)
                    DashAppId.CARPLAY -> CarPlayHubApp(state, vm)
                    DashAppId.SPORT -> SportTuneProApp(state, vm)
                    DashAppId.DSP -> AudioDspApp(state, vm)
                    DashAppId.HUD -> WindshieldHudApp(state, vm)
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

        // Optional Always-Floating On-Screen Haptic Rotary Dials over any non-fullscreen app
        if (state.onScreenKnobsMode == OnScreenKnobsMode.ALWAYS_VISIBLE &&
            !state.videoFullscreen &&
            !isCarPlayFullscreen &&
            !isHud &&
            !state.launcherOpen
        ) {
            OnScreenRotaryDial(
                knob = state.leftKnob,
                hapticEnabled = state.smartRules.hapticOnScreenKnobs,
                onTurn = { vm.actKnob(0, "turn", it) },
                onPress = { vm.actKnob(0, "press") },
                onHold = { vm.actKnob(0, "hold") },
                size = 118.dp,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 10.dp, bottom = 84.dp)
            )
            OnScreenRotaryDial(
                knob = state.rightKnob,
                hapticEnabled = state.smartRules.hapticOnScreenKnobs,
                onTurn = { vm.actKnob(1, "turn", it) },
                onPress = { vm.actKnob(1, "press") },
                onHold = { vm.actKnob(1, "hold") },
                size = 118.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 10.dp, bottom = 84.dp)
            )
        }

        // Top StatusBar & Bottom Bar (hidden only during fullscreen video, fullscreen AirPlay/Miracast, or Night HUD)
        if (!state.videoFullscreen && !isCarPlayFullscreen && !isHud) {
            StatusBar(
                state = state,
                onToggleBlackout = { vm.toggleScreenBlackout() },
                onToggleTheme = { vm.setDarkTheme(!state.darkTheme) },
                onStartVoice = { vm.startVoiceAssistant() },
                onOpenNotifications = { vm.openApp(DashAppId.PHONE) },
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

        // Left / Right Rotary Knob tactile popup panels (when BottomBar knob hint is tapped)
        if (state.knobPanelSide == 0) {
            KnobPanelPopup(
                knob = state.leftKnob,
                physicalConnected = state.leftDialConnected,
                hapticEnabled = state.smartRules.hapticOnScreenKnobs,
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
                hapticEnabled = state.smartRules.hapticOnScreenKnobs,
                onTurn = { vm.actKnob(1, "turn", it) },
                onPress = { vm.actKnob(1, "press") },
                onHold = { vm.actKnob(1, "hold") },
                onClose = { vm.toggleKnobPanel(-1) },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 12.dp, bottom = 84.dp)
            )
        }

        // Critical Alert Banner (Low Battery Voltage or Speed Limit Exceeded)
        val bannerAlert = when {
            state.alertMessage.isNotBlank() -> state.alertMessage
            state.speedWarningActive -> "SPEED LIMIT EXCEEDED (${state.smartRules.speedLimitAlertKmh} km/h)"
            else -> ""
        }
        if (bannerAlert.isNotBlank()) {
            DashPill(
                text = bannerAlert,
                backgroundColor = p.heat,
                foregroundColor = p.onAlert,
                icon = Icons.Rounded.Warning,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 48.dp)
            )
        }

        // OTA Update Available Banner (User-approved download & seamless in-place overwrite!)
        if ((state.appUpdate.updateAvailable && !state.appUpdate.bannerDismissed) || state.appUpdate.downloading) {
            AppUpdateBannerOverlay(
                state = state,
                onInstallClick = { vm.downloadAndInstallAppUpdate(activity) },
                onDismiss = { vm.dismissUpdateBanner() },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 48.dp)
            )
        }

        // Live Incoming Phone Notification Banner (WhatsApp, Telegram, SMS, Calls — with 1-tap Persian TTS!)
        state.incomingNotification?.let { notif ->
            if (!isHud && !isCarPlayFullscreen) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    DashCard(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 48.dp)
                            .width(440.dp),
                        radius = 20.dp,
                        topAccentBar = p.cool,
                        borderColor = p.cool.copy(alpha = 0.6f),
                        onClick = { vm.openApp(DashAppId.PHONE); vm.dismissIncomingNotification() }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.NotificationsActive, null, tint = p.cool, modifier = Modifier.size(22.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${notif.appName} · ${notif.title}", color = p.tx, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (notif.body.isNotBlank()) {
                                    Text(notif.body, color = p.tx2, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            Icon(
                                Icons.Rounded.VolumeUp,
                                contentDescription = "Read aloud",
                                tint = p.acc,
                                modifier = Modifier.size(22.dp).clickable { vm.readNotificationAloud(notif) }
                            )
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "Dismiss",
                                tint = p.tx2,
                                modifier = Modifier.size(20.dp).clickable { vm.dismissIncomingNotification() }
                            )
                        }
                    }
                }
            }
        }

        // Voice Assistant Banner ("Hey Arsin" Zero-Beep Engine)
        if (state.assistantListening || state.assistantTrainingInProgress || state.assistantTranscript.isNotBlank() || state.assistantReply.isNotBlank()) {
            AssistantBannerOverlay(
                state = state,
                onQuickVoiceCommand = { vm.submitVoiceText(it) },
                onTrainWakeWord = { vm.trainSilentWakeWord() },
                onToggleSilentWake = { vm.setWakeWordEnabled(it) },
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

        // Live Decoded Car Door Open Alert Popup (Peugeot 206 EcoMux / Canbus Box)
        if (state.body.doorPopupVisible && state.body.anyDoorOpen && !isHud) {
            DashCard(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 18.dp)
                    .width(188.dp),
                radius = 22.dp,
                topAccentBar = p.heat,
                borderColor = p.heat.copy(alpha = 0.7f),
                onClick = { vm.dismissDoorPopup() }
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("درب خودرو باز است!", color = p.heat, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                    Spacer(Modifier.height(6.dp))
                    VehicleBodySilhouetteCanvas(body = state.body, modifier = Modifier.size(width = 148.dp, height = 190.dp))
                    Spacer(Modifier.height(4.dp))
                    Text("لمس برای بستن اعلان", color = p.tx2, fontSize = 10.sp)
                }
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
