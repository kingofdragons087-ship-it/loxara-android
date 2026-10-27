package net.loxara.android

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.ui.viewinterop.AndroidView
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import coil.compose.AsyncImage
import coil.request.ImageRequest
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

private val Gold = Color(0xFFD6AE55)
private val GoldLight = Color(0xFFF0D58A)
private val NightBackground = Color(0xFF10121C)
private val NightCard = Color(0xFF1C2030)
private val NightSecondary = Color(0xFF29243D)
private val NightText = Color(0xFFF5F2FA)
private val NightMuted = Color(0xFFB9B5C8)
private val DayBackground = Color(0xFFF6F3EB)
private val DayCard = Color(0xFFFFFFFF)
private val DaySecondary = Color(0xFFEAE4F4)
private val DayText = Color(0xFF242035)
private val DayMuted = Color(0xFF706A7C)
private val Purple = Color(0xFF8B6BD6)

private const val SEARCH_ENDPOINT = "https://www.loxara.net/game-search?q="
private const val LIBRARY_ENDPOINT = "https://www.loxara.net/game-library"
private const val VVIP_PRICING_ENDPOINT = "https://www.loxara.net/private-translation-requests/pricing"

private data class LoxaraGame(
    val title: String,
    val image: String,
    val type: String,
    val url: String,
    val description: String = "",
    val platform: String = "PC",
    val price: Double? = null,
    val currency: String = "USD"
)

private data class SearchResponse(
    val games: List<LoxaraGame>,
    val error: String? = null
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val preferences = getSharedPreferences(
            "loxara_preferences",
            Context.MODE_PRIVATE
        )

        setContent {
            var isDarkTheme by remember {
                mutableStateOf(preferences.getBoolean("dark_theme", true))
            }

            val colors = if (isDarkTheme) {
                darkColorScheme(
                    primary = Gold,
                    onPrimary = Color(0xFF211A0B),
                    secondary = Purple,
                    onSecondary = Color.White,
                    tertiary = GoldLight,
                    background = NightBackground,
                    onBackground = NightText,
                    surface = NightCard,
                    onSurface = NightText,
                    surfaceVariant = NightSecondary,
                    onSurfaceVariant = NightMuted,
                    outline = Color(0xFF514A63)
                )
            } else {
                lightColorScheme(
                    primary = Color(0xFF7956B8),
                    onPrimary = Color.White,
                    secondary = Gold,
                    onSecondary = Color(0xFF30230A),
                    tertiary = Purple,
                    background = DayBackground,
                    onBackground = DayText,
                    surface = DayCard,
                    onSurface = DayText,
                    surfaceVariant = DaySecondary,
                    onSurfaceVariant = DayMuted,
                    outline = Color(0xFFD5CDE0)
                )
            }

            MaterialTheme(colorScheme = colors) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    LoxaraHome(
                        isDarkTheme = isDarkTheme,
                        onThemeToggle = {
                            isDarkTheme = it
                            preferences.edit()
                                .putBoolean("dark_theme", it)
                                .apply()
                        }
                    )
                }
            }
        }
    }
}

private suspend fun searchLoxaraGames(query: String): SearchResponse =
    withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null

        try {
            val encoded = URLEncoder.encode(query, "UTF-8")
            connection = (URL(SEARCH_ENDPOINT + encoded).openConnection()
                as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 12000
                readTimeout = 15000
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "LOXARA-PRO-Android/0.1.0")
            }

            if (connection.responseCode !in 200..299) {
                return@withContext SearchResponse(
                    emptyList(),
                    "تعذّر الاتصال بالموقع. حاول مرة أخرى."
                )
            }

            val body = connection.inputStream.bufferedReader().use {
                it.readText()
            }
            val json = JSONObject(body)
            val array = json.optJSONArray("results")
                ?: return@withContext SearchResponse(
                    emptyList(),
                    "استجابة الموقع غير متوقعة."
                )

            val games = buildList {
                for (i in 0 until array.length()) {
                    val item = array.optJSONObject(i) ?: continue
                    val title = item.optString("title").trim()
                    val image = item.optString("image").trim()
                    val type = item.optString("type", "تعريب").trim()
                    val pageUrl = item.optString("url").trim()

                    if (title.isBlank() || !isSafeLoxaraPage(pageUrl)) {
                        continue
                    }

                    add(
                        LoxaraGame(
                            title = title,
                            image = image,
                            type = type.ifBlank { "تعريب" },
                            url = pageUrl
                        )
                    )
                }
            }

            SearchResponse(games)
        } catch (_: Exception) {
            SearchResponse(
                emptyList(),
                "تعذّر تحميل النتائج. تحقق من اتصال الإنترنت وحاول مجددًا."
            )
        } finally {
            connection?.disconnect()
        }
    }



