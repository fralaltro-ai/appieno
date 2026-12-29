package io.github.fralaltro_ai.appieno.data.parser

import io.github.fralaltro_ai.appieno.domain.model.FuelCategory
import io.github.fralaltro_ai.appieno.domain.model.FuelPrice
import io.github.fralaltro_ai.appieno.domain.model.Station
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.nio.charset.StandardCharsets

class MimitCsvParserTest {

    @Test
    fun `parse stations with semicolon delimiter, metadata, extra address separator and invalid rows`() {
        val csv = """
            Estrazione del 2026-12-23
            idImpianto;Gestore;Bandiera;Tipo Impianto;Nome Impianto;Indirizzo;Comune;Provincia;Latitudine;Longitudine
            1001;Mario Rossi;Eni;Stradale;Stazione Centro;Via Roma 12;Milano;MI;45.4642;9.1900
            1002;Luigi Bianchi;Pompe Bianche;Autostradale;Area Nord;S.S. 1; km 10;Roma;RM;41.9028;12.4964
            1003;Bad Coord;Q8;Stradale;Fuori Italia;Via Test;Parigi;FR;48.8566;2.3522
            1004;Null Coord;IP;Stradale;No GPS;Via Null;Napoli;NA;NULL;14.2681
            bad;Broken;IP;Stradale;No ID;Via Bad;Torino;TO;45.0703;7.6869
        """.trimIndent()

        val collected = mutableListOf<Station>()
        val result = MimitCsvParser.parseStationsStreaming(
            ByteArrayInputStream(csv.toByteArray(StandardCharsets.UTF_8))
        ) { collected.addAll(it) }

        assertEquals("2026-12-23", result.extractionDate)
        assertEquals(2, result.validCount)
        assertEquals(3, result.skippedCount)
        assertEquals(1001L, collected[0].idImpianto)
        assertFalse(collected[0].isWhitePump)
        assertEquals("S.S. 1; km 10", collected[1].indirizzo)
        assertTrue(collected[1].isWhitePump)
        assertTrue(collected[1].isHighway)
    }

    @Test
    fun `a known wrong position is corrected only while the ministry publishes it`() {
        fun suello(lat: String, lon: String) = MimitCsvParser.parseStationLine(
            "5947|IP SERVICES S.R.L.|Api-Ip|Stradale|SUELLO|SS 36 Valassina KM 41+650  23867|SUELLO|LC|$lat|$lon",
            '|'
        )!!

        val corrected = suello("45.773220", "9.287780")
        assertEquals(45.8115352, corrected.lat, 0.0)
        assertEquals(9.3169347, corrected.lon, 0.0)
        assertEquals("SS 36 Valassina KM 41+650  23867", corrected.indirizzo)

        val updatedByMinistry = suello("45.8116", "9.3170")
        assertEquals(45.8116, updatedByMinistry.lat, 0.0)
        assertEquals(9.3170, updatedByMinistry.lon, 0.0)
    }

    @Test
    fun `parse stations with pipe delimiter and ISO-8859-1 accented bytes`() {
        val csv = "Estrazione del 2026-12-20\n" +
            "idImpianto|Gestore|Bandiera|Tipo Impianto|Nome Impianto|Indirizzo|Comune|Provincia|Latitudine|Longitudine\n" +
            "2001|Caffè Rossi|Tamoil|Stradale|Località Forlì|Via Mazzini 5|Forlì|FC|44.2227|12.0407\n" +
            "2002|Stoil|Pompe Bianche|Stradale|STOIL SIMPLE | gestori.prezzibenzina.it|VIA MARENGO 3 15122|ALESSANDRIA|AL|44.9164|8.7012\n"

        val collected = mutableListOf<Station>()
        val result = MimitCsvParser.parseStationsStreaming(
            ByteArrayInputStream(csv.toByteArray(StandardCharsets.ISO_8859_1))
        ) { collected.addAll(it) }

        assertEquals("2026-12-20", result.extractionDate)
        assertEquals(2, result.validCount)
        assertEquals("Forlì", collected[0].comune)
        assertEquals("Caffè Rossi", collected[0].gestore)
        assertEquals("STOIL SIMPLE | gestori.prezzibenzina.it", collected[1].nomeImpianto)
        assertEquals("VIA MARENGO 3 15122", collected[1].indirizzo)
    }

    @Test
    fun `parse prices handles semicolon, pipe, specials, anomalous prices and dates`() {
        val csv = """
            Estrazione del 2026-12-23
            idImpianto|descCarburante|prezzo|isSelf|dtComu
            1001|Benzina|1.749|1|23/12/2026 08:00:00
            1001|GPL|0,689|0|22/12/2026 09:30:00
            1001|Gasolio Alpino|1.899|1|21/12/2026 07:15:00
            1001|Benzina|0.05|1|23/12/2026 08:00:00
            1001|Gasolio|9.999|1|23/12/2026 08:00:00
            1001|Metano|1.399|9|23/12/2026 08:00:00
        """.trimIndent()

        val collected = mutableListOf<FuelPrice>()
        val result = MimitCsvParser.parsePricesStreaming(
            ByteArrayInputStream(csv.toByteArray(StandardCharsets.UTF_8))
        ) { collected.addAll(it) }

        assertEquals("2026-12-23", result.extractionDate)
        assertEquals(3, result.validCount)
        assertEquals(3, result.skippedCount)

        assertEquals(FuelCategory.BENZINA, collected[0].fuelCategory)
        assertFalse(collected[0].isSpecial)
        assertTrue(collected[0].isSelf)
        assertEquals(1.749, collected[0].price, 0.0001)
        assertTrue(collected[0].updatedAtMillis > 0L)

        assertEquals(FuelCategory.GPL, collected[1].fuelCategory)
        assertFalse(collected[1].isSelf)
        assertEquals(0.689, collected[1].price, 0.0001)

        assertEquals(FuelCategory.GASOLIO, collected[2].fuelCategory)
        assertTrue(collected[2].isSpecial)
    }
}
