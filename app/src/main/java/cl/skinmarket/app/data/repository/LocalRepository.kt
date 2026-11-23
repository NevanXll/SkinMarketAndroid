package cl.skinmarket.app.data.repository

import cl.skinmarket.app.data.local.*
import cl.skinmarket.app.data.model.*
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface LocalRepository {

    fun preferences(owner: String): Flow<Preferences>

    suspend fun savePreferences(owner: String, preferences: Preferences)

    suspend fun cache(server: String): List<Product>

    suspend fun saveCache(server: String, products: List<Product>)
}

class RoomLocalRepository(private val dao: MarketDao) : LocalRepository {
    private val gson = Gson()

    override fun preferences(owner: String) =
        dao.preferences(owner).map {
            it?.let { p -> Preferences(p.currency, p.theme) } ?: Preferences()
        }

    override suspend fun savePreferences(owner: String, preferences: Preferences) =
        dao.savePreferences(PreferenceEntity(owner, preferences.currency, preferences.theme))

    override suspend fun cache(server: String): List<Product> =
        runCatching {
                dao.cache(server)?.let {
                    gson.fromJson<List<Product>>(
                        it.json,
                        object : TypeToken<List<Product>>() {}.type,
                    )
                } ?: emptyList()
            }
            .getOrDefault(emptyList())

    override suspend fun saveCache(server: String, products: List<Product>) =
        dao.saveCache(CatalogCache(server, gson.toJson(products), System.currentTimeMillis()))
}
