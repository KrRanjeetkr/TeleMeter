package com.trident.telemetry.data.repository

import android.content.pm.ApplicationInfo
import com.trident.telemetry.domain.model.AppCategory
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Maps [ApplicationInfo.category] into clean display [AppCategory] values, with a keyword
 * fallback for legacy apps (installed before Android O or that never declared a category).
 */
@Singleton
class AppCategoryClassifier @Inject constructor() {

    fun classify(appInfo: ApplicationInfo): AppCategory {
        // 1. Prefer the system-declared category (API 26+).
        when (appInfo.category) {
            ApplicationInfo.CATEGORY_SOCIAL -> return AppCategory.SOCIAL
            ApplicationInfo.CATEGORY_VIDEO -> return AppCategory.VIDEO_MEDIA
            ApplicationInfo.CATEGORY_PRODUCTIVITY -> return AppCategory.PRODUCTIVITY
            ApplicationInfo.CATEGORY_GAME -> return AppCategory.GAMING
            ApplicationInfo.CATEGORY_AUDIO -> return AppCategory.AUDIO
            ApplicationInfo.CATEGORY_NEWS -> return AppCategory.NEWS
            ApplicationInfo.CATEGORY_MAPS -> return AppCategory.MAPS
            ApplicationInfo.CATEGORY_IMAGE -> return AppCategory.VIDEO_MEDIA
        }

        // 2. Game flag set via legacy manifest attribute.
        @Suppress("DEPRECATION")
        if (appInfo.flags and ApplicationInfo.FLAG_IS_GAME != 0) {
            return AppCategory.GAMING
        }

        // 3. Keyword fallback over the package name.
        return classifyByPackageName(appInfo.packageName)
    }

    /** Public keyword-only classifier (used when only a package name is known). */
    fun classifyByPackageName(packageName: String): AppCategory {
        val pkg = packageName.lowercase()

        return when {
            matchesAny(pkg, SOCIAL_KEYWORDS) -> AppCategory.SOCIAL
            matchesAny(pkg, BROWSER_KEYWORDS) -> AppCategory.BROWSER
            matchesAny(pkg, VIDEO_KEYWORDS) -> AppCategory.VIDEO_MEDIA
            matchesAny(pkg, AUDIO_KEYWORDS) -> AppCategory.AUDIO
            matchesAny(pkg, GAME_KEYWORDS) -> AppCategory.GAMING
            matchesAny(pkg, MAPS_KEYWORDS) -> AppCategory.MAPS
            matchesAny(pkg, NEWS_KEYWORDS) -> AppCategory.NEWS
            matchesAny(pkg, PRODUCTIVITY_KEYWORDS) -> AppCategory.PRODUCTIVITY
            matchesAny(pkg, UTILITY_KEYWORDS) -> AppCategory.UTILITIES
            else -> AppCategory.UNCATEGORIZED
        }
    }

    private fun matchesAny(pkg: String, keywords: Array<String>): Boolean =
        keywords.any { pkg.contains(it) }

    private companion object {
        val SOCIAL_KEYWORDS = arrayOf(
            "facebook", "instagram", "whatsapp", "messenger", "snapchat", "twitter",
            "x.android", "tiktok", "telegram", "discord", "linkedin", "reddit",
            "pinterest", "threads", "signal", "wechat", "line.android"
        )
        val BROWSER_KEYWORDS = arrayOf(
            "chrome", "firefox", "browser", "opera", "brave", "duckduckgo", "edge", "samsung.android.sbrowser"
        )
        val VIDEO_KEYWORDS = arrayOf(
            "youtube", "netflix", "primevideo", "hotstar", "disney", "hulu", "vlc",
            "mxtech", "video", "player", "plex", "twitch"
        )
        val AUDIO_KEYWORDS = arrayOf(
            "spotify", "music", "soundcloud", "gaana", "wynk", "audio", "podcast",
            "pandora", "deezer", "saavn"
        )
        val GAME_KEYWORDS = arrayOf(
            "game", "games", "supercell", "king.", "playrix", "miniclip", "pubg",
            "garena", "roblox", "minecraft", "candycrush"
        )
        val MAPS_KEYWORDS = arrayOf(
            "maps", "navigation", "uber", "ola", "lyft", "waze", "ridewith", "flight",
            "makemytrip", "booking", "airbnb"
        )
        val NEWS_KEYWORDS = arrayOf(
            "news", "inshorts", "dailyhunt", "flipboard", "feedly", "nytimes", "bbc", "cnn"
        )
        val PRODUCTIVITY_KEYWORDS = arrayOf(
            "docs", "sheets", "slides", "office", "word", "excel", "powerpoint",
            "outlook", "gmail", "mail", "calendar", "keep", "notion", "evernote",
            "drive", "dropbox", "onedrive", "slack", "teams", "zoom", "meet", "trello"
        )
        val UTILITY_KEYWORDS = arrayOf(
            "settings", "calculator", "clock", "files", "camera", "gallery", "contacts",
            "phone", "dialer", "clean", "scanner", "flashlight", "weather", "vpn",
            "manager", "tool", "keyboard"
        )
    }
}
