package com.danopat.kulecnik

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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE

        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color(0xFF0F2E1C) // Tmavě zelené sukno
                ) {
                    KulecnikApp()
                }
            }
        }
    }
}

@Composable
fun KulecnikApp() {
    var score1 by remember { mutableIntStateOf(0) }
    var score2 by remember { mutableIntStateOf(0) }
    var innings by remember { mutableIntStateOf(1) }
    var activePlayer by remember { mutableIntStateOf(1) } // 1 nebo 2
    var isMinusMode by remember { mutableStateOf(false) }

    fun addPoints(amount: Int) {
        val delta = if (isMinusMode) -amount else amount
        if (activePlayer == 1) {
            score1 = (score1 + delta).coerceIn(0, 999)
        } else {
            score2 = (score2 + delta).coerceIn(0, 999)
        }
        // Mžikový přepínač: po stisku bodového tlačítka se vrátí zpět na kladné hodnoty
        if (isMinusMode) {
            isMinusMode = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Horní hlavička
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "Kulečník",
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = "created by Dan Opat",
                fontSize = 14.sp,
                color = Color(0xFFA5D6A7)
            )
        }

        // Střední část: Displeje (Hráč 1, Náběhy, Hráč 2)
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

        // Spodní lišta: Kulatá ovládací tlačítka
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Tlačítko Hráč
            RoundControlButton(
                text = "Hráč",
                containerColor = Color(0xFF1976D2),
                fontSize = 18
            ) {
                if (activePlayer == 1) {
                    activePlayer = 2
                } else {
                    activePlayer = 1
                    if (innings < 99) {
                        innings += 1
                    }
                }
            }

            // Bodová tlačítka 1, 2, 10, 20
            val values = listOf(1, 2, 10, 20)
            values.forEach { value ->
                val label = if (isMinusMode) "-$value" else "$value"
                RoundControlButton(
                    text = label,
                    containerColor = if (isMinusMode) Color(0xFFD32F2F) else Color(0xFF388E3C),
                    fontSize = 22
                ) {
                    addPoints(value)
                }
            }

            // Tlačítko mínus (mžikový přepínač)
            RoundControlButton(
                text = "−",
                containerColor = if (isMinusMode) Color(0xFFFFA000) else Color(0xFF455A64),
                fontSize = 28
            ) {
                isMinusMode = !isMinusMode
            }

            // Tlačítko 000 (Reset)
            RoundControlButton(
                text = "000",
                containerColor = Color(0xFF212121),
                fontSize = 20
            ) {
                score1 = 0
                score2 = 0
                innings = 1
                activePlayer = 1
                isMinusMode = false
            }
        }
    }
}

@Composable
fun PlayerDisplay(label: String, score: Int, isActive: Boolean) {
    val borderColor = if (isActive) Color(0xFFFFD54F) else Color(0xFF2E7D32)
    val borderWidth = if (isActive) 4.dp else 2.dp

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            fontSize = 22.sp,
            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
            color = if (isActive) Color(0xFFFFD54F) else Color.White,
            modifier = Modifier.padding(bottom = 6.dp)
        )
        Box(
            modifier = Modifier
                .background(Color(0xFF0A0A0A), RoundedCornerShape(12.dp))
                .border(borderWidth, borderColor, RoundedCornerShape(12.dp))
                .padding(horizontal = 24.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = score.toString().padStart(3, '0'),
                fontSize = 68.sp,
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
            fontSize = 18.sp,
            color = Color(0xFFB0BEC5),
            modifier = Modifier.padding(bottom = 6.dp)
        )
        Box(
            modifier = Modifier
                .background(Color(0xFF0A0A0A), RoundedCornerShape(10.dp))
                .border(2.dp, Color(0xFF546E7A), RoundedCornerShape(10.dp))
                .padding(horizontal = 18.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = innings.toString().padStart(2, '0'),
                fontSize = 42.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFFFCA28)
            )
        }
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
        modifier = Modifier.size(74.dp)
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
