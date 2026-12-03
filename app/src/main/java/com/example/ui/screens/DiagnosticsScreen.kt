package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.data.local.AppPreferences
import com.example.data.model.ProtectionStatus
import com.example.ui.MainUiState
import com.example.ui.components.OutloopHairlineDivider
import com.example.ui.components.OutloopPrimaryButton
import com.example.ui.components.OutloopSecondaryButton
import com.example.ui.components.OutloopSectionHeader
import com.example.ui.components.OutloopStaggeredEntrance
import com.example.ui.components.OutloopStatusBannerCard
import com.example.ui.components.OutloopSubScreenScaffold
import com.example.ui.components.OutloopSwitch
import com.example.ui.components.OutloopTonalCard
import com.example.ui.components.StatusBannerTone
import com.example.ui.theme.OutloopMetrics
import com.example.ui.theme.OutloopTheme

@Composable
fun DiagnosticsScreen(
    uiState: MainUiState,
    onRefreshHealth: () -> Unit,
    onSetEventCaptureEnabled: (Boolean) -> Unit,
    onShareEventLog: () -> Unit,
    onClearEventLog: () -> Unit,
    onShowToast: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val colors = OutloopTheme.colors
    val nowMs = uiState.currentTimeMs

    val accessibilityStatusLabel = when {
        uiState.isAccessibilityEnabled && uiState.isServiceConnected -> "Connected"
        uiState.isAccessibilityEnabled -> "Enabled, waiting to start"
        else -> "Off"
    }

    val lastConnectionLabel = when {
        uiState.lastConnectedAtMs > 0L -> {
            val minsAgo = ((nowMs - uiState.lastConnectedAtMs) / 60_000L).coerceAtLeast(0L)
            if (minsAgo == 0L) "Just now" else "$minsAgo min ago"
        }
        uiState.isServiceConnected -> "Just now"
        else -> "Never"
    }

    val protectionLabel = when (uiState.protectionStatus) {
        ProtectionStatus.OPERATIONAL -> "Guard is on"
        ProtectionStatus.PAUSED -> "Paused"
        ProtectionStatus.QUIET_HOURS -> "Quiet hours"
        ProtectionStatus.NO_APPS_ACTIVE -> "No apps picked"
        ProtectionStatus.SERVICE_DISCONNECTED -> "Waiting"
        ProtectionStatus.PERMISSION_NEEDED -> "Setup needed"
    }

    val quietHoursSummary = if (uiState.preferences.quietHoursEnabled) {
        "${AppPreferences.formatMinutesOfDay(uiState.preferences.quietStartMinutes)} \u2013 ${AppPreferences.formatMinutesOfDay(uiState.preferences.quietEndMinutes)}"
    } else {
        "Off"
    }

    OutloopSubScreenScaffold(
        onBack = onBack,
        bottomBar = {
            OutloopPrimaryButton(
                text = "Recheck",
                leadingIcon = Icons.Rounded.Refresh,
                onClick = {
                    onRefreshHealth()
                    val msg = when {
                        uiState.isAccessibilityEnabled && uiState.isServiceConnected ->
                            "Outloop is connected."
                        uiState.isAccessibilityEnabled ->
                            "Permission is on. Waiting for Android to start Outloop."
                        else ->
                            "Still waiting for Android permission."
                    }
                    onShowToast(msg)
                }
            )
        }
    ) {
        OutloopStaggeredEntrance(index = 0) {
            Text(
                text = "Connection & health",
                style = MaterialTheme.typography.displayLarge,
                color = colors.ink
            )
        }

        OutloopStaggeredEntrance(index = 1) {
            OutloopTonalCard(
                cornerRadius = OutloopMetrics.CardCornerRadius,
                contentPadding = PaddingValues(0.dp)
            ) {
                DiagnosticRow("Guard status", accessibilityStatusLabel)
                OutloopHairlineDivider()
                DiagnosticRow("Last active", lastConnectionLabel)
                OutloopHairlineDivider()
                DiagnosticRow("Watched apps", uiState.activeInstalledCount.toString())
                OutloopHairlineDivider()
                DiagnosticRow("Status", protectionLabel)
                OutloopHairlineDivider()
                DiagnosticRow("Open app", uiState.foregroundAppSummary)
                OutloopHairlineDivider()
                DiagnosticRow("Last spotted", uiState.lastDetectionSummary)
                OutloopHairlineDivider()
                DiagnosticRow("Last choice", uiState.lastInterventionOutcomeSummary)
                OutloopHairlineDivider()
                DiagnosticRow(
                    "Battery saver",
                    if (uiState.isBatteryOptimizationIgnored) "Allowed" else "Limited"
                )
                OutloopHairlineDivider()
                DiagnosticRow("Quiet hours", quietHoursSummary)
                OutloopHairlineDivider()
                DiagnosticRow(
                    "App list version",
                    uiState.preferences.rulesetVersion.ifBlank { AppPreferences.DEFAULT_RULESET_VERSION }
                )
                OutloopHairlineDivider()
                DiagnosticRow("App version", BuildConfig.VERSION_NAME)
            }
        }

        OutloopStaggeredEntrance(index = 2) {
            if (uiState.isAccessibilityEnabled && uiState.isServiceConnected) {
                OutloopStatusBannerCard(
                    tone = StatusBannerTone.SUCCESS,
                    icon = Icons.Rounded.CheckCircleOutline,
                    title = "Everything looks connected",
                    body = "Outloop is active and ready."
                )
            } else {
                OutloopStatusBannerCard(
                    tone = StatusBannerTone.WARNING,
                    icon = Icons.Outlined.WarningAmber,
                    title = if (uiState.isAccessibilityEnabled) {
                        "Waiting to start"
                    } else {
                        "Setup isn\u2019t finished"
                    },
                    body = "Turn on Outloop in Android Settings, then tap Recheck."
                )
            }
        }

        if (!uiState.isBatteryOptimizationIgnored) {
            OutloopStaggeredEntrance(index = 2) {
                OutloopSecondaryButton(
                    text = "Allow background",
                    leadingIcon = Icons.Outlined.BatteryChargingFull,
                    onClick = {
                        runCatching {
                            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                                val pm = context.getSystemService(PowerManager::class.java)
                                if (pm?.isIgnoringBatteryOptimizations(context.packageName) == false) {
                                    Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                        data = Uri.parse("package:${context.packageName}")
                                    }
                                } else {
                                    Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                                }
                            } else {
                                Intent(Settings.ACTION_SETTINGS)
                            }
                            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            context.startActivity(intent)
                        }
                    }
                )
            }
        }

        OutloopStaggeredEntrance(index = 3) {
            Column(verticalArrangement = Arrangement.spacedBy(OutloopMetrics.ItemSpacing)) {
                OutloopSectionHeader(text = "Activity log")
                OutloopTonalCard(
                    cornerRadius = OutloopMetrics.CardCornerRadius,
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = OutloopMetrics.NavRowMinHeight)
                            .padding(horizontal = OutloopMetrics.ListRowPaddingHorizontal, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Save activity log",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.ink
                            )
                            Text(
                                text = "Saves a local log on this phone only.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.secondaryInk
                            )
                        }
                        OutloopSwitch(
                            checked = uiState.preferences.eventCaptureEnabled,
                            onCheckedChange = onSetEventCaptureEnabled,
                            contentDescription = "Save activity log"
                        )
                    }
                }
            }
        }

        if (uiState.preferences.eventCaptureEnabled || uiState.eventLogSizeBytes > 0L) {
            OutloopStaggeredEntrance(index = 4) {
                OutloopTonalCard(
                    cornerRadius = OutloopMetrics.CardCornerRadius,
                    contentPadding = OutloopMetrics.CompactCardPadding
                ) {
                    val logSizeSummary = when {
                        uiState.eventLogSizeBytes <= 0L -> "Saved activity"
                        uiState.eventLogSizeBytes < 1024L -> "Saved activity (under 1 KB)"
                        else -> "Saved activity (${uiState.eventLogSizeBytes / 1024L} KB)"
                    }
                    Text(
                        text = logSizeSummary,
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.secondaryInk
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = uiState.eventLogPreview.ifBlank { "Nothing saved yet." },
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        color = colors.ink
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(modifier = Modifier.weight(1f)) {
                            OutloopSecondaryButton(
                                text = "Share",
                                leadingIcon = Icons.Outlined.Share,
                                onClick = onShareEventLog
                            )
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            OutloopSecondaryButton(
                                text = "Clear",
                                leadingIcon = Icons.Outlined.DeleteOutline,
                                onClick = onClearEventLog
                            )
                        }
                    }
                }
            }
        }

        Text(
            text = "Your messages and videos are never viewed or sent anywhere.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.secondaryInk
        )
    }
}

@Composable
private fun DiagnosticRow(
    label: String,
    value: String
) {
    val colors = OutloopTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .padding(horizontal = OutloopMetrics.ListRowPaddingHorizontal, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Normal),
            color = colors.ink,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.secondaryInk,
            textAlign = TextAlign.End
        )
    }
}
