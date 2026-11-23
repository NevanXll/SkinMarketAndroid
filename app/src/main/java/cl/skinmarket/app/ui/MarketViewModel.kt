package cl.skinmarket.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.skinmarket.app.data.model.*
import cl.skinmarket.app.data.repository.*
import java.math.BigDecimal
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class MarketViewModel(
    val repository: MarketRepository,
    private val local: LocalRepository,
    private val server: String,
) : ViewModel() {
    val state = repository.state
    private val owner = state.map { "$server:${it.user?.id ?: "guest"}" }.distinctUntilChanged()
    val preferences =
        owner
            .flatMapLatest(local::preferences)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Preferences())

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch { repository.refresh() }
    }

    fun add(id: String) {
        viewModelScope.launch { repository.add(id) }
    }

    fun quantity(id: String, value: Int) {
        viewModelScope.launch { repository.quantity(id, value) }
    }

    fun buy() {
        viewModelScope.launch { repository.buy() }
    }

    fun topUp(amount: String) {
        viewModelScope.launch { repository.topUp(amount.toBigDecimalOrNull() ?: BigDecimal.ZERO) }
    }

    fun logout() {
        viewModelScope.launch {
            try {
                repository.logout()
            } catch (_: Exception) {
                /* El dispositivo descarta siempre la sesión local. */
            }
        }
    }

    fun preference(value: Preferences) {
        viewModelScope.launch { local.savePreferences(owner.first(), value) }
    }

    fun clearMessage() = repository.clearMessage()
}
