package ua.edu.chnu.estatehub.data.local.db

import androidx.room3.Room
import androidx.room3.testing.MigrationTestHelper
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteStatement
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Створює базу СТАРОЇ версії зі shared/schemas/<N>.json, виконує міграції й дає Room перевірити
 * отриману схему. Рядки вставляються звичайним SQL: DAO завжди очікують найновішу схему.
 */
class MigrationTest {

    private val databasePath = Files.createTempDirectory("migration-test").resolve("test.db")

    @get:Rule
    val helper = MigrationTestHelper(
        schemaDirectoryPath = Path.of("schemas"),
        databasePath = databasePath,
        driver = BundledSQLiteDriver(),
        databaseClass = EstateHubDatabase::class,
        databaseFactory = { EstateHubDatabaseConstructor.initialize() },
    )

    /**
     * 3 -> 4 (ручна): ім'я розділено на firstName + lastName, id рядків не змінились,
     * зв'язки properties.realtorId збереглись, унікальність телефону працює.
     */
    @Test
    fun migrate3To4_splitsRealtorName_keepsIdsAndLinks() = runTest {
        helper.createDatabase(3).apply {
            execSQL("INSERT INTO realtors (id, name, phone) VALUES (5, 'Олена Мельник', '+380501112233')")
            execSQL("INSERT INTO realtors (id, name, phone) VALUES (9, 'Іван Петренко-Коваль мол.', '+380672223344')")
            execSQL("INSERT INTO realtors (id, name, phone) VALUES (12, 'Агенція', '+380931112200')")
            execSQL(
                "INSERT INTO properties (id, category, priceUsd, city, street, address, totalAreaM2, rooms, floor, totalFloors, landAres, realtorId, savedAt) " +
                    "VALUES (1, 'APARTMENT', 50000, 'Чернівці', 'вул. Головна, 1', 'Чернівці, вул. Головна, 1', 40, 2, 3, 9, NULL, 5, 100)",
            )
            execSQL(
                "INSERT INTO properties (id, category, priceUsd, city, street, address, totalAreaM2, rooms, floor, totalFloors, landAres, realtorId, savedAt) " +
                    "VALUES (2, 'HOUSE', 90000, 'Чернівці', 'вул. Лісова, 2', 'Чернівці, вул. Лісова, 2', 80, 4, 1, 2, 5, 9, 200)",
            )
            execSQL(
                "INSERT INTO properties (id, category, priceUsd, city, street, address, totalAreaM2, rooms, floor, totalFloors, landAres, realtorId, savedAt) " +
                    "VALUES (3, 'APARTMENT', 30000, 'Київ', 'вул. Нова, 3', 'Київ, вул. Нова, 3', 25, 1, 2, 5, NULL, NULL, 300)",
            )
            close()
        }

        val connection = helper.runMigrationsAndValidate(4, listOf(MIGRATION_3_4))

        connection.querySingleRow("SELECT firstName, lastName, phone FROM realtors WHERE id = 5") {
            assertEquals("Олена", getText(0))
            assertEquals("Мельник", getText(1))
            assertEquals("+380501112233", getText(2))
        }
        connection.querySingleRow("SELECT firstName, lastName FROM realtors WHERE id = 9") {
            assertEquals("Іван", getText(0))
            assertEquals("Петренко-Коваль мол.", getText(1), "Усе після першого пробілу - прізвище")
        }
        connection.querySingleRow("SELECT firstName, lastName FROM realtors WHERE id = 12") {
            assertEquals("Агенція", getText(0))
            assertEquals("", getText(1), "Одне слово: прізвище порожнє")
        }
        connection.querySingleRow("SELECT COUNT(*) FROM realtors") { assertEquals(3, getLong(0)) }
        // зв'язки з properties збереглись (і оголошення без рієлтора лишилось без нього)
        connection.querySingleRow("SELECT realtorId FROM properties WHERE id = 1") { assertEquals(5, getLong(0)) }
        connection.querySingleRow("SELECT realtorId FROM properties WHERE id = 2") { assertEquals(9, getLong(0)) }
        connection.querySingleRow("SELECT realtorId FROM properties WHERE id = 3") { assertTrue(isNull(0)) }
        connection.close()
    }

    /** Наскрізний тест: база версії 1 з даними проходить усі міграції 1 -> 2 -> 3 -> 4. */
    @Test
    fun migrateAll_from1To4() = runTest {
        helper.createDatabase(1).apply {
            execSQL("INSERT INTO realtors (id, name, phone) VALUES (1, 'Марія Шевченко', '+380501234567')")
            execSQL(
                "INSERT INTO properties (id, category, priceUsd, city, street, address, areaM2, rooms, floor, totalFloors, landAres, realtorId) " +
                    "VALUES (10, 'APARTMENT', 65000, 'Львів', 'вул. Дорошенка, 4', 'Львів, вул. Дорошенка, 4', 58, 2, 4, 9, NULL, 1)",
            )
            execSQL(
                "INSERT INTO property_details (propertyId, description, buildingType, heating, condition, yearBuilt) " +
                    "VALUES (10, 'Світла квартира', 'цегла', 'центральне', 'євроремонт', 2012)",
            )
            close()
        }

        val connection = helper.runMigrationsAndValidate(4, listOf(MIGRATION_3_4))

        connection.querySingleRow(
            "SELECT p.city, p.totalAreaM2, p.savedAt, r.firstName, r.lastName, d.description " +
                "FROM properties p JOIN realtors r ON r.id = p.realtorId " +
                "JOIN property_details d ON d.propertyId = p.id WHERE p.id = 10",
        ) {
            assertEquals("Львів", getText(0))
            assertEquals(58, getLong(1))
            assertEquals(0, getLong(2))
            assertEquals("Марія", getText(3))
            assertEquals("Шевченко", getText(4))
            assertEquals("Світла квартира", getText(5))
        }
        connection.close()
    }

