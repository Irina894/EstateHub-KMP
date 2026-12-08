package ua.edu.chnu.estatehub

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import ua.edu.chnu.estatehub.domain.model.Listing
import ua.edu.chnu.estatehub.domain.model.ListingCategory
import ua.edu.chnu.estatehub.domain.repository.FavoritesRepository
import ua.edu.chnu.estatehub.domain.usecase.ObserveFavoritesUseCase
import ua.edu.chnu.estatehub.domain.usecase.ToggleFavoriteUseCase
import kotlin.test.Test
import kotlin.test.assertEquals

private class FakeFavoritesRepository : FavoritesRepository {
    private val ids = MutableStateFlow<Set<Long>>(emptySet())
    override val favoriteIds: StateFlow<Set<Long>> = ids
    override fun toggle(listing: Listing) {
        val id = listing.id
        ids.value = if (id in ids.value) ids.value - id else ids.value + id
    }
}

private fun listing(id: Long) = Listing(
    id = id, category = ListingCategory.APARTMENT, priceUsd = 50_000,
    city = "Чернівці", street = "вул. Головна, $id", areaM2 = 40,
)

class FavoritesUseCaseTests {
    @Test
    fun toggleAddsAndRemoves() {
        val repo = FakeFavoritesRepository()
        val observe = ObserveFavoritesUseCase(repo)
        val toggle = ToggleFavoriteUseCase(repo)

        toggle(listing(1))
        toggle(listing(3))
        assertEquals(setOf(1L, 3L), observe().value)
        toggle(listing(1))
        assertEquals(setOf(3L), observe().value)
    }
}
