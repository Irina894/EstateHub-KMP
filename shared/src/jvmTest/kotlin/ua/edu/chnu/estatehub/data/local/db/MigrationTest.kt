package ua.edu.chnu.estatehub.data.local.db

import androidx.room3.testing.MigrationTestHelper
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteStatement
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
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

    @get:Rule
    val helper = MigrationTestHelper(
        schemaDirectoryPath = Path.of("schemas"),
        databasePath = Files.createTempDirectory("migration-test").resolve("test.db"),
        driver = BundledSQLiteDriver(),
        databaseClass = EstateHubDatabase::class,
        databaseFactory = { EstateHubDatabaseConstructor.initialize() },
    )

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
