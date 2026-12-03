package com.example.data.repository

import android.content.Context
import com.example.data.local.AppPreferences
import com.example.data.local.FeedSurgeonDao
import com.example.data.local.FeedSurgeonDatabase
import com.example.data.local.SettingsDataStore
import com.example.data.local.TargetAppRuleEntity
import com.example.data.model.InterventionMode
import com.example.data.model.RemoteRulesetPayload
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Applies the feed ruleset that ships inside the app (assets/ruleset.json, with a hardcoded
 * fallback). Rules are never fetched from the network: new selectors reach users through an
 * app update, which keeps the set of apps Outloop may act on fixed at build time.
 */
class RulesetRepository(
    private val context: Context,
    private val dao: FeedSurgeonDao,
    private val settingsDataStore: SettingsDataStore,
    moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()
) {
    private val adapter = moshi.adapter(RemoteRulesetPayload::class.java)
    private val syncMutex = Mutex()

    suspend fun ensureBundledRulesApplied() = withContext(Dispatchers.IO) {
        syncMutex.withLock {
            val bundledJson = loadBundledAssetOrFallbackJson()
            val bundledParsed = parseAndValidate(bundledJson) ?: return@withLock
            val prefs = settingsDataStore.preferencesFlow.first()
            val existingRules = dao.getAllRulesSnapshot()

            val needsApply = prefs.rulesetVersion.isBlank() ||
                compareVersions(bundledParsed.version, prefs.rulesetVersion) > 0 ||
                existingRules.isEmpty()

            if (needsApply) {
                applyPayloadToDatabase(bundledParsed)
                settingsDataStore.saveRulesetVersion(bundledParsed.version)
            }
        }
    }

    fun loadBundledAssetOrFallbackJson(): String {
        return try {
            context.assets.open("ruleset.json").bufferedReader().use { it.readText() }
        } catch (_: Exception) {
            AppPreferences.BUNDLED_RULESET_JSON
        }
    }

    fun parseAndValidate(rawJson: String): RemoteRulesetPayload? {
        return try {
            val payload = adapter.fromJson(rawJson) ?: return null
            if (payload.version.isBlank() || payload.apps.isEmpty()) return null
            if (payload.apps.any { it.packageName.isBlank() || it.viewIds.isEmpty() }) return null
            payload
        } catch (_: Exception) {
            null
        }
    }

    private fun compareVersions(a: String, b: String): Int {
        val partsA = a.removePrefix("v").split('.').mapNotNull { it.toIntOrNull() }
        val partsB = b.removePrefix("v").split('.').mapNotNull { it.toIntOrNull() }
        val maxLen = maxOf(partsA.size, partsB.size)
        for (i in 0 until maxLen) {
            val va = partsA.getOrElse(i) { 0 }
            val vb = partsB.getOrElse(i) { 0 }
            if (va != vb) return va.compareTo(vb)
        }
        return a.compareTo(b)
    }

    private suspend fun applyPayloadToDatabase(payload: RemoteRulesetPayload) {
        val existingByPkg = dao.getAllRulesSnapshot().associateBy { it.packageName }
        val updated = payload.apps.map { remote ->
            val prev = existingByPkg[remote.packageName]
            TargetAppRuleEntity(
                packageName = remote.packageName,
                displayName = remote.displayName.ifBlank { prev?.displayName ?: remote.packageName },
                feedLabel = remote.feedLabel,
                enabled = prev?.enabled ?: true,
                interventionMode = prev?.interventionMode ?: InterventionMode.OVERLAY,
                cooldownMs = prev?.cooldownMs ?: 800,
                homeTabLabel = remote.homeTabLabel.ifBlank { "Home" },
                viewIdsRaw = remote.viewIds.joinToString("|"),
                tabFallbackLabel = remote.tabContentDescription,
                snoozeUntilMs = prev?.snoozeUntilMs ?: 0L,
                allowOnceUntilMs = prev?.allowOnceUntilMs ?: 0L,
                isBuiltIn = prev?.isBuiltIn ?: (remote.packageName in FeedSurgeonDatabase.BUILT_IN_PACKAGE_NAMES),
                matchedSelectorCount = remote.viewIds.size,
                totalSelectorCount = remote.viewIds.size,
                isOutdated = false
            )
        }
        dao.upsertRules(updated)
    }
}
