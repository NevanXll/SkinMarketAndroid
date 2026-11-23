package cl.skinmarket.app

import cl.skinmarket.app.util.*
import org.junit.Assert.*
import org.junit.Test

class ValidationTest {
    @Test
    fun emptyRegistrationRejectsAllRequiredFields() {
        assertEquals(3, Validation.auth("", "", "", true).size)
    }

    @Test
    fun emailRequiresDomain() {
        assertTrue(Validation.auth("Alex", "alex@localhost", "123456", true).containsKey("email"))
    }

    @Test
    fun validRegistrationPasses() {
        assertTrue(Validation.auth("Alex", "alex@example.com", "Correct123", true).isEmpty())
    }

    @Test
    fun loginDoesNotRequireName() {
        assertTrue(Validation.auth("", "alex@example.com", "Correct123", false).isEmpty())
    }

    @Test
    fun shortPasswordRejected() {
        assertTrue(
            Validation.auth("Alex", "alex@example.com", "12345", true).containsKey("password")
        )
    }

    @Test
    fun bcryptLimitCountsUtf8Bytes() {
        assertTrue(
            Validation.auth("Alex", "alex@example.com", "ñ".repeat(37), true)
                .containsKey("password")
        )
    }

    @Test
    fun whitespaceNameRejected() {
        assertTrue(
            Validation.auth("   ", "alex@example.com", "Correct123", true).containsKey("name")
        )
    }

    @Test
    fun negativePriceRejected() {
        assertTrue(
            Validation.product("AK Skin", "-1", "2", "https://example.com/x.png")
                .containsKey("price")
        )
    }

    @Test
    fun fractionalStockRejected() {
        assertTrue(
            Validation.product("AK Skin", "1", "1.5", "https://example.com/x.png")
                .containsKey("stock")
        )
    }

    @Test
    fun zeroValuesAllowed() {
        assertTrue(Validation.product("AK Skin", "0", "0", "images/skins/skin.png").isEmpty())
    }

    @Test
    fun pricePrecisionRejected() {
        assertTrue(
            Validation.product("AK Skin", "1.001", "1", "https://example.com/x.png")
                .containsKey("price")
        )
    }

    @Test
    fun unsafeImageRejected() {
        assertTrue(
            Validation.product("AK Skin", "1", "1", "http://example.com/x.png").containsKey("image")
        )
    }

    @Test
    fun htmlNameRejected() {
        assertTrue(Validation.product("<skin>", "1", "1", "images/skins/a.png").containsKey("name"))
    }

    @Test
    fun numericOverflowRejected() {
        assertTrue(
            Validation.product("AK Skin", "1", "99999999999999", "images/skins/a.png")
                .containsKey("stock")
        )
    }

    @Test
    fun searchStripsTagsAndPreservesSpanish() {
        assertEquals("AK Dragón", Validation.cleanSearch("<AK> Dragón!"))
    }

    @Test
    fun productionRequiresHttps() {
        assertFalse(Validation.endpoint("http://example.com/api/v1/", false))
        assertTrue(Validation.endpoint("https://example.com/api/v1/", false))
    }

    @Test
    fun debugAllowsEmulator() {
        assertTrue(Validation.endpoint("http://10.0.2.2:8080/api/v1/", true))
    }

    @Test
    fun endpointRejectsCredentialsAndWrongPaths() {
        assertFalse(Validation.endpoint("https://user:secret@example.com/api/v1/", false))
        assertFalse(Validation.endpoint("https://example.com/products", false))
    }
}
