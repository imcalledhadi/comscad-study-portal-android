package com.comscad.portal.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.store by preferencesDataStore(name = "comscad_prefs")
private val DARK = booleanPreferencesKey("dark_mode")

/** Light / dark mode choice (website: localStorage "theme"). */
class Prefs(private val context: Context) {
    val darkMode: Flow<Boolean> = context.store.data.map { it[DARK] ?: false }
    suspend fun setDarkMode(v: Boolean) {
        context.store.edit { it[DARK] = v }
    }
}
