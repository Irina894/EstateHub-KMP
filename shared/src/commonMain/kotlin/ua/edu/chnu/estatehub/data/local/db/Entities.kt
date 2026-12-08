package ua.edu.chnu.estatehub.data.local.db

import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey

/*
 * Схема БД спроєктована за JSON, який повертає Catalog API (PropertyDto): одне оголошення з вкладеними
 * даними рієлтора й розширеним описом розкладається на три таблиці:
 *
 *   realtors 1 ──< N properties 1 ── 1 property_details
 *
 * НАВМИСНІ ВІДХИЛЕННЯ для наступної лабораторної (міграції):
 *   - у properties НЕМАЄ стовпця savedAt (час збереження): його додаватиме міграція 1 -> 2;
 *   - у properties ЗАЙВИЙ стовпець address (дублює city + street): його прибиратиме міграція.
 */

/** Рієлтор (поля realtorName/realtorPhone з JSON). Телефон унікальний: один рієлтор на всі свої оголошення. */
@Entity(
    tableName = "realtors",
    indices = [Index(value = ["phone"], unique = true)],
)
data class RealtorEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String,
)

/** Збережене оголошення. Первинний ключ = id оголошення на сервері, тому повторне збереження не дублює запис. */
@Entity(
    tableName = "properties",
    foreignKeys = [
        ForeignKey(
            entity = RealtorEntity::class,
            parentColumns = ["id"],
            childColumns = ["realtorId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index(value = ["realtorId"])],
)
data class PropertyEntity(
    @PrimaryKey val id: Long,
    val category: String,
    val priceUsd: Int,
    val city: String,
    val street: String,
    val address: String, // зайвий (навмисно): city + street
    val areaM2: Int,
    val rooms: Int?,
    val floor: Int?,
    val totalFloors: Int?,
    val landAres: Int?,
    val realtorId: Long?,
)

/** Розширений опис: зв'язок 1:1 з properties (спільний ключ). Видаляється разом з оголошенням (CASCADE). */
@Entity(
    tableName = "property_details",
    foreignKeys = [
        ForeignKey(
            entity = PropertyEntity::class,
            parentColumns = ["id"],
            childColumns = ["propertyId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class PropertyDetailsEntity(
    @PrimaryKey val propertyId: Long,
    val description: String,
    val buildingType: String,
    val heating: String,
    val condition: String,
    val yearBuilt: Int?,
)
