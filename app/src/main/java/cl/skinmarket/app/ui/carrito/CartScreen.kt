package cl.skinmarket.app.ui.carrito

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cl.skinmarket.app.data.model.*
import cl.skinmarket.app.ui.components.*
import cl.skinmarket.app.util.*
import coil3.compose.AsyncImage

@Composable
fun CartScreen(
    state: MarketState,
    currency: String,
    image: (String) -> String,
    onQuantity: (String, Int) -> Unit,
    onBuy: () -> Unit,
    onLogin: () -> Unit,
    onMarket: () -> Unit,
) {
    var confirm by remember { mutableStateOf(false) }
    if (state.user == null) {
        EmptyState(
            "Tu carrito te espera",
            "Inicia sesión para guardar tus skins y comprar.",
            "Iniciar sesión",
            onLogin,
        )
        return
    }
    val total = cartTotal(state.products, state.cart)
    val shortage =
        state.cart.any { line ->
            state.products.find { it.id == line.productId }?.stock?.let { it < line.quantity }
                ?: true
        }
    LazyColumn(
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            PageHeading(
                "TU PRÓXIMA JUGADA",
                "Carrito de compras.",
                "Revisa los artículos antes de confirmar.",
            )
        }
        if (state.cart.isEmpty())
            item {
                EmptyState(
                    "Carrito vacío",
                    "Explora el mercado y elige tu próxima skin.",
                    "Explorar",
                    onMarket,
                )
            }
        items(state.cart, key = { it.productId }) { line ->
            val p = state.products.find { it.id == line.productId }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row {
                        AsyncImage(
                            model = p?.let { image(it.image) },
                            contentDescription = p?.name,
                            modifier = Modifier.size(78.dp),
                        )
                        Column(Modifier.weight(1f)) {
                            Text(p?.name ?: "Producto no disponible", fontWeight = FontWeight.Bold)
                            Text(money(p?.price ?: java.math.BigDecimal.ZERO, currency))
                        }
                    }
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        OutlinedIconButton(
                            onClick = { onQuantity(line.productId, line.quantity - 1) },
                            enabled = !state.busy,
                        ) {
                            Icon(Icons.Outlined.Remove, "Reducir cantidad")
                        }
                        Text("${line.quantity}", modifier = Modifier.padding(horizontal = 18.dp))
                        OutlinedIconButton(
                            onClick = { onQuantity(line.productId, line.quantity + 1) },
                            enabled = !state.busy && line.quantity < (p?.stock ?: 0),
                        ) {
                            Icon(Icons.Outlined.Add, "Aumentar cantidad")
                        }
                        Spacer(Modifier.weight(1f))
                        IconButton(
                            onClick = { onQuantity(line.productId, 0) },
                            enabled = !state.busy,
                        ) {
                            Icon(Icons.Outlined.DeleteOutline, "Quitar artículo")
                        }
                    }
                }
            }
        }
        if (state.cart.isNotEmpty())
            item {
                Card {
                    Column(
                        Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            "Resumen",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            "Total: ${money(total,currency)}",
                            style = MaterialTheme.typography.headlineSmall,
                        )
                        Text("Saldo: ${money(state.user.balance,currency)}")
                        if (total > state.user.balance)
                            Text(
                                "Saldo insuficiente. Recarga saldo virtual desde tu perfil.",
                                color = MaterialTheme.colorScheme.error,
                            )
                        if (shortage)
                            Text(
                                "Stock insuficiente. Revisa las cantidades.",
                                color = MaterialTheme.colorScheme.error,
                            )
                        Button(
                            onClick = { confirm = true },
                            enabled =
                                !state.busy &&
                                    !state.offline &&
                                    !shortage &&
                                    total <= state.user.balance,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(if (state.busy) "Procesando…" else "Confirmar compra")
                        }
                        Text(
                            "Compra académica con saldo virtual. No se cobra dinero real.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
    }
    if (confirm)
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("¿Confirmar compra?") },
            text = {
                Text(
                    "Se descontarán ${money(total,currency)} de tu saldo virtual y las skins se añadirán al inventario."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirm = false
                        onBuy()
                    }
                ) {
                    Text("Comprar ahora")
                }
            },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancelar") } },
        )
}
