package cl.skinmarket.app.ui.detalle

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cl.skinmarket.app.ui.components.*
import cl.skinmarket.app.util.money
import coil3.compose.AsyncImage

@Composable
fun DetailScreen(
    state: DetailUiState,
    currency: String,
    image: (String) -> String,
    busy: Boolean,
    onAdd: () -> Unit,
    onRetry: () -> Unit,
) {
    when (state) {
        DetailUiState.Loading -> LinearProgressIndicator(Modifier.fillMaxWidth())
        is DetailUiState.Error ->
            EmptyState("Skin no disponible", state.message, "Reintentar", onRetry)
        is DetailUiState.Ready -> {
            val p = state.product
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                PageHeading(p.category, p.name, p.collection)
                AsyncImage(
                    model = image(p.image),
                    contentDescription = p.name,
                    modifier = Modifier.fillMaxWidth().height(240.dp),
                )
                Row {
                    AssistChip(onClick = {}, label = { Text(p.rarity) })
                    Spacer(Modifier.width(8.dp))
                    AssistChip(onClick = {}, label = { Text(p.wear) })
                }
                Text(
                    money(p.price, currency),
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text("Stock disponible: ${p.stock}")
                Text(
                    "El precio y el stock se comprueban nuevamente al comprar. Esta skin se añade a tu inventario académico, no a Steam.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Button(
                    onClick = onAdd,
                    enabled = p.stock > 0 && !busy,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Outlined.AddShoppingCart, null)
                    Text(if (p.stock > 0) " Añadir al carrito" else " Sin stock")
                }
            }
        }
    }
}
