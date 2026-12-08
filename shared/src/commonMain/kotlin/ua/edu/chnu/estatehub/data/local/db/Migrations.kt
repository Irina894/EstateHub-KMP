package ua.edu.chnu.estatehub.data.local.db

import androidx.room3.RenameColumn
import androidx.room3.migration.AutoMigrationSpec

/**
 * 2 -> 3: для Room перейменування виглядає як "видалити стовпець + додати новий" (дані б загубились),
 * тому потрібна підказка. Без цієї специфікації збірка падає з помилкою
 * "AutoMigration Failure: Column areaM2 has been removed / ... use @RenameColumn".
 * За підказкою Room сам генерує SQL: перестворює таблицю й копіює дані.
 */
@RenameColumn(tableName = "properties", fromColumnName = "areaM2", toColumnName = "totalAreaM2")
class Migration2To3 : AutoMigrationSpec
