package io.github.fralaltro_ai.appieno.data.parser

import io.github.fralaltro_ai.appieno.domain.model.FuelPrice
import io.github.fralaltro_ai.appieno.domain.model.Station
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.CodingErrorAction
import java.nio.charset.StandardCharsets
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

data class StationParseResult(
    val extractionDate: String?,
    val validCount: Int,
    val skippedCount: Int
)

data class PriceParseResult(
    val extractionDate: String?,
    val validCount: Int,
    val skippedCount: Int
)

object MimitCsvParser {
    private const val MIN_LAT = 35.0
    private const val MAX_LAT = 47.5
    private const val MIN_LON = 6.0
    private const val MAX_LON = 19.0

    private const val MIN_PRICE = 0.1
    private const val MAX_PRICE = 5.0

    private val ROME_ZONE: ZoneId = ZoneId.of("Europe/Rome")
    private val DATE_TIME_FORMATTER: DateTimeFormatter =
        DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")
    private val EXTRACTION_DATE_REGEX =
        Regex("""(\d{4}-\d{2}-\d{2}|\d{2}/\d{2}/\d{4})""")

    fun parseStationsStreaming(
        inputStream: InputStream,
        batchSize: Int = 500,
        onBatch: (List<Station>) -> Unit
    ): StationParseResult {
        val batch = ArrayList<Station>(batchSize)
        var extractionDate: String? = null
        var delimiter: Char? = null
        var validCount = 0
        var skippedCount = 0

        forEachLine(inputStream) { rawLine ->
            val line = stripBom(rawLine).trim()
            if (line.isEmpty()) return@forEachLine

            if (extractionDate == null && line.contains("estrazione", ignoreCase = true)) {
                extractionDate = extractDateFromMetadata(line)
                return@forEachLine
            }

            if (delimiter == null) {
                if (line.startsWith("idImpianto", ignoreCase = true)) {
                    delimiter = detectDelimiter(line)
                    return@forEachLine
                }
                // Fallback if metadata line had a different phrasing
                val detected = detectDelimiter(line)
                if (line.count { it == detected } >= 8) {
                    val firstToken = line.substringBefore(detected).trim()
                    if (firstToken.toLongOrNull() != null) {
                        delimiter = detected
                    } else {
                        return@forEachLine
                    }
                } else {
                    return@forEachLine
                }
            }

            val sep = delimiter ?: ';'
            val station = parseStationLine(line, sep)
            if (station != null) {
                batch.add(station)
                validCount++
                if (batch.size >= batchSize) {
                    onBatch(batch.toList())
                    batch.clear()
                }
            } else {
                skippedCount++
            }
        }

        if (batch.isNotEmpty()) {
            onBatch(batch.toList())
        }

        return StationParseResult(
            extractionDate = extractionDate,
            validCount = validCount,
            skippedCount = skippedCount
        )
    }

    fun parsePricesStreaming(
        inputStream: InputStream,
        batchSize: Int = 1000,
        onBatch: (List<FuelPrice>) -> Unit
    ): PriceParseResult {
        val batch = ArrayList<FuelPrice>(batchSize)
        var extractionDate: String? = null
        var delimiter: Char? = null
        var validCount = 0
        var skippedCount = 0

        forEachLine(inputStream) { rawLine ->
            val line = stripBom(rawLine).trim()
            if (line.isEmpty()) return@forEachLine

            if (extractionDate == null && line.contains("estrazione", ignoreCase = true)) {
                extractionDate = extractDateFromMetadata(line)
                return@forEachLine
            }

            if (delimiter == null) {
                if (line.startsWith("idImpianto", ignoreCase = true)) {
                    delimiter = detectDelimiter(line)
                    return@forEachLine
                }
                val detected = detectDelimiter(line)
                if (line.count { it == detected } >= 4) {
                    val firstToken = line.substringBefore(detected).trim()
                    if (firstToken.toLongOrNull() != null) {
                        delimiter = detected
                    } else {
                        return@forEachLine
                    }
                } else {
                    return@forEachLine
                }
            }

            val sep = delimiter ?: ';'
            val price = parsePriceLine(line, sep)
            if (price != null) {
                batch.add(price)
                validCount++
                if (batch.size >= batchSize) {
                    onBatch(batch.toList())
                    batch.clear()
                }
            } else {
                skippedCount++
            }
        }

        if (batch.isNotEmpty()) {
            onBatch(batch.toList())
        }

        return PriceParseResult(
            extractionDate = extractionDate,
            validCount = validCount,
            skippedCount = skippedCount
        )
    }

    internal fun detectDelimiter(headerLine: String): Char {
        val semicolons = headerLine.count { it == ';' }
        val pipes = headerLine.count { it == '|' }
        return if (pipes > semicolons) '|' else ';'
    }

    internal fun extractDateFromMetadata(line: String): String? {
        val match = EXTRACTION_DATE_REGEX.find(line) ?: return null
        return match.value
    }