private suspend fun fetchLoxaraLibrary(): SearchResponse =
    withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(LIBRARY_ENDPOINT).openConnection()
                as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 12000
                readTimeout = 15000
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "LOXARA-PRO-Android/0.2.0")
            }

            if (connection.responseCode !in 200..299) {
                return@withContext SearchResponse(
                    emptyList(),
                    "تعذّر تحميل المكتبة. حاول مرة أخرى."
                )
            }

            val body = connection.inputStream.bufferedReader().use {
                it.readText()
            }
            val array = JSONObject(body).optJSONArray("results")
                ?: return@withContext SearchResponse(
                    emptyList(),
                    "استجابة مكتبة الألعاب غير متوقعة."
                )

            val games = buildList {
                for (i in 0 until array.length()) {
                    val item = array.optJSONObject(i) ?: continue
                    val title = item.optString("title").trim()
                    val pageUrl = item.optString("url").trim()

                    if (title.isBlank() || !isSafeLoxaraPage(pageUrl)) continue

                    add(
                        LoxaraGame(
                            title = title,
                            image = item.optString("image").trim(),
                            type = item.optString("type", "مجاني").trim(),
                            url = pageUrl,
                            description = item.optString("description", "").trim(),
                            platform = item.optString("platform", "PC").trim(),
                            price = item.optDouble("price", Double.NaN)
                                .takeIf { it.isFinite() && it >= 0.0 },
                            currency = item.optString("currency", "USD").trim()
                                .ifBlank { "USD" }
                        )
                    )
                }
            }

            SearchResponse(games)
        } catch (_: Exception) {
            SearchResponse(
                emptyList(),
                "تعذّر الاتصال بمكتبة LOXARA. تحقق من الإنترنت."
            )
        } finally {
            connection?.disconnect()
        }
    }

private fun isVvipGame(type: String): Boolean {
    return type.trim().contains("vvip", ignoreCase = true)
}

private fun isFreeGame(type: String): Boolean {
    val normalized = type.trim().lowercase()
    return normalized.contains("مجاني") || normalized.contains("free")
}

private fun isSafeLoxaraPage(value: String): Boolean {
    return try {
        val uri = Uri.parse(value)
        uri.scheme == "https" &&
            uri.host?.lowercase() in setOf("www.loxara.net", "loxara.net")
    } catch (_: Exception) {
        false
    }
}

