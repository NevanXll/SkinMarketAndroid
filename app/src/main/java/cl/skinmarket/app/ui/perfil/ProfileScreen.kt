package cl.skinmarket.app.ui.perfil

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cl.skinmarket.app.data.model.*
import cl.skinmarket.app.ui.components.*
import cl.skinmarket.app.util.money

@Composable
fun ProfileScreen(
    state: MarketState,
    preferences: Preferences,
    endpoint: String,
    onPreferences: (Preferences) -> Unit,
    onLogin: () -> Unit,
    onLogout: () -> Unit,
    onAdmin: () -> Unit,
    onTopUp: (String) -> Unit,
    onEndpoint: (String) -> Unit,
    demo: Boolean = false,
) {
    var amount by remember { mutableStateOf("") }
    var connection by remember { mutableStateOf(false) }
    var server by remember(endpoint) { mutableStateOf(endpoint) }
    var connectionError by remember { mutableStateOf<String?>(null) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        PageHeading(
            "TU PERFIL",
            state.user?.name ?: "Juega con tu estilo.",
            state.user?.email
                ?: if (demo) "Usa una cuenta demo o crea una cuenta local."
                else "Conecta tu cuenta de SkinMarket.",
        )
        if (state.user == null)
            Button(onClick = onLogin, modifier = Modifier.fillMaxWidth()) {
                Text("Iniciar sesión / Registrarse")
            }
        else {
            Text(
                if (state.user.isAdmin) "ADMINISTRADOR" else "CLIENTE",
                color = MaterialTheme.colorScheme.primary,
            )
            if (state.user.isAdmin)
                Button(onClick = onAdmin, modifier = Modifier.fillMaxWidth()) {
                    Text("Administración")
                }
            TextButton(onClick = onLogout, enabled = !state.busy) { Text("Cerrar sesión") }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Saldo virtual", style = MaterialTheme.typography.labelLarge)
                    Text(
                        money(state.user.balance, preferences.currency),
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    Field(
                        amount,
                        { amount = it.replace(',', '.') },
                        "Recarga en USD",
                        keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal,
                    )
                    Button(
                        onClick = {
                            onTopUp(amount)
                            amount = ""
                        },
                        enabled = !state.busy,
                    ) {
                        Text("Recargar saldo virtual")
                    }
                    Text(
                        "Sin cobros reales. 1 USD = 950 CLP, tasa de demostración.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
        Choice("Moneda", preferences.currency, listOf("USD", "CLP")) {
            onPreferences(preferences.copy(currency = it))
        }
        Choice(
            "Apariencia",
            preferences.theme,
            listOf("dark", "light", "system"),
            mapOf("dark" to "Oscuro", "light" to "Claro", "system" to "Sistema"),
        ) {
            onPreferences(preferences.copy(theme = it))
        }
        TextButton(onClick = { connection = true }) { Text("Ajustes avanzados") }
        Text(
            if (demo)
                "Todos los datos de la demo se guardan en este dispositivo. No se sincronizan con la web. No hay pagos reales ni integración con Steam."
            else
                "Tus preferencias se guardan en este dispositivo. Cuentas, saldo y compras se guardan en el servidor. No hay integración con Steam ni pagos reales.",
            style = MaterialTheme.typography.bodySmall,
        )
    }
    if (connection)
        AlertDialog(
            onDismissRequest = { connection = false },
            title = { Text("Ajustes avanzados") },
            text = {
                Column {
                    Text("Conexión a SkinMarket")
                    Field(server, { server = it }, "URL base /api/v1/", connectionError)
                    Text(
                        "Cambiar servidor cierra la sesión local. Emulador: 10.0.2.2:8080. En producción usa HTTPS.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        try {
                            onEndpoint(server.trim())
                            connection = false
                        } catch (e: IllegalArgumentException) {
                            connectionError = e.message
                        }
                    }
                ) {
                    Text("Guardar y reconectar")
                }
            },
            dismissButton = {
                TextButton(onClick = { connection = false }) { Text("Cerrar") }
                if (!demo) TextButton(onClick = { onEndpoint("demo") }) { Text("Volver a la demo") }
            },
        )
}
