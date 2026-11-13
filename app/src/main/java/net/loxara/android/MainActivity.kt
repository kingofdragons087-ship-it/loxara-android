package net.loxara.android

import android.app.Activity
import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.pm.PackageManager
import android.os.Build
import android.graphics.Canvas
import android.graphics.Movie
import android.os.SystemClock
import android.view.View
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.VideoView
import android.widget.MediaController
import androidx.compose.ui.viewinterop.AndroidView
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import coil.compose.AsyncImage
import coil.request.ImageRequest
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import com.google.firebase.messaging.FirebaseMessaging
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import java.io.IOException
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
    val gameStore: String = "",
    val gameStore2: String = "",
    val price: Double? = null,
    val currency: String = "USD"
)

private data class SearchResponse(
    val games: List<LoxaraGame>,
    val error: String? = null
)

private data class UpcomingAnnouncement(
    val id: Int,
    val title: String,
    val image: String,
    val message: String,
    val releaseDate: String,
    val detailsUrl: String
)

private suspend fun fetchUpcomingAnnouncements(): Pair<List<UpcomingAnnouncement>, String?> {
    return try {
        val response = mobileApiRequest(
            path = "/api/mobile/upcoming-announcements",
            method = "GET"
        )
        if (!response.optBoolean("success")) {
            throw IOException("تعذّر تحميل التعريبات القادمة.")
        }

        val array = response.optJSONArray("announcements")
        val items = mutableListOf<UpcomingAnnouncement>()

        if (array != null) {
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val title = item.optString("title").trim()
                val image = item.optString("image").trim()

                if (title.isBlank() || image.isBlank()) continue

                val imageUri = Uri.parse(image)
                if (imageUri.scheme != "https" ||
                    imageUri.host?.lowercase() !in setOf("loxara.net", "www.loxara.net")
                ) continue

                items.add(
                    UpcomingAnnouncement(
                        id = item.optInt("id"),
                        title = title,
                        image = image,
                        message = item.optString("message"),
                        releaseDate = item.optString("release_date"),
                        detailsUrl = item.optString("details_url")
                    )
                )
            }
        }
        items to null
    } catch (e: Exception) {
        emptyList<UpcomingAnnouncement>() to
            (e.message ?: "تعذّر الاتصال بموقع LOXARA.")
    }
}

