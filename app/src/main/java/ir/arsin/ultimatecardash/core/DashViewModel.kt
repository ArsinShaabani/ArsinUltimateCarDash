package ir.arsin.ultimatecardash.core

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.net.wifi.WifiManager
import ir.arsin.ultimatecardash.hardware.AstronomicalSunCalc
import ir.arsin.ultimatecardash.hardware.AudioAndMediaEngine
import ir.arsin.ultimatecardash.hardware.AudioDspEngine
import ir.arsin.ultimatecardash.hardware.AvrcpMediaBridge
import ir.arsin.ultimatecardash.hardware.BleTpmsScanner
import ir.arsin.ultimatecardash.hardware.CanObdEngine
import ir.arsin.ultimatecardash.hardware.CarPlayWirelessEngine
import ir.arsin.ultimatecardash.hardware.CarlinkitProtocolCodec
import ir.arsin.ultimatecardash.hardware.DeviceContactsLoader
import ir.arsin.ultimatecardash.hardware.GodwitDialProtocol
import ir.arsin.ultimatecardash.hardware.GodwitDialUsbManager
import ir.arsin.ultimatecardash.hardware.HeadUnitMcuBridge
import ir.arsin.ultimatecardash.hardware.LevelSensorEngine
import ir.arsin.ultimatecardash.hardware.LiveAircraftClient
import ir.arsin.ultimatecardash.hardware.LiveWeatherClient
import ir.arsin.ultimatecardash.hardware.LocationAndTrackEngine
import ir.arsin.ultimatecardash.hardware.NavigationMath
import ir.arsin.ultimatecardash.hardware.NavigationRemoteApi
import ir.arsin.ultimatecardash.hardware.OfflineMapManager
import ir.arsin.ultimatecardash.hardware.OfflineTileMath
import ir.arsin.ultimatecardash.hardware.Peugeot206BodyCanDecoder
import ir.arsin.ultimatecardash.hardware.RoadHazardEngine
import ir.arsin.ultimatecardash.hardware.SportTuningController
import ir.arsin.ultimatecardash.hardware.VehicleBodyDecoderEngine
import ir.arsin.ultimatecardash.hardware.VoiceAssistantEngine
import ir.arsin.ultimatecardash.system.AppUpdaterEngine
import ir.arsin.ultimatecardash.system.CarNotificationListenerService
import ir.arsin.ultimatecardash.system.KioskAndDebloatManager
import ir.arsin.ultimatecardash.system.PrefsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Central state & hardware orchestrator for ArsinUltimateCarDash v1.1.
 * Unifies Godwit's dual-encoder arbitration with On-Screen Haptic Rotary Dials,
 * Modular Optional Hardware Add-Ons, TPMS/Health, Trip Computer, Smart Rules, and Kiosk/Debloat.
 */
