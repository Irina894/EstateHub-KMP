package ua.edu.chnu.estatehub.ui.catalog

import androidx.paging.PagingSource
import androidx.paging.PagingState
import ua.edu.chnu.estatehub.domain.model.Listing
import ua.edu.chnu.estatehub.domain.usecase.GetCatalogPageUseCase

/**
 * Ключ сторінки - offset (скільки оголошень уже завантажено). null означає "з початку".
 * Новий PagingSource створюється фабрикою Pager при кожному refresh/invalidate.
 */
class CatalogPagingSource(
    private val getPage: GetCatalogPageUseCase,
) : PagingSource<Int, Listing>() {

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, Listing> {
        val offset = params.key ?: 0
        return getPage(limit = params.loadSize, offset = offset).fold(
            onSuccess = { page ->
                LoadResult.Page(
                    data = page.items,
                    prevKey = null, // вантажимо лише вперед
                    nextKey = if (page.hasMore) offset + page.items.size else null,
                )
            },
            onFailure = { error -> LoadResult.Error(error) },
        )
    }

    /** null: після refresh список завжди починається з першої сторінки. */
    override fun getRefreshKey(state: PagingState<Int, Listing>): Int? = null
}
