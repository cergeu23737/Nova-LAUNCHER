package com.nova.launcher

import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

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
            var apps by remember { mutableStateOf(loadApps()) }
            var query by remember { mutableStateOf("") }

            MaterialTheme(colorScheme = darkColorScheme(
                primary = Color(0xFFB8C7FF),
                background = Color(0xFF101116),
                surface = Color(0xFF1A1C23)
            )) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    when {
                        selectedCategory == null -> CategoryPicker { selectedCategory = it }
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
                            onOpenApp = ::launchApp
                        )
                    }
                }
            }
        }
    }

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
private fun CategoryPicker(onSelect: (String) -> Unit) {
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
        Text("NOVA", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
        Text("Choose your world", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("Select a collection. You will choose its visual style next.",
            Modifier.padding(top = 8.dp, bottom = 24.dp), color = Color.LightGray)
        designCategories.forEach { category ->
            Card(
                Modifier.fillMaxWidth().padding(vertical = 5.dp).clickable { onSelect(category.title) },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp)
            ) { Text(category.title, Modifier.padding(18.dp), style = MaterialTheme.typography.titleMedium) }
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
    onOpenApp: (String) -> Unit
) {
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 24.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("NOVA", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                Text("Good day", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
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
            columns = GridCells.Adaptive(minSize = 92.dp),
            modifier = Modifier.fillMaxSize().padding(top = 12.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(apps, key = { it.packageName }) { app ->
                Card(
                    Modifier.fillMaxWidth().clickable { onOpenApp(app.packageName) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(Modifier.fillMaxWidth().padding(12.dp),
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
