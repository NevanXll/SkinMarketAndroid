package cl.skinmarket.app

import cl.skinmarket.app.data.auth.*
import cl.skinmarket.app.data.remote.*
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.*
import org.junit.*
import org.junit.Assert.*

class ApiClientTest {
    private lateinit var server: MockWebServer
    private lateinit var vault: MemorySessionVault
    private lateinit var client: ApiClient
    private val session =
        """{"accessToken":"new-token","expiresIn":900,"user":{"id":"u","name":"Alex","email":"alex@example.com","role":"CLIENTE","blocked":false,"balance":12500}}"""

    @Before
    fun setup() {
        server = MockWebServer()
        server.start()
        vault = MemorySessionVault()
        client = ApiClient(server.url("/api/v1/").toString(), vault)
    }

    @After
    fun close() {
        server.shutdown()
    }

    @Test
    fun sendsSecurityHeaderAndMemoryBearer() = runBlocking {
        vault.accessToken = "access"
        server.enqueue(MockResponse().setBody("[]"))
        client.api.products()
        val r = server.takeRequest()
        assertEquals("SkinMarket", r.getHeader("X-Requested-With"))
        assertEquals("Bearer access", r.getHeader("Authorization"))
    }

    @Test
    fun loginNeverSendsExpiredBearer() = runBlocking {
        vault.accessToken = "expired"
        server.enqueue(MockResponse().setBody(session))
        client.api.login(LoginRequest("alex@example.com", "Correct123"))
        assertNull(server.takeRequest().getHeader("Authorization"))
    }

    @Test
    fun loginNormalizesEmailAndKeepsTokenOnlyInMemory() = runBlocking {
        server.enqueue(MockResponse().setBody(session))
        val user = RemoteAuthRepository(client.api, vault).login(" ALEX@example.com ", "Correct123")
        assertEquals("u", user.id)
        assertEquals("new-token", vault.accessToken)
        assertTrue(server.takeRequest().body.readUtf8().contains("alex@example.com"))
    }

    @Test
    fun invalidFormNeverCallsNetwork() = runBlocking {
        try {
            RemoteAuthRepository(client.api, vault).login("invalid", "123")
            fail("Debe rechazar")
        } catch (_: IllegalArgumentException) {}
        assertEquals(0, server.requestCount)
    }

    @Test
    fun unauthorizedRequestRenewsAndRetriesOnce() = runBlocking {
        vault.accessToken = "old"
        server.enqueue(MockResponse().setResponseCode(401))
        server.enqueue(MockResponse().setBody(session))
        server.enqueue(MockResponse().setBody("[]"))
        client.api.orders()
        val first = server.takeRequest()
        val refresh = server.takeRequest()
        val retry = server.takeRequest()
        assertEquals("Bearer old", first.getHeader("Authorization"))
        assertEquals("/api/v1/auth/refresh", refresh.path)
        assertNull(refresh.getHeader("Authorization"))
        assertEquals("Bearer new-token", retry.getHeader("Authorization"))
    }

    @Test
    fun rejectedRefreshDoesNotLoop() = runBlocking {
        vault.accessToken = "old"
        server.enqueue(MockResponse().setResponseCode(401))
        server.enqueue(MockResponse().setResponseCode(401))
        try {
            client.api.orders()
            fail("Debe rechazar")
        } catch (e: retrofit2.HttpException) {
            assertEquals(401, e.code())
        }
        assertEquals(2, server.requestCount)
        assertNull(vault.accessToken)
    }

    @Test
    fun restoresUsingRefreshCookie() = runBlocking {
        vault.saveCookie("sm_refresh=opaque; Path=/api/v1/auth; Max-Age=600; HttpOnly")
        server.enqueue(MockResponse().setBody(session))
        assertNotNull(RemoteAuthRepository(client.api, vault).restore())
        assertTrue(server.takeRequest().getHeader("Cookie")!!.contains("opaque"))
    }

    @Test
    fun logoutClearsLocalSessionEvenWhenServerRejects() = runBlocking {
        vault.accessToken = "old"
        vault.saveCookie("sm_refresh=test; Path=/api/v1/auth")
        server.enqueue(MockResponse().setResponseCode(500))
        RemoteAuthRepository(client.api, vault).logout()
        assertNull(vault.accessToken)
        assertNull(vault.readCookie())
    }

    @Test
    fun relativeImageResolvesAgainstWebServer() {
        assertEquals(
            server.url("/images/skins/a.png").toString(),
            client.imageUrl("images/skins/a.png"),
        )
    }
}
