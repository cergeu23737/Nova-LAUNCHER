package com.nova.creator

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.json.JSONObject
import com.nova.octavia.NovaOctaviaPower
import com.nova.octavia.ThemeParseResult

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            var name by remember { mutableStateOf("My Nova Theme") }
            var author by remember { mutableStateOf("") }
            var description by remember { mutableStateOf("") }
            var background by remember { mutableStateOf("#101116") }
            var surface by remember { mutableStateOf("#1A1C23") }
            var primary by remember { mutableStateOf("#B8C7FF") }
            var secondary by remember { mutableStateOf("#8296BE") }
            var muted by remember { mutableStateOf("#BEC2CD") }
            var onBackground by remember { mutableStateOf("#FFFFFF") }
            var cornerRadius by remember { mutableStateOf("18") }
            var layout by remember { mutableStateOf("grid") }
            var backgroundStyle by remember { mutableStateOf("solid") }
            var tileStyle by remember { mutableStateOf("flat") }
            var columns by remember { mutableStateOf("3") }
            var showClock by remember { mutableStateOf(true) }
            var status by remember { mutableStateOf("Edit the details, then export your .theme-nova file.") }

            val openTheme = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocument()
            ) { uri ->
                if (uri != null) {
                    try {
                        val raw = contentResolver.openInputStream(uri)?.use { stream ->
                            val bytes = stream.readBytes()
                            require(bytes.size <= NovaOctaviaPower.MAX_THEME_BYTES) { "Theme file is larger than 512 KB." }
                            bytes.toString(Charsets.UTF_8)
                        } ?: error("Cannot read this file.")
                        when (val parsed = NovaOctaviaPower.parse(raw)) {
                            is ThemeParseResult.Success -> {
                                val json = JSONObject(raw)
                                val colors = json.optJSONObject("colors") ?: JSONObject()
                                name = parsed.theme.name
                                author = parsed.theme.author
                                description = parsed.theme.description
                                background = colors.optString("background", "#101116")
                                surface = colors.optString("surface", "#1A1C23")
                                primary = colors.optString("primary", "#B8C7FF")
                                secondary = colors.optString("secondary", "#8296BE")
                                muted = colors.optString("muted", "#BEC2CD")
                                onBackground = colors.optString("onBackground", "#FFFFFF")
                                cornerRadius = parsed.theme.palette.cornerRadiusDp.toString()
                                layout = parsed.theme.visuals.layout
                                backgroundStyle = parsed.theme.visuals.backgroundStyle
                                tileStyle = parsed.theme.visuals.tileStyle
                                columns = parsed.theme.visuals.columns.toString()
                                showClock = parsed.theme.visuals.showClock
                                status = "Theme opened. You can edit and export it."
                            }
                            is ThemeParseResult.Error -> status = parsed.message
                        }
                    } catch (_: Exception) {
                        status = "Could not open theme file."
                    }
                }
            }

            val saveFile = rememberLauncherForActivityResult(
                ActivityResultContracts.CreateDocument("application/json")
            ) { uri ->
                if (uri != null) {
                    try {
                        val json = JSONObject()
                            .put("format", "nova-theme")
                            .put("version", 2)
                            .put("visuals", JSONObject()
                                .put("layout", "grid")
                                .put("backgroundStyle", "solid")
                                .put("tileStyle", "flat")
                                .put("columns", 3)
                                .put("showClock", showClock)
                                .put("layout", layout)
                                .put("backgroundStyle", backgroundStyle)
                                .put("tileStyle", tileStyle)
                                .put("columns", columns.toIntOrNull()?.coerceIn(2, 5) ?: 3))
                            .put("name", name.trim())
                            .put("category", "Custom")
                            .put("style", name.trim())
                            .put("author", author.trim())
                            .put("description", description.trim())
                            .put("colors", JSONObject()
                                .put("background", background.trim())
                                .put("surface", surface.trim())
                                .put("primary", primary.trim())
                                .put("secondary", secondary.trim())
                                .put("muted", muted.trim())
                                .put("onBackground", onBackground.trim()))
                            .put("cornerRadiusDp", cornerRadius.toIntOrNull() ?: 18)
                        when (val validation = NovaOctaviaPower.parse(json.toString())) {
                            is ThemeParseResult.Success -> Unit
                            is ThemeParseResult.Error -> error(validation.message)
                        }
                        contentResolver.openOutputStream(uri)?.use {
                            it.write(json.toString(2).toByteArray(Charsets.UTF_8))
                        } ?: error("Cannot open the selected file.")
                        status = "Theme exported successfully."
                    } catch (error: Exception) {
                        status = "Export failed: ${error.message ?: "unknown error"}"
                    }
                }
            }

            MaterialTheme(colorScheme = darkColorScheme(primary = Color(0xFFB8C7FF))) {
                Surface(Modifier.fillMaxSize(), color = Color(0xFF101116)) {
                    Column(
                        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("NOVA CREATOR", color = Color(0xFFB8C7FF), style = MaterialTheme.typography.labelLarge)
                        Text("Theme editor", style = MaterialTheme.typography.headlineMedium)
                        Text("Powered by Nova Octavia Power", color = Color.LightGray)
                        OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Theme name") }, singleLine = true)
                        OutlinedTextField(author, { author = it }, Modifier.fillMaxWidth(), label = { Text("Author") }, singleLine = true)
                        OutlinedTextField(description, { description = it }, Modifier.fillMaxWidth(), label = { Text("Description") })
                        Text("Live preview", style = MaterialTheme.typography.titleMedium)
                        NovaThemePreview(background, surface, primary, secondary, muted, onBackground, cornerRadius.toIntOrNull()?.coerceIn(4, 32) ?: 18)
                        Text("Visual layout", style = MaterialTheme.typography.titleMedium)
                        Text("Layout: grid / dashboard / list")
                        OutlinedTextField(layout, { layout = it.lowercase().filter(Char::isLetter).take(12) }, Modifier.fillMaxWidth(), label = { Text("Layout") }, singleLine = true)
                        Text("Background: solid / gradient · Tiles: flat / glass / outlined", style = MaterialTheme.typography.bodySmall)
                        OutlinedTextField(backgroundStyle, { backgroundStyle = it.lowercase().filter(Char::isLetter).take(12) }, Modifier.fillMaxWidth(), label = { Text("Background style") }, singleLine = true)
                        OutlinedTextField(tileStyle, { tileStyle = it.lowercase().filter(Char::isLetter).take(12) }, Modifier.fillMaxWidth(), label = { Text("Tile style") }, singleLine = true)
                        OutlinedTextField(columns, { columns = it.filter(Char::isDigit).take(1) }, Modifier.fillMaxWidth(), label = { Text("Columns · 2–5") }, singleLine = true)
                        androidx.compose.material3.Switch(checked = showClock, onCheckedChange = { showClock = it })
                        Text("Show clock")
                        Text("Color palette", style = MaterialTheme.typography.titleMedium)
                        ColorField("Background", background) { background = it }
                        ColorField("Surface", surface) { surface = it }
                        ColorField("Primary", primary) { primary = it }
                        ColorField("Secondary", secondary) { secondary = it }
                        ColorField("Muted text", muted) { muted = it }
                        ColorField("Text", onBackground) { onBackground = it }
                        OutlinedTextField(value = cornerRadius, onValueChange = { cornerRadius = it.filter(Char::isDigit).take(2) }, modifier = Modifier.fillMaxWidth(), label = { Text("Corner radius · 4–32 dp") }, singleLine = true)
                        Row(
                            Modifier.fillMaxWidth().background(Color(0xFF1A1C23), RoundedCornerShape(16.dp)).padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(background, surface, primary, onBackground).forEach { hex ->
                                val color = runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(Color.Gray)
                                Spacer(Modifier.weight(1f).height(34.dp).background(color, RoundedCornerShape(8.dp)))
                            }
                        }
                        Button(
                            onClick = { openTheme.launch(arrayOf("*/*")) },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Open existing theme") }
                        Button(
                            onClick = { saveFile.launch(name.trim().ifBlank { "My-Nova-Theme" } + ".theme-nova") },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = name.isNotBlank() && listOf(background, surface, primary, secondary, muted, onBackground)
                                .all { it.matches(Regex("^#[0-9A-Fa-f]{6}$")) } && (cornerRadius.toIntOrNull() ?: 0) in 4..32 && layout in setOf("grid", "dashboard", "list") && backgroundStyle in setOf("solid", "gradient") && tileStyle in setOf("flat", "glass", "outlined") && (columns.toIntOrNull() ?: 0) in 2..5
                        ) { Text("Export .theme-nova") }
                        Text(status, color = Color.LightGray, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun NovaThemePreview(background: String, surface: String, primary: String, secondary: String, muted: String, onBackground: String, cornerRadius: Int) {
    fun parse(hex: String, fallback: Long): Color = runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(Color(fallback))
    val bg = parse(background, 0xFF101116)
    val panel = parse(surface, 0xFF1A1C23)
    val accent = parse(primary, 0xFFB8C7FF)
    val secondaryColor = parse(secondary, 0xFF8296BE)
    val mutedColor = parse(muted, 0xFFBEC2CD)
    val textColor = parse(onBackground, 0xFFFFFFFF)
    val radius = RoundedCornerShape(cornerRadius.dp)
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape((cornerRadius + 4).dp), colors = CardDefaults.cardColors(containerColor = bg)) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("9:41", color = mutedColor, style = MaterialTheme.typography.labelSmall)
                Text("NOVA", color = accent, style = MaterialTheme.typography.labelSmall)
            }
            Text("Good morning", color = mutedColor, style = MaterialTheme.typography.labelMedium)
            Text("Your space.", color = textColor, style = MaterialTheme.typography.headlineSmall)
            Card(modifier = Modifier.fillMaxWidth(), shape = radius, colors = CardDefaults.cardColors(containerColor = panel)) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Search apps", color = mutedColor)
                    Text("⌕", color = accent)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Phone", "Browser", "Photos", "Music").forEachIndexed { index, label ->
                    val tile = if (index % 2 == 0) panel else secondaryColor.copy(alpha = 0.22f)
                    Card(modifier = Modifier.weight(1f), shape = radius, colors = CardDefaults.cardColors(containerColor = tile)) {
                        Column(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(listOf("☎", "◎", "▣", "♫")[index], color = accent)
                            Text(label, color = textColor, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        }
                    }
                }
            }
            Card(modifier = Modifier.fillMaxWidth(), shape = radius, colors = CardDefaults.cardColors(containerColor = panel)) {
                Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Home", color = accent, style = MaterialTheme.typography.labelMedium)
                    Text("Apps     Widgets     Settings", color = mutedColor, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun ColorField(label: String, value: String, onValueChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text("$label · #RRGGBB") },
        singleLine = true,
        isError = !value.matches(Regex("^#[0-9A-Fa-f]{6}$"))
    )
}
