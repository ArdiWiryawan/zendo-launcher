package com.zendolauncher.core

import com.zendolauncher.model.LaunchTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AddictionAppCatalogTest {

    @Test
    fun classifiesSocialGamesAndBrowsers() {
        val ig = LaunchTarget("com.instagram.android", ".Main", "Instagram")
        val discord = LaunchTarget("com.discord", ".Main", "Discord")
        val mlbb = LaunchTarget("com.mobile.legends", ".Main", "Mobile Legends")
        val genshin = LaunchTarget("com.miHoYo.GenshinImpact", ".Main", "Genshin Impact")
        val chrome = LaunchTarget("com.android.chrome", ".Main", "Chrome")
        val customBrowser = LaunchTarget("com.example.web", ".Main", "My Fast Browser")
        val notes = LaunchTarget("com.example.notes", ".Main", "Notes")
        val shortcut = LaunchTarget("com.android.chrome", null, "Chrome Shortcut", shortcutId = "s1")

        assertEquals(RiskCategory.SOCIAL, AddictionAppCatalog.categoryOf(ig))
        assertEquals(RiskCategory.SOCIAL, AddictionAppCatalog.categoryOf(discord))
        assertEquals(RiskCategory.GAMES, AddictionAppCatalog.categoryOf(mlbb))
        assertEquals(RiskCategory.GAMES, AddictionAppCatalog.categoryOf(genshin))
        assertEquals(RiskCategory.BROWSERS, AddictionAppCatalog.categoryOf(chrome))
        assertEquals(RiskCategory.BROWSERS, AddictionAppCatalog.categoryOf(customBrowser))
        assertNull(AddictionAppCatalog.categoryOf(notes))
        assertNull(AddictionAppCatalog.categoryOf(shortcut))
        assertTrue(AddictionAppCatalog.isBrowser(chrome))
    }

    @Test
    fun keysForCategory_returnsOnlyMatchingTargets() {
        val all = listOf(
            LaunchTarget("com.instagram.android", ".Main", "Instagram"),
            LaunchTarget("com.mobile.legends", ".Main", "Mobile Legends"),
            LaunchTarget("com.android.chrome", ".Main", "Chrome"),
            LaunchTarget("com.example.calc", ".Main", "Calculator"),
        )
        assertEquals(setOf("com.mobile.legends/.Main"), AddictionAppCatalog.keysForCategory(all, RiskCategory.GAMES))
        assertEquals(setOf("com.android.chrome/.Main"), AddictionAppCatalog.keysForCategory(all, RiskCategory.BROWSERS))
    }
}
