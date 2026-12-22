package com.example.data

import java.util.Locale
import kotlin.math.abs

data class LocationCoordinate(
    val name: String,
    val region: String,
    val latitude: Double,
    val longitude: Double,
    val timeZoneId: String = "UTC",
    val isDeviceGps: Boolean = false
) {
    fun formattedCoordinates(): String {
        val latDir = if (latitude >= 0.0) "N" else "S"
        val lonDir = if (longitude >= 0.0) "E" else "W"
        return String.format(Locale.US, "%.4f° %s, %.4f° %s", abs(latitude), latDir, abs(longitude), lonDir)
    }
}

object LocationPresets {
    val GREENWICH = LocationCoordinate(
        name = "Royal Observatory Greenwich",
        region = "Prime Meridian",
        latitude = 51.4769,
        longitude = -0.0005,
        timeZoneId = "Europe/London"
    )

    val NEW_YORK = LocationCoordinate(
        name = "New York Meridian",
        region = "Eastern North America",
        latitude = 40.7128,
        longitude = -74.0060,
        timeZoneId = "America/New_York"
    )

    val TOKYO = LocationCoordinate(
        name = "Tokyo Horizon",
        region = "Eastern Asia",
        latitude = 35.6762,
        longitude = 139.6503,
        timeZoneId = "Asia/Tokyo"
    )

    val SYDNEY = LocationCoordinate(
        name = "Sydney Observatory",
        region = "Southern Hemisphere",
        latitude = -33.8594,
        longitude = 151.2047,
        timeZoneId = "Australia/Sydney"
    )

    val CAIRO = LocationCoordinate(
        name = "Cairo Horizon",
        region = "Northern Africa",
        latitude = 30.0444,
        longitude = 31.2357,
        timeZoneId = "Africa/Cairo"
    )

    val REYKJAVIK = LocationCoordinate(
        name = "Reykjavik",
        region = "Sub-Arctic Meridian",
        latitude = 64.1466,
        longitude = -21.9426,
        timeZoneId = "Atlantic/Reykjavik"
    )

    val DEFAULT_FALLBACK = GREENWICH

    val ALL_PRESETS = listOf(
        GREENWICH,
        NEW_YORK,
        TOKYO,
        SYDNEY,
        CAIRO,
        REYKJAVIK
    )
}
