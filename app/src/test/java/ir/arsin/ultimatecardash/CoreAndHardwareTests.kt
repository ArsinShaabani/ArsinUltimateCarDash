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
import ir.arsin.ultimatecardash.core.VoiceIntent
import ir.arsin.ultimatecardash.hardware.CanObdCodec
import ir.arsin.ultimatecardash.hardware.GodwitDialProtocol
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
        // 25 total automotive apps including Cockpit Home, TPMS, Trip, Audio DSP EQ, and Night HUD
        assertEquals(25, DashAppId.entries.size)
    }

    @Test
    fun peugeot206IranizeObdExtendedPidsFuelAndDtcWork() {
        assertEquals(36, CanObdCodec.parseElmMapKpa("41 0B 24"))
        assertEquals(30, CanObdCodec.parseElmIatC("41 0F 46"))
        assertEquals(14.0f, CanObdCodec.parseElmTimingAdvanceDeg("41 0E 9C")!!, 0.1f)
        assertEquals(0.45f, CanObdCodec.parseElmO2Volts("41 14 5A 80")!!, 0.01f)
        assertEquals(13.95f, CanObdCodec.parseElmControlModuleVolts("41 42 36 7E")!!, 0.05f)

        // Speed-Density TU5 (1.587L) cruising @ 2800 RPM, 55 kPa MAP, 30°C IAT -> ~5.5-8.5 L/h
        val lh = CanObdCodec.estimateInstantFuelLh(
            rpm = 2800,
            mapKpa = 55,
            iatC = 30,
            displacementLiters = ObdVehicleProfile.PEUGEOT_206_TU5_CAN.displacementLiters
        )
        assertTrue(lh in 4.0f..9.5f)
        val l100 = CanObdCodec.estimateFuelLPer100Km(lh, speedKmh = 90)
        assertTrue(l100 in 4.5f..10.5f)

        // Real Mode 03 DTC parser: "43 01 71 04 20" -> P0171 & P0420
        val dtcs = CanObdCodec.parseElmDtcCodes("43 01 71 04 20 00 00 >")
        assertEquals(2, dtcs.size)
        assertEquals("P0171", dtcs[0].code)
        assertEquals("P0420", dtcs[1].code)
        assertTrue(ObdVehicleProfile.PEUGEOT_206_TU5_CAN.initCommands.contains("ATSP6"))
        assertTrue(ObdVehicleProfile.PEUGEOT_206_KWP_FAST.initCommands.contains("ATSP5"))
    }
}
