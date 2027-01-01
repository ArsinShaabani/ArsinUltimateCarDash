package ir.arsin.ultimatecardash

import ir.arsin.ultimatecardash.core.AddonModuleId
import ir.arsin.ultimatecardash.core.DashAccentPreset
import ir.arsin.ultimatecardash.core.DashAppId
import ir.arsin.ultimatecardash.core.IntentsEngine
import ir.arsin.ultimatecardash.core.KnobScale
import ir.arsin.ultimatecardash.core.KnobState
import ir.arsin.ultimatecardash.core.ObdVehicleProfile
import ir.arsin.ultimatecardash.core.OnScreenKnobsMode
import ir.arsin.ultimatecardash.core.RingEngine
import ir.arsin.ultimatecardash.core.SpeedometerStyle
import ir.arsin.ultimatecardash.core.VehicleBodyState
import ir.arsin.ultimatecardash.core.VoiceIntent
import ir.arsin.ultimatecardash.core.WakeWordMatcher
import ir.arsin.ultimatecardash.core.defaultTuningMapCells
import ir.arsin.ultimatecardash.hardware.CanObdCodec
import ir.arsin.ultimatecardash.hardware.CarlinkitProtocolCodec
import ir.arsin.ultimatecardash.hardware.GodwitDialProtocol
import ir.arsin.ultimatecardash.hardware.LiveWeatherClient
import ir.arsin.ultimatecardash.hardware.NavigationMath
import ir.arsin.ultimatecardash.hardware.NavigationRemoteApi
import ir.arsin.ultimatecardash.hardware.Peugeot206BodyCanDecoder
import ir.arsin.ultimatecardash.hardware.SilentWakeWordDsp
import ir.arsin.ultimatecardash.hardware.SportTuningPhysics
import ir.arsin.ultimatecardash.system.AppVersionComparator
import ir.arsin.ultimatecardash.ui.chrome.computeBezelGemIntensities
import ir.arsin.ultimatecardash.system.HeadUnitSafetyWhitelist
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CoreAndHardwareTests {

    @Test
    fun ringEngineProducesFiveValidRgbLeds() {
        val leds = RingEngine.frame(RingEngine.fill5(0.6f, RingEngine.GREEN), RingEngine.RingFx(), 0f)
        assertEquals(5, leds.size)
        // LEDs 0,1,2 should be brightly lit green, LED 4 should be dim
        assertTrue(leds[0].g > 180)
        assertTrue(leds[4].g < 30)
        assertEquals("Green", RingEngine.colourName(120f, 0.9f))
        assertEquals("White", RingEngine.colourName(120f, 0.05f))
    }

    @Test
    fun intentsEngineParsesEnglishAndPersianVoiceCommands() {
        assertEquals(VoiceIntent.Directions("Tehran"), IntentsEngine.parse("Hey Peregrine navigate to Tehran"))
        assertEquals(VoiceIntent.Directions("اصفهان"), IntentsEngine.parse("مسیریابی به اصفهان"))
        assertEquals(VoiceIntent.Radio(freqMhz = 94.7f), IntentsEngine.parse("FM 94.7"))
        assertEquals(VoiceIntent.SetClimateTemp(22), IntentsEngine.parse("Set climate temperature to 22"))
        assertEquals(VoiceIntent.SetDarkTheme(true), IntentsEngine.parse("حالت شب"))
        assertEquals(VoiceIntent.Mute, IntentsEngine.parse("بی صدا"))
        assertEquals(VoiceIntent.Call("Ali"), IntentsEngine.parse("زنگ بزن به Ali"))
        assertEquals(VoiceIntent.ToggleAllLights(true), IntentsEngine.parse("Turn on lights"))
    }

    @Test
    fun godwitDialProtocolEncodesAndDecodes64ByteHidReports() {
        val knob = KnobState(
            side = 0, name = "Volume", label = "MEDIA", value = "72", unit = "%",
            sub = "Local", colorName = "acc", scale = KnobScale.RAMP, scaleSteps = 25, scalePos = 18
        )
        val face = GodwitDialProtocol.encodeFaceReport(knob, dark = true, backlight = 240)
        assertEquals(64, face.size)
        assertEquals(GodwitDialProtocol.OUT_FACE, face[0])
        assertEquals(GodwitDialProtocol.FACE_DARK.toByte(), face[1])
        assertEquals(GodwitDialProtocol.COLOR_ACC.toByte(), face[2])
        assertEquals(240.toByte(), face[7])

        val ring = GodwitDialProtocol.encodeRingReport(List(5) { RingEngine.Rgb(10, 200, 30) })
        assertEquals(64, ring.size)
        assertEquals(GodwitDialProtocol.OUT_RING, ring[0])
        assertEquals(200.toByte(), ring[2])

        val inReport = byteArrayOf(GodwitDialProtocol.IN_EVENT, GodwitDialProtocol.EV_TURN.toByte(), (-2).toByte())
        val decoded = GodwitDialProtocol.decodeInEvent(1, inReport)
        assertNotNull(decoded)
        assertEquals(1, decoded!!.side)
        assertEquals(GodwitDialProtocol.EV_TURN, decoded.kind)
        assertEquals(-2, decoded.arg)
    }

    @Test
    fun canObdCodecDecodesElm327AndEncodesTrailCurrentSlcan() {
        assertEquals(2500, CanObdCodec.parseElmRpm("41 0C 27 10 >"))
        assertEquals(84, CanObdCodec.parseElmSpeedKmh("41 0D 54"))
        assertEquals(90, CanObdCodec.parseElmCoolantC("41 05 82"))
        assertEquals(14.2f, CanObdCodec.parseElmVoltage("14.2V")!!, 0.01f)

        val amb = CanObdCodec.encodeTrailCurrentAmbientSlcan(on = true, hueDeg = 132f, sat = 1.0f, brightnessPct = 100)
        assertTrue(amb.startsWith("t6F05018400FFFF"))

        val light = CanObdCodec.encodeTrailCurrentLightSlcan(channelId = 2, on = true, brightnessPct = 50)
        assertTrue(light.startsWith("t31030201"))
    }

    @Test
    fun mcuSafetyWhitelistProtectsAllAftermarketHeadUnitCoreServices() {
        // Must NEVER be disabled on FYT, Topway TS10, Allwinner, MTK/XYAuto, KSW or Android Core
        assertTrue(HeadUnitSafetyWhitelist.isProtected("com.syu.ms"))
        assertTrue(HeadUnitSafetyWhitelist.isProtected("com.syu.canbus"))
        assertTrue(HeadUnitSafetyWhitelist.isProtected("com.ts.MainUI"))
        assertTrue(HeadUnitSafetyWhitelist.isProtected("com.forfan.mcu"))
        assertTrue(HeadUnitSafetyWhitelist.isProtected("com.xyauto.carservice"))
        assertTrue(HeadUnitSafetyWhitelist.isProtected("com.tw.service"))
        assertTrue(HeadUnitSafetyWhitelist.isProtected("com.android.systemui"))
        assertTrue(HeadUnitSafetyWhitelist.isProtected("com.android.bluetooth"))
        assertTrue(HeadUnitSafetyWhitelist.isProtected("ir.arsin.ultimatecardash"))

        // Non-essential bloatware must be allowed to be suspended
        assertFalse(HeadUnitSafetyWhitelist.isProtected("com.google.android.youtube"))
        assertFalse(HeadUnitSafetyWhitelist.isProtected("com.android.printspooler"))
        assertFalse(HeadUnitSafetyWhitelist.isProtected("com.facebook.services"))
    }

    @Test
    fun v11ModularAddonsAndCockpitPresetsAreConsistent() {
        // External USB rotary dials (Waveshare 1.8" / CrowPanel) are optional and OFF by default
        assertFalse(AddonModuleId.USB_ROTARY_DIALS.defaultEnabled)
        assertFalse(AddonModuleId.RTL_SDR_TUNER.defaultEnabled)
        // All 6 accent presets & 3 knob display modes & 3 gauge styles round-trip cleanly
        assertEquals(6, DashAccentPreset.entries.size)
        assertEquals(DashAccentPreset.CYAN, DashAccentPreset.fromId("cyan"))
        assertEquals(OnScreenKnobsMode.ALWAYS_VISIBLE, OnScreenKnobsMode.fromId("always"))
        assertEquals(SpeedometerStyle.DUAL_SPORT, SpeedometerStyle.fromId("sport"))
        // 28 total automotive apps including Cockpit Home, Persian Diag Pro, CarPlay Hub, Sport & Tune, TPMS, Trip, DSP EQ, Night HUD
        assertEquals(28, DashAppId.entries.size)
        // 12 built-in vehicle profiles including 7 Peugeot 206 variants (TU5/TU3 Crouse, SP, ME17, ME7.4.4, J34P)
        assertEquals(12, ObdVehicleProfile.entries.size)
        assertEquals(7, ObdVehicleProfile.entries.count { it.brand == "Peugeot 206" })
    }

    @Test
    fun peugeot206IranizeObdExtendedPidsFuelAndDtcWork() {
        assertEquals(36, CanObdCodec.parseElmMapKpa("41 0B 24"))
        assertEquals(30, CanObdCodec.parseElmIatC("41 0F 46"))
        assertEquals(14.0f, CanObdCodec.parseElmTimingAdvanceDeg("41 0E 9C")!!, 0.1f)
        assertEquals(0.45f, CanObdCodec.parseElmO2Volts("41 14 5A 80")!!, 0.01f)
        assertEquals(13.95f, CanObdCodec.parseElmControlModuleVolts("41 42 36 7E")!!, 0.05f)

        // Speed-Density TU5 (1.587L) cruising @ 2800 RPM, 55 kPa MAP, 30°C IAT -> ~4.0-9.5 L/h
        val lh = CanObdCodec.estimateInstantFuelLh(
            rpm = 2800,
            mapKpa = 55,
            iatC = 30,
            displacementLiters = ObdVehicleProfile.PEUGEOT_206_TU5_CROUSE.displacementLiters
        )
        assertTrue(lh in 4.0f..9.5f)
        val l100 = CanObdCodec.estimateFuelLPer100Km(lh, speedKmh = 90)
        assertTrue(l100 in 4.5f..10.5f)

        // Real Mode 03 Confirmed & Mode 07 Pending DTC parsers + bilingual FA descriptions
        val dtcs = CanObdCodec.parseElmDtcCodes("43 01 71 04 20 00 00 >", "43", "Confirmed")
        assertEquals(2, dtcs.size)
        assertEquals("P0171", dtcs[0].code)
        assertTrue(dtcs[0].descriptionFa.isNotBlank())
        assertEquals("P0420", dtcs[1].code)
        val pending = CanObdCodec.parseElmDtcCodes("47 01 03 00 >", "47", "Pending")
        assertEquals(1, pending.size)
        assertEquals("P0300", pending[0].code)

        // Mode 01 PID 01 MIL & Readiness
        val readiness = CanObdCodec.parseReadiness("41 01 82 07 65 00")
        assertNotNull(readiness)
        assertTrue(readiness!!.milOn)
        assertEquals(2, readiness.dtcCountFromMil)

        // Mode 01 PID 00 supported PIDs counter & Mode 09 02 VIN decoder
        assertTrue(CanObdCodec.countSupportedPids("41 00 BE 3F A8 13", "00") > 12)
        val vin = CanObdCodec.parseVin("49 02 01 56 46 33 32 41 4B 46 57 41 31 32 33 34 35 36 37 38")
        assertEquals("VF32AKFWA12345678", vin)

        assertTrue(ObdVehicleProfile.PEUGEOT_206_TU5_CROUSE.initCommands.contains("ATSP6"))
        assertTrue(ObdVehicleProfile.PEUGEOT_206_TU5_ME744.initCommands.contains("ATSP5"))
        assertTrue(ObdVehicleProfile.PEUGEOT_206_TU3_J34P.initCommands.contains("ATSP4"))
    }

    @Test
    fun peugeot206BodyCanDecoderHandlesDoorsTempClimateSwcAndAutoLearner() {
        val base = VehicleBodyState()
        // 0x220: Front-Left door (0x80) + Trunk (0x08) open
        val parsedDoor = Peugeot206BodyCanDecoder.parseRawCanLine("220 88 00 00 00")
        assertNotNull(parsedDoor)
        val doorRes = Peugeot206BodyCanDecoder.decodeFrame(parsedDoor!!.first, parsedDoor.second, base)
        assertTrue(doorRes.matched)
        assertTrue(doorRes.state.frontLeftDoorOpen)
        assertTrue(doorRes.state.trunkOpen)
        assertFalse(doorRes.state.frontRightDoorOpen)

        // 0x0F6: Outside temp byte[5] = 0x88 (136 -> 136/2 - 40 = 28.0 C), Reverse bit 7 in byte[7]
        val tempRes = Peugeot206BodyCanDecoder.decodeFrame(0x0F6, intArrayOf(0x8E, 0x7F, 0, 0, 0, 0x88, 0, 0x80), doorRes.state)
        assertEquals(28.0f, tempRes.state.outsideTempC, 0.1f)
        assertTrue(tempRes.state.reverseActive)

        // 0x21F: Steering Wheel Stalk Vol+ (0x08)
        val swcRes = Peugeot206BodyCanDecoder.decodeFrame(0x21F, intArrayOf(0x08, 0x00, 0x00), tempRes.state)
        assertEquals(Peugeot206BodyCanDecoder.SwcAction.VOL_UP, swcRes.swcAction)

        // 0x1D0: Automatic A/C + Blower 4
        val acRes = Peugeot206BodyCanDecoder.decodeFrame(0x1D0, intArrayOf(0x24, 0x00, 0x04), swcRes.state)
        assertTrue(acRes.state.acCompressorOn)
        assertTrue(acRes.state.acAutoMode)
        assertEquals(4, acRes.state.acBlowerLevel)

        // Live Byte-Diff EcoMux Auto-Learner
        val learned = Peugeot206BodyCanDecoder.detectChangedBit(
            baseline = mapOf(0x312 to intArrayOf(0x00, 0x10)),
            afterAction = mapOf(0x312 to intArrayOf(0x04, 0x10)),
            signalKey = "DOOR_FL",
            labelFa = "درب راننده"
        )
        assertNotNull(learned)
        assertEquals("312", learned!!.canIdHex)
        assertEquals(0, learned.byteIndex)
        assertEquals(0x04, learned.bitMask)
    }

    @Test
    fun carlinkitProtocolCodecBuildsAndParsesExact16ByteHeaders() {
        val openPkt = CarlinkitProtocolCodec.buildOpenPacket(1280, 720, 60)
        assertEquals(44, openPkt.size)
        val hdr = CarlinkitProtocolCodec.parseHeader(openPkt)
        assertNotNull(hdr)
        assertEquals(CarlinkitProtocolCodec.MSG_OPEN, hdr!!.msgType)
        assertEquals(28, hdr.payloadSize)

        val touch = CarlinkitProtocolCodec.buildTouchPacket(14, 0.5f, 0.25f)
        assertEquals(32, touch.size)
        val tHdr = CarlinkitProtocolCodec.parseHeader(touch)
        assertEquals(CarlinkitProtocolCodec.MSG_TOUCH, tHdr?.msgType)
    }

    @Test
    fun sportTuningPhysicsComputesVirtualDynoAfrKnockAndHeatmap() {
        val sae = SportTuningPhysics.computeSaeJ1349Factor(iatC = 30, baroKpa = 100.5f)
        assertTrue(sae in 0.95f..1.08f)

        // Peugeot 206 TU5 accelerating @ 80 km/h with 3.2 m/s^2 at 4800 RPM
        val (whp, bhp, tq) = SportTuningPhysics.computeVirtualDyno(
            speedKmh = 80f, accelMps2 = 3.2f, pitchDeg = 0f, rpm = 4800,
            massKg = 1125, dragCd = 0.33f, frontalAreaM2 = 2.01f, drivetrainLossPct = 14, saeFactor = sae
        )
        assertTrue(whp in 80f..145f)
        assertTrue(bhp > whp)
        assertTrue(tq in 115f..240f)

        val (afr, lambda) = SportTuningPhysics.estimateAfrAndLambda(2.0f, 1.0f, throttlePct = 90, mapKpa = 95)
        assertTrue(afr in 12.2f..13.8f)
        assertTrue(lambda < 0.95f)

        val knock = SportTuningPhysics.computeKnockRetardRisk(mapKpa = 94, rpm = 4200, timingDeg = 8f, prevTimingDeg = 14f, iatC = 54, octaneRon = 91)
        assertTrue(knock > 50)

        val updatedMap = SportTuningPhysics.updateTuningMap(defaultTuningMapCells(), rpm = 3500, mapKpa = 80, combinedTrimPct = 3.5f, timingDeg = 18f)
        assertTrue(updatedMap.any { it.samples == 2 })
    }

    @Test
    fun heyArsinWakeWordAndExpandedVoiceIntentsWork() {
        val w1 = WakeWordMatcher.match("Hey Arsin open sport mode")
        assertTrue(w1.triggered)
        assertEquals("open sport mode", w1.remainingCommand)

        val w2 = WakeWordMatcher.match("هی آرسین وضعیت ماشین")
        assertTrue(w2.triggered)
        assertEquals("وضعیت ماشین", w2.remainingCommand)

        val w3 = WakeWordMatcher.match("Hey Arson")
        assertTrue(w3.triggered)
        assertEquals("", w3.remainingCommand)

        assertEquals(VoiceIntent.SetDriveMode("sport_plus"), IntentsEngine.parse("هی آرسین برو حالت اسپرت پلاس"))
        assertEquals(VoiceIntent.ReadVehicleStatus, IntentsEngine.parse("Hey Arsin car status"))
        assertEquals(VoiceIntent.ScanDiagnostics, IntentsEngine.parse("هی آرسین خطایابی کن"))
        assertEquals(VoiceIntent.CheckUpdates, IntentsEngine.parse("Hey Arsin check updates"))
        assertEquals(VoiceIntent.OpenApp("carplay"), IntentsEngine.parse("هی آرسین اپل کارپلی"))
        assertEquals(VoiceIntent.VolumeDelta(+12), IntentsEngine.parse("هی آرسین صدا رو زیاد کن"))
    }

    @Test
    fun otaUpdaterComparesSemverAndPicksExactCpuAbiAsset() {
        assertTrue(AppVersionComparator.isRemoteNewer("2.1.0", "v2.2.0"))
        assertTrue(AppVersionComparator.isRemoteNewer("2.1.0", "v2.10.0"))
        assertFalse(AppVersionComparator.isRemoteNewer("2.1.0", "v2.1.0"))
        assertFalse(AppVersionComparator.isRemoteNewer("2.2.0", "v2.1.9"))

        val assets = listOf(
            AppVersionComparator.ReleaseAsset("ArsinUltimateCarDash-android8plus-armeabi-v7a.apk", "https://ex/v7.apk", 12_000_000),
            AppVersionComparator.ReleaseAsset("ArsinUltimateCarDash-android8plus-arm64-v8a.apk", "https://ex/v8.apk", 15_000_000),
            AppVersionComparator.ReleaseAsset("ArsinUltimateCarDash-android8plus-universal.apk", "https://ex/uni.apk", 45_000_000)
        )
        assertEquals("https://ex/v8.apk", AppVersionComparator.pickBestApkAsset(assets, arrayOf("arm64-v8a", "armeabi-v7a"))?.downloadUrl)
        assertEquals("https://ex/v7.apk", AppVersionComparator.pickBestApkAsset(assets, arrayOf("armeabi-v7a"))?.downloadUrl)
        assertEquals("https://ex/uni.apk", AppVersionComparator.pickBestApkAsset(assets, arrayOf("x86"))?.downloadUrl)
    }

    @Test
    fun rotaryBezel24GemBarTracksProgressAccuratelyFromZeroToFullCircle() {
        val zero = computeBezelGemIntensities(0.0f)
        assertEquals(24, zero.size)
        assertTrue(zero.all { it == 0f })

        val quarter = computeBezelGemIntensities(0.25f)
        assertEquals(6, quarter.count { it >= 0.99f })
        assertEquals(18, quarter.count { it == 0f })

        val mid55 = computeBezelGemIntensities(0.55f)
        assertEquals(13, mid55.count { it >= 0.99f })
        assertTrue(mid55[13] in 0.19f..0.21f)
        assertEquals(10, mid55.count { it == 0f })

        val full = computeBezelGemIntensities(1.0f)
        assertTrue(full.all { it >= 0.99f })
    }

    @Test
    fun navigationMathSnapsToRoadComputesBearingAndParsesOsrmJson() {
        val polyline = listOf(
            35.7000 to 51.3500,
            35.7000 to 51.3600,
            35.7050 to 51.3600
        )
        // Raw GPS slightly north of first horizontal eastbound segment
        val snap = NavigationMath.snapToRoute(35.70015, 51.3550, polyline)
        assertEquals(0, snap.segmentIndex)
        assertTrue(snap.snappedLat in 35.6999..35.7001)
        assertTrue(snap.bearingDeg in 85f..95f) // Eastbound ~90°
        assertTrue(snap.offRouteMeters in 10f..25f)
        assertTrue(snap.progressFraction in 0.25f..0.45f)

        val sampled = NavigationMath.samplePointAlongRoute(polyline, 450.0)
        assertTrue(sampled.first in 35.6999..35.7001)
        assertTrue(sampled.third in 85f..95f)

        val osrmJson = """
            {"code":"Ok","routes":[{
              "distance":3450.0,"duration":420.0,
              "geometry":{"type":"LineString","coordinates":[[51.3500,35.7000],[51.3600,35.7000],[51.3600,35.7050]]},
              "legs":[{"steps":[
                {"name":"خیابان آزادی","distance":900.0,"duration":120.0,"maneuver":{"type":"depart","modifier":"straight","location":[51.3500,35.7000]}},
                {"name":"خیابان ولیعصر","distance":550.0,"duration":90.0,"maneuver":{"type":"turn","modifier":"left","location":[51.3600,35.7000]}},
                {"name":"","distance":0.0,"duration":0.0,"maneuver":{"type":"arrive","modifier":"straight","location":[51.3600,35.7050]}}
              ]}]
            }]}
        """.trimIndent()
        val parsed = NavigationRemoteApi.parseOsrmRouteJson(osrmJson, "میدان ولیعصر")
        assertNotNull(parsed)
        assertEquals(3, parsed!!.coordinates.size)
        assertEquals(3, parsed.steps.size)
        assertTrue(parsed.nextManeuverFa.contains("به چپ"))
        assertTrue(parsed.thenManeuverFa.contains("مقصد"))
        assertTrue(NavigationMath.buildLineGeoJson(parsed.coordinates).contains("\"LineString\""))

        // 3D Chase-Cam look-ahead offset math + 7 selectable map styles
        val (aheadLat, aheadLon) = NavigationMath.offsetCoordinate(35.7000, 51.3500, 0f, 100.0)
        assertTrue("Expected ~100m North offset", NavigationMath.haversineMeters(35.7000, 51.3500, aheadLat, aheadLon) in 95.0..105.0)
        assertTrue(aheadLat > 35.7005)
        assertEquals(7, ir.arsin.ultimatecardash.core.NavMapStyle.entries.size)
        assertEquals(5, ir.arsin.ultimatecardash.core.NavMapStyle.entries.count { it.is3dVector })
        assertEquals(2, ir.arsin.ultimatecardash.core.NavMapStyle.entries.count { !it.is3dVector })
        assertEquals(6, ir.arsin.ultimatecardash.core.CockpitLayoutTheme.entries.size)
        assertEquals(5, ir.arsin.ultimatecardash.core.NavRouterProvider.entries.size)

        // Valhalla Polyline-6 & BRouter GeoJSON multi-provider routing parsers
        val decoded = NavigationRemoteApi.decodeEncodedPolyline("_p~iF~ps|U_ulLnnqC", precision = 1e5)
        assertEquals(2, decoded.size)
        assertTrue(decoded[0].first in 38.49..38.51 && decoded[0].second in -120.21..-120.19)

        val bRouterJson = """
            {"type":"FeatureCollection","features":[{"type":"Feature",
            "properties":{"track-length":"5675","total-time":"536"},
            "geometry":{"type":"LineString","coordinates":[[51.3910,35.7010],[51.3700,35.7005],[51.3700,35.6900],[51.3380,35.6997]]}}]}
        """.trimIndent()
        val brParsed = NavigationRemoteApi.parseBRouterGeoJson(bRouterJson, "میدان آزادی")
        assertNotNull(brParsed)
        assertEquals(4, brParsed!!.coordinates.size)
        assertTrue(brParsed.steps.size >= 2)
    }

    @Test
    fun silentWakeWordDspExtractsNormalizesAndMatchesTemplatesOffline() {
        val toneA = ShortArray(SilentWakeWordDsp.FRAME_SAMPLES) { i ->
            (kotlin.math.sin(2.0 * kotlin.math.PI * 450.0 * i / SilentWakeWordDsp.SAMPLE_RATE) * 16000).toInt().toShort()
        }
        val toneB = ShortArray(SilentWakeWordDsp.FRAME_SAMPLES) { i ->
            (kotlin.math.sin(2.0 * kotlin.math.PI * 2900.0 * i / SilentWakeWordDsp.SAMPLE_RATE) * 16000).toInt().toShort()
        }
        val seq1 = SilentWakeWordDsp.normalizeSequence(List(12) { idx ->
            SilentWakeWordDsp.extractFrameFeatures(if (idx < 6) toneA else toneB).first
        })
        val seqSame = SilentWakeWordDsp.normalizeSequence(List(13) { idx ->
            SilentWakeWordDsp.extractFrameFeatures(if (idx < 6) toneA else toneB).first
        })
        val seqReversed = SilentWakeWordDsp.normalizeSequence(List(12) { idx ->
            SilentWakeWordDsp.extractFrameFeatures(if (idx < 6) toneB else toneA).first
        })
        val dMatch = SilentWakeWordDsp.dtwDistance(seq1, seqSame)
        val dMismatch = SilentWakeWordDsp.dtwDistance(seq1, seqReversed)
        assertTrue("Expected match ($dMatch) < mismatch ($dMismatch)", dMatch < dMismatch && dMatch < 0.2f)

        val csv = SilentWakeWordDsp.serializeTemplate(seq1)
        val restored = SilentWakeWordDsp.deserializeTemplate(csv)
        assertEquals(seq1.size, restored.size)
    }

    @Test
    fun liveWeatherOpenMeteoParserDecodesCurrentHourlyAndDailyForecast() {
        val json = """
            {
              "current":{"temperature_2m":19.4,"apparent_temperature":18.1,"relative_humidity_2m":42,"weather_code":2,"surface_pressure":1015.2,"wind_speed_10m":11.5,"wind_direction_10m":240},
              "hourly":{"time":["2026-12-30T07:00","2026-12-30T08:00"],"temperature_2m":[19.5,20.8],"weather_code":[2,0],"precipitation_probability":[10,5]},
              "daily":{"time":["2026-12-30","2026-12-31"],"temperature_2m_max":[23.0,21.5],"temperature_2m_min":[11.0,10.2],"weather_code":[2,61],"uv_index_max":[5.4,3.2]}
            }
        """.trimIndent()
        val w = LiveWeatherClient.parseOpenMeteoJson(json, 35.69, 51.39)
        assertTrue(w.loaded)
        assertEquals(42, w.humidityPct)
        assertEquals(1015, w.pressureHpa)
        assertEquals(2, w.hourly.size)
        assertEquals(2, w.daily.size)
        assertEquals("کمی تا قسمتی ابری", w.conditionFa)
    }
}
