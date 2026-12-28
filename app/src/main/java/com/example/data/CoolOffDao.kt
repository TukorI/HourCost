package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CoolOffDao {
  @Query("SELECT * FROM cooling_items ORDER BY createdAtMillis DESC")
  fun observeAllItems(): Flow<List<CoolOffItem>>

  @Query("SELECT * FROM cooling_items ORDER BY createdAtMillis DESC")
  suspend fun getAllItemsOnce(): List<CoolOffItem>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertItem(item: CoolOffItem): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(items: List<CoolOffItem>): List<Long>

  @Update
  suspend fun updateItem(item: CoolOffItem)

  @Delete
  suspend fun deleteItem(item: CoolOffItem)

  @Query("SELECT * FROM cooling_items WHERE id = :id LIMIT 1")
  suspend fun getById(id: Long): CoolOffItem?

  @Query(
    "UPDATE cooling_items SET status = :status, decidedAtMillis = :decidedAt, reflectionAnswer = 'NONE', reflectedAtMillis = NULL WHERE id = :id"
  )
  suspend fun updateDecision(id: Long, status: String, decidedAt: Long?)

  @Query(
    "UPDATE cooling_items SET reflectionAnswer = :answer, reflectedAtMillis = :reflectedAt WHERE id = :id"
  )
  suspend fun updateReflection(id: Long, answer: String, reflectedAt: Long)

  @Query("UPDATE cooling_items SET unlockAtMillis = :newUnlockAt WHERE id = :id")
  suspend fun updateUnlockAt(id: Long, newUnlockAt: Long)
}
