package com.nova.launcher

import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Shapes
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nova.octavia.NovaOctaviaPower
import com.nova.octavia.NovaTheme
import com.nova.octavia.ThemeParseResult

private data class AppEntry(val title: String, val packageName: String)
private data class DesignCategory(val title: String, val styles: List<String>)

private val designCategories = listOf(
    DesignCategory("Apple", listOf("Original Macintosh", "Frutiger Aero", "Minimal Era", "Liquid Glass")),
    DesignCategory("Microsoft", listOf("Windows Classic", "Windows 7", "Fluent Design")),
    DesignCategory("Xbox", listOf("Original Xbox", "Xbox 360", "Modern Xbox")),
    DesignCategory("PlayStation", listOf("PlayStation 1", "PlayStation 2", "PlayStation 5")),
    DesignCategory("Nintendo", listOf("NES Era", "Wii Era", "Nintendo Switch")),
    DesignCategory("PC / Mac", listOf("Classic Desktop", "Modern Desktop"))
)

class MainActivity : ComponentActivity() {
    private val prefs by lazy { getSharedPreferences("nova_settings", MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            var selectedCategory by remember { mutableStateOf(prefs.getString("category", null)) }
            var selectedStyle by remember { mutableStateOf(prefs.getString("style", null)) }
            var importedTheme by remember { mutableStateOf(prefs.getString("custom_theme", null)?.let(::parseTheme)) }
            var importMessage by remember { mutableStateOf<String?>(null) }
            var apps by remember { mutableStateOf(loadApps()) }
            var query by remember { mutableStateOf("") }

            val themePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
                if (uri != null) {
                    val result = readTheme(uri)
                    when (result) {
                        is ThemeParseResult.Success -> {
                            importedTheme = result.theme
                            prefs.edit().putString("custom_theme", result.theme.rawJson).apply()
                            selectedCategory = "Custom"
                            selectedStyle = result.theme.name
                            prefs.edit().putString("category", "Custom").putString("style", result.theme.name).apply()
                            importMessage = "Theme “${result.theme.name}” imported."
                        }
                        is ThemeParseResult.Error -> importMessage = result.message
                    }
                }
            }

            val palette = if (selectedCategory == "Custom") importedTheme?.palette else NovaOctaviaPower.preset(selectedStyle.orEmpty())
            val visuals = importedTheme?.takeIf { selectedCategory == "Custom" }?.visuals ?: NovaOctaviaPower.visualPreset(selectedStyle.orEmpty())
            val radius = (palette?.cornerRadiusDp ?: 18).dp
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(palette?.primary ?: android.graphics.Color.rgb(184, 199, 255)),
                    secondary = Color(palette?.secondary ?: android.graphics.Color.rgb(130, 150, 190)),
                    background = Color(palette?.background ?: android.graphics.Color.rgb(16, 17, 22)),
                    surface = Color(palette?.card ?: android.graphics.Color.rgb(26, 28, 35)),
                    surfaceVariant = Color(palette?.surface ?: android.graphics.Color.rgb(45, 47, 55)),
                    onBackground = Color(palette?.onBackground ?: android.graphics.Color.WHITE),
                    onSurface = Color(palette?.onBackground ?: android.graphics.Color.WHITE),
                    onSurfaceVariant = Color(palette?.muted ?: android.graphics.Color.rgb(190, 194, 205))
                ),
                shapes = Shapes(
                    small = RoundedCornerShape((radius.value * 0.55f).dp),
                    medium = RoundedCornerShape(radius),
                    large = RoundedCornerShape((radius.value * 1.25f).dp)
                )
            ) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    when {
                        selectedCategory == null -> CategoryPicker(
                            customTheme = importedTheme,
                            message = importMessage,
                            onImport = { themePicker.launch(arrayOf("*/*")) },
                            onSelect = {
                                if (it == "Custom" && importedTheme != null) {
                                    selectedCategory = "Custom"
                                    selectedStyle = importedTheme!!.name
                                    prefs.edit().putString("category", "Custom")
                                        .putString("style", importedTheme!!.name).apply()
                                } else {
                                    selectedCategory = it
                                }
                            }
                        )
                        selectedStyle == null -> StylePicker(
                            category = selectedCategory!!,
                            onBack = { selectedCategory = null },
                            onSelect = { style ->
                                selectedStyle = style
                                prefs.edit().putString("category", selectedCategory)
                                    .putString("style", style).apply()
                            }
                        )
                        else -> HomeScreen(
                            style = selectedStyle!!,
                            apps = apps.filter { it.title.contains(query, ignoreCase = true) },
                            query = query,
                            onQueryChange = { query = it },
                            onChangeStyle = { selectedCategory = null; selectedStyle = null },
                            onOpenApp = ::launchApp,
                            visuals = visuals
                        )
                    }
                }
            }
        }
    }

    private fun readTheme(uri: Uri): ThemeParseResult {
        return try {
            val raw = contentResolver.openInputStream(uri)?.use { stream ->
                val bytes = stream.readBytes()
                if (bytes.size > NovaOctaviaPower.MAX_THEME_BYTES) {
                    return ThemeParseResult.Error("Theme file is larger than 512 KB.")
                }
                bytes.toString(Charsets.UTF_8)
            } ?: return ThemeParseResult.Error("Could not read this file.")
            NovaOctaviaPower.parse(raw)
        } catch (_: Exception) {
            ThemeParseResult.Error("Could not open this theme file.")
        }
    }

    private fun parseTheme(raw: String): NovaTheme? =
        (NovaOctaviaPower.parse(raw) as? ThemeParseResult.Success)?.theme

    private fun loadApps(): List<AppEntry> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return packageManager.queryIntentActivities(intent, PackageManager.MATCH_ALL)
            .mapNotNull { info ->
                val label = info.loadLabel(packageManager)?.toString() ?: return@mapNotNull null
                AppEntry(label, info.activityInfo.packageName)
            }
            .distinctBy { it.packageName }
            .sortedBy { it.title.lowercase() }
    }

    private fun launchApp(packageName: String) {
        packageManager.getLaunchIntentForPackage(packageName)?.let(::startActivity)
    }
}

