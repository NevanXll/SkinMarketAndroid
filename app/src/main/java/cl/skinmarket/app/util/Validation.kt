package cl.skinmarket.app.util

import cl.skinmarket.app.data.model.Filters
import cl.skinmarket.app.data.model.Product
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale

object Validation {
    fun auth(
        name: String,
        email: String,
        password: String,
        register: Boolean,
    ): Map<String, String> = buildMap {
        if (register && name.trim().length !in 3..100)
            put("name", "Ingresa un nombre de 3 a 100 caracteres.")
        if (!Regex("[^\\s@]+@[^\\s@]+\\.[^\\s@]+").matches(email.trim()) || email.length > 254)
            put("email", "Ingresa un correo con @ y dominio válido.")
        if (password.length < 6 || password.toByteArray(Charsets.UTF_8).size > 72)
            put("password", "Usa al menos 6 caracteres y máximo 72 bytes.")
    }

    fun product(name: String, price: String, stock: String, image: String): Map<String, String> =
        buildMap {
            if (name.trim().length !in 3..100 || name.contains('<') || name.contains('>'))
                put("name", "Nombre de 3 a 100 caracteres, sin etiquetas.")
            val amount = price.toBigDecimalOrNull()
            if (
                amount == null ||
                    amount < BigDecimal.ZERO ||
                    amount > BigDecimal("999999999.99") ||
                    amount.stripTrailingZeros().scale() > 2
            )
                put("price", "Precio no negativo con hasta dos decimales.")
            if (stock.toIntOrNull()?.let { it >= 0 } != true)
                put("stock", "Stock entero mayor o igual a cero.")
            if (!Regex("https://[^\\s]+|images/skins/[a-zA-Z0-9_-]+\\.png").matches(image))
                put("image", "Usa una imagen HTTPS o una ruta del catálogo.")
        }

    fun cleanSearch(value: String) =
        value.filter { it.isLetterOrDigit() || it.isWhitespace() || it in "|★.-" }.take(100)

    fun endpoint(value: String, allowHttp: Boolean): Boolean =
        runCatching {
                val uri = java.net.URI(value)
                uri.host != null &&
                    uri.userInfo == null &&
                    uri.query == null &&
                    uri.fragment == null &&
                    (uri.scheme == "https" || allowHttp && uri.scheme == "http") &&
                    uri.path.endsWith("/api/v1/")
            }
            .getOrDefault(false)
}

fun filteredProducts(products: List<Product>, filters: Filters): List<Product> {
    val term = filters.search.trim().lowercase()
    val min = filters.minPrice.toBigDecimalOrNull()
    val max = filters.maxPrice.takeIf { it.isNotBlank() }?.toBigDecimalOrNull()
    val result =
        products.filter {
            "${it.name} ${it.collection}".lowercase().contains(term) &&
                (filters.category.isBlank() || it.category == filters.category) &&
                (filters.rarity.isBlank() || it.rarity == filters.rarity) &&
                (filters.collection.isBlank() || it.collection == filters.collection) &&
                (filters.wear.isBlank() || it.wear == filters.wear) &&
                (min == null || it.price >= min) &&
                (max == null || it.price <= max)
        }
    return when (filters.sort) {
        "low" -> result.sortedBy { it.price }
        "high" -> result.sortedByDescending { it.price }
        "name" -> result.sortedBy { it.name }
        else -> result.sortedByDescending { it.featured }
    }
}

fun money(value: BigDecimal, currency: String): String =
    NumberFormat.getCurrencyInstance(
            if (currency == "CLP") Locale.forLanguageTag("es-CL") else Locale.US
        )
        .apply {
            this.currency = java.util.Currency.getInstance(currency)
            maximumFractionDigits = if (currency == "CLP") 0 else 2
        }
        .format(if (currency == "CLP") value.multiply(BigDecimal("950")) else value)

fun cartTotal(
    products: List<Product>,
    cart: List<cl.skinmarket.app.data.model.CartLine>,
): BigDecimal =
    cart.fold(BigDecimal.ZERO) { sum, line ->
        sum +
            (products.find { it.id == line.productId }?.price ?: BigDecimal.ZERO).multiply(
                line.quantity.toBigDecimal()
            )
    }
