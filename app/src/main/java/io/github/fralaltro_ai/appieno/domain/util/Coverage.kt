package io.github.fralaltro_ai.appieno.domain.util

/** Where the prices exist and how far the map goes: the only place to change to cover other countries. */
object Coverage {
    val ITALY = BoundingBox(minLat = 35.4, maxLat = 47.1, minLon = 6.6, maxLon = 18.6)

    /**
     * Limits of the map centre, not of what is in view. About 110 km past the borders, so that
     * places such as Ventimiglia, Trieste or Lampedusa can be centred with room around them.
     */
    val MAP_CENTER = BoundingBox(minLat = 34.4, maxLat = 48.1, minLon = 5.1, maxLon = 20.1)
}
