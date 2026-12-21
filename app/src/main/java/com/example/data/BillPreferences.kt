package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.billCollectStore: DataStore<Preferences> by preferencesDataStore(name = "bill_collect_prefs")

data class BillPrefs(
    val language: AppLanguage = AppLanguage.BN,
    val lastBackupMillis: Long = 0L
)

class BillPreferences(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val LAST_BACKUP_MILLIS = longPreferencesKey("last_backup_millis")
    }

    val prefsFlow: Flow<BillPrefs> = context.billCollectStore.data.map { prefs ->
        BillPrefs(
            language = AppLanguage.fromCode(prefs[Keys.LANGUAGE] ?: AppLanguage.BN.code),
            lastBackupMillis = prefs[Keys.LAST_BACKUP_MILLIS] ?: 0L
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.billCollectStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setLastBackupMillis(millis: Long) {
        context.billCollectStore.edit { it[Keys.LAST_BACKUP_MILLIS] = millis }
    }
}
