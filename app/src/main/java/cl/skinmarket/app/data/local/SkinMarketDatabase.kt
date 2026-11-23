package cl.skinmarket.app.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "favorites", primaryKeys = ["owner", "productId"])
data class FavoriteEntity(val owner: String, val productId: String)

@Entity(tableName = "preferences")
data class PreferenceEntity(
    @PrimaryKey val owner: String,
    val currency: String = "USD",
    val theme: String = "dark",
    val notifications: Boolean = false,
    val photo: String = "", // Columna heredada para poder abrir la base instalada.
)

@Entity(tableName = "catalog_cache")
data class CatalogCache(@PrimaryKey val server: String, val json: String, val updatedAt: Long)

@Dao
interface MarketDao {
    @Query("SELECT productId FROM favorites WHERE owner=:owner")
    fun favorites(owner: String): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun addFavorite(item: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE owner=:owner AND productId=:id")
    suspend fun removeFavorite(owner: String, id: String)

    @Query("SELECT * FROM preferences WHERE owner=:owner")
    fun preferences(owner: String): Flow<PreferenceEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun savePreferences(item: PreferenceEntity)

    @Query("SELECT * FROM catalog_cache WHERE server=:server")
    suspend fun cache(server: String): CatalogCache?

    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun saveCache(item: CatalogCache)
}

@Database(
    entities = [FavoriteEntity::class, PreferenceEntity::class, CatalogCache::class],
    version = 1,
    exportSchema = true,
)
abstract class SkinMarketDatabase : RoomDatabase() {
    abstract fun marketDao(): MarketDao
}
