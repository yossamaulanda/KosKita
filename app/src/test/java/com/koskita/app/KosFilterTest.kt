package com.koskita.app

import com.koskita.app.data.model.Kos
import com.koskita.app.data.model.VerificationStatus
import com.koskita.app.utils.KosFilter
import com.koskita.app.utils.SearchFilters
import com.koskita.app.utils.SortOption
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class KosFilterTest {
    private val list = listOf(
        Kos(kosId = "a", name = "Kos Melati", area = "Sardonoharjo", price = 1_450_000, facilities = listOf("WiFi", "AC"),
            verificationStatus = VerificationStatus.VERIFIED, rating = 4.8, availableRooms = 2),
        Kos(kosId = "b", name = "Kos Murah", area = "Sardonoharjo", price = 450_000, facilities = listOf("WiFi"),
            verificationStatus = VerificationStatus.PENDING, rating = 0.0, availableRooms = 5),
        Kos(kosId = "c", name = "Griya", area = "Besi", price = 1_200_000, facilities = listOf("WiFi", "AC"),
            verificationStatus = VerificationStatus.VERIFIED, rating = 4.5, availableRooms = 0)
    )

    @Test fun queryMatchesNameAndArea() {
        assertEquals(listOf("a", "b"), KosFilter.apply(list, SearchFilters(query = "sardonoharjo")).map { it.kosId }.sorted())
    }

    @Test fun priceRange() {
        val r = KosFilter.apply(list, SearchFilters(minPrice = 1_000_000, maxPrice = 1_300_000))
        assertEquals(listOf("c"), r.map { it.kosId })
    }

    @Test fun verifiedOnlyNeverReturnsUnverified() {
        val r = KosFilter.apply(list, SearchFilters(verifiedOnly = true))
        assertFalse(r.any { it.verificationStatus != VerificationStatus.VERIFIED })
    }

    @Test fun inactiveKosNeverShowsBadge() {
        val inactive = list[0].copy(isActive = false)
        assertFalse(inactive.showVerifiedBadge)
    }

    @Test fun facilitiesMustAllMatch() {
        val r = KosFilter.apply(list, SearchFilters(facilities = setOf("WiFi", "AC")))
        assertEquals(setOf("a", "c"), r.map { it.kosId }.toSet())
    }

    @Test fun sortByPriceAscending() {
        val r = KosFilter.apply(list, SearchFilters(sort = SortOption.PRICE_ASC))
        assertEquals(listOf("b", "c", "a"), r.map { it.kosId })
    }

    @Test fun availableOnly() {
        val r = KosFilter.apply(list, SearchFilters(availableOnly = true))
        assertFalse(r.any { it.availableRooms == 0 })
    }
}