class MainActivity : ComponentActivity() {
    private var notificationTranslationUrl by mutableStateOf<String?>(null)
    private var openSupportNotification by mutableStateOf(false)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        notificationTranslationUrl =
            intent.getStringExtra("url")?.takeIf { isSafeLoxaraPage(it) }
        openSupportNotification = intent.action == "OPEN_SUPPORT"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        notificationTranslationUrl =
            intent?.getStringExtra("url")?.takeIf { isSafeLoxaraPage(it) }
        openSupportNotification = intent?.action == "OPEN_SUPPORT"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                "loxara_updates",
                "تحديثات LOXARA",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "إشعارات التعريبات الجديدة"
            }
            val supportChannel = NotificationChannel(
                "loxara_support",
                "ردود دعم LOXARA",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "إشعارات ردود فريق دعم LOXARA"
            }
            getSystemService(NotificationManager::class.java)
                .createNotificationChannels(listOf(channel, supportChannel))
        }

        FirebaseMessaging.getInstance().subscribeToTopic("loxara_updates")
        FirebaseMessaging.getInstance().subscribeToTopic("loxara_test")

        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(
                arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                902
            )
        }

        val preferences = getSharedPreferences(
            "loxara_preferences",
            Context.MODE_PRIVATE
        )

        setContent {
            var isDarkTheme by remember {
                mutableStateOf(preferences.getBoolean("dark_theme", true))
            }
            var showWelcomeSplash by remember { mutableStateOf(true) }

            LaunchedEffect(Unit) {
                delay(2600)
                showWelcomeSplash = false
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
                    if (showWelcomeSplash) {
                        LoxaraSplashScreen()
                    } else {
                        LoxaraHome(
                            isDarkTheme = isDarkTheme,
                            onThemeToggle = {
                                isDarkTheme = it
                                preferences.edit()
                                    .putBoolean("dark_theme", it)
                                    .apply()
                            },
                            notificationTranslationUrl = this@MainActivity.notificationTranslationUrl,
                            onNotificationHandled = {
                                this@MainActivity.notificationTranslationUrl = null
                            },
                            openSupportNotification = this@MainActivity.openSupportNotification,
                            onSupportNotificationHandled = {
                                this@MainActivity.openSupportNotification = false
                            }
                        )
                    }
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
                setRequestProperty("User-Agent", "LOXARA-PRO-Android/2.3.0")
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
                setRequestProperty("User-Agent", "LOXARA-PRO-Android/2.3.0")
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
                            gameStore = item.optString("game_store", "").trim().takeUnless { it.equals("null", true) }.orEmpty(),
                            gameStore2 = item.optString("game_store_2", "").trim().takeUnless { it.equals("null", true) }.orEmpty(),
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

private fun normalizedStore(value: String): String {
    val store = value.trim()
    if (store.isBlank() || store.equals("null", ignoreCase = true)) return ""
    return when {
        store.equals("steam", ignoreCase = true) -> "Steam"
        store.equals("epic", ignoreCase = true) ||
            store.equals("epic games", ignoreCase = true) ||
            store.equals("epic games store", ignoreCase = true) -> "Epic Games Store"
        store.contains("playstation", ignoreCase = true) ||
            store.matches(Regex("(?i)^PS[1-5]$")) -> "PlayStation"
        store.equals("gog", ignoreCase = true) ||
            store.equals("gog.com", ignoreCase = true) -> "GOG"
        store.equals("أخرى", ignoreCase = false) ||
            store.equals("other", ignoreCase = true) -> "أخرى"
        else -> store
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


private data class SubscriptionPlan(
    val id: String,
    val title: String,
    val duration: String,
    val price: String,
    val description: String
)

private val mobileSubscriptionPlans = listOf(
    SubscriptionPlan("exclusive_week", "LOXARA VIP", "7 أيام", "$2.99", "وصول VIP لمدة أسبوع كامل."),
    SubscriptionPlan("exclusive_2weeks", "LOXARA VIP", "14 يومًا", "$4.99", "وصول VIP لمدة أسبوعين."),
    SubscriptionPlan("exclusive", "LOXARA VIP", "30 يومًا", "$7.99", "وصول VIP لمدة شهر كامل."),
    SubscriptionPlan("gold", "LOXARA GOLD", "30 يومًا", "$9.99", "عضوية GOLD لمدة شهر.")
)

private fun isSafePayPalApprovalUrl(value: String): Boolean {
    return try {
        val uri = Uri.parse(value)
        uri.scheme == "https" &&
            uri.host?.lowercase() == "www.paypal.com" &&
            uri.userInfo == null &&
            (uri.port == -1 || uri.port == 443)
    } catch (_: Exception) {
        false
    }
}

private data class MobileAccount(
    val name: String,
    val email: String,
    val avatar: String,
    val type: String,
    val label: String
)

private fun parseMobileAccount(json: JSONObject): MobileAccount {
    return MobileAccount(
        name = json.optString("name", "مستخدم LOXARA"),
        email = json.optString("email", ""),
        avatar = json.optString("avatar", ""),
        type = json.optString("account_type", "free").lowercase(),
        label = json.optString("account_label", "حساب مجاني")
    )
}

private suspend fun mobileApiRequest(
    path: String,
    method: String,
    payload: JSONObject? = null,
    token: String? = null
): JSONObject = withContext(Dispatchers.IO) {
    var connection: HttpURLConnection? = null
    try {
        connection = (URL("https://www.loxara.net$path").openConnection()
            as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 15000
            readTimeout = 20000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "LOXARA-PRO-Android/2.3.0")
            if (payload != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }
            if (!token.isNullOrBlank()) {
                setRequestProperty("Authorization", "Bearer $token")
            }
        }

        if (payload != null) {
            connection.outputStream.bufferedWriter(Charsets.UTF_8).use {
                it.write(payload.toString())
            }
        }

        val status = connection.responseCode
        val stream = if (status in 200..299) {
            connection.inputStream
        } else {
            connection.errorStream
        }
        val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            .orEmpty()
        val json = try {
            if (body.isBlank()) JSONObject() else JSONObject(body)
        } catch (_: Exception) {
            JSONObject()
        }

        if (status !in 200..299) {
            val message = json.optString(
                "message",
                "تعذّر إكمال الطلب. رمز الاستجابة: $status"
            )
            throw IOException(message)
        }
        json
    } finally {
        connection?.disconnect()
    }
}

@Composable
private fun LoxaraHome(
    isDarkTheme: Boolean,
    onThemeToggle: (Boolean) -> Unit,
    notificationTranslationUrl: String?,
    onNotificationHandled: () -> Unit,
    openSupportNotification: Boolean,
    onSupportNotificationHandled: () -> Unit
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
    var selectedStore by remember { mutableStateOf("الكل") }
    var visibleLibraryCount by remember { mutableStateOf(10) }
    var selectedGame by remember { mutableStateOf<LoxaraGame?>(null) }

    var upcomingAnnouncements by remember {
        mutableStateOf<List<UpcomingAnnouncement>>(emptyList())
    }
    var upcomingLoading by remember { mutableStateOf(false) }
    var upcomingError by remember { mutableStateOf<String?>(null) }
    var selectedUpcoming by remember {
        mutableStateOf<UpcomingAnnouncement?>(null)
    }
    var menuExpanded by remember { mutableStateOf(false) }
    var youtubeChannelsExpanded by remember { mutableStateOf(false) }
    val swipeDensity = LocalDensity.current
    val swipeEdgeWidth = with(swipeDensity) { 36.dp.toPx() }
    val swipeThreshold = with(swipeDensity) { 85.dp.toPx() }

    var currentPage by remember { mutableStateOf(if (openSupportNotification) "support" else "home") }

    LaunchedEffect(openSupportNotification) {
        if (openSupportNotification) {
            currentPage = "support"
            onSupportNotificationHandled()
        }
    }

    val context = LocalContext.current
    val preferences = remember(context) {
        context.getSharedPreferences("loxara_preferences", Context.MODE_PRIVATE)
    }


    val coroutineScope = rememberCoroutineScope()
    var mobileToken by remember {
        mutableStateOf(preferences.getString("mobile_api_token", null))
    }
    var mobileAccount by remember {
        mutableStateOf(
            preferences.getString("mobile_account_json", null)?.let { saved ->
                runCatching { parseMobileAccount(JSONObject(saved)) }.getOrNull()
            }
        )
    }
    var authLoading by remember { mutableStateOf(false) }
    var subscriptionLoading by remember { mutableStateOf(false) }
    var selectedSubscriptionPlan by remember { mutableStateOf<SubscriptionPlan?>(null) }
    var subscriptionCheckoutLoading by remember { mutableStateOf(false) }
    var subscriptionMessage by remember { mutableStateOf<String?>(null) }
    var authMessage by remember { mutableStateOf<String?>(null) }

    fun registerFcmToken(authToken: String) {
        if (authToken.isBlank()) return
        FirebaseMessaging.getInstance().token.addOnSuccessListener { fcmToken ->
            if (fcmToken.isNullOrBlank()) return@addOnSuccessListener
            coroutineScope.launch {
                try {
                    mobileApiRequest(
                        path = "/api/mobile/device-token",
                        method = "POST",
                        payload = JSONObject().put("token", fcmToken).put("platform", "android"),
                        token = authToken
                    )
                    preferences.edit().remove("pending_fcm_token").apply()
                } catch (_: Exception) {
                    preferences.edit().putString("pending_fcm_token", fcmToken).apply()
                }
            }
        }
    }

    val googleSignInLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode != Activity.RESULT_OK) {
            val statusCode = runCatching {
                GoogleSignIn.getSignedInAccountFromIntent(result.data)
                    .getResult(ApiException::class.java)
            }.exceptionOrNull()

            authMessage = when (statusCode) {
                is ApiException -> "فشل تسجيل Google: ${statusCode.statusCode} — ${statusCode.localizedMessage}"
                else -> "أُلغيت عملية تسجيل الدخول (resultCode=${result.resultCode})."
            }
        } else {
            try {
                val googleAccount = GoogleSignIn
                    .getSignedInAccountFromIntent(result.data)
                    .getResult(ApiException::class.java)
                val idToken = googleAccount.idToken

                if (idToken.isNullOrBlank()) {
                    authMessage = "لم نحصل على رمز Google. تحقق من إعدادات OAuth."
                } else {
                    coroutineScope.launch {
                        authLoading = true
                        authMessage = null
                        try {
                            val response = mobileApiRequest(
                                path = "/api/mobile/auth/google",
                                method = "POST",
                                payload = JSONObject().put("id_token", idToken)
                            )
                            val token = response.optString("token")
                            val accountJson = response.optJSONObject("account")

                            if (token.isBlank() || accountJson == null) {
                                throw IOException("استجابة تسجيل الدخول غير مكتملة.")
                            }

                            val account = parseMobileAccount(accountJson)
                            preferences.edit()
                                .putString("mobile_api_token", token)
                                .putString("mobile_account_json", accountJson.toString())
                                .apply()

                            mobileToken = token
                            mobileAccount = account
                            registerFcmToken(token)
                            authMessage = "تم تسجيل الدخول بنجاح."
                        } catch (e: Exception) {
                            authMessage = e.message?.take(180)
                                ?: "تعذّر تسجيل الدخول. حاول مرة أخرى."
                        } finally {
                            authLoading = false
                        }
                    }
                }
            } catch (_: ApiException) {
                authMessage = "تعذّر إكمال تسجيل الدخول عبر Google."
            } catch (_: Exception) {
                authMessage = "تعذّر قراءة بيانات حساب Google."
            }
        }
    }

    fun startGoogleSignIn() {
        try {
            val options = GoogleSignInOptions.Builder(
                GoogleSignInOptions.DEFAULT_SIGN_IN
            )
                .requestEmail()
                .requestIdToken(context.getString(R.string.google_web_client_id))
                .build()
            val client = GoogleSignIn.getClient(context, options)
            googleSignInLauncher.launch(client.signInIntent)
        } catch (_: Exception) {
            authMessage = "تعذّر بدء Google Sign-In. تحقق من إعدادات التطبيق."
        }
    }

    fun startSubscriptionCheckout(plan: SubscriptionPlan) {
        val token = mobileToken
        if (token.isNullOrBlank()) {
            subscriptionMessage = "سجّل الدخول عبر Google أولًا قبل الدفع."
            return
        }

        coroutineScope.launch {
            subscriptionCheckoutLoading = true
            subscriptionMessage = null
            try {
                val response = mobileApiRequest(
                    path = "/api/mobile/subscriptions/create-order",
                    method = "POST",
                    payload = JSONObject().put("plan_id", plan.id),
                    token = token
                )
                val approvalUrl = response.optString("approval_url")
                if (!isSafePayPalApprovalUrl(approvalUrl)) {
                    throw IOException(
                        "لم يُرجع الخادم رابط PayPal صالحًا. يجب تفعيل واجهة الدفع المباشر على الخادم."
                    )
                }
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse(approvalUrl))
                )
                selectedSubscriptionPlan = null
                menuExpanded = false
            } catch (e: Exception) {
                subscriptionMessage = e.message?.take(220)
                    ?: "تعذّر إنشاء طلب الدفع. حاول مرة أخرى."
            } finally {
                subscriptionCheckoutLoading = false
            }
        }
    }

    fun signOutMobileAccount() {
        val token = mobileToken
        coroutineScope.launch {
            try {
                if (!token.isNullOrBlank()) {
                    mobileApiRequest(
                        path = "/api/mobile/logout",
                        method = "POST",
                        token = token
                    )
                }
            } catch (_: Exception) {
                // نمسح الجلسة المحلية حتى لو تعذّر الاتصال بالخادم.
            } finally {
                preferences.edit()
                    .remove("mobile_api_token")
                    .remove("mobile_account_json")
                    .apply()
                mobileToken = null
                mobileAccount = null
                if (currentPage == "favorites") currentPage = "home"
                authMessage = "تم تسجيل الخروج من التطبيق."
                menuExpanded = false
            }
        }
    }

    LaunchedEffect(Unit) {
        val savedToken = mobileToken
        if (!savedToken.isNullOrBlank()) {
            try {
                val response = mobileApiRequest(
                    path = "/api/mobile/me",
                    method = "GET",
                    token = savedToken
                )
                val accountJson = response.optJSONObject("account") ?: response
                val account = parseMobileAccount(accountJson)

                preferences.edit()
                    .putString("mobile_account_json", accountJson.toString())
                    .apply()
                mobileAccount = account
                registerFcmToken(savedToken)
            } catch (_: Exception) {
                // نبقي بيانات الحساب المحفوظة عند انقطاع الإنترنت.
            }
        }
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

    LaunchedEffect(notificationTranslationUrl) {
        val url = notificationTranslationUrl
            ?.takeIf { isSafeLoxaraPage(it) }
            ?: return@LaunchedEffect

        selectedGame = null
        selectedInAppGame = LoxaraGame(
            title = "تعريب جديد",
            image = "",
            type = "free",
            url = url
        )
        onNotificationHandled()
    }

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


    val textColor = MaterialTheme.colorScheme.onBackground
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant
    val cardColor = MaterialTheme.colorScheme.surface
    val accent = if (isDarkTheme) Gold else Purple

    LaunchedEffect(currentPage) {
        if (currentPage == "home") {
            upcomingLoading = true
            val result = fetchUpcomingAnnouncements()
            if (result.second == null || upcomingAnnouncements.isEmpty()) {
                upcomingAnnouncements = result.first
                upcomingError = result.second
            } else {
                upcomingError = result.second
            }
            upcomingLoading = false
        }
    }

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
            .pointerInput(menuExpanded) {
                var startX = 0f
                var totalDrag = 0f

                detectHorizontalDragGestures(
                    onDragStart = {
                        startX = it.x
                        totalDrag = 0f
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        totalDrag += dragAmount

                        if (!menuExpanded &&
                            startX <= swipeEdgeWidth &&
                            totalDrag >= swipeThreshold
                        ) {
                            menuExpanded = true
                            totalDrag = 0f
                        }
                    },
                    onDragEnd = { totalDrag = 0f },
                    onDragCancel = { totalDrag = 0f }
                )
            }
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

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (mobileAccount != null) {
                    val homeAvatarUrl = mobileAccount!!.avatar
                    val homeAvatarUri = Uri.parse(homeAvatarUrl)
                    val homeAvatarHost = homeAvatarUri.host?.lowercase().orEmpty()
                    val showHomeAvatar = homeAvatarUrl.isNotBlank() &&
                        homeAvatarUri.scheme == "https" &&
                        (homeAvatarHost.endsWith(".googleusercontent.com") ||
                            homeAvatarHost == "googleusercontent.com" ||
                            homeAvatarHost == "www.loxara.net" ||
                            homeAvatarHost == "loxara.net")

                    if (showHomeAvatar) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(homeAvatarUrl)
                                .crossfade(true)
                                .build(),
                            contentDescription = "صورة حسابك",
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(NightSecondary),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                mobileAccount!!.name.firstOrNull()?.toString() ?: "L",
                                color = GoldLight,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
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
        }

        Spacer(Modifier.height(16.dp))

        val accountType = mobileAccount?.type
        val welcomeTitle = when (accountType) {
            "owner" -> "أهلًا بك يا سيدي!"
            "vip", "exclusive" -> "مبروك يا معلم!"
            else -> if (mobileAccount != null) {
                "أهلًا بك في LOXARA PRO"
            } else {
                "مرحبًا بك في LOXARA PRO"
            }
        }
        val welcomeBody = when (accountType) {
            "owner" ->
                "تطبيق LOXARA PRO تحت أمرك، وأنا معك دائمًا في مساعدتك. مع خالص تحياتي، مساعدك البصري."
            "vip", "exclusive" ->
                "أنت مصرح لك بالوصول إلى VIP. استمتع بمزايا اشتراكك."
            else -> if (mobileAccount != null) {
                "حسابك مجاني. استمتع بمكتبة الألعاب والتعريبات المتاحة لك."
            } else {
                "سجّل الدخول لحفظ جلستك والوصول إلى حالة حسابك واشتراكك."
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = cardColor)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    welcomeTitle,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    textAlign = TextAlign.End
                )
                Spacer(Modifier.height(7.dp))
                Text(
                    welcomeBody,
                    fontSize = 13.sp,
                    color = textColor,
                    textAlign = TextAlign.End,
                    lineHeight = 21.sp
                )

                if (mobileAccount != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        mobileAccount!!.label,
                        fontSize = 12.sp,
                        color = mutedColor,
                        textAlign = TextAlign.End
                    )
                    if (mobileAccount!!.email.isNotBlank()) {
                        Text(
                            mobileAccount!!.email,
                            fontSize = 12.sp,
                            color = mutedColor,
                            textAlign = TextAlign.End
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            subscriptionMessage = null
                            currentPage = "subscriptions"
                        },
                        enabled = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = accent)
                    ) {
                        if (subscriptionLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                            Spacer(Modifier.width(8.dp))
                        }
                        Text("الاشتراكات", fontWeight = FontWeight.Bold)
                    }
                }

                if (mobileAccount == null) {
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = { currentPage = "subscriptions" },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("عرض الاشتراكات")
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = { startGoogleSignIn() },
                        enabled = !authLoading,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = accent)
                    ) {
                        if (authLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(
                            if (authLoading) "جارٍ تسجيل الدخول..." else "تسجيل الدخول عبر Google",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                authMessage?.let { message ->
                    Spacer(Modifier.height(8.dp))
                    Text(
                        message,
                        fontSize = 12.sp,
                        color = mutedColor,
                        textAlign = TextAlign.End
                    )
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        UpcomingAnnouncementsSection(
            announcements = upcomingAnnouncements,
            loading = upcomingLoading,
            error = upcomingError,
            accent = accent,
            cardColor = cardColor,
            textColor = textColor,
            mutedColor = mutedColor,
            onRefresh = {
                coroutineScope.launch {
                    upcomingLoading = true
                    val result = fetchUpcomingAnnouncements()
                    if (result.second == null || upcomingAnnouncements.isEmpty()) {
                        upcomingAnnouncements = result.first
                    }
                    upcomingError = result.second
                    upcomingLoading = false
                }
            },
            onSelect = { selectedUpcoming = it }
        )

        selectedUpcoming?.let { announcement ->
            UpcomingAnnouncementDialog(
                announcement = announcement,
                onDismiss = { selectedUpcoming = null }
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
                        onToggleFavorite = {
                            if (mobileAccount == null) {
                                startGoogleSignIn()
                            } else {
                                toggleFavorite(game)
                            }
                        },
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
                        onClick = {
                            selectedCategory = category
                            visibleLibraryCount = 10
                        },
                        shape = RoundedCornerShape(13.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = accent)
                    ) {
                        Text(category)
                    }
                } else {
                    OutlinedButton(
                        onClick = {
                            selectedCategory = category
                            visibleLibraryCount = 10
                        },
                        shape = RoundedCornerShape(13.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = textColor)
                    ) {
                        Text(category)
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        Text(
            "تصفية حسب المتجر",
            modifier = Modifier.fillMaxWidth(),
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            color = textColor,
            textAlign = TextAlign.End
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("الكل", "Steam", "Epic Games Store", "PlayStation", "GOG", "أخرى", "غير محدد").forEach { store ->
                if (selectedStore == store) {
                    Button(
                        onClick = {
                            selectedStore = store
                            visibleLibraryCount = 10
                        },
                        shape = RoundedCornerShape(13.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = accent)
                    ) { Text(store, fontWeight = FontWeight.Bold) }
                } else {
                    OutlinedButton(
                        onClick = {
                            selectedStore = store
                            visibleLibraryCount = 10
                        },
                        shape = RoundedCornerShape(13.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = textColor)
                    ) { Text(store) }
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        when {
            libraryLoading && libraryGames.isEmpty() -> {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = cardColor)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = "جارٍ تحميل مكتبة الألعاب",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = textColor,
                            textAlign = TextAlign.End
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "يتصل التطبيق بموقع LOXARA لجلب الألعاب والتعريبات.",
                            fontSize = 13.sp,
                            color = mutedColor,
                            textAlign = TextAlign.End,
                            lineHeight = 19.sp
                        )
                        Spacer(Modifier.height(16.dp))
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth(),
                            color = accent,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    }
                }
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
                    val categoryMatches = selectedCategory == "الكل" ||
                        game.type.contains(selectedCategory, ignoreCase = true)
                    val primaryStore = normalizedStore(game.gameStore)
                    val secondaryStore = normalizedStore(game.gameStore2)
                    val platformStore = if (game.platform.contains("playstation", true) || game.platform.startsWith("PS", true)) "PlayStation" else ""
                    val storeValues = listOf(primaryStore, secondaryStore, platformStore).filter { it.isNotBlank() }
                    val storeMatches = when (selectedStore) {
                        "الكل" -> true
                        "غير محدد" -> storeValues.isEmpty()
                        "أخرى" -> storeValues.any { it == "أخرى" }
                        else -> storeValues.any { it.equals(selectedStore, ignoreCase = true) }
                    }
                    categoryMatches && storeMatches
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
                    filteredLibrary.take(visibleLibraryCount).chunked(2).forEach { rowGames ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowGames.forEach { game ->
                                LibrarySquareCard(
                                    game = game,
                                    cardColor = cardColor,
                                    textColor = textColor,
                                    mutedColor = mutedColor,
                                    accent = accent,
                                    isFavorite = game.url in favoriteUrls,
                                    onToggleFavorite = {
                                        if (mobileAccount == null) {
                                            startGoogleSignIn()
                                        } else {
                                            toggleFavorite(game)
                                        }
                                    },
                                    onOpen = { selectedGame = game },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (rowGames.size == 1) Spacer(Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(12.dp))
                    }

                    if (visibleLibraryCount < filteredLibrary.size) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                visibleLibraryCount = minOf(
                                    visibleLibraryCount + 10,
                                    filteredLibrary.size
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("عرض المزيد")
                        }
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
                mobileToken = mobileToken,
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
            "الإصدار 2.4.0 Beta 1",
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
    } else if (currentPage == "support") {
        SupportChatScreen(
            token = mobileToken,
            onBack = { currentPage = "home" }
        )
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
                when (currentPage) {
                    "favorites" -> "ألعابي المفضلة ♥"
                    "subscriptions" -> "اشتراكات LOXARA"
                    else -> "طريقة استخدام LOXARA PRO"
                },
                modifier = Modifier.fillMaxWidth(),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = accent,
                textAlign = TextAlign.End
            )
            Spacer(Modifier.height(18.dp))
            if (currentPage == "subscriptions") {
                Text(
                    "اختر العضوية المناسبة لك. ستبقى عملية اختيار الخطة داخل التطبيق.",
                    modifier = Modifier.fillMaxWidth(),
                    color = mutedColor,
                    fontSize = 13.sp,
                    textAlign = TextAlign.End,
                    lineHeight = 21.sp
                )
                Spacer(Modifier.height(14.dp))
                mobileSubscriptionPlans.forEach { plan ->
                    SubscriptionPlanCard(
                        plan = plan,
                        accent = accent,
                        cardColor = cardColor,
                        textColor = textColor,
                        mutedColor = mutedColor,
                        onClick = {
                            subscriptionMessage = null
                            selectedSubscriptionPlan = plan
                        }
                    )
                    Spacer(Modifier.height(12.dp))
                }
                subscriptionMessage?.let { message ->
                    MessageCard(
                        text = message,
                        cardColor = cardColor,
                        textColor = textColor,
                        mutedColor = mutedColor
                    )
                    Spacer(Modifier.height(10.dp))
                }
            } else if (currentPage == "favorites") {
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
                        Text(
                            "دليل استخدام LOXARA PRO",
                            modifier = Modifier.fillMaxWidth(),
                            color = textColor,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.End
                        )

                        Spacer(Modifier.height(14.dp))

                        LoxaraProVideoPlayer()

                        Spacer(Modifier.height(16.dp))

                        Text(
                            "شاهد الشرح لتتعرف على طريقة استخدام التطبيق واستكشاف مكتبة الألعاب والتعريبات.",
                            modifier = Modifier.fillMaxWidth(),
                            color = mutedColor,
                            fontSize = 14.sp,
                            textAlign = TextAlign.End,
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
            ) { Text(if (currentPage == "subscriptions") "العودة إلى الرئيسية" else "العودة إلى المكتبة") }
        }
    }

    selectedSubscriptionPlan?.let { plan ->
        Dialog(
            onDismissRequest = {
                if (!subscriptionCheckoutLoading) selectedSubscriptionPlan = null
            }
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = cardColor)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        "تأكيد الاشتراك",
                        modifier = Modifier.fillMaxWidth(),
                        color = accent,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Black,
                        textAlign = TextAlign.End
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        "${plan.title} • ${plan.duration}",
                        modifier = Modifier.fillMaxWidth(),
                        color = textColor,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.End
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        plan.description,
                        modifier = Modifier.fillMaxWidth(),
                        color = mutedColor,
                        fontSize = 13.sp,
                        textAlign = TextAlign.End
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        plan.price,
                        modifier = Modifier.fillMaxWidth(),
                        color = accent,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Black,
                        textAlign = TextAlign.End
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = { startSubscriptionCheckout(plan) },
                        enabled = !subscriptionCheckoutLoading,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = accent)
                    ) {
                        if (subscriptionCheckoutLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(
                            if (subscriptionCheckoutLoading) "جارٍ تجهيز الدفع..." else "متابعة الدفع عبر PayPal",
                            fontWeight = FontWeight.Bold
                        )
                    }
                    OutlinedButton(
                        onClick = { selectedSubscriptionPlan = null },
                        enabled = !subscriptionCheckoutLoading,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("إلغاء")
                    }
                }
            }
        }
    }

    if (menuExpanded) {
        Dialog(
            onDismissRequest = { menuExpanded = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(menuExpanded) {
                        var totalDrag = 0f

                        detectHorizontalDragGestures(
                            onDragStart = { totalDrag = 0f },
                            onHorizontalDrag = { _, dragAmount ->
                                totalDrag += dragAmount

                                if (totalDrag <= -swipeThreshold) {
                                    menuExpanded = false
                                    totalDrag = 0f
                                }
                            },
                            onDragEnd = { totalDrag = 0f },
                            onDragCancel = { totalDrag = 0f }
                        )
                    }
                    .background(Color.Black.copy(alpha = 0.58f))
                    .clickable { menuExpanded = false }
            ) {
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxHeight()
                        .width(310.dp)
                        .background(
                            NightBackground,
                            RoundedCornerShape(
                                topStart = 26.dp,
                                bottomStart = 26.dp
                            )
                        )
                        .clickable { }
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { menuExpanded = false },
                            shape = CircleShape
                        ) {
                            Text("✕")
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                "LOXARA PRO",
                                color = Gold,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                "مكتبة الألعاب والتعريبات",
                                color = NightMuted,
                                fontSize = 12.sp
                            )
                        }
                    }

                    Spacer(Modifier.height(22.dp))

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = NightCard
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.End
                            ) {
                                Text(
                                    mobileAccount?.name ?: "مرحبًا بك",
                                    color = NightText,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp
                                )
                                Spacer(Modifier.height(5.dp))
                                Text(
                                    mobileAccount?.label ?: "زائر — سجّل الدخول لمزامنة حالة حسابك",
                                    color = GoldLight,
                                    fontSize = 12.sp,
                                    textAlign = TextAlign.End
                                )
                            }

                            val avatarUrl = mobileAccount?.avatar.orEmpty()
                            val avatarUri = Uri.parse(avatarUrl)
                            val safeAvatar = avatarUrl.isNotBlank() &&
                                avatarUri.scheme == "https" &&
                                (avatarUri.host?.lowercase()?.endsWith("googleusercontent.com") == true ||
                                    avatarUri.host?.lowercase() in setOf("www.loxara.net", "loxara.net"))

                            if (safeAvatar) {
                                AsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(avatarUrl)
                                        .crossfade(true)
                                        .build(),
                                    contentDescription = "صورة حساب Google",
                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                    modifier = Modifier
                                        .size(58.dp)
                                        .clip(CircleShape)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(58.dp)
                                        .clip(CircleShape)
                                        .background(NightSecondary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        mobileAccount?.name?.firstOrNull()?.toString() ?: "L",
                                        color = GoldLight,
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            if (mobileAccount == null) {
                                Spacer(Modifier.height(12.dp))
                                Button(
                                    onClick = {
                                        menuExpanded = false
                                        startGoogleSignIn()
                                    },
                                    enabled = !authLoading,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Gold,
                                        contentColor = Color(0xFF211A0B)
                                    )
                                ) {
                                    Text(
                                        "تسجيل الدخول عبر Google",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(22.dp))

                    @Composable
                    fun drawerItem(icon: String, title: String, action: () -> Unit) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(onClick = action)
                                .padding(horizontal = 14.dp, vertical = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(icon, color = Gold, fontSize = 19.sp)
                            Text(
                                title,
                                color = NightText,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    drawerItem("⌂", "الرئيسية") {
                        currentPage = "home"
                        menuExpanded = false
                    }
                    if (mobileAccount != null) {
                        drawerItem("♥", "ألعابي المفضلة") {
                            currentPage = "favorites"
                            menuExpanded = false
                        }
                        drawerItem("♛", "الاشتراكات والدفع") {
                            currentPage = "subscriptions"
                            menuExpanded = false
                        }
                        drawerItem("✉", "الدعم والمساعدة") {
                            currentPage = "support"
                            menuExpanded = false
                        }
                    }
                    drawerItem("ⓘ", "طريقة استخدام التطبيق") {
                        currentPage = "tutorial"
                        menuExpanded = false
                    }

                    Spacer(Modifier.height(8.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(Color(0xFF514A63))
                    )
                    Spacer(Modifier.height(12.dp))


                    Spacer(Modifier.height(6.dp))

                    Spacer(Modifier.height(8.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(Color(0xFF514A63))
                    )
                    Spacer(Modifier.height(8.dp))

                    if (mobileAccount != null) {
                        drawerItem("⇥", "تسجيل الخروج") {
                            signOutMobileAccount()
                        }
                    }

                    Text(
                        "تابعونا على حسابات LOXARA",
                        modifier = Modifier.fillMaxWidth(),
                        color = Gold,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.End
                    )
                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        @Composable
                        fun socialIcon(
                            icon: Int,
                            label: String,
                            onClick: () -> Unit
                        ) {
                            Surface(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(onClick = onClick),
                                color = NightCard,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = icon),
                                    contentDescription = label,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(5.dp),
                                    contentScale = androidx.compose.ui.layout.ContentScale.Fit
                                )
                            }
                        }

                        socialIcon(R.drawable.loxara_logo, "LOXARA") {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse("https://www.loxara.net"))
                                )
                            }
                        }
                        socialIcon(R.drawable.youtube, "YouTube") {
                            youtubeChannelsExpanded = !youtubeChannelsExpanded
                        }
                        socialIcon(R.drawable.tiktok, "TikTok") {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse("https://www.tiktok.com/@loxara26x"))
                                )
                            }
                        }
                        socialIcon(R.drawable.instagram, "Instagram") {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse("https://www.instagram.com/tgb2022x/"))
                                )
                            }
                        }
                        socialIcon(R.drawable.social_x, "X") {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse("https://x.com/Loxara26x"))
                                )
                            }
                        }
                        socialIcon(R.drawable.threads, "Threads") {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse("https://www.threads.com/@tgb2022x"))
                                )
                            }
                        }
                        socialIcon(R.drawable.reddit, "Reddit") {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse("https://www.reddit.com/r/Loxara/"))
                                )
                            }
                        }
                    }

                    if (youtubeChannelsExpanded) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            listOf(
                                "Zero Dawn" to "https://www.youtube.com/@ZeroDawn-o4c",
                                "لوعبتك" to "https://www.youtube.com/@L3btk",
                                "TGB" to "https://youtube.com/@tgb2022?si=V3TkMC0tr2hF-_-O"
                            ).forEach { (channelName, channelUrl) ->
                                Text(
                                    channelName,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            runCatching {
                                                context.startActivity(
                                                    Intent(Intent.ACTION_VIEW, Uri.parse(channelUrl))
                                                )
                                            }
                                        }
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    color = Gold,
                                    fontSize = 13.sp,
                                    textAlign = TextAlign.End
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    Text(
                        "LOXARA • تجربة ألعابك بطريقتك",
                        color = NightMuted,
                        fontSize = 11.sp,
                        textAlign = TextAlign.End
                    )
                }
            }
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
    mobileToken: String?,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val textColor = MaterialTheme.colorScheme.onSurface
    var webViewUrl by remember(game.url, mobileToken) { mutableStateOf<String?>(null) }
    var pageError by remember(game.url, mobileToken) { mutableStateOf<String?>(null) }
    var isPreparingPage by remember(game.url, mobileToken) { mutableStateOf(true) }

    LaunchedEffect(game.url, mobileToken) {
        isPreparingPage = true
        pageError = null
        webViewUrl = null
        try {
            val targetUri = Uri.parse(game.url)
            val targetPath = targetUri.encodedPath.orEmpty().ifBlank { "/" } +
                targetUri.encodedQuery?.let { "?$it" }.orEmpty()

            webViewUrl = if (mobileToken.isNullOrBlank()) {
                game.url
            } else {
                val response = mobileApiRequest(
                    path = "/api/mobile/web-login-ticket",
                    method = "POST",
                    payload = JSONObject().put("path", targetPath),
                    token = mobileToken
                )
                response.optString("login_url")
                    .takeIf { it.isNotBlank() && isSafeLoxaraPage(it) }
                    ?: throw IOException("لم يُرجع الخادم رابط تسجيل دخول صالحًا.")
            }
        } catch (e: Exception) {
            pageError = e.message?.take(180) ?: "تعذّر تجهيز صفحة التعريب."
        } finally {
            isPreparingPage = false
        }
    }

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
                when {
                    isPreparingPage -> Box(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                    pageError != null -> Box(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            pageError.orEmpty(),
                            color = textColor,
                            textAlign = TextAlign.Center
                        )
                    }
                    webViewUrl != null -> AndroidView(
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
                                loadUrl(webViewUrl!!)
                            }
                        },
                        update = { view ->
                            if (view.url != webViewUrl) view.loadUrl(webViewUrl!!)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun UpcomingAnnouncementsSection(
    announcements: List<UpcomingAnnouncement>,
    loading: Boolean,
    error: String?,
    accent: Color,
    cardColor: Color,
    textColor: Color,
    mutedColor: Color,
    onRefresh: () -> Unit,
    onSelect: (UpcomingAnnouncement) -> Unit
) {
    val pages = announcements.chunked(2)
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    val scope = rememberCoroutineScope()
    val pageCount = pages.size

    // الانتقال التلقائي بين مجموعات الصور.
    LaunchedEffect(pageCount) {
        if (pageCount > 1) {
            listState.scrollToItem(0)
            while (true) {
                delay(4500)
                val nextPage = (listState.firstVisibleItemIndex + 1) % pageCount
                listState.animateScrollToItem(nextPage)
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.End
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onRefresh,
                enabled = !loading,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("↻ تحديث")
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    "التعريبات القادمة",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Black,
                    color = accent
                )
                Text(
                    "قريبًا في عالم LOXARA",
                    fontSize = 12.sp,
                    color = mutedColor
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        when {
            loading && announcements.isEmpty() -> {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = cardColor),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(color = accent)
                        Spacer(Modifier.height(10.dp))
                        Text("جارٍ تحميل التعريبات القادمة...", color = mutedColor)
                    }
                }
            }

            announcements.isEmpty() -> {
                MessageCard(
                    text = error ?: "لا توجد تعريبات قادمة معلنة حاليًا.",
                    cardColor = cardColor,
                    textColor = textColor,
                    mutedColor = mutedColor
                )
            }

            else -> {
                androidx.compose.foundation.lazy.LazyRow(
                    state = listState,
                    modifier = Modifier.fillMaxWidth(),
                    userScrollEnabled = true
                ) {
                    items(pageCount) { pageIndex ->
                        val rowItems = pages[pageIndex]

                        Row(
                            modifier = Modifier
                                .fillParentMaxWidth()
                                .padding(horizontal = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowItems.forEach { item ->
                                Card(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onSelect(item) },
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = cardColor
                                    )
                                ) {
                                    Column {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(135.dp)
                                        ) {
                                            GameImage(
                                                imageUrl = item.image,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .clip(RoundedCornerShape(14.dp))
                                            )

                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.BottomStart)
                                                    .padding(8.dp)
                                                    .background(
                                                        Brush.horizontalGradient(
                                                            listOf(Gold, Color(0xFF8A672C))
                                                        ),
                                                        RoundedCornerShape(8.dp)
                                                    )
                                                    .padding(
                                                        horizontal = 9.dp,
                                                        vertical = 4.dp
                                                    )
                                            ) {
                                                Text(
                                                    "قريبًا",
                                                    color = Color.Black,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Black
                                                )
                                            }
                                        }

                                        Text(
                                            item.title,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(
                                                    horizontal = 9.dp,
                                                    vertical = 11.dp
                                                ),
                                            color = textColor,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.End,
                                            maxLines = 2,
                                            lineHeight = 18.sp
                                        )
                                    }
                                }
                            }

                            if (rowItems.size == 1) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }

                if (pageCount > 1) {
                    Spacer(Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(pageCount) { index ->
                            val selected = listState.firstVisibleItemIndex == index

                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 4.dp)
                                    .size(
                                        width = if (selected) 20.dp else 7.dp,
                                        height = 7.dp
                                    )
                                    .clip(CircleShape)
                                    .background(
                                        if (selected) accent else mutedColor.copy(alpha = 0.45f)
                                    )
                                    .clickable {
                                        scope.launch {
                                            listState.animateScrollToItem(index)
                                        }
                                    }
                            )
                        }
                    }
                }

                if (loading) {
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = accent
                    )
                }
            }
        }
    }
}

