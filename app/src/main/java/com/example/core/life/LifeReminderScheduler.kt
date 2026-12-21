package com.example.core.life

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.R
import com.example.core.recall.RecallReminderScheduler
import com.example.core.recall.RecallScheduler
import java.util.Calendar

/**
 * Play-policy compliant AlarmManager reminder scheduler for Life OS calendar events,
 * bills, vehicle Insurance/PUC renewals, and birthdays.
 */
object LifeReminderScheduler {
    private const val CHANNEL_ID = "navin_life_reminders"
    private const val EXTRA_TITLE = "extra_title"
    private const val EXTRA_BODY = "extra_body"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                nm.createNotificationChannel(
                    NotificationChannel(
                        CHANNEL_ID,
                        "Life OS Reminders",
                        NotificationManager.IMPORTANCE_DEFAULT
                    ).apply {
                        description = "Birthdays, renewals, bills, and important dates"
                    }
                )
            }
        }
    }

    fun scheduleEvent(context: Context, event: LifeEventEntity) {
        if (!event.reminderEnabled) {
            cancel(context, event.id)
            return
        }
        val parts = event.reminderTime.trim().split(":")
        val h = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 8
        val m = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
        val cal = Calendar.getInstance().apply {
            timeInMillis = RecallScheduler.epochDayToMillis(event.epochDay)
            set(Calendar.HOUR_OF_DAY, h)
            set(Calendar.MINUTE, m)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= System.currentTimeMillis()) return

        val intent = Intent(context, LifeReminderReceiver::class.java).apply {
            putExtra(EXTRA_TITLE, event.title)
            putExtra(EXTRA_BODY, event.note.ifBlank { "Important date reminder • Navin App" })
        }
        val pending = PendingIntent.getBroadcast(
            context,
            event.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pending)
    }

    fun cancel(context: Context, eventId: String) {
        val pending = PendingIntent.getBroadcast(
            context,
            eventId.hashCode(),
            Intent(context, LifeReminderReceiver::class.java),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: return
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarm.cancel(pending)
    }

    internal fun showNow(context: Context, title: String, body: String) {
        if (!RecallReminderScheduler.hasNotificationPermission(context)) return
        ensureChannel(context)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()
        runCatching {
            NotificationManagerCompat.from(context).notify(title.hashCode(), notification)
        }
    }
}

class LifeReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra("extra_title") ?: "Navin App Reminder"
        val body = intent.getStringExtra("extra_body") ?: "Check your Life OS calendar today."
        LifeReminderScheduler.showNow(context, title, body)
    }
}
