package cl.skinmarket.app.di

import android.content.Context
import androidx.room.Room
import cl.skinmarket.app.BuildConfig
import cl.skinmarket.app.data.auth.RemoteAuthRepository
import cl.skinmarket.app.data.local.*
import cl.skinmarket.app.data.remote.ApiClient
import cl.skinmarket.app.data.repository.*
import cl.skinmarket.app.util.Validation

class AppContainer(context: Context) {
    private val config = context.getSharedPreferences("connection", Context.MODE_PRIVATE)
    val demo = config.getBoolean("demo", true)
    val dataScope
        get() = if (demo) "local-demo" else endpoint

    val endpoint =
        config.getString("endpoint", null)?.takeIf { Validation.endpoint(it, BuildConfig.DEBUG) }
            ?: BuildConfig.API_BASE_URL
    val vault = AndroidSessionVault(context)
    val network = ApiClient(endpoint, vault)
    val database =
        Room.databaseBuilder(
                context.applicationContext,
                SkinMarketDatabase::class.java,
                "skinmarket.db",
            )
            .build()
    val local: LocalRepository = RoomLocalRepository(database.marketDao())
    val auth = RemoteAuthRepository(network.api, vault)
    val market: MarketRepository =
        if (demo)
            DemoMarketRepository(RoomDemoStore(database.marketDao())) {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    context.assets.open("catalog.json").bufferedReader().use {
                        com.google.gson
                            .Gson()
                            .fromJson(it, Array<cl.skinmarket.app.data.model.Product>::class.java)
                            .toList()
                    }
                }
            }
        else RemoteMarketRepository(network.api, auth, local, endpoint)

    fun imageUrl(path: String): String =
        if (demo && path.startsWith("images/skins/")) "file:///android_asset/$path"
        else network.imageUrl(path)

    fun changeEndpoint(value: String) {
        if (value == "demo") {
            vault.clear()
            config.edit().putBoolean("demo", true).commit()
            return
        }
        require(Validation.endpoint(value, BuildConfig.DEBUG)) {
            "Usa una URL válida terminada en /api/v1/."
        }
        vault.clear()
        config.edit().putString("endpoint", value).putBoolean("demo", false).commit()
    }

    fun owner(userId: String?) = "$endpoint:${userId ?: "guest"}"
}
