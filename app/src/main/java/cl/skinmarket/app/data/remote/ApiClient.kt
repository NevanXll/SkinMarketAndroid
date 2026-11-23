package cl.skinmarket.app.data.remote

import cl.skinmarket.app.data.auth.SessionVault
import cl.skinmarket.app.data.model.Session
import com.google.gson.Gson
import java.util.concurrent.TimeUnit
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class PersistentCookieJar(private val vault: SessionVault) : CookieJar {
    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        cookies
            .find { it.name == "sm_refresh" }
            ?.let {
                vault.saveCookie(
                    if (it.expiresAt <= System.currentTimeMillis()) null else it.toString()
                )
            }
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> =
        vault
            .readCookie()
            ?.let { Cookie.parse(url, it) }
            ?.takeIf { it.expiresAt > System.currentTimeMillis() && it.matches(url) }
            ?.let { listOf(it) } ?: emptyList()
}

class ApiClient(val baseUrl: String, private val vault: SessionVault) {
    private val lock = Any()
    private val gson = Gson()
    private val plain =
        OkHttpClient.Builder()
            .cookieJar(PersistentCookieJar(vault))
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
    val http: OkHttpClient =
        plain
            .newBuilder()
            .addInterceptor { chain ->
                val original = chain.request()
                val request =
                    original
                        .newBuilder()
                        .header("X-Requested-With", "SkinMarket")
                        .apply {
                            if (!original.url.encodedPath.contains("/auth/"))
                                vault.accessToken?.let { header("Authorization", "Bearer $it") }
                        }
                        .build()
                chain.proceed(request)
            }
            .authenticator { _, response ->
                if (
                    response.request.url.encodedPath.contains("/auth/") ||
                        response.priorResponse != null
                )
                    null
                else
                    synchronized(lock) {
                        val current = vault.accessToken
                        if (
                            current != null &&
                                response.request.header("Authorization") != "Bearer $current"
                        )
                            response.request
                                .newBuilder()
                                .header("Authorization", "Bearer $current")
                                .build()
                        else {
                            val refresh =
                                Request.Builder()
                                    .url(baseUrl + "auth/refresh")
                                    .header("X-Requested-With", "SkinMarket")
                                    .post("{}".toRequestBody("application/json".toMediaType()))
                                    .build()
                            try {
                                plain.newCall(refresh).execute().use { renewed ->
                                    if (!renewed.isSuccessful) {
                                        vault.clear()
                                        null
                                    } else {
                                        val session =
                                            gson.fromJson(
                                                renewed.body!!.string(),
                                                Session::class.java,
                                            )
                                        vault.accessToken = session.accessToken
                                        response.request
                                            .newBuilder()
                                            .header(
                                                "Authorization",
                                                "Bearer ${session.accessToken}",
                                            )
                                            .build()
                                    }
                                }
                            } catch (_: java.io.IOException) {
                                null
                            }
                        }
                    }
            }
            .build()
    val api: MarketApi =
        Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(http)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
            .create(MarketApi::class.java)

    fun imageUrl(path: String) =
        if (path.startsWith("https://")) path
        else baseUrl.substringBefore("/api/v1/") + "/" + path.trimStart('/')
}
