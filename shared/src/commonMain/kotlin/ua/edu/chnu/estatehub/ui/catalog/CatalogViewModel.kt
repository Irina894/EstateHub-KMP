package ua.edu.chnu.estatehub.ui.catalog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.cachedIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import ua.edu.chnu.estatehub.domain.model.Listing
import ua.edu.chnu.estatehub.domain.usecase.GetCatalogPageUseCase
import ua.edu.chnu.estatehub.domain.usecase.ObserveFavoritesUseCase
import ua.edu.chnu.estatehub.domain.usecase.ToggleFavoriteUseCase

class CatalogViewModel(
    private val getPage: GetCatalogPageUseCase,
    observeFavorites: ObserveFavoritesUseCase,
    private val toggleFavorite: ToggleFavoriteUseCase,
) : ViewModel() {

    /**
     * Потік сторінок. cachedIn(viewModelScope) кешує вже завантажені сторінки,
     * тож при повороті екрана чи зміні розміру вікна список не вантажиться заново.
     */
    val listings: Flow<PagingData<Listing>> = Pager(
        config = PagingConfig(
            pageSize = PAGE_SIZE,
            initialLoadSize = PAGE_SIZE * 2,
            enablePlaceholders = false,
        ),
        pagingSourceFactory = { CatalogPagingSource(getPage) },
    ).flow.cachedIn(viewModelScope)

    private val _selected = MutableStateFlow<Listing?>(null)

    /** Обране оголошення для панелі деталей (list-detail). */
    val selected: StateFlow<Listing?> = _selected.asStateFlow()

    /** Ідентифікатори оголошень, збережених у БД: з них будується стан іконки (заповнена/контурна). */
    val favoriteIds: StateFlow<Set<Long>> =
        observeFavorites().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    fun select(listing: Listing) {
        _selected.value = listing
    }

    fun clearSelection() {
        _selected.value = null
    }

    fun toggleFavorite(listing: Listing) = toggleFavorite.invoke(listing)

    private companion object {
        const val PAGE_SIZE = 20
    }
}
