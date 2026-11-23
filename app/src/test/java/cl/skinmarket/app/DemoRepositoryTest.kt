package cl.skinmarket.app

import cl.skinmarket.app.data.model.*
import cl.skinmarket.app.data.remote.*
import cl.skinmarket.app.data.repository.*
import java.math.BigDecimal
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class MemoryDemoStore : DemoStore {
    var saved: DemoData? = null
    var fail = false

    override suspend fun read() = saved

    override suspend fun write(data: DemoData) {
        check(!fail) { "Error de almacenamiento" }
        saved = data
    }
}

class DemoRepositoryTest {
    private val product =
        Product(
            id = "p",
            name = "AK | Demo",
            weapon = "AK",
            finish = "Demo",
            price = BigDecimal("10.00"),
            stock = 2,
            image = "images/skins/skin.png",
            category = "Rifles",
            rarity = "Covert",
        )

    private fun repo(store: MemoryDemoStore = MemoryDemoStore()) =
        DemoMarketRepository(store) { listOf(product) }

    @Test
    fun startsWithLocalCatalogAndTwoRoles() = runTest {
        val store = MemoryDemoStore()
        val r = repo(store)
        r.refresh()
        assertEquals(1, r.state.value.products.size)
        assertEquals(setOf("CLIENTE", "ADMIN"), store.saved!!.users.map { it.role }.toSet())
        assertFalse(r.state.value.offline)
    }

    @Test
    fun customerLoginWorksWithoutNetwork() = runTest {
        val r = repo()
        r.login("CLIENTE@skinmarket.cl", "Cliente123")
        assertEquals("CLIENTE", r.state.value.user?.role)
        assertTrue(r.state.value.users.isEmpty())
    }

    @Test
    fun adminCanAccessUsers() = runTest {
        val r = repo()
        r.login("admin@skinmarket.cl", "Admin123")
        assertTrue(r.state.value.user!!.isAdmin)
        assertEquals(2, r.state.value.users.size)
    }

    @Test
    fun wrongPasswordRejected() = runTest {
        val r = repo()
        r.login("cliente@skinmarket.cl", "Wrong123")
        assertNull(r.state.value.user)
        assertNotNull(r.state.value.error)
    }

    @Test
    fun registrationIsAlwaysCustomerAndEmailUnique() = runTest {
        val r = repo()
        r.register("Nuevo", "new@example.com", "Valid123")
        assertEquals("CLIENTE", r.state.value.user?.role)
        r.register("Otro", "NEW@example.com", "Valid123")
        assertTrue(r.state.value.error!!.contains("registrado"))
    }

    @Test
    fun purchasePersistsAndRestoresSessionAndInventory() = runTest {
        val s = MemoryDemoStore()
        val r = repo(s)
        r.login("cliente@skinmarket.cl", "Cliente123")
        r.add("p")
        r.buy()
        val restored = repo(s)
        restored.refresh()
        assertEquals(1, restored.state.value.inventory.size)
        assertEquals(BigDecimal("12490.00"), restored.state.value.user?.balance)
        assertEquals(1, restored.state.value.products[0].stock)
        assertTrue(restored.state.value.cart.isEmpty())
    }

    @Test
    fun insufficientStockCannotChangeCart() = runTest {
        val r = repo()
        r.login("cliente@skinmarket.cl", "Cliente123")
        r.quantity("p", 3)
        assertTrue(r.state.value.cart.isEmpty())
        assertNotNull(r.state.value.error)
    }

    @Test
    fun insufficientBalanceRollsBackPurchase() = runTest {
        val s = MemoryDemoStore()
        val r = repo(s)
        r.refresh()
        s.saved = s.saved!!.copy(users = s.saved!!.users.map { it.copy(balance = BigDecimal.ZERO) })
        val empty = repo(s)
        empty.login("cliente@skinmarket.cl", "Cliente123")
        empty.add("p")
        empty.buy()
        assertTrue(empty.state.value.orders.isEmpty())
        assertEquals(2, empty.state.value.products[0].stock)
        assertEquals(1, empty.state.value.cart.size)
    }

    @Test
    fun customerCannotManageProductsOrUsers() = runTest {
        val r = repo()
        r.login("cliente@skinmarket.cl", "Cliente123")
        r.deleteProduct("p")
        assertEquals(1, r.state.value.products.size)
        assertTrue(r.state.value.error!!.contains("administradores"))
        r.deleteUser("demo-admin")
        assertNotNull(r.state.value.error)
    }

    @Test
    fun adminCrudAndSelfProtection() = runTest {
        val r = repo()
        r.login("admin@skinmarket.cl", "Admin123")
        r.saveUser(null, UserRequest("Nuevo", "new@example.com", "CLIENTE", false, "Valid123"))
        val id = r.state.value.users.first { it.email == "new@example.com" }.id
        r.deleteUser(id)
        assertEquals(2, r.state.value.users.size)
        r.deleteUser("demo-admin")
        assertNotNull(r.state.value.error)
        r.saveUser("demo-admin", UserRequest("Admin", "admin@skinmarket.cl", "CLIENTE", false))
        assertTrue(r.state.value.user!!.isAdmin)
    }

    @Test
    fun blockedCustomerCannotLogin() = runTest {
        val r = repo()
        r.login("admin@skinmarket.cl", "Admin123")
        r.saveUser("demo-client", UserRequest("Cliente", "cliente@skinmarket.cl", "CLIENTE", true))
        r.logout()
        r.login("cliente@skinmarket.cl", "Cliente123")
        assertNull(r.state.value.user)
    }

    @Test
    fun storedCredentialsAreSaltedHashes() = runTest {
        val s = MemoryDemoStore()
        val r = repo(s)
        r.refresh()
        val c = s.saved!!.credentials.values.toList()
        assertNotEquals(c[0].salt, c[1].salt)
        assertFalse(c.any { it.hash == "Cliente123" || it.hash == "Admin123" })
    }

    @Test
    fun failedStorageDoesNotCommitAnOperation() = runTest {
        val s = MemoryDemoStore()
        val r = repo(s)
        r.login("cliente@skinmarket.cl", "Cliente123")
        s.fail = true
        r.add("p")
        assertTrue(r.state.value.cart.isEmpty())
        assertTrue(s.saved!!.carts.isEmpty())
        assertNotNull(r.state.value.error)
    }
}
