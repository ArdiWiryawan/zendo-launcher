package com.zendolauncher.core

enum class UsageEventType {
    FOREGROUND,
    BACKGROUND,
    SCREEN_OFF,
}

data class RawUsageEvent(
    val packageName: String,
    val type: UsageEventType,
    val timestampMillis: Long,
    val className: String? = null,
)

data class AppUsageSummary(
    val packageName: String,
    val foregroundMillis: Long,
    val launchCount: Int,
)

data class DailyUsageSnapshot(
    val totalForegroundMillis: Long,
    val totalLaunches: Int,
    val byPackage: Map<String, AppUsageSummary>,
) {
    fun topApps(limit: Int = 6, excludedPackages: Set<String> = emptySet()): List<AppUsageSummary> =
        byPackage.values
            .filter { it.packageName !in excludedPackages && it.foregroundMillis > 0L }
            .sortedByDescending { it.foregroundMillis }
            .take(limit)

    companion object {
        val EMPTY = DailyUsageSnapshot(0L, 0, emptyMap())
    }
}

/**
 * Pure Kotlin aggregator over Android usage events from local midnight to [nowMillis].
 *
 * Counts exact foreground time inside `[dayStartMillis, nowMillis]` and launch count
 * per package so the launcher can show honest, calm screen-time context without
 * background polling or yesterday's bucket bleed.
 */
object UsageCalculator {

    private const val INTERNAL_TRANSITION_WINDOW_MS = 1_500L

    fun aggregate(
        events: List<RawUsageEvent>,
        dayStartMillis: Long,
        nowMillis: Long,
        excludedPackages: Set<String> = emptySet(),
    ): DailyUsageSnapshot {
        if (nowMillis <= dayStartMillis || events.isEmpty()) return DailyUsageSnapshot.EMPTY

        val sorted = events
            .asSequence()
            .filter { it.timestampMillis in dayStartMillis..nowMillis }
            .sortedBy { it.timestampMillis }
            .toList()

        var activePkg: String? = null
        var activeClass: String? = null
        var activeStart = 0L
        var lastClosedPkg: String? = null
        var lastClosedTime = Long.MIN_VALUE

        val durations = HashMap<String, Long>()
        val launches = HashMap<String, Int>()

        fun closeActive(atMillis: Long) {
            val pkg = activePkg ?: return
            val delta = (atMillis - activeStart).coerceAtLeast(0L)
            durations[pkg] = (durations[pkg] ?: 0L) + delta
            lastClosedPkg = pkg
            lastClosedTime = atMillis
            activePkg = null
            activeClass = null
            activeStart = 0L
        }

        for (event in sorted) {
            when (event.type) {
                UsageEventType.FOREGROUND -> {
                    val pkg = event.packageName
                    if (pkg.isBlank()) continue
                    if (activePkg == pkg) {
                        val delta = (event.timestampMillis - activeStart).coerceAtLeast(0L)
                        durations[pkg] = (durations[pkg] ?: 0L) + delta
                        activeStart = event.timestampMillis
                        activeClass = event.className
                    } else {
                        if (activePkg != null) {
                            closeActive(event.timestampMillis)
                        }
                        val isDebounce = lastClosedPkg == pkg &&
                            lastClosedTime != Long.MIN_VALUE &&
                            (event.timestampMillis - lastClosedTime) < INTERNAL_TRANSITION_WINDOW_MS
                        if (!isDebounce) {
                            launches[pkg] = (launches[pkg] ?: 0) + 1
                        }
                        activePkg = pkg
                        activeClass = event.className
                        activeStart = event.timestampMillis
                    }
                }
                UsageEventType.BACKGROUND -> {
                    val pkg = event.packageName
                    if (pkg.isBlank()) continue
                    if (activePkg == pkg &&
                        (activeClass == null || event.className == null || activeClass == event.className)
                    ) {
                        closeActive(event.timestampMillis)
                    }
                }
                UsageEventType.SCREEN_OFF -> {
                    closeActive(event.timestampMillis)
                }
            }
        }

        // Any session still open at nowMillis counts up to nowMillis.
        closeActive(nowMillis)

        val summaries = HashMap<String, AppUsageSummary>()
        val allPackages = (durations.keys + launches.keys) - excludedPackages
        var totalMillis = 0L
        var totalLaunches = 0
        for (pkg in allPackages) {
            val ms = durations[pkg] ?: 0L
            val count = launches[pkg] ?: 0
            if (ms > 0L || count > 0) {
                summaries[pkg] = AppUsageSummary(pkg, ms, count)
                totalMillis += ms
                totalLaunches += count
            }
        }
        return DailyUsageSnapshot(
            totalForegroundMillis = totalMillis,
            totalLaunches = totalLaunches,
            byPackage = summaries,
        )
    }

    fun mergeWithSystemTotals(
        eventSnapshot: DailyUsageSnapshot,
        systemForegroundMillis: Map<String, Long>,
        excludedPackages: Set<String> = emptySet(),
    ): DailyUsageSnapshot {
        val allPackages = (eventSnapshot.byPackage.keys + systemForegroundMillis.keys) - excludedPackages
        val summaries = HashMap<String, AppUsageSummary>()
        var totalMillis = 0L
        var totalLaunches = 0

        for (pkg in allPackages) {
            val eventSummary = eventSnapshot.byPackage[pkg]
            val sysMillis = (systemForegroundMillis[pkg] ?: 0L).coerceAtLeast(0L)
            if (eventSummary != null) {
                val mergedMillis = maxOf(eventSummary.foregroundMillis, sysMillis)
                if (mergedMillis > 0L || eventSummary.launchCount > 0) {
                    summaries[pkg] = eventSummary.copy(foregroundMillis = mergedMillis)
                    totalMillis += mergedMillis
                    totalLaunches += eventSummary.launchCount
                }
            } else if (sysMillis > 0L) {
                summaries[pkg] = AppUsageSummary(pkg, sysMillis, launchCount = 1)
                totalMillis += sysMillis
                totalLaunches += 1
            }
        }

        return DailyUsageSnapshot(
            totalForegroundMillis = totalMillis,
            totalLaunches = totalLaunches,
            byPackage = summaries,
        )
    }

    fun formatDuration(millis: Long): String {
        if (millis <= 0L) return "0m"
        val totalMinutes = millis / 60_000L
        if (totalMinutes < 1L) return "<1m"
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        return when {
            hours == 0L -> "${minutes}m"
            minutes == 0L -> "${hours}h"
            else -> "${hours}h ${minutes}m"
        }
    }

    fun formatCompactMirror(summary: AppUsageSummary?): String {
        if (summary == null || (summary.foregroundMillis <= 0L && summary.launchCount <= 0)) {
            return "Today: not opened yet"
        }
        val dur = formatDuration(summary.foregroundMillis)
        val opens = summary.launchCount.coerceAtLeast(1)
        return "Today: $dur · opened ${opens}×"
    }
}
