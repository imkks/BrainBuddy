package com.evertrail.mindbuddy.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.evertrail.mindbuddy.MainActivity
import com.evertrail.mindbuddy.R
import java.util.Calendar

/** Local daily reminder only — no push campaigns, no OneSignal. */
object Reminders {
    private const val REQUEST_CODE = 42
    const val CHANNEL_ID = "daily_reminder"
    const val PREF_HOUR = "reminder_hour"
    const val PREF_ENABLED = "reminder_enabled"

    fun scheduleDaily(context: Context, hour: Int) {
        context.getSharedPreferences("reminders", Context.MODE_PRIVATE).edit()
            .putBoolean(PREF_ENABLED, true).putInt(PREF_HOUR, hour).apply()
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val trigger = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
        }.timeInMillis
        alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pendingIntent(context))
    }

    fun cancelDaily(context: Context) {
        context.getSharedPreferences("reminders", Context.MODE_PRIVATE).edit()
            .putBoolean(PREF_ENABLED, false).apply()
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarm.cancel(pendingIntent(context))
    }

    fun rescheduleIfEnabled(context: Context) {
        val prefs = context.getSharedPreferences("reminders", Context.MODE_PRIVATE)
        if (prefs.getBoolean(PREF_ENABLED, false)) {
            scheduleDaily(context, prefs.getInt(PREF_HOUR, 9))
        }
    }

    private fun pendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java)
        return PendingIntent.getBroadcast(
            context, REQUEST_CODE, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun showNotification(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Daily reminder", NotificationManager.IMPORTANCE_DEFAULT),
            )
        }
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("A small moment for your mind")
            .setContentText("Your daily practice is ready — mood check-in, affirmation and one small step.")
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        runCatching { manager.notify(1001, notification) }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Reminders.showNotification(context)
        Reminders.rescheduleIfEnabled(context)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            Reminders.rescheduleIfEnabled(context)
        }
    }
}
