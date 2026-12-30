package ir.behnamghafari.phone

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal enum class MessengerApp(
    val title: String,
    val packageName: String,
    val glyph: String,
    val tint: Color,
    val isIranian: Boolean
) {
    WHATSAPP("واتساپ", "com.whatsapp", "W", Color(0xFF25D366), false),
    TELEGRAM("تلگرام", "org.telegram.messenger", "➤", Color(0xFF29A9EB), false),
    SIGNAL("سیگنال", "org.thoughtcrime.securesms", "S", Color(0xFF3A76F0), false),
    MESSENGER("مسنجر", "com.facebook.orca", "M", Color(0xFF168AFF), false),
    VIBER("وایبر", "com.viber.voip", "V", Color(0xFF7360F2), false),
    DISCORD("دیسکورد", "com.discord", "D", Color(0xFF5865F2), false),
    LINE("لاین", "jp.naver.line.android", "L", Color(0xFF06C755), false),
    WECHAT("وی‌چت", "com.tencent.mm", "W", Color(0xFF07C160), false),
    SKYPE("اسکایپ", "com.skype.raider", "S", Color(0xFF00AFF0), false),
    IMO("ایمو", "com.imo.android", "i", Color(0xFF2E9BFF), false),
    BALE("بله", "ir.nasim", "ب", Color(0xFF36A5E8), true),
    EITAA("ایتا", "ir.eitaa.messenger", "ا", Color(0xFF29A9A1), true),
    RUBIKA("روبیکا", "app.rbmain.a", "ر", Color(0xFF9A69D8), true),
    SOROUSH("سروش‌پلاس", "mobi.mmdt.ottplus", "س", Color(0xFF4D9A73), true),
    IGAP("آی‌گپ", "ir.igap", "گ", Color(0xFF36B7A4), true),
    GAP("گپ", "ir.gap", "گ", Color(0xFF58A6E7), true);

    fun isInstalled(context: Context): Boolean =
        runCatching { context.packageManager.getPackageInfo(packageName, 0) }.isSuccess
}

@Composable
internal fun MessengerActions(number: String, onOpen: (String, MessengerApp) -> Unit) {
    val context = LocalContext.current
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        MessengerApp.entries.forEach { app ->
            val installed = app.isInstalled(context)
            Column(
                modifier = Modifier.width(64.dp).clip(RoundedCornerShape(14.dp))
                    .clickable { onOpen(number, app) }.padding(vertical = 7.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier.size(42.dp).background(
                        if (installed) app.tint.copy(alpha = 0.18f) else Color(0xFF303740),
                        CircleShape
                    ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(app.glyph, color = if (installed) app.tint else Color(0xFF737D89),
                        fontSize = 19.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(4.dp))
                Text(app.title, color = if (installed) Color(0xFFD8DDE5) else Color(0xFF89929E),
                    fontSize = 10.sp, maxLines = 1)
                if (!installed) Text("نصب نیست", color = Color(0xFF89929E), fontSize = 8.sp)
            }
        }
    }
}
