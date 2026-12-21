package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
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
    val autoLockMinutes: Int = 60, // 10, 15, 30, 60, or custom minutes
    val lockOnBackground: Boolean = false,
    val biometricEnabled: Boolean = false,
    val lastActiveMillis: Long = 0L,
    val isManuallyLocked: Boolean = false,
    val remindersEnabled: Boolean = true,
    val reminderHour: Int = 9,
    val reminderMinute: Int = 0
) {
    val hasPin: Boolean get() = pinHash.isNotBlank() && pinSalt.isNotBlank()
    val autoLockTimeoutMillis: Long get() = autoLockMinutes.coerceAtLeast(1) * 60_000L
}

class BillPreferences(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val LAST_BACKUP_MILLIS = longPreferencesKey("last_backup_millis")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PIN_SALT = stringPreferencesKey("pin_salt")
        val PIN_ENABLED = booleanPreferencesKey("pin_enabled")
        val AUTO_LOCK_MINUTES = intPreferencesKey("auto_lock_minutes")
        val LOCK_ON_BACKGROUND = booleanPreferencesKey("lock_on_background")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val LAST_ACTIVE_MILLIS = longPreferencesKey("last_active_millis")
        val IS_MANUALLY_LOCKED = booleanPreferencesKey("is_manually_locked")
        val REMINDERS_ENABLED = booleanPreferencesKey("reminders_enabled")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute")
    }

    val prefsFlow: Flow<BillPrefs> = context.billCollectStore.data.map { prefs ->
        BillPrefs(
            language = AppLanguage.fromCode(prefs[Keys.LANGUAGE] ?: AppLanguage.BN.code),
            lastBackupMillis = prefs[Keys.LAST_BACKUP_MILLIS] ?: 0L,
            pinHash = prefs[Keys.PIN_HASH] ?: "",
            pinSalt = prefs[Keys.PIN_SALT] ?: "",
            pinEnabled = prefs[Keys.PIN_ENABLED] ?: false,
            autoLockMinutes = (prefs[Keys.AUTO_LOCK_MINUTES] ?: 60).coerceAtLeast(1),
            lockOnBackground = prefs[Keys.LOCK_ON_BACKGROUND] ?: false,
            biometricEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: false,
            lastActiveMillis = prefs[Keys.LAST_ACTIVE_MILLIS] ?: 0L,
            isManuallyLocked = prefs[Keys.IS_MANUALLY_LOCKED] ?: false,
            remindersEnabled = prefs[Keys.REMINDERS_ENABLED] ?: true,
            reminderHour = (prefs[Keys.REMINDER_HOUR] ?: 9).coerceIn(0, 23),
            reminderMinute = (prefs[Keys.REMINDER_MINUTE] ?: 0).coerceIn(0, 59)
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
            it[Keys.BIOMETRIC_ENABLED] = false
            it[Keys.IS_MANUALLY_LOCKED] = false
        }
    }

    suspend fun setPinEnabled(enabled: Boolean) {
        context.billCollectStore.edit {
            it[Keys.PIN_ENABLED] = enabled
            if (!enabled) it[Keys.IS_MANUALLY_LOCKED] = false
        }
    }

    suspend fun setAutoLockMinutes(minutes: Int) {
        context.billCollectStore.edit {
            it[Keys.AUTO_LOCK_MINUTES] = minutes.coerceIn(1, 1440)
        }
    }

    suspend fun setLockOnBackground(enabled: Boolean) {
        context.billCollectStore.edit { it[Keys.LOCK_ON_BACKGROUND] = enabled }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.billCollectStore.edit { it[Keys.BIOMETRIC_ENABLED] = enabled }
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

    suspend fun setRemindersEnabled(enabled: Boolean) {
        context.billCollectStore.edit { it[Keys.REMINDERS_ENABLED] = enabled }
    }

    suspend fun setReminderTime(hour24: Int, minute: Int) {
        context.billCollectStore.edit {
            it[Keys.REMINDER_HOUR] = hour24.coerceIn(0, 23)
            it[Keys.REMINDER_MINUTE] = minute.coerceIn(0, 59)
        }
    }
}
