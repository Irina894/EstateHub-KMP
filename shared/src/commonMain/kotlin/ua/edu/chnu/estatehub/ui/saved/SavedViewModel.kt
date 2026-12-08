package ua.edu.chnu.estatehub.ui.saved

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import ua.edu.chnu.estatehub.domain.model.Listing
import ua.edu.chnu.estatehub.domain.model.RealtorListings
import ua.edu.chnu.estatehub.domain.usecase.ObserveFavoritesUseCase
import ua.edu.chnu.estatehub.domain.usecase.ObserveRealtorsWithListingsUseCase
import ua.edu.chnu.estatehub.domain.usecase.ObserveSavedListingsUseCase
import ua.edu.chnu.estatehub.domain.usecase.ToggleFavoriteUseCase

/** Друга сторінка: результати SQL-запитів до БД (1:1 і 1:N) у вигляді потоків, що оновлюються самі. */
class SavedViewModel(
    observeSaved: ObserveSavedListingsUseCase,
    observeRealtors: ObserveRealtorsWithListingsUseCase,
    observeFavorites: ObserveFavoritesUseCase,
    private val toggleFavorite: ToggleFavoriteUseCase,
) : ViewModel() {

    /** null - дані з БД ще читаються (показуємо індикатор), порожній список - нічого не збережено. */
    val saved: StateFlow<List<Listing>?> = observeSaved()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val realtors: StateFlow<List<RealtorListings>> = observeRealtors()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val favoriteIds: StateFlow<Set<Long>> = observeFavorites()

    private val selectedId = MutableStateFlow<Long?>(null)

    /** Відкрите оголошення (панель деталей). Якщо його видалили з БД, воно зникає зі списку й закривається. */
    val selected: StateFlow<Listing?> = combine(saved, selectedId) { list, id ->
        list?.firstOrNull { it.id == id }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun select(listing: Listing) {
        selectedId.value = listing.id
    }

    fun clearSelection() {
        selectedId.value = null
    }

    fun toggleFavorite(listing: Listing) = toggleFavorite.invoke(listing)
}
