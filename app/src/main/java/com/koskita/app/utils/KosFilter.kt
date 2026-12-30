package com.koskita.app.utils

import com.koskita.app.data.model.Kos
import com.koskita.app.data.model.KosType

enum class SortOption(val label: String) {
    RECOMMENDED("Rekomendasi"),
    PRICE_ASC("Harga terendah"),
    PRICE_DESC("Harga tertinggi"),
    RATING("Rating tertinggi")
}

data class SearchFilters(
    val query: String = "",
    val area: String? = null,
    val minPrice: Long? = null,
    val maxPrice: Long? = null,
    val facilities: Set<String> = emptySet(),
    val verifiedOnly: Boolean = false,
    val availableOnly: Boolean = false,
    val type: KosType? = null,
    val sort: SortOption = SortOption.RECOMMENDED
) {
    /** Jumlah filter aktif (tanpa kata kunci & urutan). */
    val activeCount: Int
        get() = listOf(
            area != null, minPrice != null, maxPrice != null, facilities.isNotEmpty(),
            verifiedOnly, availableOnly, type != null
        ).count { it }
}

/** Logika filter & urut kos — murni (tanpa Android) sehingga mudah diuji. */
object KosFilter {
    fun apply(list: List<Kos>, f: SearchFilters): List<Kos> {
        val q = f.query.trim().lowercase()
        val filtered = list.filter { kos ->
            (q.isEmpty() || kos.name.lowercase().contains(q) || kos.address.lowercase().contains(q) ||
                kos.area.lowercase().contains(q) || kos.campusDistance.lowercase().contains(q)) &&
                (f.area == null || kos.area.equals(f.area, ignoreCase = true)) &&
                (f.minPrice == null || kos.price >= f.minPrice) &&
                (f.maxPrice == null || kos.price <= f.maxPrice) &&
                kos.facilities.containsAll(f.facilities) &&
                (!f.verifiedOnly || kos.showVerifiedBadge) &&
                (!f.availableOnly || kos.availableRooms > 0) &&
                (f.type == null || kos.type == f.type)
        }
        return when (f.sort) {
            SortOption.RECOMMENDED -> filtered.sortedWith(
                compareByDescending<Kos> { it.showVerifiedBadge }.thenByDescending { it.rating }
            )
            SortOption.PRICE_ASC -> filtered.sortedBy { it.price }
            SortOption.PRICE_DESC -> filtered.sortedByDescending { it.price }
            SortOption.RATING -> filtered.sortedWith(
                compareByDescending<Kos> { it.rating }.thenByDescending { it.reviewCount }
            )
        }
    }
}
