package ua.edu.chnu.estatehub.data.remote.dto

import kotlinx.serialization.Serializable

/** Оголошення в тому вигляді, в якому його віддає Catalog API (сутність Property). */
@Serializable
data class PropertyDto(
    val id: Long,
    val category: String,
    val priceUsd: Int,
    val city: String,
    val street: String,
    val areaM2: Int,
    val rooms: Int? = null,
    val floor: Int? = null,
    val totalFloors: Int? = null,
    val landAres: Int? = null,
    val description: String = "",
    val buildingType: String = "",
    val heating: String = "",
    val condition: String = "",
    val yearBuilt: Int? = null,
    val realtorName: String? = null,
    val realtorPhone: String? = null,
)

/** Відповідь GET /api/properties?limit=&offset= : сторінка + total, за яким видно, чи є ще дані. */
@Serializable
data class PropertiesPageDto(
    val items: List<PropertyDto>,
    val total: Int,
    val offset: Int,
    val limit: Int,
)
