package io.github.fralaltro_ai.appieno.data.parser

import io.github.fralaltro_ai.appieno.domain.model.FuelCategory
import java.util.Locale

data class NormalizedFuel(
    val category: FuelCategory,
    val isSpecial: Boolean
)

object FuelNormalizer {
    private val SPECIAL_KEYWORDS = listOf(
        "special",
        "blue super",
        "bluesuper",
        "v-power",
        "vpower",
        "blue diesel",
        "bluediesel",
        "hi-q",
        "hiq",
        "excellium",
        "alpino",
        "artico",
        "hvo",
        "l-gnc",
        "lgnc",
        "gnl",
        "supreme",
        "optima",
        "excel",
        "evoluzione",
        "evolution",
        "plus",
        "tech",
        "premium",
        "eco+",
        "e-diesel",
        "s-diesel",
        "wr100",
        "100 ottani",
        "98 ottani",
        "gpl+"
    )

    fun normalize(rawDescription: String): NormalizedFuel {
        val clean = rawDescription.trim().lowercase(Locale.ROOT)
        if (clean.isEmpty()) return NormalizedFuel(FuelCategory.ALTRO, false)

        val category = when {
            clean == "gpl" || clean.startsWith("gpl ") || clean.contains("gpl+") -> FuelCategory.GPL
            clean.contains("metano") || clean.contains("l-gnc") || clean.contains("lgnc") ||
                clean == "gnl" || clean.contains(" gnl") || clean.contains("cng") ||
                clean.contains("biometano") -> FuelCategory.METANO
            clean.contains("gasolio") || clean.contains("diesel") || clean.contains("hvo") ||
                clean.contains("btl") -> FuelCategory.GASOLIO
            clean.contains("benzina") || clean.contains("blue super") || clean.contains("bluesuper") ||
                clean.contains("v-power") || clean.contains("wr100") || clean.contains("ottani") ||
                clean.contains("e10") || clean.contains("e5") || clean.contains("supreme") -> FuelCategory.BENZINA
            else -> FuelCategory.ALTRO
        }

        val isExactStandard = when (category) {
            FuelCategory.BENZINA -> clean == "benzina"
            FuelCategory.GASOLIO -> clean == "gasolio"
            FuelCategory.GPL -> clean == "gpl"
            FuelCategory.METANO -> clean == "metano"
            FuelCategory.ALTRO -> false
        }

        val isSpecial = when {
            isExactStandard -> false
            category == FuelCategory.ALTRO -> false
            SPECIAL_KEYWORDS.any { clean.contains(it) } -> true
            else -> true
        }

        return NormalizedFuel(category = category, isSpecial = isSpecial)
    }

    fun isWhitePump(brand: String): Boolean {
        val clean = brand.trim().lowercase(Locale.ROOT)
        return clean.isEmpty() ||
            clean == "pompe bianche" ||
            clean == "pompa bianca" ||
            clean == "indipendente" ||
            clean == "no logo" ||
            clean == "nologo" ||
            clean == "generica"
    }
}