@Composable
private fun CategoryPicker(
    customTheme: NovaTheme?,
    message: String?,
    onImport: () -> Unit,
    onSelect: (String) -> Unit
) {
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("NOVA", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                Text("Choose your theme", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            }
            OutlinedButton(onClick = onImport, shape = RoundedCornerShape(16.dp)) {
                Text("+", style = MaterialTheme.typography.headlineSmall)
                Text(" Add", modifier = Modifier.padding(start = 4.dp))
            }
        }
        Text("Choose a collection, then select its visual style.",
            Modifier.padding(top = 8.dp, bottom = 16.dp), color = Color.LightGray)
        if (message != null) {
            Text(message, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(bottom = 10.dp))
        }
        if (customTheme != null) {
            Card(
                Modifier.fillMaxWidth().padding(bottom = 10.dp).clickable { onSelect("Custom") },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text("★  ${customTheme.name}", fontWeight = FontWeight.SemiBold)
                    Text("Imported theme", color = Color.LightGray, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 145.dp),
            contentPadding = PaddingValues(bottom = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(designCategories, key = { it.title }) { category ->
                Card(
                    Modifier.fillMaxWidth().clickable { onSelect(category.title) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(category.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text("${category.styles.size} styles", color = Color.LightGray, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun StylePicker(category: String, onBack: () -> Unit, onSelect: (String) -> Unit) {
    val styles = designCategories.firstOrNull { it.title == category }?.styles.orEmpty()
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
        Text("NOVA / $category", color = MaterialTheme.colorScheme.primary)
        Text("Choose a style", style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 12.dp))
        styles.forEach { style ->
            Card(
                Modifier.fillMaxWidth().padding(vertical = 5.dp).clickable { onSelect(style) },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp)
            ) { Text(style, Modifier.padding(18.dp), style = MaterialTheme.typography.titleMedium) }
        }
        Button(onClick = onBack, modifier = Modifier.padding(top = 12.dp)) { Text("Back") }
    }
}

@Composable
private fun HomeScreen(
    style: String,
    apps: List<AppEntry>,
    query: String,
    onQueryChange: (String) -> Unit,
    onChangeStyle: () -> Unit,
    onOpenApp: (String) -> Unit,
    visuals: com.nova.octavia.NovaVisuals
) {
    val backgroundColor = MaterialTheme.colorScheme.background
    val accentColor = MaterialTheme.colorScheme.primary
    val backdrop = if (visuals.backgroundStyle == "gradient") {
        Brush.verticalGradient(listOf(backgroundColor, accentColor.copy(alpha = 0.24f), backgroundColor))
    } else Brush.verticalGradient(listOf(backgroundColor, backgroundColor))
    Column(Modifier.fillMaxSize().background(backdrop).padding(horizontal = 18.dp, vertical = 24.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("NOVA", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                if (visuals.showClock) Text("9:41  ·  Good day", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                else Text("Good day", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(style, color = Color.LightGray, style = MaterialTheme.typography.bodySmall)
            }
            Button(onClick = onChangeStyle) { Text("Style") }
        }
        OutlinedTextField(
            value = query, onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 12.dp),
            singleLine = true, label = { Text("Search apps") }, shape = RoundedCornerShape(16.dp)
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Applications", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            Text("${apps.size}", color = Color.LightGray)
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(if (visuals.layout == "list") 1 else visuals.columns),
            modifier = Modifier.fillMaxSize().padding(top = 12.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(apps, key = { it.packageName }, span = { item ->
                if (visuals.layout == "dashboard" && item == apps.firstOrNull()) GridItemSpan(maxLineSpan) else GridItemSpan(1)
            }) { app ->
                Card(
                    Modifier.fillMaxWidth().then(if (visuals.layout == "dashboard" && app == apps.firstOrNull()) Modifier.padding(bottom = 2.dp) else Modifier).clickable { onOpenApp(app.packageName) },
                    colors = CardDefaults.cardColors(containerColor = if (visuals.tileStyle == "glass") MaterialTheme.colorScheme.surface.copy(alpha = 0.72f) else MaterialTheme.colorScheme.surface),
                    border = if (visuals.tileStyle == "outlined") androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)) else null,
                    shape = RoundedCornerShape(if (visuals.tileStyle == "outlined") 8.dp else 18.dp)
                ) {
                    Column(Modifier.fillMaxWidth().then(if (visuals.layout == "list") Modifier.padding(horizontal = 8.dp, vertical = 2.dp) else Modifier.padding(12.dp)).then(if (visuals.layout == "dashboard" && app == apps.firstOrNull()) Modifier.padding(vertical = 12.dp) else Modifier),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center) {
                        Text(app.title.take(1).uppercase(), style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.primary)
                        Text(app.title, style = MaterialTheme.typography.bodySmall,
                            maxLines = 2, modifier = Modifier.padding(top = 6.dp))
                    }
                }
            }
        }
    }
}
