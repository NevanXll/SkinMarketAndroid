package cl.skinmarket.app.data.repository

import cl.skinmarket.app.data.model.*
import cl.skinmarket.app.data.remote.*
import cl.skinmarket.app.util.Validation
import java.math.BigDecimal
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Instant
import java.util.UUID
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class DemoCredential(val salt: String, val hash: String)

data class DemoData(
    val products: List<Product>,
    val users: List<User>,
    val credentials: Map<String, DemoCredential>,
    val carts: Map<String, List<CartLine>> = emptyMap(),
    val orders: List<Order> = emptyList(),
    val sessionId: String? = null,
)

interface DemoStore {
    suspend fun read(): DemoData?

    suspend fun write(data: DemoData)
}

object DemoPasswords {
    fun create(password: String): DemoCredential {
        val salt =
            ByteArray(16)
                .also { SecureRandom().nextBytes(it) }
                .joinToString("") { "%02x".format(it) }
        return DemoCredential(salt, derive(password, salt))
    }

    private fun derive(password: String, salt: String): String {
        val spec = PBEKeySpec(password.toCharArray(), salt.toByteArray(Charsets.UTF_8), 120000, 256)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec)
                .encoded
                .joinToString("") { "%02x".format(it) }
        } finally {
            spec.clearPassword()
        }
    }

    fun matches(password: String, credential: DemoCredential) =
        MessageDigest.isEqual(
            derive(password, credential.salt).toByteArray(),
            credential.hash.toByteArray(),
        )
}

/**
 * Comercio académico local. Un único snapshot Room confirma saldo, stock, carrito y pedido juntos.
 */
