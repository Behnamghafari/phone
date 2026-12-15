package ir.behnamghafari.phone

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import org.json.JSONArray
import org.json.JSONObject

data class CallReminder(val id: Long, val number: String, val displayName: String, val triggerAt: Long)

object CallReminderStore {
    private const val PREFS = "phone_call_reminders"
    private const val KEY = "items"
    private const val CHANNEL_ID = "call_reminders"

    fun read(context: Context): List<CallReminder> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "[]") ?: "[]"
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).map { i ->
                val item = array.getJSONObject(i)
                CallReminder(item.getLong("id"), item.getString("number"), item.optString("name"), item.getLong("at"))
            }.filter { it.triggerAt > System.currentTimeMillis() }.sortedBy { it.triggerAt }
        }.getOrDefault(emptyList())
    }

    fun schedule(context: Context, number: String, name: String, triggerAt: Long) {
        val id = (number + ":" + triggerAt).hashCode().toLong() and 0xffffffffL
        save(context, read(context).filterNot { it.id == id } + CallReminder(id, number, name, triggerAt))
        val intent = Intent(context, CallReminderReceiver::class.java).apply {
            action = "ir.behnamghafari.phone.CALL_REMINDER"; data = Uri.parse("phone-reminder://$id")
            putExtra("reminder_id", id); putExtra("number", number); putExtra("name", name)
        }
        val pending = PendingIntent.getBroadcast(context, id.toInt(), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
    }

    fun cancel(context: Context, id: Long) {
        val intent = Intent(context, CallReminderReceiver::class.java).apply {
            action = "ir.behnamghafari.phone.CALL_REMINDER"; data = Uri.parse("phone-reminder://$id")
        }
        PendingIntent.getBroadcast(context, id.toInt(), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE).also {
            (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(it); it.cancel()
        }
        save(context, read(context).filterNot { it.id == id })
    }

    fun remove(context: Context, id: Long) = save(context, read(context).filterNot { it.id == id })
    fun restore(context: Context) { read(context).forEach { schedule(context, it.number, it.displayName, it.triggerAt) } }

    private fun save(context: Context, items: List<CallReminder>) {
        val array = JSONArray()
        items.forEach { array.put(JSONObject().put("id", it.id).put("number", it.number).put("name", it.displayName).put("at", it.triggerAt)) }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, array.toString()).apply()
    }

    fun showNotification(context: Context, id: Long, number: String, name: String) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) manager.createNotificationChannel(NotificationChannel(CHANNEL_ID, "یادآوری تماس", NotificationManager.IMPORTANCE_HIGH))
        val dialIntent = Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", number, null), context, MainActivity::class.java)
        val content = PendingIntent.getActivity(context, id.toInt(), dialIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID).setSmallIcon(android.R.drawable.ic_menu_call)
            .setContentTitle("زمان تماس رسیده").setContentText("با ${name.ifBlank { number }} تماس بگیر")
            .setContentIntent(content).setAutoCancel(true).setPriority(NotificationCompat.PRIORITY_HIGH).build()
        runCatching { manager.notify(id.toInt(), notification) }
    }
}

class CallReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra("reminder_id", -1L)
        val number = intent.getStringExtra("number").orEmpty()
        if (id >= 0 && number.isNotBlank()) {
            CallReminderStore.showNotification(context, id, number, intent.getStringExtra("name").orEmpty())
            CallReminderStore.remove(context, id)
        }
    }
}

class CallReminderBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) CallReminderStore.restore(context)
    }
}
