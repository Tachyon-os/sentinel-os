package dev.tachyon.sentinel.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.usage by preferencesDataStore("usage")

/** Launch counts for the USAGE sort. */
class UsageStore(private val context: Context) {
    val uses: Flow<Map<String, Int>> = context.usage.data.map { p -> p.asMap().entries.associate { it.key.name to (it.value as Int) } }

    suspend fun bump(key: String) {
        val k = intPreferencesKey(key)
        context.usage.edit { it[k] = (it[k] ?: 0) + 1 }
    }
}
