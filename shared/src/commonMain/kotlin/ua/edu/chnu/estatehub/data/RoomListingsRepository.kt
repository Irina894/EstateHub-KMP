package ua.edu.chnu.estatehub.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Clock
import ua.edu.chnu.estatehub.data.local.db.EstateHubDatabase
import ua.edu.chnu.estatehub.data.local.db.RealtorEntity
import ua.edu.chnu.estatehub.data.local.db.toDetailsEntity
import ua.edu.chnu.estatehub.data.local.db.toDomain
import ua.edu.chnu.estatehub.data.local.db.toListing
import ua.edu.chnu.estatehub.data.local.db.splitName
import ua.edu.chnu.estatehub.data.local.db.toPropertyEntity
import ua.edu.chnu.estatehub.domain.model.Listing
import ua.edu.chnu.estatehub.domain.model.RealtorListings
import ua.edu.chnu.estatehub.domain.repository.FavoritesRepository
import ua.edu.chnu.estatehub.domain.repository.SavedListingsRepository

/**
 * Репозиторій над Room: одночасно джерело "обраного" (серце на оголошенні) і читач збережених даних.
 * База створюється один раз (Koin single), тому тут лише DAO.
 */
class RoomListingsRepository(database: EstateHubDatabase) : FavoritesRepository, SavedListingsRepository {

    private val realtors = database.realtorDao()
    private val properties = database.propertyDao()
    private val details = database.propertyDetailsDao()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val writeLock = Mutex() // послідовні записи: швидкі повторні натиски не змагаються між собою

    /** Ідентифікатори з БД як StateFlow: список з мережі одразу малює правильний стан іконки. */
    override val favoriteIds: StateFlow<Set<Long>> = properties.observeIds()
        .map { it.toSet() }
        .stateIn(scope, SharingStarted.Eagerly, emptySet())

    /** Тап: є в БД - видалити, немає - зберегти (рієлтор -> оголошення -> опис). */
    override fun toggle(listing: Listing) {
        scope.launch {
            writeLock.withLock {
                if (properties.count(listing.id) > 0) {
                    properties.deleteById(listing.id) // опис видаляється каскадно
                    realtors.deleteWithoutProperties()
                } else {
                    save(listing)
                }
            }
        }
    }

    private suspend fun save(listing: Listing) {
        val realtor = listing.details.realtor
        val realtorId = realtor?.let {
            val (firstName, lastName) = it.splitName()
            realtors.findIdByPhone(it.phone)
                ?: realtors.insert(RealtorEntity(firstName = firstName, lastName = lastName, phone = it.phone))
        }
        properties.insert(listing.toPropertyEntity(realtorId, savedAt = Clock.System.now().toEpochMilliseconds()))
        details.insert(listing.toDetailsEntity())
    }

    override fun observeSaved(): Flow<List<Listing>> =
        combine(properties.observePropertyWithDetails(), realtors.observeAll()) { items, allRealtors ->
            val byId = allRealtors.associateBy { it.id }
            items.map { item ->
                item.property.toListing(
                    details = item.details,
                    realtor = item.property.realtorId?.let { byId[it]?.toDomain() },
                )
            }
        }

    override fun observeRealtors(): Flow<List<RealtorListings>> =
        realtors.observeRealtorWithPropertyList().map { list ->
            list.filter { it.properties.isNotEmpty() }.map { item ->
                val realtor = item.realtor.toDomain()
                RealtorListings(
                    realtor = realtor,
                    listings = item.properties.map { it.toListing(details = null, realtor = realtor) },
                )
            }
        }
}
