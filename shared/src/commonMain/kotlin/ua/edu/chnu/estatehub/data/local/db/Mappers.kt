package ua.edu.chnu.estatehub.data.local.db

import ua.edu.chnu.estatehub.domain.model.Listing
import ua.edu.chnu.estatehub.domain.model.ListingCategory
import ua.edu.chnu.estatehub.domain.model.ListingDetails
import ua.edu.chnu.estatehub.domain.model.Realtor

internal fun Listing.toPropertyEntity(realtorId: Long?, savedAt: Long) = PropertyEntity(
    id = id,
    category = category.name,
    priceUsd = priceUsd,
    city = city,
    street = street,
    address = address,
    areaM2 = areaM2,
    rooms = rooms,
    floor = floor,
    totalFloors = totalFloors,
    landAres = landAres,
    realtorId = realtorId,
    savedAt = savedAt,
)

internal fun Listing.toDetailsEntity() = PropertyDetailsEntity(
    propertyId = id,
    description = details.description,
    buildingType = details.buildingType,
    heating = details.heating,
    condition = details.condition,
    yearBuilt = details.yearBuilt,
)

internal fun RealtorEntity.toDomain() = Realtor(name = "$firstName $lastName".trim(), phone = phone)

/** "Олена Мельник" -> ("Олена", "Мельник"); одне слово -> прізвище порожнє. */
internal fun Realtor.splitName(): Pair<String, String> {
    val parts = name.trim().split(" ", limit = 2)
    return parts[0] to parts.getOrElse(1) { "" }.trim()
}

internal fun PropertyEntity.toListing(details: PropertyDetailsEntity?, realtor: Realtor?) = Listing(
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
        description = details?.description.orEmpty(),
        buildingType = details?.buildingType.orEmpty(),
        heating = details?.heating.orEmpty(),
        condition = details?.condition.orEmpty(),
        yearBuilt = details?.yearBuilt,
        realtor = realtor,
    ),
)
