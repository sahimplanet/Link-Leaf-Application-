package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LinkDao {
    @Query("SELECT * FROM links ORDER BY timestampEpochMillis DESC")
    fun observeAllLinks(): Flow<List<LinkEntity>>

    @Query("SELECT * FROM links ORDER BY timestampEpochMillis DESC")
    suspend fun getAllLinksOnce(): List<LinkEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLink(link: LinkEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(links: List<LinkEntity>)

    @Query("DELETE FROM links WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM links")
    suspend fun deleteAll()
}
