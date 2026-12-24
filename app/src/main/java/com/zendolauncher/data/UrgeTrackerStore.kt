package com.zendolauncher.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate

/**
 * Per-day local counters powering escalating Mindful Gate friction and calm
 * reinforcement ("N urges paused today"). Never uploaded; resets every local midnight.
 */
data class DailyUrgeStats(
    val dateEpochDay: Long,
    val attemptsByKey: Map<String, Int>,
    val urgesResistedToday: Int,
) {
    fun attemptsFor(key: String): Int = attemptsByKey[key] ?: 0

    companion object {
        val EMPTY = DailyUrgeStats(
            dateEpochDay = 0L,
            attemptsByKey = emptyMap(),
            urgesResistedToday = 0,
        )
    }
}

class UrgeTrackerStore(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private val _stats = MutableStateFlow(read())
    val stats: StateFlow<DailyUrgeStats> = _stats.asStateFlow()

    fun todayEpochDay(): Long = LocalDate.now().toEpochDay()

    fun refreshIfNewDay() {
        val currentDay = todayEpochDay()
        if (_stats.value.dateEpochDay != currentDay) {
            val fresh = DailyUrgeStats(currentDay, emptyMap(), 0)
            persist(fresh)
            _stats.value = fresh
        }
    }

    fun attemptsFor(key: String): Int {
        refreshIfNewDay()
        return _stats.value.attemptsFor(key)
    }

    fun recordAttempt(key: String) {
        refreshIfNewDay()
        val current = _stats.value
        val updated = current.attemptsByKey.toMutableMap()
        updated[key] = (updated[key] ?: 0) + 1
        val next = current.copy(attemptsByKey = updated)
        persist(next)
        _stats.value = next
    }

    fun recordResisted() {
        refreshIfNewDay()
        val current = _stats.value
        val next = current.copy(urgesResistedToday = current.urgesResistedToday + 1)
        persist(next)
        _stats.value = next
    }

    private fun read(): DailyUrgeStats {
        val today = todayEpochDay()
        val storedDay = prefs.getLong(KEY_DATE_EPOCH_DAY, -1L)
        if (storedDay != today) {
            return DailyUrgeStats(today, emptyMap(), 0)
        }
        val resisted = prefs.getInt(KEY_RESISTED, 0).coerceAtLeast(0)
        val rawAttempts = prefs.getString(KEY_ATTEMPTS, "").orEmpty()
        val attempts = decodeAttempts(rawAttempts)
        return DailyUrgeStats(today, attempts, resisted)
    }

    private fun persist(value: DailyUrgeStats) {
        prefs.edit {
            putLong(KEY_DATE_EPOCH_DAY, value.dateEpochDay)
            putInt(KEY_RESISTED, value.urgesResistedToday)
            putString(KEY_ATTEMPTS, encodeAttempts(value.attemptsByKey))
        }
    }

    private fun encodeAttempts(map: Map<String, Int>): String =
        map.entries.joinToString(ENTRY_SEP) { (k, v) -> "${k.replace(KV_SEP, "")}$KV_SEP$v" }

    private fun decodeAttempts(raw: String): Map<String, Int> {
        if (raw.isBlank()) return emptyMap()
        val out = LinkedHashMap<String, Int>()
        raw.split(ENTRY_SEP).forEach { entry ->
            val idx = entry.lastIndexOf(KV_SEP)
            if (idx > 0) {
                val key = entry.substring(0, idx)
                val count = entry.substring(idx + 1).toIntOrNull()
                if (count != null && count > 0) out[key] = count
            }
        }
        return out
    }

    companion object {
        private const val PREFS = "urge_tracker"
        private const val KEY_DATE_EPOCH_DAY = "date_epoch_day"
        private const val KEY_ATTEMPTS = "attempts"
        private const val KEY_RESISTED = "urges_resisted"
        private const val ENTRY_SEP = "\n"
        private const val KV_SEP = "\t"
    }
}
