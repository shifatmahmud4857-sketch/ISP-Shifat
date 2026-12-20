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

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "isp_billing_prefs")

data class AppSettings(
    val language: AppLanguage = AppLanguage.BN,
    val darkTheme: Boolean = false,
    val businessName: String = "ISP Billing Manager",
    val businessPhone: String = "",
    val businessAddress: String = "",
    val defaultDueDay: Int = 10,
    val defaultGraceDays: Int = 3,
    val remindersEnabled: Boolean = true,
    val autoBackupEnabled: Boolean = true,
    val lastBackupMillis: Long = 0L,
    val lastRolloverMonth: String = "",
    val adminPasswordHash: String = "",
    val adminPasswordSalt: String = "",
    val adminLockEnabled: Boolean = false,
    val onboardingSecurityShown: Boolean = false,
    val lastReminderNotifiedDay: Long = 0L,
    // Future MikroTik Router API configuration stored locally
    val mikrotikHost: String = "",
    val mikrotikPort: String = "8728",
    val mikrotikUser: String = "",
    val mikrotikProfileDisabled: String = "expired",
    // Cloud Sync endpoint config (ready for future multi-device sync)
    val cloudModeLabel: String = "LOCAL_OFFLINE"
) {
    val hasAdminPassword: Boolean
        get() = adminPasswordHash.isNotBlank() && adminPasswordSalt.isNotBlank()
}

