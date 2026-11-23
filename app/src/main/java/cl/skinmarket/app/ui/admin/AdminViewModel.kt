package cl.skinmarket.app.ui.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.skinmarket.app.data.model.*
import cl.skinmarket.app.data.remote.*
import cl.skinmarket.app.data.repository.MarketRepository
import cl.skinmarket.app.util.Validation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ProductForm(
    val id: String? = null,
    val name: String = "",
    val price: String = "",
    val stock: String = "",
    val category: String = "Rifles",
    val rarity: String = "Covert",
    val collection: String = "Colección personalizada",
    val wear: String = "Factory New",
    val image: String = "",
    val featured: Boolean = false,
)

data class UserForm(
    val id: String? = null,
    val name: String = "",
    val email: String = "",
    val role: String = "CLIENTE",
    val blocked: Boolean = false,
    val password: String = "",
)

data class AdminUiState(
    val product: ProductForm? = null,
    val user: UserForm? = null,
    val errors: Map<String, String> = emptyMap(),
)

class AdminViewModel(private val market: MarketRepository) : ViewModel() {
    private val mutable = MutableStateFlow(AdminUiState())
    val state = mutable.asStateFlow()

    fun product(form: ProductForm?) {
        mutable.value = AdminUiState(product = form)
    }

    fun user(form: UserForm?) {
        mutable.value = AdminUiState(user = form)
    }

    fun edit(p: Product) {
        product(
            ProductForm(
                p.id,
                p.name,
                p.price.toPlainString(),
                p.stock.toString(),
                p.category,
                p.rarity,
                p.collection,
                p.wear,
                p.image,
                p.featured,
            )
        )
    }

    fun edit(u: User) {
        user(UserForm(u.id, u.name, u.email, u.role, u.blocked))
    }

    fun saveProduct() {
        val p = mutable.value.product ?: return
        val errors = Validation.product(p.name, p.price, p.stock, p.image)
        mutable.value = mutable.value.copy(errors = errors)
        if (errors.isNotEmpty()) return
        viewModelScope.launch {
            market.saveProduct(
                p.id,
                ProductRequest(
                    p.name.trim(),
                    p.category,
                    p.rarity,
                    p.price.toBigDecimal(),
                    p.stock.toInt(),
                    p.collection,
                    p.wear,
                    p.image,
                    featured = p.featured,
                ),
            )
            if (market.state.value.error == null) product(null)
        }
    }

    fun saveUser() {
        val u = mutable.value.user ?: return
        val errors =
            Validation.auth(u.name, u.email, if (u.id == null) u.password else "Dummy123", true)
                .toMutableMap()
        if (u.role !in listOf("ADMIN", "CLIENTE")) errors["role"] = "Selecciona un rol válido."
        mutable.value = mutable.value.copy(errors = errors)
        if (errors.isNotEmpty()) return
        viewModelScope.launch {
            market.saveUser(
                u.id,
                UserRequest(
                    u.name.trim(),
                    u.email.trim().lowercase(),
                    u.role,
                    u.blocked,
                    u.password.takeIf { u.id == null },
                ),
            )
            if (market.state.value.error == null) user(null)
        }
    }

    fun block(u: User) {
        viewModelScope.launch {
            market.saveUser(u.id, UserRequest(u.name, u.email, u.role, !u.blocked))
        }
    }

    fun deleteProduct(id: String) {
        viewModelScope.launch { market.deleteProduct(id) }
    }

    fun deleteUser(id: String) {
        viewModelScope.launch { market.deleteUser(id) }
    }
}
