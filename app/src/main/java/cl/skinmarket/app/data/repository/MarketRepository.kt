package cl.skinmarket.app.data.repository

import cl.skinmarket.app.data.auth.AuthRepository
import cl.skinmarket.app.data.model.*
import cl.skinmarket.app.data.remote.*
import com.google.gson.JsonParser
import java.math.BigDecimal
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import retrofit2.HttpException

interface MarketRepository {
    val state: StateFlow<MarketState>

    suspend fun refresh()

    suspend fun login(email: String, password: String)

    suspend fun register(name: String, email: String, password: String)

    suspend fun logout()

    suspend fun quantity(id: String, quantity: Int)

    suspend fun add(id: String)

    suspend fun buy()

    suspend fun topUp(amount: BigDecimal)

    suspend fun product(id: String): Product

    suspend fun saveProduct(id: String?, request: ProductRequest)

    suspend fun deleteProduct(id: String)

    suspend fun saveUser(id: String?, request: UserRequest)

    suspend fun deleteUser(id: String)

    fun clearMessage()
}

class RemoteMarketRepository(
    private val api: MarketApi,
    private val auth: AuthRepository,
    private val local: LocalRepository,
    private val server: String,
) : MarketRepository {
    private val mutable = MutableStateFlow(MarketState())
    override val state = mutable.asStateFlow()
    private val lock = Mutex()
    private var initialized = false
    private var purchaseKey: String? = null

    private suspend fun load(authenticated: Boolean) {
        val products = api.products()
        local.saveCache(server, products)
        val next =
            if (authenticated) {
                val user = api.me()
                MarketState(
                    loading = false,
                    products = products,
                    user = user,
                    cart = api.cart(),
                    orders = api.orders(),
                    inventory = api.inventory(),
                    users = if (user.isAdmin) api.users() else emptyList(),
                    adminOrders = if (user.isAdmin) api.allOrders() else emptyList(),
                )
            } else MarketState(loading = false, products = products)
        mutable.value = next
    }

    override suspend fun refresh() =
        lock.withLock {
            mutable.update { it.copy(loading = it.products.isEmpty(), error = null) }
            try {
                val hasSession =
                    if (!initialized) auth.restore() != null else mutable.value.user != null
                load(hasSession)
                initialized = true
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val cache =
                    if (mutable.value.products.isEmpty()) local.cache(server)
                    else mutable.value.products
                mutable.update {
                    it.copy(
                        loading = false,
                        products = cache,
                        offline = e is java.io.IOException,
                        error = friendlyError(e),
                    )
                }
            }
        }

    private suspend fun action(message: String, block: suspend () -> Unit) =
        lock.withLock {
            mutable.update { it.copy(busy = true, error = null, message = null) }
            try {
                block()
                mutable.update { it.copy(busy = false, message = message) }
            } catch (e: CancellationException) {
                mutable.update { it.copy(busy = false) }
                throw e
            } catch (e: Exception) {
                mutable.update {
                    if (e is HttpException && e.code() == 401)
                        MarketState(
                            loading = false,
                            products = it.products,
                            error = friendlyError(e),
                        )
                    else it.copy(busy = false, error = friendlyError(e))
                }
            }
        }

    override suspend fun login(email: String, password: String) =
        action("Bienvenido a SkinMarket.") {
            auth.login(email, password)
            initialized = true
            load(true)
        }

    override suspend fun register(name: String, email: String, password: String) =
        action("Cuenta creada correctamente.") {
            auth.register(name, email, password)
            initialized = true
            load(true)
        }

    override suspend fun logout() =
        lock.withLock {
            try {
                auth.logout()
            } finally {
                purchaseKey = null
                mutable.value = MarketState(loading = false, products = mutable.value.products)
                initialized = true
            }
        }

    override suspend fun quantity(id: String, quantity: Int) =
        action("Carrito actualizado.") {
            require(quantity >= 0)
            require(mutable.value.user != null) { "Inicia sesión para continuar." }
            api.quantity(id, QuantityRequest(quantity))
            load(true)
        }

    override suspend fun add(id: String) =
        action("Skin añadida al carrito.") {
            require(mutable.value.user != null) { "Inicia sesión para continuar." }
            api.quantity(
                id,
                QuantityRequest((mutable.value.cart.find { it.productId == id }?.quantity ?: 0) + 1),
            )
            load(true)
        }

    override suspend fun buy() =
        action("Compra realizada. Tus skins ya están en el inventario.") {
            require(mutable.value.user != null) { "Inicia sesión para comprar." }
            val key = purchaseKey ?: UUID.randomUUID().toString().also { purchaseKey = it }
            api.buy(CheckoutRequest(key))
            load(true)
            purchaseKey = null
        }

    override suspend fun topUp(amount: BigDecimal) =
        action("Saldo virtual recargado.") {
            require(amount > BigDecimal.ZERO && amount <= BigDecimal("100000")) {
                "Ingresa entre 0,01 y 100.000 USD."
            }
            api.topUp(AmountRequest(amount))
            load(true)
        }

    override suspend fun product(id: String) = api.product(id)

    override suspend fun saveProduct(id: String?, request: ProductRequest) =
        action("Producto guardado.") {
            require(mutable.value.user?.isAdmin == true)
            if (id == null) api.createProduct(request) else api.updateProduct(id, request)
            load(true)
        }

    override suspend fun deleteProduct(id: String) =
        action("Producto eliminado.") {
            require(mutable.value.user?.isAdmin == true)
            api.deleteProduct(id).let { if (!it.isSuccessful) throw HttpException(it) }
            load(true)
        }

    override suspend fun saveUser(id: String?, request: UserRequest) =
        action("Usuario guardado.") {
            require(mutable.value.user?.isAdmin == true)
            if (id == null) api.createUser(request) else api.updateUser(id, request)
            load(true)
        }

    override suspend fun deleteUser(id: String) =
        action("Usuario eliminado.") {
            require(mutable.value.user?.isAdmin == true)
            api.deleteUser(id).let { if (!it.isSuccessful) throw HttpException(it) }
            load(true)
        }

    override fun clearMessage() {
        mutable.update { it.copy(error = null, message = null) }
    }
}

fun friendlyError(error: Throwable): String =
    when (error) {
        is HttpException ->
            runCatching {
                    JsonParser.parseString(error.response()?.errorBody()?.string())
                        .asJsonObject
                        .get("message")
                        .asString
                }
                .getOrNull()
                ?: when (error.code()) {
                    401 -> "Tu sesión venció. Inicia sesión nuevamente."
                    403 -> "No tienes permisos para esta operación."
                    404 -> "El elemento no está disponible."
                    409 -> "Los datos cambiaron. Actualiza e intenta nuevamente."
                    else -> "No se pudo completar la operación (${error.code()})."
                }
        is java.io.IOException ->
            "No hay conexión con el servidor. Revisa que SkinMarket esté activo."
        is IllegalArgumentException -> error.message ?: "Revisa los datos ingresados."
        else -> "No se pudo completar la operación. Intenta nuevamente."
    }
