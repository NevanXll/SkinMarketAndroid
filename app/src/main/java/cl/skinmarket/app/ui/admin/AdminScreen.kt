package cl.skinmarket.app.ui.admin

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cl.skinmarket.app.data.model.*
import cl.skinmarket.app.ui.components.*
import cl.skinmarket.app.util.money
import java.math.BigDecimal

@Composable
fun AdminScreen(market: MarketState, form: AdminUiState, vm: AdminViewModel, currency: String) {
    if (market.user?.isAdmin != true) {
        EmptyState("Acceso restringido", "Esta sección es exclusiva para administradores.")
        return
    }
    var tab by remember { mutableStateOf("Resumen") }
    var search by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }
    LazyColumn(
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            PageHeading(
                "CONTROL DEL MERCADO",
                "Administración.",
                "Gestiona el catálogo y los usuarios.",
            )
            Choice("Secciones", tab, listOf("Resumen", "Productos", "Usuarios")) { tab = it }
        }
        if (tab == "Resumen") {
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text("VENTAS VIRTUALES", style = MaterialTheme.typography.labelMedium)
                        Text(
                            money(
                                market.adminOrders.fold(BigDecimal.ZERO) { s, o -> s + o.total },
                                currency,
                            ),
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            "${market.adminOrders.size} compras · ${market.users.size} usuarios · ${market.products.size} productos"
                        )
                    }
                }
            }
            item {
                Text("Stock por categoría", style = MaterialTheme.typography.titleLarge)
                val groups =
                    market.products
                        .groupBy { it.category }
                        .mapValues { it.value.sumOf { p -> p.stock } }
                val max = groups.values.maxOrNull()?.coerceAtLeast(1) ?: 1
                groups.forEach { (name, stock) ->
                    Column(Modifier.padding(vertical = 8.dp)) {
                        Text("$name · $stock")
                        LinearProgressIndicator(
                            progress = { stock.toFloat() / max },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
            item {
                Text("Skins más vendidas", style = MaterialTheme.typography.titleLarge)
                val sales =
                    market.adminOrders
                        .flatMap { it.items }
                        .groupBy { it.name }
                        .mapValues { it.value.sumOf { p -> p.quantity } }
                        .toList()
                        .sortedByDescending { it.second }
                        .take(5)
                if (sales.isEmpty()) Text("No hay compras registradas.")
                else
                    sales.forEach { (name, units) ->
                        Text(
                            "$name · $units unidades",
                            modifier = Modifier.padding(vertical = 6.dp),
                        )
                    }
            }
            item { Text("Últimas compras", style = MaterialTheme.typography.titleLarge) }
            items(market.adminOrders.take(5), key = { it.id }) { o ->
                ListItem(
                    headlineContent = { Text("Pedido ${o.id.take(8)}") },
                    supportingContent = { Text(o.date.take(19)) },
                    trailingContent = { Text(money(o.total, currency)) },
                )
            }
        } else {
            item {
                Field(search, { search = it }, "Buscar ${tab.lowercase()}")
                Button(
                    onClick = {
                        if (tab == "Productos")
                            vm.product(
                                ProductForm(image = market.products.firstOrNull()?.image ?: "")
                            )
                        else vm.user(UserForm())
                    },
                    enabled = !market.busy,
                ) {
                    Text(if (tab == "Productos") "Nuevo producto" else "Nuevo usuario")
                }
            }
            if (tab == "Productos")
                items(market.products.filter { it.name.contains(search, true) }, key = { it.id }) {
                    p ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(
                            Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(p.name, fontWeight = FontWeight.Bold)
                            Text("${money(p.price,currency)} · Stock: ${p.stock}")
                            Row {
                                TextButton(onClick = { vm.edit(p) }, enabled = !market.busy) {
                                    Text("Editar")
                                }
                                TextButton(
                                    onClick = {
                                        confirmation =
                                            "Eliminar ${p.name} del catálogo. Las compras anteriores se conservarán." to
                                                {
                                                    vm.deleteProduct(p.id)
                                                }
                                    },
                                    enabled = !market.busy,
                                ) {
                                    Text("Eliminar")
                                }
                            }
                        }
                    }
                }
            else
                items(
                    market.users.filter { "${it.name} ${it.email}".contains(search, true) },
                    key = { it.id },
                ) { u ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(
                            Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(u.name, fontWeight = FontWeight.Bold)
                            Text(u.email)
                            Text("${u.role} · ${if(u.blocked)"Bloqueado" else "Activo"}")
                            FlowRow {
                                TextButton(onClick = { vm.edit(u) }, enabled = !market.busy) {
                                    Text("Editar")
                                }
                                TextButton(
                                    onClick = {
                                        confirmation =
                                            "¿${if(u.blocked)"Desbloquear" else "Bloquear"} a ${u.name}?" to
                                                {
                                                    vm.block(u)
                                                }
                                    },
                                    enabled = u.id != market.user.id && !market.busy,
                                ) {
                                    Text(if (u.blocked) "Activar" else "Bloquear")
                                }
                                TextButton(
                                    onClick = {
                                        confirmation =
                                            "Eliminar a ${u.name}. Las cuentas con compras no se pueden eliminar." to
                                                {
                                                    vm.deleteUser(u.id)
                                                }
                                    },
                                    enabled = u.id != market.user.id && !market.busy,
                                ) {
                                    Text("Eliminar")
                                }
                            }
                        }
                    }
                }
        }
    }
    form.product?.let { p ->
        AlertDialog(
            onDismissRequest = { if (!market.busy) vm.product(null) },
            title = { Text(if (p.id == null) "Nuevo producto" else "Editar producto") },
            text = {
                Column(
                    Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Field(
                        p.name,
                        { vm.product(p.copy(name = it)) },
                        "Nombre (arma | acabado)",
                        form.errors["name"],
                    )
                    Field(
                        p.price,
                        { vm.product(p.copy(price = it)) },
                        "Precio USD",
                        form.errors["price"],
                    )
                    Field(
                        p.stock,
                        { vm.product(p.copy(stock = it)) },
                        "Stock",
                        form.errors["stock"],
                    )
                    Choice(
                        "Categoría",
                        p.category,
                        listOf("Rifles", "Pistolas", "Cuchillos", "Subfusiles", "Pesadas"),
                    ) {
                        vm.product(p.copy(category = it))
                    }
                    Choice(
                        "Rareza",
                        p.rarity,
                        listOf("Covert", "Classified", "Restricted", "Mil-Spec Grade", "Contraband"),
                    ) {
                        vm.product(p.copy(rarity = it))
                    }
                    Field(p.collection, { vm.product(p.copy(collection = it)) }, "Colección")
                    Choice(
                        "Exterior",
                        p.wear,
                        listOf(
                            "Factory New",
                            "Minimal Wear",
                            "Field-Tested",
                            "Well-Worn",
                            "Battle-Scarred",
                        ),
                    ) {
                        vm.product(p.copy(wear = it))
                    }
                    Field(
                        p.image,
                        { vm.product(p.copy(image = it)) },
                        "Imagen HTTPS o ruta del catálogo",
                        form.errors["image"],
                    )
                    Row {
                        Text("Destacada", Modifier.weight(1f))
                        Switch(p.featured, { vm.product(p.copy(featured = it)) })
                    }
                    market.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {
                TextButton(onClick = vm::saveProduct, enabled = !market.busy) {
                    Text("Guardar producto")
                }
            },
            dismissButton = {
                TextButton(onClick = { vm.product(null) }, enabled = !market.busy) {
                    Text("Cancelar")
                }
            },
        )
    }
    form.user?.let { u ->
        AlertDialog(
            onDismissRequest = { if (!market.busy) vm.user(null) },
            title = { Text(if (u.id == null) "Nuevo usuario" else "Editar usuario") },
            text = {
                Column(
                    Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Field(u.name, { vm.user(u.copy(name = it)) }, "Nombre", form.errors["name"])
                    Field(
                        u.email,
                        { vm.user(u.copy(email = it)) },
                        "Correo electrónico",
                        form.errors["email"],
                    )
                    if (u.id == null)
                        OutlinedTextField(
                            value = u.password,
                            onValueChange = { vm.user(u.copy(password = it)) },
                            label = { Text("Contraseña inicial") },
                            visualTransformation =
                                androidx.compose.ui.text.input.PasswordVisualTransformation(),
                            supportingText = { form.errors["password"]?.let { Text(it) } },
                        )
                    if (u.id != market.user.id)
                        Choice("Rol", u.role, listOf("CLIENTE", "ADMIN")) {
                            vm.user(u.copy(role = it))
                        }
                    else Text("Conservas tu propio rol ADMIN.")
                    market.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {
                TextButton(onClick = vm::saveUser, enabled = !market.busy) {
                    Text("Guardar usuario")
                }
            },
            dismissButton = {
                TextButton(onClick = { vm.user(null) }, enabled = !market.busy) { Text("Cancelar") }
            },
        )
    }
    confirmation?.let { (text, action) ->
        AlertDialog(
            onDismissRequest = { confirmation = null },
            title = { Text("Confirmar acción") },
            text = { Text(text) },
            confirmButton = {
                TextButton(
                    onClick = {
                        action()
                        confirmation = null
                    },
                    enabled = !market.busy,
                ) {
                    Text("Confirmar")
                }
            },
            dismissButton = { TextButton(onClick = { confirmation = null }) { Text("Cancelar") } },
        )
    }
}
