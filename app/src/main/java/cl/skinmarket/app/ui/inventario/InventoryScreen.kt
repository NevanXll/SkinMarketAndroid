package cl.skinmarket.app.ui.inventario

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cl.skinmarket.app.data.model.*
import cl.skinmarket.app.ui.components.*
import cl.skinmarket.app.util.money
import coil3.compose.AsyncImage

@Composable
fun InventoryScreen(
    state: MarketState,
    currency: String,
    image: (String) -> String,
    onLogin: () -> Unit,
    onRefresh: () -> Unit,
) {
    var history by remember { mutableStateOf(false) }
    if (state.user == null) {
        EmptyState(
            "Tu colección empieza aquí",
            "Inicia sesión para ver inventario y compras.",
            "Iniciar sesión",
            onLogin,
        )
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            PageHeading(
                "TU ESPACIO PERSONAL",
                if (history) "Mis compras." else "Mi inventario.",
                "${state.inventory.sumOf{it.quantity}} skins · ${state.orders.size} compras",
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !history,
                    onClick = { history = false },
                    label = { Text("Inventario") },
                )
                FilterChip(
                    selected = history,
                    onClick = { history = true },
                    label = { Text("Compras") },
                )
                TextButton(onClick = onRefresh) { Text("Actualizar") }
            }
        }
        if ((if (history) state.orders.isEmpty() else state.inventory.isEmpty()))
            item {
                EmptyState(
                    "Todavía no hay adquisiciones",
                    "Tus compras confirmadas aparecerán aquí.",
                )
            }
        if (history)
            items(state.orders, key = { it.id }) { o ->
                Card(Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text("Pedido ${o.id.take(8)}", fontWeight = FontWeight.Bold)
                        Text(o.date.take(19).replace('T', ' '))
                        Text(money(o.total, currency), style = MaterialTheme.typography.titleLarge)
                        o.items.forEach {
                            Text(
                                "${it.quantity} × ${it.name}",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }
        else
            items(state.inventory, key = { "${it.orderId}:${it.id}" }) { p ->
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(16.dp)) {
                        AsyncImage(
                            model = image(p.image),
                            contentDescription = p.name,
                            modifier = Modifier.size(96.dp),
                        )
                        Column(Modifier.weight(1f)) {
                            Text(p.name, fontWeight = FontWeight.Bold)
                            Text("Cantidad: ${p.quantity}")
                            Text(p.wear, style = MaterialTheme.typography.bodySmall)
                            Text(
                                money(p.price, currency),
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
    }
}
