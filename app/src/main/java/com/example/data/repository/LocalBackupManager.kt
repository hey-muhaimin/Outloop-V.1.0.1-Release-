package com.example.data.repository

import com.example.BuildConfig
import com.example.data.local.AppearanceMode
import com.example.data.local.FeedSurgeonDao
import com.example.data.local.FeedSurgeonDatabase
import com.example.data.local.InterventionEventEntity
import com.example.data.local.SettingsDataStore
import com.example.data.local.TargetAppRuleEntity
import com.example.data.model.InterventionMode
import com.example.data.model.InterventionOutcome
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

@JsonClass(generateAdapter = true)
data class BackupPreferencesDto(
    val appearanceMode: String = AppearanceMode.SYSTEM.name,
    val defaultInterventionMode: String = InterventionMode.OVERLAY.name,
    val reclaimedSecondsPerCut: Int = 180,
    val hapticFeedbackEnabled: Boolean = true,
    val showInterventionBanner: Boolean = true,
    val quietHoursEnabled: Boolean = false,
    val quietStartMinutes: Int = 22 * 60,
    val quietEndMinutes: Int = 7 * 60,
    val dailyBudgetCuts: Int = 0,
    val pushNotificationsEnabled: Boolean = true,
    val dailySummaryNotificationsEnabled: Boolean = true
)

@JsonClass(generateAdapter = true)
data class BackupRuleDto(
    val packageName: String,
    val displayName: String,
    val feedLabel: String,
    val enabled: Boolean,
    val interventionMode: String,
    val cooldownMs: Int,
    val homeTabLabel: String,
    val viewIdsRaw: String,
    val tabFallbackLabel: String,
    val isBuiltIn: Boolean
)

@JsonClass(generateAdapter = true)
data class BackupEventDto(
    val packageName: String,
    val appName: String,
    val feedLabel: String,
    val matchedSelector: String,
    val actionTaken: String,
    val timestampMs: Long,
    val reclaimedSeconds: Int,
    val wasAllowedOnce: Boolean,
    val outcome: String
)

@JsonClass(generateAdapter = true)
data class OutloopBackupPayload(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val appVersion: String = BuildConfig.VERSION_NAME,
    val exportedAtMs: Long = System.currentTimeMillis(),
    val preferences: BackupPreferencesDto = BackupPreferencesDto(),
    val rules: List<BackupRuleDto> = emptyList(),
    val events: List<BackupEventDto> = emptyList()
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
    }
}

data class OutloopBackupPreview(
    val schemaVersion: Int,
    val exportedAtMs: Long,
    val ruleCount: Int,
    val customRuleCount: Int,
    val eventCount: Int
)

sealed interface BackupRestoreResult {
    data class Success(
        val restoredRules: Int,
        val restoredEvents: Int
    ) : BackupRestoreResult

    data class Error(val message: String) : BackupRestoreResult
}

