package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.local.AppPreferences
import com.example.data.local.AppearanceMode
import com.example.data.model.InterventionMode
import com.example.data.repository.OutloopBackupPreview
import com.example.ui.MainUiState
import com.example.ui.components.OutloopHairlineDivider
import com.example.ui.components.OutloopListNavRow
import com.example.ui.components.OutloopModalSheet
import com.example.ui.components.OutloopPrimaryButton
import com.example.ui.components.OutloopRadioOptionCard
import com.example.ui.components.OutloopSecondaryButton
import com.example.ui.components.OutloopSectionHeader
import com.example.ui.components.OutloopSegmentedControl
import com.example.ui.components.OutloopStaggeredEntrance
import com.example.ui.components.OutloopStatusPill
import com.example.ui.components.OutloopSwitch
import com.example.ui.components.OutloopTabHeader
import com.example.ui.components.OutloopTonalCard
import com.example.ui.components.PillTone
import com.example.ui.components.outloopPressScale
import com.example.ui.components.rememberOutloopHaptic
import com.example.ui.theme.OutloopMetrics
import com.example.ui.theme.OutloopTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(
    uiState: MainUiState,
    onOpenManageApps: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onSelectDefaultMode: (InterventionMode) -> Unit,
    onSelectAppearanceMode: (AppearanceMode) -> Unit,
    onSetReclaimedSeconds: (Int) -> Unit,
    onSetHapticFeedback: (Boolean) -> Unit,
    onSetShowBanner: (Boolean) -> Unit,
    onClearHistory: () -> Unit,
    onShowToast: (String) -> Unit,
    onSetPushNotificationsEnabled: (Boolean) -> Unit = {},
    onSetDailySummaryNotificationsEnabled: (Boolean) -> Unit = {},
    onSendTestNotification: () -> Boolean = { false },
    onRefreshProtectionHealth: () -> Unit = {},
    onSetQuietHours: (Boolean, Int, Int) -> Unit = { _, _, _ -> },
    onSetDailyBudget: (Int) -> Unit = {},
    onExportBackupUri: (Uri, (String) -> Unit) -> Unit = { _, cb -> cb("Backup saved.") },
    onExportSampleBackupUri: (Uri, (String) -> Unit) -> Unit = { _, cb -> cb("Sample backup saved.") },
    onInspectBackupUri: (Uri, (OutloopBackupPreview?, String?, String?) -> Unit) -> Unit = { _, cb ->
        cb(null, null, "Backup unavailable")
    },
    onRestoreBackupJson: (String, (String) -> Unit) -> Unit = { _, cb -> cb("Backup restored.") },
    bottomContentPadding: Dp = OutloopMetrics.BottomNavContentPadding
) {
    val context = LocalContext.current
    val colors = OutloopTheme.colors
    val haptic = rememberOutloopHaptic()
    val privacyPolicyUrl = stringResource(R.string.privacy_policy_url)

    var showDefaultResponseSheet by rememberSaveable { mutableStateOf(false) }
    var showQuietHoursSheet by rememberSaveable { mutableStateOf(false) }
    var showDailyBudgetSheet by rememberSaveable { mutableStateOf(false) }
    var showClearHistorySheet by rememberSaveable { mutableStateOf(false) }
    var pendingBackupPreview by remember { mutableStateOf<OutloopBackupPreview?>(null) }
    var pendingBackupJson by remember { mutableStateOf<String?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onRefreshProtectionHealth()
        onSetPushNotificationsEnabled(granted)
        if (!granted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            }
        }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            onExportBackupUri(uri, onShowToast)
        }
    }

    val exportSampleBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            onExportSampleBackupUri(uri, onShowToast)
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onInspectBackupUri(uri) { preview, rawJson, error ->
                if (preview != null && rawJson != null) {
                    pendingBackupPreview = preview
                    pendingBackupJson = rawJson
                } else {
                    onShowToast(error ?: "Couldn\u2019t read that backup file.")
                }
            }
        }
    }

    val selectedSeconds = when (uiState.preferences.reclaimedSecondsPerCut) {
        in 0..90 -> 60
        in 91..150 -> 120
        in 151..240 -> 180
        else -> 300
    }

    val quietHoursValueText = if (uiState.preferences.quietHoursEnabled) {
        "${AppPreferences.formatMinutesOfDay(uiState.preferences.quietStartMinutes)} \u2013 ${AppPreferences.formatMinutesOfDay(uiState.preferences.quietEndMinutes)}"
    } else {
        "Off"
    }

    val dailyTargetValueText = if (uiState.preferences.dailyBudgetCuts > 0) {
        "${uiState.preferences.dailyBudgetCuts} / day"
    } else {
        "Off"
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = OutloopMetrics.MaxContentWidth)
                .testTag("settings_list"),
            contentPadding = PaddingValues(
                start = OutloopMetrics.ScreenHorizontalPadding,
                end = OutloopMetrics.ScreenHorizontalPadding,
                top = OutloopMetrics.ScreenTopPadding,
                bottom = bottomContentPadding
            ),
            verticalArrangement = Arrangement.spacedBy(OutloopMetrics.SectionSpacing)
        ) {
            item {
                OutloopTabHeader(title = "Settings")
            }

            // Group 1: Guard
            item {
                OutloopStaggeredEntrance(index = 0) {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        OutloopSectionHeader(text = "Guard")
                        OutloopTonalCard(
                            cornerRadius = OutloopMetrics.CardCornerRadius,
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = OutloopMetrics.NavRowMinHeight)
                                    .padding(
                                        horizontal = OutloopMetrics.ListRowPaddingHorizontal,
                                        vertical = OutloopMetrics.ListRowPaddingVertical
                                    ),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Shield,
                                    contentDescription = null,
                                    tint = colors.primaryTint,
                                    modifier = Modifier.size(19.dp)
                                )
                                Text(
                                    text = "Guard status",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Normal
                                    ),
                                    color = colors.ink,
                                    modifier = Modifier.weight(1f)
                                )
                                when {
                                    uiState.isAccessibilityEnabled && uiState.isServiceConnected -> {
                                        OutloopStatusPill(
                                            text = "Connected",
                                            tone = PillTone.SUCCESS,
                                            leadingIcon = Icons.Rounded.Check
                                        )
                                    }
                                    uiState.isAccessibilityEnabled -> {
                                        OutloopStatusPill(
                                            text = "Waiting",
                                            tone = PillTone.WARNING
                                        )
                                    }
                                    else -> {
                                        OutloopStatusPill(
                                            text = "Off",
                                            tone = PillTone.WARNING
                                        )
                                    }
                                }
                            }
                            OutloopHairlineDivider()
                            OutloopListNavRow(
                                title = "Guarded apps",
                                leadingIcon = Icons.Outlined.Apps,
                                valueText = uiState.activeInstalledCount.toString(),
                                onClick = onOpenManageApps,
                                modifier = Modifier.testTag("settings_protected_apps")
                            )
                            OutloopHairlineDivider()
                            OutloopListNavRow(
                                title = "Default response",
                                leadingIcon = Icons.Outlined.Tune,
                                valueText = uiState.preferences.defaultInterventionMode.shortLabel,
                                onClick = { showDefaultResponseSheet = true },
                                modifier = Modifier.testTag("settings_default_response")
                            )
                            OutloopHairlineDivider()
                            OutloopListNavRow(
                                title = "Quiet hours",
                                leadingIcon = Icons.Outlined.Bedtime,
                                valueText = quietHoursValueText,
                                onClick = { showQuietHoursSheet = true },
                                modifier = Modifier.testTag("settings_quiet_hours")
                            )
                            OutloopHairlineDivider()
                            OutloopListNavRow(
                                title = "Daily pause target",
                                leadingIcon = Icons.Outlined.Flag,
                                valueText = dailyTargetValueText,
                                onClick = { showDailyBudgetSheet = true },
                                modifier = Modifier.testTag("settings_daily_budget")
                            )
                        }
                    }
                }
            }

            // Group 2: Appearance & Preferences
            item {
                OutloopStaggeredEntrance(index = 1) {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        OutloopSectionHeader(text = "Appearance")
                        OutloopTonalCard(
                            cornerRadius = OutloopMetrics.CardCornerRadius,
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                OutloopSegmentedControl(
                                    options = listOf(
                                        AppearanceMode.LIGHT to AppearanceMode.LIGHT.label,
                                        AppearanceMode.DARK to AppearanceMode.DARK.label,
                                        AppearanceMode.SYSTEM to AppearanceMode.SYSTEM.label
                                    ),
                                    selected = uiState.preferences.appearanceMode,
                                    onSelect = onSelectAppearanceMode,
                                    modifier = Modifier.testTag("settings_appearance_selector")
                                )
                            }
                            OutloopHairlineDivider()
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Time saved per pause",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Normal
                                    ),
                                    color = colors.ink,
                                    modifier = Modifier.padding(horizontal = 2.dp)
                                )
                                OutloopSegmentedControl(
                                    options = listOf(
                                        60 to "1 min",
                                        120 to "2 min",
                                        180 to "3 min",
                                        300 to "5 min"
                                    ),
                                    selected = selectedSeconds,
                                    onSelect = onSetReclaimedSeconds,
                                    modifier = Modifier.testTag("settings_estimate_selector")
                                )
                            }
                            OutloopHairlineDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = OutloopMetrics.NavRowMinHeight)
                                    .padding(horizontal = OutloopMetrics.ListRowPaddingHorizontal, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Vibration,
                                    contentDescription = null,
                                    tint = colors.primaryTint,
                                    modifier = Modifier.size(19.dp)
                                )
                                Text(
                                    text = "Touch feedback",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Normal
                                    ),
                                    color = colors.ink,
                                    modifier = Modifier.weight(1f)
                                )
                                OutloopSwitch(
                                    checked = uiState.preferences.hapticFeedbackEnabled,
                                    onCheckedChange = onSetHapticFeedback,
                                    contentDescription = "Touch feedback",
                                    modifier = Modifier.testTag("settings_haptics_switch")
                                )
                            }
                            OutloopHairlineDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = OutloopMetrics.NavRowMinHeight)
                                    .padding(horizontal = OutloopMetrics.ListRowPaddingHorizontal, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.NotificationsNone,
                                    contentDescription = null,
                                    tint = colors.primaryTint,
                                    modifier = Modifier.size(19.dp)
                                )
                                Text(
                                    text = "In-app undo bar",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Normal
                                    ),
                                    color = colors.ink,
                                    modifier = Modifier.weight(1f)
                                )
                                OutloopSwitch(
                                    checked = uiState.preferences.showInterventionBanner,
                                    onCheckedChange = onSetShowBanner,
                                    contentDescription = "In-app undo bar",
                                    modifier = Modifier.testTag("settings_notifications_switch")
                                )
                            }
                        }
                    }
                }
            }

            // Group 2b: Push notifications
            item {
                val pushActive = uiState.isNotificationPermissionGranted && uiState.preferences.pushNotificationsEnabled
                OutloopStaggeredEntrance(index = 2) {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        OutloopSectionHeader(text = "Notifications")
                        OutloopTonalCard(
                            cornerRadius = OutloopMetrics.CardCornerRadius,
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = OutloopMetrics.NavRowMinHeight)
                                    .padding(horizontal = OutloopMetrics.ListRowPaddingHorizontal, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.NotificationsNone,
                                    contentDescription = null,
                                    tint = colors.primaryTint,
                                    modifier = Modifier.size(19.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Push notifications",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Normal
                                        ),
                                        color = colors.ink
                                    )
                                    Text(
                                        text = if (!uiState.isNotificationPermissionGranted) {
                                            "Permission needed on this phone"
                                        } else {
                                            "Goal updates & break reminders"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.secondaryInk
                                    )
                                }
                                OutloopSwitch(
                                    checked = pushActive,
                                    onCheckedChange = { wantEnabled ->
                                        if (wantEnabled &&
                                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                            !uiState.isNotificationPermissionGranted
                                        ) {
                                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        } else {
                                            onSetPushNotificationsEnabled(wantEnabled)
                                        }
                                    },
                                    contentDescription = "Push notifications",
                                    modifier = Modifier.testTag("settings_push_notifications_switch")
                                )
                            }
                            if (pushActive) {
                                OutloopHairlineDivider()
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = OutloopMetrics.NavRowMinHeight)
                                        .padding(horizontal = OutloopMetrics.ListRowPaddingHorizontal, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Schedule,
                                        contentDescription = null,
                                        tint = colors.primaryTint,
                                        modifier = Modifier.size(19.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Daily check-in",
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.Normal
                                            ),
                                            color = colors.ink
                                        )
                                        Text(
                                            text = "Evening recap around 8:00 PM",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.secondaryInk
                                        )
                                    }
                                    OutloopSwitch(
                                        checked = uiState.preferences.dailySummaryNotificationsEnabled,
                                        onCheckedChange = onSetDailySummaryNotificationsEnabled,
                                        contentDescription = "Daily check-in",
                                        modifier = Modifier.testTag("settings_daily_summary_switch")
                                    )
                                }
                            }
                            OutloopHairlineDivider()
                            OutloopListNavRow(
                                title = "Send test notification",
                                leadingIcon = Icons.Outlined.NotificationsActive,
                                valueText = "Test",
                                onClick = {
                                    haptic()
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        !uiState.isNotificationPermissionGranted
                                    ) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        val sent = onSendTestNotification()
                                        onShowToast(
                                            if (sent) {
                                                "Test notification sent."
                                            } else {
                                                "Turn on phone notifications to see alerts."
                                            }
                                        )
                                    }
                                },
                                modifier = Modifier.testTag("settings_send_test_notification")
                            )
                        }
                    }
                }
            }

            // Group 3: Privacy and permissions
            item {
                OutloopStaggeredEntrance(index = 2) {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        OutloopSectionHeader(text = "Privacy & setup")
                        OutloopTonalCard(
                            cornerRadius = OutloopMetrics.CardCornerRadius,
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            OutloopListNavRow(
                                title = "Phone permission",
                                leadingIcon = Icons.Outlined.AccessibilityNew,
                                trailingBadge = if (!uiState.isAccessibilityEnabled) {
                                    {
                                        OutloopStatusPill(text = "Needed", tone = PillTone.WARNING)
                                    }
                                } else {
                                    null
                                },
                                onClick = {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            }
                                        )
                                    }
                                }
                            )
                            OutloopHairlineDivider()
                            OutloopListNavRow(
                                title = "How Outloop works",
                                leadingIcon = Icons.Outlined.Visibility,
                                onClick = onOpenPrivacy,
                                modifier = Modifier.testTag("settings_privacy")
                            )
                            OutloopHairlineDivider()
                            OutloopListNavRow(
                                title = "Privacy policy",
                                leadingIcon = Icons.Outlined.Description,
                                onClick = {
                                    val opened = runCatching {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, Uri.parse(privacyPolicyUrl)).apply {
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            }
                                        )
                                        true
                                    }.getOrDefault(false)
                                    if (!opened) {
                                        onShowToast("No browser available. Open How Outloop works for privacy details.")
                                    }
                                }
                            )
                            OutloopHairlineDivider()
                            OutloopListNavRow(
                                title = "Connection & health",
                                leadingIcon = Icons.Outlined.HealthAndSafety,
                                onClick = onOpenDiagnostics,
                                modifier = Modifier.testTag("settings_diagnostics")
                            )
                            OutloopHairlineDivider()
                            OutloopListNavRow(
                                title = "About Outloop",
                                leadingIcon = Icons.Outlined.Info,
                                valueText = BuildConfig.VERSION_NAME,
                                onClick = {
                                    onShowToast("Outloop ${BuildConfig.VERSION_NAME} \u00B7 Focus helper")
                                }
                            )
                        }
                    }
                }
            }

            // Group 4: Data & Local Backups
            item {
                OutloopStaggeredEntrance(index = 3) {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        OutloopSectionHeader(text = "Data")
                        OutloopTonalCard(
                            cornerRadius = OutloopMetrics.CardCornerRadius,
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            OutloopListNavRow(
                                title = "Save backup",
                                leadingIcon = Icons.Outlined.Download,
                                valueText = "File",
                                onClick = {
                                    haptic()
                                    val dateStamp = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                                    exportBackupLauncher.launch("outloop-backup-$dateStamp.json")
                                },
                                modifier = Modifier.testTag("settings_export_backup")
                            )
                            OutloopHairlineDivider()
                            OutloopListNavRow(
                                title = "Restore backup",
                                leadingIcon = Icons.Outlined.Upload,
                                onClick = {
                                    haptic()
                                    importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                },
                                modifier = Modifier.testTag("settings_restore_backup")
                            )
                            OutloopHairlineDivider()
                            OutloopListNavRow(
                                title = "Save sample backup",
                                leadingIcon = Icons.Outlined.Description,
                                valueText = "Sample",
                                onClick = {
                                    haptic()
                                    exportSampleBackupLauncher.launch("outloop-sample-backup.json")
                                },
                                modifier = Modifier.testTag("settings_export_sample_backup")
                            )
                            OutloopHairlineDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = OutloopMetrics.NavRowMinHeight)
                                    .clickable {
                                        haptic()
                                        showClearHistorySheet = true
                                    }
                                    .padding(horizontal = OutloopMetrics.ListRowPaddingHorizontal)
                                    .testTag("settings_clear_history_button"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = null,
                                    tint = colors.destructive,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.size(8.dp))
                                Text(
                                    text = "Clear history",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Normal
                                    ),
                                    color = colors.destructive
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDefaultResponseSheet) {
        OutloopModalSheet(
            title = "Default response",
            onDismiss = { showDefaultResponseSheet = false }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(OutloopMetrics.ItemSpacing)) {
                listOf(
                    InterventionMode.OVERLAY,
                    InterventionMode.BACK,
                    InterventionMode.HOME_TAB
                ).forEach { mode ->
                    OutloopRadioOptionCard(
                        title = mode.shortLabel,
                        subtitle = mode.explanation,
                        selected = uiState.preferences.defaultInterventionMode == mode,
                        onClick = { onSelectDefaultMode(mode) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            OutloopPrimaryButton(
                text = "Done",
                leadingIcon = Icons.Rounded.Check,
                onClick = { showDefaultResponseSheet = false }
            )
        }
    }

    if (showQuietHoursSheet) {
        QuietHoursSheet(
            initialEnabled = uiState.preferences.quietHoursEnabled,
            initialStartMinutes = uiState.preferences.quietStartMinutes,
            initialEndMinutes = uiState.preferences.quietEndMinutes,
            onSave = { enabled, startMin, endMin ->
                onSetQuietHours(enabled, startMin, endMin)
                showQuietHoursSheet = false
                onShowToast(
                    if (enabled) {
                        "Quiet hours set for ${AppPreferences.formatMinutesOfDay(startMin)} \u2013 ${AppPreferences.formatMinutesOfDay(endMin)}."
                    } else {
                        "Quiet hours turned off."
                    }
                )
            },
            onDismiss = { showQuietHoursSheet = false }
        )
    }

    if (showDailyBudgetSheet) {
        DailyBudgetSheet(
            selectedBudget = uiState.preferences.dailyBudgetCuts,
            onSelectBudget = { cuts ->
                onSetDailyBudget(cuts)
                showDailyBudgetSheet = false
                onShowToast(
                    if (cuts > 0) "Daily pause target set to $cuts feeds." else "Daily pause target turned off."
                )
            },
            onDismiss = { showDailyBudgetSheet = false }
        )
    }

    if (pendingBackupPreview != null && pendingBackupJson != null) {
        val preview = pendingBackupPreview!!
        val formattedDate = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
            .format(Date(preview.exportedAtMs))
        OutloopModalSheet(
            title = "Restore this backup?",
            onDismiss = {
                pendingBackupPreview = null
                pendingBackupJson = null
            }
        ) {
            Text(
                text = "Saved on $formattedDate. Includes ${preview.ruleCount} apps" +
                    (if (preview.customRuleCount > 0) " (${preview.customRuleCount} added by you)" else "") +
                    " and ${preview.eventCount} saved pauses.",
                style = MaterialTheme.typography.bodyLarge,
                color = colors.secondaryInk
            )
            OutloopPrimaryButton(
                text = "Restore",
                leadingIcon = Icons.Outlined.Upload,
                onClick = {
                    val jsonToRestore = pendingBackupJson!!
                    pendingBackupPreview = null
                    pendingBackupJson = null
                    onRestoreBackupJson(jsonToRestore, onShowToast)
                },
                modifier = Modifier.testTag("confirm_restore_backup_button")
            )
            OutloopSecondaryButton(
                text = "Cancel",
                leadingIcon = Icons.Rounded.Close,
                onClick = {
                    pendingBackupPreview = null
                    pendingBackupJson = null
                }
            )
        }
    }

    if (showClearHistorySheet) {
        OutloopModalSheet(
            title = "Clear history?",
            onDismiss = { showClearHistorySheet = false }
        ) {
            Text(
                text = "This removes your pause counts and insights from this device. It can\u2019t be undone.",
                style = MaterialTheme.typography.bodyLarge,
                color = colors.secondaryInk
            )
            val destructiveInteraction = remember { MutableInteractionSource() }
            Button(
                onClick = {
                    haptic()
                    onClearHistory()
                    showClearHistorySheet = false
                    onShowToast("History cleared.")
                },
                interactionSource = destructiveInteraction,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.destructive,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .outloopPressScale(destructiveInteraction)
                    .fillMaxWidth()
                    .heightIn(min = OutloopMetrics.ButtonMinHeight)
                    .testTag("confirm_clear_history_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    text = "Clear history",
                    style = MaterialTheme.typography.titleMedium
                )
            }
            OutloopSecondaryButton(
                text = "Cancel",
                leadingIcon = Icons.Rounded.Close,
                onClick = { showClearHistorySheet = false }
            )
        }
    }
}

@Composable
private fun QuietHoursSheet(
    initialEnabled: Boolean,
    initialStartMinutes: Int,
    initialEndMinutes: Int,
    onSave: (Boolean, Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = OutloopTheme.colors
    var enabled by rememberSaveable { mutableStateOf(initialEnabled) }
    var startMinutes by rememberSaveable { mutableIntStateOf(initialStartMinutes) }
    var endMinutes by rememberSaveable { mutableIntStateOf(initialEndMinutes) }

    OutloopModalSheet(
        title = "Quiet hours",
        onDismiss = onDismiss
    ) {
        Text(
            text = "Outloop steps back automatically during your chosen rest window.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.secondaryInk
        )

        OutloopTonalCard(
            cornerRadius = OutloopMetrics.SubCardCornerRadius,
            contentPadding = PaddingValues(horizontal = OutloopMetrics.ListRowPaddingHorizontal, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Enable quiet hours",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.ink
                )
                OutloopSwitch(
                    checked = enabled,
                    onCheckedChange = { enabled = it },
                    contentDescription = "Enable quiet hours",
                    modifier = Modifier.testTag("quiet_hours_switch")
                )
            }
        }

        if (enabled) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "10p\u20137a" to (22 * 60 to 7 * 60),
                    "11p\u20138a" to (23 * 60 to 8 * 60),
                    "9p\u20136a" to (21 * 60 to 6 * 60)
                ).forEach { (label, range) ->
                    val active = startMinutes == range.first && endMinutes == range.second
                    Surface(
                        shape = CircleShape,
                        color = if (active) colors.primaryTint else colors.surfaceElevated,
                        border = BorderStroke(1.dp, colors.hairlineBorder),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(CircleShape)
                            .clickable {
                                startMinutes = range.first
                                endMinutes = range.second
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) colors.onPrimaryTint else colors.ink
                            )
                        }
                    }
                }
            }

            TimeStepperRow(
                label = "Starts at",
                minutesOfDay = startMinutes,
                onChange = { startMinutes = it }
            )
            TimeStepperRow(
                label = "Ends at",
                minutesOfDay = endMinutes,
                onChange = { endMinutes = it }
            )
        }

        Spacer(modifier = Modifier.height(4.dp))
        OutloopPrimaryButton(
            text = "Save schedule",
            leadingIcon = Icons.Rounded.Check,
            onClick = { onSave(enabled, startMinutes, endMinutes) },
            modifier = Modifier.testTag("save_quiet_hours_button")
        )
    }
}

