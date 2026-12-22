package com.example

import com.example.data.AstralCalculator
import com.example.data.LocationPresets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.TimeZone

class ExampleUnitTest {

    @Test
    fun testSolarMilestonesChronologicalOrder() {
        val gmt = TimeZone.getTimeZone("Europe/London")
        // Spring equinox reference instant (March 20, 2026 12:00 UTC)
        val timestamp = 1774008000000L

        val m = AstralCalculator.computeMilestones(
            latitude = LocationPresets.GREENWICH.latitude,
            longitude = LocationPresets.GREENWICH.longitude,
            timestampMillis = timestamp,
            timeZone = gmt
        )

        assertTrue("Sunrise start must precede sunrise end", m.sunriseStartMillis < m.sunriseEndMillis)
        assertTrue("Sunrise end must precede morning golden hour end", m.sunriseEndMillis < m.morningGoldenHourEnd)
        assertTrue("Morning golden hour must precede solar noon", m.morningGoldenHourEnd < m.solarNoonMillis)
        assertTrue("Solar noon must precede evening golden hour start", m.solarNoonMillis < m.eveningGoldenHourStart)
        assertTrue("Evening golden hour must precede sunset start", m.eveningGoldenHourStart < m.sunsetStartMillis)
        assertTrue("Sunset start must precede sunset end", m.sunsetStartMillis < m.sunsetEndMillis)
        assertTrue("Sunset end must precede astronomical night", m.sunsetEndMillis < m.nightStartMillis)
    }

    @Test
    fun testAstralTimeResetsToZeroAtSunrise() {
        val gmt = TimeZone.getTimeZone("Europe/London")
        val timestamp = 1774008000000L

        val milestones = AstralCalculator.computeMilestones(
            latitude = LocationPresets.GREENWICH.latitude,
            longitude = LocationPresets.GREENWICH.longitude,
            timestampMillis = timestamp,
            timeZone = gmt
        )

        val astralAtRise = AstralCalculator.computeAstralTime(
            currentTimeMillis = milestones.sunriseStartMillis,
            nanoOffset = 0L,
            milestones = milestones,
            timeZone = gmt
        )

        assertEquals(0, astralAtRise.hours)
        assertEquals(0, astralAtRise.minutes)
        assertEquals(0, astralAtRise.seconds)
        assertEquals("Sunrise Starts", astralAtRise.currentPhaseName)
    }

    @Test
    fun testCoordinateFormattingRespectsHemispheres() {
        val southEast = LocationPresets.SYDNEY.formattedCoordinates()
        assertTrue(southEast.contains("S"))
        assertTrue(southEast.contains("E"))

        val northWest = LocationPresets.NEW_YORK.formattedCoordinates()
        assertTrue(northWest.contains("N"))
        assertTrue(northWest.contains("W"))
    }
}
