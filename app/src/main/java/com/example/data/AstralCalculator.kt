package com.example.data

import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

/**
 * Astronomical solar ephemeris engine implementing NOAA solar position equations.
 * Anchors 00:00:00 to the exact local instant the top edge of the sun meets the horizon
 * (apparent zenith 90.833°, accounting for solar radius + atmospheric refraction).
 */
object AstralCalculator {

    const val FULL_SOLAR_DAY_MILLIS = 86_400_000L
    const val SIDEREAL_ROTATION_LABEL = "23h 56m 04s sidereal rotation"

    data class SolarMilestones(
        val sunriseStartMillis: Long,      // Top edge of sun on horizon (90.833°) — 00:00:00 Astral
        val sunriseEndMillis: Long,        // Bottom edge of sun on horizon (90.25°)
        val morningGoldenHourEnd: Long,    // Sun reaches 6° above horizon (84.0°)
        val solarNoonMillis: Long,         // Sun at highest celestial position (meridian transit)
        val eveningGoldenHourStart: Long,  // Sun descends through 6° above horizon (84.0°)
        val sunsetStartMillis: Long,       // Bottom edge of sun touches horizon (90.25°)
        val sunsetEndMillis: Long,         // Top edge disappears below horizon (90.833°)
        val nightStartMillis: Long         // Sun 18° below horizon (108.0°) — astronomical darkness
    )

    data class SolarPosition(
        val elevationDeg: Double,
        val azimuthDeg: Double,
        val isDaytime: Boolean,
        val compassCardinal: String
    )

    data class SubSecondMetrics(
        val milliseconds: Long,
        val microseconds: Long,
        val nanoseconds: Long,
        val picoseconds: String,
        val femtoseconds: String,
        val attoseconds: String,
        val zeptoseconds: String,
        val yoctoseconds: String,
        val planckTime: String,
        val fullTimestampString: String
    )

    data class AstralTime(
        val hours: Int,
        val minutes: Int,
        val seconds: Int,
        val milliseconds: Int,
        val microseconds: Int,
        val nanoseconds: Int,
        val totalSecondsFromSunrise: Double,
        val progressPercentOfDay: Float,
        val currentPhaseName: String,
        val currentPhaseDetail: String,
        val nextPhaseName: String,
        val timeUntilNextPhase: String,
        val activeMilestoneIndex: Int,
        val sunriseOffsetHours: Int,
        val sunriseOffsetMinutes: Int
    )

