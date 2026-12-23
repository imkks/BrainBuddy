package com.evertrail.mindbuddy.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.evertrail.mindbuddy.MainActivity
import com.evertrail.mindbuddy.R
import com.evertrail.mindbuddy.data.AFFIRMATIONS
import com.evertrail.mindbuddy.data.MindBuddyDb
import com.evertrail.mindbuddy.domain.retentionStatus
import com.evertrail.mindbuddy.domain.dailyPick
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * Home-screen widget (UI3 Lane D): today's affirmation, the real streak
 * from the local database, and a one-tap mood check-in deep link.
 * Plain RemoteViews — no Glance/extra dependencies.
 *
 * Refresh: the system re-runs [onUpdate] every 30 minutes
 * (updatePeriodMillis) and on placement; each run re-reads Room, so the
 * streak/affirmation are never stale by more than that. For instant
 * refresh after in-app actions, the coordinator can call
 * [requestUpdate] from AppViewModel.act() once merged (one line; that
 * file is outside this lane).
 *
 * Deep links: taps open MainActivity with extra "open" = mood|today.
 * Coordinator wiring needed in MindBuddyRoot (App.kt, outside this
 * lane): read the extra once the snapshot loads and route "mood" to
 * Screen.MoodCheckin. Until then taps still open the app normally —
 * the widget never fakes a destination it cannot reach.
 */
class MindBuddyWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val today = LocalDate.now()
                val streak = runCatching {
                    // Same covered-day streak the app shows (freeze/rest
                    // included), not raw active days.
                    val days = MindBuddyDb.get(context).dao().activeDays()
                        .map { LocalDate.ofEpochDay(it) }.toSet()
                    val restCsv = context
                        .getSharedPreferences("retention", Context.MODE_PRIVATE)
                        .getString("retention_rest_days", "").orEmpty()
                    val restDays = restCsv.split(",").filter { it.isNotBlank() }
                        .mapNotNull { it.trim().toLongOrNull() }
                        .map { LocalDate.ofEpochDay(it) }.toSet()
                    retentionStatus(days, restDays, today).streak
                }.getOrDefault(0)
                val affirmation = dailyPick(AFFIRMATIONS, today)
                appWidgetIds.forEach { id ->
                    appWidgetManager.updateAppWidget(
                        id,
                        buildViews(context, affirmation, streak),
                    )
                }
            } finally {
                pending.finish()
            }
        }
    }

    private fun buildViews(
        context: Context,
        affirmation: String,
        streak: Int,
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_mindbuddy)
        views.setTextViewText(R.id.widget_affirmation, affirmation)
        views.setTextViewText(
            R.id.widget_streak,
            when {
                streak <= 0 -> "Start your streak today"
                streak == 1 -> "1-day streak · keep it gentle"
                else -> "$streak-day streak · keep it gentle"
            },
        )
        views.setOnClickPendingIntent(
            R.id.widget_root,
            openApp(context, "today", requestCode = 1),
        )
        views.setOnClickPendingIntent(
            R.id.widget_mood_button,
            openApp(context, "mood", requestCode = 2),
        )
        return views
    }

    private fun openApp(context: Context, destination: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            putExtra(EXTRA_OPEN, destination)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    companion object {
        const val EXTRA_OPEN = "open"

        /** Ask the system to refresh every placed widget now. */
        fun requestUpdate(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, MindBuddyWidget::class.java),
            )
            if (ids.isEmpty()) return
            val intent = Intent(context, MindBuddyWidget::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            }
            context.sendBroadcast(intent)
        }
    }
}