@Composable
private fun TimeStepperRow(
    label: String,
    minutesOfDay: Int,
    onChange: (Int) -> Unit
) {
    val colors = OutloopTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(OutloopMetrics.SubCardCornerRadius))
            .background(colors.surfaceCard)
            .border(1.dp, colors.hairlineBorder, RoundedCornerShape(OutloopMetrics.SubCardCornerRadius))
            .padding(horizontal = OutloopMetrics.ListRowPaddingHorizontal, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = colors.secondaryInk
            )
            Text(
                text = AppPreferences.formatMinutesOfDay(minutesOfDay),
                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                color = colors.ink
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            StepCircleIconButton(
                icon = Icons.Rounded.Remove,
                contentDescription = "Earlier $label",
                onClick = { onChange((minutesOfDay - 30 + 1440) % 1440) }
            )
            StepCircleIconButton(
                icon = Icons.Rounded.Add,
                contentDescription = "Later $label",
                onClick = { onChange((minutesOfDay + 30) % 1440) }
            )
        }
    }
}

@Composable
private fun StepCircleIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    val colors = OutloopTheme.colors
    val haptic = rememberOutloopHaptic()
    val interactionSource = remember { MutableInteractionSource() }
    // Keeps 48dp minimum touch target with a compact 36dp visual button circle
    Box(
        modifier = Modifier
            .outloopPressScale(interactionSource, 0.92f)
            .size(48.dp)
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) {
                haptic()
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(colors.surfaceElevated)
                .border(1.dp, colors.hairlineBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = colors.ink,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun DailyBudgetSheet(
    selectedBudget: Int,
    onSelectBudget: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = OutloopTheme.colors
    OutloopModalSheet(
        title = "Daily pause target",
        onDismiss = onDismiss
    ) {
        Text(
            text = "Track your daily pauses with a calm goal ring on Home.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.secondaryInk
        )
        Column(verticalArrangement = Arrangement.spacedBy(OutloopMetrics.ItemSpacing)) {
            listOf(
                0 to ("Off" to "Count pauses without a daily target."),
                5 to ("5 pauses" to "Light daily awareness."),
                10 to ("10 pauses" to "Balanced everyday intention."),
                15 to ("15 pauses" to "Steady redirection throughout the day."),
                20 to ("20 pauses" to "High-frequency habit reset.")
            ).forEach { (value, copy) ->
                OutloopRadioOptionCard(
                    title = copy.first,
                    subtitle = copy.second,
                    selected = selectedBudget == value,
                    onClick = { onSelectBudget(value) },
                    modifier = Modifier.testTag("budget_option_$value")
                )
            }
        }
    }
}
