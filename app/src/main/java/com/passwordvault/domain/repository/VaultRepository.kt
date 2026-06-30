package com.passwordvault.domain.repository

import com.passwordvault.domain.model.VaultEntry
import kotlinx.coroutines.flow.Flow

interface VaultRepository {
    fun observeEntries(category: String? = null): Flow<List<VaultEntry>>
    fun observeCategories(): Flow<List<String>>
    suspend fun getEntry(id: Long): VaultEntry?
    suspend fun saveEntry(entry: VaultEntry): Long
    suspend fun deleteEntry(id: Long)
}
