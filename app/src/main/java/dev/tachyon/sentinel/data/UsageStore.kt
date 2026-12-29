package dev.tachyon.sentinel.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.usage by preferencesDataStore("usage")
private val Context.usageDays by preferencesDataStore("usage_days")

/** Launch counts for the USAGE sort. */
class UsageStore(private val context: Context) {
    val uses: Flow<Map<String, Int>> = context.usage.data.map { p -> p.asMap().entries.associate { it.key.name to (it.value as Int) } }

    /** Opens per app per day for the last month, keyed by [dayKey], for SIGNAL's TODAY and WEEK. */
    val log: Flow<Map<String, Int>> = context.usageDays.data.map { p -> p.asMap().entries.associate { it.key.name to (it.value as Int) } }

    suspend fun bump(key: String) {
        val k = intPreferencesKey(key)
        context.usage.edit { it[k] = (it[k] ?: 0) + 1 }
        val today = java.time.LocalDate.now().toEpochDay()
        context.usageDays.edit { p ->
            val d = intPreferencesKey(dayKey(today, key))
            p[d] = (p[d] ?: 0) + 1
            // a month is all any range needs
            p.asMap().keys.filter { (it.name.substringBefore('|').toLongOrNull() ?: today) < today - 31 }.forEach { p.remove(it) }
        }
    }
}