    internal fun parseStationLine(line: String, delimiter: Char): Station? {
        val parts = line.split(delimiter)
        if (parts.size < 10) return null

        val idImpianto = parts[0].trim().toLongOrNull() ?: return null
        val gestore = parts[1].trim()
        val bandiera = parts[2].trim()
        val tipoImpianto = parts[3].trim()

        // Extra delimiters are not escaped. In the pipe format they always belong to the name
        // ("STOIL SIMPLE | gestori.prezzibenzina.it"), with semicolons to the address ("S.S. 1; km 10").
        val nameEnd = if (delimiter == '|') parts.size - 5 else 5
        val nomeImpianto = parts.subList(4, nameEnd).joinToString(delimiter.toString()).trim()
        val indirizzo = parts.subList(nameEnd, parts.size - 4).joinToString(delimiter.toString()).trim()

        val comune = parts[parts.size - 4].trim()
        val provincia = parts[parts.size - 3].trim()
        val latStr = parts[parts.size - 2].trim()
        val lonStr = parts[parts.size - 1].trim()

        val lat = parseCoordinate(latStr) ?: return null
        val lon = parseCoordinate(lonStr) ?: return null

        if (lat !in MIN_LAT..MAX_LAT || lon !in MIN_LON..MAX_LON) {
            return null
        }

        val station = Station(
            idImpianto = idImpianto,
            gestore = gestore,
            bandiera = bandiera.ifBlank { "Pompe Bianche" },
            tipoImpianto = tipoImpianto.ifBlank { "Stradale" },
            nomeImpianto = nomeImpianto,
            indirizzo = indirizzo,
            comune = comune,
            provincia = provincia,
            lat = lat,
            lon = lon,
            isWhitePump = FuelNormalizer.isWhitePump(bandiera)
        )
        return StationCorrections.apply(station)
    }

    internal fun parsePriceLine(line: String, delimiter: Char): FuelPrice? {
        val parts = line.split(delimiter)
        if (parts.size < 5) return null

        val idImpianto = parts[0].trim().toLongOrNull() ?: return null
        val descCarburante = parts[1].trim()
        if (descCarburante.isEmpty()) return null

        val price = parts[2].trim().replace(',', '.').toDoubleOrNull() ?: return null
        if (price <= MIN_PRICE || price > MAX_PRICE || !price.isFinite()) return null

        val isSelf = when (parts[3].trim()) {
            "1" -> true
            "0" -> false
            else -> return null
        }

        val updatedAtMillis = parseDateTimeMillis(parts[4].trim()) ?: 0L
        val normalized = FuelNormalizer.normalize(descCarburante)

        return FuelPrice(
            idImpianto = idImpianto,
            descCarburante = descCarburante,
            fuelCategory = normalized.category,
            isSpecial = normalized.isSpecial,
            price = price,
            isSelf = isSelf,
            updatedAtMillis = updatedAtMillis
        )
    }

    internal fun parseCoordinate(raw: String): Double? {
        if (raw.isBlank() || raw.equals("NULL", ignoreCase = true)) return null
        val value = raw.replace(',', '.').toDoubleOrNull() ?: return null
        return if (value.isFinite()) value else null
    }

    internal fun parseDateTimeMillis(raw: String): Long? {
        if (raw.isBlank()) return null
        return try {
            val ldt = LocalDateTime.parse(raw, DATE_TIME_FORMATTER)
            ldt.atZone(ROME_ZONE).toInstant().toEpochMilli()
        } catch (_: DateTimeParseException) {
            null
        }
    }

    private fun stripBom(line: String): String =
        if (line.isNotEmpty() && line[0] == '\uFEFF') line.substring(1) else line

    /**
     * Reads input byte-by-byte into line buffers so UTF-8 decoding errors fall back
     * cleanly to ISO-8859-1 per line without buffering the entire file in memory.
     */
    private fun forEachLine(inputStream: InputStream, action: (String) -> Unit) {
        val buffered = BufferedInputStream(inputStream, 16 * 1024)
        val lineBytes = ByteArrayOutputStream(256)
        val readBuf = ByteArray(16 * 1024)
        var bytesRead: Int

        while (buffered.read(readBuf).also { bytesRead = it } != -1) {
            for (i in 0 until bytesRead) {
                val b = readBuf[i]
                if (b == '\n'.code.toByte()) {
                    action(decodeLine(lineBytes.toByteArray()))
                    lineBytes.reset()
                } else if (b != '\r'.code.toByte()) {
                    lineBytes.write(b.toInt())
                }
            }
        }

        if (lineBytes.size() > 0) {
            action(decodeLine(lineBytes.toByteArray()))
        }
    }

    private fun decodeLine(bytes: ByteArray): String {
        val utf8Decoder = StandardCharsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
        return try {
            utf8Decoder.decode(ByteBuffer.wrap(bytes)).toString()
        } catch (_: CharacterCodingException) {
            String(bytes, StandardCharsets.ISO_8859_1)
        }
    }
}
