package com.example.service

import android.content.Context
import com.example.data.local.AppPreferences
import com.example.data.local.SettingsDataStore
import com.example.data.repository.DiagnosticsBridge
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

object OutloopHealthWatchdog {

    const val COOLDOWN_SAME_ISSUE_MS = 60_000L

    @Volatile
    private var lastAlertedIssue: GuardHealthIssue = GuardHealthIssue.NONE

    @Volatile
    private var lastAlertedTimestampMs: Long = 0L

    private var watchdogJob: Job? = null

    fun evaluateHealthIssue(
        onboardingCompleted: Boolean,
        accessibilityEnabled: Boolean,
        serviceConnected: Boolean,
        batteryOptimizationIgnored: Boolean,
        hasMonitoredApps: Boolean = true
    ): GuardHealthIssue {
        if (!onboardingCompleted) return GuardHealthIssue.NONE
        return when {
            !accessibilityEnabled -> GuardHealthIssue.PERMISSION_DISABLED
            !serviceConnected -> GuardHealthIssue.SERVICE_DISCONNECTED
            !batteryOptimizationIgnored && hasMonitoredApps -> GuardHealthIssue.BACKGROUND_RESTRICTED
            else -> GuardHealthIssue.NONE
        }
    }

    fun start(
        appContext: Context,
        scope: CoroutineScope,
        settingsDataStore: SettingsDataStore,
        startupDebounceMs: Long = 2500L,
        eventDebounceMs: Long = 1500L
    ) {
        watchdogJob?.cancel()
        watchdogJob = scope.launch {
            try {
                // Wait through startup grace period so initial binding doesn't emit a false alert
                if (startupDebounceMs > 0L) {
                    delay(startupDebounceMs)
                }

                combine(
                    AccessibilityStatusHelper.observeServiceEnabled(appContext),
                    DiagnosticsBridge.isServiceConnected,
                    settingsDataStore.preferencesFlow
                ) { accEnabled, srvConnected, prefs ->
                    Triple(accEnabled, srvConnected, prefs)
                }.collectLatest { (accEnabled, srvConnected, prefs) ->
                    val batteryIgnored = ProtectionHealthHelper.isIgnoringBatteryOptimizations(appContext)
                    val rawIssue = evaluateHealthIssue(
                        onboardingCompleted = prefs.onboardingCompleted,
                        accessibilityEnabled = accEnabled,
                        serviceConnected = srvConnected,
                        batteryOptimizationIgnored = batteryIgnored
                    )

                    if (rawIssue == GuardHealthIssue.NONE) {
                        handleEvaluatedIssue(appContext, prefs, GuardHealthIssue.NONE)
                    } else {
                        // Debounce transient toggles/rebinds before dispatching push notification
                        if (eventDebounceMs > 0L) {
                            delay(eventDebounceMs)
                        }
                        val recheckAcc = AccessibilityStatusHelper.isServiceEnabled(appContext)
                        val recheckSrv = DiagnosticsBridge.isServiceConnected.value
                        val recheckBat = ProtectionHealthHelper.isIgnoringBatteryOptimizations(appContext)
                        val confirmedIssue = evaluateHealthIssue(
                            onboardingCompleted = prefs.onboardingCompleted,
                            accessibilityEnabled = recheckAcc,
                            serviceConnected = recheckSrv,
                            batteryOptimizationIgnored = recheckBat
                        )
                        handleEvaluatedIssue(appContext, prefs, confirmedIssue)
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
            }
        }
    }

    fun checkNow(
        context: Context,
        prefs: AppPreferences,
        nowMs: Long = System.currentTimeMillis()
    ) {
        val accEnabled = AccessibilityStatusHelper.isServiceEnabled(context)
        val srvConnected = DiagnosticsBridge.isServiceConnected.value
        val batteryIgnored = ProtectionHealthHelper.isIgnoringBatteryOptimizations(context)
        val issue = evaluateHealthIssue(
            onboardingCompleted = prefs.onboardingCompleted,
            accessibilityEnabled = accEnabled,
            serviceConnected = srvConnected,
            batteryOptimizationIgnored = batteryIgnored
        )
        handleEvaluatedIssue(context, prefs, issue, nowMs)
    }

    fun handleEvaluatedIssue(
        context: Context,
        prefs: AppPreferences,
        issue: GuardHealthIssue,
        nowMs: Long = System.currentTimeMillis()
    ) {
        if (issue == GuardHealthIssue.NONE) {
            lastAlertedIssue = GuardHealthIssue.NONE
            OutloopPushNotifier.cancelBlockedNotification(context)
            return
        }

        val isNewIssue = issue != lastAlertedIssue
        val cooldownPassed = (nowMs - lastAlertedTimestampMs) >= COOLDOWN_SAME_ISSUE_MS

        if (isNewIssue || cooldownPassed) {
            val posted = OutloopPushNotifier.postGuardBlockedNotification(context, prefs, issue)
            if (posted) {
                lastAlertedIssue = issue
                lastAlertedTimestampMs = nowMs
            }
        }
    }

    fun resetStateForTesting() {
        lastAlertedIssue = GuardHealthIssue.NONE
        lastAlertedTimestampMs = 0L
        watchdogJob?.cancel()
        watchdogJob = null
    }
}
