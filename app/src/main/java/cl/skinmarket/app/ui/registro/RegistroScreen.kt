package cl.skinmarket.app.ui.registro

import androidx.compose.runtime.Composable
import cl.skinmarket.app.ui.auth.*

@Composable
fun RegistroScreen(
    state: AuthUiState,
    error: String?,
    onField: (String, String) -> Unit,
    onSubmit: () -> Unit,
    onLogin: () -> Unit,
    demo: Boolean = false,
) = LoginScreen(state, true, error, onField, onSubmit, onLogin, demo)
