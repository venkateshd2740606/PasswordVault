package com.passwordvault.data.local.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.passwordvault.data.local.database.entity.VaultEntryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface VaultEntryDao {
    @Query("SELECT * FROM vault_entries ORDER BY title COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<VaultEntryEntity>>

    @Query("SELECT * FROM vault_entries WHERE category = :category ORDER BY title COLLATE NOCASE ASC")
    fun observeByCategory(category: String): Flow<List<VaultEntryEntity>>

    @Query("SELECT DISTINCT category FROM vault_entries ORDER BY category COLLATE NOCASE ASC")
    fun observeCategories(): Flow<List<String>>

    @Query("SELECT * FROM vault_entries WHERE id = :id")
    suspend fun getById(id: Long): VaultEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: VaultEntryEntity): Long

    @Delete
    suspend fun delete(entry: VaultEntryEntity)
}
