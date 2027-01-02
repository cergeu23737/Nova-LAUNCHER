package com.nova.launcher

import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.widget.ImageView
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
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.viewinterop.AndroidView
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

private data class AppEntry(val title: String, val packageName: String, val icon: Drawable)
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
                AppEntry(label, info.activityInfo.packageName, info.loadIcon(packageManager))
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
        "Apple" -> Image(
            painter = painterResource(R.drawable.ic_brand_apple),
            contentDescription = "Apple",
            modifier = Modifier.size(markSize),
            contentScale = ContentScale.Fit
        )
        "Microsoft" -> Image(
            painter = painterResource(R.drawable.ic_brand_microsoft),
            contentDescription = "Microsoft",
            modifier = Modifier.size(markSize),
            contentScale = ContentScale.Fit
        )
        "Xbox" -> Image(
            painter = painterResource(R.drawable.ic_brand_xbox),
            contentDescription = "Xbox",
            modifier = Modifier.size(markSize),
            contentScale = ContentScale.Fit
        )
        "PlayStation" -> Image(
            painter = painterResource(R.drawable.ic_brand_playstation),
            contentDescription = "PlayStation",
            modifier = Modifier.size(width = markSize * 1.15f, height = markSize),
            contentScale = ContentScale.Fit
        )
        "Nintendo" -> Box(
            Modifier.size(width = markSize * 1.5f, height = markSize * .72f)
                .border(2.dp, Color(0xFFE60012), RoundedCornerShape(50))
                .background(Color(0xFFE60012), RoundedCornerShape(50)),
            contentAlignment = Alignment.Center
        ) {
            Text("NINTENDO", color = Color.White, fontSize = if (selected) 17.sp else 9.sp, fontWeight = FontWeight.Black, letterSpacing = if (selected) 1.sp else 0.sp, textAlign = TextAlign.Center)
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
    if (style.equals("PlayStation 5", true)) {
        Ps5HomeScreen(
            language = language, apps = apps, query = query,
            onQueryChange = onQueryChange, onChangeStyle = onChangeStyle,
            onOpenApp = onOpenApp
        )
        return
    }
    val accent = MaterialTheme.colorScheme.primary
    val isGlass = style.equals("Liquid Glass", true)
    val isAero = style.equals("Frutiger Aero", true) || style.equals("Windows 7", true)
    val isWii = style.equals("Wii Era", true)
    val backdrop = when {
        isGlass -> Brush.linearGradient(listOf(Color(0xFF0E111A), Color(0xFF283246), Color(0xFF11141D)))
        isAero -> Brush.linearGradient(listOf(Color(0xFF063B58), Color(0xFF0786A0), Color(0xFF102B53)))
        isWii -> Brush.verticalGradient(listOf(Color(0xFFE9F7FF), Color(0xFFB9DDED), Color(0xFFF7FCFF)))
        style.contains("Xbox", true) -> Brush.linearGradient(listOf(Color(0xFF07190D), Color(0xFF1C4728), Color(0xFF07120A)))
        style.contains("PlayStation", true) -> Brush.linearGradient(listOf(Color(0xFF10172A), Color(0xFF30446F), Color(0xFF111522)))
        style.contains("Nintendo", true) -> Brush.linearGradient(listOf(Color(0xFF24131B), Color(0xFF571D30), Color(0xFF15121A)))
        else -> Brush.verticalGradient(listOf(MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.background))
    }
    Box(Modifier.fillMaxSize().background(backdrop)) {
        if (isGlass || isAero) Canvas(Modifier.fillMaxSize()) {
            drawCircle(Color.White.copy(alpha = .07f), size.width * .40f,
                center = androidx.compose.ui.geometry.Offset(size.width * .95f, size.height * .10f))
            drawCircle(accent.copy(alpha = .12f), size.width * .25f,
                center = androidx.compose.ui.geometry.Offset(size.width * .06f, size.height * .66f))
        }
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 22.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("NOVA", color = accent, style = MaterialTheme.typography.labelLarge,
                        letterSpacing = 3.sp, fontWeight = FontWeight.Bold)
                    Text(if (visuals.showClock) tr(language, "9:41  ·  Добрый день", "9:41  ·  Good day", "9:41  ·  Добрий день")
                        else tr(language, "Добрый день", "Good day", "Добрий день"),
                        style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text(style, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium)
                }
                OutlinedButton(onClick = onChangeStyle, shape = RoundedCornerShape(24.dp)) {
                    Text(tr(language, "Темы", "Themes", "Теми"), fontWeight = FontWeight.SemiBold)
                }
            }
            OutlinedTextField(
                value = query, onValueChange = onQueryChange,
                modifier = Modifier.fillMaxWidth().padding(top = 22.dp, bottom = 18.dp),
                singleLine = true,
                label = { Text(tr(language, "Поиск приложений", "Search apps", "Пошук програм")) },
                shape = RoundedCornerShape(if (isGlass) 26.dp else 18.dp)
            )
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 12.dp)) {
                Text(tr(language, "Приложения", "Applications", "Програми"),
                    style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                Text("${apps.size}", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            LazyVerticalGrid(
                columns = GridCells.Fixed(if (visuals.layout == "list") 1 else visuals.columns.coerceIn(2, 4)),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 28.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(apps, key = { it.packageName }) { app ->
                    Card(
                        Modifier.fillMaxWidth().height(if (visuals.layout == "list") 72.dp else 124.dp)
                            .clickable { onOpenApp(app.packageName) },
                        colors = CardDefaults.cardColors(containerColor = when {
                            isGlass || visuals.tileStyle == "glass" -> Color.White.copy(alpha = .11f)
                            isWii -> Color.White.copy(alpha = .86f)
                            else -> MaterialTheme.colorScheme.surface.copy(alpha = .88f)
                        }),
                        border = androidx.compose.foundation.BorderStroke(
                            if (isGlass || visuals.tileStyle == "glass") 1.dp else .6.dp,
                            if (isGlass || visuals.tileStyle == "glass") Color.White.copy(alpha = .23f)
                            else accent.copy(alpha = .18f)
                        ),
                        shape = RoundedCornerShape(if (isGlass) 26.dp else if (isWii) 22.dp else 18.dp)
                    ) {
                        if (visuals.layout == "list") {
                            Row(Modifier.fillMaxSize().padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                AndroidView(factory = { context -> ImageView(context).apply {
                                    scaleType = ImageView.ScaleType.FIT_CENTER
                                    setImageDrawable(app.icon)
                                } }, modifier = Modifier.size(42.dp))
                                Text(app.title, Modifier.padding(start = 14.dp),
                                    style = MaterialTheme.typography.titleMedium, maxLines = 1)
                            }
                        } else {
                            Column(Modifier.fillMaxSize().padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center) {
                                AndroidView(factory = { context -> ImageView(context).apply {
                                    scaleType = ImageView.ScaleType.FIT_CENTER
                                    setImageDrawable(app.icon)
                                } }, modifier = Modifier.size(48.dp))
                                Text(app.title, style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium, textAlign = TextAlign.Center,
                                    maxLines = 2, modifier = Modifier.padding(top = 8.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}



@Composable
private fun Ps5HomeScreen(
    language: String,
    apps: List<AppEntry>,
    query: String,
    onQueryChange: (String) -> Unit,
    onChangeStyle: () -> Unit,
    onOpenApp: (String) -> Unit
) {
    var section by remember { mutableStateOf("Игры") }
    val sections = listOf(
        tr(language, "Игры", "Games", "Ігри"),
        tr(language, "Медиа", "Media", "Медіа"),
        tr(language, "Библиотека", "Library", "Бібліотека")
    )
    val featured = apps.take(8)
    val filtered = apps.filter { it.title.contains(query, ignoreCase = true) }
    val blue = Color(0xFF6CB8FF)
    val white = Color(0xFFF4F6FC)
    Box(Modifier.fillMaxSize().background(
        Brush.verticalGradient(listOf(Color(0xFF101827), Color(0xFF17263E), Color(0xFF090F1B)))
    )) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(Color(0xFF4388D8).copy(alpha = .17f), size.width * .58f,
                center = androidx.compose.ui.geometry.Offset(size.width * .82f, size.height * .18f))
            drawCircle(Color(0xFF8ABFFF).copy(alpha = .07f), size.width * .34f,
                center = androidx.compose.ui.geometry.Offset(size.width * .12f, size.height * .76f))
        }
        Column(Modifier.fillMaxSize().padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("NOVA  /  PLAYSTATION", color = blue, fontSize = 11.sp,
                        fontWeight = FontWeight.Bold, letterSpacing = 2.sp, maxLines = 1)
                    Text("Добро пожаловать", color = white, fontSize = 25.sp,
                        fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
                OutlinedButton(onClick = onChangeStyle, shape = RoundedCornerShape(50)) {
                    Text(tr(language, "Темы", "Themes", "Теми"))
                }
            }
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                sections.forEach { item ->
                    val active = section == item
                    Column(Modifier.clickable { section = item }, horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(item, color = if (active) white else Color(0xFF9BA8BB),
                            fontSize = 14.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1)
                        Spacer(Modifier.height(7.dp))
                        Box(Modifier.width(if (active) 30.dp else 0.dp).height(2.dp)
                            .background(blue, RoundedCornerShape(2.dp)))
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
            if (section != sections[2]) {
                Text(
                    if (section == sections[0]) tr(language, "Недавно запущенные", "Recently played", "Нещодавно запущені")
                    else tr(language, "Ваши приложения", "Your media apps", "Ваші медіапрограми"),
                    color = white, fontSize = 18.sp, fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(12.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(end = 4.dp)) {
                    lazyItems(featured, key = { it.packageName }) { app ->
                        Card(
                            Modifier.size(width = 176.dp, height = 178.dp).clickable { onOpenApp(app.packageName) },
                            shape = RoundedCornerShape(15.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF26364D).copy(alpha = .92f)),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = .10f))
                        ) {
                            Box(Modifier.fillMaxSize()) {
                                Box(Modifier.fillMaxWidth().height(112.dp).background(
                                    Brush.linearGradient(listOf(Color(0xFF344F70), Color(0xFF17263C)))
                                ), contentAlignment = Alignment.Center) {
                                    AndroidView(factory = { context -> ImageView(context).apply {
                                        scaleType = ImageView.ScaleType.FIT_CENTER
                                        setImageDrawable(app.icon)
                                    } }, modifier = Modifier.size(62.dp))
                                }
                                Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(12.dp)) {
                                    Text(app.title, color = white, fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold, maxLines = 1)
                                    Text(tr(language, "Запустить", "Open", "Запустити"),
                                        color = Color(0xFFB5C6DD), fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            } else {
                Text(tr(language, "Коллекция", "Collection", "Колекція"),
                    color = white, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(20.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        if (section == sections[2]) tr(language, "Все приложения", "All applications", "Усі програми")
                        else tr(language, "В вашей библиотеке", "In your library", "У вашій бібліотеці"),
                        color = white, fontSize = 17.sp, fontWeight = FontWeight.SemiBold
                    )
                    Text("${filtered.size} " + tr(language, "элементов", "items", "елементів"),
                        color = Color(0xFF9BA8BB), fontSize = 12.sp)
                }
            }
            OutlinedTextField(
                value = query, onValueChange = onQueryChange,
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 12.dp),
                singleLine = true,
                placeholder = { Text(tr(language, "Поиск в библиотеке", "Search library", "Пошук у бібліотеці")) },
                shape = RoundedCornerShape(14.dp)
            )
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(9.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                items(filtered, key = { it.packageName }) { app ->
                    Card(
                        Modifier.fillMaxWidth().height(104.dp).clickable { onOpenApp(app.packageName) },
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF202E43).copy(alpha = .94f)),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = .08f))
                    ) {
                        Column(Modifier.fillMaxSize().padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center) {
                            AndroidView(factory = { context -> ImageView(context).apply {
                                scaleType = ImageView.ScaleType.FIT_CENTER
                                setImageDrawable(app.icon)
                            } }, modifier = Modifier.size(42.dp))
                            Text(app.title, color = white, fontSize = 11.sp,
                                textAlign = TextAlign.Center, maxLines = 1,
                                modifier = Modifier.padding(top = 7.dp))
                        }
                    }
                }
            }
        }
    }
}

private fun tr(language: String, ru: String, en: String, uk: String): String =
    when (language) { "en" -> en; "uk" -> uk; else -> ru }
