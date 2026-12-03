package com.example.service

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.AppPreferences

enum class GuardHealthIssue {
    NONE,
    PERMISSION_DISABLED,
    SERVICE_DISCONNECTED,
    BACKGROUND_RESTRICTED
}

object OutloopPushNotifier {

    const val CHANNEL_ALERTS_ID = "outloop_alerts_channel"
    const val CHANNEL_HEALTH_ID = "outloop_guard_health_channel"
    const val NOTIFICATION_ID_MILESTONE = 4108
    const val NOTIFICATION_ID_DAILY_SUMMARY = 4109
    const val NOTIFICATION_ID_GUARD_RESUMED = 4110
    const val NOTIFICATION_ID_TEST_ALERT = 4111
    const val NOTIFICATION_ID_GUARD_BLOCKED = 4112

    const val EXTRA_OPEN_TAB = "com.example.extra.OPEN_TAB"
    const val TAB_HOME = "home"
    const val TAB_INSIGHTS = "insights"
    const val TAB_SETTINGS = "settings"
    const val TAB_DIAGNOSTICS = "diagnostics"

    val MILESTONE_COUNTS = setOf(5, 10, 20, 30, 50)

    fun ensureChannels(context: Context) {
        ForegroundProtectionNotifier.ensureChannel(context)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return

        if (manager.getNotificationChannel(CHANNEL_ALERTS_ID) == null) {
            val alertsChannel = NotificationChannel(
                CHANNEL_ALERTS_ID,
                "Focus & Goal Alerts",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Daily check-ins, target milestones, and reminders when Guard resumes."
                setShowBadge(true)
                enableLights(true)
                enableVibration(true)
            }
            manager.createNotificationChannel(alertsChannel)
        }

        if (manager.getNotificationChannel(CHANNEL_HEALTH_ID) == null) {
            val healthChannel = NotificationChannel(
                CHANNEL_HEALTH_ID,
                "Guard Connection Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Urgent alerts when Android accessibility settings or battery restrictions block Outloop."
                setShowBadge(true)
                enableLights(true)
                enableVibration(true)
            }
            manager.createNotificationChannel(healthChannel)
        }
    }

    fun canPostPushAlerts(
        context: Context,
        prefs: AppPreferences,
        nowMs: Long = System.currentTimeMillis(),
        ignoreQuietHours: Boolean = false
    ): Boolean {
        if (!prefs.pushNotificationsEnabled) return false
        if (!ProtectionHealthHelper.isNotificationPermissionGranted(context)) return false
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return false
        if (!ignoreQuietHours && prefs.isInQuietHours(nowMs)) return false
        return true
    }

