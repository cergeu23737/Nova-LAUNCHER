package com.nova.octavia

import android.graphics.Color
import org.json.JSONObject

/**
 * Nova Octavia Power — parser and runtime palette for .theme-nova packages.
 * Theme files are data-only JSON. They never contain executable code.
 */
data class NovaTheme(
    val name: String,
    val category: String,
    val style: String,
    val author: String,
    val description: String,
    val palette: NovaPalette,
    val visuals: NovaVisuals = NovaVisuals(),
    val rawJson: String
)

data class NovaPalette(
    val background: Int = Color.rgb(16, 17, 22),
    val surface: Int = Color.rgb(26, 28, 35),
    val primary: Int = Color.rgb(184, 199, 255),
    val onBackground: Int = Color.WHITE,
    val secondary: Int = Color.rgb(130, 150, 190),
    val muted: Int = Color.rgb(190, 194, 205),
    val card: Int = Color.rgb(26, 28, 35),
    val cornerRadiusDp: Int = 18
)

data class NovaVisuals(
    val layout: String = "grid",
    val backgroundStyle: String = "solid",
    val tileStyle: String = "flat",
    val columns: Int = 3,
    val showClock: Boolean = true
)

sealed class ThemeParseResult {
    data class Success(val theme: NovaTheme) : ThemeParseResult()
    data class Error(val message: String) : ThemeParseResult()
}

object NovaOctaviaPower {
    const val ENGINE_NAME = "Nova Octavia Power"
    const val FORMAT_ID = "nova-theme"
    const val FORMAT_VERSION = 2
    const val MAX_THEME_BYTES = 512 * 1024

    fun preset(style: String): NovaPalette = when (style.lowercase()) {
        "frutiger aero" -> NovaPalette(
            background = Color.rgb(18, 75, 103), surface = Color.rgb(31, 125, 151),
            primary = Color.rgb(130, 235, 238), onBackground = Color.WHITE,
            secondary = Color.rgb(76, 183, 204), muted = Color.rgb(206, 235, 238),
            card = Color.rgb(31, 125, 151), cornerRadiusDp = 22
        )
        "liquid glass" -> NovaPalette(
            background = Color.rgb(20, 23, 32), surface = Color.rgb(47, 53, 68),
            primary = Color.rgb(178, 204, 255), onBackground = Color.WHITE,
            secondary = Color.rgb(132, 157, 210), muted = Color.rgb(198, 207, 226),
            card = Color.rgb(47, 53, 68), cornerRadiusDp = 24
        )
        "windows 7" -> NovaPalette(
            background = Color.rgb(25, 61, 83), surface = Color.rgb(43, 83, 105),
            primary = Color.rgb(126, 211, 245), onBackground = Color.WHITE,
            secondary = Color.rgb(111, 177, 211), muted = Color.rgb(215, 230, 239),
            card = Color.rgb(43, 83, 105), cornerRadiusDp = 16
        )
        "fluent design", "modern desktop" -> NovaPalette(
            background = Color.rgb(31, 31, 31), surface = Color.rgb(45, 45, 45),
            primary = Color.rgb(96, 205, 255), onBackground = Color.WHITE,
            secondary = Color.rgb(130, 130, 130), muted = Color.rgb(190, 190, 190),
            card = Color.rgb(45, 45, 45), cornerRadiusDp = 12
        )
        "original macintosh", "windows classic", "classic desktop", "nes era" -> NovaPalette(
            background = Color.rgb(32, 32, 32), surface = Color.rgb(64, 64, 64),
            primary = Color.rgb(230, 230, 230), onBackground = Color.WHITE,
            secondary = Color.rgb(170, 170, 170), muted = Color.rgb(205, 205, 205),
            card = Color.rgb(64, 64, 64), cornerRadiusDp = 6
        )
        "minimal era" -> NovaPalette(
            background = Color.rgb(248, 248, 248), surface = Color.rgb(255, 255, 255),
            primary = Color.rgb(35, 35, 35), onBackground = Color.rgb(25, 25, 25),
            secondary = Color.rgb(90, 90, 90), muted = Color.rgb(110, 110, 110),
            card = Color.rgb(255, 255, 255), cornerRadiusDp = 10
        )
        "xbox 360" -> NovaPalette(
            background = Color.rgb(20, 34, 24), surface = Color.rgb(37, 57, 41),
            primary = Color.rgb(141, 214, 94), onBackground = Color.WHITE,
            secondary = Color.rgb(102, 171, 75), muted = Color.rgb(198, 218, 193),
            card = Color.rgb(37, 57, 41), cornerRadiusDp = 14
        )
        "original xbox", "modern xbox" -> NovaPalette(
            background = Color.rgb(12, 25, 15), surface = Color.rgb(26, 48, 31),
            primary = Color.rgb(104, 220, 95), onBackground = Color.WHITE,
            secondary = Color.rgb(72, 165, 78), muted = Color.rgb(188, 216, 188),
            card = Color.rgb(26, 48, 31), cornerRadiusDp = 12
        )
        "playstation 1", "playstation 2" -> NovaPalette(
            background = Color.rgb(29, 35, 52), surface = Color.rgb(48, 58, 82),
            primary = Color.rgb(164, 184, 232), onBackground = Color.WHITE,
            secondary = Color.rgb(111, 135, 191), muted = Color.rgb(202, 210, 229),
            card = Color.rgb(48, 58, 82), cornerRadiusDp = 8
        )
        "nintendo switch", "playstation 5" -> NovaPalette(
            background = Color.rgb(18, 20, 27), surface = Color.rgb(35, 39, 50),
            primary = Color.rgb(255, 75, 95), onBackground = Color.WHITE,
            secondary = Color.rgb(100, 154, 235), muted = Color.rgb(201, 205, 216),
            card = Color.rgb(35, 39, 50), cornerRadiusDp = 18
        )
        "wii era" -> NovaPalette(
            background = Color.rgb(224, 237, 245), surface = Color.rgb(255, 255, 255),
            primary = Color.rgb(0, 151, 204), onBackground = Color.rgb(38, 49, 58),
            secondary = Color.rgb(108, 190, 218), muted = Color.rgb(91, 111, 123),
            card = Color.rgb(255, 255, 255), cornerRadiusDp = 20
        )
        else -> NovaPalette()
    }

