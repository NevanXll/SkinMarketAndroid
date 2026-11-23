package cl.skinmarket.app.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.skinmarket.app.data.repository.MarketRepository
import cl.skinmarket.app.util.Validation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AuthUiState(
    val name: String = "",
    val email: String = "",
    val password: String = "",
    val errors: Map<String, String> = emptyMap(),
    val busy: Boolean = false,
)

class AuthViewModel(private val market: MarketRepository) : ViewModel() {
    private val mutable = MutableStateFlow(AuthUiState())
    val state = mutable.asStateFlow()

    fun field(key: String, value: String) {
        mutable.value =
            when (key) {
                "name" -> mutable.value.copy(name = value)
                "email" -> mutable.value.copy(email = value)
                else -> mutable.value.copy(password = value)
            }
    }

    fun submit(register: Boolean) {
        val s = mutable.value
        val errors = Validation.auth(s.name, s.email, s.password, register)
        mutable.value = s.copy(errors = errors)
        if (errors.isNotEmpty() || s.busy) return
        viewModelScope.launch {
            mutable.value = mutable.value.copy(busy = true)
            if (register) market.register(s.name, s.email, s.password)
            else market.login(s.email, s.password)
            mutable.value =
                mutable.value.copy(
                    busy = false,
                    password = if (market.state.value.user != null) "" else s.password,
                )
        }
    }
}
