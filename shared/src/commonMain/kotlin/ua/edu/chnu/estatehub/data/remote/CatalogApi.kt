package ua.edu.chnu.estatehub.data.remote

import ua.edu.chnu.estatehub.data.remote.dto.PropertiesPageDto

/**
 * Каталог оголошень з пагінацією: GET /api/properties?limit=&offset=.
 * Інтерфейс не залежить від транспорту: зараз працює [FakeCatalogApi],
 * а коли Catalog API (лаби .NET) буде доступний за HTTP, достатньо додати ktor-реалізацію й змінити одну стрічку в Koin.
 */
interface CatalogApi {
    suspend fun getItems(limit: Int, offset: Int): PropertiesPageDto
}
