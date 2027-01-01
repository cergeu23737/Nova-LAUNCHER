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

sealed class ThemeParseResult {
    data class Success(val theme: NovaTheme) : ThemeParseResult()
    data class Error(val message: String) : ThemeParseResult()
}

object NovaOctaviaPower {
    const val ENGINE_NAME = "Nova Octavia Power"
    const val FORMAT_ID = "nova-theme"
    const val FORMAT_VERSION = 1
    const val MAX_THEME_BYTES = 512 * 1024

    fun preset(style: String): NovaPalette = when (style.lowercase()) {
        "frutiger aero" -> NovaPalette(
            background = Color.rgb(18, 75, 103),
            surface = Color.rgb(31, 125, 151),
            primary = Color.rgb(130, 235, 238),
            onBackground = Color.WHITE,
            secondary = Color.rgb(76, 183, 204),
            muted = Color.rgb(206, 235, 238),
            card = Color.rgb(31, 125, 151),
            cornerRadiusDp = 22
        )
        "liquid glass" -> NovaPalette(
            background = Color.rgb(20, 23, 32),
            surface = Color.rgb(47, 53, 68),
            primary = Color.rgb(178, 204, 255),
            onBackground = Color.WHITE,
            secondary = Color.rgb(132, 157, 210),
            muted = Color.rgb(198, 207, 226),
            card = Color.rgb(47, 53, 68),
            cornerRadiusDp = 24
        )
        "windows 7" -> NovaPalette(
            background = Color.rgb(25, 61, 83),
            surface = Color.rgb(43, 83, 105),
            primary = Color.rgb(126, 211, 245),
            onBackground = Color.WHITE
        )
        "fluent design" -> NovaPalette(
            background = Color.rgb(31, 31, 31),
            surface = Color.rgb(45, 45, 45),
            primary = Color.rgb(96, 205, 255),
            onBackground = Color.WHITE
        )
        "original macintosh", "windows classic", "classic desktop" -> NovaPalette(
            background = Color.rgb(32, 32, 32),
            surface = Color.rgb(64, 64, 64),
            primary = Color.rgb(230, 230, 230),
            onBackground = Color.WHITE
        )
        "nintendo switch", "modern xbox", "playstation 5" -> NovaPalette(
            background = Color.rgb(18, 20, 27),
            surface = Color.rgb(35, 39, 50),
            primary = Color.rgb(255, 75, 95),
            onBackground = Color.WHITE
        )
        else -> NovaPalette()
    }

    fun parse(raw: String): ThemeParseResult {
        if (raw.toByteArray(Charsets.UTF_8).size > MAX_THEME_BYTES) {
            return ThemeParseResult.Error("Theme file is larger than 512 KB.")
        }
        return try {
            val json = JSONObject(raw)
            if (json.optString("format") != FORMAT_ID || json.optInt("version") != FORMAT_VERSION) {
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
            ThemeParseResult.Success(
                NovaTheme(
                    name = name,
                    category = json.optString("category", "Custom").take(64),
                    style = json.optString("style", name).take(64),
                    author = json.optString("author", "Unknown").take(64),
                    description = json.optString("description", "").take(500),
                    palette = palette,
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
