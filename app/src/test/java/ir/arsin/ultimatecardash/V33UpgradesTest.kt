package ir.arsin.ultimatecardash

import ir.arsin.ultimatecardash.core.AutoNightMode
import ir.arsin.ultimatecardash.core.CarPlayMode
import ir.arsin.ultimatecardash.core.MaintenanceItem
import ir.arsin.ultimatecardash.core.defaultDockSlots
import ir.arsin.ultimatecardash.hardware.AstronomicalSunCalc
import ir.arsin.ultimatecardash.hardware.OfflineTileMath
import ir.arsin.ultimatecardash.hardware.RoadHazardEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class V33UpgradesTest {

    @Test
    fun astronomicalSunCalc_tehranSummerAndWinterAreAccurate() {
        // Tehran (35.6892, 51.3890), UTC+3.5
        val winter = AstronomicalSunCalc.compute(35.6892, 51.3890, 2026, 12, 21, 3.5, 18.0)
        // Winter sunrise ~07:10, sunset ~16:55
        assertTrue("Winter sunrise should be around 6.8..7.5h, was ${winter.sunriseHoursLocal}", winter.sunriseHoursLocal in 6.8..7.6)
        assertTrue("Winter sunset should be around 16.5..17.4h, was ${winter.sunsetHoursLocal}", winter.sunsetHoursLocal in 16.5..17.5)
        assertTrue("18:00 in December Tehran must be night", winter.isNightNow)

        val summer = AstronomicalSunCalc.compute(35.6892, 51.3890, 2026, 6, 21, 3.5, 12.0)
        // Summer sunrise ~04:50, sunset ~19:25 (UTC+3.5)
        assertTrue("Summer sunrise should be around 4.5..5.3h, was ${summer.sunriseHoursLocal}", summer.sunriseHoursLocal in 4.5..5.4)
        assertTrue("Summer sunset should be around 19.0..19.9h, was ${summer.sunsetHoursLocal}", summer.sunsetHoursLocal in 19.0..19.9)
        assertFalse("12:00 noon must be daytime", summer.isNightNow)
    }

    @Test
    fun roadHazardEngine_parsesMaxSpeedAndOverpassHazards() {
        assertEquals(80, RoadHazardEngine.parseMaxSpeedKmh("80"))
        assertEquals(60, RoadHazardEngine.parseMaxSpeedKmh("60 km/h"))
        assertEquals(97, RoadHazardEngine.parseMaxSpeedKmh("60 mph"))
        assertEquals(50, RoadHazardEngine.parseMaxSpeedKmh("IR:urban"))
        assertEquals(120, RoadHazardEngine.parseMaxSpeedKmh("IR:motorway"))

        val sampleJson = """
            {
              "elements": [
                {"type":"node","id":101,"lat":35.7010,"lon":51.3890,"tags":{"highway":"speed_camera","maxspeed":"80"}},
                {"type":"node","id":102,"lat":35.7040,"lon":51.3890,"tags":{"traffic_calming":"bump"}},
                {"type":"way","id":201,"center":{"lat":35.7002,"lon":51.3890},"tags":{"highway":"primary","maxspeed":"70","name":"Valiasr"}}
              ]
            }
        """.trimIndent()
        val snap = RoadHazardEngine.parseOverpassJson(sampleJson)
        assertEquals(2, snap.hazards.size)
        assertEquals(1, snap.speedSegments.size)

        val eval = RoadHazardEngine.evaluateProximity(35.7000, 51.3890, snap)
        assertEquals(70, eval.roadSpeedLimitKmh)
        assertNotNull(eval.nearestHazard)
        assertEquals("camera", eval.nearestHazard?.type)
        assertTrue(eval.nearestHazardDistM in 80..150)
    }

    @Test
    fun offlineTileMath_calculatesValidTileBoundsAndCounts() {
        val (x, y) = OfflineTileMath.latLonToTile(35.6892, 51.3890, 12)
        assertTrue("Tehran z12 tile X in 2600..2650, got $x", x in 2600..2650)
        assertTrue("Tehran z12 tile Y in 1600..1650, got $y", y in 1600..1650)

        val presets = OfflineTileMath.defaultIranPresets()
        assertTrue(presets.size >= 6)
        presets.forEach { preset ->
            val count = OfflineTileMath.countTiles(preset)
            assertTrue("Preset ${preset.id} must have reasonable tile count, got $count", count in 20..5000)
        }
        val localArea = OfflineTileMath.buildCurrentAreaPreset(35.6892, 51.3890)
        assertTrue(OfflineTileMath.countTiles(localArea) in 50..2500)
    }

    @Test
    fun carPlayModes_removedAirPlaySimulatorAndAddedArsinCarPlay() {
        val ids = CarPlayMode.entries.map { it.id }.toSet()
        assertFalse("Simulated AirPlay must be removed", "aircast" in ids)
        assertTrue("ArsinCarPlay companion must exist", "arsin_carplay" in ids)
        assertTrue("Native chip mode must exist", "native" in ids)
        assertTrue("Carlinkit USB mode must exist", "carlinkit" in ids)
        assertTrue("Miracast mode must exist", "miracast" in ids)
        assertEquals(4, CarPlayMode.entries.size)
    }

    @Test
    fun dockSlotsAndCustomMaintenance_defaultsAreValid() {
        val dock = defaultDockSlots()
        assertEquals(6, dock.size)
        assertTrue(dock.all { it.type == "builtin" && it.targetId.isNotBlank() })

        val custom = MaintenanceItem("c1", "Insurance", "بیمه شخص ثالث", 0, 0, "1405/06/01", true)
        assertTrue(custom.isCustom)
        assertEquals("1405/06/01", custom.dueDateLabel)
        assertEquals(AutoNightMode.SUNRISE_SUNSET_GPS, AutoNightMode.fromId("solar_gps"))
    }
}
