package com.danopat.kulecnik

import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

enum class SettingsScreen {
    NONE,
    RATE_SETTINGS,
    MAX_INNINGS_SETTINGS,
    MAX_SCORE_SETTINGS,
    CHANGE_PASSWORD
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE

        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color(0xFF0A192F)
                ) {
                    var showSplash by remember { mutableStateOf(true) }

                    LaunchedEffect(Unit) {
                        delay(3000L) // Doba zobrazení v ms (2000 = 2 sekundy)
                        showSplash = false
                    }

                    if (showSplash) {
                        SplashScreen()
                    } else {
                        KulecnikApp()
                    }
                }
            }
        }
    }
}

@Composable
fun SplashScreen() {
    Image(
        painter = painterResource(id = R.drawable.splash_logo),
        contentDescription = "Úvodní logo",
        modifier = Modifier.fillMaxSize(),
        contentScale = ContentScale.Fit
    )
}

@Composable
fun KulecnikApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("kulecnik_prefs", Context.MODE_PRIVATE) }

    // Herní stavy
    var score1 by remember { mutableIntStateOf(0) }
    var score2 by remember { mutableIntStateOf(0) }
    var innings by remember { mutableIntStateOf(1) }
    var activePlayer by remember { mutableIntStateOf(1) }
    var isMinusMode by remember { mutableStateOf(false) }

    // Čas a konec hry
    var elapsedHalfSeconds by remember { mutableLongStateOf(0L) }
    var isGameOver by remember { mutableStateOf(false) }

    // Nastavení, sazba, limity a heslo (výchozí heslo: 1234)
    var hourlyRate by remember { mutableIntStateOf(prefs.getInt("hourly_rate", 100)) }
    var maxInnings by remember { mutableIntStateOf(prefs.getInt("max_innings", 99)) }
    var maxScore by remember { mutableIntStateOf(prefs.getInt("max_score", 999)) }
    var savedPassword by remember { mutableStateOf(prefs.getString("app_password", "1234") ?: "1234") }
    var showSettingsMenu by remember { mutableStateOf(false) }
    var showExitDialog by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }
    var showGameOverDialog by remember { mutableStateOf(false) }
    var currentSettingsScreen by remember { mutableStateOf(SettingsScreen.NONE) }

    LaunchedEffect(isGameOver) {
        while (!isGameOver) {
            delay(500L)
            elapsedHalfSeconds += 1L
        }
    }

    val elapsedSeconds = elapsedHalfSeconds / 2L
    val isColonVisible = (elapsedHalfSeconds % 2L) == 0L
    val separator = if (isColonVisible) ":" else " "

    val hours = elapsedSeconds / 3600
    val minutes = (elapsedSeconds % 3600) / 60
    val formattedTime = "${hours.toString().padStart(2, '0')}$separator${minutes.toString().padStart(2, '0')}"
    val finalFormattedTime = "${hours.toString().padStart(2, '0')}:${minutes.toString().padStart(2, '0')}"
    val currentPrice = ((elapsedSeconds / 3600.0) * hourlyRate).roundToInt()

    // Podmínky dosažení limitů
    val isMaxInningsReached = innings >= maxInnings
    val isMaxScoreReached = score1 >= maxScore || score2 >= maxScore
    val isAnyLimitReached = isMaxInningsReached || isMaxScoreReached

    fun resetGame() {
        score1 = 0
        score2 = 0
        innings = 1
        activePlayer = 1
        elapsedHalfSeconds = 0L
        isMinusMode = false
        isGameOver = false
    }

    fun addPoints(value: Int) {
        val delta = if (isMinusMode) -value else value
        if (activePlayer == 1) {
            score1 = (score1 + delta).coerceIn(0, maxScore)
        } else {
            score2 = (score2 + delta).coerceIn(0, maxScore)
        }
        if (isMinusMode) {
            isMinusMode = false
        }
    }

    // Dialog pro ukončení aplikace
    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            containerColor = Color(0xFF132F4C),
            title = {
                Text(
                    text = "Ukončit aplikaci",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                )
            },
            text = {
                Text(
                    text = "Opravdu chcete ukončit aplikaci Kulečník?",
                    color = Color(0xFF90CAF9),
                    fontSize = 16.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showExitDialog = false
                        (context as? Activity)?.finishAffinity()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "Ano, ukončit",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showExitDialog = false },
                    border = BorderStroke(1.dp, Color(0xFF90CAF9)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "Zrušit",
                        color = Color(0xFF90CAF9)
                    )
                }
            }
        )
    }

    // Dialog pro nulování hry (000)
    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = Color(0xFF132F4C),
            title = {
                Text(
                    text = "Vynulovat hru",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                )
            },
            text = {
                Text(
                    text = "Opravdu chcete vynulovat skóre, náběhy a čas?",
                    color = Color(0xFF90CAF9),
                    fontSize = 16.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetDialog = false
                        resetGame()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "Ano, vynulovat",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showResetDialog = false },
                    border = BorderStroke(1.dp, Color(0xFF90CAF9)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "Zrušit",
                        color = Color(0xFF90CAF9)
                    )
                }
            }
        )
    }

    // Dialog pro konec hry
    if (showGameOverDialog) {
        AlertDialog(
            onDismissRequest = { showGameOverDialog = false },
            containerColor = Color(0xFF132F4C),
            title = {
                Text(
                    text = "Ukončit hru",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                )
            },
            text = {
                Text(
                    text = "Opravdu chcete ukončit aktuální hru a zobrazit vyúčtování?",
                    color = Color(0xFF90CAF9),
                    fontSize = 16.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showGameOverDialog = false
                        isMinusMode = false
                        isGameOver = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "Ano, ukončit hru",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showGameOverDialog = false },
                    border = BorderStroke(1.dp, Color(0xFF90CAF9)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "Zrušit",
                        color = Color(0xFF90CAF9)
                    )
                }
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Horní 2 řádky + ikona ozubeného kola v pravém horním rohu
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Kulečník",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Design by Dan Opat",
                        fontSize = 12.sp,
                        color = Color(0xFF90CAF9)
                    )
                }

                Box(modifier = Modifier.align(Alignment.CenterEnd)) {
                    IconButton(onClick = { showSettingsMenu = true }) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Nastavení",
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = showSettingsMenu,
                        onDismissRequest = { showSettingsMenu = false },
                        modifier = Modifier.background(Color(0xFF132F4C))
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Nastavení sazby",
                                    color = Color.White,
                                    fontSize = 16.sp
                                )
                            },
                            onClick = {
                                showSettingsMenu = false
                                currentSettingsScreen = SettingsScreen.RATE_SETTINGS
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Maximum náběhů",
                                    color = Color.White,
                                    fontSize = 16.sp
                                )
                            },
                            onClick = {
                                showSettingsMenu = false
                                currentSettingsScreen = SettingsScreen.MAX_INNINGS_SETTINGS
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Maximální skóre",
                                    color = Color.White,
                                    fontSize = 16.sp
                                )
                            },
                            onClick = {
                                showSettingsMenu = false
                                currentSettingsScreen = SettingsScreen.MAX_SCORE_SETTINGS
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Změna hesla",
                                    color = Color.White,
                                    fontSize = 16.sp
                                )
                            },
                            onClick = {
                                showSettingsMenu = false
                                currentSettingsScreen = SettingsScreen.CHANGE_PASSWORD
                            }
                        )
                        HorizontalDivider(color = Color(0xFF375A7F))
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Ukončit aplikaci",
                                    color = Color(0xFFFF8A80),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            onClick = {
                                showSettingsMenu = false
                                showExitDialog = true
                            }
                        )
                    }
                }
            }

            when {
                currentSettingsScreen == SettingsScreen.RATE_SETTINGS -> {
                    RateSettingsScreen(
                        initialRate = hourlyRate,
                        savedPassword = savedPassword,
                        onSave = { newRate ->
                            hourlyRate = newRate
                            prefs.edit().putInt("hourly_rate", newRate).apply()
                            currentSettingsScreen = SettingsScreen.NONE
                        },
                        onCancel = {
                            currentSettingsScreen = SettingsScreen.NONE
                        }
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                }

                currentSettingsScreen == SettingsScreen.MAX_INNINGS_SETTINGS -> {
                    MaxInningsSettingsScreen(
                        initialMaxInnings = maxInnings,
                        onSave = { newMax ->
                            maxInnings = newMax
                            prefs.edit().putInt("max_innings", newMax).apply()
                            currentSettingsScreen = SettingsScreen.NONE
                        },
                        onCancel = {
                            currentSettingsScreen = SettingsScreen.NONE
                        }
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                }

                currentSettingsScreen == SettingsScreen.MAX_SCORE_SETTINGS -> {
                    MaxScoreSettingsScreen(
                        initialMaxScore = maxScore,
                        onSave = { newMaxScore ->
                            maxScore = newMaxScore
                            prefs.edit().putInt("max_score", newMaxScore).apply()
                            currentSettingsScreen = SettingsScreen.NONE
                        },
                        onCancel = {
                            currentSettingsScreen = SettingsScreen.NONE
                        }
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                }

                currentSettingsScreen == SettingsScreen.CHANGE_PASSWORD -> {
                    ChangePasswordScreen(
                        savedPassword = savedPassword,
                        onSaveNewPassword = { newPass ->
                            savedPassword = newPass
                            prefs.edit().putString("app_password", newPass).apply()
                            currentSettingsScreen = SettingsScreen.NONE
                        },
                        onCancel = {
                            currentSettingsScreen = SettingsScreen.NONE
                        }
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                }

                isGameOver -> {
                    GameOverSummary(
                        score1 = score1,
                        score2 = score2,
                        innings = innings,
                        totalTime = finalFormattedTime,
                        finalPrice = currentPrice,
                        onNewGame = { resetGame() }
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }

                else -> {
                    // Hlavní herní displeje
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PlayerDisplay(
                            label = "Hráč 1",
                            score = score1,
                            isActive = activePlayer == 1,
                            isLimitReached = isAnyLimitReached
                        )
                        InningsDisplay(innings = innings, maxInnings = maxInnings)
                        PlayerDisplay(
                            label = "Hráč 2",
                            score = score2,
                            isActive = activePlayer == 2,
                            isLimitReached = isAnyLimitReached
                        )
                    }

                    // Ovládací kulatá tlačítka
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val isSwitchBlocked = activePlayer == 2 && isAnyLimitReached
                        RoundControlButton(
                            text = "Hráč",
                            containerColor = if (isSwitchBlocked) Color(0xFF455A64) else Color(0xFF1565C0),
                            fontSize = 16
                        ) {
                            if (activePlayer == 1) {
                                activePlayer = 2
                            } else if (!isAnyLimitReached) {
                                activePlayer = 1
                                innings += 1
                            }
                        }

                        val values = listOf(1, 2, 10, 20)
                        values.forEach { value ->
                            val label = if (isMinusMode) "-$value" else "$value"
                            RoundControlButton(
                                text = label,
                                containerColor = if (isMinusMode) Color(0xFFD32F2F) else Color(0xFF2E7D32),
                                fontSize = 20
                            ) {
                                addPoints(value)
                            }
                        }

                        RoundControlButton(
                            text = "−",
                            containerColor = if (isMinusMode) Color(0xFFFFA000) else Color(0xFF6A1B9A),
                            fontSize = 26
                        ) {
                            isMinusMode = !isMinusMode
                        }

                        RoundControlButton(
                            text = "000",
                            containerColor = Color(0xFF1C1C1C),
                            fontSize = 18
                        ) {
                            showResetDialog = true
                        }
                    }

                    // Spodní lišta: Čas | Zobrazení sazby | Konec hry | Cena
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SmallBottomDisplay(
                            label = "Čas",
                            value = formattedTime,
                            valueColor = Color(0xFF4FC3F7)
                        )
                        SmallBottomDisplay(
                            label = "Sazba",
                            value = "$hourlyRate Kč/h",
                            valueColor = Color(0xFFFFD54F)
                        )
                        Button(
                            onClick = {
                                showGameOverDialog = true
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1565C0)),
                            border = BorderStroke(1.5.dp, Color(0xFF90CAF9)),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "Konec hry",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                        SmallBottomDisplay(
                            label = "Cena",
                            value = "$currentPrice Kč",
                            valueColor = Color(0xFF81C784)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RateSettingsScreen(
    initialRate: Int,
    savedPassword: String,
    onSave: (Int) -> Unit,
    onCancel: () -> Unit
) {
    var passwordInput by remember { mutableStateOf("") }
    var isAuthorized by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var rateInput by remember { mutableStateOf(initialRate.toString()) }

    fun saveRate() {
        val parsed = rateInput.toIntOrNull()
        if (parsed != null && parsed >= 0) {
            onSave(parsed)
        } else {
            errorMessage = "Zadejte platnou sazbu!"
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF050C17), RoundedCornerShape(14.dp))
            .border(2.dp, Color(0xFF64B5F6), RoundedCornerShape(14.dp))
            .padding(horizontal = 20.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = "Nastavení sazby",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            if (!isAuthorized) {
                Text(
                    text = "Zadejte heslo:",
                    fontSize = 14.sp,
                    color = Color(0xFF90CAF9)
                )
                Box(
                    modifier = Modifier
                        .width(180.dp)
                        .background(Color(0xFF0F253E), RoundedCornerShape(8.dp))
                        .border(1.5.dp, Color(0xFFFFD54F), RoundedCornerShape(8.dp))
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (passwordInput.isEmpty()) "----" else "*".repeat(passwordInput.length),
                        fontSize = 22.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            } else {
                Text(
                    text = "Zadejte novou sazbu:",
                    fontSize = 14.sp,
                    color = Color(0xFF90CAF9)
                )
                Box(
                    modifier = Modifier
                        .width(210.dp)
                        .background(Color(0xFF0F253E), RoundedCornerShape(8.dp))
                        .border(2.dp, Color(0xFFFFD54F), RoundedCornerShape(8.dp))
                        .padding(vertical = 8.dp, horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${if (rateInput.isEmpty()) "0" else rateInput} Kč/hod",
                        fontSize = 24.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFFD54F)
                    )
                }
            }
            if (errorMessage != null) {
                Text(
                    text = errorMessage!!,
                    fontSize = 13.sp,
                    color = Color(0xFFFF8A80)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (isAuthorized) {
                    Button(
                        onClick = { saveRate() },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Uložit", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
                OutlinedButton(
                    onClick = onCancel,
                    border = BorderStroke(1.dp, Color(0xFF90CAF9)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Zpět", fontSize = 15.sp, color = Color(0xFF90CAF9))
                }
            }
        }
        NumericKeypad(
            enabled = true,
            onDigit = { digit ->
                errorMessage = null
                if (!isAuthorized) {
                    if (passwordInput.length < 8) {
                        passwordInput += digit
                    }
                } else {
                    if (rateInput.length < 4) {
                        rateInput = if (rateInput == "0") digit else rateInput + digit
                    }
                }
            },
            onBackspace = {
                errorMessage = null
                if (!isAuthorized) {
                    if (passwordInput.isNotEmpty()) {
                        passwordInput = passwordInput.dropLast(1)
                    }
                } else {
                    if (rateInput.isNotEmpty()) {
                        rateInput = rateInput.dropLast(1)
                    }
                }
            },
            onEnter = {
                if (!isAuthorized) {
                    if (passwordInput == savedPassword) {
                        isAuthorized = true
                        errorMessage = null
                    } else {
                        errorMessage = "Nesprávné heslo!"
                        passwordInput = ""
                    }
                } else {
                    saveRate()
                }
            }
        )
    }
}

@Composable
fun MaxInningsSettingsScreen(
    initialMaxInnings: Int,
    onSave: (Int) -> Unit,
    onCancel: () -> Unit
) {
    var maxInput by remember { mutableStateOf(initialMaxInnings.toString()) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun saveMax() {
        val parsed = maxInput.toIntOrNull()
        if (parsed != null && parsed in 1..99) {
            onSave(parsed)
        } else {
            errorMessage = "Zadejte hodnotu 1 až 99!"
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF050C17), RoundedCornerShape(14.dp))
            .border(2.dp, Color(0xFF64B5F6), RoundedCornerShape(14.dp))
            .padding(horizontal = 20.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = "Maximum náběhů",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = "Rozsah 1 – 99:",
                fontSize = 14.sp,
                color = Color(0xFF90CAF9)
            )
            Box(
                modifier = Modifier
                    .width(180.dp)
                    .background(Color(0xFF0F253E), RoundedCornerShape(8.dp))
                    .border(2.dp, Color(0xFFFFCA28), RoundedCornerShape(8.dp))
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (maxInput.isEmpty()) "--" else maxInput.padStart(2, '0'),
                    fontSize = 26.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFFCA28)
                )
            }
            if (errorMessage != null) {
                Text(
                    text = errorMessage!!,
                    fontSize = 13.sp,
                    color = Color(0xFFFF8A80)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = { saveMax() },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Uložit", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
                OutlinedButton(
                    onClick = onCancel,
                    border = BorderStroke(1.dp, Color(0xFF90CAF9)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Zpět", fontSize = 15.sp, color = Color(0xFF90CAF9))
                }
            }
        }
        NumericKeypad(
            enabled = true,
            onDigit = { digit ->
                errorMessage = null
                if (maxInput.length < 2) {
                    maxInput = if (maxInput == "0") digit else maxInput + digit
                } else {
                    maxInput = digit
                }
            },
            onBackspace = {
                errorMessage = null
                if (maxInput.isNotEmpty()) {
                    maxInput = maxInput.dropLast(1)
                }
            },
            onEnter = {
                saveMax()
            }
        )
    }
}

@Composable
fun MaxScoreSettingsScreen(
    initialMaxScore: Int,
    onSave: (Int) -> Unit,
    onCancel: () -> Unit
) {
    var maxScoreInput by remember { mutableStateOf(initialMaxScore.toString()) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun saveMaxScore() {
        val parsed = maxScoreInput.toIntOrNull()
        if (parsed != null && parsed in 1..999) {
            onSave(parsed)
        } else {
            errorMessage = "Zadejte hodnotu 1 až 999!"
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF050C17), RoundedCornerShape(14.dp))
            .border(2.dp, Color(0xFF64B5F6), RoundedCornerShape(14.dp))
            .padding(horizontal = 20.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = "Maximální skóre",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = "Rozsah 1 – 999:",
                fontSize = 14.sp,
                color = Color(0xFF90CAF9)
            )
            Box(
                modifier = Modifier
                    .width(180.dp)
                    .background(Color(0xFF0F253E), RoundedCornerShape(8.dp))
                    .border(2.dp, Color(0xFF00E676), RoundedCornerShape(8.dp))
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (maxScoreInput.isEmpty()) "---" else maxScoreInput.padStart(3, '0'),
                    fontSize = 26.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF00E676)
                )
            }
            if (errorMessage != null) {
                Text(
                    text = errorMessage!!,
                    fontSize = 13.sp,
                    color = Color(0xFFFF8A80)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = { saveMaxScore() },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Uložit", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
                OutlinedButton(
                    onClick = onCancel,
                    border = BorderStroke(1.dp, Color(0xFF90CAF9)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Zpět", fontSize = 15.sp, color = Color(0xFF90CAF9))
                }
            }
        }
        NumericKeypad(
            enabled = true,
            onDigit = { digit ->
                errorMessage = null
                if (maxScoreInput.length < 3) {
                    maxScoreInput = if (maxScoreInput == "0") digit else maxScoreInput + digit
                } else {
                    maxScoreInput = digit
                }
            },
            onBackspace = {
                errorMessage = null
                if (maxScoreInput.isNotEmpty()) {
                    maxScoreInput = maxScoreInput.dropLast(1)
                }
            },
            onEnter = {
                saveMaxScore()
            }
        )
    }
}

@Composable
fun ChangePasswordScreen(
    savedPassword: String,
    onSaveNewPassword: (String) -> Unit,
    onCancel: () -> Unit
) {
    var oldPass by remember { mutableStateOf("") }
    var newPass by remember { mutableStateOf("") }
    var confirmPass by remember { mutableStateOf("") }
    var activeField by remember { mutableIntStateOf(0) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun validateAndSave() {
        when {
            oldPass != savedPassword -> {
                errorMessage = "Původní heslo není správné!"
                activeField = 0
                oldPass = ""
            }
            newPass.isEmpty() -> {
                errorMessage = "Zadejte nové heslo!"
                activeField = 1
            }
            newPass != confirmPass -> {
                errorMessage = "Nová hesla se neshodují!"
                activeField = 2
                confirmPass = ""
            }
            else -> {
                onSaveNewPassword(newPass)
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF050C17), RoundedCornerShape(14.dp))
            .border(2.dp, Color(0xFF64B5F6), RoundedCornerShape(14.dp))
            .padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = "Změna hesla (výchozí: 1234)",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            PasswordSlotBox(
                label = "Původní heslo",
                value = oldPass,
                isSelected = activeField == 0,
                onClick = { activeField = 0 }
            )
            PasswordSlotBox(
                label = "Nové heslo",
                value = newPass,
                isSelected = activeField == 1,
                onClick = { activeField = 1 }
            )
            PasswordSlotBox(
                label = "Znovu nové heslo",
                value = confirmPass,
                isSelected = activeField == 2,
                onClick = { activeField = 2 }
            )
            if (errorMessage != null) {
                Text(
                    text = errorMessage!!,
                    fontSize = 12.sp,
                    color = Color(0xFFFF8A80)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { validateAndSave() },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Uložit", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
                OutlinedButton(
                    onClick = onCancel,
                    border = BorderStroke(1.dp, Color(0xFF90CAF9)),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Zpět", fontSize = 14.sp, color = Color(0xFF90CAF9))
                }
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        NumericKeypad(
            enabled = true,
            onDigit = { digit ->
                errorMessage = null
                when (activeField) {
                    0 -> if (oldPass.length < 8) oldPass += digit
                    1 -> if (newPass.length < 8) newPass += digit
                    2 -> if (confirmPass.length < 8) confirmPass += digit
                }
            },
            onBackspace = {
                errorMessage = null
                when (activeField) {
                    0 -> if (oldPass.isNotEmpty()) oldPass = oldPass.dropLast(1)
                    1 -> if (newPass.isNotEmpty()) newPass = newPass.dropLast(1)
                    2 -> if (confirmPass.isNotEmpty()) confirmPass = confirmPass.dropLast(1)
                }
            },
            onEnter = {
                if (activeField < 2) {
                    activeField += 1
                } else {
                    validateAndSave()
                }
            }
        )
    }
}

@Composable
fun PasswordSlotBox(
    label: String,
    value: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val borderColor = if (isSelected) Color(0xFFFFD54F) else Color(0xFF375A7F)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0F253E), RoundedCornerShape(8.dp))
            .border(if (isSelected) 2.dp else 1.dp, borderColor, RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            color = if (isSelected) Color(0xFFFFD54F) else Color(0xFF90CAF9)
        )
        Text(
            text = if (value.isEmpty()) "----" else "*".repeat(value.length),
            fontSize = 16.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
    }
}

@Composable
fun NumericKeypad(
    enabled: Boolean,
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    onEnter: () -> Unit
) {
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf("⌫", "0", "Enter")
    )
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { key ->
                    val isEnter = key == "Enter"
                    val isBack = key == "⌫"
                    val bgColor = when {
                        !enabled -> Color(0xFF263238)
                        isEnter -> Color(0xFF1565C0)
                        isBack -> Color(0xFF455A64)
                        else -> Color(0xFF1E3A5F)
                    }
                    Button(
                        onClick = {
                            if (enabled) {
                                when {
                                    isEnter -> onEnter()
                                    isBack -> onBackspace()
                                    else -> onDigit(key)
                                }
                            }
                        },
                        enabled = enabled,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = bgColor,
                            disabledContainerColor = Color(0xFF1C2630)
                        ),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier
                            .width(if (isEnter) 72.dp else 54.dp)
                            .height(42.dp)
                    ) {
                        Text(
                            text = key,
                            fontSize = if (isEnter) 14.sp else 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun GameOverSummary(
    score1: Int,
    score2: Int,
    innings: Int,
    totalTime: String,
    finalPrice: Int,
    onNewGame: () -> Unit
) {
    val winnerTitle: String
    val winnerScore: Int
    val loserScore: Int
    when {
        score1 > score2 -> {
            winnerTitle = "Vítěz: Hráč 1"
            winnerScore = score1
            loserScore = score2
        }
        score2 > score1 -> {
            winnerTitle = "Vítěz: Hráč 2"
            winnerScore = score2
            loserScore = score1
        }
        else -> {
            winnerTitle = "Remíza"
            winnerScore = score1
            loserScore = score2
        }
    }

    Column(
        modifier = Modifier
            .background(Color(0xFF050C17), RoundedCornerShape(14.dp))
            .border(2.dp, Color(0xFFFFD54F), RoundedCornerShape(14.dp))
            .padding(horizontal = 32.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = winnerTitle,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFFFFD54F)
        )
        Text(
            text = "Skóre: $winnerScore : $loserScore",
            fontSize = 20.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF00E676)
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Náběhy: $innings",
                fontSize = 16.sp,
                color = Color(0xFFFFCA28),
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Čas hry: $totalTime",
                fontSize = 16.sp,
                color = Color(0xFF4FC3F7),
                fontWeight = FontWeight.SemiBold
            )
        }
        Text(
            text = "Cena: $finalPrice Kč",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF81C784),
            modifier = Modifier.padding(vertical = 2.dp)
        )
        Button(
            onClick = onNewGame,
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
            border = BorderStroke(2.dp, Color.White.copy(alpha = 0.8f)),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 6.dp)
        ) {
            Text(
                text = "Nová hra",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
    }
}

@Composable
fun PlayerDisplay(
    label: String,
    score: Int,
    isActive: Boolean,
    isLimitReached: Boolean
) {
    val borderColor = if (isActive) Color(0xFFFFD54F) else Color(0xFF1E4976)
    val borderWidth = if (isActive) 3.dp else 2.dp
    val displayBackgroundColor = if (isLimitReached) Color(0xFFB71C1C) else Color(0xFF050C17)

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            fontSize = 18.sp,
            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
            color = if (isActive) Color(0xFFFFD54F) else Color.White,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        Box(
            modifier = Modifier
                .width(185.dp)
                .background(displayBackgroundColor, RoundedCornerShape(12.dp))
                .border(borderWidth, borderColor, RoundedCornerShape(12.dp))
                .padding(horizontal = 26.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = score.toString(),
                fontSize = 72.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
    }
}

@Composable
fun InningsDisplay(innings: Int, maxInnings: Int) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = "Náběhy",
            fontSize = 16.sp,
            color = Color(0xFFB0BEC5),
            modifier = Modifier.padding(bottom = 4.dp)
        )
        Box(
            modifier = Modifier
                .width(80.dp)
                .background(Color(0xFF050C17), RoundedCornerShape(8.dp))
                .border(2.dp, Color(0xFF375A7F), RoundedCornerShape(8.dp))
                .padding(horizontal = 14.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = innings.toString(),
                fontSize = 34.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = if (innings >= maxInnings) Color(0xFFFF8A80) else Color(0xFFFFCA28)
            )
        }
    }
}

@Composable
fun SmallBottomDisplay(label: String, value: String, valueColor: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .background(Color(0xFF050C17), RoundedCornerShape(8.dp))
            .border(1.5.dp, Color(0xFF284B70), RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = "$label: ",
            fontSize = 13.sp,
            color = Color(0xFF90CAF9)
        )
        Text(
            text = value,
            fontSize = 17.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            color = valueColor
        )
    }
}

@Composable
fun RoundControlButton(
    text: String,
    containerColor: Color,
    fontSize: Int,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(containerColor = containerColor),
        border = BorderStroke(2.dp, Color.White.copy(alpha = 0.6f)),
        contentPadding = PaddingValues(0.dp),
        modifier = Modifier.size(60.dp)
    ) {
        Text(
            text = text,
            fontSize = fontSize.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 1
        )
    }
}
