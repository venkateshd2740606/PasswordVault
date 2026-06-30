package com.passwordvault.domain.model

data class VaultEntry(
    val id: Long = 0,
    val title: String,
    val username: String,
    val password: String,
    val website: String,
    val notes: String,
    val category: String,
    val updatedAt: Long
)

val DEFAULT_VAULT_CATEGORIES = listOf(
    "General",
    "Social",
    "Banking",
    "Work",
    "Shopping",
    "Other"
)
