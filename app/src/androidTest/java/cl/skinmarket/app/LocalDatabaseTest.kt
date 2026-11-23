package cl.skinmarket.app

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import cl.skinmarket.app.data.local.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LocalDatabaseTest {
    private lateinit var db: SkinMarketDatabase

    @Before
    fun setup() {
        db =
            Room.inMemoryDatabaseBuilder(
                    ApplicationProvider.getApplicationContext<Context>(),
                    SkinMarketDatabase::class.java,
                )
                .build()
    }

    @After
    fun close() {
        db.close()
    }

    @Test
    fun favoritesAreIsolatedByAccount() = runBlocking {
        db.marketDao().addFavorite(FavoriteEntity("alice", "skin"))
        assertEquals(listOf("skin"), db.marketDao().favorites("alice").first())
        assertTrue(db.marketDao().favorites("bob").first().isEmpty())
    }

    @Test
    fun duplicateFavoritesAreNotDuplicated() = runBlocking {
        repeat(2) { db.marketDao().addFavorite(FavoriteEntity("alice", "skin")) }
        assertEquals(1, db.marketDao().favorites("alice").first().size)
        db.marketDao().removeFavorite("alice", "skin")
        assertTrue(db.marketDao().favorites("alice").first().isEmpty())
    }

    @Test
    fun preferencesPersistPerAccount() = runBlocking {
        db.marketDao().savePreferences(PreferenceEntity("alice", currency = "CLP", theme = "light"))
        assertEquals("CLP", db.marketDao().preferences("alice").first()?.currency)
        assertNull(db.marketDao().preferences("bob").first())
    }

    @Test
    fun cacheIsIsolatedByServer() = runBlocking {
        db.marketDao().saveCache(CatalogCache("server-a", "[]", 123))
        assertEquals("[]", db.marketDao().cache("server-a")?.json)
        assertNull(db.marketDao().cache("server-b"))
    }

    @Test
    fun refreshIsEncryptedAndCanBeRestored() {
        val vault = AndroidSessionVault(ApplicationProvider.getApplicationContext())
        vault.saveCookie("sm_refresh=instrumented-token; Path=/api/v1/auth")
        assertTrue(vault.readCookie()!!.contains("instrumented-token"))
        val prefs =
            ApplicationProvider.getApplicationContext<Context>()
                .getSharedPreferences("session_encrypted", 0)
        assertFalse(prefs.getString("value", "")!!.contains("instrumented-token"))
        vault.clear()
        assertNull(vault.readCookie())
    }
}
