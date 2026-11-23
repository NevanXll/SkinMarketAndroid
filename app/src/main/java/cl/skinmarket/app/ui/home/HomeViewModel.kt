package cl.skinmarket.app.ui.home

import androidx.lifecycle.ViewModel
import cl.skinmarket.app.data.model.Filters
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class HomeViewModel : ViewModel() {
    private val mutable = MutableStateFlow(Filters())
    val state = mutable.asStateFlow()

    fun filter(value: Filters) {
        mutable.value = value
    }
}
