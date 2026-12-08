package ua.edu.chnu.estatehub.domain.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import ua.edu.chnu.estatehub.domain.model.AppSettings
import ua.edu.chnu.estatehub.domain.model.AuthResult
import ua.edu.chnu.estatehub.domain.model.CatalogPage
import ua.edu.chnu.estatehub.domain.model.Listing
import ua.edu.chnu.estatehub.domain.model.RealtorListings
import ua.edu.chnu.estatehub.domain.model.ThemeMode
import ua.edu.chnu.estatehub.domain.model.UserProfile
import ua.edu.chnu.estatehub.locale.AppLanguage

/** Результат проходження onboarding (зберігається через multiplatform-settings). */
interface OnboardingRepository {
    fun isCompleted(): Boolean
    fun setCompleted(completed: Boolean)
}

interface AuthRepository {
    /** Ознака авторизованого користувача: true, поки в захищеному сховищі є токени. */
    val isAuthorized: StateFlow<Boolean>
    suspend fun signIn(username: String, password: String): AuthResult
    /** Захищений запит: токен додається й оновлюється автоматично. null - не вдалося. */
    suspend fun loadProfile(): UserProfile?
    fun currentUser(): String?
    fun signOut()
}

interface AppSettingsRepository {
    val settings: StateFlow<AppSettings>
    fun setThemeMode(mode: ThemeMode)
    fun setLanguage(language: AppLanguage)
    fun setNotificationsEnabled(enabled: Boolean)
}

interface ListingsRepository {
    fun getAll(): List<Listing>
    fun getById(id: Long): Listing?
}

/**
 * Обрані (збережені) оголошення. Зберігаються в БД Room, тому переживають перезапуск.
 * Тап по серцю: оголошення є в БД - видаляється, немає - зберігається (разом з описом і рієлтором).
 */
interface FavoritesRepository {
    val favoriteIds: StateFlow<Set<Long>>
    fun toggle(listing: Listing)
}

/** Читання збережених даних з БД: результати SQL-запитів для другої сторінки застосунку. */
interface SavedListingsRepository {
    /** Зв'язок 1:1: оголошення + розширений опис (і рієлтор). */
    fun observeSaved(): Flow<List<Listing>>

    /** Зв'язок 1:N: рієлтор + список його оголошень. */
    fun observeRealtors(): Flow<List<RealtorListings>>
}

/**
 * Каталог із пагінацією. Жодних типів Paging тут немає: репозиторій віддає звичайну сторінку
 * або помилку в Result, а Paging 3 використовується лише в шарі presentation.
 */
interface CatalogRepository {
    suspend fun getPage(limit: Int, offset: Int): Result<CatalogPage>
}
