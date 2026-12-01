package ua.edu.chnu.estatehub

import androidx.paging.PagingSource
import kotlinx.coroutines.test.runTest
import ua.edu.chnu.estatehub.data.CatalogRepositoryImpl
import ua.edu.chnu.estatehub.data.InMemoryListingsRepository
import ua.edu.chnu.estatehub.data.remote.FakeCatalogApi
import ua.edu.chnu.estatehub.data.remote.SimulatedNetworkException
import ua.edu.chnu.estatehub.domain.model.CatalogPage
import ua.edu.chnu.estatehub.domain.model.Listing
import ua.edu.chnu.estatehub.domain.repository.CatalogRepository
import ua.edu.chnu.estatehub.domain.usecase.GetCatalogPageUseCase
import ua.edu.chnu.estatehub.ui.catalog.CatalogPagingSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

private class FakeCatalogRepository(
    private val total: Int,
    private val failure: Throwable? = null,
) : CatalogRepository {
    private val seed = InMemoryListingsRepository().getAll().first()

    override suspend fun getPage(limit: Int, offset: Int): Result<CatalogPage> {
        failure?.let { return Result.failure(it) }
        val items = (offset until minOf(offset + limit, total)).map { seed.copy(id = it.toLong() + 1) }
        return Result.success(CatalogPage(items, total, offset))
    }
}

class CatalogPagingSourceTests {

    private fun source(total: Int, failure: Throwable? = null) =
        CatalogPagingSource(GetCatalogPageUseCase(FakeCatalogRepository(total, failure)))

    private fun refresh(key: Int?, size: Int = 40) =
        PagingSource.LoadParams.Refresh(key = key, loadSize = size, placeholdersEnabled = false)

    @Test
    fun firstPageStartsFromZeroAndHasNextKey() = runTest {
        val result = source(total = 100).load(refresh(key = null))
        val page = assertIs<PagingSource.LoadResult.Page<Int, Listing>>(result)
        assertEquals(40, page.data.size)
        assertEquals(40, page.nextKey)
        assertNull(page.prevKey)
    }

    @Test
    fun lastPageHasNullNextKey() = runTest {
        val result = source(total = 50).load(refresh(key = 40, size = 20))
        val page = assertIs<PagingSource.LoadResult.Page<Int, Listing>>(result)
        assertEquals(10, page.data.size)
        assertNull(page.nextKey)
    }

    @Test
    fun emptyResponseEndsPaging() = runTest {
        val result = source(total = 0).load(refresh(key = null))
        val page = assertIs<PagingSource.LoadResult.Page<Int, Listing>>(result)
        assertNull(page.nextKey)
    }

    @Test
    fun errorIsMappedToLoadResultError() = runTest {
        val boom = IllegalStateException("boom")
        val result = source(total = 100, failure = boom).load(refresh(key = null))
        val error = assertIs<PagingSource.LoadResult.Error<Int, Listing>>(result)
        assertEquals(boom, error.throwable)
    }
}

class CatalogRepositoryTests {
    private val seeds = InMemoryListingsRepository().getAll()

    @Test
    fun fakeApiPagesThroughWholeDatasetWithoutDuplicates() = runTest {
        val repo = CatalogRepositoryImpl(FakeCatalogApi(seeds, total = 50, latencyMs = 0, failOnceAtOffset = null))
        val ids = mutableListOf<Long>()
        var offset = 0
        while (true) {
            val page = repo.getPage(limit = 20, offset = offset).getOrThrow()
            ids += page.items.map { it.id }
            if (!page.hasMore) break
            offset += page.items.size
        }
        assertEquals(50, ids.size)
        assertEquals(50, ids.toSet().size)
    }

    @Test
    fun repositoryWrapsErrorInResultAndRecoversOnRetry() = runTest {
        val repo = CatalogRepositoryImpl(FakeCatalogApi(seeds, total = 50, latencyMs = 0, failOnceAtOffset = 20))
        val failed = repo.getPage(limit = 20, offset = 20)
        assertTrue(failed.exceptionOrNull() is SimulatedNetworkException)
        assertTrue(repo.getPage(limit = 20, offset = 20).isSuccess)
    }
}
