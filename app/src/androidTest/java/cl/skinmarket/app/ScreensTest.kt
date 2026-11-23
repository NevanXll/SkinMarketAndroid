package cl.skinmarket.app

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import cl.skinmarket.app.data.model.*
import cl.skinmarket.app.ui.auth.*
import cl.skinmarket.app.ui.carrito.CartScreen
import cl.skinmarket.app.ui.theme.SkinMarketTheme
import org.junit.*
import org.junit.Assert.*

class ScreensTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun loginSubmitsThroughViewModelCallback() {
        var submitted = false
        compose.setContent {
            SkinMarketTheme {
                LoginScreen(AuthUiState(), false, null, { _, _ -> }, { submitted = true }, {})
            }
        }
        compose.onNodeWithText("Iniciar sesión").performClick()
        assertTrue(submitted)
    }

    @Test
    fun loginShowsFieldValidation() {
        compose.setContent {
            SkinMarketTheme {
                LoginScreen(
                    AuthUiState(errors = mapOf("email" to "Correo inválido")),
                    false,
                    null,
                    { _, _ -> },
                    {},
                    {},
                )
            }
        }
        compose.onNodeWithText("Correo inválido").assertIsDisplayed()
    }

    @Test
    fun unauthenticatedCartOffersLogin() {
        compose.setContent {
            SkinMarketTheme {
                CartScreen(MarketState(loading = false), "USD", { it }, { _, _ -> }, {}, {}, {})
            }
        }
        compose.onNodeWithText("Iniciar sesión").assertIsDisplayed()
    }
}
