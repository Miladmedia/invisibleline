package com.invisibleline.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CapsuleDao {
    @Query("SELECT * FROM capsule_items ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<CapsuleItemEntity>>

    @Query("SELECT * FROM capsule_items WHERE isUnlocked = 1 ORDER BY createdAtMillis DESC")
    fun observeUnlocked(): Flow<List<CapsuleItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: CapsuleItemEntity)

    @Query("UPDATE capsule_items SET isUnlocked = 1 WHERE isUnlocked = 0")
    suspend fun unlockAllPending()

    @Query("DELETE FROM capsule_items WHERE createdAtMillis < :cutoffMillis")
    suspend fun deleteOlderThan(cutoffMillis: Long)
}

@Dao
interface GoldenCardDao {
    @Query("SELECT * FROM golden_cards")
    fun observeAll(): Flow<List<GoldenCardEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(cards: List<GoldenCardEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(card: GoldenCardEntity)

    @Query("UPDATE golden_cards SET remainingQuota = remainingQuota - 1 WHERE id = :cardId AND remainingQuota > 0")
    suspend fun spendCard(cardId: String): Int

    @Query("SELECT COUNT(*) FROM golden_cards")
    suspend fun count(): Int
}

@Dao
interface CustomMoodDao {
    @Query("SELECT * FROM custom_moods")
    fun observeAll(): Flow<List<CustomMoodEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(mood: CustomMoodEntity)
}
