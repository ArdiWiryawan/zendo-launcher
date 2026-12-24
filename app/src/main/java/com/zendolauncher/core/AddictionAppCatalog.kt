package com.zendolauncher.core

import com.zendolauncher.model.LaunchTarget

/**
 * The three primary digital-addiction vectors Zendo Launcher guards against.
 */
enum class RiskCategory(val label: String, val tag: String) {
    SOCIAL("Social", "social"),
    GAMES("Heavy Games", "game"),
    BROWSERS("Browsers", "browser"),
}

/**
 * Pure offline catalog classifying installed apps into [RiskCategory] vectors so
 * users can shield social feeds, heavy games, and adult-content browser vectors
 * in one tap — without network lookups or QUERY_ALL_PACKAGES.
 */
object AddictionAppCatalog {

    private val EXTRA_SOCIAL_PACKAGES: Set<String> = setOf(
        "com.discord",
        "org.telegram.messenger",
        "org.telegram.messenger.web",
        "org.thunderdog.challegram", // Telegram X
    )

    private val EXTRA_SOCIAL_LABELS: Set<String> = setOf(
        "discord",
        "telegram",
        "telegram x",
    )

    private val GAME_PACKAGES: Set<String> = setOf(
        "com.mobile.legends",
        "com.tencent.ig", // PUBG Mobile global
        "com.pubg.imobile", // BGMI
        "com.dts.freefireth",
        "com.dts.freefiremax",
        "com.mihoyo.genshinimpact",
        "com.hoyoverse.hkrpgoversea", // Honkai: Star Rail
        "com.kurogame.wutheringwaves",
        "com.riotgames.league.wildrift",
        "com.activision.callofduty.shooter",
        "com.garena.game.codm",
        "com.roblox.client",
        "com.supercell.clashofclans",
        "com.supercell.clashroyale",
        "com.supercell.brawlstars",
        "com.mojang.minecraftpe",
    )

    private val GAME_LABEL_KEYWORDS: List<String> = listOf(
        "mobile legends",
        "mlbb",
        "pubg",
        "free fire",
        "genshin",
        "honkai",
        "wuthering waves",
        "roblox",
        "clash of clans",
        "clash royale",
        "brawl stars",
        "call of duty",
        "wild rift",
        "valorant",
        "minecraft",
    )

    private val BROWSER_PACKAGES: Set<String> = setOf(
        "com.android.chrome",
        "com.chrome.beta",
        "com.chrome.dev",
        "com.brave.browser",
        "org.mozilla.firefox",
        "org.mozilla.focus",
        "com.opera.browser",
        "com.opera.mini.native",
        "com.opera.gx",
        "com.microsoft.emmx",
        "com.sec.android.app.sbrowser",
        "com.duckduckgo.mobile.android",
        "com.ucmobile.intl",
        "com.kiwibrowser.browser",
        "com.vivaldi.browser",
        "com.yandex.browser",
        "com.mi.globalbrowser",
        "com.heytap.browser",
    )

    private val BROWSER_LABEL_KEYWORDS: List<String> = listOf(
        "chrome",
        "browser",
        "firefox",
        "brave",
        "opera",
        "edge",
        "duckduckgo",
        "vivaldi",
        "internet",
    )

    fun categoryOf(target: LaunchTarget): RiskCategory? {
        if (target.isShortcut) return null
        val pkg = target.packageName.lowercase()
        val label = target.label.trim().lowercase()

        if (isBrowserMatch(pkg, label)) return RiskCategory.BROWSERS
        if (isGameMatch(pkg, label)) return RiskCategory.GAMES
        if (SocialAppDefaults.isSocialTarget(target) || pkg in EXTRA_SOCIAL_PACKAGES || label in EXTRA_SOCIAL_LABELS) {
            return RiskCategory.SOCIAL
        }
        return null
    }

    fun isBrowser(target: LaunchTarget): Boolean =
        !target.isShortcut && isBrowserMatch(target.packageName.lowercase(), target.label.trim().lowercase())

    fun keysForCategory(targets: List<LaunchTarget>, category: RiskCategory): Set<String> =
        targets.asSequence()
            .filter { categoryOf(it) == category }
            .map { it.key }
            .toSet()

    fun targetsForCategory(targets: List<LaunchTarget>, category: RiskCategory): List<LaunchTarget> =
        targets.filter { categoryOf(it) == category }

    private fun isBrowserMatch(pkg: String, label: String): Boolean =
        pkg in BROWSER_PACKAGES || BROWSER_LABEL_KEYWORDS.any { label.contains(it) }

    private fun isGameMatch(pkg: String, label: String): Boolean =
        pkg in GAME_PACKAGES || GAME_LABEL_KEYWORDS.any { label.contains(it) }
}
