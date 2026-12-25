package io.github.fralaltro_ai.appieno.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

data class StationPriceRow(
    val idImpianto: Long,
    val gestore: String,
    val bandiera: String,
    val tipoImpianto: String,
    val nomeImpianto: String,
    val indirizzo: String,
    val comune: String,
    val provincia: String,
    val lat: Double,
    val lon: Double,
    val isWhitePump: Boolean,
    val descCarburante: String,
    val fuelCategory: String,
    val isSpecial: Boolean,
    val price: Double,
    val isSelf: Boolean,
    val updatedAtMillis: Long
)

@Dao
interface FuelDao {
    @Query("DELETE FROM stations")
    suspend fun clearStations()

    @Query("DELETE FROM fuel_prices")
    suspend fun clearPrices()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStations(stations: List<StationEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPrices(prices: List<FuelPriceEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSyncMetadata(metadata: SyncMetadataEntity)

    @Transaction
    suspend fun replaceDataset(
        stations: List<StationEntity>,
        prices: List<FuelPriceEntity>,
        metadata: SyncMetadataEntity
    ) {
        clearPrices()
        clearStations()
        stations.chunked(500).forEach { insertStations(it) }
        prices.chunked(1000).forEach { insertPrices(it) }
        upsertSyncMetadata(metadata)
    }

    @Query(
        """
        SELECT s.idImpianto, s.gestore, s.bandiera, s.tipoImpianto, s.nomeImpianto,
               s.indirizzo, s.comune, s.provincia, s.lat, s.lon, s.isWhitePump,
               p.descCarburante, p.fuelCategory, p.isSpecial, p.price, p.isSelf, p.updatedAtMillis
        FROM stations s
        INNER JOIN fuel_prices p ON s.idImpianto = p.idImpianto
        WHERE s.lat BETWEEN :minLat AND :maxLat
          AND s.lon BETWEEN :minLon AND :maxLon
          AND p.fuelCategory = :fuelCategory
        """
    )
    suspend fun getStationsWithPricesInBounds(
        minLat: Double,
        maxLat: Double,
        minLon: Double,
        maxLon: Double,
        fuelCategory: String
    ): List<StationPriceRow>

    @Query(
        """
        SELECT * FROM stations
        WHERE comune LIKE '%' || :query || '%'
           OR provincia LIKE '%' || :query || '%'
           OR indirizzo LIKE '%' || :query || '%'
           OR nomeImpianto LIKE '%' || :query || '%'
           OR bandiera LIKE '%' || :query || '%'
        ORDER BY
            CASE WHEN comune LIKE :query || '%' THEN 0
                 WHEN nomeImpianto LIKE :query || '%' THEN 1
                 ELSE 2 END,
            comune ASC, nomeImpianto ASC
        LIMIT :limit
        """
    )
    suspend fun searchStations(query: String, limit: Int = 40): List<StationEntity>

    @Query("SELECT * FROM stations WHERE idImpianto = :idImpianto LIMIT 1")
    suspend fun getStationById(idImpianto: Long): StationEntity?

    @Query("SELECT * FROM fuel_prices WHERE idImpianto = :idImpianto ORDER BY fuelCategory ASC, isSpecial ASC, isSelf DESC, price ASC")
    suspend fun getPricesForStation(idImpianto: Long): List<FuelPriceEntity>

    @Query("SELECT idImpianto FROM favorites")
    fun observeFavoriteIds(): Flow<List<Long>>

    @Query("SELECT idImpianto FROM favorites")
    suspend fun getFavoriteIds(): List<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavorite(favorite: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE idImpianto = :idImpianto")
    suspend fun removeFavorite(idImpianto: Long)

    @Query(
        """
        SELECT s.* FROM stations s
        INNER JOIN favorites f ON s.idImpianto = f.idImpianto
        ORDER BY f.addedAtMillis DESC
        """
    )
    fun observeFavoriteStations(): Flow<List<StationEntity>>

    @Query(
        """
        SELECT p.* FROM fuel_prices p
        INNER JOIN favorites f ON p.idImpianto = f.idImpianto
        """
    )
    fun observeFavoritePrices(): Flow<List<FuelPriceEntity>>

    @Query("SELECT * FROM sync_metadata WHERE id = 1 LIMIT 1")
    fun observeSyncMetadata(): Flow<SyncMetadataEntity?>

    @Query("SELECT * FROM sync_metadata WHERE id = 1 LIMIT 1")
    suspend fun getSyncMetadata(): SyncMetadataEntity?

    @Query("SELECT COUNT(*) FROM stations")
    suspend fun getStationCount(): Int
}
