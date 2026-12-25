package io.github.fralaltro_ai.appieno.domain.model

enum class FuelCategory(val label: String, val shortLabel: String) {
    BENZINA("Benzina", "BEN"),
    GASOLIO("Gasolio", "DIE"),
    GPL("GPL", "GPL"),
    METANO("Metano", "MET"),
    ALTRO("Altro", "ALT");

    companion object {
        val selectable: List<FuelCategory> = listOf(GPL, BENZINA, GASOLIO, METANO)
    }
}

enum class ServiceFilter(val label: String) {
    ALL("Tutti"),
    SELF_ONLY("Solo Self"),
    SERVED_ONLY("Solo Servito")
}

enum class RoadTypeFilter(val label: String) {
    ALL("Tutti"),
    STRADALE("Stradali"),
    AUTOSTRADALE("Autostradali")
}

enum class FreshnessFilter(val label: String, val maxAgeDays: Int?) {
    ALL("Tutti", null),
    LAST_3_DAYS("Ultimi 3 giorni", 3),
    LAST_7_DAYS("Ultimi 7 giorni", 7)
}

enum class SortMode(val label: String) {
    PRICE_ASC("Prezzo più basso"),
    DISTANCE_ASC("Più vicino"),
    CONVENIENCE_ASC("Convenienza reale"),
    UPDATED_DESC("Più recente")
}

enum class PriceTier {
    CHEAP,
    MEDIUM,
    EXPENSIVE
}
