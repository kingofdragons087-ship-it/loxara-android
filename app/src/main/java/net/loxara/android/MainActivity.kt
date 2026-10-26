package net.loxara.android

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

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

@Composable
private fun LoxaraHome(
    isDarkTheme: Boolean,
    onThemeToggle: (Boolean) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var selectedPlatform by remember { mutableStateOf("الكل") }

    val platforms = listOf(
        "الكل",
        "PC",
        "PS5",
        "PS4",
        "PS3",
        "PS2",
        "PS1",
        "PSP",
        "PS Vita",
        "Nintendo Switch"
    )

    val textColor = MaterialTheme.colorScheme.onBackground
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant
    val cardColor = MaterialTheme.colorScheme.surface
    val accent = if (isDarkTheme) Gold else Purple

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
            OutlinedButton(
                onClick = { onThemeToggle(!isDarkTheme) },
                shape = CircleShape,
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = Gold
                )
            ) {
                Text(
                    text = if (isDarkTheme) "☀" else "☾",
                    fontSize = 23.sp
                )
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

        Spacer(modifier = Modifier.height(24.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = cardColor
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            colors = if (isDarkTheme) {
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
                        text = "عالمك. اختيارك. تجربتك.",
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor,
                        textAlign = TextAlign.End
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "اكتشف الألعاب والتعريبات واجعل كل منصة أقرب إليك.",
                        fontSize = 14.sp,
                        color = if (isDarkTheme) NightMuted else DayMuted,
                        textAlign = TextAlign.End,
                        lineHeight = 23.sp
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(Gold)
                        )
                        Text(
                            text = "LOXARA PRO",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.5.sp,
                            color = Gold
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(26.dp))

        Text(
            text = "ابحث في مكتبتك",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = textColor
        )

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = {
                Text("اسم اللعبة أو التعريب")
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = accent,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                focusedLabelColor = accent,
                cursorColor = accent
            )
        )

        Spacer(modifier = Modifier.height(26.dp))

        Text(
            text = "تصفّح حسب المنصة",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = textColor
        )

        Spacer(modifier = Modifier.height(12.dp))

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
                        Text(
                            text = platform,
                            fontWeight = FontWeight.Bold
                        )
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

        Spacer(modifier = Modifier.height(28.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "قريبًا",
                fontSize = 12.sp,
                color = Gold,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "مكتبة الألعاب",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = textColor
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(
                containerColor = cardColor
            )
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
                        .background(
                            if (isDarkTheme) NightSecondary else DaySecondary
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "✦",
                        fontSize = 34.sp,
                        color = Gold
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "مكتبتك تبدأ هنا",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = textColor
                )

                Spacer(modifier = Modifier.height(9.dp))

                Text(
                    text = "نعمل على تجهيز مكتبة LOXARA لعرض الألعاب " +
                        "والتعريبات المتاحة لكل منصة.",
                    fontSize = 14.sp,
                    lineHeight = 23.sp,
                    textAlign = TextAlign.Center,
                    color = mutedColor
                )
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "الإصدار 0.1.0",
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
            fontSize = 12.sp,
            color = mutedColor
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "LOXARA  •  ألعابك وتعريباتك في مكان واحد",
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
            fontSize = 12.sp,
            color = accent
        )

        Spacer(modifier = Modifier.height(12.dp))
    }
}