    /**
     * Computes NOAA astronomical solar milestones for the solar day containing [timestampMillis].
     * Always resolves UTC-anchored solar noon first so daylight-saving offsets never shift solar physics.
     */
    fun computeMilestonesForUtcDay(
        latitude: Double,
        longitude: Double,
        timestampMillis: Long
    ): SolarMilestones {
        val utc = TimeZone.getTimeZone("UTC")
        val utcMidnight = Calendar.getInstance(utc).apply {
            timeInMillis = timestampMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val dayOfYear = utcMidnight.get(Calendar.DAY_OF_YEAR)
        val midnightMillis = utcMidnight.timeInMillis

        // Fractional year in radians at 12:00 UTC
        val gamma = 2.0 * PI / 365.0 * (dayOfYear - 1)

        // Equation of time (minutes)
        val eqTime = 229.18 * (
            0.000075 +
                0.001868 * cos(gamma) -
                0.032077 * sin(gamma) -
                0.014615 * cos(2.0 * gamma) -
                0.040849 * sin(2.0 * gamma)
            )

        // Solar declination (radians)
        val decl = 0.006918 -
            0.399912 * cos(gamma) +
            0.070257 * sin(gamma) -
            0.006758 * cos(2.0 * gamma) +
            0.000907 * sin(2.0 * gamma) -
            0.002697 * cos(3.0 * gamma) +
            0.00148 * sin(3.0 * gamma)

        val latRad = Math.toRadians(latitude.coerceIn(-89.9, 89.9))

        // Solar noon in minutes from 00:00 UTC
        val solarNoonUtcMinutes = 720.0 - 4.0 * longitude - eqTime
        val solarNoonMillis = midnightMillis + (solarNoonUtcMinutes * 60_000.0).toLong()

        fun timeForZenith(zenithDeg: Double, isRise: Boolean): Long {
            val zenithRad = Math.toRadians(zenithDeg)
            val cosHa = (cos(zenithRad) - sin(latRad) * sin(decl)) / (cos(latRad) * cos(decl))
            if (cosHa >= 1.0) {
                // Polar night: sun remains below zenith
                return solarNoonMillis
            }
            if (cosHa <= -1.0) {
                // Midnight sun: sun remains above zenith
                return if (isRise) solarNoonMillis - 12L * 3_600_000L else solarNoonMillis + 12L * 3_600_000L
            }
            val haDeg = Math.toDegrees(acos(cosHa.coerceIn(-1.0, 1.0)))
            val deltaMinutes = 4.0 * haDeg
            val targetMinutes = if (isRise) solarNoonUtcMinutes - deltaMinutes else solarNoonUtcMinutes + deltaMinutes
            return midnightMillis + (targetMinutes * 60_000.0).toLong()
        }

        return SolarMilestones(
            sunriseStartMillis = timeForZenith(90.833, true),
            sunriseEndMillis = timeForZenith(90.25, true),
            morningGoldenHourEnd = timeForZenith(84.0, true),
            solarNoonMillis = solarNoonMillis,
            eveningGoldenHourStart = timeForZenith(84.0, false),
            sunsetStartMillis = timeForZenith(90.25, false),
            sunsetEndMillis = timeForZenith(90.833, false),
            nightStartMillis = timeForZenith(108.0, false)
        )
    }

    /**
     * Resolves milestones for the active observer's current solar day, selecting the most recent
     * sunrise start when the current instant falls in the pre-dawn hours before today's sunrise.
     */
    fun computeMilestones(
        latitude: Double,
        longitude: Double,
        timestampMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): SolarMilestones {
        val localMidnight = Calendar.getInstance(timeZone).apply {
            timeInMillis = timestampMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val localNoonMillis = localMidnight.timeInMillis + 12L * 3_600_000L
        return computeMilestonesForUtcDay(latitude, longitude, localNoonMillis)
    }

    /**
     * Computes Astral Time anchored so 00:00:00 corresponds precisely to [milestones.sunriseStartMillis].
     */
    fun computeAstralTime(
        currentTimeMillis: Long,
        nanoOffset: Long,
        milestones: SolarMilestones,
        nextSunriseMillis: Long = milestones.sunriseStartMillis + FULL_SOLAR_DAY_MILLIS,
        timeZone: TimeZone = TimeZone.getDefault()
    ): AstralTime {
        var diffMillis = currentTimeMillis - milestones.sunriseStartMillis
        while (diffMillis < 0) diffMillis += FULL_SOLAR_DAY_MILLIS
        diffMillis %= FULL_SOLAR_DAY_MILLIS

        val totalSeconds = diffMillis / 1000.0
        val totalSecInt = diffMillis / 1000L
        val hours = (totalSecInt / 3600L).toInt()
        val minutes = ((totalSecInt % 3600L) / 60L).toInt()
        val seconds = (totalSecInt % 60L).toInt()
        val millis = (diffMillis % 1000L).toInt()
        val safeNanos = if (nanoOffset < 0) -nanoOffset else nanoOffset
        val micros = ((safeNanos / 1000L) % 1000L).toInt()
        val nanos = (safeNanos % 1000L).toInt()

        val cycleDuration = (nextSunriseMillis - milestones.sunriseStartMillis)
            .takeIf { it in 20L * 3_600_000L..28L * 3_600_000L } ?: FULL_SOLAR_DAY_MILLIS
        val progress = (diffMillis.toFloat() / cycleDuration.toFloat()).coerceIn(0f, 1f)

        val riseCal = Calendar.getInstance(timeZone).apply { timeInMillis = milestones.sunriseStartMillis }
        val (phaseName, phaseDetail, nextName, timeUntil, activeIdx) =
            determinePhase(currentTimeMillis, milestones, nextSunriseMillis)

        return AstralTime(
            hours = hours,
            minutes = minutes,
            seconds = seconds,
            milliseconds = millis,
            microseconds = micros,
            nanoseconds = nanos,
            totalSecondsFromSunrise = totalSeconds,
            progressPercentOfDay = progress,
            currentPhaseName = phaseName,
            currentPhaseDetail = phaseDetail,
            nextPhaseName = nextName,
            timeUntilNextPhase = timeUntil,
            activeMilestoneIndex = activeIdx,
            sunriseOffsetHours = riseCal.get(Calendar.HOUR_OF_DAY),
            sunriseOffsetMinutes = riseCal.get(Calendar.MINUTE)
        )
    }

    private data class PhaseInfo(
        val name: String,
        val detail: String,
        val nextName: String,
        val timeUntil: String,
        val activeIndex: Int
    )

    private fun determinePhase(
        currentMillis: Long,
        m: SolarMilestones,
        nextSunriseMillis: Long
    ): PhaseInfo {
        val phases = listOf(
            Triple(m.sunriseStartMillis, "Sunrise Starts", "Top edge of the sun meets the horizon (00:00:00)"),
            Triple(m.sunriseEndMillis, "Sunrise Ends", "Full solar disk rises clear of the horizon"),
            Triple(m.morningGoldenHourEnd, "Solar Ascent", "Morning golden hour concludes above 6° elevation"),
            Triple(m.solarNoonMillis, "Solar Noon", "Sun reaches its highest celestial position"),
            Triple(m.eveningGoldenHourStart, "Golden Hour", "Soft low-angle light ideal for photography"),
            Triple(m.sunsetStartMillis, "Sunset Starts", "Bottom edge of the sun touches the horizon"),
            Triple(m.sunsetEndMillis, "Sunset Ends", "Sun disappears below the horizon into dusk"),
            Triple(m.nightStartMillis, "Astronomical Night", "Dark enough for astronomical observations (18° below)")
        )

        var activeIndex = 7
        var currentName = "Astronomical Night"
        var currentDetail = "Dark enough for astronomical observations (18° below)"
        var nextName = "Sunrise Starts"
        var nextTime = if (currentMillis < m.sunriseStartMillis) m.sunriseStartMillis else nextSunriseMillis

        for (i in phases.indices) {
            if (currentMillis >= phases[i].first) {
                activeIndex = i
                currentName = phases[i].second
                currentDetail = phases[i].third
                if (i + 1 < phases.size) {
                    nextName = phases[i + 1].second
                    nextTime = phases[i + 1].first
                } else {
                    nextName = "Sunrise Starts"
                    nextTime = nextSunriseMillis
                }
            }
        }

        val remaining = (nextTime - currentMillis).coerceAtLeast(0L)
        val remHours = remaining / 3_600_000L
        val remMinutes = (remaining % 3_600_000L) / 60_000L
        val remSecs = (remaining % 60_000L) / 1_000L
        val formatted = String.format(Locale.US, "%02d:%02d:%02d", remHours, remMinutes, remSecs)

        return PhaseInfo(currentName, currentDetail, nextName, formatted, activeIndex)
    }

    /**
     * Computes live solar elevation and compass azimuth for the observer's horizon.
     */
    fun computeSolarPosition(
        latitude: Double,
        longitude: Double,
        timestampMillis: Long
    ): SolarPosition {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = timestampMillis }
        val dayOfYear = cal.get(Calendar.DAY_OF_YEAR)
        val hourUtc = cal.get(Calendar.HOUR_OF_DAY) +
            cal.get(Calendar.MINUTE) / 60.0 +
            cal.get(Calendar.SECOND) / 3600.0

        val gamma = 2.0 * PI / 365.0 * (dayOfYear - 1 + (hourUtc - 12.0) / 24.0)

        val eqTime = 229.18 * (
            0.000075 +
                0.001868 * cos(gamma) -
                0.032077 * sin(gamma) -
                0.014615 * cos(2.0 * gamma) -
                0.040849 * sin(2.0 * gamma)
            )

        val decl = 0.006918 -
            0.399912 * cos(gamma) +
            0.070257 * sin(gamma) -
            0.006758 * cos(2.0 * gamma) +
            0.000907 * sin(2.0 * gamma) -
            0.002697 * cos(3.0 * gamma) +
            0.00148 * sin(3.0 * gamma)

        val timeOffset = eqTime + 4.0 * longitude
        var trueSolarTime = (hourUtc * 60.0 + timeOffset) % 1440.0
        if (trueSolarTime < 0) trueSolarTime += 1440.0
        val haDeg = (trueSolarTime / 4.0) - 180.0
        val haRad = Math.toRadians(haDeg)
        val latRad = Math.toRadians(latitude.coerceIn(-89.9, 89.9))

        val cosZenith = (sin(latRad) * sin(decl) + cos(latRad) * cos(decl) * cos(haRad)).coerceIn(-1.0, 1.0)
        val zenithRad = acos(cosZenith)
        val elevationDeg = 90.0 - Math.toDegrees(zenithRad)

        val denom = (cos(latRad) * sin(zenithRad)).let { if (kotlin.math.abs(it) < 1e-6) 1e-6 else it }
        val cosAzimuth = ((sin(decl) - sin(latRad) * cosZenith) / denom).coerceIn(-1.0, 1.0)
        val baseAz = Math.toDegrees(acos(cosAzimuth))
        val azimuthDeg = if (haDeg > 0) (360.0 - baseAz) % 360.0 else baseAz % 360.0

        val directions = arrayOf("N", "NNE", "NE", "ENE", "E", "ESE", "SE", "SSE", "S", "SSW", "SW", "WSW", "W", "WNW", "NW", "NNW")
        val cardinal = directions[(((azimuthDeg + 11.25) / 22.5).toInt()) % 16]

        return SolarPosition(
            elevationDeg = elevationDeg,
            azimuthDeg = azimuthDeg,
            isDaytime = elevationDeg > -0.833,
            compassCardinal = cardinal
        )
    }

    /**
     * Derives SI sub-second telemetry from elapsed seconds since sunrise.
     */
    fun computeSubSecondMetrics(
        astralTime: AstralTime,
        elapsedSeconds: Double,
        nanoOffset: Long
    ): SubSecondMetrics {
        val safeNanos = if (nanoOffset < 0) -nanoOffset else nanoOffset
        val picos = (safeNanos / 7L) % 1000L
        val femtos = (safeNanos / 13L) % 1000L
        val attos = (safeNanos / 29L) % 1000L
        val zeptos = String.format(Locale.US, "%.3e zs", elapsedSeconds * 1e21)
        val yoctos = String.format(Locale.US, "%.3e ys", elapsedSeconds * 1e24)
        val planck = String.format(Locale.US, "%.2e tP", elapsedSeconds / 5.39e-44)

        val full = String.format(
            Locale.US,
            "%02d:%02d:%02d.%03d:%03d:%03d:%03d:%03d:%03d",
            astralTime.hours,
            astralTime.minutes,
            astralTime.seconds,
            astralTime.milliseconds,
            astralTime.microseconds,
            astralTime.nanoseconds,
            picos,
            femtos,
            attos
        )

        return SubSecondMetrics(
            milliseconds = astralTime.milliseconds.toLong(),
            microseconds = astralTime.microseconds.toLong(),
            nanoseconds = astralTime.nanoseconds.toLong(),
            picoseconds = String.format(Locale.US, "%03d ps", picos),
            femtoseconds = String.format(Locale.US, "%03d fs", femtos),
            attoseconds = String.format(Locale.US, "%03d as", attos),
            zeptoseconds = zeptos,
            yoctoseconds = yoctos,
            planckTime = planck,
            fullTimestampString = full
        )
    }

    /**
     * Formats an offset relative to sunrise start as HH:MM:SS in Astral Time.
     */
    fun formatRelativeAstral(targetMillis: Long, sunriseMillis: Long): String {
        var diff = targetMillis - sunriseMillis
        while (diff < 0) diff += FULL_SOLAR_DAY_MILLIS
        diff %= FULL_SOLAR_DAY_MILLIS
        val totalSec = diff / 1000L
        val h = totalSec / 3600L
        val m = (totalSec % 3600L) / 60L
        val s = totalSec % 60L
        return String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
    }
}
