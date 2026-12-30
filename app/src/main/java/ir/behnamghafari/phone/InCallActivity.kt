package ir.behnamghafari.phone

import android.os.Bundle
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val callBg = Color(0xFF101A22)
private val callSurface = Color(0xFF263B49)
private val callGreen = Color(0xFF176B50)
private val callRed = Color(0xFFE34D59)

class InCallActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        useEnglishUi = resources.configuration.locales[0].language.lowercase() != "fa"
        if (android.os.Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides if (useEnglishUi) LayoutDirection.Ltr else LayoutDirection.Rtl) {
            MaterialTheme(colorScheme = darkColorScheme(primary = callGreen, background = callBg, surface = Color(0xFF1D2A34))) {
                InCallScreen(onClose = { finish() })
            }
            }
        }
    }
}

@Composable
private fun InCallScreen(onClose: () -> Unit) {
    val state = InCallController.uiState
    val context = LocalContext.current
    val recordingPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) CallRecordingManager.start(context, state.number, state.displayName)
    }
    var seconds by remember(state.connectedAt) { mutableIntStateOf(0) }
    var showKeypad by remember { mutableStateOf(false) }
    LaunchedEffect(state.connectedAt, state.ended) {
        while (!state.ended && state.connectedAt > 0L) {
            seconds = ((System.currentTimeMillis() - state.connectedAt) / 1000L).toInt().coerceAtLeast(0)
            delay(1000)
        }
    }
    val callStatus = when (state.state) {
        android.telecom.Call.STATE_RINGING -> uiText("تماس ورودی")
        android.telecom.Call.STATE_DIALING, android.telecom.Call.STATE_CONNECTING -> uiText("در حال تماس…")
        android.telecom.Call.STATE_ACTIVE -> uiText("در حال مکالمه")
        android.telecom.Call.STATE_HOLDING -> uiText("در انتظار")
        android.telecom.Call.STATE_DISCONNECTED -> uiText("تماس پایان یافت")
        else -> if (state.ended) uiText("تماس پایان یافت") else uiText("در حال اتصال…")
    }
    val display = state.displayName.ifBlank { state.number.toEnglishDigits().ifBlank { uiText("شماره ناشناس") } }

    Column(
        Modifier.fillMaxSize().background(callBg).padding(horizontal = 24.dp, vertical = 26.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(20.dp))
        Box(Modifier.size(88.dp).background(callSurface, CircleShape), contentAlignment = Alignment.Center) {
            Text(display.firstOrNull()?.toString() ?: uiText("؟"), color = Color.White, fontSize = 38.sp, fontWeight = FontWeight.Light)
        }
        Spacer(Modifier.height(16.dp))
        Text(display, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        if (state.displayName.isNotBlank() && state.number.isNotBlank()) {
            Spacer(Modifier.height(5.dp))
            Text(state.number.toEnglishDigits(), color = Color(0xFFB5C2CA), fontSize = 15.sp)
        }
        Spacer(Modifier.height(12.dp))
        if (state.isSpam && state.state == android.telecom.Call.STATE_RINGING) {
            Spacer(Modifier.height(10.dp))
            Surface(color = Color(0xFF6D252B), shape = MaterialTheme.shapes.medium) {
                Text(uiText("⚠ این شماره در فهرست تماس‌های مزاحم شماست"), Modifier.padding(horizontal = 14.dp, vertical = 9.dp), color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        Text(
            if (state.ended) uiText("تماس پایان یافت")
            else if (state.connectedAt > 0L) String.format(java.util.Locale.US, "%02d:%02d", seconds / 60, seconds % 60)
            else callStatus,
            color = Color(0xFFB5C2CA), fontSize = 15.sp
        )

        if (state.otherCalls.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            Text(uiText("تماس‌های دیگر"), color = Color(0xFFB5C2CA), fontSize = 12.sp)
            state.otherCalls.forEach { other ->
                TextButton(onClick = { InCallController.selectCall(other.key) }) {
                    val otherStatus = when (other.state) {
                        android.telecom.Call.STATE_RINGING -> uiText("تماس ورودی")
                        android.telecom.Call.STATE_HOLDING -> uiText("در انتظار")
                        else -> uiText("فعال")
                    }
                    Text("↔  ${other.displayName.ifBlank { other.number.toEnglishDigits().ifBlank { uiText("تماس دیگر") } }}  ·  $otherStatus",
                        color = Color.White)
                }
            }
        }

        Spacer(Modifier.weight(1f))
        if (state.state == android.telecom.Call.STATE_RINGING && !state.ended) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                CallAction(uiText("پاسخ"), callGreen, Icons.Default.Call, InCallController::answer)
                CallAction(uiText("رد کردن"), callRed, Icons.Default.CallEnd, InCallController::reject)
            }
        } else if (!state.ended && state.state != android.telecom.Call.STATE_DISCONNECTED) {
            if (state.state == android.telecom.Call.STATE_ACTIVE || state.state == android.telecom.Call.STATE_HOLDING) {
                FilledTonalButton(
                    onClick = {
                        if (CallRecordingManager.isRecording) CallRecordingManager.stop(context)
                        else if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                            CallRecordingManager.start(context, state.number, state.displayName)
                        } else recordingPermission.launch(Manifest.permission.RECORD_AUDIO)
                    },
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = if (CallRecordingManager.isRecording) Color(0xFF5A252B) else callSurface,
                        contentColor = Color.White
                    )
                ) {
                    Icon(if (CallRecordingManager.isRecording) Icons.Default.Stop else Icons.Default.FiberManualRecord, null, tint = Color(0xFFFF7777))
                    Spacer(Modifier.width(8.dp))
                    Text(if (CallRecordingManager.isRecording) uiText("توقف ضبط") else uiText("ضبط تماس"))
                }
                Text(uiText("فقط صدای میکروفون ضبط می‌شود؛ صدای طرف مقابل تضمین‌شده نیست. بلندگو ممکن است کمک کند."),
                    color = Color(0xFFB5C2CA), fontSize = 10.sp, textAlign = TextAlign.Center)
                if (CallRecordingManager.errorMessage.isNotBlank()) {
                    Text(CallRecordingManager.errorMessage, color = callRed, fontSize = 11.sp, textAlign = TextAlign.Center)
                }
                Spacer(Modifier.height(8.dp))
            }
            if (showKeypad) {
                InCallKeypad(onDigit = InCallController::playDtmf)
                Spacer(Modifier.height(12.dp))
                TextButton(onClick = { showKeypad = false; InCallController.stopDtmf() }) {
                    Text(uiText("بستن صفحه‌کلید"), color = Color.White)
                }
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    ToggleAction(uiText("بی‌صدا"), state.isMuted, Icons.Default.MicOff, Icons.Default.Mic, InCallController::toggleMute)
                    ToggleAction(uiText("بلندگو"), state.audioRoute == android.telecom.CallAudioState.ROUTE_SPEAKER,
                        Icons.Default.VolumeUp, Icons.Default.VolumeUp, InCallController::toggleSpeaker)
                    ToggleAction(uiText("صفحه‌کلید"), false, Icons.Default.Call, Icons.Default.Call, action = { showKeypad = true })
                    ToggleAction(uiText("انتظار"), state.state == android.telecom.Call.STATE_HOLDING,
                        Icons.Default.PlayArrow, Icons.Default.Pause, InCallController::toggleHold, enabled = state.canHold)
                }
            }
            Spacer(Modifier.height(26.dp))
            CallAction(uiText("پایان تماس"), callRed, Icons.Default.CallEnd, InCallController::hangUp)
        } else {
            Button(onClick = onClose, colors = ButtonDefaults.buttonColors(containerColor = callSurface)) {
                Text(uiText("بازگشت"))
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun InCallKeypad(onDigit: (Char) -> Unit) {
    val rows = listOf("123", "456", "789", "*0#")
    val scope = rememberCoroutineScope()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                row.forEach { digit ->
                    FilledTonalButton(
                        onClick = {
                            onDigit(digit)
                            scope.launch { delay(180); InCallController.stopDtmf() }
                        },
                        modifier = Modifier.size(66.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.filledTonalButtonColors(containerColor = callSurface, contentColor = Color.White),
                        contentPadding = PaddingValues(0.dp)
                    ) { Text(digit.toString(), fontSize = 23.sp) }
                }
            }
        }
    }
}

@Composable
private fun CallAction(label: String, color: Color, icon: androidx.compose.ui.graphics.vector.ImageVector, action: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Button(onClick = action, modifier = Modifier.size(68.dp), shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = color), contentPadding = PaddingValues(0.dp)) {
            Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(29.dp))
        }
        Spacer(Modifier.height(7.dp))
        Text(label, color = Color.White, fontSize = 13.sp)
    }
}

@Composable
private fun ToggleAction(
    label: String,
    selected: Boolean,
    selectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    unselectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    action: () -> Unit,
    enabled: Boolean = true
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        FilledTonalButton(onClick = action, enabled = enabled, modifier = Modifier.size(58.dp), shape = CircleShape,
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = if (selected) callGreen else callSurface,
                contentColor = Color.White,
                disabledContainerColor = Color(0xFF202C34),
                disabledContentColor = Color(0xFF71808A)
            ), contentPadding = PaddingValues(0.dp)) {
            Icon(if (selected) selectedIcon else unselectedIcon, contentDescription = label, modifier = Modifier.size(23.dp))
        }
        Spacer(Modifier.height(6.dp))
        Text(label, color = if (enabled) Color.White else Color(0xFF71808A), fontSize = 11.sp)
    }
}
