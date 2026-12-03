package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.FeedSurgeonApp
import com.example.data.local.AppPreferences
import com.example.data.model.InterventionOutcome
import com.example.data.repository.InterventionRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ProtectionActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val app = context.applicationContext as? FeedSurgeonApp ?: return
        val pendingResult: PendingResult? = goAsync()

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val nowMs = System.currentTimeMillis()
                when (action) {
                    ACTION_PAUSE_15_MIN -> {
                        app.interventionRepository.pauseGloballyForMinutes(15)
                    }
                    ACTION_RESUME_PROTECTION -> {
                        app.interventionRepository.resumeGlobalProtection()
                        val prefs = app.settingsDataStore.preferencesFlow.first()
                        if (prefs.isInQuietHours(nowMs)) {
                            app.interventionRepository.resumeFromQuietHoursEarly()
                        }
                    }
                    ACTION_TIMED_PAUSE_EXPIRED -> {
                        val prefs = app.settingsDataStore.preferencesFlow.first()
                        if (prefs.globalPauseUntilMs in 1L..nowMs && prefs.globalPauseUntilMs != Long.MAX_VALUE) {
                            app.interventionRepository.resumeGlobalProtection()
                            val rules = app.database.feedSurgeonDao().getAllRulesSnapshot()
                            val installed = InstalledAppDetector.getInstalledPackages(
                                context,
                                rules.map { it.packageName }
                            )
                            val activeInstalledCount = rules.count { it.enabled && it.packageName in installed }
                            if (activeInstalledCount > 0 && !prefs.isInQuietHours(nowMs)) {
                                OutloopPushNotifier.postGuardResumedNotification(
                                    context = context,
                                    prefs = prefs,
                                    activeInstalledCount = activeInstalledCount
                                )
                            }
                        }
                    }
                    ACTION_DAILY_DIGEST_ALARM -> {
                        val prefs = app.settingsDataStore.preferencesFlow.first()
                        val dayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMs))
                        if (prefs.lastDailyDigestDayKey != dayKey &&
                            prefs.pushNotificationsEnabled &&
                            prefs.dailySummaryNotificationsEnabled &&
                            !prefs.isInQuietHours(nowMs)
                        ) {
                            val todayStart = InterventionRepository.startOfTodayMs(nowMs)
                            val todayEvents = app.database.feedSurgeonDao()
                                .getEventsSinceSnapshot(todayStart)
                                .filter { it.outcome != InterventionOutcome.FAILED }
                            val todayCount = todayEvents.size
                            val reclaimedMinutes = todayEvents.sumOf { it.reclaimedSeconds } / 60
                            val topAppName = todayEvents
                                .groupingBy { it.appName }
                                .eachCount()
                                .maxByOrNull { it.value }
                                ?.key
                            val posted = OutloopPushNotifier.postDailySummaryNotification(
                                context = context,
                                prefs = prefs,
                                todayCount = todayCount,
                                reclaimedMinutes = reclaimedMinutes,
                                topAppName = topAppName
                            )
                            if (posted) {
                                app.settingsDataStore.markDailyDigestSent(dayKey)
                            }
                        }
                        OutloopNotificationScheduler.scheduleDailyDigest(context, nowMs)
                    }
                }

                val updatedPrefs = app.settingsDataStore.preferencesFlow.first()
                val rules = app.database.feedSurgeonDao().getAllRulesSnapshot()
                val installed = InstalledAppDetector.getInstalledPackages(
                    context,
                    rules.map { it.packageName }
                )
                val activeInstalledCount = rules.count { it.enabled && it.packageName in installed }
                val latestNowMs = System.currentTimeMillis()

                ForegroundProtectionNotifier.updateNotification(
                    context = context,
                    state = ForegroundProtectionNotifier.NotificationProtectionState(
                        activeInstalledCount = activeInstalledCount,
                        isPaused = updatedPrefs.isGloballyPaused(latestNowMs),
                        isQuietHours = updatedPrefs.isInQuietHours(latestNowMs),
                        quietEndLabel = AppPreferences.formatMinutesOfDay(
                            updatedPrefs.quietEndMinutes
                        )
                    )
                )
            } catch (t: Throwable) {
                android.util.Log.e("ProtectionActionReceiver", "Failed to process notification action", t)
            } finally {
                pendingResult?.finish()
            }
        }
    }

    companion object {
        const val ACTION_PAUSE_15_MIN = "com.example.action.PAUSE_15_MIN"
        const val ACTION_RESUME_PROTECTION = "com.example.action.RESUME_PROTECTION"
        const val ACTION_DAILY_DIGEST_ALARM = "com.example.action.DAILY_DIGEST_ALARM"
        const val ACTION_TIMED_PAUSE_EXPIRED = "com.example.action.TIMED_PAUSE_EXPIRED"
    }
}
