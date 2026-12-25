package io.github.fralaltro_ai.appieno.domain.model

// User-facing labels live in ui/components/Labels.kt. DataStore persists these names: do not rename.

enum class FuelCategory {
    BENZINA,
    GASOLIO,
    GPL,
    METANO,
    ALTRO;

    companion object {
        val selectable: List<FuelCategory> = listOf(GPL, BENZINA, GASOLIO, METANO)
    }
}

enum class ServiceFilter { ALL, SELF_ONLY, SERVED_ONLY }

enum class RoadTypeFilter { ALL, STRADALE, AUTOSTRADALE }

enum class FreshnessFilter(val maxAgeDays: Int?) {
    ALL(null),
    LAST_3_DAYS(3),
    LAST_7_DAYS(7)
}

enum class SortMode { PRICE_ASC, DISTANCE_ASC, CONVENIENCE_ASC, UPDATED_DESC }

enum class PriceTier { CHEAP, MEDIUM, EXPENSIVE }

enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** Why a network request failed; the UI turns it into a translated sentence. */
enum class NetworkError { OFFLINE, BUSY, UNAVAILABLE, INVALID_RESPONSE, NO_ROUTE }
