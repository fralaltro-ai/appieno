package io.github.fralaltro_ai.appieno.data.parser

import io.github.fralaltro_ai.appieno.domain.model.Station

/**
 * Positions that are wrong in the ministry file, checked by hand one by one.
 * A correction holds only while the ministry publishes the same wrong coordinates: once it changes
 * them, its data wins again.
 */
internal object StationCorrections {
    private class Correction(val wrongLat: Double, val wrongLon: Double, val lat: Double, val lon: Double)

    private val BY_ID = mapOf(
        // IP Suello, SS 36 km 41+650: published 4.8 km away. Position from OpenStreetMap, node 228290667.
        5947L to Correction(wrongLat = 45.773220, wrongLon = 9.287780, lat = 45.8115352, lon = 9.3169347)
    )

    fun apply(station: Station): Station {
        val correction = BY_ID[station.idImpianto] ?: return station
        if (station.lat != correction.wrongLat || station.lon != correction.wrongLon) return station
        return station.copy(lat = correction.lat, lon = correction.lon)
    }
}
