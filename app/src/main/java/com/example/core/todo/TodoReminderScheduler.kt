package com.example.core.todo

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
import com.example.MainActivity
import com.example.R
import com.example.core.recall.RecallReminderScheduler
import com.example.core.recall.RecallScheduler
import java.util.Calendar

private const val TODO_CHANNEL_ID = "navin_todo_reminders"
private const val EXTRA_TODO_ID = "extra_todo_id"
private const val EXTRA_TODO_TITLE = "extra_todo_title"
private const val EXTRA_TODO_SUBJECT = "extra_todo_subject"

/**
 * Play-policy friendly local reminder scheduler for Todo items with a reminderTime ("HH:mm").
 * Uses AlarmManager.setAndAllowWhileIdle without requiring SCHEDULE_EXACT_ALARM.
 */
object TodoReminderScheduler {

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val channel = NotificationChannel(
                TODO_CHANNEL_ID,
                "Task & Study Reminders",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Scheduled reminders for Navin App To-Do targets."
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun schedule(context: Context, item: TodoItemEntity) {
        if (item.isCompleted || item.reminderTime.isBlank()) {
            cancel(context, item.id)
            return
        }
        val parts = item.reminderTime.trim().split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: return
        val minute = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
        if (!RecallReminderScheduler.hasNotificationPermission(context)) return

        ensureChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, TodoReminderReceiver::class.java).apply {
            putExtra(EXTRA_TODO_ID, item.id)
            putExtra(EXTRA_TODO_TITLE, item.title)
            putExtra(EXTRA_TODO_SUBJECT, item.subjectTag)
        }
        val reqCode = requestCodeFor(item.id)
        val pending = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cal = Calendar.getInstance().apply {
            timeInMillis = RecallScheduler.epochDayToMillis(
                if (item.dueDateEpochDay > 0L) item.dueDateEpochDay else RecallScheduler.todayEpochDay()
            )
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        runCatching {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pending)
        }
    }

    fun cancel(context: Context, todoId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, TodoReminderReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            context,
            requestCodeFor(todoId),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pending)
    }

    private fun requestCodeFor(id: String): Int = 8000 + (id.hashCode() and 0x7FFF)
}

class TodoReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (!RecallReminderScheduler.hasNotificationPermission(context)) return
        TodoReminderScheduler.ensureChannel(context)
        val todoId = intent?.getStringExtra(EXTRA_TODO_ID).orEmpty()
        val title = intent?.getStringExtra(EXTRA_TODO_TITLE).orEmpty().ifBlank { "Study Task Reminder" }
        val subject = intent?.getStringExtra(EXTRA_TODO_SUBJECT).orEmpty().ifBlank { "Navin App" }

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPending = PendingIntent.getActivity(
            context,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, TODO_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("ટાસ્ક રિમાઇન્ડર • $subject")
            .setContentText(title)
            .setContentIntent(contentPending)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        NotificationManagerCompat.from(context).notify(8000 + (todoId.hashCode() and 0x7FFF), notification)
    }
}