class PreferencesManager(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val BUSINESS_NAME = stringPreferencesKey("business_name")
        val BUSINESS_PHONE = stringPreferencesKey("business_phone")
        val BUSINESS_ADDRESS = stringPreferencesKey("business_address")
        val DEFAULT_DUE_DAY = intPreferencesKey("default_due_day")
        val DEFAULT_GRACE_DAYS = intPreferencesKey("default_grace_days")
        val REMINDERS_ENABLED = booleanPreferencesKey("reminders_enabled")
        val AUTO_BACKUP_ENABLED = booleanPreferencesKey("auto_backup_enabled")
        val LAST_BACKUP_MILLIS = longPreferencesKey("last_backup_millis")
        val LAST_ROLLOVER_MONTH = stringPreferencesKey("last_rollover_month")
        val ADMIN_PWD_HASH = stringPreferencesKey("admin_pwd_hash")
        val ADMIN_PWD_SALT = stringPreferencesKey("admin_pwd_salt")
        val ADMIN_LOCK_ENABLED = booleanPreferencesKey("admin_lock_enabled")
        val ONBOARDING_SECURITY_SHOWN = booleanPreferencesKey("onboarding_security_shown")
        val LAST_REMINDER_DAY = longPreferencesKey("last_reminder_day")
        val MIKROTIK_HOST = stringPreferencesKey("mikrotik_host")
        val MIKROTIK_PORT = stringPreferencesKey("mikrotik_port")
        val MIKROTIK_USER = stringPreferencesKey("mikrotik_user")
        val MIKROTIK_PROFILE = stringPreferencesKey("mikrotik_profile")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            language = AppLanguage.fromCode(prefs[Keys.LANGUAGE] ?: AppLanguage.BN.code),
            darkTheme = prefs[Keys.DARK_THEME] ?: false,
            businessName = prefs[Keys.BUSINESS_NAME] ?: "ISP Billing Manager",
            businessPhone = prefs[Keys.BUSINESS_PHONE] ?: "",
            businessAddress = prefs[Keys.BUSINESS_ADDRESS] ?: "",
            defaultDueDay = prefs[Keys.DEFAULT_DUE_DAY] ?: 10,
            defaultGraceDays = prefs[Keys.DEFAULT_GRACE_DAYS] ?: 3,
            remindersEnabled = prefs[Keys.REMINDERS_ENABLED] ?: true,
            autoBackupEnabled = prefs[Keys.AUTO_BACKUP_ENABLED] ?: true,
            lastBackupMillis = prefs[Keys.LAST_BACKUP_MILLIS] ?: 0L,
            lastRolloverMonth = prefs[Keys.LAST_ROLLOVER_MONTH] ?: "",
            adminPasswordHash = prefs[Keys.ADMIN_PWD_HASH] ?: "",
            adminPasswordSalt = prefs[Keys.ADMIN_PWD_SALT] ?: "",
            adminLockEnabled = prefs[Keys.ADMIN_LOCK_ENABLED] ?: false,
            onboardingSecurityShown = prefs[Keys.ONBOARDING_SECURITY_SHOWN] ?: false,
            lastReminderNotifiedDay = prefs[Keys.LAST_REMINDER_DAY] ?: 0L,
            mikrotikHost = prefs[Keys.MIKROTIK_HOST] ?: "",
            mikrotikPort = prefs[Keys.MIKROTIK_PORT] ?: "8728",
            mikrotikUser = prefs[Keys.MIKROTIK_USER] ?: "",
            mikrotikProfileDisabled = prefs[Keys.MIKROTIK_PROFILE] ?: "expired"
        )
    }

    suspend fun getSettingsOnce(): AppSettings = settingsFlow.first()

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun updateBusinessProfile(name: String, phone: String, address: String) {
        context.dataStore.edit {
            it[Keys.BUSINESS_NAME] = name.trim().ifBlank { "ISP Billing Manager" }
            it[Keys.BUSINESS_PHONE] = phone.trim()
            it[Keys.BUSINESS_ADDRESS] = address.trim()
        }
    }

    suspend fun updateBillingDefaults(dueDay: Int, graceDays: Int, remindersEnabled: Boolean) {
        context.dataStore.edit {
            it[Keys.DEFAULT_DUE_DAY] = dueDay.coerceIn(1, 28)
            it[Keys.DEFAULT_GRACE_DAYS] = graceDays.coerceIn(0, 15)
            it[Keys.REMINDERS_ENABLED] = remindersEnabled
        }
    }

    suspend fun setAutoBackupEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_BACKUP_ENABLED] = enabled }
    }

    suspend fun setLastBackupMillis(millis: Long) {
        context.dataStore.edit { it[Keys.LAST_BACKUP_MILLIS] = millis }
    }

    suspend fun setLastRolloverMonth(ym: String) {
        context.dataStore.edit { it[Keys.LAST_ROLLOVER_MONTH] = ym }
    }

    suspend fun setLastReminderNotifiedDay(epochDay: Long) {
        context.dataStore.edit { it[Keys.LAST_REMINDER_DAY] = epochDay }
    }

    suspend fun setAdminPassword(newPassword: String) {
        val salt = SecurityUtils.generateSaltBase64()
        val hash = SecurityUtils.hashPassword(newPassword, salt)
        context.dataStore.edit {
            it[Keys.ADMIN_PWD_SALT] = salt
            it[Keys.ADMIN_PWD_HASH] = hash
            it[Keys.ADMIN_LOCK_ENABLED] = true
            it[Keys.ONBOARDING_SECURITY_SHOWN] = true
        }
    }

    suspend fun setAdminLockEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.ADMIN_LOCK_ENABLED] = enabled }
    }

    suspend fun removeAdminPassword() {
        context.dataStore.edit {
            it[Keys.ADMIN_PWD_SALT] = ""
            it[Keys.ADMIN_PWD_HASH] = ""
            it[Keys.ADMIN_LOCK_ENABLED] = false
        }
    }

    suspend fun markOnboardingSecurityShown() {
        context.dataStore.edit { it[Keys.ONBOARDING_SECURITY_SHOWN] = true }
    }

    suspend fun updateMikrotikConfig(host: String, port: String, user: String, disabledProfile: String) {
        context.dataStore.edit {
            it[Keys.MIKROTIK_HOST] = host.trim()
            it[Keys.MIKROTIK_PORT] = port.trim().ifBlank { "8728" }
            it[Keys.MIKROTIK_USER] = user.trim()
            it[Keys.MIKROTIK_PROFILE] = disabledProfile.trim().ifBlank { "expired" }
        }
    }
}