@Composable
private fun UpcomingAnnouncementDialog(
    announcement: UpcomingAnnouncement,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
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
                    .padding(16.dp),
                horizontalAlignment = Alignment.End
            ) {
                GameImage(
                    imageUrl = announcement.image,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(205.dp)
                )

                Spacer(Modifier.height(16.dp))

                Text(
                    announcement.title,
                    modifier = Modifier.fillMaxWidth(),
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Black,
                    color = accent,
                    textAlign = TextAlign.End
                )

                Spacer(Modifier.height(10.dp))

                Text(
                    announcement.message.ifBlank {
                        "سيتم الإعلان عن تفاصيل التعريب قريبًا."
                    },
                    modifier = Modifier.fillMaxWidth(),
                    fontSize = 14.sp,
                    lineHeight = 23.sp,
                    color = textColor,
                    textAlign = TextAlign.End
                )

                if (announcement.releaseDate.isNotBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "تاريخ إصدار اللعبة: ${announcement.releaseDate}",
                        modifier = Modifier.fillMaxWidth(),
                        color = mutedColor,
                        fontSize = 12.sp,
                        textAlign = TextAlign.End
                    )
                }

                Spacer(Modifier.height(16.dp))

                val detailsUri = Uri.parse(announcement.detailsUrl)
                val safeDetailsUrl =
                    detailsUri.scheme == "https" &&
                    detailsUri.host?.lowercase() in setOf(
                        "store.steampowered.com",
                        "www.steampowered.com"
                    )

                if (safeDetailsUrl) {
                    Button(
                        onClick = {
                            try {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, detailsUri)
                                )
                            } catch (_: Exception) {
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent
                        )
                    ) {
                        Text("عرض اللعبة على Steam")
                    }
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
private fun LibrarySquareCard(
    game: LoxaraGame,
    cardColor: Color,
    textColor: Color,
    mutedColor: Color,
    accent: Color,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .aspectRatio(1f)
            .clickable(onClick = onOpen),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = cardColor)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(8.dp)
        ) {
            Box(
                modifier = Modifier.fillMaxWidth().weight(1f)
            ) {
                GameImage(
                    imageUrl = game.image,
                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(11.dp))
                )
                OutlinedButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.align(Alignment.TopStart).size(38.dp),
                    shape = CircleShape,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = cardColor.copy(alpha = 0.88f),
                        contentColor = if (isFavorite) Color(0xFFE34D72) else mutedColor
                    )
                ) {
                    Text(if (isFavorite) "♥" else "♡", fontSize = 18.sp)
                }
            }
            Spacer(Modifier.height(7.dp))
            Text(
                game.title,
                modifier = Modifier.fillMaxWidth(),
                fontSize = 13.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Bold,
                color = textColor,
                textAlign = TextAlign.End,
                maxLines = 2
            )
            Spacer(Modifier.height(4.dp))
            Text(
                game.type,
                modifier = Modifier.fillMaxWidth(),
                fontSize = 11.sp,
                color = accent,
                textAlign = TextAlign.End,
                maxLines = 1
            )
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



