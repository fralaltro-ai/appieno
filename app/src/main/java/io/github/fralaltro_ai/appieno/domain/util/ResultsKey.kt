package io.github.fralaltro_ai.appieno.domain.util

import io.github.fralaltro_ai.appieno.domain.model.ActiveRoute
import io.github.fralaltro_ai.appieno.domain.model.UserPreferences

/**
 * Key of everything that changes which stations are listed, or their order. The list goes back to
 * the top when it changes. Favorites and price syncs are deliberately left out.
 */
fun resultsKey(prefs: UserPreferences, centerLat: Double, centerLon: Double, route: ActiveRoute?): String =
    listOf(
        prefs.activeFuel,
        prefs.includeSpecialFuels,
        prefs.serviceFilter,
        prefs.radiusKm,
        prefs.roadTypeFilter,
        prefs.selectedBrands.sorted(),
        prefs.whitePumpsOnly,
        prefs.freshnessFilter,
        prefs.maxPrice,
        prefs.sortMode,
        prefs.tankLiters,
        prefs.consumptionKmPerL,
        centerLat,
        centerLon,
        route?.let { listOf(it.corridorKm, it.points.size, it.points.firstOrNull(), it.points.lastOrNull()) }
    ).joinToString("|")
