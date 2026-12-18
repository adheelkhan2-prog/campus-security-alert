package com.safecampus.dut.data.model

import com.safecampus.dut.util.Geo
import com.safecampus.dut.util.LatLng

data class Campus(val name: String, val city: String, val center: LatLng, val radiusMeters: Int)

/**
 * DUT's campuses. Coordinates are approximate campus centres, used to work out which campus the user
 * is on and which alerts are near them. Adjust them here if a campus boundary needs to be more exact.
 */
object Campuses {
    val all = listOf(
        Campus("Steve Biko Campus", "Durban", LatLng(-29.8536, 31.0063), 450),
        Campus("Ritson Campus", "Durban", LatLng(-29.8562, 31.0087), 350),
        Campus("ML Sultan Campus", "Durban", LatLng(-29.8577, 31.0119), 400),
        Campus("City Campus", "Durban", LatLng(-29.8584, 31.0237), 300),
        Campus("Brickfield Campus", "Durban", LatLng(-29.8436, 31.0049), 300),
        Campus("Indumiso Campus", "Pietermaritzburg", LatLng(-29.6224, 30.3393), 500),
        Campus("Riverside Campus", "Pietermaritzburg", LatLng(-29.5774, 30.3716), 400),
    )

    val names: List<String> = all.map { it.name }

    fun byName(name: String?): Campus? = all.firstOrNull { it.name.equals(name, ignoreCase = true) }

    /** The campus the point is on (within its radius), or null when off campus. */
    fun containing(p: LatLng): Campus? =
        all.filter { Geo.distanceMeters(p, it.center) <= it.radiusMeters }
            .minByOrNull { Geo.distanceMeters(p, it.center) }

    fun nearest(p: LatLng): Pair<Campus, Double> =
        all.map { it to Geo.distanceMeters(p, it.center) }.minBy { it.second }
}