@Composable
private fun LoxaraSplashScreen() {
    Box(
        modifier = Modifier.fillMaxSize().background(Color(0xFF090A10)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            AnimatedLoxaraGif(
                modifier = Modifier.fillMaxWidth().height(250.dp)
            )
            Spacer(Modifier.height(12.dp))
            Text(
                "LOXARA PRO",
                color = GoldLight,
                fontSize = 24.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 3.sp
            )
            Spacer(Modifier.height(8.dp))
            Text("جاري تجهيز مكتبتك...", color = NightMuted, fontSize = 13.sp)
        }
    }
}

@Composable
private fun SubscriptionPlanCard(
    plan: SubscriptionPlan,
    accent: Color,
    cardColor: Color,
    textColor: Color,
    mutedColor: Color,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = cardColor)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.Start) {
                Text(plan.price, color = accent, fontSize = 24.sp, fontWeight = FontWeight.Black)
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = onClick) {
                    Text("اختيار الاشتراك")
                }
            }
            Column(
                modifier = Modifier.weight(1f).padding(start = 12.dp),
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    plan.title,
                    color = textColor,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.End
                )
                Spacer(Modifier.height(5.dp))
                Text(plan.duration, color = accent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(5.dp))
                Text(
                    plan.description,
                    color = mutedColor,
                    fontSize = 12.sp,
                    textAlign = TextAlign.End,
                    lineHeight = 18.sp
                )
            }
        }
    }
}

