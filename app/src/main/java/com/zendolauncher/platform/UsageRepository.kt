package com.zendolauncher.platform

import android.Manifest
import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Process
import android.os.UserManager
import android.provider.Settings
import com.zendolauncher.core.AppUsageSummary
import com.zendolauncher.core.DailyUsageSnapshot
import com.zendolauncher.core.RawUsageEvent
import com.zendolauncher.core.SocialAppDefaults
import com.zendolauncher.core.UsageCalculator
import com.zendolauncher.core.UsageEventType
import java.time.LocalDate
import java.time.ZoneId

/**
 * Reads today's per-app foreground time and launch count from Android's [UsageStatsManager].
 *
 * Strictly opt-in: if the user has not granted Usage Access in system Settings, [hasAccess]
 * returns false and [readToday] returns [DailyUsageSnapshot.EMPTY] without prompting.
 */
class UsageRepository(private val context: Context) {

    @Suppress("DEPRECATION")
    fun hasAccess(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager
        if (appOps != null) {
            val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                appOps.unsafeCheckOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName,
                )
            } else {
                appOps.checkOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName,
                )
            }
            if (mode == AppOpsManager.MODE_ALLOWED) return true
            if (mode == AppOpsManager.MODE_DEFAULT &&
                context.checkCallingOrSelfPermission(Manifest.permission.PACKAGE_USAGE_STATS) ==
                PackageManager.PERMISSION_GRANTED
            ) {
                return true
            }
        }
        val manager = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return false
        val now = System.currentTimeMillis()
        val probe = runCatching {
            manager.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, now - 86_400_000L, now)
        }.getOrNull()
        return !probe.isNullOrEmpty()
    }

    fun readToday(nowMillis: Long = System.currentTimeMillis()): DailyUsageSnapshot {
        if (!hasAccess()) return DailyUsageSnapshot.EMPTY
        val manager = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return DailyUsageSnapshot.EMPTY

        val zone = ZoneId.systemDefault()
        val dayStart = LocalDate.now(zone).atStartOfDay(zone).toInstant().toEpochMilli()
        if (nowMillis <= dayStart) return DailyUsageSnapshot.EMPTY

        val excludedPackages = setOf(
            context.packageName,
            "android",
            "com.android.systemui",
            "com.android.permissioncontroller",
            "com.google.android.permissioncontroller",
        )
        val launchablePackages = discoverLaunchablePackages()

        val rawEvents = ArrayList<RawUsageEvent>()
        val usageEvents = runCatching { manager.queryEvents(dayStart, nowMillis) }.getOrNull()
        if (usageEvents != null) {
            val event = UsageEvents.Event()
            while (usageEvents.hasNextEvent()) {
                if (!usageEvents.getNextEvent(event)) break
                val mappedType = mapEventType(event.eventType) ?: continue
                val pkg = event.packageName ?: ""
                if (mappedType != UsageEventType.SCREEN_OFF && pkg.isBlank()) continue
                rawEvents += RawUsageEvent(
                    packageName = pkg,
                    type = mappedType,
                    timestampMillis = event.timeStamp,
                    className = event.className,
                )
            }
        }

        val eventSnapshot = UsageCalculator.aggregate(
            events = rawEvents,
            dayStartMillis = dayStart,
            nowMillis = nowMillis,
            excludedPackages = excludedPackages,
        )

        val systemTotals = HashMap<String, Long>()
        val stats = runCatching {
            manager.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, dayStart, nowMillis)
        }.getOrNull().orEmpty()
        val bucketWindowStart = dayStart - 6L * 3_600_000L
        for (stat in stats) {
            val pkg = stat.packageName ?: continue
            if (pkg in excludedPackages) continue
            if (stat.lastTimeUsed < dayStart || stat.firstTimeStamp < bucketWindowStart) continue
            val fg = stat.totalTimeInForeground
            if (fg <= 0L) continue
            if (launchablePackages.isNotEmpty() &&
                pkg !in launchablePackages &&
                !SocialAppDefaults.isSocialPackage(pkg)
            ) {
                continue
            }
            systemTotals[pkg] = maxOf(systemTotals[pkg] ?: 0L, fg)
        }

        val merged = UsageCalculator.mergeWithSystemTotals(
            eventSnapshot = eventSnapshot,
            systemForegroundMillis = systemTotals,
            excludedPackages = excludedPackages,
        )

        if (launchablePackages.isEmpty()) return merged

        val filtered = HashMap<String, AppUsageSummary>()
        var totalMillis = 0L
        var totalLaunches = 0
        for ((pkg, summary) in merged.byPackage) {
            if (pkg in launchablePackages || SocialAppDefaults.isSocialPackage(pkg)) {
                filtered[pkg] = summary
                totalMillis += summary.foregroundMillis
                totalLaunches += summary.launchCount
            }
        }
        return DailyUsageSnapshot(
            totalForegroundMillis = totalMillis,
            totalLaunches = totalLaunches,
            byPackage = filtered,
        )
    }

    private fun discoverLaunchablePackages(): Set<String> {
        val launcherApps = context.getSystemService(LauncherApps::class.java) ?: return emptySet()
        val userManager = context.getSystemService(UserManager::class.java) ?: return emptySet()
        val packages = HashSet<String>()
        val profiles = runCatching { userManager.userProfiles }.getOrNull().orEmpty()
        for (user in profiles) {
            val activities = runCatching { launcherApps.getActivityList(null, user) }.getOrNull().orEmpty()
            for (activity in activities) {
                val pkg = activity.applicationInfo?.packageName ?: continue
                if (pkg != context.packageName) {
                    packages += pkg
                }
            }
        }
        return packages
    }

    fun settingsIntent(): Intent =
        Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun openUsageAccessSettings() {
        val direct = Intent(
            Settings.ACTION_USAGE_ACCESS_SETTINGS,
            Uri.fromParts("package", context.packageName, null),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (runCatching { context.startActivity(direct) }.isSuccess) return
        runCatching { context.startActivity(settingsIntent()) }
    }

    fun openSystemScreenTime() {
        val wellbeingPackages = listOf(
            "com.google.android.apps.wellbeing",
            "com.samsung.android.forest",
        )
        for (pkg in wellbeingPackages) {
            val launch = runCatching {
                context.packageManager.getLaunchIntentForPackage(pkg)
                    ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }.getOrNull()
            if (launch != null && runCatching { context.startActivity(launch) }.isSuccess) return
        }
        val wellbeingAction = Intent("com.google.android.apps.wellbeing.action.HOME")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (runCatching { context.startActivity(wellbeingAction) }.isSuccess) return
        openUsageAccessSettings()
    }

    @Suppress("DEPRECATION")
    private fun mapEventType(type: Int): UsageEventType? = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && type == UsageEvents.Event.ACTIVITY_RESUMED ->
            UsageEventType.FOREGROUND
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && type == UsageEvents.Event.ACTIVITY_PAUSED ->
            UsageEventType.BACKGROUND
        type == UsageEvents.Event.MOVE_TO_FOREGROUND -> UsageEventType.FOREGROUND
        type == UsageEvents.Event.MOVE_TO_BACKGROUND -> UsageEventType.BACKGROUND
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
            (type == UsageEvents.Event.SCREEN_NON_INTERACTIVE || type == UsageEvents.Event.KEYGUARD_SHOWN) ->
            UsageEventType.SCREEN_OFF
        type == UsageEvents.Event.DEVICE_SHUTDOWN -> UsageEventType.SCREEN_OFF
        else -> null
    }
}