    fun visualPreset(style: String): NovaVisuals = when (style.lowercase()) {
        "windows 7", "frutiger aero" -> NovaVisuals(layout = "dashboard", backgroundStyle = "gradient", tileStyle = "glass", columns = 3)
        "wii era", "minimal era" -> NovaVisuals(layout = "grid", backgroundStyle = "solid", tileStyle = "outlined", columns = 3)
        "xbox 360", "original xbox", "modern xbox", "playstation 1", "playstation 2", "playstation 5", "nintendo switch" -> NovaVisuals(layout = "dashboard", backgroundStyle = "gradient", tileStyle = "flat", columns = 3)
        "windows classic", "original macintosh", "classic desktop", "nes era" -> NovaVisuals(layout = "list", backgroundStyle = "solid", tileStyle = "outlined", columns = 2)
        else -> NovaVisuals()
    }

    fun parse(raw: String): ThemeParseResult {
        if (raw.toByteArray(Charsets.UTF_8).size > MAX_THEME_BYTES) {
            return ThemeParseResult.Error("Theme file is larger than 512 KB.")
        }
        return try {
            val json = JSONObject(raw)
            if (json.optString("format") != FORMAT_ID || json.optInt("version") !in 1..FORMAT_VERSION) {
                return ThemeParseResult.Error("Unsupported Nova theme format or version.")
            }
            val name = json.optString("name").trim()
            if (name.isEmpty() || name.length > 64) {
                return ThemeParseResult.Error("Theme name must contain 1–64 characters.")
            }
            val colors = json.optJSONObject("colors") ?: JSONObject()
            val palette = NovaPalette(
                background = color(colors, "background", Color.rgb(16, 17, 22)),
                surface = color(colors, "surface", Color.rgb(26, 28, 35)),
                primary = color(colors, "primary", Color.rgb(184, 199, 255)),
                onBackground = color(colors, "onBackground", Color.WHITE),
                secondary = color(colors, "secondary", Color.rgb(130, 150, 190)),
                muted = color(colors, "muted", Color.rgb(190, 194, 205)),
                card = color(colors, "card", Color.rgb(26, 28, 35)),
                cornerRadiusDp = json.optInt("cornerRadiusDp", 18).coerceIn(4, 32)
            )
            val visualJson = json.optJSONObject("visuals") ?: JSONObject()
            val visuals = NovaVisuals(
                layout = visualJson.optString("layout", "grid").takeIf { it in setOf("grid", "dashboard", "list") } ?: "grid",
                backgroundStyle = visualJson.optString("backgroundStyle", "solid").takeIf { it in setOf("solid", "gradient") } ?: "solid",
                tileStyle = visualJson.optString("tileStyle", "flat").takeIf { it in setOf("flat", "glass", "outlined") } ?: "flat",
                columns = visualJson.optInt("columns", 3).coerceIn(2, 5),
                showClock = visualJson.optBoolean("showClock", true)
            )
            ThemeParseResult.Success(
                NovaTheme(
                    name = name,
                    category = json.optString("category", "Custom").take(64),
                    style = json.optString("style", name).take(64),
                    author = json.optString("author", "Unknown").take(64),
                    description = json.optString("description", "").take(500),
                    palette = palette,
                    visuals = visuals,
                    rawJson = raw
                )
            )
        } catch (_: Exception) {
            ThemeParseResult.Error("The file is not valid Nova theme JSON.")
        }
    }

    private fun color(json: JSONObject, key: String, fallback: Int): Int {
        val value = json.optString(key, "")
        if (!value.matches(Regex("^#[0-9A-Fa-f]{6}$"))) return fallback
        return try { Color.parseColor(value) } catch (_: Exception) { fallback }
    }
}
