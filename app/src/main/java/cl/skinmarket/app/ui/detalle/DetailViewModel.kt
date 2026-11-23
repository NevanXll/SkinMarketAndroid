package cl.skinmarket.app.ui.detalle

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.skinmarket.app.data.model.Product
import cl.skinmarket.app.data.repository.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface DetailUiState {
    data object Loading : DetailUiState

    data class Ready(val product: Product) : DetailUiState

    data class Error(val message: String) : DetailUiState
}

class DetailViewModel(private val market: MarketRepository, private val id: String) : ViewModel() {
    private val mutable = MutableStateFlow<DetailUiState>(DetailUiState.Loading)
    val state = mutable.asStateFlow()

    init {
        reload()
    }

    fun reload() {
        viewModelScope.launch {
            mutable.value = DetailUiState.Loading
            mutable.value =
                try {
                    DetailUiState.Ready(market.product(id))
                } catch (e: Exception) {
                    DetailUiState.Error(friendlyError(e))
                }
        }
    }
}
