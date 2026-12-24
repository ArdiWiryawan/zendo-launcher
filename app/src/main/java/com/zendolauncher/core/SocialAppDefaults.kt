package com.zendolauncher.core

import com.zendolauncher.model.LaunchTarget

/**
 * Curated package and label matcher for common social-media and short-video doomscrolling
 * apps so Mindful Gate works out of the box on a fresh install without locking messaging
 * or utility apps.
 */
object SocialAppDefaults {

    private val SOCIAL_PACKAGES: Set<String> = setOf(
        "com.instagram.android",
        "com.instagram.lite",
        "com.instagram.barcelona", // Threads
        "com.zhiliaoapp.musically", // TikTok global
        "com.ss.android.ugc.trill", // TikTok Asia
        "com.zhiliaoapp.musically.go", // TikTok Lite
        "com.ss.android.ugc.aweme",
        "com.twitter.android", // X / Twitter
        "com.twitter.android.lite", // X / Twitter Lite
        "com.google.android.youtube",
        "app.revanced.android.youtube",
        "com.facebook.katana",
        "com.facebook.lite",
        "com.reddit.frontpage",
        "com.snapchat.android",
        "com.pinterest",
        "com.kwai.bulldog", // SnackVideo
        "com.kwai.video", // Kwai
        "video.like", // Likee
        "tv.twitch.android.app",
        "com.linkedin.android",
        "xyz.blueskyweb.app", // Bluesky
        "com.tumblr",
        "com.ninegag.android.app", // 9GAG
        "com.bstar.intl", // Bilibili global
        "tv.danmaku.bili", // Bilibili
    )

    private val SOCIAL_LABELS: Set<String> = setOf(
        "instagram",
        "instagram lite",
        "threads",
        "tiktok",
        "tiktok lite",
        "x",
        "twitter",
        "youtube",
        "facebook",
        "facebook lite",
        "reddit",
        "snapchat",
        "pinterest",
        "snackvideo",
        "likee",
        "twitch",
        "9gag",
        "bluesky",
        "tumblr",
    )

    fun isSocialPackage(packageName: String): Boolean =
        packageName.lowercase() in SOCIAL_PACKAGES

    fun isSocialTarget(target: LaunchTarget): Boolean =
        !target.isShortcut &&
            (isSocialPackage(target.packageName) || target.label.trim().lowercase() in SOCIAL_LABELS)

    fun findSocialKeys(targets: List<LaunchTarget>): Set<String> =
        targets.asSequence()
            .filter { isSocialTarget(it) }
            .map { it.key }
            .toSet()
}
