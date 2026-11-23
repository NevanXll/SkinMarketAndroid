package cl.skinmarket.app.data.local

import cl.skinmarket.app.data.repository.DemoData
import cl.skinmarket.app.data.repository.DemoStore
import com.google.gson.Gson

class RoomDemoStore(private val dao: MarketDao) : DemoStore {
    private val gson = Gson()

    override suspend fun read(): DemoData? =
        dao.cache("local-demo-commerce-v1")?.let {
            requireNotNull(gson.fromJson(it.json, DemoData::class.java))
        }

    override suspend fun write(data: DemoData) {
        dao.saveCache(
            CatalogCache("local-demo-commerce-v1", gson.toJson(data), System.currentTimeMillis())
        )
    }
}
