# Лабораторна 10 — міграції Room (EstateHub)

Одна зміна схеми — одна версія. Після кожного кроку: збірка, новий `shared/schemas/.../<N>.json` у git, запуск застосунку зі старою базою.

| Версія | Зміна | Тип міграції |
|---|---|---|
| 1 → 2 | `properties.savedAt` (`DEFAULT 0`) | `@AutoMigration` |
| 2 → 3 | `areaM2` → `totalAreaM2` (`@ColumnInfo(name)`) | `@AutoMigration` + `AutoMigrationSpec` (`@RenameColumn`) |
| 3 → 4 | `realtors.name` → `firstName` + `lastName` | ручна `MIGRATION_3_4` (`.addMigrations(...)`) |

## Що показати
- Без `spec` у кроці 2 збірка падає з помилкою AutoMigration (Room радить `@RenameColumn`) — зробіть скриншот і поверніть spec.
- `./gradlew :shared:jvmTest` — `MigrationTest` перевіряє кожну міграцію й наскрізний шлях 1→4 з даними.
- Запуск зі старим файлом: `C:\Users\derev\.estatehub\estatehub.db` (копію зробіть до запуску) — дані лишаються.

## Ручна міграція 3 → 4
`CREATE TABLE realtors_new` → `INSERT … SELECT` з розрізанням імені (перше слово — `firstName`, решта — `lastName`) → `DROP realtors` → `RENAME` → унікальний індекс на `phone`. Зв'язки `properties.realtorId` зберігаються через тимчасову таблицю (щоб `ON DELETE SET NULL` їх не обнулив).
