package io.github.fralaltro_ai.appieno.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import io.github.fralaltro_ai.appieno.domain.model.FuelCategory
import io.github.fralaltro_ai.appieno.domain.model.FuelPrice
import io.github.fralaltro_ai.appieno.domain.model.Station

@Entity(
    tableName = "stations",
    indices = [
        Index(value = ["lat", "lon"]),
        Index(value = ["comune"]),
        Index(value = ["provincia"]),
        Index(value = ["bandiera"])
    ]
)
data class StationEntity(
    @PrimaryKey val idImpianto: Long,
    val gestore: String,
    val bandiera: String,
    val tipoImpianto: String,
    val nomeImpianto: String,
    val indirizzo: String,
    val comune: String,
    val provincia: String,
    val lat: Double,
    val lon: Double,
    val isWhitePump: Boolean
)

@Entity(
    tableName = "fuel_prices",
    indices = [
        Index(value = ["idImpianto"]),
        Index(value = ["fuelCategory", "isSpecial", "price"])
    ]
)
data class FuelPriceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val idImpianto: Long,
    val descCarburante: String,
    val fuelCategory: String,
    val isSpecial: Boolean,
    val price: Double,
    val isSelf: Boolean,
    val updatedAtMillis: Long
)

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val idImpianto: Long,
    val addedAtMillis: Long
)

@Entity(tableName = "sync_metadata")
data class SyncMetadataEntity(
    @PrimaryKey val id: Int = 1,
    val extractionDate: String?,
    val syncedAtMillis: Long,
    val anagraficaEtag: String?,
    val anagraficaLastModified: String?,
    val prezziEtag: String?,
    val prezziLastModified: String?,
    val stationCount: Int,
    val priceCount: Int
)

fun Station.toEntity(): StationEntity = StationEntity(
    idImpianto = idImpianto,
    gestore = gestore,
    bandiera = bandiera,
    tipoImpianto = tipoImpianto,
    nomeImpianto = nomeImpianto,
    indirizzo = indirizzo,
    comune = comune,
    provincia = provincia,
    lat = lat,
    lon = lon,
    isWhitePump = isWhitePump
)

fun StationEntity.toDomain(): Station = Station(
    idImpianto = idImpianto,
    gestore = gestore,
    bandiera = bandiera,
    tipoImpianto = tipoImpianto,
    nomeImpianto = nomeImpianto,
    indirizzo = indirizzo,
    comune = comune,
    provincia = provincia,
    lat = lat,
    lon = lon,
    isWhitePump = isWhitePump
)

fun FuelPrice.toEntity(): FuelPriceEntity = FuelPriceEntity(
    idImpianto = idImpianto,
    descCarburante = descCarburante,
    fuelCategory = fuelCategory.name,
    isSpecial = isSpecial,
    price = price,
    isSelf = isSelf,
    updatedAtMillis = updatedAtMillis
)

fun FuelPriceEntity.toDomain(): FuelPrice = FuelPrice(
    idImpianto = idImpianto,
    descCarburante = descCarburante,
    fuelCategory = FuelCategory.entries.firstOrNull { it.name == fuelCategory } ?: FuelCategory.ALTRO,
    isSpecial = isSpecial,
    price = price,
    isSelf = isSelf,
    updatedAtMillis = updatedAtMillis
)
