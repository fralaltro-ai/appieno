package io.github.fralaltro_ai.appieno.data.parser

import io.github.fralaltro_ai.appieno.domain.model.FuelCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FuelNormalizerTest {
    @Test
    fun `standard fuels are normalized with isSpecial false`() {
        assertEquals(NormalizedFuel(FuelCategory.BENZINA, false), FuelNormalizer.normalize("Benzina"))
        assertEquals(NormalizedFuel(FuelCategory.GASOLIO, false), FuelNormalizer.normalize("Gasolio"))
        assertEquals(NormalizedFuel(FuelCategory.GPL, false), FuelNormalizer.normalize("GPL"))
        assertEquals(NormalizedFuel(FuelCategory.METANO, false), FuelNormalizer.normalize("Metano"))
    }

    @Test
    fun `special fuels are normalized with isSpecial true`() {
        val specials = listOf(
            "Benzina speciale" to FuelCategory.BENZINA,
            "Blue Super" to FuelCategory.BENZINA,
            "V-Power" to FuelCategory.BENZINA,
            "Blue Diesel" to FuelCategory.GASOLIO,
            "Hi-Q Diesel" to FuelCategory.GASOLIO,
            "Excellium Diesel" to FuelCategory.GASOLIO,
            "Gasolio Alpino" to FuelCategory.GASOLIO,
            "Gasolio Artico" to FuelCategory.GASOLIO,
            "HVO" to FuelCategory.GASOLIO,
            "L-GNC" to FuelCategory.METANO,
            "GNL" to FuelCategory.METANO
        )
        specials.forEach { (raw, expectedCat) ->
            val result = FuelNormalizer.normalize(raw)
            assertEquals("Category mismatch for $raw", expectedCat, result.category)
            assertTrue("Expected isSpecial=true for $raw", result.isSpecial)
        }
    }

    @Test
    fun `unknown fuel maps to ALTRO`() {
        val result = FuelNormalizer.normalize("AdBlue")
        assertEquals(FuelCategory.ALTRO, result.category)
        assertFalse(result.isSpecial)
    }

    @Test
    fun `white pump detection`() {
        assertTrue(FuelNormalizer.isWhitePump("Pompe Bianche"))
        assertTrue(FuelNormalizer.isWhitePump(""))
        assertTrue(FuelNormalizer.isWhitePump("Indipendente"))
        assertFalse(FuelNormalizer.isWhitePump("Eni"))
        assertFalse(FuelNormalizer.isWhitePump("IP"))
    }
}
