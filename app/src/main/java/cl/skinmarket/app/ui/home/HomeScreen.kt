package cl.skinmarket.app.ui.home

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cl.skinmarket.app.data.model.*
import cl.skinmarket.app.ui.components.*
import cl.skinmarket.app.util.*

@Composable
fun HomeScreen(
    state: MarketState,
    preferences: Preferences,
    image: (String) -> String,
    onOpen: (String) -> Unit,
    onAdd: (String) -> Unit,
    onRefresh: () -> Unit,
) {
    val filterVm: HomeViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    var filters by remember(filterVm) { mutableStateOf(filterVm.state.value) }
    LaunchedEffect(filters) { filterVm.filter(filters) }
    var showFilters by remember { mutableStateOf(false) }
    val min = filters.minPrice.toBigDecimalOrNull()
    val max = filters.maxPrice.toBigDecimalOrNull()
    val priceError =
        when {
            (filters.minPrice.isNotBlank() && (min == null || min.signum() < 0)) ||
                (filters.maxPrice.isNotBlank() && (max == null || max.signum() < 0)) ->
                "Ingresa precios iguales o mayores que cero."
            min != null && max != null && min > max -> "El precio mínimo supera al máximo."
            else -> null
        }
    val products =
        if (priceError != null) emptyList() else filteredProducts(state.products, filters)
    LazyVerticalGrid(
        columns = GridCells.Adaptive(158.dp),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                PageHeading("COUNTER-STRIKE 2", "Mercado de skins")
                if (state.offline)
                    Text(
                        "Sin conexión · Catálogo guardado. Comprar requiere conexión.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = filters.search,
                        onValueChange = {
                            filters = filters.copy(search = Validation.cleanSearch(it))
                        },
                        label = { Text("Buscar skin") },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Outlined.Search, null) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                    )
                    IconButton(onClick = { showFilters = !showFilters }) {
                        Icon(
                            Icons.Outlined.Tune,
                            if (showFilters) "Ocultar filtros" else "Mostrar filtros",
                        )
                    }
                    IconButton(onClick = onRefresh, enabled = !state.busy) {
                        Icon(Icons.Outlined.Refresh, "Actualizar catálogo")
                    }
                }
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    (listOf("Todas") + state.products.map { it.category }.distinct()).forEach {
                        category ->
                        FilterChip(
                            selected =
                                filters.category == category ||
                                    category == "Todas" && filters.category.isBlank(),
                            onClick = {
                                filters =
                                    filters.copy(
                                        category = if (category == "Todas") "" else category
                                    )
                            },
                            label = { Text(category) },
                        )
                    }
                }
                if (showFilters) {
                    Choice(
                        "Rareza",
                        filters.rarity.ifBlank { "Todas" },
                        listOf("Todas") + state.products.map { it.rarity }.distinct(),
                    ) {
                        filters = filters.copy(rarity = if (it == "Todas") "" else it)
                    }
                    Choice(
                        "Colección",
                        filters.collection.ifBlank { "Todas" },
                        listOf("Todas") +
                            state.products
                                .map { it.collection }
                                .filter { it.isNotBlank() }
                                .distinct(),
                    ) {
                        filters = filters.copy(collection = if (it == "Todas") "" else it)
                    }
                    Choice(
                        "Exterior",
                        filters.wear.ifBlank { "Todos" },
                        listOf("Todos") +
                            state.products.map { it.wear }.filter { it.isNotBlank() }.distinct(),
                    ) {
                        filters = filters.copy(wear = if (it == "Todos") "" else it)
                    }
                    Field(
                        filters.minPrice,
                        { filters = filters.copy(minPrice = it.replace(',', '.')) },
                        "Precio mínimo en USD",
                        keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal,
                    )
                    Field(
                        filters.maxPrice,
                        { filters = filters.copy(maxPrice = it.replace(',', '.')) },
                        "Precio máximo en USD",
                        priceError,
                        keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal,
                    )
                    Choice(
                        "Orden",
                        filters.sort,
                        listOf("featured", "low", "high", "name"),
                        mapOf(
                            "featured" to "Destacadas",
                            "low" to "Menor precio",
                            "high" to "Mayor precio",
                            "name" to "Nombre",
                        ),
                    ) {
                        filters = filters.copy(sort = it)
                    }
                    TextButton(onClick = { filters = Filters() }) { Text("Limpiar filtros") }
                }
                Text(
                    "${products.size} skins",
                    modifier = Modifier.padding(top = 12.dp),
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
        if (state.loading)
            item(span = { GridItemSpan(maxLineSpan) }) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
            }
        if (!state.loading && products.isEmpty())
            item(span = { GridItemSpan(maxLineSpan) }) {
                EmptyState(
                    "Sin resultados",
                    "Cambia los filtros para ver más skins.",
                    "Actualizar",
                    onRefresh,
                )
            }
        items(products, key = { it.id }) { p ->
            ProductTile(
                p,
                preferences.currency,
                image(p.image),
                { onOpen(p.id) },
                { onAdd(p.id) },
                state.busy || state.offline,
            )
        }
    }
}