class DemoMarketRepository(
    private val store: DemoStore,
    private val catalog: suspend () -> List<Product>,
) : MarketRepository {
    private val mutable = MutableStateFlow(MarketState())
    override val state = mutable.asStateFlow()
    private val lock = Mutex()
    private var data: DemoData? = null

    private suspend fun loaded(): DemoData = data ?: (store.read() ?: initial()).also { data = it }

    private suspend fun initial(): DemoData {
        val client =
            User(
                "demo-client",
                "Cliente Demo",
                "cliente@skinmarket.cl",
                balance = BigDecimal("12500.00"),
            )
        val admin =
            User(
                "demo-admin",
                "Administrador Demo",
                "admin@skinmarket.cl",
                "ADMIN",
                balance = BigDecimal("12500.00"),
            )
        return DemoData(
                catalog(),
                listOf(client, admin),
                mapOf(
                    client.id to DemoPasswords.create("Cliente123"),
                    admin.id to DemoPasswords.create("Admin123"),
                ),
            )
            .also { store.write(it) }
    }

    private fun publish(d: DemoData, message: String? = null) {
        val user = d.users.find { it.id == d.sessionId && !it.blocked }
        val orders = d.orders.filter { it.userId == user?.id }
        mutable.value =
            MarketState(
                loading = false,
                products = d.products,
                user = user,
                cart = d.carts[user?.id].orEmpty(),
                orders = orders,
                inventory =
                    orders.flatMap { o ->
                        o.items.map { it.copy(orderId = o.id, acquiredAt = o.date) }
                    },
                users = if (user?.isAdmin == true) d.users else emptyList(),
                adminOrders = if (user?.isAdmin == true) d.orders else emptyList(),
                message = message,
            )
    }

    private suspend fun mutate(message: String, operation: (DemoData) -> DemoData) =
        withContext(Dispatchers.IO) {
            lock.withLock {
                mutable.update { it.copy(busy = true, error = null, message = null) }
                try {
                    val next = operation(loaded())
                    store.write(next)
                    data = next
                    publish(next, message)
                } catch (e: CancellationException) {
                    mutable.update { it.copy(busy = false) }
                    throw e
                } catch (e: Exception) {
                    mutable.update {
                        it.copy(
                            loading = false,
                            busy = false,
                            error = e.message ?: "No se pudo guardar la demostración.",
                        )
                    }
                }
            }
        }

    override suspend fun refresh() =
        withContext(Dispatchers.IO) {
            lock.withLock {
                try {
                    publish(loaded())
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    mutable.value =
                        MarketState(
                            loading = false,
                            error = "No se pudo abrir la demostración local. Intenta nuevamente.",
                        )
                }
            }
        }

    private fun account(d: DemoData): User =
        d.users.find { it.id == d.sessionId && !it.blocked }
            ?: error("Inicia sesión para continuar.")

    private fun admin(d: DemoData): User =
        account(d).also { require(it.isAdmin) { "Acceso exclusivo para administradores." } }

    private fun normalizeEmail(value: String) = value.trim().lowercase()

    override suspend fun login(email: String, password: String) =
        mutate("Sesión demo iniciada.") { d ->
            require(Validation.auth("", email, password, false).isEmpty()) {
                "Revisa el correo y la contraseña."
            }
            val user = d.users.find { it.email == normalizeEmail(email) }
            require(
                user != null &&
                    !user.blocked &&
                    d.credentials[user.id]?.let { DemoPasswords.matches(password, it) } == true
            ) {
                "Correo o contraseña incorrectos, o cuenta bloqueada."
            }
            d.copy(sessionId = user.id)
        }

    override suspend fun register(name: String, email: String, password: String) =
        mutate("Cuenta demo creada en este dispositivo.") { d ->
            require(Validation.auth(name, email, password, true).isEmpty()) {
                "Revisa los campos del registro."
            }
            require(d.users.none { it.email == normalizeEmail(email) }) {
                "Este correo ya está registrado."
            }
            val user =
                User(
                    UUID.randomUUID().toString(),
                    name.trim(),
                    normalizeEmail(email),
                    balance = BigDecimal("12500.00"),
                )
            d.copy(
                users = d.users + user,
                credentials = d.credentials + (user.id to DemoPasswords.create(password)),
                sessionId = user.id,
            )
        }

    override suspend fun logout() = mutate("Sesión cerrada.") { it.copy(sessionId = null) }

    override suspend fun quantity(id: String, quantity: Int) =
        mutate("Carrito actualizado.") { d -> setQuantity(d, id, quantity) }

    private fun setQuantity(d: DemoData, id: String, quantity: Int): DemoData {
        val user = account(d)
        require(quantity >= 0) { "Cantidad inválida." }
        val p = d.products.find { it.id == id }
        require(quantity == 0 || p != null && quantity <= p.stock) { "Stock insuficiente." }
        val cart =
            d.carts[user.id].orEmpty().filter { it.productId != id } +
                if (quantity > 0) listOf(CartLine(id, quantity)) else emptyList()
        return d.copy(carts = d.carts + (user.id to cart))
    }

    override suspend fun add(id: String) =
        mutate("Skin añadida al carrito demo.") { d ->
            val user = account(d)
            setQuantity(
                d,
                id,
                (d.carts[user.id].orEmpty().find { it.productId == id }?.quantity ?: 0) + 1,
            )
        }

    override suspend fun buy() =
        mutate("Compra demo realizada. Revisa tu inventario.") { d ->
            val user = account(d)
            val cart = d.carts[user.id].orEmpty()
            require(cart.isNotEmpty()) { "Tu carrito está vacío." }
            val items =
                cart.map { line ->
                    val p =
                        d.products.find { it.id == line.productId }
                            ?: error("Producto no disponible.")
                    require(line.quantity > 0 && line.quantity <= p.stock) { "Stock insuficiente." }
                    p.copy(quantity = line.quantity)
                }
            val total =
                items
                    .fold(BigDecimal.ZERO) { sum, p ->
                        sum + p.price.multiply(p.quantity.toBigDecimal())
                    }
                    .setScale(2)
            require(total <= user.balance) { "Saldo insuficiente. Recarga saldo virtual." }
            val order =
                Order(UUID.randomUUID().toString(), user.id, Instant.now().toString(), total, items)
            d.copy(
                products =
                    d.products.map { p ->
                        p.copy(
                            stock = p.stock - (cart.find { it.productId == p.id }?.quantity ?: 0)
                        )
                    },
                users =
                    d.users.map {
                        if (it.id == user.id) it.copy(balance = it.balance - total) else it
                    },
                carts = d.carts + (user.id to emptyList()),
                orders = listOf(order) + d.orders,
            )
        }

    override suspend fun topUp(amount: BigDecimal) =
        mutate("Saldo virtual demo recargado.") { d ->
            val user = account(d)
            require(
                amount > BigDecimal.ZERO &&
                    amount <= BigDecimal("100000") &&
                    amount.stripTrailingZeros().scale() <= 2
            ) {
                "Ingresa entre 0,01 y 100.000 USD, con hasta dos decimales."
            }
            d.copy(
                users =
                    d.users.map {
                        if (it.id == user.id) it.copy(balance = it.balance + amount) else it
                    }
            )
        }

    override suspend fun product(id: String): Product =
        withContext(Dispatchers.IO) {
            lock.withLock { loaded().products.find { it.id == id } ?: error("Skin no disponible.") }
        }

    override suspend fun saveProduct(id: String?, request: ProductRequest) =
        mutate("Producto demo guardado.") { d ->
            admin(d)
            require(
                Validation.product(
                        request.name,
                        request.price.toPlainString(),
                        request.stock.toString(),
                        request.image,
                    )
                    .isEmpty() && request.category.isNotBlank() && request.rarity.isNotBlank()
            ) {
                "Revisa los datos del producto."
            }
            require(id == null || d.products.any { it.id == id }) { "El producto ya no existe." }
            val parts = request.name.trim().split(" | ", limit = 2)
            val p =
                Product(
                    id ?: UUID.randomUUID().toString(),
                    request.name.trim(),
                    parts[0],
                    parts.getOrElse(1) { "Edición especial" },
                    request.category,
                    request.rarity,
                    request.color,
                    request.price.setScale(2),
                    request.stock,
                    request.collection,
                    request.wear,
                    request.image,
                    request.featured,
                )
            d.copy(
                products =
                    if (id == null) d.products + p
                    else d.products.map { if (it.id == id) p else it }
            )
        }

    override suspend fun deleteProduct(id: String) =
        mutate("Producto demo eliminado.") { d ->
            admin(d)
            require(d.products.any { it.id == id }) { "El producto ya no existe." }
            d.copy(
                products = d.products.filter { it.id != id },
                carts = d.carts.mapValues { (_, lines) -> lines.filter { it.productId != id } },
            )
        }

    override suspend fun saveUser(id: String?, request: UserRequest) =
        mutate("Usuario demo guardado.") { d ->
            val actor = admin(d)
            require(id == null || d.users.any { it.id == id }) { "El usuario ya no existe." }
            require(
                Validation.auth(
                        request.name,
                        request.email,
                        if (id == null) request.password.orEmpty() else "Valid123",
                        true,
                    )
                    .isEmpty() && request.role in listOf("ADMIN", "CLIENTE")
            ) {
                "Revisa los datos del usuario."
            }
            require(d.users.none { it.id != id && it.email == normalizeEmail(request.email) }) {
                "Este correo ya está registrado."
            }
            val old =
                if (id == null)
                    User(id = UUID.randomUUID().toString(), balance = BigDecimal("12500.00"))
                else d.users.find { it.id == id } ?: error("El usuario ya no existe.")
            require(old.id != actor.id || request.role == "ADMIN" && !request.blocked) {
                "No puedes bloquearte ni quitarte tu propio rol."
            }
            val updated =
                old.copy(
                    name = request.name.trim(),
                    email = normalizeEmail(request.email),
                    role = request.role,
                    blocked = request.blocked,
                )
            val users =
                if (id == null) d.users + updated
                else d.users.map { if (it.id == id) updated else it }
            require(users.any { it.isAdmin }) { "Debe quedar un administrador activo." }
            d.copy(
                users = users,
                credentials =
                    if (id == null)
                        d.credentials + (updated.id to DemoPasswords.create(request.password!!))
                    else d.credentials,
            )
        }

    override suspend fun deleteUser(id: String) =
        mutate("Usuario demo eliminado.") { d ->
            val actor = admin(d)
            require(id != actor.id) { "No puedes eliminar tu propia cuenta." }
            require(d.users.any { it.id == id }) { "El usuario ya no existe." }
            require(d.orders.none { it.userId == id }) {
                "Esta cuenta tiene compras. Puedes bloquearla para conservar el historial."
            }
            val users = d.users.filter { it.id != id }
            require(users.any { it.isAdmin }) { "Debe quedar un administrador activo." }
            d.copy(users = users, credentials = d.credentials - id, carts = d.carts - id)
        }

    override fun clearMessage() {
        mutable.update { it.copy(error = null, message = null) }
    }
}
