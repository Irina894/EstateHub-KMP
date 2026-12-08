package ua.edu.chnu.estatehub.data.local.db

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Перевірка DAO та зв'язків на базі в пам'яті (без файлу): 1:1, 1:N, каскадне видалення. */
class PropertyDaoTest {
    private lateinit var db: EstateHubDatabase

    @BeforeTest
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder<EstateHubDatabase>()
            .setDriver(BundledSQLiteDriver())
            .build()
    }

    @AfterTest
    fun tearDown() = db.close()

    private fun property(id: Long, realtorId: Long?) = PropertyEntity(
        id = id, category = "APARTMENT", priceUsd = 50_000, city = "Чернівці", street = "вул. Головна, $id",
        address = "Чернівці, вул. Головна, $id", areaM2 = 40, rooms = 2, floor = 3, totalFloors = 9,
        landAres = null, realtorId = realtorId,
    )

    private fun details(id: Long) = PropertyDetailsEntity(
        propertyId = id, description = "Опис $id", buildingType = "цегла", heating = "центральне",
        condition = "ремонт", yearBuilt = 2015,
    )

    @Test
    fun oneToOne_propertyWithDetails() = runTest {
        db.propertyDao().insert(property(1, null))
        db.propertyDetailsDao().insert(details(1))

        val result = db.propertyDao().observePropertyWithDetails().first()
        assertEquals(1, result.size)
        assertEquals("Опис 1", result.single().details?.description)
    }

    @Test
    fun oneToMany_realtorWithProperties() = runTest {
        val realtorId = db.realtorDao().insert(RealtorEntity(firstName = "Олена", lastName = "Мельник", phone = "+380501112233"))
        db.propertyDao().insert(property(1, realtorId))
        db.propertyDao().insert(property(2, realtorId))

        val result = db.realtorDao().observeRealtorWithPropertyList().first()
        assertEquals(1, result.size)
        assertEquals(listOf(1L, 2L), result.single().properties.map { it.id }.sorted())
    }

    @Test
    fun deletingProperty_removesDetails_andUpsertDoesNotDuplicate() = runTest {
        db.propertyDao().insert(property(1, null))
        db.propertyDao().insert(property(1, null)) // повторне збереження того самого id не дублює запис
        db.propertyDetailsDao().insert(details(1))
        assertEquals(1, db.propertyDao().observeIds().first().size)

        db.propertyDao().deleteById(1)

        assertEquals(0, db.propertyDao().count(1))
        assertEquals(emptyList(), db.propertyDetailsDao().observeAll().first()) // CASCADE
        assertNull(db.realtorDao().findIdByPhone("+380000000000"))
    }
}
