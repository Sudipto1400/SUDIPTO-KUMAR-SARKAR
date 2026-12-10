package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.vaultDataStore: DataStore<Preferences> by preferencesDataStore(name = "html_vault_prefs")

class VaultPreferences(private val context: Context) {
  private val themeKey = stringPreferencesKey("hv_theme")
  private val seededKey = booleanPreferencesKey("hv_seed")

  val themeMode: Flow<ThemeMode> =
    context.vaultDataStore.data.map { prefs -> ThemeMode.fromKey(prefs[themeKey]) }

  suspend fun setThemeMode(mode: ThemeMode) {
    context.vaultDataStore.edit { prefs -> prefs[themeKey] = mode.toKey() }
  }

  suspend fun isSeeded(): Boolean = context.vaultDataStore.data.first()[seededKey] == true

  suspend fun markSeeded() {
    context.vaultDataStore.edit { prefs -> prefs[seededKey] = true }
  }
}
