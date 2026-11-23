package cl.skinmarket.app

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

/** Ejecutar con Internet deshabilitado: no consulta el servidor. */
class DemoJourneyTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private fun app() = compose.activity.application as SkinMarketApp

    private fun tab(name: String) {
        compose
            .onNode(
                hasClickAction() and hasAnyDescendant(hasContentDescription(name)),
                useUnmergedTree = true,
            )
            .performSemanticsAction(SemanticsActions.OnClick)
    }

    private fun awaitText(text: String) {
        compose.waitUntil(15000) {
            compose.onAllNodesWithText(text).fetchSemanticsNodes().size == 1
        }
    }

    private fun activate(text: String) {
        awaitText(text)
        compose
            .onNodeWithText(text)
            .performScrollTo()
            .performSemanticsAction(SemanticsActions.OnClick)
    }

    private fun shot(name: String) {
        compose.waitForIdle()
        android.os.SystemClock.sleep(700)
        val dir =
            InstrumentationRegistry.getArguments().getString("additionalTestOutputDir")?.let(::File)
                ?: compose.activity.getExternalFilesDir("screenshots")
        val file = File(dir, "$name.png")
        file.parentFile?.mkdirs()
        InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot().let { b ->
            file.outputStream().use {
                b.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
            }
        }
    }

    @Test
    fun localCatalogCustomerPurchaseAndAdminRoles() {
        assertTrue(app().container.demo)
        compose.waitUntil(45000) {
            !app().container.market.state.value.loading &&
                app().container.market.state.value.products.isNotEmpty()
        }
        compose.onNodeWithText("DEMO LOCAL · SIN SERVIDOR").assertExists()
        compose.onNodeWithText("Mercado de skins").assertExists()
        compose.onNodeWithContentDescription("Inicio").assertDoesNotExist()
        compose.onNodeWithContentDescription("Mostrar filtros").performClick()
        compose.onNodeWithText("Colección").assertExists()
        compose.onNodeWithText("Exterior").assertExists()
        compose.onNodeWithContentDescription("Ocultar filtros").performClick()
        shot("00-demo-catalogo")
        tab("Perfil")
        if (app().container.market.state.value.user != null) {
            activate("Cerrar sesión")
            compose.waitUntil(10000) { app().container.market.state.value.user == null }
        }
        awaitText("Iniciar sesión / Registrarse")
        compose.onNodeWithText("Iniciar sesión / Registrarse").performClick()
        compose.onNodeWithText("Cliente demo").assertIsDisplayed()
        compose.onNodeWithText("Admin demo").assertIsDisplayed()
        shot("03-demo-acceso")
        compose.onNodeWithText("Cliente demo").performScrollTo().performClick()
        compose.waitUntil(30000) {
            app().container.market.state.value.user != null &&
                !app().container.market.state.value.busy
        }
        assertFalse(app().container.market.state.value.user!!.isAdmin)
        compose.onNodeWithText("Buscar skin").performTextInput("Asiimov")
        compose.onAllNodesWithText("Añadir", substring = false)[0].performClick()
        compose.waitUntil(10000) {
            app().container.market.state.value.cart.isNotEmpty() &&
                !app().container.market.state.value.busy
        }
        tab("Carrito")
        awaitText("Confirmar compra")
        compose.onNodeWithText("Confirmar compra").performScrollTo().performClick()
        compose.onNodeWithText("Comprar ahora").performClick()
        compose.waitUntil(15000) {
            app().container.market.state.value.orders.isNotEmpty() &&
                !app().container.market.state.value.busy
        }
        tab("Inventario")
        awaitText("Mi inventario.")
        shot("01-demo-inventario")
        compose.onNodeWithText("Compras", substring = false).performClick()
        awaitText("Mis compras.")
        compose.onNodeWithText("Ver comprobante QR").assertDoesNotExist()
        shot("06-demo-compras")
        tab("Perfil")
        awaitText("Cerrar sesión")
        compose.onNodeWithText("Cámara").assertDoesNotExist()
        compose.onNodeWithText("Galería").assertDoesNotExist()
        compose.onNodeWithText("Mis favoritos").assertDoesNotExist()
        compose.onNodeWithText("Avisos de compras").assertDoesNotExist()
        compose.onNodeWithText("Administración").assertDoesNotExist()
        shot("04-demo-perfil")
        activate("Cerrar sesión")
        compose.waitUntil(10000) { app().container.market.state.value.user == null }
        activate("Iniciar sesión / Registrarse")
        activate("Admin demo")
        compose.waitUntil(30000) {
            app().container.market.state.value.user?.isAdmin == true &&
                !app().container.market.state.value.busy
        }
        tab("Perfil")
        awaitText("Administración")
        activate("Administración")
        awaitText("Administración.")
        shot("02-demo-admin")
        assertTrue(app().container.market.state.value.users.isNotEmpty())
    }
}
