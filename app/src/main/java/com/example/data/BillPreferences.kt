package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.billCollectStore: DataStore<Preferences> by preferencesDataStore(name = "bill_collect_prefs_v2")

data class BillPrefs(
    val language: AppLanguage = AppLanguage.BN,
    val lastBackupMillis: Long = 0L,
    val pinHash: String = "",
    val pinSalt: String = "",
    val pinEnabled: Boolean = false,
    val lastActiveMillis: Long = 0L,
    val isManuallyLocked: Boolean = false
) {
    val hasPin: Boolean get() = pinHash.isNotBlank() && pinSalt.isNotBlank()
}

class BillPreferences(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val LAST_BACKUP_MILLIS = longPreferencesKey("last_backup_millis")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PIN_SALT = stringPreferencesKey("pin_salt")
        val PIN_ENABLED = booleanPreferencesKey("pin_enabled")
        val LAST_ACTIVE_MILLIS = longPreferencesKey("last_active_millis")
        val IS_MANUALLY_LOCKED = booleanPreferencesKey("is_manually_locked")
    }

    val prefsFlow: Flow<BillPrefs> = context.billCollectStore.data.map { prefs ->
        BillPrefs(
            language = AppLanguage.fromCode(prefs[Keys.LANGUAGE] ?: AppLanguage.BN.code),
            lastBackupMillis = prefs[Keys.LAST_BACKUP_MILLIS] ?: 0L,
            pinHash = prefs[Keys.PIN_HASH] ?: "",
            pinSalt = prefs[Keys.PIN_SALT] ?: "",
            pinEnabled = prefs[Keys.PIN_ENABLED] ?: false,
            lastActiveMillis = prefs[Keys.LAST_ACTIVE_MILLIS] ?: 0L,
            isManuallyLocked = prefs[Keys.IS_MANUALLY_LOCKED] ?: false
        )
    }

    suspend fun getOnce(): BillPrefs = prefsFlow.first()

    suspend fun setLanguage(language: AppLanguage) {
        context.billCollectStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setLastBackupMillis(millis: Long) {
        context.billCollectStore.edit { it[Keys.LAST_BACKUP_MILLIS] = millis }
    }

    suspend fun setPin(pin: String) {
        val salt = PinSecurityUtils.generateSaltBase64()
        val hash = PinSecurityUtils.hashPin(pin, salt)
        context.billCollectStore.edit {
            it[Keys.PIN_SALT] = salt
            it[Keys.PIN_HASH] = hash
            it[Keys.PIN_ENABLED] = true
            it[Keys.LAST_ACTIVE_MILLIS] = System.currentTimeMillis()
            it[Keys.IS_MANUALLY_LOCKED] = false
        }
    }

    suspend fun removePin() {
        context.billCollectStore.edit {
            it[Keys.PIN_SALT] = ""
            it[Keys.PIN_HASH] = ""
            it[Keys.PIN_ENABLED] = false
            it[Keys.IS_MANUALLY_LOCKED] = false
        }
    }

    suspend fun setPinEnabled(enabled: Boolean) {
        context.billCollectStore.edit {
            it[Keys.PIN_ENABLED] = enabled
            if (!enabled) it[Keys.IS_MANUALLY_LOCKED] = false
        }
    }

    suspend fun recordActiveNow() {
        context.billCollectStore.edit {
            it[Keys.LAST_ACTIVE_MILLIS] = System.currentTimeMillis()
            it[Keys.IS_MANUALLY_LOCKED] = false
        }
    }

    suspend fun setManuallyLocked(locked: Boolean) {
        context.billCollectStore.edit {
            it[Keys.IS_MANUALLY_LOCKED] = locked
            if (!locked) it[Keys.LAST_ACTIVE_MILLIS] = System.currentTimeMillis()
        }
    }
}
