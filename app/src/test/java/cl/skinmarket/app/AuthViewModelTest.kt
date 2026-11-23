package cl.skinmarket.app

import cl.skinmarket.app.data.model.*
import cl.skinmarket.app.data.remote.*
import cl.skinmarket.app.data.repository.*
import cl.skinmarket.app.ui.auth.AuthViewModel
import java.lang.reflect.Proxy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.*
import org.junit.Assert.*

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun close() {
        Dispatchers.resetMain()
    }

    private fun repository(): MarketRepository {
        val auth = TestAuth()
        val api =
            Proxy.newProxyInstance(
                MarketApi::class.java.classLoader,
                arrayOf(MarketApi::class.java),
            ) { _, m, _ ->
                when (m.name) {
                    "products" -> emptyList<Product>()
                    "me" -> auth.user
                    else -> emptyList<Any>()
                }
            } as MarketApi
        return RemoteMarketRepository(api, auth, MemoryLocal(), "server")
    }

    @Test
    fun invalidSubmitShowsFieldErrorsWithoutBusyState() {
        val vm = AuthViewModel(repository())
        vm.submit(true)
        assertEquals(3, vm.state.value.errors.size)
        assertFalse(vm.state.value.busy)
    }

    @Test
    fun loginFieldsRemainInViewModel() {
        val vm = AuthViewModel(repository())
        vm.field("email", "alex@example.com")
        assertEquals("alex@example.com", vm.state.value.email)
    }

    @Test
    fun successfulLoginClearsPassword() =
        runTest(dispatcher) {
            val vm = AuthViewModel(repository())
            vm.field("email", "alex@example.com")
            vm.field("password", "Correct123")
            vm.submit(false)
            advanceUntilIdle()
            assertEquals("", vm.state.value.password)
            assertFalse(vm.state.value.busy)
        }
}