class LocalBackupManager(
    private val dao: FeedSurgeonDao,
    private val settingsDataStore: SettingsDataStore,
    moshi: Moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
) {
    private val adapter = moshi.adapter(OutloopBackupPayload::class.java).indent("  ")

    suspend fun exportToJson(): String = withContext(Dispatchers.IO) {
        val prefs = settingsDataStore.preferencesFlow.first()
        val rules = dao.getAllRulesSnapshot()
        val events = dao.getAllEventsSnapshot()

        val payload = OutloopBackupPayload(
            schemaVersion = OutloopBackupPayload.CURRENT_SCHEMA_VERSION,
            appVersion = BuildConfig.VERSION_NAME,
            exportedAtMs = System.currentTimeMillis(),
            preferences = BackupPreferencesDto(
                appearanceMode = prefs.appearanceMode.name,
                defaultInterventionMode = prefs.defaultInterventionMode.name,
                reclaimedSecondsPerCut = prefs.reclaimedSecondsPerCut,
                hapticFeedbackEnabled = prefs.hapticFeedbackEnabled,
                showInterventionBanner = prefs.showInterventionBanner,
                quietHoursEnabled = prefs.quietHoursEnabled,
                quietStartMinutes = prefs.quietStartMinutes,
                quietEndMinutes = prefs.quietEndMinutes,
                dailyBudgetCuts = prefs.dailyBudgetCuts,
                pushNotificationsEnabled = prefs.pushNotificationsEnabled,
                dailySummaryNotificationsEnabled = prefs.dailySummaryNotificationsEnabled
            ),
            rules = rules.map { rule ->
                BackupRuleDto(
                    packageName = rule.packageName,
                    displayName = rule.displayName,
                    feedLabel = rule.feedLabel,
                    enabled = rule.enabled,
                    interventionMode = rule.interventionMode.name,
                    cooldownMs = rule.cooldownMs,
                    homeTabLabel = rule.homeTabLabel,
                    viewIdsRaw = rule.viewIdsRaw,
                    tabFallbackLabel = rule.tabFallbackLabel,
                    isBuiltIn = rule.isBuiltIn
                )
            },
            events = events.map { ev ->
                BackupEventDto(
                    packageName = ev.packageName,
                    appName = ev.appName,
                    feedLabel = ev.feedLabel,
                    matchedSelector = ev.matchedSelector,
                    actionTaken = ev.actionTaken.name,
                    timestampMs = ev.timestampMs,
                    reclaimedSeconds = ev.reclaimedSeconds,
                    wasAllowedOnce = ev.wasAllowedOnce,
                    outcome = ev.outcome.name
                )
            }
        )
        adapter.toJson(payload)
    }

    fun inspectBackupJson(rawJson: String): OutloopBackupPreview? {
        val parsed = parseAndValidate(rawJson) ?: return null
        return OutloopBackupPreview(
            schemaVersion = parsed.schemaVersion,
            exportedAtMs = parsed.exportedAtMs,
            ruleCount = parsed.rules.size,
            customRuleCount = parsed.rules.count { !it.isBuiltIn },
            eventCount = parsed.events.size
        )
    }

    suspend fun restoreFromJson(rawJson: String): BackupRestoreResult = withContext(Dispatchers.IO) {
        val parsed = parseAndValidate(rawJson)
            ?: return@withContext BackupRestoreResult.Error("This file isn\u2019t a valid Outloop backup.")

        val builtInDefaults = FeedSurgeonDatabase.defaultBuiltInRules().associateBy { it.packageName }
        val restoredRuleMap = linkedMapOf<String, TargetAppRuleEntity>()

        parsed.rules.forEach { dto ->
            val cleanPkg = dto.packageName.trim()
            if (cleanPkg.isEmpty()) return@forEach
            val mode = InterventionMode.entries.firstOrNull { it.name == dto.interventionMode }
                ?: InterventionMode.OVERLAY
            val defaultBuiltIn = builtInDefaults[cleanPkg]
            val cleanViewIds = dto.viewIdsRaw.split('|').map { it.trim() }.filter { it.isNotEmpty() }
            restoredRuleMap[cleanPkg] = TargetAppRuleEntity(
                packageName = cleanPkg,
                displayName = dto.displayName.trim().ifEmpty { defaultBuiltIn?.displayName ?: cleanPkg },
                feedLabel = dto.feedLabel.trim().ifEmpty { defaultBuiltIn?.feedLabel ?: "Feed" },
                enabled = dto.enabled,
                interventionMode = mode,
                cooldownMs = dto.cooldownMs.coerceIn(500, 1500),
                homeTabLabel = dto.homeTabLabel.trim().ifEmpty { defaultBuiltIn?.homeTabLabel ?: "Home" },
                viewIdsRaw = dto.viewIdsRaw.ifBlank { defaultBuiltIn?.viewIdsRaw.orEmpty() },
                tabFallbackLabel = dto.tabFallbackLabel.trim().ifEmpty { defaultBuiltIn?.tabFallbackLabel.orEmpty() },
                snoozeUntilMs = 0L,
                allowOnceUntilMs = 0L,
                isBuiltIn = dto.isBuiltIn || cleanPkg in FeedSurgeonDatabase.BUILT_IN_PACKAGE_NAMES,
                matchedSelectorCount = cleanViewIds.size,
                totalSelectorCount = cleanViewIds.size,
                isOutdated = false
            )
        }

        // Always guarantee built-in rules remain present even if restoring from an older backup
        builtInDefaults.forEach { (pkg, fallbackRule) ->
            if (pkg !in restoredRuleMap) {
                restoredRuleMap[pkg] = fallbackRule
            }
        }

        val restoredEvents = parsed.events
            .filter { it.packageName.isNotBlank() && it.timestampMs > 0L }
            .take(MAX_RESTORED_EVENTS)
            .map { dto ->
                val action = InterventionMode.entries.firstOrNull { it.name == dto.actionTaken }
                    ?: InterventionMode.OVERLAY
                val outcome = InterventionOutcome.entries.firstOrNull { it.name == dto.outcome }
                    ?: if (dto.wasAllowedOnce) InterventionOutcome.ALLOWED_ONCE else InterventionOutcome.CONFIRMED
                InterventionEventEntity(
                    packageName = dto.packageName.trim(),
                    appName = dto.appName.trim().ifEmpty { dto.packageName.trim() },
                    feedLabel = dto.feedLabel.trim().ifEmpty { "Feed" },
                    matchedSelector = dto.matchedSelector.trim(),
                    actionTaken = action,
                    timestampMs = dto.timestampMs,
                    reclaimedSeconds = dto.reclaimedSeconds.coerceIn(30, 600),
                    wasAllowedOnce = dto.wasAllowedOnce,
                    outcome = outcome
                )
            }

        val finalRules = restoredRuleMap.values.toList()
        dao.replaceAllDataForBackup(rules = finalRules, events = restoredEvents)

        val prefDto = parsed.preferences
        val restoredAppearance = AppearanceMode.fromStored(prefDto.appearanceMode)
        val restoredDefaultMode = InterventionMode.entries.firstOrNull {
            it.name == prefDto.defaultInterventionMode
        } ?: InterventionMode.OVERLAY

        settingsDataStore.restoreBackupPreferences(
            appearanceMode = restoredAppearance,
            defaultInterventionMode = restoredDefaultMode,
            reclaimedSecondsPerCut = prefDto.reclaimedSecondsPerCut,
            hapticFeedbackEnabled = prefDto.hapticFeedbackEnabled,
            showInterventionBanner = prefDto.showInterventionBanner,
            quietHoursEnabled = prefDto.quietHoursEnabled,
            quietStartMinutes = prefDto.quietStartMinutes,
            quietEndMinutes = prefDto.quietEndMinutes,
            dailyBudgetCuts = prefDto.dailyBudgetCuts,
            pushNotificationsEnabled = prefDto.pushNotificationsEnabled,
            dailySummaryNotificationsEnabled = prefDto.dailySummaryNotificationsEnabled
        )

        BackupRestoreResult.Success(
            restoredRules = finalRules.size,
            restoredEvents = restoredEvents.size
        )
    }

    fun generateSampleBackupJson(nowMs: Long = System.currentTimeMillis()): String {
        val cal = java.util.Calendar.getInstance().apply { timeInMillis = nowMs }
        fun timestampDaysAgo(daysAgo: Int, hourOfDay: Int, minute: Int): Long {
            val copy = (cal.clone() as java.util.Calendar).apply {
                add(java.util.Calendar.DAY_OF_YEAR, -daysAgo)
                set(java.util.Calendar.HOUR_OF_DAY, hourOfDay)
                set(java.util.Calendar.MINUTE, minute)
                set(java.util.Calendar.SECOND, 0)
                set(java.util.Calendar.MILLISECOND, 0)
            }
            return copy.timeInMillis.coerceAtMost(nowMs)
        }

        val sampleRules = FeedSurgeonDatabase.defaultBuiltInRules().map { rule ->
            when (rule.packageName) {
                "com.facebook.katana" -> BackupRuleDto(
                    packageName = rule.packageName,
                    displayName = rule.displayName,
                    feedLabel = rule.feedLabel,
                    enabled = false,
                    interventionMode = InterventionMode.HOME_TAB.name,
                    cooldownMs = 900,
                    homeTabLabel = rule.homeTabLabel,
                    viewIdsRaw = rule.viewIdsRaw,
                    tabFallbackLabel = rule.tabFallbackLabel,
                    isBuiltIn = true
                )
                "com.snapchat.android" -> BackupRuleDto(
                    packageName = rule.packageName,
                    displayName = rule.displayName,
                    feedLabel = rule.feedLabel,
                    enabled = true,
                    interventionMode = InterventionMode.BACK.name,
                    cooldownMs = 800,
                    homeTabLabel = rule.homeTabLabel,
                    viewIdsRaw = rule.viewIdsRaw,
                    tabFallbackLabel = rule.tabFallbackLabel,
                    isBuiltIn = true
                )
                "com.reddit.frontpage" -> BackupRuleDto(
                    packageName = rule.packageName,
                    displayName = rule.displayName,
                    feedLabel = rule.feedLabel,
                    enabled = true,
                    interventionMode = InterventionMode.OVERLAY.name,
                    cooldownMs = 1000,
                    homeTabLabel = rule.homeTabLabel,
                    viewIdsRaw = rule.viewIdsRaw,
                    tabFallbackLabel = rule.tabFallbackLabel,
                    isBuiltIn = true
                )
                else -> BackupRuleDto(
                    packageName = rule.packageName,
                    displayName = rule.displayName,
                    feedLabel = rule.feedLabel,
                    enabled = true,
                    interventionMode = rule.interventionMode.name,
                    cooldownMs = rule.cooldownMs,
                    homeTabLabel = rule.homeTabLabel,
                    viewIdsRaw = rule.viewIdsRaw,
                    tabFallbackLabel = rule.tabFallbackLabel,
                    isBuiltIn = true
                )
            }
        } + listOf(
            BackupRuleDto(
                packageName = "com.zhiliaoapp.musically",
                displayName = "TikTok",
                feedLabel = "For You",
                enabled = true,
                interventionMode = InterventionMode.OVERLAY.name,
                cooldownMs = 750,
                homeTabLabel = "Following",
                viewIdsRaw = "com.zhiliaoapp.musically:id/feed_pager|com.zhiliaoapp.musically:id/fyp_root",
                tabFallbackLabel = "For You",
                isBuiltIn = false
            ),
            BackupRuleDto(
                packageName = "com.twitter.android",
                displayName = "X",
                feedLabel = "For You",
                enabled = true,
                interventionMode = InterventionMode.BACK.name,
                cooldownMs = 850,
                homeTabLabel = "Following",
                viewIdsRaw = "com.twitter.android:id/timeline_list",
                tabFallbackLabel = "For You",
                isBuiltIn = false
            )
        )

        fun ev(
            pkg: String,
            name: String,
            feed: String,
            selector: String,
            action: InterventionMode,
            daysAgo: Int,
            hour: Int,
            minute: Int,
            seconds: Int = 180,
            allowedOnce: Boolean = false
        ) = BackupEventDto(
            packageName = pkg,
            appName = name,
            feedLabel = feed,
            matchedSelector = selector,
            actionTaken = action.name,
            timestampMs = timestampDaysAgo(daysAgo, hour, minute),
            reclaimedSeconds = seconds,
            wasAllowedOnce = allowedOnce,
            outcome = if (allowedOnce) InterventionOutcome.ALLOWED_ONCE.name else InterventionOutcome.CONFIRMED.name
        )

        val yt = "com.google.android.youtube"
        val ig = "com.instagram.android"
        val tt = "com.zhiliaoapp.musically"
        val rd = "com.reddit.frontpage"
        val sc = "com.snapchat.android"
        val tw = "com.twitter.android"

        val currentHour = cal.get(java.util.Calendar.HOUR_OF_DAY)
        val todayHour1 = (currentHour - 2).coerceAtLeast(0)
        val todayHour2 = (currentHour - 1).coerceAtLeast(0)

        val sampleEvents = listOf(
            ev(yt, "YouTube", "Shorts", "$yt:id/reel_recycler", InterventionMode.OVERLAY, 0, todayHour2, 35, 180),
            ev(ig, "Instagram", "Reels", "$ig:id/clips_viewer_view_pager", InterventionMode.OVERLAY, 0, todayHour1, 15, 240),
            ev(yt, "YouTube", "Shorts", "$yt:id/shorts_player", InterventionMode.OVERLAY, 1, 21, 40, 180),
            ev(tt, "TikTok", "For You", "$tt:id/feed_pager", InterventionMode.OVERLAY, 1, 19, 15, 300, allowedOnce = true),
            ev(ig, "Instagram", "Reels", "$ig:id/clips_video_container", InterventionMode.OVERLAY, 1, 14, 10, 180),
            ev(rd, "Reddit", "Watch", "$rd:id/video_player_root", InterventionMode.OVERLAY, 1, 9, 35, 120),
            ev(sc, "Snapchat", "Spotlight", "$sc:id/spotlight_feed_container", InterventionMode.BACK, 2, 22, 5, 180),
            ev(yt, "YouTube", "Shorts", "$yt:id/reel_watch_fragment_root", InterventionMode.OVERLAY, 2, 18, 30, 240),
            ev(ig, "Instagram", "Reels", "$ig:id/clips_viewer_view_pager", InterventionMode.OVERLAY, 2, 13, 45, 180),
            ev(tw, "X", "For You", "$tw:id/timeline_list", InterventionMode.BACK, 2, 10, 12, 120),
            ev(tt, "TikTok", "For You", "$tt:id/fyp_root", InterventionMode.OVERLAY, 2, 8, 20, 300),
            ev(ig, "Instagram", "Reels", "$ig:id/clips_viewer_view_pager", InterventionMode.OVERLAY, 3, 20, 15, 180),
            ev(yt, "YouTube", "Shorts", "$yt:id/reel_recycler", InterventionMode.OVERLAY, 3, 16, 40, 180, allowedOnce = true),
            ev(rd, "Reddit", "Watch", "$rd:id/watch_feed_recycler", InterventionMode.OVERLAY, 3, 11, 5, 180),
            ev(yt, "YouTube", "Shorts", "$yt:id/reel_recycler", InterventionMode.OVERLAY, 4, 21, 50, 240),
            ev(tt, "TikTok", "For You", "$tt:id/feed_pager", InterventionMode.OVERLAY, 4, 17, 25, 300),
            ev(ig, "Instagram", "Reels", "$ig:id/clips_video_container", InterventionMode.OVERLAY, 4, 12, 55, 180),
            ev(sc, "Snapchat", "Spotlight", "$sc:id/spotlight_opera_view", InterventionMode.BACK, 4, 9, 10, 120),
            ev(yt, "YouTube", "Shorts", "$yt:id/shorts_player", InterventionMode.OVERLAY, 5, 23, 10, 180),
            ev(ig, "Instagram", "Reels", "$ig:id/clips_viewer_view_pager", InterventionMode.OVERLAY, 5, 19, 45, 180),
            ev(tt, "TikTok", "For You", "$tt:id/feed_pager", InterventionMode.OVERLAY, 5, 15, 20, 240, allowedOnce = true),
            ev(tw, "X", "For You", "$tw:id/timeline_list", InterventionMode.BACK, 5, 11, 30, 120),
            ev(rd, "Reddit", "Watch", "$rd:id/video_player_root", InterventionMode.OVERLAY, 5, 8, 50, 180),
            ev(yt, "YouTube", "Shorts", "$yt:id/reel_recycler", InterventionMode.OVERLAY, 5, 7, 40, 180),
            ev(ig, "Instagram", "Reels", "$ig:id/clips_viewer_view_pager", InterventionMode.OVERLAY, 6, 20, 5, 180),
            ev(yt, "YouTube", "Shorts", "$yt:id/reel_watch_fragment_root", InterventionMode.OVERLAY, 6, 14, 50, 240),
            ev(sc, "Snapchat", "Spotlight", "$sc:id/spotlight_feed_container", InterventionMode.BACK, 6, 10, 15, 180),
            ev(yt, "YouTube", "Shorts", "$yt:id/reel_recycler", InterventionMode.OVERLAY, 8, 21, 10, 180),
            ev(ig, "Instagram", "Reels", "$ig:id/clips_video_container", InterventionMode.OVERLAY, 9, 18, 20, 180),
            ev(tt, "TikTok", "For You", "$tt:id/feed_pager", InterventionMode.OVERLAY, 10, 13, 15, 300),
            ev(rd, "Reddit", "Watch", "$rd:id/watch_feed_recycler", InterventionMode.OVERLAY, 12, 20, 45, 120),
            ev(yt, "YouTube", "Shorts", "$yt:id/shorts_player", InterventionMode.OVERLAY, 15, 19, 30, 180),
            ev(ig, "Instagram", "Reels", "$ig:id/clips_viewer_view_pager", InterventionMode.OVERLAY, 17, 12, 10, 180, allowedOnce = true),
            ev(tt, "TikTok", "For You", "$tt:id/fyp_root", InterventionMode.OVERLAY, 19, 22, 15, 240),
            ev(sc, "Snapchat", "Spotlight", "$sc:id/spotlight_feed_container", InterventionMode.BACK, 21, 16, 40, 180),
            ev(yt, "YouTube", "Shorts", "$yt:id/reel_recycler", InterventionMode.OVERLAY, 23, 20, 0, 180),
            ev(ig, "Instagram", "Reels", "$ig:id/clips_viewer_view_pager", InterventionMode.OVERLAY, 25, 14, 30, 180),
            ev(tw, "X", "For You", "$tw:id/timeline_list", InterventionMode.BACK, 27, 18, 5, 120)
        )

        val payload = OutloopBackupPayload(
            schemaVersion = OutloopBackupPayload.CURRENT_SCHEMA_VERSION,
            appVersion = BuildConfig.VERSION_NAME,
            exportedAtMs = nowMs,
            preferences = BackupPreferencesDto(
                appearanceMode = AppearanceMode.SYSTEM.name,
                defaultInterventionMode = InterventionMode.OVERLAY.name,
                reclaimedSecondsPerCut = 180,
                hapticFeedbackEnabled = true,
                showInterventionBanner = true,
                quietHoursEnabled = true,
                quietStartMinutes = 22 * 60 + 30,
                quietEndMinutes = 7 * 60,
                dailyBudgetCuts = 10,
                pushNotificationsEnabled = true,
                dailySummaryNotificationsEnabled = true
            ),
            rules = sampleRules,
            events = sampleEvents
        )
        return adapter.toJson(payload)
    }

    private fun parseAndValidate(rawJson: String): OutloopBackupPayload? {
        if (rawJson.isBlank()) return null
        return try {
            val payload = adapter.fromJson(rawJson) ?: return null
            if (payload.schemaVersion !in 1..OutloopBackupPayload.CURRENT_SCHEMA_VERSION) return null
            if (payload.exportedAtMs <= 0L) return null
            if (payload.rules.any { it.packageName.isBlank() }) return null
            if (payload.events.any { it.packageName.isBlank() || it.timestampMs <= 0L }) return null
            payload
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        private const val MAX_RESTORED_EVENTS = 10_000
    }
}
