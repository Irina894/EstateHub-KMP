package ua.edu.chnu.estatehub.domain.usecase

import ua.edu.chnu.estatehub.domain.model.CatalogPage
import ua.edu.chnu.estatehub.domain.repository.CatalogRepository

/** Завантажує одну сторінку каталогу. Сам PagingSource викликає його щоразу, коли потрібна наступна сторінка. */
class GetCatalogPageUseCase(private val repository: CatalogRepository) {
    suspend operator fun invoke(limit: Int, offset: Int): Result<CatalogPage> =
        repository.getPage(limit, offset)
}