class DashViewModel(private val appContext: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val prefs = PrefsStore(appContext)
    val mcuBridge = HeadUnitMcuBridge(appContext)
    val kioskManager = KioskAndDebloatManager(appContext, prefs, mcuBridge)

    private val _state = MutableStateFlow(
        DashUiState(
            darkTheme = prefs.darkTheme,
            accentPreset = prefs.accentPreset,
            cockpitTheme = prefs.cockpitTheme,
            uiFontScale = prefs.uiFontScale,
            uiTouchScale = prefs.uiTouchScale,
            statusBarObdPins = prefs.statusBarObdPinsCsv.split(",").filter { it.isNotBlank() }.toSet(),
            persian = prefs.persian,
            metricUnits = prefs.metricUnits,
            onScreenKnobsMode = prefs.onScreenKnobsMode,
            speedometerStyle = prefs.speedometerStyle,
            enabledAddons = prefs.getEnabledAddons(),
            safetyNoticeVisible = prefs.showSafetyNoticeOnBoot,
            parkSafetyLockEnabled = prefs.parkSafetyLock,
            assistantWakeWordEnabled = prefs.wakeWordEnabled,
            llmEndpointUrl = prefs.llmEndpointUrl,
            offlineTilesPath = prefs.offlineTilesPath,
            cartoApiKeyOverride = prefs.cartoApiKey,
            navMapStyle = prefs.navMapStyle,
            nav3dBuildingsEnabled = prefs.nav3dBuildings,
            navRouterProvider = prefs.navRouterProvider,
            neshanApiKey = prefs.neshanApiKey,
            notificationAccessGranted = CarNotificationListenerService.isPermissionGranted(appContext),
            obd = VehicleObdState(profile = prefs.obdProfile),
            diag = CarDiagState(
                coolantAlertC = prefs.coolantAlertC,
                customDisplacementL = prefs.customDisplacementL,
                volumetricEfficiencyPct = prefs.volumetricEfficiencyPct,
                speedCorrectionPct = prefs.speedCorrectionPct
            ),
            body = VehicleBodyState(profile = prefs.bodyCanProfile),
            sport = SportTuneState(
                driveMode = prefs.sportDriveMode,
                vehicleMassKg = prefs.vehicleMassKg,
                redlineRpm = prefs.redlineRpm,
                shiftLightRpm = prefs.shiftLightRpm,
                drivetrainLossPct = prefs.drivetrainLossPct,
                octaneRon = prefs.octaneRon
            ),
            dsp = AudioDspState(
                enabled = prefs.dspEnabled,
                bassBoostPct = prefs.dspBassPct,
                virtualizerPct = prefs.dspVirtPct
            ),
            trip = TripComputerState(
                tripAKm = prefs.tripAKm,
                tripBKm = prefs.tripBKm
            ),
            smartRules = SmartAutomationState(
                vehicleName = prefs.vehicleName,
                autoNightMode = prefs.autoNightMode,
                autoNightByClock = prefs.autoNightMode != AutoNightMode.MANUAL,
                speedSensitiveVolume = prefs.speedSensitiveVolume,
                speedLimitAlertKmh = prefs.speedLimitAlertKmh,
                lowVoltageGuardEnabled = prefs.lowVoltageGuard,
                autoPlayMediaOnBoot = prefs.autoPlayMediaOnBoot,
                hapticOnScreenKnobs = prefs.hapticOnScreenKnobs
            )
        )
    )
    val state: StateFlow<DashUiState> = _state.asStateFlow()

    private val audioEngine = AudioAndMediaEngine(
        context = appContext,
        onPlaybackChanged = { playing, idx ->
            _state.update {
                it.copy(
                    isMusicPlaying = playing,
                    currentTrackIndex = idx,
                    activeAudioSource = if (playing) "Media" else it.activeAudioSource
                )
            }
            refreshKnobs()
        },
        onRadioStatusChanged = { playing, buffering, err ->
            _state.update {
                it.copy(
                    radioPlaying = playing,
                    radioBuffering = buffering,
                    radioStreamError = err,
                    activeAudioSource = if (playing) "Radio" else it.activeAudioSource
                )
            }
            refreshKnobs()
        }
    )

    private val bleTpmsScanner = BleTpmsScanner(
        context = appContext,
        onSensorPacket = { wheelIdx, psi, tempC, bat, mac ->
            scope.launch {
                _state.update { st ->
                    val updated = st.tpms.tires.mapIndexed { idx, tire ->
                        if (idx == wheelIdx) tire.copy(psi = psi, tempC = tempC, batteryPct = bat, sensorBound = true) else tire
                    }
                    st.copy(tpms = st.tpms.copy(tires = updated, lastBleMessage = "داده زنده BLE TPMS دریافت شد ($mac) ✓"))
                }
            }
        },
        onScanStatus = { scanning, msg ->
            scope.launch {
                _state.update { it.copy(tpms = it.tpms.copy(bleScanning = scanning, lastBleMessage = msg)) }
            }
        }
    )

    private var lastGpsLocMs = 0L
    private var lastScvBoostTier = 0
    private var lastRerouteMs = 0L
    private var lastAnnouncedStepIdx = -1
    private var routeSimJob: Job? = null
    private var mediaPosJob: Job? = null
    private var autoNightJob: Job? = null
    private var roadHazardSnapshot: RoadHazardEngine.OverpassRoadSnapshot? = null
    private var lastHazardFetchLat = 0.0
    private var lastHazardFetchLon = 0.0
    private var lastHazardFetchMs = 0L
    private var lastAnnouncedHazardId = -1L
    private var maintDeltaAccumKm = 0f

    val offlineMapManager = OfflineMapManager(
        context = appContext,
        scope = scope,
        initialDownloadedIds = prefs.downloadedOfflineRegionsCsv.split(",").filter { it.isNotBlank() }.toSet(),
        onStateUpdate = { om -> _state.update { it.copy(offlineMap = om) } },
        onDownloadedRegionsChanged = { ids -> prefs.downloadedOfflineRegionsCsv = ids.joinToString(",") }
    )

    private val avrcpBridge = AvrcpMediaBridge(appContext) { meta ->
        _state.update { st ->
            st.copy(
                externalMedia = meta,
                activeAudioSource = if (meta.isPlaying && !st.isMusicPlaying && !st.radioPlaying) {
                    if (meta.isBluetoothAvrcp) "BT Audio" else meta.sourceLabel.take(10)
                } else st.activeAudioSource
            )
        }
        refreshKnobs()
    }

    private val locationEngine = LocationAndTrackEngine(
        context = appContext,
        onGpsUpdate = { gps ->
            val now = System.currentTimeMillis()
            val dtHours = if (lastGpsLocMs > 0L) ((now - lastGpsLocMs) / 3_600_000f).coerceIn(0f, 0.05f) else 0f
            lastGpsLocMs = now
            val deltaKm = if (gps.speedKmh > 2.5f) gps.speedKmh * dtHours else 0f

            // If user starts physically driving while route simulation preview is on, yield immediately to real GPS!
            if (gps.speedKmh > 8f && _state.value.activeRoute?.simulationActive == true) {
                stopRouteSimulation()
            }

            _state.update { st ->
                val gear = if (gps.speedKmh > 4f) "D" else st.obd.gear
                val nextTripA = st.trip.tripAKm + deltaKm
                val nextTripB = st.trip.tripBKm + deltaKm
                if (deltaKm > 0.02f) {
                    prefs.tripAKm = nextTripA
                    prefs.tripBKm = nextTripB
                }
                val limit = st.smartRules.speedLimitAlertKmh
                val overSpeed = limit > 0 && gps.speedKmh >= limit
                val nextHist = if (deltaKm > 0f) (st.trip.speedSparkline + gps.speedKmh).takeLast(24) else st.trip.speedSparkline
                val roadEval = roadHazardSnapshot?.let { RoadHazardEngine.evaluateProximity(gps.lat, gps.lon, it) }
                val effectiveLimit = roadEval?.roadSpeedLimitKmh?.takeIf { it > 0 } ?: limit
                val overSpeedLive = effectiveLimit > 0 && gps.speedKmh >= (effectiveLimit + 5)

                // Accumulate distance into maintenance reminders smoothly every 1 km
                maintDeltaAccumKm += deltaKm
                val nextMaint = if (maintDeltaAccumKm >= 1.0f) {
                    val dec = maintDeltaAccumKm.toInt()
                    maintDeltaAccumKm -= dec
                    val list = st.tpms.maintenance.map { m ->
                        if (m.intervalKm > 0) m.copy(remainingKm = (m.remainingKm - dec).coerceAtLeast(0)) else m
                    }
                    persistMaintenanceList(list)
                    list
                } else st.tpms.maintenance

                // Real-time road-snapping map-matching onto active OSRM route!
                val matchedRoute = st.activeRoute?.let { r ->
                    if (!r.simulationActive && r.coordinates.size >= 2) {
                        val snap = NavigationMath.snapToRoute(gps.lat, gps.lon, r.coordinates)
                        val (stepIdx, distToTurn) = NavigationMath.resolveActiveStep(snap.snappedLat, snap.snappedLon, r)
                        val curStep = r.steps.getOrNull(stepIdx)
                        val thenStep = r.steps.getOrNull(stepIdx + 1)
                        val remKm = (snap.remainingMeters / 1000f).coerceAtLeast(0f)
                        val spdRef = gps.speedKmh.coerceAtLeast(25f)
                        val remEta = ((remKm / spdRef) * 60f).roundToInt().coerceAtLeast(1)
                        if (stepIdx != lastAnnouncedStepIdx && curStep != null && !st.navVoiceMuted) {
                            lastAnnouncedStepIdx = stepIdx
                            val spoken = if (st.persian) {
                                if (distToTurn in 120..500) "در $distToTurn متری ${curStep.instructionFa}" else curStep.instructionFa
                            } else {
                                if (distToTurn in 120..500) "In $distToTurn meters, ${curStep.instructionEn}" else curStep.instructionEn
                            }
                            voiceEngine.speak(spoken, st.persian)
                        }
                        if (snap.offRouteMeters > 68f && now - lastRerouteMs > 12_000L) {
                            lastRerouteMs = now
                            val dest = r.coordinates.last()
                            startRouteToCoordinate(dest.first, dest.second, r.destinationName)
                        }
                        r.copy(
                            snappedLat = snap.snappedLat,
                            snappedLon = snap.snappedLon,
                            snappedBearingDeg = snap.bearingDeg,
                            offRouteMeters = snap.offRouteMeters,
                            remainingDistanceKm = remKm,
                            remainingEtaMinutes = remEta,
                            progressFraction = snap.progressFraction,
                            currentStepIndex = stepIdx,
                            nextDistMeters = distToTurn,
                            nextManeuver = curStep?.instructionEn ?: r.nextManeuver,
                            nextManeuverFa = curStep?.instructionFa ?: r.nextManeuverFa,
                            nextManeuverType = curStep?.maneuverType ?: r.nextManeuverType,
                            nextManeuverModifier = curStep?.maneuverModifier ?: r.nextManeuverModifier,
                            thenManeuverFa = thenStep?.instructionFa.orEmpty(),
                            thenManeuverType = thenStep?.maneuverType.orEmpty(),
                            thenManeuverModifier = thenStep?.maneuverModifier.orEmpty(),
                            nextStreet = curStep?.streetName ?: r.nextStreet
                        )
                    } else r
                }

                val nextSport = if (!st.obd.connected && gps.speedKmh > 1f) {
                    sportController.onTelemetryTick(
                        current = st.sport,
                        obd = st.obd,
                        gpsSpeedKmh = gps.speedKmh,
                        pitchDeg = st.level.pitchDeg,
                        rollDeg = st.level.rollDeg
                    )
                } else st.sport

                val nextRoadSafety = if (roadEval != null) {
                    st.roadSafety.copy(
                        roadSpeedLimitKmh = roadEval.roadSpeedLimitKmh,
                        nearestHazard = roadEval.nearestHazard,
                        nearestHazardDistM = roadEval.nearestHazardDistM
                    )
                } else st.roadSafety

                st.copy(
                    gps = gps,
                    activeRoute = matchedRoute,
                    roadSafety = nextRoadSafety,
                    speedWarningActive = overSpeed || overSpeedLive,
                    sport = nextSport,
                    tpms = st.tpms.copy(maintenance = nextMaint),
                    obd = if (!st.obd.connected) st.obd.copy(speedKmh = gps.speedKmh.roundToInt(), gear = gear) else st.obd,
                    trip = st.trip.copy(
                        tripAKm = nextTripA,
                        tripBKm = nextTripB,
                        maxSpeedKmh = maxOf(st.trip.maxSpeedKmh, gps.speedKmh),
                        speedSparkline = nextHist
                    )
                )
            }
            if (gps.hasFix) {
                maybeFetchRoadHazards(gps.lat, gps.lon)
                announceApproachingHazardIfNeeded()
                applyAutoNightIfEnabled()
            }
            applySpeedSensitiveVolume(gps.speedKmh)
        },
        onTrackUpdate = { track ->
            track.bestZeroToHundredSec?.let { best ->
                val prev = prefs.bestZeroToHundredSec
                if (prev <= 0f || best < prev) prefs.bestZeroToHundredSec = best
            }
            _state.update { it.copy(track = track) }
        },
        onTrailProgress = { km ->
            _state.update { it.copy(recordedTrailKm = km) }
        }
    )

    private val levelEngine = LevelSensorEngine(appContext) { lvl ->
        _state.update { it.copy(level = lvl) }
    }

    private val dspEngine = AudioDspEngine()
    private val sportController = SportTuningController(appContext)

    val appUpdater = AppUpdaterEngine(
        context = appContext,
        scope = scope,
        prefs = prefs,
        onStateUpdate = { upd ->
            _state.update { it.copy(appUpdate = upd) }
        }
    )

    val carPlayEngine = CarPlayWirelessEngine(
        context = appContext,
        scope = scope,
        onStateUpdate = { cp -> _state.update { it.copy(carPlay = cp) } }
    )

    val bodyDecoderEngine = VehicleBodyDecoderEngine(
        context = appContext,
        onBodyUpdate = { bodyState, swcAction ->
            _state.update { st ->
                val nextClimate = st.climate.copy(
                    outsideTempC = bodyState.outsideTempC.roundToInt(),
                    acOn = bodyState.acCompressorOn,
                    fanLevel = bodyState.acBlowerLevel.coerceIn(0, 7)
                )
                val nextGear = if (bodyState.reverseActive) "R" else st.obd.gear
                st.copy(
                    body = bodyState,
                    climate = nextClimate,
                    obd = st.obd.copy(gear = nextGear)
                )
            }
            if (swcAction != null) {
                when (swcAction) {
                    Peugeot206BodyCanDecoder.SwcAction.VOL_UP -> adjustVolume(+4)
                    Peugeot206BodyCanDecoder.SwcAction.VOL_DOWN -> adjustVolume(-4)
                    Peugeot206BodyCanDecoder.SwcAction.MUTE -> toggleMute()
                    Peugeot206BodyCanDecoder.SwcAction.NEXT_TRACK -> nextTrack()
                    Peugeot206BodyCanDecoder.SwcAction.PREV_TRACK -> prevTrack()
                    Peugeot206BodyCanDecoder.SwcAction.SOURCE -> openApp(if (_state.value.activeApp == DashAppId.MEDIA) DashAppId.RADIO else DashAppId.MEDIA)
                    Peugeot206BodyCanDecoder.SwcAction.VOICE -> startVoiceAssistant()
                }
            }
        }
    )

    val obdEngine = CanObdEngine(
        context = appContext,
        scope = scope,
        onStateUpdate = { obd ->
            _state.update { st ->
                val lowVoltAlert = st.smartRules.lowVoltageGuardEnabled && obd.batteryVolts in 6.0f..st.smartRules.lowVoltageThreshold
                val hotEngineAlert = obd.coolantTempC >= st.diag.coolantAlertC
                val alert = when {
                    hotEngineAlert -> "ENGINE OVERHEAT (${obd.coolantTempC}°C) — Pull over safely!"
                    lowVoltAlert -> "Low Car Battery (${"%.1f".format(obd.batteryVolts)}V) — Start engine!"
                    else -> ""
                }
                val mergedObd = obd.copy(profile = st.obd.profile)
                val updatedSport = sportController.onTelemetryTick(
                    current = st.sport,
                    obd = mergedObd,
                    gpsSpeedKmh = st.gps.speedKmh,
                    pitchDeg = st.level.pitchDeg,
                    rollDeg = st.level.rollDeg
                )
                // Auto-lock Diag Edit Mode if vehicle starts moving above 3 km/h for safety!
                val safeDiag = if (mergedObd.speedKmh > 3 && st.diag.editModeUnlocked) {
                    st.diag.copy(editModeUnlocked = false)
                } else st.diag
                st.copy(
                    obd = mergedObd,
                    diag = safeDiag,
                    sport = updatedSport,
                    alertMessage = alert
                )
            }
        },
        onTerminalLine = { line ->
            _state.update { st ->
                st.copy(obdTerminalLines = (st.obdTerminalLines + line).takeLast(50))
            }
        },
        onRawCanLine = { rawLine ->
            bodyDecoderEngine.feedRawCanLine(rawLine)
        }
    )

    private val voiceEngine: VoiceAssistantEngine = VoiceAssistantEngine(
        context = appContext,
        scope = scope,
        onWakeStateChanged = { wakeActive, cmdListening ->
            _state.update {
                it.copy(
                    assistantWakeActive = wakeActive,
                    assistantListening = cmdListening
                )
            }
        },
        onRmsLevel = { rms ->
            _state.update { it.copy(assistantRmsLevel = rms) }
        },
        onPartialText = { partial ->
            _state.update { it.copy(assistantTranscript = partial) }
        },
        onWakeTriggered = { oneShotCommand ->
            if (!oneShotCommand.isNullOrBlank()) {
                handleVoiceTranscript(oneShotCommand)
            } else {
                val greet = if (_state.value.persian) "بله؟ گوش می‌کنم..." else "Yes, I'm Arsin — listening..."
                _state.update { it.copy(assistantTranscript = "Hey Arsin ✓", assistantReply = greet, assistantListening = true) }
                voiceEngine.speak(if (_state.value.persian) "بله، گوش می‌کنم" else "Yes, listening", _state.value.persian)
            }
        },
        onCommandTranscript = { transcript ->
            handleVoiceTranscript(transcript)
        }
    )

    private val dialUsbManager = GodwitDialUsbManager(
        context = appContext,
        scope = scope,
        onDialEvent = { side, kind, arg ->
            scope.launch { handleRawDialEvent(side, kind, arg) }
        },
        onConnectionChanged = { left, right ->
            _state.update { it.copy(leftDialConnected = left, rightDialConnected = right) }
            refreshKnobs(pushToDials = true)
        }
    )

    private var toastJob: Job? = null
    private var volumeHudJob: Job? = null
    private var callTimerJob: Job? = null
    private var ringLoopJob: Job? = null
    private var dialDownAt = longArrayOf(0L, 0L)
    private var selectedLightChannel = 0
    private var climateKnobMode = 0

    fun start() {
        levelEngine.setOffsets(prefs.pitchZeroOffset, prefs.rollZeroOffset)
        val restoredMaint = loadMaintenanceListFromPrefs()
        val restoredDock = loadDockSlotsFromPrefs()
        val trainedWake = voiceEngine.loadSavedWakeTemplate(prefs.wakeTemplateCsv)
        val restoredPlaces = loadSavedPlacesFromPrefs()
        _state.update {
            it.copy(
                volumeLevel = audioEngine.getSystemVolumePercent(),
                assistantWakeTrained = trainedWake,
                savedPlaces = restoredPlaces,
                dockSlots = restoredDock,
                offlineMap = offlineMapManager.currentState(),
                track = it.track.copy(bestZeroToHundredSec = prefs.bestZeroToHundredSec.takeIf { b -> b > 0f }),
                tpms = it.tpms.copy(maintenance = restoredMaint)
            )
        }
        applyAutoNightIfEnabled()
        autoNightJob?.cancel()
        autoNightJob = scope.launch {
            while (isActive) {
                delay(60_000L)
                applyAutoNightIfEnabled()
            }
        }
        voiceEngine.initTts()
        // Only start ZERO-BEEP silent AudioRecord wake engine if user explicitly enabled AND trained their voice print!
        if (prefs.wakeWordEnabled && trainedWake) {
            voiceEngine.setAlwaysOnWakeEnabled(true, _state.value.persian)
        }
        if (prefs.autoCheckUpdates) {
            scope.launch {
                delay(5500)
                appUpdater.checkForUpdates(manual = false)
            }
        }
        dspEngine.attach(0)
        obdEngine.setCalibration(prefs.customDisplacementL, prefs.volumetricEfficiencyPct, prefs.speedCorrectionPct)
        val initDsp = _state.value.dsp
        dspEngine.applyState(initDsp.enabled, initDsp.bandsDb, initDsp.bassBoostPct, initDsp.virtualizerPct)
        bodyDecoderEngine.setState(_state.value.body)
        bodyDecoderEngine.start()
        avrcpBridge.start()
        carPlayEngine.inspectEnvironment()
        locationEngine.start()
        levelEngine.start()
        if (AddonModuleId.USB_ROTARY_DIALS in _state.value.enabledAddons) {
            dialUsbManager.start()
        }
        refreshSystemInfo()
        refreshMediaLibraries()
        refreshDeviceContacts()
        refreshLiveWeather()
        refreshKnobs(pushToDials = true)
        startRingLoop()
        startMediaPositionLoop()
        startNotificationCollector()
        if (_state.value.smartRules.autoPlayMediaOnBoot) {
            scope.launch {
                delay(1500)
                if (_state.value.tracks.isNotEmpty() && !_state.value.isMusicPlaying) togglePlayPause()
            }
        }
    }

    fun stop() {
        ringLoopJob?.cancel()
        routeSimJob?.cancel()
        mediaPosJob?.cancel()
        autoNightJob?.cancel()
        offlineMapManager.cancelDownload()
        avrcpBridge.stop()
        bleTpmsScanner.stopScan()
        locationEngine.stop()
        levelEngine.stop()
        dialUsbManager.stop()
        bodyDecoderEngine.stop()
        carPlayEngine.release()
        sportController.stopCsvLog()
        obdEngine.disconnect()
        audioEngine.release()
        dspEngine.release()
        voiceEngine.release()
        scope.cancel()
    }

    fun onPermissionsGranted() {
        locationEngine.restart()
        refreshMediaLibraries()
        refreshDeviceContacts()
        if (_state.value.assistantWakeWordEnabled && _state.value.assistantWakeTrained) {
            voiceEngine.setAlwaysOnWakeEnabled(true, _state.value.persian)
        }
    }

    fun refreshLocationBinding() {
        locationEngine.start()
        avrcpBridge.refreshMediaSessions()
    }

    fun requestFreshGpsFix() {
        if (!locationEngine.hasLocationPermission()) {
            showToast("ابتدا مجوز موقعیت (GPS) را تأیید کنید")
            return
        }
        if (!locationEngine.isLocationServiceEnabled()) {
            showToast("سرویس مکان‌یاب (GPS) دستگاه خاموش است — از تنظیمات روشن کنید")
            return
        }
        locationEngine.requestImmediateFix()
        showToast("در حال دریافت موقعیت دقیق GPS / Fused...")
    }

    private fun startMediaPositionLoop() {
        mediaPosJob?.cancel()
        mediaPosJob = scope.launch {
            while (isActive) {
                if (_state.value.isMusicPlaying) {
                    val (pos, dur) = audioEngine.getPositionAndDuration()
                    _state.update { it.copy(mediaPositionMs = pos, mediaDurationMs = dur) }
                }
                delay(500)
            }
        }
    }

    private fun applyAutoNightIfEnabled() {
        val st = _state.value
        val rules = st.smartRules
        val sun = AstronomicalSunCalc.computeForNow(st.gps.lat, st.gps.lon)
        val shouldDark = when (rules.autoNightMode) {
            AutoNightMode.MANUAL -> null
            AutoNightMode.SUNRISE_SUNSET_GPS -> sun.isNightNow
            AutoNightMode.FIXED_CLOCK -> {
                val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                hour >= rules.nightStartHour || hour < rules.nightEndHour
            }
        }
        _state.update { cur ->
            cur.copy(
                darkTheme = shouldDark ?: cur.darkTheme,
                smartRules = cur.smartRules.copy(
                    sunriseLabel = sun.sunriseLabel,
                    sunsetLabel = sun.sunsetLabel
                )
            )
        }
    }

    private fun applySpeedSensitiveVolume(speedKmh: Float) {
        if (!_state.value.smartRules.speedSensitiveVolume || _state.value.muted) return
        val tier = when {
            speedKmh >= 100f -> 2
            speedKmh >= 60f -> 1
            else -> 0
        }
        if (tier != lastScvBoostTier) {
            val delta = (tier - lastScvBoostTier) * 4
            lastScvBoostTier = tier
            val next = (_state.value.volumeLevel + delta).coerceIn(10, 95)
            audioEngine.setSystemVolumePercent(next)
            _state.update { it.copy(volumeLevel = next) }
        }
    }

    fun refreshSystemInfo() {
        scope.launch(Dispatchers.IO) {
            val kioskState = kioskManager.inspectState(_state.value.kiosk.lastActionMessage)
            val apps = mcuBridge.loadLaunchableApps()
            val trails = locationEngine.loadSavedTrails()
            val ssid = readWifiSsid()
            val notifPerm = CarNotificationListenerService.isPermissionGranted(appContext)
            _state.update {
                it.copy(
                    kiosk = kioskState,
                    androidApps = apps,
                    gpxTrails = if (trails.isNotEmpty()) trails else it.gpxTrails,
                    wifiSsid = ssid,
                    notificationAccessGranted = notifPerm
                )
            }
        }
    }

    fun refreshMediaLibraries() {
        scope.launch(Dispatchers.IO) {
            val music = audioEngine.scanMusic()
            val videos = audioEngine.scanVideos()
            val photos = audioEngine.scanPhotos()
            audioEngine.setTracks(music)
            _state.update {
                it.copy(
                    tracks = music,
                    videos = videos,
                    photos = photos
                )
            }
        }
    }

    fun refreshDeviceContacts() {
        scope.launch(Dispatchers.IO) {
            val (list, fromDevice) = DeviceContactsLoader.loadContacts(appContext)
            val (calls, callsLoaded) = DeviceContactsLoader.loadRecentCallLog(appContext)
            val notifPerm = CarNotificationListenerService.isPermissionGranted(appContext)
            _state.update {
                it.copy(
                    contacts = list,
                    contactsLoadedFromDevice = fromDevice,
                    callLog = calls,
                    callLogLoaded = callsLoaded,
                    notificationAccessGranted = notifPerm
                )
            }
        }
    }

    private fun startNotificationCollector() {
        scope.launch {
            CarNotificationListenerService.notifications.collect { list ->
                _state.update {
                    it.copy(
                        liveNotifications = list,
                        notificationAccessGranted = CarNotificationListenerService.isPermissionGranted(appContext)
                    )
                }
            }
        }
        scope.launch {
            CarNotificationListenerService.latestIncoming.collect { incoming ->
                _state.update { it.copy(incomingNotification = incoming) }
                if (incoming != null) {
                    delay(7500)
                    if (_state.value.incomingNotification?.key == incoming.key) {
                        CarNotificationListenerService.dismissIncomingBanner()
                    }
                }
            }
        }
    }

    fun openNotificationAccessSettings() {
        CarNotificationListenerService.openNotificationAccessSettings(appContext)
        showToast("در لیست بازشده، «Arsin CarDash Notifications» را روشن کنید")
    }

    fun readNotificationAloud(n: LiveNotificationItem) {
        val text = "پیام از ${n.appName}. ${n.title}. ${n.body}".take(240)
        voiceEngine.speak(text, _state.value.persian)
    }

    fun dismissIncomingNotification() = CarNotificationListenerService.dismissIncomingBanner()
    fun clearNotificationLocal(key: String) = CarNotificationListenerService.removeLocal(key)

    fun refreshLiveWeather() {
        val g = _state.value.gps
        _state.update { it.copy(weather = it.weather.copy(loading = true, error = "")) }
        scope.launch(Dispatchers.IO) {
            val res = runCatching { LiveWeatherClient.fetchForLocation(g.lat, g.lon) }
            res.onSuccess { w ->
                _state.update { st ->
                    st.copy(
                        weather = w,
                        // Update outside temp in StatusBar automatically when Vehicle CAN bus is not actively overriding it
                        climate = if (st.body.decodedFramesCount == 0) st.climate.copy(outsideTempC = w.tempC.roundToInt()) else st.climate
                    )
                }
            }.onFailure { err ->
                _state.update {
                    it.copy(weather = it.weather.copy(loading = false, error = "خطا در دریافت آب‌وهوای زنده (اینترنت را بررسی کنید)"))
                }
            }
        }
    }

    fun refreshLiveAircraftRadar() {
        val g = _state.value.gps
        _state.update { it.copy(aircraftLoading = true) }
        scope.launch(Dispatchers.IO) {
            val res = runCatching { LiveAircraftClient.fetchOverheadAircraft(g.lat, g.lon) }
            res.onSuccess { list ->
                _state.update {
                    it.copy(
                        aircraftTargets = list,
                        aircraftLoading = false,
                        aircraftLiveSource = "OpenSky Live ADS-B (${"%.2f".format(g.lat)}°, ${"%.2f".format(g.lon)}°)"
                    )
                }
            }.onFailure {
                _state.update {
                    it.copy(
                        aircraftLoading = false,
                        aircraftLiveSource = "OpenSky Offline — اینترنت را بررسی کنید"
                    )
                }
            }
        }
    }

    fun onDashcamRecordingChanged(recording: Boolean, elapsedSec: Int, savedUri: String) {
        _state.update {
            it.copy(
                dashcamRecording = recording,
                dashcamElapsedSec = elapsedSec,
                dashcamLastClipPath = if (savedUri.isNotBlank()) savedUri else it.dashcamLastClipPath
            )
        }
        if (!recording && savedUri.isNotBlank()) {
            showToast("ویدیو دش‌کم با موفقیت در گالری Movies/ArsinDashcam ذخیره شد ✓")
        }
    }

    @Suppress("DEPRECATION")
    private fun readWifiSsid(): String = runCatching {
        val wm = appContext.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        val raw = wm?.connectionInfo?.ssid?.trim('"').orEmpty()
        if (raw == "<unknown ssid>" || raw == "0x") "" else raw
    }.getOrDefault("")

    // --- Navigation, Cockpit Customization & Optional Add-On Modules ---

    fun openApp(app: DashAppId) {
        _state.update {
            it.copy(
                activeApp = app,
                launcherOpen = false,
                knobPanelSide = -1,
                videoFullscreen = false
            )
        }
        refreshKnobs(pushToDials = true)
    }

    fun toggleLauncher() {
        _state.update {
            it.copy(
                launcherOpen = !it.launcherOpen,
                knobPanelSide = -1,
                videoFullscreen = false
            )
        }
        refreshKnobs(pushToDials = true)
    }

    fun toggleKnobPanel(side: Int) {
        _state.update { it.copy(knobPanelSide = if (it.knobPanelSide == side) -1 else side) }
    }

    fun closeOverlays(): Boolean {
        val st = _state.value
        return when {
            st.screenBlackout -> { _state.update { it.copy(screenBlackout = false) }; true }
            st.videoFullscreen -> { _state.update { it.copy(videoFullscreen = false) }; true }
            st.knobPanelSide >= 0 -> { _state.update { it.copy(knobPanelSide = -1) }; true }
            st.assistantListening || st.assistantReply.isNotBlank() -> { dismissAssistant(); true }
            st.launcherOpen -> { _state.update { it.copy(launcherOpen = false) }; true }
            st.activeApp != DashAppId.HOME -> { openApp(DashAppId.HOME); true }
            else -> false
        }
    }

    fun acceptSafetyNotice() = _state.update { it.copy(safetyNoticeVisible = false) }
    fun toggleScreenBlackout() = _state.update { it.copy(screenBlackout = !it.screenBlackout) }

    fun setDarkTheme(dark: Boolean) {
        prefs.darkTheme = dark
        _state.update { it.copy(darkTheme = dark) }
        refreshKnobs(pushToDials = true)
    }

    fun setAccentPreset(preset: DashAccentPreset) {
        prefs.accentPreset = preset
        _state.update { it.copy(accentPreset = preset) }
        refreshKnobs(pushToDials = true)
        showToast("Theme: ${preset.labelEn}")
    }

    fun setCockpitTheme(theme: CockpitLayoutTheme) {
        prefs.cockpitTheme = theme
        _state.update { it.copy(cockpitTheme = theme) }
        showToast("تم داشبورد تغییر کرد: ${theme.labelFa} ✓")
    }

    fun setUiFontScale(scale: Float) {
        val clamped = scale.coerceIn(0.85f, 1.40f)
        prefs.uiFontScale = clamped
        _state.update { it.copy(uiFontScale = clamped) }
    }

    fun setUiTouchScale(scale: Float) {
        val clamped = scale.coerceIn(0.90f, 1.25f)
        prefs.uiTouchScale = clamped
        _state.update { it.copy(uiTouchScale = clamped) }
    }

    fun toggleStatusBarObdPin(pinKey: String) {
        val cur = _state.value.statusBarObdPins
        val next = if (pinKey in cur) cur - pinKey else if (cur.size < 4) cur + pinKey else cur
        if (next == cur && pinKey !in cur) {
            showToast("حداکثر ۴ شاخص در نوار بالا قابل پین شدن است")
            return
        }
        prefs.statusBarObdPinsCsv = next.joinToString(",")
        _state.update { it.copy(statusBarObdPins = next) }
    }

    fun setNavRouterProvider(provider: NavRouterProvider) {
        prefs.navRouterProvider = provider
        _state.update { it.copy(navRouterProvider = provider) }
        showToast("موتور مسیریاب: ${provider.labelFa}")
    }

    fun setNeshanApiKey(key: String) {
        val clean = key.trim()
        prefs.neshanApiKey = clean
        _state.update { it.copy(neshanApiKey = clean) }
        showToast(if (clean.isNotBlank()) "کلید API مسیریاب نشان ذخیره شد ✓" else "کلید نشان پاک شد")
    }

    fun exportSettingsBackupToFile() {
        runCatching {
            val dir = appContext.getExternalFilesDir(android.os.Environment.DIRECTORY_DOCUMENTS) ?: appContext.filesDir
            dir.mkdirs()
            val outFile = java.io.File(dir, "ArsinCarDash_Backup.json")
            outFile.writeText(prefs.exportBackupJson())
            showToast("بکاپ تنظیمات ذخیره شد: ${outFile.name} ✓")
        }.onFailure {
            showToast("خطا در ذخیره بکاپ: ${it.message}")
        }
    }

    fun importSettingsBackupFromFile() {
        runCatching {
            val dir = appContext.getExternalFilesDir(android.os.Environment.DIRECTORY_DOCUMENTS) ?: appContext.filesDir
            val inFile = java.io.File(dir, "ArsinCarDash_Backup.json")
            if (!inFile.exists()) {
                showToast("فایل ArsinCarDash_Backup.json یافت نشد")
                return
            }
            val ok = prefs.importBackupJson(inFile.readText())
            if (ok) {
                _state.update {
                    it.copy(
                        darkTheme = prefs.darkTheme,
                        accentPreset = prefs.accentPreset,
                        cockpitTheme = prefs.cockpitTheme,
                        uiFontScale = prefs.uiFontScale,
                        uiTouchScale = prefs.uiTouchScale,
                        persian = prefs.persian,
                        navMapStyle = prefs.navMapStyle
                    )
                }
                showToast("تمام تنظیمات از فایل بکاپ بازیابی شدند ✓")
            } else {
                showToast("فایل بکاپ معتبر نبود")
            }
        }
    }

    fun cycleAccentPreset() {
        val list = DashAccentPreset.entries
        val next = list[(list.indexOf(_state.value.accentPreset) + 1) % list.size]
        setAccentPreset(next)
    }

    fun setOnScreenKnobsMode(mode: OnScreenKnobsMode) {
        prefs.onScreenKnobsMode = mode
        _state.update { it.copy(onScreenKnobsMode = mode) }
        showToast("On-Screen Knobs: ${mode.labelEn}")
    }

    fun setSpeedometerStyle(style: SpeedometerStyle) {
        prefs.speedometerStyle = style
        _state.update { it.copy(speedometerStyle = style) }
    }

    fun cycleSpeedometerStyle() {
        val list = SpeedometerStyle.entries
        val next = list[(list.indexOf(_state.value.speedometerStyle) + 1) % list.size]
        setSpeedometerStyle(next)
        refreshKnobs(pushToDials = true)
    }

    /** Enables/Disables optional hardware add-on modules (0% resource usage when OFF!) */
    fun setAddonEnabled(addon: AddonModuleId, enabled: Boolean) {
        prefs.setAddonEnabled(addon, enabled)
        val nextSet = if (enabled) _state.value.enabledAddons + addon else _state.value.enabledAddons - addon
        _state.update { it.copy(enabledAddons = nextSet) }
        when (addon) {
            AddonModuleId.USB_ROTARY_DIALS -> {
                if (enabled) dialUsbManager.start() else dialUsbManager.stop()
            }
            AddonModuleId.OBD_CAN_ADAPTER -> {
                if (!enabled) obdEngine.disconnect()
            }
            AddonModuleId.DASHCAM_LOOP -> {
                if (!enabled) _state.update { it.copy(dashcamRecording = false) }
            }
            else -> {}
        }
        showToast("${addon.titleEn}: ${if (enabled) "ENABLED" else "DISABLED (Zero RAM)"}")
    }

    fun toggleDashcamRecording() {
        val next = !_state.value.dashcamRecording
        if (next && AddonModuleId.DASHCAM_LOOP !in _state.value.enabledAddons) {
            setAddonEnabled(AddonModuleId.DASHCAM_LOOP, true)
        }
        _state.update { it.copy(dashcamRecording = next) }
        showToast(if (next) "Dashcam Loop Recording STARTED" else "Dashcam Stopped & Saved")
    }

    // --- Smart Car Automation Rules ---

    fun setVehicleName(name: String) {
        val clean = name.trim().ifBlank { "Arsin GT" }
        prefs.vehicleName = clean
        _state.update { it.copy(smartRules = it.smartRules.copy(vehicleName = clean)) }
    }

    fun setAutoNightByClock(on: Boolean) {
        setAutoNightMode(if (on) AutoNightMode.SUNRISE_SUNSET_GPS else AutoNightMode.MANUAL)
    }

    fun setAutoNightMode(mode: AutoNightMode) {
        prefs.autoNightMode = mode
        _state.update {
            it.copy(
                smartRules = it.smartRules.copy(
                    autoNightMode = mode,
                    autoNightByClock = mode != AutoNightMode.MANUAL
                )
            )
        }
        applyAutoNightIfEnabled()
        showToast("تغییر خودکار تم شب/روز: ${mode.labelFa}")
    }

    // --- Customizable Bottom Dock Shortcuts (Feature 1) ---

    fun openDockSlot(slot: DockSlotItem) {
        if (slot.type == "android") {
            launchAndroidApp(slot.targetId)
        } else {
            val app = DashAppId.entries.firstOrNull { it.id == slot.targetId } ?: DashAppId.HOME
            openApp(app)
        }
    }

    fun updateDockSlot(slotIndex: Int, item: DockSlotItem) {
        val cur = _state.value.dockSlots.toMutableList()
        if (slotIndex !in cur.indices) return
        cur[slotIndex] = item
        persistDockSlots(cur)
        _state.update { it.copy(dockSlots = cur) }
        showToast("میانبر نوار پایین به‌روز شد: ${item.labelFa} ✓")
    }

    fun resetDefaultDockSlots() {
        val defaults = defaultDockSlots()
        persistDockSlots(defaults)
        _state.update { it.copy(dockSlots = defaults) }
        showToast("نوار میانبر پایین به حالت پیش‌فرض بازگشت ✓")
    }

    private fun loadDockSlotsFromPrefs(): List<DockSlotItem> = runCatching {
        val raw = prefs.customDockSlotsJson
        if (raw.isBlank()) return defaultDockSlots()
        val arr = JSONArray(raw)
        if (arr.length() == 0) return defaultDockSlots()
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            DockSlotItem(o.getString("type"), o.getString("id"), o.getString("fa"), o.getString("en"))
        }
    }.getOrElse { defaultDockSlots() }

    private fun persistDockSlots(list: List<DockSlotItem>) {
        val arr = JSONArray()
        list.forEach { s ->
            arr.put(JSONObject().put("type", s.type).put("id", s.targetId).put("fa", s.labelFa).put("en", s.labelEn))
        }
        prefs.customDockSlotsJson = arr.toString()
    }

    // --- Offline Iran / Regional Map Downloader (Feature 2) ---

    fun downloadOfflineRegion(preset: OfflineRegionPreset) {
        offlineMapManager.startDownloadRegion(preset)
        showToast("شروع دانلود نقشه آفلاین ${preset.nameFa}...")
    }

    fun downloadCurrentGpsOfflineArea() {
        val g = _state.value.gps
        downloadOfflineRegion(OfflineTileMath.buildCurrentAreaPreset(g.lat, g.lon))
    }

    fun cancelOfflineDownload() = offlineMapManager.cancelDownload()
    fun clearOfflineMapCache() {
        offlineMapManager.clearOfflineCache()
        showToast("کش نقشه آفلاین پاک شد ✓")
    }

    // --- OSM Road Speed Limit, Speed Cameras & Speed Bumps (Feature 3) ---

    private fun maybeFetchRoadHazards(lat: Double, lon: Double) {
        val now = System.currentTimeMillis()
        val movedM = if (lastHazardFetchLat == 0.0) Double.MAX_VALUE
        else NavigationMath.haversineMeters(lastHazardFetchLat, lastHazardFetchLon, lat, lon)
        if (movedM < 1800.0 && now - lastHazardFetchMs < 65_000L) return
        lastHazardFetchLat = lat
        lastHazardFetchLon = lon
        lastHazardFetchMs = now
        scope.launch(Dispatchers.IO) {
            val snap = RoadHazardEngine.fetchAround(lat, lon) ?: return@launch
            roadHazardSnapshot = snap
            val eval = RoadHazardEngine.evaluateProximity(lat, lon, snap)
            _state.update {
                it.copy(
                    roadSafety = RoadSafetyState(
                        roadSpeedLimitKmh = eval.roadSpeedLimitKmh,
                        nearestHazard = eval.nearestHazard,
                        nearestHazardDistM = eval.nearestHazardDistM,
                        cachedHazardsCount = snap.hazards.size,
                        lastFetchLabel = "OSM زنده (${snap.hazards.size} دوربین/سرعت‌گیر)"
                    )
                )
            }
        }
    }

    fun refreshRoadHazardsNow() {
        lastHazardFetchMs = 0L
        val g = _state.value.gps
        maybeFetchRoadHazards(g.lat, g.lon)
        showToast("در حال دریافت محدودیت سرعت و دوربین‌های OSM اطراف...")
    }

    private fun announceApproachingHazardIfNeeded() {
        val st = _state.value
        val hz = st.roadSafety.nearestHazard ?: return
        if (hz.id == lastAnnouncedHazardId || st.navVoiceMuted) return
        if (st.roadSafety.nearestHazardDistM in 30..380) {
            lastAnnouncedHazardId = hz.id
            val msg = when (hz.type) {
                "camera" -> "دوربین کنترل سرعت در ${st.roadSafety.nearestHazardDistM} متری"
                "toll" -> "ایستگاه عوارضی در ${st.roadSafety.nearestHazardDistM} متری"
                else -> "سرعت‌گیر در ${st.roadSafety.nearestHazardDistM} متری"
            }
            voiceEngine.speak(msg, true)
        }
    }

    fun setSpeedSensitiveVolume(on: Boolean) {
        prefs.speedSensitiveVolume = on
        _state.update { it.copy(smartRules = it.smartRules.copy(speedSensitiveVolume = on)) }
    }

    fun setSpeedLimitAlertKmh(limit: Int) {
        val v = limit.coerceIn(0, 220)
        prefs.speedLimitAlertKmh = v
        _state.update { it.copy(smartRules = it.smartRules.copy(speedLimitAlertKmh = v)) }
    }

    fun setLowVoltageGuard(on: Boolean) {
        prefs.lowVoltageGuard = on
        _state.update { it.copy(smartRules = it.smartRules.copy(lowVoltageGuardEnabled = on)) }
    }

    fun setAutoPlayMediaOnBoot(on: Boolean) {
        prefs.autoPlayMediaOnBoot = on
        _state.update { it.copy(smartRules = it.smartRules.copy(autoPlayMediaOnBoot = on)) }
    }

    fun setHapticOnScreenKnobs(on: Boolean) {
        prefs.hapticOnScreenKnobs = on
        _state.update { it.copy(smartRules = it.smartRules.copy(hapticOnScreenKnobs = on)) }
    }

    // --- TPMS, OBD-II DTC Fault Scanner, Maintenance & Trip Computer ---

    fun toggleTpmsUnit() {
        _state.update { it.copy(tpms = it.tpms.copy(useBarUnit = !it.tpms.useBarUnit)) }
    }

    fun scanBleTpmsSensors() {
        bleTpmsScanner.startScan(timeoutMs = 10_000L) { block ->
            scope.launch { block() }
        }
    }

    fun adjustManualTirePsi(wheelIndex: Int, deltaPsi: Float) {
        _state.update { st ->
            val updated = st.tpms.tires.mapIndexed { idx, tire ->
                if (idx == wheelIndex) tire.copy(psi = (tire.psi + deltaPsi).coerceIn(15f, 60f)) else tire
            }
            st.copy(tpms = st.tpms.copy(tires = updated, lastBleMessage = "فشار باد چرخ به‌صورت دستی ثبت شد ✓"))
        }
    }

    // --- Peugeot 206 / OBD-II Profile, Terminal, DSP Equalizer & Windshield HUD ---

    fun setObdProfile(profile: ObdVehicleProfile) {
        prefs.obdProfile = profile
        prefs.customDisplacementL = profile.displacementLiters
        obdEngine.setCalibration(profile.displacementLiters, _state.value.diag.volumetricEfficiencyPct, _state.value.diag.speedCorrectionPct)
        _state.update {
            it.copy(
                obd = it.obd.copy(profile = profile),
                diag = it.diag.copy(customDisplacementL = profile.displacementLiters)
            )
        }
        showToast("Car Profile: ${profile.shortName}")
    }

    fun scanObdBluetoothDevices() {
        _state.update { it.copy(diag = it.diag.copy(bleScanning = true)) }
        obdEngine.scanBluetoothObdDevices(
            onDevicesUpdated = { list ->
                scope.launch {
                    _state.update { it.copy(diag = it.diag.copy(discoveredDevices = list)) }
                }
            },
            onScanFinished = {
                scope.launch {
                    _state.update { it.copy(diag = it.diag.copy(bleScanning = false)) }
                }
            }
        )
    }

    fun connectObdDevice(device: BtObdDeviceItem) {
        obdEngine.connectAdapter(
            deviceItem = device,
            profile = _state.value.obd.profile,
            onStatus = { msg -> scope.launch { showToast(msg) } },
            onDiagMetadata = { proto, vin, pids ->
                scope.launch {
                    _state.update {
                        it.copy(diag = it.diag.copy(activeProtocolDesc = proto, vin = vin, supportedPidsCount = pids))
                    }
                }
            }
        )
    }

    fun autoProbe206Ecu() {
        _state.update { it.copy(diag = it.diag.copy(probingProtocol = true, lastProbeReport = "Testing CAN 500k -> KWP Fast -> KWP Slow...")) }
        obdEngine.autoProbe206Protocols { report, protoDesc ->
            scope.launch {
                _state.update {
                    it.copy(diag = it.diag.copy(probingProtocol = false, lastProbeReport = report, activeProtocolDesc = protoDesc))
                }
                showToast(report)
            }
        }
    }

    fun runFullDiagScan() {
        if (!_state.value.obd.connected) {
            showToast("Demo Scan — connect your YMOBD B02-V for live ECU codes")
            val demo = listOf(
                DtcFaultCode("P0171", "System Too Lean (Bank 1)", "مخلوط سوخت رقیق (افت فشار پمپ بنزین یا نشتی هوا)", "WARN", "Confirmed"),
                DtcFaultCode("P0420", "Catalyst System Efficiency Below Threshold", "افت راندمان کاتالیزور اگزوز", "WARN", "Pending")
            )
            _state.update {
                it.copy(
                    diag = it.diag.copy(
                        confirmedDtcs = listOf(demo[0]),
                        pendingDtcs = listOf(demo[1]),
                        permanentDtcs = emptyList(),
                        readiness = DiagReadinessState(milOn = true, dtcCountFromMil = 1, catalystReady = false),
                        freezeFrame = FreezeFrameSnapshot("P0171", 2150, 62, 91, 44)
                    ),
                    tpms = it.tpms.copy(dtcCodes = demo)
                )
            }
            return
        }
        showToast("Running Full ECU Diagnostic Scan (Modes 01/02/03/07/0A)...")
        obdEngine.runFullDiagnosticScan { readiness, confirmed, pending, permanent, ff ->
            scope.launch {
                val combined = confirmed + pending + permanent
                _state.update {
                    it.copy(
                        diag = it.diag.copy(
                            readiness = readiness,
                            confirmedDtcs = confirmed,
                            pendingDtcs = pending,
                            permanentDtcs = permanent,
                            freezeFrame = ff
                        ),
                        tpms = it.tpms.copy(dtcCodes = combined)
                    )
                }
                showToast(if (combined.isEmpty()) "ECU Clean · 0 Fault Codes ✓" else "Found ${combined.size} Fault Codes")
            }
        }
    }

    fun clearAllDiagDtcs() = clearDtcFaultCodes()

    fun setCoolantAlertC(tempC: Int) {
        val v = tempC.coerceIn(90, 112)
        prefs.coolantAlertC = v
        _state.update { it.copy(diag = it.diag.copy(coolantAlertC = v)) }
    }

    fun setCustomDisplacementL(liters: Float) {
        val v = liters.coerceIn(0.8f, 6.0f)
        prefs.customDisplacementL = v
        obdEngine.setCalibration(v, _state.value.diag.volumetricEfficiencyPct, _state.value.diag.speedCorrectionPct)
        _state.update { it.copy(diag = it.diag.copy(customDisplacementL = v)) }
    }

    fun setVolumetricEfficiencyPct(pct: Int) {
        val v = pct.coerceIn(60, 100)
        prefs.volumetricEfficiencyPct = v
        obdEngine.setCalibration(_state.value.diag.customDisplacementL, v, _state.value.diag.speedCorrectionPct)
        _state.update { it.copy(diag = it.diag.copy(volumetricEfficiencyPct = v)) }
    }

    fun setSpeedCorrectionPct(pct: Int) {
        val v = pct.coerceIn(-15, 15)
        prefs.speedCorrectionPct = v
        obdEngine.setCalibration(_state.value.diag.customDisplacementL, _state.value.diag.volumetricEfficiencyPct, v)
        _state.update { it.copy(diag = it.diag.copy(speedCorrectionPct = v)) }
    }

    // --- Persian Diag Pro: Safe / Two-Step Edit Mode, UDS Services & 206 Body CAN Decoder ---

    fun setDiagEditMode(unlocked: Boolean) {
        if (unlocked && _state.value.obd.speedKmh > 3) {
            showToast("خطای ایمنی: ورود به حالت ویرایش فقط در حالت توقف کامل خودرو مجاز است!")
            return
        }
        _state.update { it.copy(diag = it.diag.copy(editModeUnlocked = unlocked)) }
        showToast(if (unlocked) "حالت ویرایش و تنظیمات باز شد (احتیاط!)" else "بازگشت به حالت نمایش ایمن (فقط خواندنی)")
    }

    fun setDiagFastPoll(enabled: Boolean) {
        obdEngine.setFastPollMode(enabled)
        _state.update { it.copy(diag = it.diag.copy(fastPollEnabled = enabled)) }
        showToast(if (enabled) "حالت نمونه‌برداری فوق‌سریع OBD فعال شد (Sport Hz)" else "نمونه‌برداری استاندارد OBD فعال شد")
    }

    fun sendDiagUdsCommand(cmd: String, titleFa: String) {
        if (!_state.value.diag.editModeUnlocked) {
            showToast("ابتدا «حالت ویرایش» را با تأیید ایمنی فعال کنید")
            return
        }
        obdEngine.sendUdsDiagnosticRequest(cmd) { reply ->
            scope.launch {
                _state.update { it.copy(diag = it.diag.copy(lastUdsResponse = "$titleFa [$cmd] -> $reply")) }
                showToast("$titleFa: ${reply.take(40)}")
            }
        }
    }

    fun setBodyCanProfile(profile: BodyCanProfile) {
        prefs.bodyCanProfile = profile
        val next = _state.value.body.copy(profile = profile, sourceLabel = profile.labelFa)
        bodyDecoderEngine.setState(next)
        _state.update { it.copy(body = next) }
        showToast("پروفایل شبکه بدنه: ${profile.labelFa}")
    }

    fun dismissDoorPopup() {
        val next = _state.value.body.copy(doorPopupVisible = false)
        bodyDecoderEngine.setState(next)
        _state.update { it.copy(body = next) }
    }

    fun simulateBodyCanFrame(rawFrame: String) {
        bodyDecoderEngine.feedRawCanLine(rawFrame)
        showToast("فریم CAN بدنه دیکود شد: $rawFrame")
    }

    fun toggleDemoDoor(doorKey: String) {
        val b = _state.value.body
        val next = when (doorKey) {
            "FL" -> b.copy(frontLeftDoorOpen = !b.frontLeftDoorOpen)
            "FR" -> b.copy(frontRightDoorOpen = !b.frontRightDoorOpen)
            "RL" -> b.copy(rearLeftDoorOpen = !b.rearLeftDoorOpen)
            "RR" -> b.copy(rearRightDoorOpen = !b.rearRightDoorOpen)
            "TRUNK" -> b.copy(trunkOpen = !b.trunkOpen)
            "HOOD" -> b.copy(hoodOpen = !b.hoodOpen)
            else -> b
        }.let { it.copy(doorPopupVisible = it.anyDoorOpen, sourceLabel = "تست گرافیکی بدنه ۲۰۶ ✓") }
        bodyDecoderEngine.setState(next)
        _state.update { it.copy(body = next) }
    }

    fun startCanFrameLearning() {
        bodyDecoderEngine.captureLearningBaseline()
        _state.update {
            it.copy(
                body = it.body.copy(
                    learningActive = true,
                    learningHint = "وضعیت پایه شبکه ثبت شد — حالا درب موردنظر را باز کنید یا دکمه فرمان را بزنید و ذخیره کنید."
                )
            )
        }
        sendObdTerminalCmd("ATH1")
        sendObdTerminalCmd("ATMA")
    }

    fun finishCanFrameLearning(signalKey: String, labelFa: String) {
        val rule = bodyDecoderEngine.completeLearningSignal(signalKey, labelFa)
        if (rule != null) {
            showToast("سیگنال $labelFa روی آیدی 0x${rule.canIdHex} بایت ${rule.byteIndex} یاد گرفته شد ✓")
        } else {
            _state.update { it.copy(body = it.body.copy(learningActive = false)) }
            showToast("تغییری در فریم‌های CAN ثبت نشد — مطمئن شوید اتصال CAN بدنه برقرار است.")
        }
    }

    // --- Clean 4-Mode Real CarPlay & Cast Hub (ArsinCarPlay / Native Chip / Carlinkit USB / Miracast) ---

    fun refreshCarPlayHub() = carPlayEngine.inspectEnvironment()
    fun setCarPlayMode(mode: CarPlayMode) = carPlayEngine.selectMode(mode)

    fun launchArsinCarPlay() {
        if (!carPlayEngine.launchArsinCarPlay()) {
            showToast("ArsinCarPlay هنوز نصب نشده — برای دانلود از GitHub روی دکمه دانلود بزنید")
        }
    }

    fun openArsinCarPlayDownload() {
        if (!carPlayEngine.openArsinCarPlayDownload()) {
            showToast("باز کردن لینک GitHub ممکن نشد — github.com/ArsinShaabani/ArsinCarPlay")
        }
    }

    fun launchNativeCarPlay() {
        if (!carPlayEngine.launchNativeChipCarPlay()) {
            showToast("اپ چیپ داخلی (ZLINK/TLink/CarLink) روی این مانیتور یافت نشد — از ArsinCarPlay یا دانگل Carlinkit استفاده کنید!")
        }
    }

    fun startCarlinkitUsb(surface: android.view.Surface?, width: Int, height: Int) =
        carPlayEngine.startCarlinkitUsbStream(surface, width, height)

    fun stopCarlinkitUsb() = carPlayEngine.stopCarlinkitUsbStream()
    fun sendCarlinkitTouch(action: Int, xNorm: Float, yNorm: Float) = carPlayEngine.sendCarlinkitTouch(action, xNorm, yNorm)
    fun triggerCarPlaySiri() {
        carPlayEngine.sendCarlinkitCommand(CarlinkitProtocolCodec.CMD_SIRI)
        startVoiceAssistant()
    }

    fun scanMiracastPeers() = carPlayEngine.scanMiracastPeers()
    fun launchExternalProjectionApp(pkg: String, label: String) {
        if (!carPlayEngine.launchExternalApp(pkg, label)) {
            showToast("برنامه $label روی دستگاه پیدا نشد")
        }
    }
    fun openNativeWirelessDisplaySettings() {
        if (!carPlayEngine.openNativeWirelessDisplaySettings()) {
            showToast("این دستگاه منوی Cast سیستمی ندارد")
        }
    }
    fun openWirelessDisplayCast() = openNativeWirelessDisplaySettings()

    // --- OTA GitHub Releases Auto-Updater ---

    fun checkAppUpdates(manual: Boolean = true) {
        appUpdater.checkForUpdates(manual = manual) { upd ->
            if (manual) {
                scope.launch {
                    showToast(upd.errorMessage.ifBlank { upd.statusText })
                }
            }
        }
    }

    fun downloadAndInstallAppUpdate(activity: Activity?) {
        appUpdater.downloadAndInstallUpdate(activity, kioskManager)
    }

    fun installAlreadyDownloadedUpdate() {
        val path = _state.value.appUpdate.downloadedApkPath
        if (path.isNotBlank()) {
            appUpdater.launchPackageInstallerUi(java.io.File(path))
        }
    }

    fun dismissUpdateBanner() = appUpdater.dismissBanner()
    fun backupAndMigrateLegacyApk() = appUpdater.backupAndRequestCleanMigration()

    fun setAutoCheckUpdates(enabled: Boolean) {
        prefs.autoCheckUpdates = enabled
        showToast(if (enabled) "بررسی خودکار آپدیت روشن شد ✓" else "بررسی خودکار آپدیت خاموش شد")
    }

    // --- Sport & Tune Telemetry Pro (Virtual Dyno, 2D Tuning Lab, 4 Drive Modes, CSV Logger) ---

    fun setSportDriveMode(mode: SportDriveMode) {
        prefs.sportDriveMode = mode
        val fastPoll = mode == SportDriveMode.SPORT || mode == SportDriveMode.SPORT_PLUS_TUNED
        obdEngine.setFastPollMode(fastPoll)
        val nextRedline = if (mode == SportDriveMode.SPORT_PLUS_TUNED) maxOf(_state.value.sport.redlineRpm, 7000) else _state.value.sport.redlineRpm.coerceAtMost(6500)
        _state.update {
            it.copy(
                diag = it.diag.copy(fastPollEnabled = fastPoll),
                sport = it.sport.copy(
                    driveMode = mode,
                    shiftLightRpm = mode.defaultShiftRpm,
                    redlineRpm = nextRedline
                )
            )
        }
        showToast("حالت رانندگی: ${mode.labelFa} (${mode.labelEn})")
    }

    fun setVehicleMassKg(massKg: Int) {
        val v = massKg.coerceIn(700, 3500)
        prefs.vehicleMassKg = v
        _state.update { it.copy(sport = it.sport.copy(vehicleMassKg = v)) }
    }

    fun setRedlineRpm(rpm: Int) {
        val v = rpm.coerceIn(5000, 8500)
        prefs.redlineRpm = v
        _state.update { it.copy(sport = it.sport.copy(redlineRpm = v)) }
    }

    fun setShiftLightRpm(rpm: Int) {
        val v = rpm.coerceIn(2200, 8000)
        prefs.shiftLightRpm = v
        _state.update { it.copy(sport = it.sport.copy(shiftLightRpm = v)) }
    }

    fun setDrivetrainLossPct(pct: Int) {
        val v = pct.coerceIn(8, 28)
        prefs.drivetrainLossPct = v
        _state.update { it.copy(sport = it.sport.copy(drivetrainLossPct = v)) }
    }

    fun setOctaneRon(ron: Int) {
        val v = ron.coerceIn(87, 105)
        prefs.octaneRon = v
        _state.update { it.copy(sport = it.sport.copy(octaneRon = v)) }
    }

    fun resetSportDynoAndTuning() {
        _state.update {
            it.copy(
                sport = it.sport.copy(
                    peakWhp = 0f,
                    peakBhp = 0f,
                    peakTorqueNm = 0f,
                    peakAccelG = 0f,
                    peakBrakeG = 0f,
                    peakLateralG = 0f,
                    sixtyToHundredSec = null,
                    hundredToTwoHundredSec = null,
                    brake100To0Meters = null,
                    dynoCurve = emptyList(),
                    tuningMap = defaultTuningMapCells()
                )
            )
        }
        showToast("رکوردهای داینو، شتاب و جدول تیونینگ ریست شدند")
    }

    fun toggleSportCsvLogging() {
        val cur = _state.value.sport
        if (cur.csvLoggingActive) {
            val path = sportController.stopCsvLog()
            _state.update { it.copy(sport = it.sport.copy(csvLoggingActive = false, lastCsvPath = path)) }
            showToast("فایل CSV دیتالاگ ذخیره شد (${cur.csvSamplesLogged} نمونه)")
        } else {
            val path = sportController.startCsvLog(cur.driveMode)
            _state.update { it.copy(sport = it.sport.copy(csvLoggingActive = true, csvSamplesLogged = 0, lastCsvPath = path)) }
            showToast("ضبط دیتالاگ تیونینگ (CSV) آغاز شد ✓")
        }
    }

    fun sendObdTerminalCmd(cmd: String) = obdEngine.sendCustomTerminalCommand(cmd)

    fun setDspEnabled(enabled: Boolean) {
        prefs.dspEnabled = enabled
        _state.update { it.copy(dsp = it.dsp.copy(enabled = enabled)) }
        applyCurrentDsp()
    }

    fun applyDspPreset(name: String, bands: List<Int>) {
        _state.update { it.copy(dsp = it.dsp.copy(enabled = true, presetName = name, bandsDb = bands)) }
        applyCurrentDsp()
        showToast("DSP Preset: $name")
    }

    fun setDspBand(index: Int, db: Int) {
        _state.update { st ->
            val updated = st.dsp.bandsDb.toMutableList()
            if (index in updated.indices) updated[index] = db.coerceIn(-12, 12)
            st.copy(dsp = st.dsp.copy(presetName = "Custom", bandsDb = updated))
        }
        applyCurrentDsp()
    }

    fun setDspBassBoost(pct: Int) {
        val v = pct.coerceIn(0, 100)
        prefs.dspBassPct = v
        _state.update { it.copy(dsp = it.dsp.copy(bassBoostPct = v)) }
        applyCurrentDsp()
    }

    fun setDspVirtualizer(pct: Int) {
        val v = pct.coerceIn(0, 100)
        prefs.dspVirtPct = v
        _state.update { it.copy(dsp = it.dsp.copy(virtualizerPct = v)) }
        applyCurrentDsp()
    }

    private fun applyCurrentDsp() {
        val d = _state.value.dsp
        dspEngine.applyState(d.enabled, d.bandsDb, d.bassBoostPct, d.virtualizerPct)
    }

    fun toggleHudMirror() {
        _state.update { it.copy(hud = it.hud.copy(mirroredForWindshield = !it.hud.mirroredForWindshield)) }
    }

    fun cycleHudColor() {
        _state.update { it.copy(hud = it.hud.copy(colorIndex = (it.hud.colorIndex + 1) % 4)) }
    }

    fun scanDtcFaultCodes() = runFullDiagScan()

    fun clearDtcFaultCodes() {
        if (_state.value.obd.connected) {
            obdEngine.clearStoredDtcs { ok ->
                scope.launch {
                    if (ok) {
                        _state.update {
                            it.copy(
                                tpms = it.tpms.copy(dtcCodes = emptyList()),
                                diag = it.diag.copy(
                                    confirmedDtcs = emptyList(),
                                    pendingDtcs = emptyList(),
                                    freezeFrame = null,
                                    readiness = it.diag.readiness.copy(milOn = false, dtcCountFromMil = 0)
                                )
                            )
                        }
                    }
                    showToast(if (ok) "Mode 04 Sent · All Fault Codes & Fuel Trims Cleared ✓" else "Clear failed — check Ignition ON")
                }
            }
        } else {
            _state.update {
                it.copy(
                    tpms = it.tpms.copy(dtcCodes = emptyList()),
                    diag = it.diag.copy(
                        confirmedDtcs = emptyList(),
                        pendingDtcs = emptyList(),
                        permanentDtcs = emptyList(),
                        freezeFrame = null,
                        readiness = DiagReadinessState()
                    )
                )
            }
            showToast("OBD-II Fault Codes cleared")
        }
    }

    fun resetMaintenanceItem(id: String) {
        val updated = _state.value.tpms.maintenance.map { item ->
            if (item.id == id) {
                prefs.setMaintenanceRemainingKm(id, item.intervalKm)
                item.copy(remainingKm = item.intervalKm)
            } else item
        }
        persistMaintenanceList(updated)
        _state.update { it.copy(tpms = it.tpms.copy(maintenance = updated)) }
        showToast("دوره سرویس با موفقیت صفر و بازنشانی شد ✓")
    }

    fun addCustomMaintenanceItem(titleFa: String, intervalKm: Int, dueDateLabel: String = "") {
        val cleanTitle = titleFa.trim()
        if (cleanTitle.isBlank()) return
        val newItem = MaintenanceItem(
            id = "custom_${System.currentTimeMillis()}",
            titleEn = cleanTitle,
            titleFa = cleanTitle,
            intervalKm = intervalKm.coerceAtLeast(0),
            remainingKm = intervalKm.coerceAtLeast(0),
            dueDateLabel = dueDateLabel.trim(),
            isCustom = true
        )
        val updated = listOf(newItem) + _state.value.tpms.maintenance
        persistMaintenanceList(updated)
        _state.update { it.copy(tpms = it.tpms.copy(maintenance = updated)) }
        showToast("یادآور «$cleanTitle» اضافه شد ✓")
    }

    fun deleteMaintenanceItem(id: String) {
        val updated = _state.value.tpms.maintenance.filterNot { it.id == id }
        persistMaintenanceList(updated)
        _state.update { it.copy(tpms = it.tpms.copy(maintenance = updated)) }
        showToast("یادآور حذف شد")
    }

    private fun loadMaintenanceListFromPrefs(): List<MaintenanceItem> {
        val raw = prefs.customMaintenanceJson
        if (raw.isNotBlank()) {
            val parsed = runCatching {
                val arr = JSONArray(raw)
                (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    MaintenanceItem(
                        id = o.getString("id"),
                        titleEn = o.optString("en", o.getString("fa")),
                        titleFa = o.getString("fa"),
                        intervalKm = o.optInt("intKm", 0),
                        remainingKm = o.optInt("remKm", 0),
                        dueDateLabel = o.optString("due", ""),
                        isCustom = o.optBoolean("custom", false)
                    )
                }
            }.getOrNull()
            if (!parsed.isNullOrEmpty()) return parsed
        }
        return _state.value.tpms.maintenance.map { item ->
            item.copy(remainingKm = prefs.getMaintenanceRemainingKm(item.id, item.remainingKm))
        }
    }

    private fun persistMaintenanceList(list: List<MaintenanceItem>) {
        val arr = JSONArray()
        list.forEach { m ->
            arr.put(
                JSONObject()
                    .put("id", m.id)
                    .put("en", m.titleEn)
                    .put("fa", m.titleFa)
                    .put("intKm", m.intervalKm)
                    .put("remKm", m.remainingKm)
                    .put("due", m.dueDateLabel)
                    .put("custom", m.isCustom)
            )
        }
        prefs.customMaintenanceJson = arr.toString()
    }

    fun resetTripA() {
        prefs.tripAKm = 0f
        _state.update { it.copy(trip = it.trip.copy(tripAKm = 0f, drivingMinutes = 0, maxSpeedKmh = 0f)) }
        showToast("Trip A reset to 0.0 km")
    }

    fun resetTripB() {
        prefs.tripBKm = 0f
        _state.update { it.copy(trip = it.trip.copy(tripBKm = 0f)) }
        showToast("Trip B reset to 0.0 km")
    }

    fun setPersian(fa: Boolean) {
        prefs.persian = fa
        _state.update { it.copy(persian = fa) }
        refreshKnobs(pushToDials = true)
    }

    fun setMetricUnits(metric: Boolean) {
        prefs.metricUnits = metric
        _state.update { it.copy(metricUnits = metric) }
    }

    fun setScreenDimPercent(pct: Int) = _state.update { it.copy(screenDimPercent = pct.coerceIn(10, 100)) }

    fun setParkSafetyLock(enabled: Boolean) {
        prefs.parkSafetyLock = enabled
        _state.update { it.copy(parkSafetyLockEnabled = enabled) }
    }

    fun setGearDemo(gear: String) {
        _state.update { st ->
            val nextApp = if (gear == "R") DashAppId.CAMS else st.activeApp
            st.copy(
                obd = st.obd.copy(gear = gear),
                activeApp = nextApp,
                activeCameraSlot = if (gear == "R") 0 else st.activeCameraSlot,
                launcherOpen = if (gear == "R") false else st.launcherOpen
            )
        }
        refreshKnobs(pushToDials = true)
    }

    fun showToast(msg: String) {
        _state.update { it.copy(toastMessage = msg) }
        toastJob?.cancel()
        toastJob = scope.launch {
            delay(2800)
            _state.update { it.copy(toastMessage = "") }
        }
    }

    // --- Dual Rotary Encoder Arbitration (Physical USB Dials + On-Screen Haptic Dials + SWC) ---

    private fun handleRawDialEvent(side: Int, kind: Int, arg: Int) {
        when (kind) {
            GodwitDialProtocol.EV_TURN -> actKnob(side, "turn", arg)
            GodwitDialProtocol.EV_DOWN -> dialDownAt[side.coerceIn(0, 1)] = System.currentTimeMillis()
            GodwitDialProtocol.EV_UP -> {
                val heldMs = System.currentTimeMillis() - dialDownAt[side.coerceIn(0, 1)]
                if (heldMs >= 520L) actKnob(side, "hold", 0) else actKnob(side, "press", 0)
            }
        }
    }

    fun actKnob(side: Int, action: String, delta: Int = 0) {
        val st = _state.value
        if (st.screenBlackout) {
            _state.update { it.copy(screenBlackout = false) }
            return
        }
        if (side == 0) handleLeftKnob(action, delta) else handleRightKnob(action, delta)
        if (action == "turn" && (st.leftDialConnected || st.rightDialConnected)) {
            val haptic = (40 + abs(delta) * 35).coerceIn(40, 220)
            dialUsbManager.sendHaptic(side, haptic)
        }
        refreshKnobs(pushToDials = true)
    }

    private fun handleLeftKnob(action: String, delta: Int) {
        val st = _state.value
        if (!st.launcherOpen && st.activeApp == DashAppId.CLIMATE) {
            when (action) {
                "turn" -> adjustClimateLeft(delta)
                "press" -> climateKnobMode = (climateKnobMode + 1) % 4
                "hold" -> toggleAc()
            }
            return
        }
        if (!st.launcherOpen && st.activeApp == DashAppId.AMBIENT) {
            when (action) {
                "turn" -> setAmbientHue((st.ambientHue + delta * 12f + 360f) % 360f)
                "press" -> toggleAmbient()
                "hold" -> setAmbientSaturation(if (st.ambientSat > 0.5f) 0.1f else 0.9f)
            }
            return
        }
        when (action) {
            "turn" -> adjustVolume(delta * 5)
            "press" -> toggleMute()
            "hold" -> startVoiceAssistant()
        }
    }

    private fun handleRightKnob(action: String, delta: Int) {
        val st = _state.value
        if (st.launcherOpen) {
            val apps = DashAppId.entries
            when (action) {
                "turn" -> {
                    val next = ((st.launcherSelectedIndex + delta) % apps.size + apps.size) % apps.size
                    _state.update { it.copy(launcherSelectedIndex = next) }
                }
                "press" -> openApp(apps[st.launcherSelectedIndex.coerceIn(0, apps.lastIndex)])
                "hold" -> toggleLauncher()
            }
            return
        }

        when (st.activeApp) {
            DashAppId.HOME -> when (action) {
                "turn" -> setScreenDimPercent(st.screenDimPercent + delta * 5)
                "press" -> cycleSpeedometerStyle()
                "hold" -> cycleAccentPreset()
            }
            DashAppId.NAV -> when (action) {
                "turn" -> setMapZoom((st.mapZoom + delta * 0.6).coerceIn(3.0, 19.0))
                "press" -> toggleMapHeadingUp()
                "hold" -> toggleMap3d()
            }
            DashAppId.MEDIA -> when (action) {
                "turn" -> if (delta > 0) nextTrack() else prevTrack()
                "press" -> togglePlayPause()
                "hold" -> toggleShuffle()
            }
            DashAppId.RADIO -> when (action) {
                "turn" -> tuneRadioBy(delta * 0.1f)
                "press" -> nextRadioPreset()
                "hold" -> launchNativeRadio()
            }
            DashAppId.CLIMATE -> when (action) {
                "turn" -> adjustClimateRight(delta)
                "press" -> cycleFanSpeed()
                "hold" -> toggleClimateSync()
            }
            DashAppId.LIGHTS -> when (action) {
                "turn" -> {
                    selectedLightChannel = ((selectedLightChannel + delta) % st.auxLights.size + st.auxLights.size) % st.auxLights.size
                }
                "press" -> toggleLightChannel(selectedLightChannel)
                "hold" -> setAllLights(false)
            }
            DashAppId.AMBIENT -> when (action) {
                "turn" -> setAmbientBrightness(st.ambientBrightness + delta * 10)
                "press" -> toggleAmbient()
                "hold" -> setAmbientHue(132f)
            }
            DashAppId.LEVEL -> when (action) {
                "press", "hold" -> calibrateLevelZero()
            }
            DashAppId.TRACK -> when (action) {
                "press" -> armDragTimer()
                "hold" -> resetDragTimer()
            }
            DashAppId.TPMS -> when (action) {
                "press" -> toggleTpmsUnit()
                "hold" -> scanDtcFaultCodes()
            }
            DashAppId.CAMS -> when (action) {
                "turn" -> selectCameraSlot(((st.activeCameraSlot + delta) % 4 + 4) % 4)
                "press" -> toggleParkingLines()
                "hold" -> launchNativeCamera()
            }
            else -> when (action) {
                "turn" -> setScreenDimPercent(st.screenDimPercent + delta * 10)
                "press" -> setDarkTheme(!st.darkTheme)
                "hold" -> toggleLauncher()
            }
        }
    }

    fun adjustVolume(deltaPct: Int) {
        val next = (_state.value.volumeLevel + deltaPct).coerceIn(0, 100)
        audioEngine.setSystemVolumePercent(next)
        if (_state.value.muted && next > 0) audioEngine.setMuted(false)
        _state.update { it.copy(volumeLevel = next, muted = false, volumeHudVisible = true) }
        volumeHudJob?.cancel()
        volumeHudJob = scope.launch {
            delay(1800)
            _state.update { it.copy(volumeHudVisible = false) }
        }
    }

    fun toggleMute() {
        val nextMuted = !_state.value.muted
        audioEngine.setMuted(nextMuted)
        _state.update { it.copy(muted = nextMuted, volumeHudVisible = true) }
        volumeHudJob?.cancel()
        volumeHudJob = scope.launch {
            delay(1800)
            _state.update { it.copy(volumeHudVisible = false) }
        }
    }

    // --- Media, Bluetooth AVRCP & Radio ---

    fun playTrack(index: Int) = audioEngine.playTrack(index)
    fun togglePlayPause() {
        val st = _state.value
        if (!st.isMusicPlaying && st.tracks.isEmpty() && st.externalMedia.active && avrcpBridge.dispatchTransport("toggle")) {
            return
        }
        audioEngine.togglePlayPause()
    }
    fun nextTrack() {
        val st = _state.value
        if (!st.isMusicPlaying && st.tracks.isEmpty() && st.externalMedia.active && avrcpBridge.dispatchTransport("next")) {
            return
        }
        audioEngine.nextTrack(st.shuffleEnabled)
    }
    fun prevTrack() {
        val st = _state.value
        if (!st.isMusicPlaying && st.tracks.isEmpty() && st.externalMedia.active && avrcpBridge.dispatchTransport("prev")) {
            return
        }
        audioEngine.prevTrack()
    }
    fun seekMediaTo(ms: Long) {
        audioEngine.seekTo(ms)
        _state.update { it.copy(mediaPositionMs = ms) }
    }
    fun toggleShuffle() {
        val next = !_state.value.shuffleEnabled
        _state.update { it.copy(shuffleEnabled = next) }
        showToast(if (next) "Shuffle ON" else "Shuffle OFF")
    }

    fun openVideo(uri: String) = _state.update { it.copy(activeVideoUri = uri, videoFullscreen = false) }
    fun closeVideoPlayer() = _state.update { it.copy(activeVideoUri = null, videoFullscreen = false) }
    fun toggleVideoFullscreen() = _state.update { it.copy(videoFullscreen = !it.videoFullscreen) }

    fun playRadioStation(st: FmStation) {
        _state.update { it.copy(radioFreqMhz = st.freqMhz, activeAudioSource = "Radio", radioActiveUrl = st.streamUrl, radioStreamError = "") }
        if (st.streamUrl.startsWith("http")) {
            audioEngine.playRadioStream(st.streamUrl)
            showToast("در حال اتصال به رادیو زنده: ${st.callSign}")
        }
        refreshKnobs(pushToDials = true)
    }

    fun playCustomRadioUrl(url: String) {
        _state.update { it.copy(activeAudioSource = "Radio", radioActiveUrl = url, radioStreamError = "") }
        audioEngine.playRadioStream(url)
        showToast("شروع پخش استریم رادیو آنلاین ✓")
    }

    fun stopRadioPlayback() {
        audioEngine.stopRadioStream()
        _state.update { it.copy(radioPlaying = false, radioBuffering = false) }
    }

    fun tuneRadio(freqMhz: Float) {
        val clamped = ((freqMhz * 10f).roundToInt() / 10f).coerceIn(87.5f, 108.0f)
        val match = _state.value.radioStations.minByOrNull { abs(it.freqMhz - clamped) }?.takeIf { abs(it.freqMhz - clamped) < 0.25f }
        _state.update { it.copy(radioFreqMhz = clamped, activeAudioSource = "Radio") }
        if (match != null && match.streamUrl.startsWith("http")) {
            audioEngine.playRadioStream(match.streamUrl)
        }
        refreshKnobs(pushToDials = true)
    }

    fun tuneRadioBy(deltaMhz: Float) = tuneRadio(_state.value.radioFreqMhz + deltaMhz)

    fun nextRadioPreset() {
        val list = _state.value.radioStations
        if (list.isEmpty()) return
        val cur = _state.value.radioFreqMhz
        val next = list.firstOrNull { it.freqMhz > cur + 0.05f } ?: list.first()
        playRadioStation(next)
    }

    fun launchNativeRadio() { if (!mcuBridge.launchNativeRadio()) showToast("No native MCU Radio app found — live internet FM active") }
    fun launchNativePhone() { if (!mcuBridge.launchNativeBluetoothPhone()) showToast("No native MCU Bluetooth Phone app found") }
    fun launchNativeDsp() { if (!mcuBridge.launchNativeDspEqualizer()) showToast("No native DSP/Equalizer app found") }
    fun launchNativeCamera() { if (!mcuBridge.launchNativeCameraOr360()) showToast("No native MCU 360/Camera app found — CameraX active") }

    fun setCartoApiKey(key: String) {
        val clean = key.trim()
        prefs.cartoApiKey = clean
        _state.update { it.copy(cartoApiKeyOverride = clean) }
        showToast(if (clean.isNotBlank()) "کلید API نقشه CARTO ذخیره و فعال شد ✓" else "کلید پیش‌فرض CARTO فعال شد ✓")
    }

    fun setNavMapStyle(style: NavMapStyle) {
        prefs.navMapStyle = style
        _state.update { it.copy(navMapStyle = style) }
        showToast("نقشه تغییر کرد: ${style.labelFa} ✓")
    }

    fun toggle3dBuildings() {
        val next = !_state.value.nav3dBuildingsEnabled
        prefs.nav3dBuildings = next
        _state.update { it.copy(nav3dBuildingsEnabled = next) }
        showToast(if (next) "نمای ساختمان‌های سه‌بعدی فعال شد ✓" else "ساختمان‌های سه‌بعدی مخفی شدند")
    }

    fun toggleMap3dTilt() {
        val next = !_state.value.map3dTilt
        _state.update { it.copy(map3dTilt = next) }
        showToast(if (next) "نمای دوربین سه‌بعدی (58°) فعال شد ✓" else "نمای دوربین دوبعدی (بالا به پایین)")
    }

    fun selectRouteAlternative(index: Int) {
        val cur = _state.value.activeRoute ?: return
        if (cur.alternatives.isEmpty() || index == cur.selectedAlternativeIndex) return
        stopRouteSimulation()
        lastAnnouncedStepIdx = -1
        val switched = NavigationRemoteApi.buildSummaryForAlternative(cur.destinationName, cur.alternatives, index)
        _state.update { it.copy(activeRoute = switched) }
        val alt = cur.alternatives.getOrNull(index)
        if (alt != null) {
            showToast("${alt.summaryLabel} (${alt.etaMinutes} دقیقه · ${"%.1f".format(alt.distanceKm)} km)")
        }
    }
    fun launchAndroidApp(pkg: String) { if (!mcuBridge.launchApp(pkg)) showToast("Unable to launch $pkg") }

    // --- Real OSRM Turn-by-Turn Navigation, Search, POI Categories, Map-Matching & Preview Drive ---

    fun setMapZoom(z: Double) = _state.update { it.copy(mapZoom = z.coerceIn(2.0, 19.5)) }
    fun toggleMapHeadingUp() = _state.update { it.copy(mapHeadingUp = !it.mapHeadingUp) }
    fun toggleMap3d() = _state.update { it.copy(map3dTilt = !it.map3dTilt) }
    fun toggleNavVoiceMuted() = _state.update { it.copy(navVoiceMuted = !it.navVoiceMuted) }

    fun setOfflineTilesPath(path: String) {
        prefs.offlineTilesPath = path.trim()
        _state.update { it.copy(offlineTilesPath = path.trim()) }
        showToast("Offline map path saved")
    }

    fun searchPlaces(query: String) {
        val q = query.trim()
        if (q.length < 2) {
            _state.update { it.copy(searchResults = emptyList(), navSearching = false) }
            return
        }
        val curLat = _state.value.gps.lat
        val curLon = _state.value.gps.lon
        _state.update { it.copy(navSearching = true) }
        scope.launch(Dispatchers.IO) {
            val results = NavigationRemoteApi.searchPlaces(q, curLat, curLon)
            _state.update { it.copy(searchResults = results, navSearching = false) }
            if (results.isEmpty()) {
                scope.launch(Dispatchers.Main) { showToast("مکانی با این نام پیدا نشد — اتصال اینترنت را بررسی کنید") }
            }
        }
    }

    fun searchNearbyCategory(categoryQuery: String) {
        val curLat = _state.value.gps.lat
        val curLon = _state.value.gps.lon
        _state.update { it.copy(navSearching = true) }
        scope.launch(Dispatchers.IO) {
            val results = NavigationRemoteApi.searchNearbyCategory(categoryQuery, curLat, curLon)
            _state.update { it.copy(searchResults = results, navSearching = false) }
        }
    }

    fun saveCurrentLocationAs(name: String, category: String) {
        val g = _state.value.gps
        val next = _state.value.savedPlaces.filterNot { it.category == category } +
            SavedPlace(id = category, name = name, category = category, lat = g.lat, lon = g.lon)
        _state.update { it.copy(savedPlaces = next) }
        persistSavedPlaces(next)
        showToast("$name در موقعیت فعلی GPS ذخیره شد ✓")
    }

    private fun loadSavedPlacesFromPrefs(): List<SavedPlace> = runCatching {
        val raw = prefs.savedPlacesJson
        if (raw.isBlank()) return emptyList()
        val arr = JSONArray(raw)
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            SavedPlace(o.getString("id"), o.getString("name"), o.getString("cat"), o.getDouble("lat"), o.getDouble("lon"))
        }
    }.getOrDefault(emptyList())

    private fun persistSavedPlaces(list: List<SavedPlace>) {
        val arr = JSONArray()
        list.forEach { p ->
            arr.put(JSONObject().put("id", p.id).put("name", p.name).put("cat", p.category).put("lat", p.lat).put("lon", p.lon))
        }
        prefs.savedPlacesJson = arr.toString()
    }

    fun startRouteTo(place: NavPlaceResult) = startRouteToCoordinate(place.lat, place.lon, place.name)

    fun startRouteToCoordinate(destLat: Double, destLon: Double, destName: String) {
        stopRouteSimulation()
        lastAnnouncedStepIdx = -1
        val g = _state.value.gps
        _state.update { it.copy(navRouting = true, searchResults = emptyList()) }
        showToast("در حال محاسبه مسیر خیابانی به $destName...")

        scope.launch(Dispatchers.IO) {
            val prov = _state.value.navRouterProvider
            val neshanKey = _state.value.neshanApiKey
            val result = NavigationRemoteApi.fetchRoadRoute(
                startLat = g.lat,
                startLon = g.lon,
                destLat = destLat,
                destLon = destLon,
                destName = destName,
                preferredProvider = prov,
                neshanApiKey = neshanKey
            )
            if (result != null) {
                val (realRoute, usedProvider) = result
                _state.update { it.copy(activeRoute = realRoute, navRouting = false, lastRouteProviderUsed = usedProvider) }
                scope.launch(Dispatchers.Main) {
                    showToast("مسیر آماده شد ($usedProvider · ${"%.1f".format(realRoute.distanceKm)} km) ✓")
                }
                if (!_state.value.navVoiceMuted) {
                    val spoken = if (_state.value.persian) {
                        "مسیر به $destName آماده شد. فاصله ${"%.1f".format(realRoute.distanceKm)} کیلومتر. ${realRoute.nextManeuverFa}"
                    } else {
                        "Route to $destName ready. ${"%.1f".format(realRoute.distanceKm)} kilometers. ${realRoute.nextManeuver}"
                    }
                    voiceEngine.speak(spoken, _state.value.persian)
                }
            } else {
                _state.update { it.copy(navRouting = false) }
                scope.launch(Dispatchers.Main) {
                    showToast("هر ۵ سرور مسیریابی (Valhalla / BRouter / OSRM) پاسخ ندادند — اینترنت یا کلید API نشان را بررسی کنید")
                }
            }
        }
    }

    /** Smoothly drives the geo-anchored car chevron ALONG THE REAL OSRM STREET GEOMETRY so user can preview/test turn-by-turn navigation anywhere! */
    fun toggleRouteSimulation() {
        val r = _state.value.activeRoute ?: return
        if (r.simulationActive) {
            stopRouteSimulation()
            return
        }
        if (r.coordinates.size < 2) return
        routeSimJob?.cancel()
        _state.update { it.copy(activeRoute = it.activeRoute?.copy(simulationActive = true)) }
        showToast("پیش‌نمایش حرکت واقعی داخل معابر مسیر فعال شد ✓")
        routeSimJob = scope.launch {
            var distTraveledM = 0.0
            val speedMps = 15.0 // 54 km/h realistic urban cruise
            while (isActive) {
                val cur = _state.value.activeRoute ?: break
                if (!cur.simulationActive) break
                val totalM = (cur.distanceKm * 1000.0).coerceAtLeast(100.0)
                distTraveledM += speedMps * 0.25
                if (distTraveledM >= totalM) {
                    _state.update { it.copy(activeRoute = it.activeRoute?.copy(simulationActive = false, remainingDistanceKm = 0f, remainingEtaMinutes = 0, nextManeuverFa = "به مقصد رسیدید ✓")) }
                    if (!_state.value.navVoiceMuted) voiceEngine.speak("به مقصد رسیدید", true)
                    break
                }
                val (sLat, sLon, brg) = NavigationMath.samplePointAlongRoute(cur.coordinates, distTraveledM)
                val (stepIdx, distToTurn) = NavigationMath.resolveActiveStep(sLat, sLon, cur)
                val stp = cur.steps.getOrNull(stepIdx)
                val thenStp = cur.steps.getOrNull(stepIdx + 1)
                val remKm = ((totalM - distTraveledM) / 1000.0).toFloat().coerceAtLeast(0f)
                val remEta = ((remKm / 54f) * 60f).roundToInt().coerceAtLeast(1)
                if (stepIdx != lastAnnouncedStepIdx && stp != null && !_state.value.navVoiceMuted) {
                    lastAnnouncedStepIdx = stepIdx
                    voiceEngine.speak(if (_state.value.persian) stp.instructionFa else stp.instructionEn, _state.value.persian)
                }
                _state.update { st ->
                    st.copy(
                        activeRoute = st.activeRoute?.copy(
                            snappedLat = sLat,
                            snappedLon = sLon,
                            snappedBearingDeg = brg,
                            currentStepIndex = stepIdx,
                            nextDistMeters = distToTurn,
                            remainingDistanceKm = remKm,
                            remainingEtaMinutes = remEta,
                            progressFraction = (distTraveledM / totalM).toFloat().coerceIn(0f, 1f),
                            nextManeuver = stp?.instructionEn ?: cur.nextManeuver,
                            nextManeuverFa = stp?.instructionFa ?: cur.nextManeuverFa,
                            nextManeuverType = stp?.maneuverType ?: cur.nextManeuverType,
                            nextManeuverModifier = stp?.maneuverModifier ?: cur.nextManeuverModifier,
                            thenManeuverFa = thenStp?.instructionFa.orEmpty(),
                            thenManeuverType = thenStp?.maneuverType.orEmpty(),
                            thenManeuverModifier = thenStp?.maneuverModifier.orEmpty(),
                            nextStreet = stp?.streetName ?: cur.nextStreet
                        )
                    )
                }
                delay(250)
            }
        }
    }

    private fun stopRouteSimulation() {
        routeSimJob?.cancel()
        routeSimJob = null
        _state.update { it.copy(activeRoute = it.activeRoute?.copy(simulationActive = false)) }
    }

    fun cancelRoute() {
        stopRouteSimulation()
        lastAnnouncedStepIdx = -1
        _state.update { it.copy(activeRoute = null) }
        showToast("مسیریابی پایان یافت")
    }

    fun toggleTrailRecording() {
        if (_state.value.recordingTrail) {
            val saved = locationEngine.stopTrailRecording()
            _state.update { st ->
                st.copy(
                    recordingTrail = false,
                    recordedTrailKm = 0f,
                    gpxTrails = if (saved != null) listOf(saved) + st.gpxTrails else st.gpxTrails
                )
            }
            showToast("GPX Trail saved")
        } else {
            locationEngine.startTrailRecording()
            _state.update { it.copy(recordingTrail = true, recordedTrailKm = 0f) }
            showToast("Recording GPX Trail...")
        }
    }

    fun toggleTrailVisible(id: String) {
        _state.update { st ->
            st.copy(gpxTrails = st.gpxTrails.map { if (it.id == id) it.copy(visible = !it.visible) else it })
        }
    }

    // --- Climate, Lights, Ambient, Level, Track, Phone, Cams ---

    fun adjustClimateLeft(delta: Int) {
        _state.update { st ->
            val next = (st.climate.leftTempC + delta).coerceIn(16, 30)
            st.copy(climate = st.climate.copy(leftTempC = next, rightTempC = if (st.climate.syncZones) next else st.climate.rightTempC))
        }
    }

    fun adjustClimateRight(delta: Int) {
        _state.update { st ->
            val next = (st.climate.rightTempC + delta).coerceIn(16, 30)
            st.copy(climate = st.climate.copy(rightTempC = next, syncZones = false))
        }
    }

    fun cycleFanSpeed() = _state.update { st -> st.copy(climate = st.climate.copy(fanLevel = (st.climate.fanLevel + 1) % 8)) }
    fun setFanSpeed(level: Int) = _state.update { st -> st.copy(climate = st.climate.copy(fanLevel = level.coerceIn(0, 7))) }
    fun setAirMode(idx: Int) = _state.update { st -> st.copy(climate = st.climate.copy(airModeIndex = idx.coerceIn(0, 3))) }
    fun toggleAc() = _state.update { it.copy(climate = it.climate.copy(acOn = !it.climate.acOn)) }
    fun toggleRecirc() = _state.update { it.copy(climate = it.climate.copy(recircOn = !it.climate.recircOn)) }
    fun toggleFrontDefrost() = _state.update { it.copy(climate = it.climate.copy(frontDefrost = !it.climate.frontDefrost)) }
    fun toggleRearDefrost() = _state.update { it.copy(climate = it.climate.copy(rearDefrost = !it.climate.rearDefrost)) }
    fun toggleClimateSync() = _state.update {
        val sync = !it.climate.syncZones
        it.copy(climate = it.climate.copy(syncZones = sync, rightTempC = if (sync) it.climate.leftTempC else it.climate.rightTempC))
    }
    fun cycleLeftSeatHeat() = _state.update { it.copy(climate = it.climate.copy(leftSeatHeat = (it.climate.leftSeatHeat + 1) % 4)) }
    fun cycleRightSeatHeat() = _state.update { it.copy(climate = it.climate.copy(rightSeatHeat = (it.climate.rightSeatHeat + 1) % 4)) }

    fun toggleLightChannel(id: Int) {
        _state.update { st ->
            st.copy(
                auxLights = st.auxLights.map { ch ->
                    if (ch.id == id) {
                        val on = !ch.on
                        ch.copy(on = on, amps = if (on) (1.2f + ch.brightness * 0.03f) else 0f)
                    } else ch
                }
            )
        }
    }

    fun setLightBrightness(id: Int, pct: Int) {
        val p = pct.coerceIn(5, 100)
        _state.update { st ->
            st.copy(auxLights = st.auxLights.map { ch -> if (ch.id == id) ch.copy(brightness = p, on = true, amps = 1.2f + p * 0.03f) else ch })
        }
    }

    fun setAllLights(on: Boolean) {
        _state.update { st -> st.copy(auxLights = st.auxLights.map { ch -> ch.copy(on = on, amps = if (on) 2.5f else 0f) }) }
    }

    fun setAmbientHue(h: Float) = _state.update { it.copy(ambientHue = ((h % 360f) + 360f) % 360f, ambientOn = true) }
    fun setAmbientSaturation(s: Float) = _state.update { it.copy(ambientSat = s.coerceIn(0f, 1f), ambientOn = true) }
    fun setAmbientBrightness(b: Int) = _state.update { it.copy(ambientBrightness = b.coerceIn(5, 100), ambientOn = true) }
    fun toggleAmbient() = _state.update { it.copy(ambientOn = !it.ambientOn) }
    fun toggleWaterPump() = _state.update { it.copy(obd = it.obd.copy(waterPumpOn = !it.obd.waterPumpOn)) }

    fun calibrateLevelZero() {
        val (pOff, rOff) = levelEngine.calibrateZero()
        prefs.pitchZeroOffset = pOff
        prefs.rollZeroOffset = rOff
        showToast("Pitch & Roll zeroed to current surface")
    }

    fun armDragTimer() {
        locationEngine.armDragTimer(_state.value.track.bestZeroToHundredSec)
        showToast("Drag timer ARMED — accelerate from stop!")
    }

    fun resetDragTimer() = locationEngine.resetDragTimer(_state.value.track.bestZeroToHundredSec)
    fun selectCameraSlot(slot: Int) = _state.update { it.copy(activeCameraSlot = slot.coerceIn(0, 3)) }
    fun toggleParkingLines() = _state.update { it.copy(showParkingLines = !it.showParkingLines) }

    fun startPhoneCall(name: String, number: String) {
        val clean = number.replace(Regex("[^0-9+*#]"), "")
        if (clean.isBlank()) return
        val hasDirectCall = androidx.core.content.ContextCompat.checkSelfPermission(
            appContext, android.Manifest.permission.CALL_PHONE
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        val action = if (hasDirectCall) Intent.ACTION_CALL else Intent.ACTION_DIAL
        val launched = runCatching {
            val intent = Intent(action, Uri.parse("tel:$clean")).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            appContext.startActivity(intent)
            true
        }.getOrDefault(false)
        if (!launched) {
            if (!mcuBridge.launchNativeBluetoothPhone()) {
                showToast("شماره‌گیر تلفنی روی این دستگاه نصب نیست ($clean)")
            }
        }
    }

    fun endPhoneCall() {
        callTimerJob?.cancel()
        _state.update { it.copy(inCallName = null, inCallSeconds = 0) }
    }

    // --- Zero-Beep "Hey Arsin" Voice Assistant + Offline Acoustic Voice-Print Trainer ---

    fun setWakeWordEnabled(enabled: Boolean) = setHeyArsinWakeWordEnabled(enabled)

    fun setHeyArsinWakeWordEnabled(enabled: Boolean) {
        if (enabled && !voiceEngine.hasTrainedWakeTemplate()) {
            showToast("ابتدا روی «ضبط صدای هی آرسین (۱.۵ ثانیه)» بزنید تا بدون صدای دینگ‌دینگ فعال شود!")
            _state.update { it.copy(assistantReply = "برای فعال‌سازی بیدارباش بی‌صدا (بدون دینگ‌دینگ اندروید)، ابتدا ۱.۵ ثانیه صدای «هی آرسین» را ضبط کنید.") }
            return
        }
        prefs.wakeWordEnabled = enabled
        _state.update { it.copy(assistantWakeWordEnabled = enabled) }
        voiceEngine.setAlwaysOnWakeEnabled(enabled, _state.value.persian)
        showToast(
            if (enabled) "بیدارباش بی‌صدا «هی آرسین» فعال شد (۰ صدای دینگ‌دینگ!) ✓"
            else "بیدارباش صوتی خاموش شد"
        )
    }

    fun trainSilentWakeWord() {
        if (_state.value.assistantTrainingInProgress) return
        _state.update {
            it.copy(
                assistantTrainingInProgress = true,
                assistantTranscript = "بگویید: «هی آرسین» یا «Hey Arsin»...",
                assistantReply = "در حال ضبط الگوی صوتی شخصی شما (۱.۵ ثانیه)..."
            )
        }
        voiceEngine.recordWakeWordTemplate { csv, msg ->
            scope.launch {
                val ok = !csv.isNullOrBlank()
                if (ok) {
                    prefs.wakeTemplateCsv = csv!!
                    prefs.wakeWordEnabled = true
                }
                _state.update {
                    it.copy(
                        assistantTrainingInProgress = false,
                        assistantWakeTrained = ok || it.assistantWakeTrained,
                        assistantWakeWordEnabled = if (ok) true else it.assistantWakeWordEnabled,
                        assistantTranscript = if (ok) "الگوی صوتی «هی آرسین» ثبت شد ✓" else "",
                        assistantReply = msg
                    )
                }
                if (ok) voiceEngine.setAlwaysOnWakeEnabled(true, _state.value.persian)
                showToast(msg)
            }
        }
    }

    fun startVoiceAssistant() {
        val speechOk = voiceEngine.isSpeechRecognitionAvailable() && voiceEngine.hasMicPermission()
        _state.update {
            it.copy(
                assistantTranscript = if (speechOk) "" else "Hey Arsin آماده است",
                assistantReply = if (speechOk) "" else "در این رام سرویس گفتار اندروید (Google Speech) نصب نیست — از فرمان‌های سریع زیر بزنید یا سرویس Speech را نصب کنید.",
                assistantListening = speechOk
            )
        }
        if (speechOk) {
            voiceEngine.startActiveCommandListening(_state.value.persian)
        }
    }

    fun dismissAssistant() {
        voiceEngine.stopAllListening()
        _state.update { it.copy(assistantListening = false, assistantTranscript = "", assistantReply = "") }
    }

    fun setLlmEndpoint(url: String) {
        prefs.llmEndpointUrl = url.trim()
        _state.update { it.copy(llmEndpointUrl = url.trim()) }
    }

    fun submitVoiceText(text: String) = handleVoiceTranscript(text)

    private fun handleVoiceTranscript(transcript: String) {
        val fa = _state.value.persian || transcript.any { it in '\u0600'..'\u06FF' }
        _state.update { it.copy(assistantTranscript = transcript, assistantListening = false) }
        val intent = IntentsEngine.parse(transcript)
        if (intent != null) {
            val reply = executeVoiceIntent(intent, fa)
            _state.update { it.copy(assistantReply = reply) }
            voiceEngine.speak(reply, fa)
            scope.launch {
                delay(5000)
                _state.update { it.copy(assistantTranscript = "", assistantReply = "") }
            }
        } else {
            val url = if (AddonModuleId.EXTERNAL_LLM in _state.value.enabledAddons) _state.value.llmEndpointUrl else ""
            voiceEngine.queryOptionalLlm(url, transcript, fa) { answer ->
                scope.launch {
                    _state.update { it.copy(assistantReply = answer) }
                    voiceEngine.speak(answer, fa)
                }
            }
        }
    }

    private fun executeVoiceIntent(intent: VoiceIntent, fa: Boolean): String = when (intent) {
        is VoiceIntent.Directions -> {
            openApp(DashAppId.NAV)
            val q = intent.place
            scope.launch(Dispatchers.IO) {
                val g = _state.value.gps
                val results = NavigationRemoteApi.searchPlaces(q, g.lat, g.lon)
                _state.update { it.copy(searchResults = results, navSearching = false) }
                results.firstOrNull()?.let { top -> startRouteTo(top) }
            }
            if (fa) "در حال ترسیم مسیر خیابانی به $q" else "Calculating road route to $q"
        }
        VoiceIntent.EndRoute -> {
            cancelRoute()
            if (fa) "مسیریابی لغو شد" else "Route cancelled"
        }
        is VoiceIntent.Call -> {
            val match = _state.value.contacts.firstOrNull { it.name.contains(intent.contact, true) }
            startPhoneCall(match?.name ?: intent.contact, match?.number ?: intent.contact)
            if (fa) "در حال تماس با ${match?.name ?: intent.contact}" else "Calling ${match?.name ?: intent.contact}"
        }
        is VoiceIntent.Music -> {
            openApp(DashAppId.MEDIA)
            if (intent.shuffle) _state.update { it.copy(shuffleEnabled = true) }
            val idx = if (intent.query.isNotBlank()) {
                _state.value.tracks.indexOfFirst { it.title.contains(intent.query, true) || it.artist.contains(intent.query, true) }.takeIf { it >= 0 } ?: 0
            } else _state.value.currentTrackIndex
            playTrack(idx)
            if (fa) "پخش موزیک شروع شد" else "Playing music"
        }
        is VoiceIntent.Radio -> {
            openApp(DashAppId.RADIO)
            when {
                intent.freqMhz != null -> tuneRadio(intent.freqMhz)
                intent.preset != null -> _state.value.radioStations.getOrNull(intent.preset - 1)?.let { tuneRadio(it.freqMhz) }
            }
            if (fa) "رادیو روی موج ${"%.1f".format(_state.value.radioFreqMhz)} تنظیم شد" else "Tuning radio to ${"%.1f".format(_state.value.radioFreqMhz)} FM"
        }
        VoiceIntent.Mute -> { if (!_state.value.muted) toggleMute(); if (fa) "صدا قطع شد" else "Audio muted" }
        VoiceIntent.Unmute -> { if (_state.value.muted) toggleMute(); if (fa) "صدا وصل شد" else "Audio restored" }
        is VoiceIntent.VolumeDelta -> {
            adjustVolume(intent.deltaPct)
            if (fa) "ولوم روی ${_state.value.volumeLevel} درصد تنظیم شد" else "Volume set to ${_state.value.volumeLevel} percent"
        }
        is VoiceIntent.VolumeSet -> {
            adjustVolume(intent.levelPct - _state.value.volumeLevel)
            if (fa) "ولوم روی ${_state.value.volumeLevel} درصد" else "Volume ${_state.value.volumeLevel} percent"
        }
        is VoiceIntent.SetDarkTheme -> {
            setDarkTheme(intent.dark)
            if (fa) (if (intent.dark) "حالت شب فعال شد" else "حالت روز فعال شد")
            else (if (intent.dark) "Night theme active" else "Day theme active")
        }
        is VoiceIntent.OpenApp -> {
            val target = DashAppId.entries.firstOrNull { it.id == intent.appId }
            target?.let { openApp(it) }
            if (fa) "باز کردن ${target?.labelFa ?: intent.appId}" else "Opening ${target?.labelEn ?: intent.appId}"
        }
        is VoiceIntent.SetClimateTemp -> {
            _state.update { it.copy(climate = it.climate.copy(leftTempC = intent.tempC, rightTempC = intent.tempC)) }
            if (fa) "دمای کابین روی ${intent.tempC} درجه تنظیم شد" else "Cabin temperature set to ${intent.tempC} degrees"
        }
        is VoiceIntent.ToggleAllLights -> {
            setAllLights(intent.on)
            if (fa) (if (intent.on) "چراغ‌های کمکی روشن شدند" else "چراغ‌های کمکی خاموش شدند")
            else (if (intent.on) "Auxiliary lights on" else "Auxiliary lights off")
        }
        is VoiceIntent.SetDriveMode -> {
            val mode = SportDriveMode.fromId(intent.modeId)
            openApp(DashAppId.SPORT)
            setSportDriveMode(mode)
            if (fa) "حالت رانندگی روی ${mode.labelFa} تنظیم شد" else "Drive mode switched to ${mode.labelEn}"
        }
        VoiceIntent.ReadVehicleStatus -> {
            val st = _state.value
            val faults = st.diag.confirmedDtcs.size
            if (fa) "دمای آب ${st.obd.coolantTempC} درجه، باتری ${"%.1f".format(st.obd.batteryVolts)} ولت، دور موتور ${st.obd.rpm} و تعداد خطاها $faults مورد است."
            else "Coolant ${st.obd.coolantTempC} degrees, battery ${"%.1f".format(st.obd.batteryVolts)} volts, ${st.obd.rpm} RPM, and $faults active faults."
        }
        VoiceIntent.ScanDiagnostics -> {
            openApp(DashAppId.DIAG)
            runFullDiagScan()
            if (fa) "در حال اجرای اسکن کامل دیاگ خودرو..." else "Running full ECU diagnostic scan..."
        }
        VoiceIntent.CheckUpdates -> {
            checkAppUpdates(manual = true)
            if (fa) "در حال بررسی نسخه جدید Arsin CarDash از گیت‌هاب..." else "Checking GitHub for the latest Arsin CarDash update..."
        }
    }

    // --- Kiosk Lock & Safe Debloat Optimizer ---

    fun toggleKioskLock(activity: Activity) {
        val enable = !_state.value.kiosk.kioskLockActive
        val msg = kioskManager.applyKioskLock(activity, enable)
        _state.update { it.copy(kiosk = kioskManager.inspectState(msg)) }
        showToast(msg)
    }

    fun setAutoStartOnBoot(enabled: Boolean) { prefs.autoStartOnBoot = enabled; _state.update { it.copy(kiosk = kioskManager.inspectState()) } }
    fun setKeepScreenOn(enabled: Boolean) { prefs.keepScreenOn = enabled; _state.update { it.copy(kiosk = kioskManager.inspectState()) } }
    fun setImmersiveFullscreen(enabled: Boolean) { prefs.immersiveFullscreen = enabled; _state.update { it.copy(kiosk = kioskManager.inspectState()) } }

    fun trimRamNow() {
        val msg = kioskManager.trimBackgroundRam()
        _state.update { it.copy(kiosk = kioskManager.inspectState(msg)) }
        showToast(msg)
    }

    fun toggleDebloatPackage(pkg: String, currentlyDisabled: Boolean) {
        scope.launch(Dispatchers.IO) {
            val (_, msg) = kioskManager.setPackageSuspended(pkg, disable = !currentlyDisabled)
            val refreshed = kioskManager.inspectState(msg)
            _state.update { it.copy(kiosk = refreshed) }
            scope.launch(Dispatchers.Main) { showToast(msg) }
        }
    }

    fun runFullDedicatedOptimize(disable: Boolean) {
        scope.launch(Dispatchers.IO) {
            val msg = kioskManager.applyFullDedicatedOptimization(disable)
            val refreshed = kioskManager.inspectState(msg)
            _state.update { it.copy(kiosk = refreshed) }
            scope.launch(Dispatchers.Main) { showToast(msg) }
        }
    }

    // --- Live Dual Knob Display & 5-LED Ring Engine ---

    private fun refreshKnobs(pushToDials: Boolean = false) {
        val st = _state.value
        val left = buildLeftKnob(st)
        val right = buildRightKnob(st)
        _state.update { it.copy(leftKnob = left, rightKnob = right) }
        if (pushToDials && (st.leftDialConnected || st.rightDialConnected)) {
            val bl = (st.screenDimPercent * 255 / 100).coerceIn(30, 255)
            dialUsbManager.sendFace(0, left, st.darkTheme, bl)
            dialUsbManager.sendFace(1, right, st.darkTheme, bl)
        }
    }

    private fun buildLeftKnob(st: DashUiState): KnobState {
        val accHex = st.accentPreset.ringHex
        if (!st.launcherOpen && st.activeApp == DashAppId.CLIMATE) {
            val t = st.climate.leftTempC
            val norm = ((t - 16f) / 14f).coerceIn(0f, 1f)
            val col = RingEngine.gradTemp(norm)
            return KnobState(
                side = 0, name = "Driver Temp", label = "DRIVER", value = "$t", unit = "°",
                sub = if (st.climate.acOn) "A/C On" else "Vent",
                hint = "Press · Mode / Hold · A/C",
                colorName = if (t >= 24) "heat" else if (t <= 19) "cool" else "tx",
                indicatorHex = col,
                progress = norm,
                scale = KnobScale.SPLIT, scaleSteps = 14, scalePos = t - 16,
                leds = RingEngine.frame(RingEngine.fill5(norm, col), RingEngine.RingFx(), 0f)
            )
        }
        if (!st.launcherOpen && st.activeApp == DashAppId.AMBIENT) {
            val col = RingEngine.hsv(st.ambientHue, st.ambientSat)
            val norm = if (st.ambientOn) (st.ambientHue / 360f).coerceIn(0f, 1f) else 0f
            return KnobState(
                side = 0, name = "Cabin Hue", label = "COLOUR",
                value = RingEngine.colourName(st.ambientHue, st.ambientSat),
                sub = if (st.ambientOn) "${st.ambientHue.roundToInt()}°" else "Off",
                hint = "Press · Toggle / Hold · White",
                indicatorHex = col,
                progress = norm,
                leds = RingEngine.frame(RingEngine.allC(col, if (st.ambientOn) 0.9f else 0.1f), RingEngine.RingFx(), 0f)
            )
        }
        val volCol = if (st.muted) RingEngine.RED else accHex
        val volNorm = if (st.muted) 0f else (st.volumeLevel / 100f).coerceIn(0f, 1f)
        return KnobState(
            side = 0,
            name = if (st.muted) "Muted" else "Volume",
            label = st.activeAudioSource.uppercase(),
            value = if (st.muted) "MUTE" else "${st.volumeLevel}",
            unit = if (st.muted) "" else "%",
            sub = if (st.muted) (if (st.persian) "بی‌صدا" else "Muted") else (if (st.persian) "صدا" else "Volume"),
            hint = "Press · Mute / Hold · Voice",
            colorName = if (st.muted) "heat" else "acc",
            indicatorHex = volCol,
            progress = volNorm,
            scale = KnobScale.RAMP, scaleSteps = 20, scalePos = (st.volumeLevel / 5).coerceIn(0, 20),
            leds = RingEngine.frame(RingEngine.fill5(volNorm, volCol), RingEngine.RingFx(), 0f)
        )
    }

    private fun buildRightKnob(st: DashUiState): KnobState {
        val accHex = st.accentPreset.ringHex
        if (st.launcherOpen) {
            val apps = DashAppId.entries
            val sel = apps[st.launcherSelectedIndex.coerceIn(0, apps.lastIndex)]
            val norm = ((st.launcherSelectedIndex + 1f) / apps.size.toFloat()).coerceIn(0f, 1f)
            return KnobState(
                side = 1, name = sel.labelEn, label = "APPS",
                value = sel.labelEn, sub = "${st.launcherSelectedIndex + 1}/${apps.size}",
                hint = "Press · Open / Hold · Close",
                colorName = "acc", indicatorHex = accHex,
                progress = norm,
                leds = RingEngine.frame(RingEngine.mark5(st.launcherSelectedIndex / (apps.size - 1f), accHex), RingEngine.RingFx(), 0f)
            )
        }
        return when (st.activeApp) {
            DashAppId.HOME -> {
                val norm = (st.screenDimPercent / 100f).coerceIn(0f, 1f)
                KnobState(
                    side = 1, name = "Cockpit", label = "BRIGHT",
                    value = "${st.screenDimPercent}", unit = "%",
                    sub = st.speedometerStyle.id.uppercase(),
                    hint = "Press · Gauge / Hold · Accent",
                    colorName = "cool", indicatorHex = RingEngine.CYAN,
                    progress = norm,
                    scale = KnobScale.RAMP, scaleSteps = 20, scalePos = (st.screenDimPercent / 5).coerceIn(0, 20),
                    leds = RingEngine.frame(RingEngine.fill5(norm, RingEngine.CYAN), RingEngine.RingFx(), 0f)
                )
            }
            DashAppId.NAV -> {
                val norm = ((st.mapZoom - 3.0) / 16.0).toFloat().coerceIn(0f, 1f)
                KnobState(
                    side = 1, name = "Map Zoom", label = "ZOOM",
                    value = "%.1f".format(st.mapZoom),
                    sub = if (st.mapHeadingUp) "Heading Up" else "North Up",
                    hint = "Press · Compass / Hold · 3D",
                    colorName = "cool", indicatorHex = RingEngine.CYAN,
                    progress = norm,
                    scale = KnobScale.DOTS, scaleSteps = 10, scalePos = ((st.mapZoom - 4) / 1.5).roundToInt().coerceIn(0, 9),
                    leds = RingEngine.frame(RingEngine.fill5(norm, RingEngine.CYAN), RingEngine.RingFx(), 0f)
                )
            }
            DashAppId.MEDIA -> {
                val norm = if (st.isMusicPlaying) {
                    ((st.currentTrackIndex + 1f) / st.tracks.size.coerceAtLeast(1).toFloat()).coerceIn(0.15f, 1f)
                } else 0f
                KnobState(
                    side = 1, name = "Track", label = "MEDIA",
                    value = if (st.isMusicPlaying) "PLAY" else "PAUSE",
                    sub = st.tracks.getOrNull(st.currentTrackIndex)?.title?.take(14) ?: "--",
                    hint = "Press · Play/Pause / Hold · Shuffle",
                    colorName = "acc", indicatorHex = accHex,
                    progress = norm,
                    leds = RingEngine.frame(RingEngine.allC(accHex, if (st.isMusicPlaying) 0.75f else 0.18f), RingEngine.RingFx(), 0f)
                )
            }
            DashAppId.RADIO -> {
                val norm = ((st.radioFreqMhz - 87.5f) / 20.5f).coerceIn(0f, 1f)
                KnobState(
                    side = 1, name = "FM Tune", label = "FM",
                    value = "%.1f".format(st.radioFreqMhz), unit = "MHz",
                    sub = st.radioStations.minByOrNull { abs(it.freqMhz - st.radioFreqMhz) }?.callSign ?: "Manual",
                    hint = "Press · Preset / Hold · MCU Radio",
                    colorName = "warn", indicatorHex = RingEngine.AMBER,
                    progress = norm,
                    leds = RingEngine.frame(RingEngine.mark5(norm, RingEngine.AMBER), RingEngine.RingFx(), 0f)
                )
            }
            DashAppId.CLIMATE -> {
                val norm = ((st.climate.rightTempC - 16f) / 14f).coerceIn(0f, 1f)
                KnobState(
                    side = 1, name = "Pass Temp", label = "PASS",
                    value = "${st.climate.rightTempC}", unit = "°",
                    sub = "Fan ${listOf("Off", "Auto", "1", "2", "3", "4", "5", "Max")[st.climate.fanLevel]}",
                    hint = "Press · Fan / Hold · Sync",
                    colorName = if (st.climate.rightTempC >= 24) "heat" else "cool",
                    indicatorHex = RingEngine.gradTemp(norm),
                    progress = norm,
                    leds = RingEngine.frame(RingEngine.fill5(norm, RingEngine.gradTemp(norm)), RingEngine.RingFx(), 0f)
                )
            }
            DashAppId.TPMS -> {
                val avgPsi = st.tpms.tires.map { it.psi }.average().toFloat()
                val norm = ((avgPsi - 22f) / 18f).coerceIn(0f, 1f)
                KnobState(
                    side = 1, name = "TPMS Unit", label = "TIRES",
                    value = if (st.tpms.useBarUnit) "BAR" else "PSI",
                    sub = "${st.tpms.dtcCodes.size} DTCs",
                    hint = "Press · PSI/Bar / Hold · Scan ECU",
                    colorName = "acc", indicatorHex = accHex,
                    progress = norm,
                    leds = RingEngine.frame(RingEngine.allC(accHex, 0.7f), RingEngine.RingFx(), 0f)
                )
            }
            DashAppId.AMBIENT -> {
                val norm = if (st.ambientOn) (st.ambientBrightness / 100f).coerceIn(0f, 1f) else 0f
                KnobState(
                    side = 1, name = "Brightness", label = "LEVEL",
                    value = "${st.ambientBrightness}", unit = "%",
                    sub = if (st.ambientOn) "Ambient On" else "Off",
                    hint = "Press · Toggle / Hold · Reset",
                    indicatorHex = RingEngine.hsv(st.ambientHue, st.ambientSat),
                    progress = norm,
                    leds = RingEngine.frame(RingEngine.fill5(norm, RingEngine.hsv(st.ambientHue, st.ambientSat)), RingEngine.RingFx(), 0f)
                )
            }
            DashAppId.LIGHTS -> {
                val ch = st.auxLights.getOrNull(selectedLightChannel) ?: st.auxLights.first()
                val norm = if (ch.on) (ch.brightness / 100f).coerceIn(0f, 1f) else 0f
                KnobState(
                    side = 1, name = ch.nameEn, label = "LIGHTS",
                    value = if (ch.on) "ON" else "OFF", sub = "${ch.brightness}%",
                    hint = "Press · Toggle / Hold · All Off",
                    colorName = if (ch.on) "warn" else "tx",
                    indicatorHex = if (ch.on) RingEngine.AMBER else RingEngine.NEU,
                    progress = norm,
                    leds = RingEngine.frame(RingEngine.allC(RingEngine.AMBER, if (ch.on) 0.9f else 0.1f), RingEngine.RingFx(), 0f)
                )
            }
            DashAppId.LEVEL -> KnobState(
                side = 1, name = "Zero Level", label = "LEVEL",
                value = "${"%.1f".format(st.level.pitchDeg)}°",
                sub = "Roll ${"%.1f".format(st.level.rollDeg)}°",
                hint = "Press · Calibrate Zero",
                colorName = "acc", indicatorHex = accHex,
                progress = ((abs(st.level.pitchDeg) + abs(st.level.rollDeg)) / 45f).coerceIn(0.05f, 1f)
            )
            DashAppId.TRACK -> KnobState(
                side = 1, name = "Drag Timer", label = "TRACK",
                value = if (st.track.running) "%.1f".format(st.track.elapsedSec) else if (st.track.armed) "ARMED" else "READY",
                unit = if (st.track.running) "s" else "",
                sub = "0-100 km/h",
                hint = "Press · Arm / Hold · Reset",
                colorName = if (st.track.armed || st.track.running) "heat" else "acc",
                indicatorHex = if (st.track.armed) RingEngine.AMBER else RingEngine.RED,
                progress = if (st.track.running) (st.obd.speedKmh / 100f).coerceIn(0.05f, 1f) else if (st.track.armed) 0.5f else 0f
            )
            DashAppId.CAMS -> KnobState(
                side = 1, name = "Camera", label = "CAM",
                value = listOf("REAR", "FRONT", "LEFT", "RIGHT")[st.activeCameraSlot],
                sub = if (st.dashcamRecording) "REC Loop" else "Live",
                hint = "Press · Guides / Hold · MCU 360",
                colorName = "cool", indicatorHex = RingEngine.CYAN,
                progress = (st.activeCameraSlot + 1) / 4f
            )
            else -> {
                val norm = (st.screenDimPercent / 100f).coerceIn(0f, 1f)
                KnobState(
                    side = 1, name = "Display", label = "SCREEN",
                    value = "${st.screenDimPercent}", unit = "%",
                    sub = if (st.darkTheme) "Night OLED" else "Day Light",
                    hint = "Press · Theme / Hold · Apps",
                    colorName = "acc", indicatorHex = accHex,
                    progress = norm
                )
            }
        }
    }

    private fun startRingLoop() {
        ringLoopJob?.cancel()
        ringLoopJob = scope.launch(Dispatchers.Default) {
            while (isActive) {
                val st = _state.value
                if (st.leftDialConnected || st.rightDialConnected) {
                    dialUsbManager.sendRing(0, st.leftKnob.leds)
                    dialUsbManager.sendRing(1, st.rightKnob.leds)
                    delay(50)
                } else {
                    delay(1000)
                }
            }
        }
    }

    private fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Float {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) + cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        return (2 * r * atan2(sqrt(a), sqrt(1 - a))).toFloat()
    }
}
