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
import com.evertrail.mindbuddy.domain.ReminderSchedule
import com.evertrail.mindbuddy.domain.nextReminderOccurrence
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Local per-weekday reminder only — no push campaigns, no OneSignal.
 *
 * Exact shape from the original: settings {remind_at "HH:MM", days Mon-first
 * 0..6}, one weekly-repeating trigger per selected weekday. Here each weekday
 * gets its own alarm that re-arms for the following week when it fires, and
 * [BootReceiver] reschedules after reboot. Legacy single-hour installs migrate
 * to all seven days at that hour.
 *
 * Wiring note for coordinator: AppViewModel.saveSettings / profile settings UI
 * (other lanes) should call [scheduleWeekly] with Settings.reminderSchedule;
 * [scheduleDaily] remains as an all-days wrapper so existing wiring keeps working.
 */
object Reminders {
    private const val REQUEST_CODE_BASE = 420 // + weekday Mon-first 0..6
    private const val LEGACY_REQUEST_CODE = 42
    const val CHANNEL_ID = "daily_reminder"
    const val PREF_HOUR = "reminder_hour"
    const val PREF_ENABLED = "reminder_enabled"
    const val PREF_TIME = "reminder_time"
    const val PREF_DAYS = "reminder_days"

    /** Schedule one weekly trigger per selected weekday (Mon=0..Sun=6). */
    fun scheduleWeekly(context: Context, schedule: ReminderSchedule) {
        if (schedule.days.isEmpty()) {
            cancelWeekly(context)
            return
        }
        context.getSharedPreferences("reminders", Context.MODE_PRIVATE).edit()
            .putBoolean(PREF_ENABLED, true)
            .putInt(PREF_HOUR, schedule.hour) // legacy mirror
            .putString(PREF_TIME, schedule.timeString)
            .putString(PREF_DAYS, schedule.daysCsv)
            .apply()
        cancelAlarms(context)
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val now = LocalDateTime.now()
        schedule.days.filter { it in 0..6 }.forEach { day ->
            val trigger = nextReminderOccurrence(day, schedule.hour, schedule.minute, now)
                .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            // Exact when the OS allows it (original used exact weekly
            // triggers); inexact fallback rather than no reminder.
            val canExact = Build.VERSION.SDK_INT < 31 ||
                alarm.canScheduleExactAlarms()
            if (canExact) {
                alarm.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP, trigger, pendingIntent(context, day),
                )
            } else {
                alarm.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP, trigger, pendingIntent(context, day),
                )
            }
        }
    }

    fun scheduleWeekly(context: Context, hour: Int, minute: Int, daysMonFirst: Set<Int>) =
        scheduleWeekly(context, ReminderSchedule(hour, minute, daysMonFirst))

    /** Legacy wrapper: daily at [hour] on the hour, all seven days. */
    fun scheduleDaily(context: Context, hour: Int) =
        scheduleWeekly(context, ReminderSchedule(hour, 0, (0..6).toSet()))

    fun cancelWeekly(context: Context) {
        context.getSharedPreferences("reminders", Context.MODE_PRIVATE).edit()
            .putBoolean(PREF_ENABLED, false).apply()
        cancelAlarms(context)
    }

    fun cancelDaily(context: Context) = cancelWeekly(context)

    private fun cancelAlarms(context: Context) {
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        (0..6).forEach { day -> alarm.cancel(pendingIntent(context, day)) }
        alarm.cancel(
            PendingIntent.getBroadcast(
                context, LEGACY_REQUEST_CODE,
                Intent(context, ReminderReceiver::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            ),
        )
    }

    /** Stored schedule, migrating a legacy single-hour setting to all days. */
    fun storedSchedule(context: Context): ReminderSchedule {
        val prefs = context.getSharedPreferences("reminders", Context.MODE_PRIVATE)
        return ReminderSchedule.parse(
            time = prefs.getString(PREF_TIME, null),
            daysCsv = prefs.getString(PREF_DAYS, null),
            legacyHour = prefs.getInt(PREF_HOUR, 9),
        )
    }

    fun rescheduleIfEnabled(context: Context) {
        val prefs = context.getSharedPreferences("reminders", Context.MODE_PRIVATE)
        if (prefs.getBoolean(PREF_ENABLED, false)) {
            scheduleWeekly(context, storedSchedule(context))
        }
    }

    private fun pendingIntent(context: Context, dayMonFirst: Int): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java)
            .putExtra("weekday", dayMonFirst)
        return PendingIntent.getBroadcast(
            context, REQUEST_CODE_BASE + dayMonFirst, intent,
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
        // Re-arm every selected weekday for its next weekly occurrence.
        Reminders.rescheduleIfEnabled(context)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_TIMEZONE_CHANGED ||
            intent.action == Intent.ACTION_TIME_CHANGED ||
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            Reminders.rescheduleIfEnabled(context)
        }
    }
}
