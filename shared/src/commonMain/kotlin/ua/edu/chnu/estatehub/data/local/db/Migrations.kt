package ua.edu.chnu.estatehub.data.local.db

import androidx.room3.RenameColumn
import androidx.room3.migration.AutoMigrationSpec
import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/**
 * 2 -> 3: для Room перейменування виглядає як "видалити стовпець + додати новий" (дані б загубились),
 * тому потрібна підказка. Без цієї специфікації збірка падає з помилкою AutoMigration
 * (Room пише, що стовпець areaM2 видалено, і радить додати @RenameColumn).
 * За підказкою Room сам генерує SQL: перестворює таблицю й копіює дані.
 */
@RenameColumn(tableName = "properties", fromColumnName = "areaM2", toColumnName = "totalAreaM2")
class Migration2To3 : AutoMigrationSpec

/**
 * 3 -> 4: realtors.name ("Олена Мельник") розділяється на firstName і lastName.
 * Room не знає, як розрізати дані, тому міграція ручна. Послідовність (за методичкою):
 * нова таблиця -> INSERT ... SELECT з перетворенням -> DROP старої -> RENAME -> індекси.
 * SQL створення таблиці й індексу береться з schemas/4.json; константи з коду застосунку тут не використовуються,
 * щоб міграція не змінилась, коли зміниться код.
 *
 * id рядків зберігаються (вставляємо id як є), тому посилання properties.realtorId лишаються правильними.
 */
val MIGRATION_3_4 = object : Migration(3, 4) {
    override suspend fun migrate(connection: SQLiteConnection) {
        // Захист зв'язків: DROP батьківської таблиці при увімкнених FOREIGN KEY запустив би ON DELETE SET NULL
        // і обнулив би properties.realtorId. Запам'ятовуємо зв'язки й після перейменування відновлюємо.
        connection.execSQL(
            "CREATE TEMP TABLE `property_realtor_backup` AS " +
                "SELECT `id`, `realtorId` FROM `properties` WHERE `realtorId` IS NOT NULL",
        )

        // 1) нова таблиця (createSql з 4.json)
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `realtors_new` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`firstName` TEXT NOT NULL, `lastName` TEXT NOT NULL, `phone` TEXT NOT NULL)",
        )

        // 2) перенесення з перетворенням: перше слово -> firstName, решта -> lastName (id не змінюється)
        connection.execSQL(
            "INSERT INTO `realtors_new` (`id`, `firstName`, `lastName`, `phone`) " +
                "SELECT `id`, " +
                "CASE WHEN instr(trim(`name`), ' ') > 0 " +
                "THEN substr(trim(`name`), 1, instr(trim(`name`), ' ') - 1) ELSE trim(`name`) END, " +
                "CASE WHEN instr(trim(`name`), ' ') > 0 " +
                "THEN trim(substr(trim(`name`), instr(trim(`name`), ' ') + 1)) ELSE '' END, " +
                "`phone` FROM `realtors`",
        )

        // 3) стару таблицю видаляємо, нову перейменовуємо
        connection.execSQL("DROP TABLE `realtors`")
        connection.execSQL("ALTER TABLE `realtors_new` RENAME TO `realtors`")

        // 4) індекси (DROP TABLE видалив старі)
        connection.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_realtors_phone` ON `realtors` (`phone`)")

        // 5) відновлюємо зв'язки properties -> realtors і прибираємо тимчасову таблицю
        connection.execSQL(
            "UPDATE `properties` SET `realtorId` = " +
                "(SELECT b.`realtorId` FROM `property_realtor_backup` b WHERE b.`id` = `properties`.`id`) " +
                "WHERE `id` IN (SELECT `id` FROM `property_realtor_backup`)",
        )
        connection.execSQL("DROP TABLE `property_realtor_backup`")
    }
}
