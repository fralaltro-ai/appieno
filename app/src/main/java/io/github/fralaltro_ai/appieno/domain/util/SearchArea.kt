package io.github.fralaltro_ai.appieno.domain.util

/** Beyond this the map shows too many stations to compare: about the widest radius in the filters. */
const val MAX_SEARCH_DIAGONAL_KM = 150.0

private const val MOVED_KM = 0.4

/** Part of a side that can stick out before the area counts as wider: rounding is not a new search. */
private const val EDGE_TOLERANCE = 0.05

/**
 * Where the stations are searched: inside [box], or within the radius of the filters without it.
 * [label] is the name of the place searched by the user, gone as soon as another area replaces it.
 */
data class SearchArea(val lat: Double, val lon: Double, val box: BoundingBox? = null, val label: String? = null)

/** True when the map shows something that [searched] did not cover, so a new search makes sense. */
fun needsNewSearch(
    searched: SearchArea?,
    radiusKm: Double,
    centerLat: Double,
    centerLon: Double,
    visible: BoundingBox
): Boolean {
    if (searched == null) return true
    if (GeoMath.haversineKm(searched.lat, searched.lon, centerLat, centerLon) > MOVED_KM) return true
    val covered = searched.box ?: GeoMath.boundingBox(searched.lat, searched.lon, radiusKm)
    val latSlack = (visible.maxLat - visible.minLat) * EDGE_TOLERANCE
    val lonSlack = (visible.maxLon - visible.minLon) * EDGE_TOLERANCE
    return visible.minLat < covered.minLat - latSlack || visible.maxLat > covered.maxLat + latSlack ||
        visible.minLon < covered.minLon - lonSlack || visible.maxLon > covered.maxLon + lonSlack
}
