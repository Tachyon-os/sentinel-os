package dev.tachyon.sentinel.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

private val Context.store by preferencesDataStore("sentinel")
private val KEY = stringPreferencesKey("settings")

class SettingsStore(private val context: Context) {
    val settings: Flow<Settings> = context.store.data.map { decodeSettings(it[KEY]) }.distinctUntilChanged()

    suspend fun update(change: (Settings) -> Settings) {
        context.store.edit { it[KEY] = encodeSettings(change(decodeSettings(it[KEY]))) }
    }
}