@Composable
private fun LoxaraHome(
    isDarkTheme: Boolean,
    onThemeToggle: (Boolean) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var selectedPlatform by remember { mutableStateOf("الكل") }
    var games by remember { mutableStateOf<List<LoxaraGame>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var hasSearched by remember { mutableStateOf(false) }

    var libraryGames by remember { mutableStateOf<List<LoxaraGame>>(emptyList()) }
    var libraryLoading by remember { mutableStateOf(true) }
    var libraryError by remember { mutableStateOf<String?>(null) }
    var selectedCategory by remember { mutableStateOf("الكل") }
    var selectedGame by remember { mutableStateOf<LoxaraGame?>(null) }
    var menuExpanded by remember { mutableStateOf(false) }
    var currentPage by remember { mutableStateOf("home") }

    val context = LocalContext.current
    val preferences = remember(context) {
        context.getSharedPreferences("loxara_preferences", Context.MODE_PRIVATE)
    }

    var favoriteUrls by remember {
        mutableStateOf(
            preferences.getStringSet("favorite_game_urls", emptySet())?.toSet()
                ?: emptySet()
        )
    }

    val toggleFavorite: (LoxaraGame) -> Unit = { game ->
        val updated = favoriteUrls.toMutableSet()
        if (!updated.add(game.url)) updated.remove(game.url)
        favoriteUrls = updated
        preferences.edit().putStringSet("favorite_game_urls", updated).apply()
    }

    var selectedInAppGame by remember { mutableStateOf<LoxaraGame?>(null) }

    fun openGamePage(game: LoxaraGame) {
        if (!isSafeLoxaraPage(game.url)) {
            errorMessage = "رابط صفحة التعريب غير صالح."
            return
        }

        if (isVvipGame(game.type)) {
            try {
                selectedGame = null
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse(VVIP_PRICING_ENDPOINT))
                )
            } catch (_: Exception) {
                errorMessage = "تعذّر فتح صفحة أسعار التعريب الخاص."
            }
        } else if (isFreeGame(game.type)) {
            selectedGame = null
            selectedInAppGame = game
        } else {
            try {
                selectedGame = null
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse(game.url))
                )
            } catch (_: Exception) {
                errorMessage = "تعذّر فتح صفحة التعريب على الموقع."
            }
        }
    }

    val platforms = listOf(
        "الكل", "PC", "PS5", "PS4", "PS3", "PS2",
        "PS1", "PSP", "PS Vita", "Nintendo Switch"
    )

    val textColor = MaterialTheme.colorScheme.onBackground
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant
    val cardColor = MaterialTheme.colorScheme.surface
    val accent = if (isDarkTheme) Gold else Purple

    LaunchedEffect(search) {
        val query = search.trim()
        games = emptyList()
        errorMessage = null
        hasSearched = false

        if (query.length < 2) {
            loading = false
            return@LaunchedEffect
        }

        delay(450)
        loading = true

        val result = searchLoxaraGames(query)

        games = result.games
        errorMessage = result.error
        hasSearched = true
        loading = false
    }


    LaunchedEffect(Unit) {
        while (true) {
            val result = fetchLoxaraLibrary()
            if (result.error == null || libraryGames.isEmpty()) {
                libraryGames = result.games
                libraryError = result.error
            }
            libraryLoading = false
            delay(60_000)
        }
    }

    if (currentPage == "home") {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.End
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(
                    onClick = { onThemeToggle(!isDarkTheme) },
                    shape = CircleShape,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = accent)
                ) {
                    Text(if (isDarkTheme) "☀" else "☾", fontSize = 21.sp)
                }
                OutlinedButton(
                    onClick = { menuExpanded = !menuExpanded },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = accent)
                ) {
                    Text("☰ القائمة", fontWeight = FontWeight.Bold)
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "LOXARA",
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 2.sp,
                    color = accent
                )
                Text(
                    text = "PRO  •  GAMING LIBRARY",
                    fontSize = 10.sp,
                    letterSpacing = 2.sp,
                    color = mutedColor
                )
            }
        }

        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false }
        ) {
            DropdownMenuItem(
                text = { Text("تسجيل الدخول عبر Google") },
                onClick = {
                    menuExpanded = false
                    try {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse("https://www.loxara.net/login"))
                        )
                    } catch (_: Exception) {
                        errorMessage = "تعذّر فتح صفحة تسجيل الدخول."
                    }
                }
            )
            DropdownMenuItem(
                text = { Text("طريقة استخدام التطبيق") },
                onClick = { menuExpanded = false; currentPage = "tutorial" }
            )
            DropdownMenuItem(
                text = { Text("المفضلة ♥") },
                onClick = { menuExpanded = false; currentPage = "favorites" }
            )
        }

        Spacer(Modifier.height(24.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = cardColor)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            if (isDarkTheme) {
                                listOf(
                                    Color(0xFF29213E),
                                    Color(0xFF171925),
                                    Color(0xFF302719)
                                )
                            } else {
                                listOf(
                                    Color(0xFFE9DDF7),
                                    Color(0xFFFFF9EB),
                                    Color(0xFFF0E4C8)
                                )
                            }
                        )
                    )
                    .padding(22.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        "عالمك. اختيارك. تجربتك.",
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor,
                        textAlign = TextAlign.End
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "اكتشف الألعاب والتعريبات واجعل كل منصة أقرب إليك.",
                        fontSize = 14.sp,
                        color = mutedColor,
                        textAlign = TextAlign.End,
                        lineHeight = 23.sp
                    )
                    Spacer(Modifier.height(18.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(Gold)
                        )
                        Text(
                            "متصل بمكتبة LOXARA",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Gold
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(26.dp))

        Text(
            "ابحث في مكتبة LOXARA",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = textColor
        )

        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("اكتب اسم اللعبة بالإنجليزية أو العربية") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = accent,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                cursorColor = accent
            )
        )

        Spacer(Modifier.height(8.dp))
        Text(
            "اكتب حرفين على الأقل لبدء البحث في الموقع.",
            fontSize = 12.sp,
            color = mutedColor
        )

        Spacer(Modifier.height(24.dp))

        Text(
            "تصفّح حسب المنصة",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = textColor
        )
        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            platforms.forEach { platform ->
                if (platform == selectedPlatform) {
                    Button(
                        onClick = { selectedPlatform = platform },
                        shape = RoundedCornerShape(13.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = if (isDarkTheme) {
                                Color(0xFF211A0B)
                            } else {
                                Color.White
                            }
                        )
                    ) {
                        Text(platform, fontWeight = FontWeight.Bold)
                    }
                } else {
                    OutlinedButton(
                        onClick = { selectedPlatform = platform },
                        shape = RoundedCornerShape(13.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = textColor
                        )
                    ) {
                        Text(platform)
                    }
                }
            }
        }

        if (selectedPlatform != "الكل") {
            Spacer(Modifier.height(8.dp))
            Text(
                "تصفية المنصات غير متاحة بعد؛ مصدر البحث الحالي لا يرسل بيانات المنصة.",
                fontSize = 12.sp,
                color = mutedColor,
                textAlign = TextAlign.End
            )
        }

        Spacer(Modifier.height(26.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                if (hasSearched) "${games.size} نتيجة" else "بحث مباشر",
                fontSize = 12.sp,
                color = accent,
                fontWeight = FontWeight.Bold
            )
            Text(
                "مكتبة الألعاب",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = textColor
            )
        }

        Spacer(Modifier.height(12.dp))

        when {
            loading -> {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = cardColor)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(color = accent)
                        Spacer(Modifier.height(12.dp))
                        Text("جارٍ البحث في موقع LOXARA...", color = mutedColor)
                    }
                }
            }

            errorMessage != null -> {
                MessageCard(
                    text = errorMessage!!,
                    cardColor = cardColor,
                    textColor = textColor,
                    mutedColor = mutedColor
                )
            }

            games.isNotEmpty() -> {
                games.forEach { game ->
                    GameCard(
                        game = game,
                        cardColor = cardColor,
                        textColor = textColor,
                        mutedColor = mutedColor,
                        accent = accent,
                        isFavorite = game.url in favoriteUrls,
                        onToggleFavorite = { toggleFavorite(game) },
                        onOpen = { openGamePage(game) }
                    )
                    Spacer(Modifier.height(12.dp))
                }

                Text(
                    "يعرض الموقع نتائج البحث المتاحة فقط، وقد تحتاج إلى كتابة جزء مختلف من اسم اللعبة للعثور عليها.",
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                    fontSize = 12.sp,
                    color = mutedColor,
                    lineHeight = 20.sp
                )
            }

            hasSearched -> {
                MessageCard(
                    text = "لم نجد نتائج لهذا البحث. جرّب اسمًا آخر.",
                    cardColor = cardColor,
                    textColor = textColor,
                    mutedColor = mutedColor
                )
            }

            else -> {
                MessageCard(
                    text = "اكتب اسم لعبة للبحث في التعريبات المنشورة على موقع LOXARA. ستظهر النتائج هنا مع صورها وروابط صفحاتها.",
                    cardColor = cardColor,
                    textColor = textColor,
                    mutedColor = mutedColor
                )
            }
        }


        Spacer(Modifier.height(30.dp))

        Text(
            "مكتبة الألعاب",
            modifier = Modifier.fillMaxWidth(),
            fontSize = 23.sp,
            fontWeight = FontWeight.Black,
            color = accent,
            textAlign = TextAlign.End
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "الألعاب المنشورة على موقع LOXARA",
            modifier = Modifier.fillMaxWidth(),
            fontSize = 13.sp,
            color = mutedColor,
            textAlign = TextAlign.End
        )
        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("الكل", "مجاني", "حصري", "VVIP").forEach { category ->
                if (selectedCategory == category) {
                    Button(
                        onClick = { selectedCategory = category },
                        shape = RoundedCornerShape(13.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = accent)
                    ) {
                        Text(category)
                    }
                } else {
                    OutlinedButton(
                        onClick = { selectedCategory = category },
                        shape = RoundedCornerShape(13.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = textColor)
                    ) {
                        Text(category)
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        when {
            libraryLoading && libraryGames.isEmpty() -> {
                CircularProgressIndicator(color = accent)
            }
            libraryGames.isEmpty() -> {
                MessageCard(
                    text = libraryError ?: "لا توجد ألعاب متاحة حاليًا.",
                    cardColor = cardColor,
                    textColor = textColor,
                    mutedColor = mutedColor
                )
            }
            else -> {
                val filteredLibrary = libraryGames.filter { game ->
                    selectedCategory == "الكل" ||
                        game.type.contains(selectedCategory, ignoreCase = true)
                }

                Text(
                    "${filteredLibrary.size} لعبة",
                    modifier = Modifier.fillMaxWidth(),
                    color = mutedColor,
                    fontSize = 12.sp,
                    textAlign = TextAlign.End
                )
                Spacer(Modifier.height(10.dp))

                if (filteredLibrary.isEmpty()) {
                    MessageCard(
                        text = "لا توجد ألعاب ضمن هذا التصنيف حاليًا.",
                        cardColor = cardColor,
                        textColor = textColor,
                        mutedColor = mutedColor
                    )
                } else {
                    filteredLibrary.forEach { game ->
                        GameCard(
                            game = game,
                            cardColor = cardColor,
                            textColor = textColor,
                            mutedColor = mutedColor,
                            accent = accent,
                            isFavorite = game.url in favoriteUrls,
                            onToggleFavorite = { toggleFavorite(game) },
                            onOpen = { selectedGame = game }
                        )
                        Spacer(Modifier.height(12.dp))
                    }
                }
            }
        }

        selectedGame?.let { game ->
            GameDetailsDialog(
                game = game,
                onDismiss = { selectedGame = null },
                onOpenWebsite = { openGamePage(game) }
            )
        }

        selectedInAppGame?.let { game ->
            InAppTranslationPage(
                game = game,
                onDismiss = { selectedInAppGame = null }
            )
        }

        Spacer(Modifier.height(28.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
        )
        Spacer(Modifier.height(16.dp))

        Text(
            "الإصدار 0.1.0",
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
            fontSize = 12.sp,
            color = mutedColor
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "LOXARA  •  ألعابك وتعريباتك في مكان واحد",
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
            fontSize = 12.sp,
            color = accent
        )
        Spacer(Modifier.height(12.dp))
    }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.End
        ) {
            OutlinedButton(
                onClick = { currentPage = "home" },
                modifier = Modifier.fillMaxWidth()
            ) { Text("→ العودة إلى المكتبة") }
            Spacer(Modifier.height(18.dp))
            Text(
                if (currentPage == "favorites") "ألعابي المفضلة ♥" else "طريقة استخدام LOXARA PRO",
                modifier = Modifier.fillMaxWidth(),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = accent,
                textAlign = TextAlign.End
            )
            Spacer(Modifier.height(18.dp))
            if (currentPage == "favorites") {
                val favoriteGames = (libraryGames + games)
                    .distinctBy { it.url }
                    .filter { it.url in favoriteUrls }
                if (favoriteGames.isEmpty()) {
                    MessageCard(
                        text = "لم تضف ألعابًا إلى المفضلة بعد. اضغط رمز القلب في بطاقة اللعبة لإضافتها.",
                        cardColor = cardColor,
                        textColor = textColor,
                        mutedColor = mutedColor
                    )
                } else {
                    favoriteGames.forEach { game ->
                        GameCard(
                            game = game,
                            cardColor = cardColor,
                            textColor = textColor,
                            mutedColor = mutedColor,
                            accent = accent,
                            isFavorite = true,
                            onToggleFavorite = { toggleFavorite(game) },
                            onOpen = { openGamePage(game) }
                        )
                        Spacer(Modifier.height(12.dp))
                    }
                }
            } else {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = cardColor)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier.fillMaxWidth().height(210.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("▶", fontSize = 52.sp, color = accent)
                        }
                        Spacer(Modifier.height(16.dp))
                        Text(
                            "سيُضاف فيديو شرح التطبيق هنا عند توفير رابط الفيديو.",
                            modifier = Modifier.fillMaxWidth(),
                            color = mutedColor,
                            fontSize = 15.sp,
                            textAlign = TextAlign.Center,
                            lineHeight = 24.sp
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "يمكنك البحث عن الألعاب، وتصفح المكتبة، وفتح صفحات الألعاب من المتصفح، وحفظ الألعاب التي تفضلها باستخدام رمز القلب.",
                            modifier = Modifier.fillMaxWidth(),
                            color = textColor,
                            fontSize = 14.sp,
                            textAlign = TextAlign.End,
                            lineHeight = 24.sp
                        )
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            OutlinedButton(
                onClick = { currentPage = "home" },
                modifier = Modifier.fillMaxWidth()
            ) { Text("العودة إلى المكتبة") }
        }
    }
}

