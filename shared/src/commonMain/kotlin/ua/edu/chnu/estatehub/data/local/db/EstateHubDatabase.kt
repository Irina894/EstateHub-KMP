package ua.edu.chnu.estatehub.data.local.db

import androidx.room3.AutoMigration
import androidx.room3.ConstructedBy
import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO

@Database(
    entities = [RealtorEntity::class, PropertyEntity::class, PropertyDetailsEntity::class],
    version = 4,
    exportSchema = true,
    autoMigrations = [
        AutoMigration(from = 1, to = 2), // новий стовпець properties.savedAt з defaultValue = "0"
        AutoMigration(from = 2, to = 3, spec = Migration2To3::class), // перейменування areaM2 -> totalAreaM2
    ],
)
@ConstructedBy(EstateHubDatabaseConstructor::class)
abstract class EstateHubDatabase : RoomDatabase() {
    abstract fun realtorDao(): RealtorDao
    abstract fun propertyDao(): PropertyDao
    abstract fun propertyDetailsDao(): PropertyDetailsDao
}

// actual-реалізації цього об'єкта генерує Room-компілятор (KSP) для кожної платформи
@Suppress("KotlinNoActualForExpect")
expect object EstateHubDatabaseConstructor : RoomDatabaseConstructor<EstateHubDatabase> {
    override fun initialize(): EstateHubDatabase
}

/** Єдина точка створення бази: однаковий драйвер SQLite (bundled) і корутинний контекст запитів на всіх платформах. */
fun getRoomDatabase(builder: RoomDatabase.Builder<EstateHubDatabase>): EstateHubDatabase =
    builder
        .addMigrations(MIGRATION_3_4) // ручні міграції треба реєструвати (автоміграції - ні)
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()
