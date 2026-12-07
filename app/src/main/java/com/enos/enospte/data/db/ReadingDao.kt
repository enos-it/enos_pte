package com.enos.enospte.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ReadingDao {

    @Query("SELECT * FROM readings ORDER BY timestampMs DESC")
    fun observeAll(): Flow<List<ReadingEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(reading: ReadingEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(readings: List<ReadingEntity>)

    @Query("DELETE FROM readings WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM readings")
    suspend fun deleteAll()

    @Query("SELECT COUNT(*) FROM readings")
    suspend fun countAll(): Int

    @Query("SELECT COUNT(*) FROM readings WHERE sentAtMs IS NULL")
    suspend fun countUnsent(): Int

    // ---- pošiljanje na strežnik ----

    @Query("SELECT COUNT(*) FROM readings WHERE sentAtMs IS NULL AND enteredBy = :enteredBy")
    fun observeUnsentCountByUser(enteredBy: String): Flow<Int>

    @Query("SELECT * FROM readings WHERE sentAtMs IS NULL AND enteredBy = :enteredBy ORDER BY timestampMs ASC")
    fun observeUnsentByUser(enteredBy: String): Flow<List<ReadingEntity>>

    @Query("SELECT * FROM readings WHERE sentAtMs IS NULL AND enteredBy = :enteredBy ORDER BY timestampMs ASC")
    suspend fun getUnsentByUser(enteredBy: String): List<ReadingEntity>

    @Query("UPDATE readings SET sentAtMs = :sentAtMs WHERE id IN (:ids)")
    suspend fun markSent(ids: List<String>, sentAtMs: Long)
}
