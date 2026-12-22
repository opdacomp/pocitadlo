package com.danopat.kulecnik

import android.content.Context
import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

enum class RateConfigStep {
    NONE,
    PASSWORD,
    EDIT_RATE
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE

        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color(0xFF0A192F)
                ) {
                    KulecnikApp()
                }
            }
        }
    }
}

@Composable
fun KulecnikApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("kulecnik_prefs", Context.MODE_PRIVATE) }

    var score1 by remember { mutableIntStateOf(0) }
    var score2 by remember { mutableIntStateOf(0) }
    var innings by remember { mutableIntStateOf(1) }
    var activePlayer by remember { mutableIntStateOf(1) }
    var isMinusMode by remember { mutableStateOf(false) }

    var elapsedHalfSeconds by remember { mutableLongStateOf(0L) }
    var hourlyRate by remember { mutableIntStateOf(prefs.getInt("hourly_rate", 100)) }
    var tempRate by remember { mutableIntStateOf(hourlyRate) }
    var rateConfigStep by remember { mutableStateOf(RateConfigStep.NONE) }
    var passwordInput by remember { mutableStateOf(listOf<Int>()) }

    // Časovač tiká každých 0,5 sekundy (500 ms) pro přesné blikání dvojtečky
    LaunchedEffect(Unit) {
        while (true) {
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
    val currentPrice = ((elapsedSeconds / 3600.0) * hourlyRate).roundToInt()

    fun handleNumberButtonClick(value: Int) {
        when (rateConfigStep) {
            RateConfigStep.PASSWORD -> {
                val expected = listOf(20, 10, 2, 1)
                val nextInput = passwordInput + value
                if (expected.take(nextInput.size) == nextInput) {
                    passwordInput = nextInput
                    if (passwordInput.size == expected.size) {
                        tempRate = hourlyRate
                        rateConfigStep = RateConfigStep.EDIT_RATE
                        passwordInput = emptyList()
                    }
                } else {
                    passwordInput = emptyList()
                    rateConfigStep = RateConfigStep.NONE
                }
            }

            RateConfigStep.EDIT_RATE -> {
                val delta = if (isMinusMode) -value else value
                tempRate = (tempRate + delta).coerceIn(0, 9999)
                if (isMinusMode) {
                    isMinusMode = false
                }
            }

            RateConfigStep.NONE -> {
                val delta = if (isMinusMode) -value else value
                if (activePlayer == 1) {
                    score1 = (score1 + delta).coerceIn(0, 999)
                } else {
                    score2 = (score2 + delta).coerceIn(0, 999)
                }
                if (isMinusMode) {
                    isMinusMode = false
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "Kulečník",
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = "created by Dan Opat",
                fontSize = 12.sp,
                color = Color(0xFF90CAF9)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            PlayerDisplay(
                label = "Hráč 1",
                score = score1,
                isActive = activePlayer == 1
            )

            InningsDisplay(innings = innings)

            PlayerDisplay(
                label = "Hráč 2",
                score = score2,
                isActive = activePlayer == 2
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            RoundControlButton(
                text = "Hráč",
                containerColor = Color(0xFF1565C0),
                fontSize = 16
            ) {
                if (rateConfigStep == RateConfigStep.NONE) {
                    if (activePlayer == 1) {
                        activePlayer = 2
                    } else {
                        activePlayer = 1
                        if (innings < 99) {
                            innings += 1
                        }
                    }
                }
            }

            val values = listOf(1, 2, 10, 20)
            values.forEach { value ->
                val showMinus = isMinusMode && rateConfigStep != RateConfigStep.PASSWORD
                val label = if (showMinus) "-$value" else "$value"
                RoundControlButton(
                    text = label,
                    containerColor = when {
                        rateConfigStep == RateConfigStep.PASSWORD -> Color(0xFF6A1B9A)
                        showMinus -> Color(0xFFD32F2F)
                        else -> Color(0xFF2E7D32)
                    },
                    fontSize = 20
                ) {
                    handleNumberButtonClick(value)
                }
            }

            RoundControlButton(
                text = "−",
                containerColor = if (isMinusMode) Color(0xFFFFA000) else Color(0xFF37474F),
                fontSize = 26
            ) {
                if (rateConfigStep != RateConfigStep.PASSWORD) {
                    isMinusMode = !isMinusMode
                }
            }

            RoundControlButton(
                text = "000",
                containerColor = Color(0xFF1C1C1C),
                fontSize = 18
            ) {
                score1 = 0
                score2 = 0
                innings = 1
                activePlayer = 1
                elapsedHalfSeconds = 0L
                isMinusMode = false
                rateConfigStep = RateConfigStep.NONE
                passwordInput = emptyList()
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SmallBottomDisplay(
                label = "Čas",
                value = formattedTime,
                valueColor = Color(0xFF4FC3F7)
            )

            // Středová sekce: Nastavení sazby + tlačítka - a + při úpravě
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (rateConfigStep == RateConfigStep.EDIT_RATE) {
                    RateStepButton(
                        text = "−",
                        containerColor = Color(0xFFD32F2F)
                    ) {
                        tempRate = (tempRate - 1).coerceIn(0, 9999)
                    }
                }

                val rateButtonText = when (rateConfigStep) {
                    RateConfigStep.NONE -> "Sazba: $hourlyRate Kč/h"
                    RateConfigStep.PASSWORD -> "Heslo (${passwordInput.size}/4)"
                    RateConfigStep.EDIT_RATE -> "Uložit: $tempRate Kč/h"
                }
                val rateButtonColor = when (rateConfigStep) {
                    RateConfigStep.NONE -> Color(0xFF1E3A5F)
                    RateConfigStep.PASSWORD -> Color(0xFF6A1B9A)
                    RateConfigStep.EDIT_RATE -> Color(0xFFE65100)
                }

                Button(
                    onClick = {
                        when (rateConfigStep) {
                            RateConfigStep.NONE -> {
                                passwordInput = emptyList()
                                isMinusMode = false
                                rateConfigStep = RateConfigStep.PASSWORD
                            }
                            RateConfigStep.PASSWORD -> {
                                passwordInput = emptyList()
Při použití kódu buďte obezřetní.
rateConfigStep = RateConfigStep.NONE
}
RateConfigStep.EDIT_RATE -> {
hourlyRate = tempRate
prefs.edit().putInt("hourly_rate", hourlyRate).apply()
isMinusMode = false
rateConfigStep = RateConfigStep.NONE
}
}
},
shape = RoundedCornerShape(10.dp),
colors = ButtonDefaults.buttonColors(containerColor = rateButtonColor),
border = BorderStroke(1.5.dp, Color(0xFF64B5F6)),
contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
) {
Text(
text = rateButtonText,
fontSize = 15.sp,
fontWeight = FontWeight.Bold,
color = Color.White
)
}
if (rateConfigStep == RateConfigStep.EDIT_RATE) {
RateStepButton(
text = "+",
containerColor = Color(0xFF2E7D32)
) {
tempRate = (tempRate + 1).coerceIn(0, 9999)
}
}
}
SmallBottomDisplay(
label = "Cena",
value = "$currentPrice Kč",
valueColor = Color(0xFF81C784)
)
}
}
}
@Composable
fun RateStepButton(
text: String,
containerColor: Color,
onClick: () -> Unit
) {
Button(
onClick = onClick,
shape = RoundedCornerShape(10.dp),
colors = ButtonDefaults.buttonColors(containerColor = containerColor),
border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.7f)),
contentPadding = PaddingValues(0.dp),
modifier = Modifier.size(38.dp)
) {
Text(
text = text,
fontSize = 20.sp,
fontWeight = FontWeight.Bold,
color = Color.White
)
}
}
@Composable
fun PlayerDisplay(label: String, score: Int, isActive: Boolean) {
val borderColor = if (isActive) Color(0xFFFFD54F) else Color(0xFF1E4976)
val borderWidth = if (isActive) 3.dp else 2.dp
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
.background(Color(0xFF050C17), RoundedCornerShape(10.dp))
.border(borderWidth, borderColor, RoundedCornerShape(10.dp))
.padding(horizontal = 20.dp, vertical = 6.dp),
contentAlignment = Alignment.Center
) {
Text(
text = score.toString().padStart(3, '0'),
fontSize = 54.sp,
fontFamily = FontFamily.Monospace,
fontWeight = FontWeight.Bold,
color = if (isActive) Color(0xFF00E676) else Color(0xFF4CAF50)
)
}
}
}
@Composable
fun InningsDisplay(innings: Int) {
Column(horizontalAlignment = Alignment.CenterHorizontally) {
Text(
text = "Náběhy",
fontSize = 16.sp,
color = Color(0xFFB0BEC5),
modifier = Modifier.padding(bottom = 4.dp)
)
Box(
modifier = Modifier
.background(Color(0xFF050C17), RoundedCornerShape(8.dp))
.border(2.dp, Color(0xFF375A7F), RoundedCornerShape(8.dp))
.padding(horizontal = 14.dp, vertical = 6.dp),
contentAlignment = Alignment.Center
) {
Text(
text = innings.toString().padStart(2, '0'),
fontSize = 34.sp,
fontFamily = FontFamily.Monospace,
fontWeight = FontWeight.Bold,
color = Color(0xFFFFCA28)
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
.padding(horizontal = 12.dp, vertical = 4.dp)
) {
Text(
text = "$label: ",
fontSize = 14.sp,
color = Color(0xFF90CAF9)
)
Text(
text = value,
fontSize = 18.sp,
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
modifier = Modifier.size(64.dp)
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

### Přehled provedených úprav
* **Blikající dvojtečka (0,5 s):** Časovač běží s krokem 500 ms (`0,5 s` svítí `:`, `0,5 s` je mezera). Díky neproporcionálnímu písmu (`FontFamily.Monospace`) číslice hodin a minut při blikání neposkakují.
* **Tlačítka `−` a `+` u sazby:** Po zadání hesla (`20` → `10` → `2` → `1`) se po stranách tlačítka **`Uložit: ... Kč/h`** objeví červené tlačítko **`−`** a zelené tlačítko **`+`**, kterými lze sazbu upravovat po 1 Kč/h (kromě rychlých skoků přes hlavní kulatá tlačítka `1`, `2`, `10`, `20`).

<FollowUp>
Chceš při nastavování sazby nastavit jiný krok pro tlačítka **`+` a `−`** (např. po **5 Kč** nebo **10 Kč** místo po 1 Kč)?
</FollowUp>
Odpovědi od umělé inteligence můžou obsahovat chyby. Další informace
package com.danopat.kulecnik

import android.content.Context
import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

enum class RateConfigStep {
    NONE,
    PASSWORD,
    EDIT_RATE
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE

        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color(0xFF0A192F)
                ) {
                    KulecnikApp()
                }
            }
        }
    }
}

@Composable
fun KulecnikApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("kulecnik_prefs", Context.MODE_PRIVATE) }

    var score1 by remember { mutableIntStateOf(0) }
    var score2 by remember { mutableIntStateOf(0) }
    var innings by remember { mutableIntStateOf(1) }
    var activePlayer by remember { mutableIntStateOf(1) }
    var isMinusMode by remember { mutableStateOf(false) }

    var elapsedHalfSeconds by remember { mutableLongStateOf(0L) }
    var hourlyRate by remember { mutableIntStateOf(prefs.getInt("hourly_rate", 100)) }
    var tempRate by remember { mutableIntStateOf(hourlyRate) }
    var rateConfigStep by remember { mutableStateOf(RateConfigStep.NONE) }
    var passwordInput by remember { mutableStateOf(listOf<Int>()) }

    // Časovač tiká každých 0,5 sekundy (500 ms) pro přesné blikání dvojtečky
    LaunchedEffect(Unit) {
        while (true) {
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
    val currentPrice = ((elapsedSeconds / 3600.0) * hourlyRate).roundToInt()

    fun handleNumberButtonClick(value: Int) {
        when (rateConfigStep) {
            RateConfigStep.PASSWORD -> {
                val expected = listOf(20, 10, 2, 1)
                val nextInput = passwordInput + value
                if (expected.take(nextInput.size) == nextInput) {
                    passwordInput = nextInput
                    if (passwordInput.size == expected.size) {
                        tempRate = hourlyRate
                        rateConfigStep = RateConfigStep.EDIT_RATE
                        passwordInput = emptyList()
                    }
                } else {
                    passwordInput = emptyList()
                    rateConfigStep = RateConfigStep.NONE
                }
            }

            RateConfigStep.EDIT_RATE -> {
                val delta = if (isMinusMode) -value else value
                tempRate = (tempRate + delta).coerceIn(0, 9999)
                if (isMinusMode) {
                    isMinusMode = false
                }
            }

            RateConfigStep.NONE -> {
                val delta = if (isMinusMode) -value else value
                if (activePlayer == 1) {
                    score1 = (score1 + delta).coerceIn(0, 999)
                } else {
                    score2 = (score2 + delta).coerceIn(0, 999)
                }
                if (isMinusMode) {
                    isMinusMode = false
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "Kulečník",
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = "created by Dan Opat",
                fontSize = 12.sp,
                color = Color(0xFF90CAF9)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            PlayerDisplay(
                label = "Hráč 1",
                score = score1,
                isActive = activePlayer == 1
            )

            InningsDisplay(innings = innings)

            PlayerDisplay(
                label = "Hráč 2",
                score = score2,
                isActive = activePlayer == 2
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            RoundControlButton(
                text = "Hráč",
                containerColor = Color(0xFF1565C0),
                fontSize = 16
            ) {
                if (rateConfigStep == RateConfigStep.NONE) {
                    if (activePlayer == 1) {
                        activePlayer = 2
                    } else {
                        activePlayer = 1
                        if (innings < 99) {
                            innings += 1
                        }
                    }
                }
            }

            val values = listOf(1, 2, 10, 20)
            values.forEach { value ->
                val showMinus = isMinusMode && rateConfigStep != RateConfigStep.PASSWORD
                val label = if (showMinus) "-$value" else "$value"
                RoundControlButton(
                    text = label,
                    containerColor = when {
                        rateConfigStep == RateConfigStep.PASSWORD -> Color(0xFF6A1B9A)
                        showMinus -> Color(0xFFD32F2F)
                        else -> Color(0xFF2E7D32)
                    },
                    fontSize = 20
                ) {
                    handleNumberButtonClick(value)
                }
            }

            RoundControlButton(
                text = "−",
                containerColor = if (isMinusMode) Color(0xFFFFA000) else Color(0xFF37474F),
                fontSize = 26
            ) {
                if (rateConfigStep != RateConfigStep.PASSWORD) {
                    isMinusMode = !isMinusMode
                }
            }

            RoundControlButton(
                text = "000",
                containerColor = Color(0xFF1C1C1C),
                fontSize = 18
            ) {
                score1 = 0
                score2 = 0
                innings = 1
                activePlayer = 1
                elapsedHalfSeconds = 0L
                isMinusMode = false
                rateConfigStep = RateConfigStep.NONE
                passwordInput = emptyList()
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SmallBottomDisplay(
                label = "Čas",
                value = formattedTime,
                valueColor = Color(0xFF4FC3F7)
            )

            // Středová sekce: Nastavení sazby + tlačítka - a + při úpravě
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (rateConfigStep == RateConfigStep.EDIT_RATE) {
                    RateStepButton(
                        text = "−",
                        containerColor = Color(0xFFD32F2F)
                    ) {
                        tempRate = (tempRate - 1).coerceIn(0, 9999)
                    }
                }

                val rateButtonText = when (rateConfigStep) {
                    RateConfigStep.NONE -> "Sazba: $hourlyRate Kč/h"
                    RateConfigStep.PASSWORD -> "Heslo (${passwordInput.size}/4)"
                    RateConfigStep.EDIT_RATE -> "Uložit: $tempRate Kč/h"
                }
                val rateButtonColor = when (rateConfigStep) {
                    RateConfigStep.NONE -> Color(0xFF1E3A5F)
                    RateConfigStep.PASSWORD -> Color(0xFF6A1B9A)
                    RateConfigStep.EDIT_RATE -> Color(0xFFE65100)
                }

                Button(
                    onClick = {
                        when (rateConfigStep) {
                            RateConfigStep.NONE -> {
                                passwordInput = emptyList()
                                isMinusMode = false
                                rateConfigStep = RateConfigStep.PASSWORD
                            }
                            RateConfigStep.PASSWORD -> {
                                passwordInput = emptyList()
rateConfigStep = RateConfigStep.NONE
}
RateConfigStep.EDIT_RATE -> {
hourlyRate = tempRate
prefs.edit().putInt("hourly_rate", hourlyRate).apply()
isMinusMode = false
rateConfigStep = RateConfigStep.NONE
}
}
},
shape = RoundedCornerShape(10.dp),
colors = ButtonDefaults.buttonColors(containerColor = rateButtonColor),
border = BorderStroke(1.5.dp, Color(0xFF64B5F6)),
contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
) {
Text(
text = rateButtonText,
fontSize = 15.sp,
fontWeight = FontWeight.Bold,
color = Color.White
)
}
if (rateConfigStep == RateConfigStep.EDIT_RATE) {
RateStepButton(
text = "+",
containerColor = Color(0xFF2E7D32)
) {
tempRate = (tempRate + 1).coerceIn(0, 9999)
}
}
}
SmallBottomDisplay(
label = "Cena",
value = "$currentPrice Kč",
valueColor = Color(0xFF81C784)
)
}
}
}
@Composable
fun RateStepButton(
text: String,
containerColor: Color,
onClick: () -> Unit
) {
Button(
onClick = onClick,
shape = RoundedCornerShape(10.dp),
colors = ButtonDefaults.buttonColors(containerColor = containerColor),
border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.7f)),
contentPadding = PaddingValues(0.dp),
modifier = Modifier.size(38.dp)
) {
Text(
text = text,
fontSize = 20.sp,
fontWeight = FontWeight.Bold,
color = Color.White
)
}
}
@Composable
fun PlayerDisplay(label: String, score: Int, isActive: Boolean) {
val borderColor = if (isActive) Color(0xFFFFD54F) else Color(0xFF1E4976)
val borderWidth = if (isActive) 3.dp else 2.dp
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
.background(Color(0xFF050C17), RoundedCornerShape(10.dp))
.border(borderWidth, borderColor, RoundedCornerShape(10.dp))
.padding(horizontal = 20.dp, vertical = 6.dp),
contentAlignment = Alignment.Center
) {
Text(
text = score.toString().padStart(3, '0'),
fontSize = 54.sp,
fontFamily = FontFamily.Monospace,
fontWeight = FontWeight.Bold,
color = if (isActive) Color(0xFF00E676) else Color(0xFF4CAF50)
)
}
}
}
@Composable
fun InningsDisplay(innings: Int) {
Column(horizontalAlignment = Alignment.CenterHorizontally) {
Text(
text = "Náběhy",
fontSize = 16.sp,
color = Color(0xFFB0BEC5),
modifier = Modifier.padding(bottom = 4.dp)
)
Box(
modifier = Modifier
.background(Color(0xFF050C17), RoundedCornerShape(8.dp))
.border(2.dp, Color(0xFF375A7F), RoundedCornerShape(8.dp))
.padding(horizontal = 14.dp, vertical = 6.dp),
contentAlignment = Alignment.Center
) {
Text(
text = innings.toString().padStart(2, '0'),
fontSize = 34.sp,
fontFamily = FontFamily.Monospace,
fontWeight = FontWeight.Bold,
color = Color(0xFFFFCA28)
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
.padding(horizontal = 12.dp, vertical = 4.dp)
) {
Text(
text = "$label: ",
fontSize = 14.sp,
color = Color(0xFF90CAF9)
)
Text(
text = value,
fontSize = 18.sp,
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
modifier = Modifier.size(64.dp)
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