@Composable
private fun AnimatedLoxaraGif(modifier: Modifier = Modifier) {
    AndroidView(
        factory = { viewContext ->
            object : View(viewContext) {
                private val movie: Movie? = viewContext.assets.open("loxarapro.gif").use {
                    Movie.decodeStream(it)
                }
                private val startedAt = SystemClock.uptimeMillis()

                override fun onDraw(canvas: Canvas) {
                    super.onDraw(canvas)
                    val gif = movie ?: return
                    val duration = gif.duration().takeIf { it > 0 } ?: 1000
                    gif.setTime(((SystemClock.uptimeMillis() - startedAt) % duration).toInt())

                    val sourceWidth = gif.width().coerceAtLeast(1)
                    val sourceHeight = gif.height().coerceAtLeast(1)
                    val scale = minOf(
                        width.toFloat() / sourceWidth,
                        height.toFloat() / sourceHeight
                    )
                    val drawWidth = sourceWidth * scale
                    val drawHeight = sourceHeight * scale

                    canvas.save()
                    canvas.translate(
                        (width - drawWidth) / 2f,
                        (height - drawHeight) / 2f
                    )
                    canvas.scale(scale, scale)
                    gif.draw(canvas, 0f, 0f)
                    canvas.restore()
                    postInvalidateDelayed(16)
                }
            }
        },
        modifier = modifier
    )
}

@Composable
private fun LoxaraProVideoPlayer() {
    val context = LocalContext.current
    val videoView = remember {
        VideoView(context)
    }

    DisposableEffect(videoView) {
        onDispose {
            videoView.stopPlayback()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(9f / 16f)
            .clip(RoundedCornerShape(20.dp))
            .background(Color.Black)
            .border(
                width = 1.dp,
                color = Gold,
                shape = RoundedCornerShape(20.dp)
            )
    ) {
        AndroidView(
            factory = { viewContext ->
                videoView.apply {
                    val controller = MediaController(viewContext)

                    controller.setAnchorView(this)
                    setMediaController(controller)

                    setVideoURI(
                        Uri.parse(
                            "android.resource://${viewContext.packageName}/${R.raw.loxara_pro}"
                        )
                    )

                    setOnPreparedListener { player ->
                        player.isLooping = true
                        start()
                    }
                }
            },
            modifier = Modifier.fillMaxSize()
        )
    }
}