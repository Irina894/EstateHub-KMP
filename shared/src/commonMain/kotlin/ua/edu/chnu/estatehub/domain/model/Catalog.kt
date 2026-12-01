package ua.edu.chnu.estatehub.domain.model

/**
 * Одна сторінка оголошень: елементи + інформація, чи є ще дані.
 * [total] - скільки всього оголошень на сервері, [offset] - зсув, з якого сторінку завантажено.
 */
data class CatalogPage(
    val items: List<Listing>,
    val total: Int,
    val offset: Int,
) {
    val hasMore: Boolean get() = items.isNotEmpty() && offset + items.size < total
}