    fun buildMilestoneNotification(
        context: Context,
        todayCount: Int,
        dailyBudgetCuts: Int,
        reclaimedMinutes: Int
    ): Notification {
        ensureChannels(context)
        val reachedTarget = dailyBudgetCuts > 0 && todayCount == dailyBudgetCuts
        val title = if (reachedTarget) {
            "Daily target reached"
        } else {
            "$todayCount feeds paused today"
        }
        val body = if (reachedTarget) {
            "You paused $todayCount short feeds today (~$reclaimedMinutes min saved)."
        } else {
            "Nice focus momentum \u2014 about $reclaimedMinutes min saved so far."
        }

        val insightsIntent = createTabPendingIntent(context, TAB_INSIGHTS, requestCode = 201)
        val pauseIntent = PendingIntent.getBroadcast(
            context,
            202,
            Intent(context, ProtectionActionReceiver::class.java).apply {
                action = ProtectionActionReceiver.ACTION_PAUSE_15_MIN
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(context, CHANNEL_ALERTS_ID)
            .setSmallIcon(R.drawable.ic_shield_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(insightsIntent)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .addAction(0, "View insights", insightsIntent)
            .addAction(0, "Pause 15 min", pauseIntent)
            .build()
    }

    fun buildDailySummaryNotification(
        context: Context,
        todayCount: Int,
        reclaimedMinutes: Int,
        topAppName: String?
    ): Notification {
        ensureChannels(context)
        val title = if (todayCount > 0) {
            "Today with Outloop"
        } else {
            "Outloop is keeping watch"
        }
        val body = if (todayCount > 0) {
            val noun = if (todayCount == 1) "feed" else "feeds"
            val appSuffix = if (!topAppName.isNullOrBlank()) ", mostly in $topAppName" else ""
            "You paused $todayCount short $noun (~$reclaimedMinutes min saved)$appSuffix."
        } else {
            "No short feeds interrupted today. Tap to check your guarded apps."
        }
        val targetTab = if (todayCount > 0) TAB_INSIGHTS else TAB_HOME
        val contentIntent = createTabPendingIntent(context, targetTab, requestCode = 203)

        return NotificationCompat.Builder(context, CHANNEL_ALERTS_ID)
            .setSmallIcon(R.drawable.ic_shield_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
    }

    fun buildGuardResumedNotification(
        context: Context,
        activeInstalledCount: Int
    ): Notification {
        ensureChannels(context)
        val noun = if (activeInstalledCount == 1) "app" else "apps"
        val body = if (activeInstalledCount > 0) {
            "Outloop is watching $activeInstalledCount $noun again."
        } else {
            "Your timed break ended and Outloop is ready."
        }
        val homeIntent = createTabPendingIntent(context, TAB_HOME, requestCode = 204)
        val pauseIntent = PendingIntent.getBroadcast(
            context,
            205,
            Intent(context, ProtectionActionReceiver::class.java).apply {
                action = ProtectionActionReceiver.ACTION_PAUSE_15_MIN
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(context, CHANNEL_ALERTS_ID)
            .setSmallIcon(R.drawable.ic_shield_notification)
            .setContentTitle("Guard is back on")
            .setContentText(body)
            .setContentIntent(homeIntent)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .addAction(0, "Pause 15 min", pauseIntent)
            .build()
    }

    fun buildTestNotification(context: Context): Notification {
        ensureChannels(context)
        val homeIntent = createTabPendingIntent(context, TAB_HOME, requestCode = 206)
        val body = "You\u2019ll receive goal updates, daily recaps, and break-ended reminders here."
        return NotificationCompat.Builder(context, CHANNEL_ALERTS_ID)
            .setSmallIcon(R.drawable.ic_shield_notification)
            .setContentTitle("Outloop notifications are active")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(homeIntent)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
    }

    fun postMilestoneNotification(
        context: Context,
        prefs: AppPreferences,
        todayCount: Int,
        reclaimedMinutes: Int
    ): Boolean {
        if (!canPostPushAlerts(context, prefs)) return false
        val notification = buildMilestoneNotification(
            context = context,
            todayCount = todayCount,
            dailyBudgetCuts = prefs.dailyBudgetCuts,
            reclaimedMinutes = reclaimedMinutes
        )
        return notifySafe(context, NOTIFICATION_ID_MILESTONE, notification)
    }

    fun postDailySummaryNotification(
        context: Context,
        prefs: AppPreferences,
        todayCount: Int,
        reclaimedMinutes: Int,
        topAppName: String?
    ): Boolean {
        if (!prefs.dailySummaryNotificationsEnabled) return false
        if (!canPostPushAlerts(context, prefs)) return false
        val notification = buildDailySummaryNotification(
            context = context,
            todayCount = todayCount,
            reclaimedMinutes = reclaimedMinutes,
            topAppName = topAppName
        )
        return notifySafe(context, NOTIFICATION_ID_DAILY_SUMMARY, notification)
    }

    fun postGuardResumedNotification(
        context: Context,
        prefs: AppPreferences,
        activeInstalledCount: Int
    ): Boolean {
        if (!canPostPushAlerts(context, prefs)) return false
        val notification = buildGuardResumedNotification(context, activeInstalledCount)
        return notifySafe(context, NOTIFICATION_ID_GUARD_RESUMED, notification)
    }

    fun buildGuardBlockedNotification(
        context: Context,
        issue: GuardHealthIssue
    ): Notification {
        ensureChannels(context)

        val (title, body) = when (issue) {
            GuardHealthIssue.PERMISSION_DISABLED -> {
                "Guard was turned off" to
                    "Accessibility access was turned off in Android settings. Turn it back on to keep pausing short feeds."
            }
            GuardHealthIssue.SERVICE_DISCONNECTED -> {
                "Guard lost connection" to
                    "Android paused Outloop. In Accessibility Settings, turn Outloop off, then back on to reconnect."
            }
            GuardHealthIssue.BACKGROUND_RESTRICTED -> {
                "Background access needed" to
                    "Battery saver may stop Outloop from pausing feeds. Tap to allow background activity."
            }
            GuardHealthIssue.NONE -> "" to ""
        }

        val settingsIntent = when (issue) {
            GuardHealthIssue.BACKGROUND_RESTRICTED -> {
                PendingIntent.getActivity(
                    context,
                    210,
                    ProtectionHealthHelper.createBatteryOptimizationIntent(context),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            }
            else -> {
                PendingIntent.getActivity(
                    context,
                    211,
                    ProtectionHealthHelper.createAccessibilitySettingsIntent(),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            }
        }

        val checkHealthIntent = createTabPendingIntent(context, TAB_DIAGNOSTICS, requestCode = 212)

        return NotificationCompat.Builder(context, CHANNEL_HEALTH_ID)
            .setSmallIcon(R.drawable.ic_shield_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(checkHealthIntent)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_ERROR)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .addAction(0, "Open settings", settingsIntent)
            .addAction(0, "Check health", checkHealthIntent)
            .build()
    }

    fun postGuardBlockedNotification(
        context: Context,
        prefs: AppPreferences,
        issue: GuardHealthIssue
    ): Boolean {
        if (issue == GuardHealthIssue.NONE) {
            cancelBlockedNotification(context)
            return false
        }
        if (!canPostPushAlerts(context, prefs, ignoreQuietHours = true)) return false
        val notification = buildGuardBlockedNotification(context, issue)
        return notifySafe(context, NOTIFICATION_ID_GUARD_BLOCKED, notification)
    }

    fun cancelBlockedNotification(context: Context) {
        val manager = NotificationManagerCompat.from(context)
        runCatching {
            manager.cancel(NOTIFICATION_ID_GUARD_BLOCKED)
        }
    }

    fun postTestNotification(context: Context): Boolean {
        if (!ProtectionHealthHelper.isNotificationPermissionGranted(context)) return false
        val notification = buildTestNotification(context)
        return notifySafe(context, NOTIFICATION_ID_TEST_ALERT, notification)
    }

    fun cancelAlertNotifications(context: Context) {
        val manager = NotificationManagerCompat.from(context)
        runCatching {
            manager.cancel(NOTIFICATION_ID_MILESTONE)
            manager.cancel(NOTIFICATION_ID_DAILY_SUMMARY)
            manager.cancel(NOTIFICATION_ID_GUARD_RESUMED)
            manager.cancel(NOTIFICATION_ID_TEST_ALERT)
            manager.cancel(NOTIFICATION_ID_GUARD_BLOCKED)
        }
    }

    @SuppressLint("MissingPermission")
    private fun notifySafe(context: Context, id: Int, notification: Notification): Boolean {
        if (!ProtectionHealthHelper.isNotificationPermissionGranted(context)) return false
        return runCatching {
            NotificationManagerCompat.from(context).notify(id, notification)
            true
        }.getOrDefault(false)
    }

    private fun createTabPendingIntent(
        context: Context,
        tab: String,
        requestCode: Int
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_TAB, tab)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
