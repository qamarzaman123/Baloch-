package com.example.engine

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings

object AppLauncher {

    private data class KnownApp(
        val displayName: String,
        val aliases: List<String>,
        val packages: List<String>
    )

    private val knownApps = listOf(
        KnownApp(
            displayName = "WhatsApp",
            aliases = listOf("whatsapp", "whats app", "watsap", "wsap", "wa", "واٹس ایپ", "واٹسایپ"),
            packages = listOf("com.whatsapp", "com.whatsapp.w4b")
        ),
        KnownApp(
            displayName = "TikTok",
            aliases = listOf("tiktok", "tik tok", "ٹک ٹاک", "ٹکٹاک"),
            packages = listOf("com.zhiliaoapp.musically", "com.ss.android.ugc.trill")
        ),
        KnownApp(
            displayName = "Facebook",
            aliases = listOf("facebook", "face book", "fb", "فیس بک", "فیسبک"),
            packages = listOf("com.facebook.katana", "com.facebook.lite")
        ),
        KnownApp(
            displayName = "YouTube",
            aliases = listOf("youtube", "you tube", "yt", "یوٹیوب", "یو ٹیوب"),
            packages = listOf("com.google.android.youtube")
        ),
        KnownApp(
            displayName = "Instagram",
            aliases = listOf("instagram", "insta", "انسٹاگرام", "انسٹا"),
            packages = listOf("com.instagram.android")
        ),
        KnownApp(
            displayName = "Chrome",
            aliases = listOf("chrome", "browser", "google chrome", "کروم", "براؤزر"),
            packages = listOf("com.android.chrome")
        ),
        KnownApp(
            displayName = "Camera",
            aliases = listOf("camera", "cam", "کیمرہ", "کیمرا"),
            packages = listOf("com.android.camera", "com.google.android.GoogleCamera", "com.sec.android.app.camera")
        ),
        KnownApp(
            displayName = "Maps",
            aliases = listOf("maps", "google maps", "map", "میپس", "نقشہ"),
            packages = listOf("com.google.android.apps.maps")
        ),
        KnownApp(
            displayName = "Gmail",
            aliases = listOf("gmail", "email", "mail", "جی میل", "ای میل"),
            packages = listOf("com.google.android.gm")
        ),
        KnownApp(
            displayName = "Telegram",
            aliases = listOf("telegram", "ٹیلی گرام"),
            packages = listOf("org.telegram.messenger")
        ),
        KnownApp(
            displayName = "Snapchat",
            aliases = listOf("snapchat", "snap chat", "اسنیپ چیٹ", "سنیپ چیٹ"),
            packages = listOf("com.snapchat.android")
        ),
        KnownApp(
            displayName = "Play Store",
            aliases = listOf("play store", "playstore", "store", "پلے اسٹور", "پلے سٹور"),
            packages = listOf("com.android.vending")
        ),
        KnownApp(
            displayName = "Settings",
            aliases = listOf("settings", "setting", "سیٹنگز", "سیٹنگ"),
            packages = emptyList()
        ),
        KnownApp(
            displayName = "Gallery",
            aliases = listOf("gallery", "photos", "گیلری", "تصاویر"),
            packages = listOf("com.google.android.apps.photos", "com.sec.android.gallery3d", "com.miui.gallery")
        ),
        KnownApp(
            displayName = "Calculator",
            aliases = listOf("calculator", "calc", "کیلکولیٹر"),
            packages = listOf("com.google.android.calculator", "com.android.calculator2", "com.sec.android.app.popupcalculator")
        ),
        KnownApp(
            displayName = "Clock",
            aliases = listOf("clock", "alarm", "گھڑی", "الارم"),
            packages = listOf("com.google.android.deskclock", "com.android.deskclock", "com.sec.android.app.clockpackage")
        ),
        KnownApp(
            displayName = "Phone",
            aliases = listOf("phone", "dialer", "فون", "ڈائلر"),
            packages = listOf("com.google.android.dialer", "com.android.dialer", "com.samsung.android.dialer")
        ),
        KnownApp(
            displayName = "Spotify",
            aliases = listOf("spotify", "music", "اسپاٹائف", "میوزک"),
            packages = listOf("com.spotify.music")
        )
    )

    fun matchCanonicalAppName(spoken: String): String? {
        val norm = spoken.lowercase().trim()
        if (norm.isBlank()) return null
        return knownApps.firstOrNull { app ->
            app.aliases.any { alias -> alias == norm }
        }?.displayName
    }

    fun getInstalledWhatsAppPackage(context: Context): String? {
        val pm = context.packageManager
        for (pkg in listOf("com.whatsapp", "com.whatsapp.w4b")) {
            if (pm.getLaunchIntentForPackage(pkg) != null) return pkg
        }
        return null
    }

    fun launchApp(context: Context, rawName: String): Pair<Boolean, String> {
        val query = rawName.lowercase().trim()
        val pm = context.packageManager

        // Special system shortcut for Settings
        if (query in listOf("settings", "setting", "سیٹنگز", "سیٹنگ")) {
            return try {
                val intent = Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                true to "Settings khol di gayi"
            } catch (_: Exception) {
                false to "Settings kholne me masla hua"
            }
        }

        // 1. Check known popular apps first
        val knownMatch = knownApps.firstOrNull { app ->
            app.aliases.any { alias -> query == alias || query.contains(alias) || alias.contains(query) }
        }
        if (knownMatch != null) {
            for (pkg in knownMatch.packages) {
                val launchIntent = pm.getLaunchIntentForPackage(pkg)
                if (launchIntent != null) {
                    launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(launchIntent)
                    return true to "${knownMatch.displayName} khol diya"
                }
            }
        }

        // 2. Dynamic lookup across installed launcher apps (via <queries> MAIN/LAUNCHER)
        val mainIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(mainIntent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(mainIntent, 0)
        }

        val matchedResolve = apps.firstOrNull { info ->
            val label = info.loadLabel(pm).toString().lowercase()
            label == query
        } ?: apps.firstOrNull { info ->
            val label = info.loadLabel(pm).toString().lowercase()
            label.contains(query) || (query.length >= 3 && query.contains(label))
        }

        if (matchedResolve != null) {
            val pkg = matchedResolve.activityInfo.packageName
            val label = matchedResolve.loadLabel(pm).toString()
            val launchIntent = pm.getLaunchIntentForPackage(pkg)
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launchIntent)
                return true to "$label khol diya"
            }
        }

        val display = knownMatch?.displayName ?: rawName.replaceFirstChar { it.uppercase() }
        return false to "$display phone me install nahi mila"
    }
}
