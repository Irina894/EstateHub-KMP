package ua.edu.chnu.estatehub.data.remote

import kotlinx.coroutines.delay
import ua.edu.chnu.estatehub.data.remote.dto.PropertiesPageDto
import ua.edu.chnu.estatehub.data.remote.dto.PropertyDto
import ua.edu.chnu.estatehub.domain.model.Listing

/** Імітація збою мережі (не відповідь сервера зі статусом, а саме відсутність з'єднання). */
class SimulatedNetworkException : Exception("Simulated network failure")

/**
 * "Сервер" оголошень у пам'яті: ті самі 6 оголошень, що й у проєкті, плюс згенеровані варіації - разом [total] записів.
 * Відповідає із затримкою, як справжня мережа, тому в списку видно індикатори завантаження.
 *
 * Щоб показати помилку й кнопку "Повторити" на захисті, [failOnceAtOffset] один раз
 * кидає помилку, коли запитується сторінка з цим зсувом чи далі (null вимикає імітацію).
 */
class FakeCatalogApi(
    seeds: List<Listing>,
    private val total: Int = 120,
    private val latencyMs: Long = 700,
    private var failOnceAtOffset: Int? = 60,
) : CatalogApi {

    private val all: List<PropertyDto> = (1..total).map { id ->
        val seed = seeds[(id - 1) % seeds.size]
        if (id <= seeds.size) seed.toDto() else generate(id, seed).toDto()
    }

    override suspend fun getItems(limit: Int, offset: Int): PropertiesPageDto {
        delay(latencyMs)
        val failAt = failOnceAtOffset
        if (failAt != null && offset >= failAt) {
            failOnceAtOffset = null
            throw SimulatedNetworkException()
        }
        val page = all.drop(offset).take(limit)
        return PropertiesPageDto(items = page, total = total, offset = offset, limit = limit)
    }

    private fun generate(id: Int, seed: Listing): Listing {
        val k = id - 1
        val price = seed.priceUsd * (85 + (k * 37) % 31) / 100 / 500 * 500
        return seed.copy(
            id = id.toLong(),
            priceUsd = price,
            city = CITIES[(k / 2) % CITIES.size],
            street = "${STREETS[k % STREETS.size]}, ${1 + (k * 7) % 90}",
            areaM2 = (seed.areaM2 + (k * 13) % 17 - 5).coerceAtLeast(20),
        )
    }

    private companion object {
        val CITIES = listOf("Чернівці", "Львів", "Київ", "Івано-Франківськ", "Одеса", "Вінниця", "Тернопіль", "Дніпро")
        val STREETS = listOf(
            "вул. Шевченка", "вул. Франка", "вул. Лесі Українки", "вул. Садова",
            "вул. Головна", "просп. Свободи", "вул. Чорновола", "вул. Соборна",
        )
    }
}

private fun Listing.toDto() = PropertyDto(
    id = id,
    category = category.name,
    priceUsd = priceUsd,
    city = city,
    street = street,
    areaM2 = areaM2,
    rooms = rooms,
    floor = floor,
    totalFloors = totalFloors,
    landAres = landAres,
    description = details.description,
    buildingType = details.buildingType,
    heating = details.heating,
    condition = details.condition,
    yearBuilt = details.yearBuilt,
    realtorName = details.realtor?.name,
    realtorPhone = details.realtor?.phone,
)
