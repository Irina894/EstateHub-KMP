package ua.edu.chnu.estatehub.data

import kotlinx.coroutines.CancellationException
import ua.edu.chnu.estatehub.data.remote.CatalogApi
import ua.edu.chnu.estatehub.data.remote.dto.PropertiesPageDto
import ua.edu.chnu.estatehub.data.remote.dto.PropertyDto
import ua.edu.chnu.estatehub.domain.model.CatalogPage
import ua.edu.chnu.estatehub.domain.model.Listing
import ua.edu.chnu.estatehub.domain.model.ListingCategory
import ua.edu.chnu.estatehub.domain.model.ListingDetails
import ua.edu.chnu.estatehub.domain.model.Realtor
import ua.edu.chnu.estatehub.domain.repository.CatalogRepository

class CatalogRepositoryImpl(private val api: CatalogApi) : CatalogRepository {

    override suspend fun getPage(limit: Int, offset: Int): Result<CatalogPage> = try {
        Result.success(api.getItems(limit, offset).toDomain())
    } catch (e: CancellationException) {
        throw e // скасування корутини не є помилкою завантаження
    } catch (e: Exception) {
        Result.failure(e)
    }
}

private fun PropertiesPageDto.toDomain() = CatalogPage(
    items = items.map { it.toDomain() },
    total = total,
    offset = offset,
)

private fun PropertyDto.toDomain() = Listing(
    id = id,
    category = runCatching { ListingCategory.valueOf(category) }.getOrDefault(ListingCategory.APARTMENT),
    priceUsd = priceUsd,
    city = city,
    street = street,
    areaM2 = areaM2,
    rooms = rooms,
    floor = floor,
    totalFloors = totalFloors,
    landAres = landAres,
    details = ListingDetails(
        description = description,
        buildingType = buildingType,
        heating = heating,
        condition = condition,
        yearBuilt = yearBuilt,
        realtor = if (realtorName != null && realtorPhone != null) Realtor(realtorName, realtorPhone) else null,
    ),
)
