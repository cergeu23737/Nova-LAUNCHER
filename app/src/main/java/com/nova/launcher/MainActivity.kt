package com.nova.launcher

import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items as lazyItems
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.border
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.nova.octavia.NovaOctaviaPower
import com.nova.octavia.NovaTheme
import com.nova.octavia.ThemeParseResult

private data class AppEntry(val title: String, val packageName: String)
private data class DesignCategory(val title: String, val styles: List<String>)

private val designCategories = listOf(
    DesignCategory("Apple", listOf("Original Macintosh", "Classic Desktop", "Modern Desktop", "Frutiger Aero", "Minimal Era", "Liquid Glass")),
    DesignCategory("Microsoft", listOf("Windows Classic", "Windows 7", "Fluent Design")),
    DesignCategory("Xbox", listOf("Original Xbox", "Xbox 360", "Modern Xbox")),
    DesignCategory("PlayStation", listOf("PlayStation 1", "PlayStation 2", "PlayStation 5")),
    DesignCategory("Nintendo", listOf("NES Era", "Wii Era", "Nintendo Switch")),
)

class MainActivity : ComponentActivity() {
    private val prefs by lazy { getSharedPreferences("nova_settings", MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            var language by remember { mutableStateOf(prefs.getString("language", "ru") ?: "ru") }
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
                            language = language,
                            onLanguageChange = { language = it; prefs.edit().putString("language", it).apply() },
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
                            language = language,
                            category = selectedCategory!!,
                            onBack = { selectedCategory = null },
                            onSelect = { style ->
                                selectedStyle = style
                                prefs.edit().putString("category", selectedCategory)
                                    .putString("style", style).apply()
                            }
                        )
                        else -> HomeScreen(
                            language = language,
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
    language: String,
    onLanguageChange: (String) -> Unit,
    customTheme: NovaTheme?,
    message: String?,
    onImport: () -> Unit,
    onSelect: (String) -> Unit
) {
    var focused by remember { mutableStateOf("Apple") }
    val scope = rememberCoroutineScope()
    val scrollState = androidx.compose.foundation.lazy.rememberLazyListState()
    val categories = remember(customTheme) {
        if (customTheme == null) designCategories
        else designCategories + DesignCategory("Custom", listOf(customTheme.name))
    }
    LaunchedEffect(focused) {
        val index = categories.indexOfFirst { it.title == focused }.coerceAtLeast(0)
        scrollState.animateScrollToItem(index)
    }

    Column(
        Modifier.fillMaxSize().padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("NOVA", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                Text(tr(language, "Выберите стиль", "Choose a style", "Оберіть стиль"), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            }
            OutlinedButton(onClick = { onLanguageChange(when (language) { "ru" -> "en"; "en" -> "uk"; else -> "ru" }) }, shape = RoundedCornerShape(14.dp)) {
                Text(language.uppercase(), fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.size(6.dp))
            OutlinedButton(onClick = onImport, shape = RoundedCornerShape(16.dp)) {
                Text("+", style = MaterialTheme.typography.headlineSmall)
                Text(" " + tr(language, "Добавить", "Add", "Додати"), modifier = Modifier.padding(start = 4.dp))
            }
        }
        Text(
            tr(language, "Выберите папку с коллекцией оформления", "Choose a design collection folder", "Оберіть папку з колекцією оформлення"),
            Modifier.padding(top = 8.dp, bottom = 22.dp),
            color = Color.LightGray
        )
        if (message != null) {
            Text(message, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(bottom = 10.dp))
        }
        LazyRow(
            state = scrollState,
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            contentPadding = PaddingValues(horizontal = 2.dp, vertical = 12.dp)
        ) {
            lazyItems(categories, key = { it.title }) { category ->
                val selected = focused == category.title
                val cardWidth by animateDpAsState(if (selected) 250.dp else 116.dp, tween(320, easing = FastOutSlowInEasing), label = "folder-width")
                val cardHeight by animateDpAsState(if (selected) 250.dp else 116.dp, tween(320, easing = FastOutSlowInEasing), label = "folder-height")
                val accent = when (category.title) {
                    "Apple" -> Color.White
                    "Microsoft" -> Color(0xFF38A6F5)
                    "Xbox" -> Color(0xFF20C65A)
                    "PlayStation" -> Color(0xFF9EA4B2)
                    "Nintendo" -> Color(0xFFE64040)
                    "Custom" -> MaterialTheme.colorScheme.primary
                    else -> Color(0xFFB8C7FF)
                }
                Card(
                    Modifier
                        .size(width = cardWidth, height = cardHeight)
                        .animateContentSize(tween(320))
                        .clickable {
                            focused = category.title
                            scope.launch { delay(180); onSelect(category.title) }
                        },
                    colors = CardDefaults.cardColors(
                        containerColor = if (selected) Color(0xFF101116) else Color(0xFF17191F)
                    ),
                    border = androidx.compose.foundation.BorderStroke(
                        if (selected) 2.dp else 1.dp,
                        if (selected) accent else Color(0xFF555963)
                    ),
                    shape = RoundedCornerShape(if (selected) 48.dp else 30.dp)
                ) {
                    Column(
                        Modifier.fillMaxSize().padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        CategoryMark(category.title, accent, selected)
                        Text(
                            category.title,
                            color = if (selected) Color.White else Color.LightGray,
                            style = if (selected) MaterialTheme.typography.titleLarge else MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            modifier = Modifier.padding(top = if (selected) 18.dp else 8.dp)
                        )
                        if (selected) {
                            Text(
                                if (category.title == "Custom") "Пользовательская тема" else "${category.styles.size} тем оформления",
                                color = Color.LightGray,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(top = 5.dp)
                            )
                        }
                    }
                }
            }
        }
        Button(
            onClick = { onSelect(focused) },
            modifier = Modifier.fillMaxWidth().padding(top = 22.dp),
            shape = RoundedCornerShape(18.dp)
        ) {
            Text(tr(language, if (focused == "Custom") "Открыть тему" else "Открыть коллекцию", if (focused == "Custom") "Open theme" else "Open collection", if (focused == "Custom") "Відкрити тему" else "Відкрити колекцію"))
        }
        Text(
            tr(language, "Нажмите на папку, чтобы открыть коллекцию", "Tap a folder to open its collection", "Натисніть на папку, щоб відкрити колекцію"),
            color = Color.Gray,
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
        )
    }
}

@Composable
private fun CategoryMark(category: String, accent: Color, selected: Boolean) {
    val markSize = if (selected) 92.dp else 48.dp
    when (category) {
        "Microsoft" -> {
            Column(Modifier.size(markSize), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    listOf(Color(0xFFF35325), Color(0xFF81BC06)).forEach {
                        Box(Modifier.weight(1f).fillMaxSize().background(it))
                    }
                }
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    listOf(Color(0xFF05A6F0), Color(0xFFFFBA08)).forEach {
                        Box(Modifier.weight(1f).fillMaxSize().background(it))
                    }
                }
            }
        }
        "Apple" -> Canvas(Modifier.size(markSize)) {
            val w = size.width
            val h = size.height
            val apple = androidx.compose.ui.graphics.Path().apply {
                moveTo(w * .51f, h * .28f)
                cubicTo(w * .36f, h * .15f, w * .13f, h * .28f, w * .12f, h * .53f)
                cubicTo(w * .10f, h * .76f, w * .25f, h * .96f, w * .40f, h * .91f)
                cubicTo(w * .48f, h * .88f, w * .53f, h * .88f, w * .61f, h * .91f)
                cubicTo(w * .79f, h * .97f, w * .91f, h * .70f, w * .89f, h * .49f)
                cubicTo(w * .75f, h * .40f, w * .63f, h * .42f, w * .51f, h * .50f)
                cubicTo(w * .58f, h * .39f, w * .57f, h * .29f, w * .51f, h * .28f)
                close()
            }
            drawPath(apple, Color.White)
            val leaf = androidx.compose.ui.graphics.Path().apply {
                moveTo(w * .53f, h * .23f)
                cubicTo(w * .54f, h * .10f, w * .68f, h * .04f, w * .78f, h * .08f)
                cubicTo(w * .77f, h * .20f, w * .66f, h * .27f, w * .53f, h * .23f)
                close()
            }
            drawPath(leaf, Color.White)
        }
        "Xbox" -> Canvas(Modifier.size(markSize)) {
            drawCircle(Color(0xFF107C10))
            val pad = size.width * .22f
            drawLine(Color.White, androidx.compose.ui.geometry.Offset(pad, pad), androidx.compose.ui.geometry.Offset(size.width - pad, size.height - pad), strokeWidth = size.width * .13f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
            drawLine(Color.White, androidx.compose.ui.geometry.Offset(size.width - pad, pad), androidx.compose.ui.geometry.Offset(pad, size.height - pad), strokeWidth = size.width * .13f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        }
        "PlayStation" -> Box(Modifier.size(markSize), contentAlignment = Alignment.Center) {
            Text("PS", color = accent, fontSize = if (selected) 64.sp else 34.sp, fontWeight = FontWeight.Black, letterSpacing = (-5).sp)
        }
        "Nintendo" -> Box(
            Modifier.size(width = markSize * 1.18f, height = markSize * .78f)
                .background(Color(0xFFE60012), RoundedCornerShape(28)),
            contentAlignment = Alignment.Center
        ) {
            Text("N", color = Color.White, fontSize = if (selected) 58.sp else 30.sp, fontWeight = FontWeight.Black)
        }
        "Custom" -> Text("★", color = accent, fontSize = if (selected) 76.sp else 40.sp)
        else -> Text("▣", color = accent, fontSize = if (selected) 76.sp else 40.sp)
    }
}

@Composable
private fun StylePicker(language: String, category: String, onBack: () -> Unit, onSelect: (String) -> Unit) {
    val styles = designCategories.firstOrNull { it.title == category }?.styles.orEmpty()
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
        Text("NOVA / $category", color = MaterialTheme.colorScheme.primary)
        Text(tr(language, "Выберите оформление", "Choose a style", "Оберіть оформлення"), style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 12.dp))
        styles.forEach { style ->
            Card(
                Modifier.fillMaxWidth().padding(vertical = 5.dp).clickable { onSelect(style) },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp)
            ) { Text(style, Modifier.padding(18.dp), style = MaterialTheme.typography.titleMedium) }
        }
        Button(onClick = onBack, modifier = Modifier.padding(top = 12.dp)) { Text(tr(language, "Назад", "Back", "Назад")) }
    }
}

@Composable
private fun HomeScreen(
    language: String,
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
                if (visuals.showClock) Text(tr(language, "9:41  ·  Добрый день", "9:41  ·  Good day", "9:41  ·  Добрий день"), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                else Text(tr(language, "Добрый день", "Good day", "Добрий день"), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(style, color = Color.LightGray, style = MaterialTheme.typography.bodySmall)
            }
            Button(onClick = onChangeStyle) { Text(tr(language, "Темы", "Themes", "Теми")) }
        }
        OutlinedTextField(
            value = query, onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 12.dp),
            singleLine = true, label = { Text(tr(language, "Поиск приложений", "Search apps", "Пошук програм")) }, shape = RoundedCornerShape(16.dp)
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(tr(language, "Приложения", "Applications", "Програми"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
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


private fun tr(language: String, ru: String, en: String, uk: String): String =
    when (language) { "en" -> en; "uk" -> uk; else -> ru }
