# Лабораторна №9 - збереження даних з Room (EstateHub)

Дані з мережі (список оголошень Catalog API, лаба 8) зберігаються в локальній БД **Room 3** (SQLite bundled). Платформи: Android і Desktop (jvm).

## Схема БД (version 1)
```
realtors (id PK auto, name, phone UNIQUE)
   1 ──< N
properties (id PK = id оголошення, category, priceUsd, city, street, address*, areaM2, rooms?, floor?, totalFloors?, landAres?, realtorId? FK -> realtors SET_NULL)
   1 ── 1
property_details (propertyId PK/FK -> properties CASCADE, description, buildingType, heating, condition, yearBuilt?)
```
JSON оголошення (PropertyDto) містить вкладені дані рієлтора й розширений опис, тому розкладається на ці три таблиці.

**Навмисні відхилення для наступної лабораторної (міграції):**
- у `properties` немає `savedAt` (час збереження) - додаватиметься міграцією 1 -> 2;
- `properties.address` - зайвий стовпець (дублює `city + street`) - прибиратиметься міграцією.

## Код
| Що | Де |
|---|---|
| Сутності, зв'язки (`PropertyWithDetails` 1:1, `RealtorWithProperties` 1:N) | `shared/.../data/local/db/Entities.kt`, `Relations.kt` |
| DAO: `RealtorDao`, `PropertyDao`, `PropertyDetailsDao` (insert, update, deleteById, observeAll + `observePropertyWithDetails`, `observeRealtorWithPropertyList`) | `Daos.kt` |
| База, конструктор, `getRoomDatabase()` | `EstateHubDatabase.kt` |
| Builder: Android (`Context`), Desktop (`~/.estatehub/estatehub.db`) | `androidMain/.../DatabaseBuilder.android.kt`, `jvmMain/.../DatabaseBuilder.jvm.kt` |
| Репозиторій, use cases | `data/RoomListingsRepository.kt`, `domain/usecase/FavoritesUseCases.kt` |
| Сторінка 1 (HTTP + Paging, серце зберігає/видаляє з БД) | `ui/catalog/*` |
| Сторінка 2 (результати SQL-запитів 1:1 і 1:N) | `ui/saved/*` (вкладка «Збережені» у нижній навігації) |
| Тести DAO | `shared/src/jvmTest/.../PropertyDaoTest.kt` |

Іконка серця заповнена, якщо id оголошення є в БД (`observeIds()` -> `StateFlow<Set<Long>>`), тому стан правильний при створенні списку й після перезапуску. Повторний тап видаляє запис (`deleteById`; опис видаляється каскадно, рієлтор - якщо в нього не лишилось оголошень).

## Запуск і перевірка
```bash
./gradlew :shared:jvmTest
./gradlew :desktopApp:run
```
Desktop: Каталог -> тап по серцю -> вкладка «Збережені» (оголошення + блок «Рієлтори») -> закрити й відкрити застосунок: дані на місці. Android: Database Inspector (Android Studio -> App Inspection).
Схема експортується в `shared/schemas/.../1.json` - файл потрібно закомітити (за ним працюватимуть міграції).

## Контрольні питання (коротко)
- **Room** - ORM-обгортка над SQLite: сутності (`@Entity`), DAO (`@Dao`, SQL перевіряється при компіляції), база (`@Database`). KSP генерує реалізації.
- **KSP-компілятор додається для кожної цілі** (`kspAndroid`, `kspJvm`): код DAO генерується окремо для кожної платформи.
- **expect object + `-Xexpect-actual-classes`**: `actual` для `EstateHubDatabaseConstructor` генерує Room.
- **@Relation + @Embedded** описують, що завантажити разом; потрібен `@Transaction`, бо це два запити.
- **ForeignKey**: `CASCADE` - видаляє дочірні рядки, `SET_NULL` - обнуляє посилання.
- **@Upsert замість REPLACE**: REPLACE видаляє старий рядок і запускає CASCADE.
