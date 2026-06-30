package com.passwordvault.data.repository

import com.passwordvault.data.local.database.dao.VaultEntryDao
import com.passwordvault.data.local.database.entity.VaultEntryEntity
import com.passwordvault.domain.model.VaultEntry
import com.passwordvault.domain.repository.VaultRepository
import com.passwordvault.security.VaultCrypto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class VaultRepositoryImpl @Inject constructor(
    private val dao: VaultEntryDao,
    private val crypto: VaultCrypto
) : VaultRepository {

    override fun observeEntries(category: String?): Flow<List<VaultEntry>> {
        val source = if (category.isNullOrBlank()) dao.observeAll() else dao.observeByCategory(category)
        return source.map { list -> list.map { it.toDomain() } }
    }

    override fun observeCategories(): Flow<List<String>> = dao.observeCategories()

    override suspend fun getEntry(id: Long): VaultEntry? =
        dao.getById(id)?.toDomain()

    override suspend fun saveEntry(entry: VaultEntry): Long {
        val entity = entry.toEntity()
        return if (entry.id == 0L) {
            dao.upsert(entity.copy(id = 0))
        } else {
            dao.upsert(entity)
            entry.id
        }
    }

    override suspend fun deleteEntry(id: Long) {
        dao.getById(id)?.let { dao.delete(it) }
    }

    private fun VaultEntryEntity.toDomain() = VaultEntry(
        id = id,
        title = title,
        username = username,
        password = runCatching { crypto.decrypt(encryptedPassword) }.getOrDefault(""),
        website = website,
        notes = notes,
        category = category,
        updatedAt = updatedAt
    )

    private fun VaultEntry.toEntity() = VaultEntryEntity(
        id = id,
        title = title.trim(),
        username = username.trim(),
        encryptedPassword = crypto.encrypt(password),
        website = website.trim(),
        notes = notes.trim(),
        category = category.ifBlank { "General" },
        updatedAt = if (updatedAt > 0) updatedAt else System.currentTimeMillis()
    )
}
