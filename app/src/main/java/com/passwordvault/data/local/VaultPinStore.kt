package com.passwordvault.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.passwordvault.security.PasswordHasher
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.vaultDataStore by preferencesDataStore("vault_prefs")

@Singleton
class VaultPinStore @Inject constructor(
    @ApplicationContext private val context: Context,
    private val passwordHasher: PasswordHasher
) {
    private object Keys {
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PIN_SALT = stringPreferencesKey("pin_salt")
        val UNLOCKED = booleanPreferencesKey("session_unlocked")
    }

    val isPinSet: Flow<Boolean> = context.vaultDataStore.data.map {
        it[Keys.PIN_HASH] != null && it[Keys.PIN_SALT] != null
    }

    val isUnlocked: Flow<Boolean> = context.vaultDataStore.data.map {
        it[Keys.UNLOCKED] ?: false
    }

    suspend fun setPin(pin: String) {
        require(isValidPin(pin)) { "PIN must be 4-6 digits" }
        val salt = passwordHasher.generateSalt()
        val hash = passwordHasher.hash(pin, salt)
        context.vaultDataStore.edit { prefs ->
            prefs[Keys.PIN_SALT] = salt
            prefs[Keys.PIN_HASH] = hash
            prefs[Keys.UNLOCKED] = true
        }
    }

    suspend fun checkPin(pin: String): Boolean {
        val prefs = context.vaultDataStore.data.first()
        val salt = prefs[Keys.PIN_SALT] ?: return false
        val hash = prefs[Keys.PIN_HASH] ?: return false
        val valid = passwordHasher.verify(pin, salt, hash)
        if (valid) unlock()
        return valid
    }

    suspend fun changePin(currentPin: String, newPin: String): Boolean {
        if (!checkPin(currentPin)) return false
        require(isValidPin(newPin)) { "PIN must be 4-6 digits" }
        val salt = passwordHasher.generateSalt()
        val hash = passwordHasher.hash(newPin, salt)
        context.vaultDataStore.edit { prefs ->
            prefs[Keys.PIN_SALT] = salt
            prefs[Keys.PIN_HASH] = hash
            prefs[Keys.UNLOCKED] = true
        }
        return true
    }

    suspend fun unlock() {
        context.vaultDataStore.edit { it[Keys.UNLOCKED] = true }
    }

    suspend fun lock() {
        context.vaultDataStore.edit { it[Keys.UNLOCKED] = false }
    }

    fun isValidPin(pin: String): Boolean = pin.matches(Regex("^\\d{4,6}$"))
}
