package ua.edu.chnu.estatehub.data.local.db

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Update
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow

/** Рієлтори: insert, update, deleteById, observeAll + запит 1:N (@Transaction, бо це два SELECT). */
@Dao
interface RealtorDao {
    @Insert
    suspend fun insert(realtor: RealtorEntity): Long

    @Update
    suspend fun update(realtor: RealtorEntity)

    @Query("DELETE FROM realtors WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT * FROM realtors ORDER BY lastName, firstName")
    fun observeAll(): Flow<List<RealtorEntity>>

    @Query("SELECT id FROM realtors WHERE phone = :phone LIMIT 1")
    suspend fun findIdByPhone(phone: String): Long?

    /** Рієлтори, на яких не залишилось жодного збереженого оголошення, не потрібні. */
    @Query("DELETE FROM realtors WHERE id NOT IN (SELECT realtorId FROM properties WHERE realtorId IS NOT NULL)")
    suspend fun deleteWithoutProperties()

    @Transaction
    @Query("SELECT * FROM realtors ORDER BY lastName, firstName")
    fun observeRealtorWithPropertyList(): Flow<List<RealtorWithProperties>>
}

/** Оголошення: insert (upsert), update, deleteById, observeAll + запит 1:1. */
@Dao
interface PropertyDao {
    @Upsert
    suspend fun insert(property: PropertyEntity)

    @Update
    suspend fun update(property: PropertyEntity)

    @Query("DELETE FROM properties WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT * FROM properties ORDER BY savedAt DESC, rowid DESC")
    fun observeAll(): Flow<List<PropertyEntity>>

    /** Лише ідентифікатори: за ними список з мережі малює заповнену або контурну іконку. */
    @Query("SELECT id FROM properties")
    fun observeIds(): Flow<List<Long>>

    @Query("SELECT COUNT(*) FROM properties WHERE id = :id")
    suspend fun count(id: Long): Int

    @Transaction
    @Query("SELECT * FROM properties ORDER BY savedAt DESC, rowid DESC")
    fun observePropertyWithDetails(): Flow<List<PropertyWithDetails>>
}

/** Розширений опис: insert (upsert), update, deleteById (за id оголошення), observeAll. */
@Dao
interface PropertyDetailsDao {
    @Upsert
    suspend fun insert(details: PropertyDetailsEntity)

    @Update
    suspend fun update(details: PropertyDetailsEntity)

    @Query("DELETE FROM property_details WHERE propertyId = :propertyId")
    suspend fun deleteById(propertyId: Long)

    @Query("SELECT * FROM property_details")
    fun observeAll(): Flow<List<PropertyDetailsEntity>>
}
