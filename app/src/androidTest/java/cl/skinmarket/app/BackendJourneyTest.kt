package cl.skinmarket.app

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.platform.app.InstrumentationRegistry
import cl.skinmarket.app.data.auth.MemorySessionVault
import cl.skinmarket.app.data.remote.ApiClient
import cl.skinmarket.app.data.remote.LoginRequest
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*

/** Requiere el backend SkinMarket activo; genera una cuenta QA y una compra virtual. */
class BackendJourneyTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private fun app() = compose.activity.application as SkinMarketApp

    private fun shot(name: String) {
        compose.waitForIdle()
        InstrumentationRegistry.getInstrumentation().waitForIdleSync()
        android.os.SystemClock.sleep(500)
        val output =
            InstrumentationRegistry.getArguments().getString("additionalTestOutputDir")?.let(::File)
                ?: compose.activity.getExternalFilesDir("screenshots")
        val file = File(output, "$name.png")
        file.parentFile?.mkdirs()
        val bitmap = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        file.outputStream().use {
            bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    @Test
    fun registerPurchaseAndVerifySameAccountThroughApi() {
        org.junit.Assume.assumeFalse("Prueba exclusiva del modo conectado", app().container.demo)
        compose.waitUntil(45000) {
            !app().container.market.state.value.loading &&
                app().container.market.state.value.products.isNotEmpty()
        }
        shot("01-mercado")
        compose.onNodeWithText("Perfil", useUnmergedTree = true).performClick()
        if (app().container.market.state.value.user != null) {
            compose.onNodeWithText("Cerrar sesión").performScrollTo().performClick()
            compose.waitUntil(10000) { app().container.market.state.value.user == null }
        }
        compose.onNodeWithText("Iniciar sesión / Registrarse").performClick()
        compose.onNodeWithText("Iniciar sesión", substring = false).performClick()
        compose.onNodeWithText("Ingresa un correo con @ y dominio válido.").assertExists()
        shot("02-validaciones")
        compose.onNodeWithText("Quiero registrarme").performScrollTo().performClick()
        val email = "qa-android-${System.currentTimeMillis()}@example.com"
        val password = "AndroidTest123"
        compose.onNodeWithText("Nombre", substring = false).performTextInput("Jugador Android")
        compose.onNodeWithText("Correo electrónico", substring = false).performTextInput(email)
        compose.onNodeWithText("Contraseña", substring = false).performTextInput(password)
        compose.runOnUiThread {
            WindowCompat.getInsetsController(
                    compose.activity.window,
                    compose.activity.window.decorView,
                )
                .hide(WindowInsetsCompat.Type.ime())
        }
        compose.onNodeWithText("Crear cuenta", substring = false).performScrollTo().performClick()
        shot("debug-registro")
        compose.waitUntil(60000) {
            app().container.market.state.value.user != null ||
                app().container.market.state.value.error != null
        }
        assertNotNull(
            "Registro: ${app().container.market.state.value.error}",
            app().container.market.state.value.user,
        )
        compose.waitUntil(20000) { !app().container.market.state.value.busy }
        val product =
            app().container.market.state.value.products.first {
                it.stock > 0 && it.price < app().container.market.state.value.user!!.balance
            }
        compose.onNodeWithText("Buscar skin").performTextInput(product.name)
        compose.onNodeWithText("Añadir", substring = false).performClick()
        compose.waitUntil(15000) {
            app().container.market.state.value.cart.isNotEmpty() &&
                !app().container.market.state.value.busy
        }
        compose.onNodeWithText("Carrito", useUnmergedTree = true).performClick()
        compose.onNodeWithText("Confirmar compra").performScrollTo().assertIsEnabled()
        shot("04-carrito")
        compose.onNodeWithText("Confirmar compra").performClick()
        compose.onNodeWithText("Comprar ahora").performClick()
        compose.waitUntil(20000) {
            app().container.market.state.value.orders.isNotEmpty() &&
                !app().container.market.state.value.busy
        }
        compose.onNodeWithText("Inventario", useUnmergedTree = true).performClick()
        compose.onNodeWithText(product.name).assertExists()
        shot("05-inventario")
        compose.onNodeWithText("Compras", substring = false).performClick()
        compose.onNodeWithText(product.name, substring = true).assertExists()
        shot("06-compras")
        runBlocking {
            val vault = MemorySessionVault()
            val remote = ApiClient(app().container.endpoint, vault)
            val session = remote.api.login(LoginRequest(email, password))
            vault.accessToken = session.accessToken
            assertEquals(app().container.market.state.value.user!!.id, remote.api.me().id)
            assertEquals(1, remote.api.orders().size)
            assertTrue(remote.api.inventory().any { it.id == product.id })
        }
    }
}
