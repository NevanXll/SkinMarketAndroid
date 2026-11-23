package cl.skinmarket.app.data.model

import java.math.BigDecimal

data class Product(
    val id: String = "",
    val name: String = "",
    val weapon: String = "",
    val finish: String = "",
    val category: String = "",
    val rarity: String = "",
    val color: String = "#9D6CFF",
    val price: BigDecimal = BigDecimal.ZERO,
    val stock: Int = 0,
    val collection: String = "",
    val wear: String = "",
    val image: String = "",
    val featured: Boolean = false,
    val quantity: Int = 1,
    val orderId: String = "",
    val acquiredAt: String = "",
)

data class User(
    val id: String = "",
    val name: String = "",
    val email: String = "",
    val role: String = "CLIENTE",
    val blocked: Boolean = false,
    val balance: BigDecimal = BigDecimal.ZERO,
) {
    val isAdmin
        get() = role == "ADMIN" && !blocked
}

data class CartLine(val productId: String, val quantity: Int)

data class Order(
    val id: String,
    val userId: String,
    val date: String,
    val total: BigDecimal,
    val items: List<Product>,
)

data class Session(val accessToken: String, val expiresIn: Int, val user: User)

data class Preferences(val currency: String = "USD", val theme: String = "dark")

data class Filters(
    val search: String = "",
    val category: String = "",
    val rarity: String = "",
    val maxPrice: String = "",
    val sort: String = "featured",
    val collection: String = "",
    val wear: String = "",
    val minPrice: String = "",
)

data class MarketState(
    val loading: Boolean = true,
    val busy: Boolean = false,
    val offline: Boolean = false,
    val products: List<Product> = emptyList(),
    val user: User? = null,
    val cart: List<CartLine> = emptyList(),
    val inventory: List<Product> = emptyList(),
    val orders: List<Order> = emptyList(),
    val users: List<User> = emptyList(),
    val adminOrders: List<Order> = emptyList(),
    val error: String? = null,
    val message: String? = null,
)