@Composable
private fun MessageCard(
    text: String,
    cardColor: Color,
    textColor: Color,
    mutedColor: Color
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = cardColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(62.dp)
                    .clip(RoundedCornerShape(19.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Text("✦", fontSize = 34.sp, color = Gold)
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text,
                fontSize = 15.sp,
                lineHeight = 24.sp,
                textAlign = TextAlign.Center,
                color = if (text.startsWith("تعذّر")) textColor else mutedColor
            )
        }
    }
}

@Composable
private fun InAppTranslationPage(
    game: LoxaraGame,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val textColor = MaterialTheme.colorScheme.onSurface
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(Modifier.fillMaxSize().padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(onClick = onDismiss) { Text("رجوع") }
                    Text(
                        game.title,
                        modifier = Modifier.weight(1f).padding(start = 8.dp),
                        color = textColor,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.End
                    )
                }
                Spacer(Modifier.height(8.dp))
                AndroidView(
                    modifier = Modifier.weight(1f),
                    factory = { viewContext ->
                        WebView(viewContext).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.loadsImagesAutomatically = true
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView,
                                    request: android.webkit.WebResourceRequest
                                ): Boolean {
                                    val uri = request.url
                                    val host = uri.host?.lowercase().orEmpty()
                                    val isLoxara = uri.scheme == "https" &&
                                        (host == "loxara.net" || host.endsWith(".loxara.net"))
                                    if (isLoxara) return false
                                    if (uri.scheme == "https") {
                                        try {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                                        } catch (_: Exception) { }
                                    }
                                    return true
                                }
                            }
                            setDownloadListener { url, _, _, _, _ ->
                                val uri = Uri.parse(url)
                                if (uri.scheme == "https") {
                                    try {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                                    } catch (_: Exception) { }
                                }
                            }
                            loadUrl(game.url)
                        }
                    },
                    update = { view ->
                        if (view.url != game.url) view.loadUrl(game.url)
                    }
                )
            }
        }
    }
}

