package com.example.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.data.local.AppPreferences
import java.util.Calendar

object OutloopNotificationScheduler {

    private const val DAILY_DIGEST_REQUEST_CODE = 301
    private const val TIMED_PAUSE_REQUEST_CODE = 302
    const val DEFAULT_DIGEST_HOUR = 20
    const val DEFAULT_DIGEST_MINUTE = 0

    fun syncSchedules(
        context: Context,
        prefs: AppPreferences,
        nowMs: Long = System.currentTimeMillis()
    ) {
        OutloopPushNotifier.ensureChannels(context)
        if (prefs.pushNotificationsEnabled && prefs.dailySummaryNotificationsEnabled) {
            scheduleDailyDigest(context, nowMs)
        } else {
            cancelDailyDigest(context)
        }

        if (prefs.globalPauseUntilMs > nowMs && prefs.globalPauseUntilMs != Long.MAX_VALUE) {
            scheduleTimedPauseExpiry(context, prefs.globalPauseUntilMs)
        } else {
            cancelTimedPauseExpiry(context)
        }

        if (!prefs.pushNotificationsEnabled) {
            OutloopPushNotifier.cancelAlertNotifications(context)
        }
    }

    fun computeNextDailyDigestTriggerMs(nowMs: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMs
            set(Calendar.HOUR_OF_DAY, DEFAULT_DIGEST_HOUR)
            set(Calendar.MINUTE, DEFAULT_DIGEST_MINUTE)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= nowMs + 60_000L) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }

    fun scheduleDailyDigest(
        context: Context,
        nowMs: Long = System.currentTimeMillis()
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val triggerAtMs = computeNextDailyDigestTriggerMs(nowMs)
        val pendingIntent = dailyDigestPendingIntent(context)
        runCatching {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pendingIntent)
        }
    }

    fun cancelDailyDigest(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        runCatching {
            alarmManager.cancel(dailyDigestPendingIntent(context))
        }
    }

    fun scheduleTimedPauseExpiry(context: Context, resumeAtMs: Long) {
        if (resumeAtMs <= System.currentTimeMillis() || resumeAtMs == Long.MAX_VALUE) return
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = timedPausePendingIntent(context)
        runCatching {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, resumeAtMs, pendingIntent)
        }
    }

    fun cancelTimedPauseExpiry(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        runCatching {
            alarmManager.cancel(timedPausePendingIntent(context))
        }
    }

    private fun dailyDigestPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, ProtectionActionReceiver::class.java).apply {
            action = ProtectionActionReceiver.ACTION_DAILY_DIGEST_ALARM
        }
        return PendingIntent.getBroadcast(
            context,
            DAILY_DIGEST_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun timedPausePendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, ProtectionActionReceiver::class.java).apply {
            action = ProtectionActionReceiver.ACTION_TIMED_PAUSE_EXPIRED
        }
        return PendingIntent.getBroadcast(
            context,
            TIMED_PAUSE_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
