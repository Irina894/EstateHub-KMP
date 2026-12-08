package ua.edu.chnu.estatehub.domain.usecase

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import ua.edu.chnu.estatehub.domain.model.Listing
import ua.edu.chnu.estatehub.domain.model.RealtorListings
import ua.edu.chnu.estatehub.domain.repository.FavoritesRepository
import ua.edu.chnu.estatehub.domain.repository.SavedListingsRepository

/** Ідентифікатори збережених оголошень: за ними список з мережі показує заповнену або контурну іконку. */
class ObserveFavoritesUseCase(private val repository: FavoritesRepository) {
    operator fun invoke(): StateFlow<Set<Long>> = repository.favoriteIds
}

/** Зберегти оголошення в БД або видалити, якщо воно вже збережене. */
class ToggleFavoriteUseCase(private val repository: FavoritesRepository) {
    operator fun invoke(listing: Listing) = repository.toggle(listing)
}

/** SQL-запит 1:1 для другої сторінки: збережені оголошення. */
class ObserveSavedListingsUseCase(private val repository: SavedListingsRepository) {
    operator fun invoke(): Flow<List<Listing>> = repository.observeSaved()
}

/** SQL-запит 1:N для другої сторінки: рієлтори та їхні збережені оголошення. */
class ObserveRealtorsWithListingsUseCase(private val repository: SavedListingsRepository) {
    operator fun invoke(): Flow<List<RealtorListings>> = repository.observeRealtors()
}
