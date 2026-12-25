package io.github.fralaltro_ai.appieno.domain.util

object ConvenienceCalculator {
    private const val ROAD_FACTOR = 1.25

    /**
     * Computes estimated total cost of refueling including round-trip detour:
     * price * liters + (distanceKm * 2 * 1.25 / consumptionKmPerL) * price
     */
    fun estimatedTotalCost(
        pricePerLiter: Double,
        liters: Int,
        distanceKm: Double,
        consumptionKmPerL: Double
    ): Double {
        val safeLiters = liters.coerceAtLeast(1)
        val safeConsumption = consumptionKmPerL.coerceAtLeast(1.0)
        val safeDistance = distanceKm.coerceAtLeast(0.0)
        val detourFuelLiters = (safeDistance * 2.0 * ROAD_FACTOR) / safeConsumption
        return (pricePerLiter * safeLiters) + (detourFuelLiters * pricePerLiter)
    }
}
