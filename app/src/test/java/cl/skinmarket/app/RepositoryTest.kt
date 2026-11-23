package cl.skinmarket.app

import cl.skinmarket.app.data.auth.AuthRepository
import cl.skinmarket.app.data.model.*
import cl.skinmarket.app.data.remote.*
import cl.skinmarket.app.data.repository.*
import java.lang.reflect.Proxy
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.runTest
import org.junit.*
import org.junit.Assert.*

class MemoryLocal : LocalRepository {
    var cached = listOf<Product>()

    override fun preferences(owner: String) = flowOf(Preferences())

    override suspend fun savePreferences(owner: String, preferences: Preferences) {}

    override suspend fun cache(server: String) = cached

    override suspend fun saveCache(server: String, products: List<Product>) {
        cached = products
    }
}

class TestAuth : AuthRepository {
    var user: User? = null

    override suspend fun restore() = user

    override suspend fun login(email: String, password: String) =
        User(id = "u", name = "Alex", email = email).also { user = it }

    override suspend fun register(name: String, email: String, password: String) =
        login(email, password)

    override suspend fun logout() {
        user = null
    }
}

class RepositoryTest {
    private fun api(answer: (String, Array<out Any?>) -> Any?): MarketApi =
        Proxy.newProxyInstance(MarketApi::class.java.classLoader, arrayOf(MarketApi::class.java)) {
            _,
            method,
            args ->
            try {
                answer(method.name, args ?: emptyArray())
            } catch (error: Throwable) {
                @Suppress("UNCHECKED_CAST")
                val continuation = args!!.last() as kotlin.coroutines.Continuation<Any?>
                continuation.resumeWith(Result.failure(error))
                kotlin.coroutines.intrinsics.COROUTINE_SUSPENDED
            }
        } as MarketApi

    private val product =
        Product(id = "p", name = "AK | Skin", price = java.math.BigDecimal.TEN, stock = 2)

    @Test
    fun publicCatalogIsLoadedAndCached() = runTest {
        val local = MemoryLocal()
        val repo =
            RemoteMarketRepository(
                api { method, _ -> if (method == "products") listOf(product) else error(method) },
                TestAuth(),
                local,
                "server",
            )
        repo.refresh()
        assertEquals(listOf(product), repo.state.value.products)
        assertEquals(listOf(product), local.cached)
        assertFalse(repo.state.value.loading)
        assertNull(repo.state.value.user)
    }

    @Test
    fun offlineCatalogUsesCacheWithoutGrantingSession() = runTest {
        val local = MemoryLocal().apply { cached = listOf(product) }
        val repo =
            RemoteMarketRepository(
                api { _, _ -> throw java.io.IOException() },
                TestAuth(),
                local,
                "server",
            )
        repo.refresh()
        assertTrue(repo.state.value.offline)
        assertEquals(listOf(product), repo.state.value.products)
        assertNull(repo.state.value.user)
    }

    @Test
    fun anonymousCartModificationDoesNotReachApi() = runTest {
        var calls = 0
        val repo =
            RemoteMarketRepository(
                api { _, _ ->
                    calls++
                    emptyList<Product>()
                },
                TestAuth(),
                MemoryLocal(),
                "server",
            )
        repo.add("p")
        assertEquals(0, calls)
        assertNotNull(repo.state.value.error)
        assertFalse(repo.state.value.busy)
    }

    @Test
    fun nonAdminCannotCreateProduct() = runTest {
        var calls = 0
        val repo =
            RemoteMarketRepository(
                api { _, _ ->
                    calls++
                    emptyList<Product>()
                },
                TestAuth(),
                MemoryLocal(),
                "server",
            )
        repo.saveProduct(
            null,
            ProductRequest(
                "AK | Skin",
                "Rifles",
                "Covert",
                java.math.BigDecimal.TEN,
                2,
                "QA",
                "Factory New",
                "https://example.com/x.png",
            ),
        )
        assertEquals(0, calls)
        assertNotNull(repo.state.value.error)
    }

    @Test
    fun uncertainPurchaseRetainsItsIdempotencyKeyForRetry() = runTest {
        val auth = TestAuth().apply { user = User(id = "u", name = "Alex") }
        val keys = mutableListOf<String>()
        val service = api { method, args ->
            when (method) {
                "products" -> listOf(product)
                "me" -> auth.user
                "cart",
                "orders",
                "inventory" -> emptyList<Any>()
                "buy" -> {
                    keys.add((args[0] as CheckoutRequest).requestKey)
                    throw java.io.IOException("respuesta perdida")
                }
                else -> error(method)
            }
        }
        val repo = RemoteMarketRepository(service, auth, MemoryLocal(), "server")
        repo.refresh()
        repo.buy()
        repo.buy()
        assertEquals(2, keys.size)
        assertEquals(keys[0], keys[1])
        assertFalse(repo.state.value.busy)
    }
}
