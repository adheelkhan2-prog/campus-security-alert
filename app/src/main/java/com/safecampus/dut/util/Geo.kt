package com.safecampus.dut.util

import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class LatLng(val latitude: Double, val longitude: Double)

object Geo {
    private const val EARTH_RADIUS_M = 6_371_000.0

    /** Great-circle distance in metres (haversine). */
    fun distanceMeters(a: LatLng, b: LatLng): Double {
        val dLat = Math.toRadians(b.latitude - a.latitude)
        val dLng = Math.toRadians(b.longitude - a.longitude)
        val h = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(a.latitude)) * cos(Math.toRadians(b.latitude)) * sin(dLng / 2).pow(2)
        return 2 * EARTH_RADIUS_M * asin(sqrt(h.coerceIn(0.0, 1.0)))
    }

    fun formatDistance(meters: Double): String = when {
        meters < 1000 -> "${meters.toInt()} m"
        meters < 10_000 -> String.format(java.util.Locale.ROOT, "%.1f km", meters / 1000)
        else -> "${(meters / 1000).toInt()} km"
    }

    fun mapsLink(p: LatLng): String =
        "https://maps.google.com/?q=${"%.6f".format(java.util.Locale.ROOT, p.latitude)},${"%.6f".format(java.util.Locale.ROOT, p.longitude)}"
}
