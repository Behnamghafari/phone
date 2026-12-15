package ir.behnamghafari.phone

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class InCallActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (android.os.Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(
                primary = Color(0xFF176B50), background = Color(0xFF101A22), surface = Color(0xFF1D2A34)
            )) {
                InCallScreen(onClose = { finish() })
            }
        }
    }
}

@Composable
private fun InCallScreen(onClose: () -> Unit) {
    val state = InCallController.uiState
    var seconds by remember(state.connectedAt) { mutableIntStateOf(0) }
    LaunchedEffect(state.connectedAt, state.ended) {
        while (!state.ended && state.connectedAt > 0L) {
            seconds = ((System.currentTimeMillis() - state.connectedAt) / 1000L).toInt().coerceAtLeast(0)
            delay(1000)
        }
    }
    val callStatus = when (state.state) {
        android.telecom.Call.STATE_RINGING -> "تماس ورودی"
        android.telecom.Call.STATE_DIALING, android.telecom.Call.STATE_CONNECTING -> "در حال تماس…"
        android.telecom.Call.STATE_ACTIVE -> "در حال مکالمه"
        android.telecom.Call.STATE_HOLDING -> "در انتظار"
        android.telecom.Call.STATE_DISCONNECTED -> "تماس پایان یافت"
        else -> if (state.ended) "تماس پایان یافت" else "در حال اتصال…"
    }
    val display = state.displayName.ifBlank { state.number.ifBlank { "شماره ناشناس" } }
    Column(
        Modifier.fillMaxSize().background(Color(0xFF101A22)).padding(horizontal = 28.dp, vertical = 34.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(32.dp))
        Box(Modifier.size(104.dp).background(Color(0xFF263B49), CircleShape), contentAlignment = Alignment.Center) {
            Text(display.firstOrNull()?.toString() ?: "؟", color = Color.White, fontSize = 42.sp, fontWeight = FontWeight.Light)
        }
        Spacer(Modifier.height(24.dp))
        Text(display, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        if (state.displayName.isNotBlank() && state.number.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(state.number, color = Color(0xFFB5C2CA), fontSize = 16.sp)
        }
        Spacer(Modifier.height(16.dp))
        Text(if (state.ended) " " else if (state.connectedAt > 0L) String.format("%02d:%02d", seconds / 60, seconds % 60) else callStatus,
            color = Color(0xFFB5C2CA), fontSize = 15.sp)
        Spacer(Modifier.weight(1f))

        if (state.state == android.telecom.Call.STATE_RINGING && !state.ended) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                CallAction("رد تماس", Color(0xFF20B66A), Icons.Default.Call, InCallController::answer)
                CallAction("رد کردن", Color(0xFFE34D59), Icons.Default.CallEnd, InCallController::reject)
            }
        } else if (!state.ended && state.state != android.telecom.Call.STATE_DISCONNECTED) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                ToggleAction("بی‌صدا", state.isMuted, Icons.Default.MicOff, Icons.Default.Mic, InCallController::toggleMute)
                ToggleAction("بلندگو", state.audioRoute == android.telecom.CallAudioState.ROUTE_SPEAKER,
                    Icons.Default.VolumeUp, Icons.Default.VolumeUp, InCallController::toggleSpeaker)
                ToggleAction("انتظار", state.state == android.telecom.Call.STATE_HOLDING,
                    Icons.Default.PlayArrow, Icons.Default.Pause, InCallController::toggleHold)
            }
            Spacer(Modifier.height(34.dp))
            CallAction("پایان تماس", Color(0xFFE34D59), Icons.Default.CallEnd, InCallController::hangUp)
        } else {
            Button(onClick = onClose, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF263B49))) {
                Text("بازگشت")
            }
        }
        Spacer(Modifier.height(34.dp))
    }
}

@Composable
private fun CallAction(label: String, color: Color, icon: androidx.compose.ui.graphics.vector.ImageVector, action: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Button(onClick = action, modifier = Modifier.size(72.dp), shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = color), contentPadding = PaddingValues(0.dp)) {
            Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(30.dp))
        }
        Spacer(Modifier.height(8.dp))
        Text(label, color = Color.White, fontSize = 13.sp)
    }
}

@Composable
private fun ToggleAction(
    label: String,
    selected: Boolean,
    selectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    unselectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    action: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        FilledTonalButton(onClick = action, modifier = Modifier.size(62.dp), shape = CircleShape,
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = if (selected) Color(0xFF176B50) else Color(0xFF263B49),
                contentColor = Color.White
            ), contentPadding = PaddingValues(0.dp)) {
            Icon(if (selected) selectedIcon else unselectedIcon, contentDescription = label, modifier = Modifier.size(25.dp))
        }
        Spacer(Modifier.height(7.dp))
        Text(label, color = Color.White, fontSize = 12.sp)
    }
}
