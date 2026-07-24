package com.ledger.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "ledger_settings")

/** Dark mode setting: 0 = follow system, 1 = force light, 2 = force dark. */
class UserPreferences(private val context: Context) {

    private object Keys {
        val DARK_MODE_OVERRIDE = intPreferencesKey("dark_mode_override")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
    }

    val darkModeOverride: Flow<Int> =
        context.dataStore.data.map { it[Keys.DARK_MODE_OVERRIDE] ?: 0 }

    val dynamicColorEnabled: Flow<Boolean> =
        context.dataStore.data.map { it[Keys.DYNAMIC_COLOR] ?: true }

    suspend fun setDarkModeOverride(value: Int) {
        context.dataStore.edit { it[Keys.DARK_MODE_OVERRIDE] = value }
    }

    suspend fun setDynamicColorEnabled(value: Boolean) {
        context.dataStore.edit { it[Keys.DYNAMIC_COLOR] = value }
    }
}