@Composable
private fun GameDetailsDialog(
    game: LoxaraGame,
    onDismiss: () -> Unit,
    onOpenWebsite: () -> Unit
) {
    val textColor = MaterialTheme.colorScheme.onSurface
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant
    val cardColor = MaterialTheme.colorScheme.surface
    val accent = MaterialTheme.colorScheme.primary

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = cardColor)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                horizontalAlignment = Alignment.End
            ) {
                GameImage(
                    imageUrl = game.image,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(RoundedCornerShape(16.dp))
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    game.title,
                    modifier = Modifier.fillMaxWidth(),
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    color = textColor,
                    textAlign = TextAlign.End
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "التصنيف: ${game.type} • المنصة: ${game.platform}",
                    modifier = Modifier.fillMaxWidth(),
                    color = accent,
                    fontSize = 13.sp,
                    textAlign = TextAlign.End
                )
                if (game.type.contains("VVIP", ignoreCase = true) &&
                    game.price != null
                ) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "السعر: ${"%.2f".format(java.util.Locale.US, game.price)} ${game.currency}",
                        modifier = Modifier.fillMaxWidth(),
                        color = accent,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.End
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    game.description.ifBlank { "لا يتوفر وصف إضافي لهذه اللعبة." },
                    modifier = Modifier.fillMaxWidth(),
                    color = mutedColor,
                    fontSize = 14.sp,
                    lineHeight = 22.sp,
                    textAlign = TextAlign.End
                )
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = onOpenWebsite,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = accent)
                ) {
                    Text("عرض صفحة التعريب")
                }
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("إغلاق")
                }
            }
        }
    }
}

