package cl.skinmarket.app.ui.auth

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import cl.skinmarket.app.ui.components.*

@Composable
fun LoginScreen(
    state: AuthUiState,
    register: Boolean,
    error: String?,
    onField: (String, String) -> Unit,
    onSubmit: () -> Unit,
    onSwitch: () -> Unit,
    demo: Boolean = false,
) {
    var visible by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        PageHeading(
            "TU CUENTA SKINMARKET",
            if (register) "Empieza tu colección." else "Vuelve a la partida.",
            if (register) "Regístrate y recibe saldo virtual para explorar."
            else if (demo) "Prueba las cuentas locales de cliente y administrador."
            else "Usa la misma cuenta de la página web.",
        )
        if (demo && !register) {
            Text("Cuentas de demostración", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                    onClick = {
                        onField("email", "cliente@skinmarket.cl")
                        onField("password", "Cliente123")
                        onSubmit()
                    },
                    enabled = !state.busy,
                ) {
                    Text("Cliente demo")
                }
                FilledTonalButton(
                    onClick = {
                        onField("email", "admin@skinmarket.cl")
                        onField("password", "Admin123")
                        onSubmit()
                    },
                    enabled = !state.busy,
                ) {
                    Text("Admin demo")
                }
            }
        }
        if (register) Field(state.name, { onField("name", it) }, "Nombre", state.errors["name"])
        Field(state.email, { onField("email", it) }, "Correo electrónico", state.errors["email"], keyboardType = androidx.compose.ui.text.input.KeyboardType.Email)
        OutlinedTextField(
            value = state.password,
            onValueChange = { onField("password", it) },
            label = { Text("Contraseña") },
            singleLine = true,
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Password),
            visualTransformation =
                if (visible) VisualTransformation.None else PasswordVisualTransformation(),
            isError = state.errors["password"] != null,
            supportingText = { state.errors["password"]?.let { Text(it) } },
            trailingIcon = {
                IconButton(onClick = { visible = !visible }) {
                    Icon(
                        if (visible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                        "Mostrar u ocultar contraseña",
                    )
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
        if (error != null) Text(error, color = MaterialTheme.colorScheme.error)
        Button(
            onClick = onSubmit,
            enabled = !state.busy,
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        ) {
            if (state.busy) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
            else Text(if (register) "Crear cuenta" else "Iniciar sesión")
        }
        TextButton(onClick = onSwitch, modifier = Modifier.fillMaxWidth()) {
            Text(if (register) "Ya tengo una cuenta" else "Quiero registrarme")
        }
        HorizontalDivider()
        Text(
            if (demo)
                "Demostración sin Internet. Cuentas, saldo y compras se guardan en este teléfono. Usa contraseñas de prueba."
            else
                "Acceso protegido por el backend · BCrypt y JWT. Las compras son académicas; no se realizan pagos reales.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
