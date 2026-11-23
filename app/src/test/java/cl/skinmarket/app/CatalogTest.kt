package cl.skinmarket.app

import cl.skinmarket.app.data.model.*
import cl.skinmarket.app.util.*
import java.math.BigDecimal
import org.junit.Assert.*
import org.junit.Test

class CatalogTest {
    private val items =
        listOf(
            Product(
                id = "a",
                name = "AK | Dragón",
                category = "Rifles",
                rarity = "Covert",
                collection = "Bravo",
                wear = "Field-Tested",
                price = BigDecimal("10.10"),
                featured = true,
            ),
            Product(
                id = "b",
                name = "USP | Noche",
                category = "Pistolas",
                rarity = "Classified",
                collection = "Spectrum",
                wear = "Factory New",
                price = BigDecimal("5.20"),
            ),
        )

    @Test
    fun textFilterIgnoresCase() {
        assertEquals("a", filteredProducts(items, Filters(search = "dragón")).single().id)
    }

    @Test
    fun combinedFilters() {
        assertEquals(
            "b",
            filteredProducts(
                    items,
                    Filters(category = "Pistolas", rarity = "Classified", maxPrice = "6"),
                )
                .single()
                .id,
        )
    }

    @Test
    fun collectionWearAndPriceCanBeCombined() {
        val filters =
            Filters(
                collection = "Bravo",
                wear = "Field-Tested",
                minPrice = "10.10",
                maxPrice = "10.10",
            )
        assertEquals("a", filteredProducts(items, filters).single().id)
        assertTrue(filteredProducts(items, filters.copy(wear = "Factory New")).isEmpty())
        assertTrue(
            filteredProducts(items, filters.copy(minPrice = "10.11", maxPrice = "")).isEmpty()
        )
    }

    @Test
    fun ascendingPrice() {
        assertEquals(listOf("b", "a"), filteredProducts(items, Filters(sort = "low")).map { it.id })
    }

    @Test
    fun descendingPrice() {
        assertEquals("a", filteredProducts(items, Filters(sort = "high")).first().id)
    }

    @Test
    fun noResults() {
        assertTrue(filteredProducts(items, Filters(search = "imposible")).isEmpty())
    }

    @Test
    fun filteringDoesNotMutateOriginal() {
        filteredProducts(items, Filters(sort = "low"))
        assertEquals("a", items.first().id)
    }

    @Test
    fun decimalTotalsAreExact() {
        assertEquals(
            BigDecimal("35.50"),
            cartTotal(items, listOf(CartLine("a", 3), CartLine("b", 1))),
        )
    }

    @Test
    fun missingProductDoesNotCrashTotals() {
        assertEquals(BigDecimal.ZERO, cartTotal(items, listOf(CartLine("deleted", 1))))
    }

    @Test
    fun clpUsesDocumentedRate() {
        assertTrue(money(BigDecimal.ONE, "CLP").contains("950"))
    }

    @Test
    fun onlyActiveAdminHasAdminAccess() {
        assertTrue(User(role = "ADMIN").isAdmin)
        assertFalse(User(role = "ADMIN", blocked = true).isAdmin)
        assertFalse(User().isAdmin)
    }
}