    /** Відкриває стару базу так, як це робить застосунок: впаде, якщо MIGRATION_3_4 не зареєстровано в getRoomDatabase(). */
    @Test
    fun appConfiguration_opensVersion1Database() = runTest {
        helper.createDatabase(1).apply {
            execSQL("INSERT INTO realtors (id, name, phone) VALUES (1, 'Марія Шевченко', '+380501234567')")
            execSQL(
                "INSERT INTO properties (id, category, priceUsd, city, street, address, areaM2, rooms, floor, totalFloors, landAres, realtorId) " +
                    "VALUES (10, 'APARTMENT', 65000, 'Львів', 'вул. Дорошенка, 4', 'Львів, вул. Дорошенка, 4', 58, 2, 4, 9, NULL, 1)",
            )
            close()
        }

        val db = getRoomDatabase(Room.databaseBuilder<EstateHubDatabase>(name = databasePath.toString()))
        val saved = db.propertyDao().observePropertyWithDetails().first().single()
        assertEquals(10, saved.property.id)
        assertEquals(58, saved.property.areaM2)
        val realtor = db.realtorDao().observeRealtorWithPropertyList().first().single()
        assertEquals("Марія", realtor.realtor.firstName)
        assertEquals(10L, realtor.properties.single().id)
        db.close()
    }

    /** 2 -> 3: дані збереглись у перейменованому стовпці totalAreaM2. */
    @Test
    fun migrate2To3_dataKeptInRenamedColumn() = runTest {
        helper.createDatabase(2).apply {
            execSQL(
                "INSERT INTO properties (id, category, priceUsd, city, street, address, areaM2, rooms, floor, totalFloors, landAres, realtorId, savedAt) " +
                    "VALUES (1, 'HOUSE', 120000, 'Чернівці', 'вул. Лісова, 5', 'Чернівці, вул. Лісова, 5', 95, 4, 1, 2, 6, NULL, 1700000000000)",
            )
            close()
        }

        val connection = helper.runMigrationsAndValidate(3)

        connection.querySingleRow("SELECT totalAreaM2, city, savedAt FROM properties WHERE id = 1") {
            assertEquals(95, getLong(0), "Значення площі має опинитись у totalAreaM2")
            assertEquals("Чернівці", getText(1))
            assertEquals(1700000000000, getLong(2))
        }
        connection.close()
    }

    /** Наскрізно: база версії 1 доходить до версії 3 (площа зберіглась, savedAt = 0). */
    @Test
    fun migrateAll_from1To3() = runTest {
        helper.createDatabase(1).apply {
            execSQL(
                "INSERT INTO properties (id, category, priceUsd, city, street, address, areaM2, rooms, floor, totalFloors, landAres, realtorId) " +
                    "VALUES (7, 'APARTMENT', 70000, 'Київ', 'вул. Хрещатик, 7', 'Київ, вул. Хрещатик, 7', 61, 3, 5, 9, NULL, NULL)",
            )
            close()
        }

        val connection = helper.runMigrationsAndValidate(3)

        connection.querySingleRow("SELECT totalAreaM2, savedAt FROM properties WHERE id = 7") {
            assertEquals(61, getLong(0))
            assertEquals(0, getLong(1))
        }
        connection.close()
    }

    /** 1 -> 2: старі рядки отримали значення за замовчуванням (savedAt = 0), решта даних не змінилась. */
    @Test
    fun migrate1To2_oldRowsGetDefaultSavedAt() = runTest {
        helper.createDatabase(1).apply {
            execSQL(
                "INSERT INTO properties (id, category, priceUsd, city, street, address, areaM2, rooms, floor, totalFloors, landAres, realtorId) " +
                    "VALUES (1, 'APARTMENT', 50000, 'Чернівці', 'вул. Головна, 1', 'Чернівці, вул. Головна, 1', 40, 2, 3, 9, NULL, NULL)",
            )
            close()
        }

        val connection = helper.runMigrationsAndValidate(2)

        connection.querySingleRow("SELECT city, priceUsd, savedAt FROM properties WHERE id = 1") {
            assertEquals("Чернівці", getText(0))
            assertEquals(50000, getLong(1))
            assertEquals(0, getLong(2), "Старий рядок має отримати SQL-default savedAt = 0")
        }
        connection.close()
    }
}

internal fun SQLiteConnection.querySingleRow(sql: String, block: SQLiteStatement.() -> Unit) {
    prepare(sql).use { statement ->
        assertTrue(statement.step(), "Очікувався рядок для: $sql")
        statement.block()
    }
}