@Composable
private fun GameCard(
    game: LoxaraGame,
    cardColor: Color,
    textColor: Color,
    mutedColor: Color,
    accent: Color,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onOpen: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = cardColor)
    ) {
        Column(Modifier.fillMaxWidth().padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        game.title,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor,
                        textAlign = TextAlign.End
                    )
                    Spacer(Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(accent.copy(alpha = 0.14f))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            game.type,
                            color = accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                OutlinedButton(
                    onClick = onToggleFavorite,
                    shape = CircleShape,
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = if (isFavorite) Color(0xFFE34D72) else mutedColor
                    )
                ) {
                    Text(if (isFavorite) "♥" else "♡", fontSize = 22.sp)
                }

                GameImage(
                    imageUrl = game.image,
                    modifier = Modifier
                        .size(width = 104.dp, height = 86.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            }

            if (game.type.contains("VVIP", ignoreCase = true) &&
            game.price != null
        ) {
            Text(
                "السعر: ${"%.2f".format(java.util.Locale.US, game.price)} ${game.currency}",
                modifier = Modifier.fillMaxWidth(),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = accent,
                textAlign = TextAlign.End
            )
            Spacer(Modifier.height(8.dp))
        }
        Spacer(Modifier.height(12.dp))
            Button(
                onClick = onOpen,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent,
                    contentColor = if (accent == Gold) {
                        Color(0xFF211A0B)
                    } else {
                        Color.White
                    }
                )
            ) {
                Text("عرض صفحة التعريب", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun GameImage(
    imageUrl: String,
    modifier: Modifier = Modifier
) {
    val placeholder = MaterialTheme.colorScheme.surfaceVariant
    val context = LocalContext.current

    val imageRequest = remember(imageUrl) {
        val uri = Uri.parse(imageUrl)
        val safeImage = uri.scheme == "https" &&
            uri.host?.lowercase() in setOf(
                "www.loxara.net",
                "loxara.net",
                "cdn.postfile.download"
            )

        if (safeImage) {
            ImageRequest.Builder(context)
                .data(imageUrl)
                .crossfade(true)
                .memoryCachePolicy(coil.request.CachePolicy.ENABLED)
                .diskCachePolicy(coil.request.CachePolicy.ENABLED)
                .networkCachePolicy(coil.request.CachePolicy.ENABLED)
                .build()
        } else {
            null
        }
    }

    AsyncImage(
        model = imageRequest,
        contentDescription = "صورة اللعبة",
        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
        placeholder = ColorPainter(placeholder),
        error = ColorPainter(placeholder),
        modifier = modifier
            .background(placeholder)
            .clip(RoundedCornerShape(12.dp))
    )
}
