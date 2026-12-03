package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.local.TargetAppRuleEntity
import com.example.data.model.InterventionMode
import com.example.service.AccessibilityStatusHelper
import com.example.ui.components.OutloopAppMonogramBadge
import com.example.ui.components.OutloopBackButton
import com.example.ui.components.OutloopHairlineDivider
import com.example.ui.components.OutloopIconBadge
import com.example.ui.components.OutloopMark
import com.example.ui.components.OutloopModalSheet
import com.example.ui.components.OutloopPauseOverlayCard
import com.example.ui.components.OutloopPrimaryButton
import com.example.ui.components.OutloopRadioOptionCard
import com.example.ui.components.OutloopSecondaryButton
import com.example.ui.components.OutloopSimulatedFeedBackdrop
import com.example.ui.components.OutloopSimulationOverlay
import com.example.ui.components.OutloopStaggeredEntrance
import com.example.ui.components.OutloopStatusBannerCard
import com.example.ui.components.OutloopStatusPill
import com.example.ui.components.OutloopStepCircleBadge
import com.example.ui.components.OutloopSwitch
import com.example.ui.components.OutloopTextButton
import com.example.ui.components.OutloopTonalCard
import com.example.ui.components.PillTone
import com.example.ui.components.StatusBannerTone
import com.example.ui.theme.OutloopMetrics
import com.example.ui.theme.OutloopTheme
import kotlinx.coroutines.delay

enum class OnboardingStep {
    PRIVACY,
    CHOOSE_APPS,
    STYLE,
    ALLOW_ACCESS,
    CHECKING,
    PROBLEM,
    READY
}

@Composable
fun OnboardingScreen(
    rules: List<TargetAppRuleEntity>,
    installedPackages: Set<String>,
    defaultMode: InterventionMode,
    isAccessibilityEnabled: Boolean,
    isServiceConnected: Boolean,
    isBatteryOptimizationIgnored: Boolean,
    isNotificationPermissionGranted: Boolean,
    pushNotificationsEnabled: Boolean = true,
    onSetPushNotificationsEnabled: (Boolean) -> Unit = {},
    onRefreshProtectionHealth: () -> Unit,
    onToggleApp: (String, Boolean) -> Unit,
    onSelectDefaultMode: (InterventionMode) -> Unit,
    onAcceptDisclosure: () -> Unit,
    onDeclineDisclosure: () -> Unit,
    onOpenPrivacyDetails: () -> Unit,
    onCompleteOnboarding: () -> Unit,
    onGoToSettings: () -> Unit,
    hasScannedInstalledApps: Boolean = true,
    onBackOut: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val colors = OutloopTheme.colors
    val easing = remember { CubicBezierEasing(0.2f, 0f, 0f, 1f) }

    var step by rememberSaveable { mutableStateOf(OnboardingStep.PRIVACY) }
    var awaitingPermissionReturn by rememberSaveable { mutableStateOf(false) }
    var hasRequestedNotificationPermission by rememberSaveable { mutableStateOf(false) }
    var checkAttemptKey by rememberSaveable { mutableIntStateOf(0) }
    var showWhySheet by rememberSaveable { mutableStateOf(false) }
    var showSimulationOverlay by rememberSaveable { mutableStateOf(false) }
    var simulationFeedback by remember { mutableStateOf<String?>(null) }

    val sampleRule = remember(rules, installedPackages) {
        rules.firstOrNull { it.enabled && (it.packageName in installedPackages || !it.isBuiltIn) }
            ?: rules.firstOrNull { it.enabled }
            ?: rules.firstOrNull()
    }
    val sampleAppName = sampleRule?.displayName ?: "Instagram"
    val sampleFeedLabel = sampleRule?.feedLabel ?: "Reels"

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onRefreshProtectionHealth()
        onSetPushNotificationsEnabled(granted)
    }

    // Re-check Accessibility permission when returning from Android Settings
    DisposableEffect(lifecycleOwner, step, awaitingPermissionReturn) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                onRefreshProtectionHealth()
                val enabledNow = AccessibilityStatusHelper.isServiceEnabled(context)
                if ((step == OnboardingStep.ALLOW_ACCESS || step == OnboardingStep.PROBLEM) && awaitingPermissionReturn) {
                    awaitingPermissionReturn = false
                    if (enabledNow) {
                        step = OnboardingStep.CHECKING
                        checkAttemptKey++
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Real-time transition if Accessibility turns on while in ALLOW_ACCESS or PROBLEM (e.g. split-screen)
    LaunchedEffect(step, isAccessibilityEnabled, isServiceConnected) {
        if ((step == OnboardingStep.ALLOW_ACCESS || step == OnboardingStep.PROBLEM) && isAccessibilityEnabled) {
            awaitingPermissionReturn = false
            step = if (isServiceConnected) OnboardingStep.READY else OnboardingStep.CHECKING
            if (step == OnboardingStep.CHECKING) checkAttemptKey++
        } else if (step == OnboardingStep.CHECKING && isAccessibilityEnabled && isServiceConnected) {
            delay(350L)
            step = OnboardingStep.READY
        }
    }

    // Probe real service connection while in CHECKING state
    LaunchedEffect(step, checkAttemptKey) {
        if (step == OnboardingStep.CHECKING) {
            var waitedMs = 0L
            while (waitedMs < 1800L) {
                delay(250L)
                waitedMs += 250L
                val enabledNow = AccessibilityStatusHelper.isServiceEnabled(context)
                if (enabledNow && isServiceConnected) {
                    delay(400L)
                    step = OnboardingStep.READY
                    return@LaunchedEffect
                }
            }
            val finalEnabled = AccessibilityStatusHelper.isServiceEnabled(context)
            step = if (finalEnabled && isServiceConnected) {
                OnboardingStep.READY
            } else {
                OnboardingStep.PROBLEM
            }
        }
    }

    BackHandler(enabled = step != OnboardingStep.PRIVACY || onBackOut != null) {
        when (step) {
            OnboardingStep.PRIVACY -> onBackOut?.invoke()
            OnboardingStep.CHOOSE_APPS -> step = OnboardingStep.PRIVACY
            OnboardingStep.STYLE -> step = OnboardingStep.CHOOSE_APPS
            OnboardingStep.ALLOW_ACCESS -> step = OnboardingStep.STYLE
            OnboardingStep.CHECKING -> step = OnboardingStep.ALLOW_ACCESS
            OnboardingStep.PROBLEM -> step = OnboardingStep.ALLOW_ACCESS
            OnboardingStep.READY -> step = OnboardingStep.ALLOW_ACCESS
        }
    }

    val openAccessibilitySettings = {
        awaitingPermissionReturn = true
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }
        Unit
    }

    val openBatterySettings = {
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
        Unit
    }

    val openNotificationSettings = {
        runCatching {
            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                }
            } else {
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.parse("package:${context.packageName}")
                }
            }
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
        Unit
    }

    AnimatedContent(
        targetState = step,
        transitionSpec = {
            val forward = targetState.ordinal >= initialState.ordinal
            (fadeIn(tween(220, easing = easing)) + slideInHorizontally(
                animationSpec = tween(260, easing = easing)
            ) { width -> if (forward) width / 5 else -width / 5 }) togetherWith
                (fadeOut(tween(180, easing = easing)) + slideOutHorizontally(
                    animationSpec = tween(240, easing = easing)
                ) { width -> if (forward) -width / 5 else width / 5 })
        },
        label = "outloopOnboardingStep",
        modifier = Modifier.fillMaxSize()
    ) { currentStep ->
        val stepIndex = when (currentStep) {
            OnboardingStep.PRIVACY -> 1
            OnboardingStep.CHOOSE_APPS -> 2
            OnboardingStep.STYLE -> 3
            OnboardingStep.ALLOW_ACCESS,
            OnboardingStep.CHECKING,
            OnboardingStep.PROBLEM,
            OnboardingStep.READY -> 4
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = OutloopMetrics.MaxContentWidth)
            ) {
                if (currentStep != OnboardingStep.READY) {
                    OnboardingTopBar(
                        currentStep = stepIndex,
                        totalSteps = 4,
                        showBack = currentStep != OnboardingStep.CHECKING &&
                            (currentStep != OnboardingStep.PRIVACY || onBackOut != null),
                        onBack = {
                            when (currentStep) {
                                OnboardingStep.PRIVACY -> onBackOut?.invoke()
                                OnboardingStep.CHOOSE_APPS -> step = OnboardingStep.PRIVACY
                                OnboardingStep.STYLE -> step = OnboardingStep.CHOOSE_APPS
                                OnboardingStep.ALLOW_ACCESS,
                                OnboardingStep.PROBLEM -> step = OnboardingStep.STYLE
                                else -> step = OnboardingStep.ALLOW_ACCESS
                            }
                        }
                    )
                }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                                .padding(
                                    horizontal = OutloopMetrics.ScreenHorizontalPadding,
                                    vertical = OutloopMetrics.SectionSpacing
                                ),
                            verticalArrangement = Arrangement.spacedBy(OutloopMetrics.SectionSpacing)
                        ) {
                            when (currentStep) {
                                OnboardingStep.PRIVACY -> {
                                    PrivacyConsentContent(onOpenPrivacyDetails = onOpenPrivacyDetails)
                                }

                                OnboardingStep.CHOOSE_APPS -> {
                                    ChooseAppsContent(
                                        rules = rules,
                                        installedPackages = installedPackages,
                                        hasScannedInstalledApps = hasScannedInstalledApps,
                                        onToggleApp = onToggleApp
                                    )
                                }

                                OnboardingStep.STYLE -> {
                                    HowItStepsInContent(
                                        selectedMode = defaultMode,
                                        previewAppName = sampleAppName,
                                        previewFeedLabel = sampleFeedLabel,
                                        onSelectMode = onSelectDefaultMode,
                                        onOpenSimulation = { showSimulationOverlay = true }
                                    )
                                }

                                OnboardingStep.ALLOW_ACCESS -> {
                                    val notificationsOn = isNotificationPermissionGranted && pushNotificationsEnabled
                                    AllowAccessWaitingContent(
                                        isBatteryOptimizationIgnored = isBatteryOptimizationIgnored,
                                        notificationsEnabled = notificationsOn,
                                        onToggleBackground = { openBatterySettings() },
                                        onToggleNotifications = { wantEnabled ->
                                            if (wantEnabled) {
                                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                                    !isNotificationPermissionGranted
                                                ) {
                                                    if (!hasRequestedNotificationPermission) {
                                                        hasRequestedNotificationPermission = true
                                                        notificationPermissionLauncher.launch(
                                                            Manifest.permission.POST_NOTIFICATIONS
                                                        )
                                                    } else {
                                                        openNotificationSettings()
                                                    }
                                                } else {
                                                    onSetPushNotificationsEnabled(true)
                                                }
                                            } else {
                                                onSetPushNotificationsEnabled(false)
                                            }
                                        }
                                    )
                                }

                                OnboardingStep.CHECKING -> {
                                    AllowAccessCheckingContent(
                                        rules = rules,
                                        installedPackages = installedPackages
                                    )
                                }

                                OnboardingStep.PROBLEM -> {
                                    AllowAccessProblemContent(
                                        isBatteryOptimizationIgnored = isBatteryOptimizationIgnored,
                                        onOpenBatterySettings = openBatterySettings
                                    )
                                }

                                OnboardingStep.READY -> {
                                    ReadyContent(
                                        rules = rules,
                                        installedPackages = installedPackages,
                                        selectedMode = defaultMode,
                                        notificationsEnabled = isNotificationPermissionGranted && pushNotificationsEnabled
                                    )
                                }
                            }
                        }

                        // Sticky bottom action footer using shared compact metrics
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    horizontal = OutloopMetrics.ScreenHorizontalPadding,
                                    vertical = 12.dp
                                ),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            when (currentStep) {
                                OnboardingStep.PRIVACY -> {
                                    OutloopStaggeredEntrance(index = 3) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            OutloopPrimaryButton(
                                                text = "Agree & continue",
                                                leadingIcon = Icons.Rounded.Check,
                                                onClick = {
                                                    onAcceptDisclosure()
                                                    step = OnboardingStep.CHOOSE_APPS
                                                },
                                                modifier = Modifier.testTag("onboarding_agree")
                                            )
                                            OutloopTextButton(
                                                text = "Not now",
                                                onClick = onDeclineDisclosure,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("onboarding_decline")
                                            )
                                        }
                                    }
                                }

                                OnboardingStep.CHOOSE_APPS -> {
                                    val selectedCount = rules.count {
                                        it.enabled && (it.packageName in installedPackages || !it.isBuiltIn)
                                    }
                                    Text(
                                        text = "$selectedCount app${if (selectedCount == 1) "" else "s"} selected",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.secondaryInk
                                    )
                                    OutloopPrimaryButton(
                                        text = "Continue",
                                        trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                                        onClick = { step = OnboardingStep.STYLE },
                                        modifier = Modifier.testTag("onboarding_apps_continue")
                                    )
                                }

                                OnboardingStep.STYLE -> {
                                    OutloopPrimaryButton(
                                        text = "Continue",
                                        trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                                        onClick = {
                                            if (AccessibilityStatusHelper.isServiceEnabled(context) && isServiceConnected) {
                                                step = OnboardingStep.READY
                                            } else {
                                                step = OnboardingStep.ALLOW_ACCESS
                                            }
                                        },
                                        modifier = Modifier.testTag("onboarding_style_continue")
                                    )
                                }

                                OnboardingStep.ALLOW_ACCESS -> {
                                    Text(
                                        text = "Why does Android ask for this?",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textAction,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { showWhySheet = true }
                                            .padding(horizontal = 12.dp, vertical = 4.dp)
                                            .testTag("onboarding_why_button")
                                    )
                                    OutloopPrimaryButton(
                                        text = "Open Settings",
                                        leadingIcon = Icons.AutoMirrored.Rounded.OpenInNew,
                                        onClick = openAccessibilitySettings,
                                        modifier = Modifier.testTag("onboarding_open_settings")
                                    )
                                }

                                OnboardingStep.CHECKING -> {
                                    OutloopPrimaryButton(
                                        text = "Checking\u2026",
                                        onClick = {},
                                        enabled = false
                                    )
                                    OutloopTextButton(
                                        text = "Open Settings",
                                        leadingIcon = Icons.AutoMirrored.Rounded.OpenInNew,
                                        onClick = openAccessibilitySettings,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                OnboardingStep.PROBLEM -> {
                                    OutloopPrimaryButton(
                                        text = "Recheck",
                                        leadingIcon = Icons.Rounded.Refresh,
                                        onClick = {
                                            if (AccessibilityStatusHelper.isServiceEnabled(context)) {
                                                step = OnboardingStep.CHECKING
                                                checkAttemptKey++
                                            } else {
                                                openAccessibilitySettings()
                                            }
                                        },
                                        modifier = Modifier.testTag("onboarding_check_again")
                                    )
                                    OutloopSecondaryButton(
                                        text = "Open Settings",
                                        leadingIcon = Icons.AutoMirrored.Rounded.OpenInNew,
                                        onClick = openAccessibilitySettings
                                    )
                                }

                                OnboardingStep.READY -> {
                                    OutloopPrimaryButton(
                                        text = "Go to Home",
                                        trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                                        onClick = onCompleteOnboarding,
                                        modifier = Modifier.testTag("onboarding_finish")
                                    )
                                    OutloopTextButton(
                                        text = "Open Settings",
                                        leadingIcon = Icons.Outlined.Tune,
                                        onClick = {
                                            onCompleteOnboarding()
                                            onGoToSettings()
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }
    }

    if (showWhySheet) {
        OutloopModalSheet(
            title = "Why does Android ask?",
            onDismiss = { showWhySheet = false }
        ) {
            Text(
                text = "Android requires your permission before any app can tell when a Shorts, Reels, or Watch feed opens. You can turn this off anytime in Android Settings.",
                style = MaterialTheme.typography.bodyLarge,
                color = colors.secondaryInk
            )
            Spacer(modifier = Modifier.height(4.dp))
            OutloopSecondaryButton(
                text = "Done",
                leadingIcon = Icons.Rounded.Check,
                onClick = { showWhySheet = false }
            )
        }
    }

    if (showSimulationOverlay) {
        OutloopSimulationOverlay(
            appName = sampleAppName,
            feedLabel = sampleFeedLabel,
            onActionFeedback = { msg -> simulationFeedback = msg },
            onDismiss = { showSimulationOverlay = false }
        )
    }

    if (simulationFeedback != null) {
        OutloopModalSheet(
            title = "Preview complete",
            onDismiss = { simulationFeedback = null }
        ) {
            Text(
                text = simulationFeedback.orEmpty(),
                style = MaterialTheme.typography.bodyLarge,
                color = colors.secondaryInk
            )
            OutloopSecondaryButton(
                text = "Done",
                onClick = { simulationFeedback = null }
            )
        }
    }
}

@Composable
private fun OnboardingTopBar(
    currentStep: Int,
    totalSteps: Int,
    showBack: Boolean,
    onBack: () -> Unit
) {
    val colors = OutloopTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = OutloopMetrics.TopBarStartPadding,
                end = OutloopMetrics.ScreenHorizontalPadding,
                top = OutloopMetrics.TopBarTopPadding
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (showBack) {
            OutloopBackButton(onClick = onBack)
        } else if (currentStep == 1) {
            Box(
                modifier = Modifier.size(48.dp),
                contentAlignment = Alignment.Center
            ) {
                OutloopMark(
                    size = 22.dp,
                    color = if (colors.isDark) Color(0xFFFAF9F5) else colors.primaryTint,
                    modifier = Modifier.testTag("onboarding_header_mark")
                )
            }
        } else {
            Spacer(modifier = Modifier.size(48.dp))
        }
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            for (i in 1..totalSteps) {
                val segColor by animateColorAsState(
                    targetValue = if (i <= currentStep) colors.primaryTint else colors.divider,
                    animationSpec = tween(220),
                    label = "stepBar_$i"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(3.5.dp)
                        .clip(CircleShape)
                        .background(segColor)
                )
            }
        }
        Text(
            text = "Step $currentStep of $totalSteps",
            style = MaterialTheme.typography.labelLarge,
            color = colors.secondaryInk
        )
    }
}

@Composable
private fun PrivacyConsentContent(onOpenPrivacyDetails: () -> Unit) {
    val colors = OutloopTheme.colors
    OutloopStaggeredEntrance(index = 0) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Here\u2019s exactly what Outloop can see.",
                style = MaterialTheme.typography.headlineLarge,
                color = colors.ink
            )
            Text(
                text = "Outloop uses an Android helper permission to spot short video feeds. Here\u2019s what that means.",
                style = MaterialTheme.typography.bodyLarge,
                color = colors.secondaryInk
            )
        }
    }
    OutloopStaggeredEntrance(index = 1) {
        OutloopTonalCard(contentPadding = OutloopMetrics.CardPadding) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                InfoPointRow(
                    icon = Icons.Outlined.Visibility,
                    title = "What it looks at",
                    body = "On-screen labels in the apps you choose, only to tell when a Shorts, Reels or Watch feed opens."
                )
                InfoPointRow(
                    icon = Icons.Outlined.Block,
                    title = "What it doesn\u2019t read",
                    body = "Your messages, your passwords or the videos you watch."
                )
                InfoPointRow(
                    icon = Icons.Outlined.PhoneAndroid,
                    title = "Where it stays",
                    body = "Everything runs on your phone. Activity logs stay off unless you turn them on."
                )
            }
        }
    }
    OutloopStaggeredEntrance(index = 2) {
        OutloopStatusBannerCard(
            tone = StatusBannerTone.INFO,
            icon = Icons.Outlined.Info,
            title = "You\u2019re in control",
            body = "Turn this off any time in Android Settings.",
            action = {
                Text(
                    text = "Read full privacy details",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.infoText,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onOpenPrivacyDetails)
                        .padding(vertical = 4.dp)
                )
            }
        )
    }
}

@Composable
private fun ChooseAppsContent(
    rules: List<TargetAppRuleEntity>,
    installedPackages: Set<String>,
    hasScannedInstalledApps: Boolean,
    onToggleApp: (String, Boolean) -> Unit
) {
    val colors = OutloopTheme.colors
    OutloopStaggeredEntrance(index = 0) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Choose your apps",
                style = MaterialTheme.typography.headlineLarge,
                color = colors.ink
            )
            Text(
                text = "Outloop only pauses short video feeds in the apps you turn on.",
                style = MaterialTheme.typography.bodyLarge,
                color = colors.secondaryInk
            )
        }
    }

    val installedRules = if (hasScannedInstalledApps) {
        rules.filter { it.packageName in installedPackages || !it.isBuiltIn }
    } else {
        emptyList()
    }
    val notInstalledRules = if (hasScannedInstalledApps) {
        rules.filter { it.packageName !in installedPackages && it.isBuiltIn }
    } else {
        rules
    }

    OutloopStaggeredEntrance(index = 1) {
        Column(verticalArrangement = Arrangement.spacedBy(OutloopMetrics.ItemSpacing)) {
            Text(
                text = "On your phone",
                style = MaterialTheme.typography.labelMedium,
                color = colors.secondaryInk,
                modifier = Modifier.padding(horizontal = 6.dp)
            )
            if (installedRules.isNotEmpty()) {
                OutloopTonalCard(cornerRadius = OutloopMetrics.CardCornerRadius, contentPadding = PaddingValues(0.dp)) {
                    installedRules.forEachIndexed { index, rule ->
                        if (index > 0) OutloopHairlineDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = OutloopMetrics.RowMinHeight)
                                .padding(
                                    horizontal = OutloopMetrics.ListRowPaddingHorizontal,
                                    vertical = OutloopMetrics.ListRowPaddingVertical
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutloopAppMonogramBadge(
                                appName = rule.displayName,
                                packageName = rule.packageName
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = rule.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.ink
                                )
                                Text(
                                    text = "Interrupts ${rule.feedLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.secondaryInk
                                )
                            }
                            OutloopSwitch(
                                checked = rule.enabled,
                                onCheckedChange = { enabled -> onToggleApp(rule.packageName, enabled) },
                                contentDescription = "Guard ${rule.displayName}",
                                modifier = Modifier.testTag("onboarding_app_switch_${rule.packageName}")
                            )
                        }
                    }
                }
            } else {
                OutloopTonalCard(
                    cornerRadius = OutloopMetrics.SubCardCornerRadius,
                    contentPadding = OutloopMetrics.CompactCardPadding
                ) {
                    Text(
                        text = if (hasScannedInstalledApps) {
                            "No supported short-video apps were found on this phone yet. You can install one anytime or add another app in Settings."
                        } else {
                            "Checking installed apps on this phone\u2026"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.secondaryInk
                    )
                }
            }
        }
    }

    if (notInstalledRules.isNotEmpty()) {
        OutloopStaggeredEntrance(index = 2) {
            Column(verticalArrangement = Arrangement.spacedBy(OutloopMetrics.ItemSpacing)) {
                Text(
                    text = "Not installed",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.secondaryInk,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
                OutloopTonalCard(
                    cornerRadius = OutloopMetrics.CardCornerRadius,
                    contentPadding = PaddingValues(0.dp),
                    containerColor = colors.surfaceSubtle,
                    modifier = Modifier.alpha(0.75f)
                ) {
                    notInstalledRules.forEachIndexed { index, rule ->
                        if (index > 0) OutloopHairlineDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = OutloopMetrics.RowMinHeight)
                                .padding(
                                    horizontal = OutloopMetrics.ListRowPaddingHorizontal,
                                    vertical = OutloopMetrics.ListRowPaddingVertical
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutloopAppMonogramBadge(appName = rule.displayName)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = rule.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.ink
                                )
                                Text(
                                    text = "${rule.feedLabel} \u00B7 not installed",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.secondaryInk
                                )
                            }
                            OutloopSwitch(
                                checked = false,
                                enabled = false,
                                onCheckedChange = {},
                                contentDescription = "${rule.displayName} not installed"
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HowItStepsInContent(
    selectedMode: InterventionMode,
    previewAppName: String,
    previewFeedLabel: String,
    onSelectMode: (InterventionMode) -> Unit,
    onOpenSimulation: () -> Unit
) {
    val colors = OutloopTheme.colors
    OutloopStaggeredEntrance(index = 0) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "How should Outloop step in?",
                style = MaterialTheme.typography.headlineLarge,
                color = colors.ink
            )
            Text(
                text = "Pick what happens when a feed opens. You can change this per app later.",
                style = MaterialTheme.typography.bodyLarge,
                color = colors.secondaryInk
            )
        }
    }

    OutloopStaggeredEntrance(index = 1) {
        Column(verticalArrangement = Arrangement.spacedBy(OutloopMetrics.ItemSpacing)) {
            listOf(InterventionMode.OVERLAY, InterventionMode.BACK, InterventionMode.HOME_TAB).forEach { mode ->
                OutloopRadioOptionCard(
                    title = mode.shortLabel,
                    subtitle = mode.explanation,
                    selected = selectedMode == mode,
                    badgeText = if (mode == InterventionMode.OVERLAY) "Recommended" else null,
                    onClick = { onSelectMode(mode) },
                    modifier = Modifier.testTag("onboarding_mode_${mode.name.lowercase()}")
                )
            }
        }
    }

    OutloopStaggeredEntrance(index = 2) {
        if (selectedMode == InterventionMode.OVERLAY) {
            OutloopTonalCard(
                cornerRadius = OutloopMetrics.CardCornerRadius,
                contentPadding = OutloopMetrics.CompactCardPadding
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Preview",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.ink
                    )
                    OutloopStatusPill(
                        text = "Preview, not a real feed",
                        tone = PillTone.NEUTRAL
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                val frameShape = RoundedCornerShape(OutloopMetrics.SubCardCornerRadius)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(frameShape)
                        .border(1.dp, colors.hairlineBorder, frameShape)
                        .clickable(onClick = onOpenSimulation)
                        .testTag("onboarding_preview_frame"),
                    contentAlignment = Alignment.Center
                ) {
                    OutloopSimulatedFeedBackdrop(
                        compact = true,
                        modifier = Modifier.matchParentSize()
                    )
                    OutloopPauseOverlayCard(
                        appName = previewAppName,
                        feedLabel = previewFeedLabel,
                        onCardClick = onOpenSimulation,
                        onReturnClick = onOpenSimulation,
                        onAllowClick = onOpenSimulation,
                        onSnoozeClick = onOpenSimulation,
                        returnButtonTag = "onboarding_preview_return",
                        allowButtonTag = "onboarding_preview_allow",
                        snoozeButtonTag = "onboarding_preview_snooze",
                        modifier = Modifier
                            .padding(12.dp)
                            .testTag("onboarding_preview_card")
                    )
                }
            }
        } else {
            OutloopTonalCard(
                cornerRadius = OutloopMetrics.CardCornerRadius,
                contentPadding = OutloopMetrics.CompactCardPadding
            ) {
                InfoPointRow(
                    icon = if (selectedMode == InterventionMode.BACK) {
                        Icons.AutoMirrored.Rounded.KeyboardArrowLeft
                    } else {
                        Icons.Outlined.Home
                    },
                    title = selectedMode.shortLabel,
                    body = if (selectedMode == InterventionMode.BACK) {
                        "You\u2019ll be returned to the previous screen automatically."
                    } else {
                        "You\u2019ll land on the app\u2019s main tab instead of the feed."
                    }
                )
            }
        }
    }
}

@Composable
private fun AllowAccessWaitingContent(
    isBatteryOptimizationIgnored: Boolean,
    notificationsEnabled: Boolean,
    onToggleBackground: () -> Unit,
    onToggleNotifications: (Boolean) -> Unit
) {
    val colors = OutloopTheme.colors
    OutloopStaggeredEntrance(index = 0) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "One small setup step",
                style = MaterialTheme.typography.headlineLarge,
                color = colors.ink
            )
            Text(
                text = "Turn on Android access so Outloop can step in, and pick your options below.",
                style = MaterialTheme.typography.bodyLarge,
                color = colors.secondaryInk
            )
        }
    }
    OutloopStaggeredEntrance(index = 1) {
        OutloopStatusBannerCard(
            tone = StatusBannerTone.WARNING,
            icon = Icons.Outlined.Schedule,
            title = "Waiting for permission",
            body = "In Android Settings, pick Outloop (under Downloaded apps) and turn on Use Outloop."
        )
    }
    OutloopStaggeredEntrance(index = 2) {
        Column(verticalArrangement = Arrangement.spacedBy(OutloopMetrics.ItemSpacing)) {
            Text(
                text = "Options",
                style = MaterialTheme.typography.labelMedium,
                color = colors.secondaryInk,
                modifier = Modifier.padding(horizontal = 6.dp)
            )
            OutloopTonalCard(
                cornerRadius = OutloopMetrics.CardCornerRadius,
                contentPadding = PaddingValues(0.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = OutloopMetrics.RowMinHeight)
                        .padding(
                            horizontal = OutloopMetrics.ListRowPaddingHorizontal,
                            vertical = OutloopMetrics.ListRowPaddingVertical
                        )
                        .testTag("onboarding_allow_background_row"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutloopIconBadge(icon = Icons.Outlined.BatteryChargingFull)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Allow background",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.ink
                        )
                        Text(
                            text = if (isBatteryOptimizationIgnored) {
                                "Allowed \u00B7 stays ready when closed"
                            } else {
                                "Keep Outloop running when closed"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryInk
                        )
                    }
                    OutloopSwitch(
                        checked = isBatteryOptimizationIgnored,
                        onCheckedChange = { onToggleBackground() },
                        contentDescription = "Allow background",
                        modifier = Modifier.testTag("onboarding_allow_background_switch")
                    )
                }
                OutloopHairlineDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = OutloopMetrics.RowMinHeight)
                        .padding(
                            horizontal = OutloopMetrics.ListRowPaddingHorizontal,
                            vertical = OutloopMetrics.ListRowPaddingVertical
                        )
                        .testTag("onboarding_allow_notifications_row"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutloopIconBadge(icon = Icons.Outlined.NotificationsNone)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Allow notifications",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.ink
                        )
                        Text(
                            text = if (notificationsEnabled) {
                                "On \u00B7 Daily check-ins & quick controls"
                            } else {
                                "Daily check-ins, goals & quick controls"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryInk
                        )
                    }
                    OutloopSwitch(
                        checked = notificationsEnabled,
                        onCheckedChange = onToggleNotifications,
                        contentDescription = "Allow notifications",
                        modifier = Modifier.testTag("onboarding_allow_notifications_switch")
                    )
                }
            }
        }
    }
}

@Composable
private fun AllowAccessCheckingContent(
    rules: List<TargetAppRuleEntity>,
    installedPackages: Set<String>
) {
    val colors = OutloopTheme.colors
    val selectedNames = rules
        .filter { it.enabled && (it.packageName in installedPackages || !it.isBuiltIn) }
        .joinToString(", ") { it.displayName }
        .ifEmpty { "No installed apps selected yet." }

    OutloopStaggeredEntrance(index = 0) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Checking connection",
                style = MaterialTheme.typography.headlineLarge,
                color = colors.ink
            )
            Text(
                text = "Outloop is switched on. Making sure Android is ready to run it.",
                style = MaterialTheme.typography.bodyLarge,
                color = colors.secondaryInk
            )
        }
    }
    OutloopStaggeredEntrance(index = 1) {
        OutloopStatusBannerCard(
            tone = StatusBannerTone.INFO,
            icon = Icons.Outlined.Schedule,
            title = "Connecting Outloop",
            body = "This usually takes just a moment.",
            action = {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(CircleShape),
                    color = colors.infoText,
                    trackColor = colors.infoText.copy(alpha = 0.25f)
                )
            }
        )
    }
    OutloopStaggeredEntrance(index = 2) {
        OutloopTonalCard(contentPadding = OutloopMetrics.CardPadding) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    OutloopStepCircleBadge(
                        label = "",
                        tone = StatusBannerTone.SUCCESS,
                        icon = Icons.Rounded.Check
                    )
                    Column {
                        Text(
                            text = "Permission granted",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.ink
                        )
                        Text(
                            text = "Outloop is switched on in Android Settings.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.secondaryInk
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    OutloopStepCircleBadge(
                        label = "",
                        tone = StatusBannerTone.INFO,
                        icon = Icons.Outlined.Schedule
                    )
                    Column {
                        Text(
                            text = "Confirming connection",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.ink
                        )
                        Text(
                            text = "Waiting for Android to report Outloop as ready.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.secondaryInk
                        )
                    }
                }
                NumberedStepRow("3", "Getting your apps ready", selectedNames)
            }
        }
    }
}

@Composable
private fun AllowAccessProblemContent(
    isBatteryOptimizationIgnored: Boolean,
    onOpenBatterySettings: () -> Unit
) {
    val colors = OutloopTheme.colors
    OutloopStaggeredEntrance(index = 0) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Almost there",
                style = MaterialTheme.typography.headlineLarge,
                color = colors.ink
            )
            Text(
                text = "Outloop is switched on, but Android hasn\u2019t started it yet.",
                style = MaterialTheme.typography.bodyLarge,
                color = colors.secondaryInk
            )
        }
    }
    OutloopStaggeredEntrance(index = 1) {
        OutloopStatusBannerCard(
            tone = StatusBannerTone.WARNING,
            icon = Icons.Outlined.WarningAmber,
            title = "Not running yet",
            body = "Nothing will be paused until Android connects Outloop."
        )
    }
    OutloopStaggeredEntrance(index = 2) {
        OutloopTonalCard(contentPadding = OutloopMetrics.CardPadding) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Try this",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.ink
                )
                NumberedStepRow(
                    number = "1",
                    title = "Switch Outloop off, then on again",
                    body = "In Accessibility settings."
                )
                NumberedStepRow(
                    number = "2",
                    title = "Allow background running",
                    body = if (isBatteryOptimizationIgnored) {
                        "Background running is already allowed."
                    } else {
                        "Some phones pause helpers to save battery. Check Outloop\u2019s battery setting."
                    }
                )
                if (!isBatteryOptimizationIgnored) {
                    OutloopSecondaryButton(
                        text = "Allow background",
                        leadingIcon = Icons.Outlined.BatteryChargingFull,
                        onClick = onOpenBatterySettings
                    )
                }
            }
        }
    }
}

@Composable
private fun ReadyContent(
    rules: List<TargetAppRuleEntity>,
    installedPackages: Set<String>,
    selectedMode: InterventionMode,
    notificationsEnabled: Boolean
) {
    val colors = OutloopTheme.colors
    val selectedList = rules.filter {
        it.enabled && (it.packageName in installedPackages || !it.isBuiltIn)
    }
    val names = selectedList.joinToString(", ") { it.displayName }.ifEmpty { "None yet" }

    OutloopStaggeredEntrance(index = 0) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Spacer(modifier = Modifier.height(6.dp))
            Box(modifier = Modifier.size(96.dp)) {
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceCard)
                        .border(1.dp, colors.hairlineBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    OutloopMark(size = 50.dp, color = colors.primaryTint)
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = 2.dp, y = (-2).dp)
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(colors.switchOn),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Text(
                text = "Outloop is ready.",
                style = MaterialTheme.typography.headlineLarge,
                color = colors.ink,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = "Guard is on for ${selectedList.size} app${if (selectedList.size == 1) "" else "s"}. You can pause any time from Home.",
                style = MaterialTheme.typography.bodyLarge,
                color = colors.secondaryInk,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            OutloopStatusPill(
                text = "Ready",
                tone = PillTone.SUCCESS,
                leadingIcon = Icons.Rounded.Check
            )
        }
    }

    OutloopStaggeredEntrance(index = 1) {
        OutloopTonalCard(cornerRadius = OutloopMetrics.CardCornerRadius, contentPadding = PaddingValues(0.dp)) {
            ReadySummaryRow("Apps", names)
            OutloopHairlineDivider()
            ReadySummaryRow("When a feed opens", selectedMode.shortLabel)
            OutloopHairlineDivider()
            ReadySummaryRow(
                "Alerts",
                if (notificationsEnabled) "Goal updates & daily check-ins on" else "Off (turn on anytime in Settings)"
            )
            OutloopHairlineDivider()
            ReadySummaryRow("Pause", "5 min, 15 min or 1 hour from Home")
            OutloopHairlineDivider()
            ReadySummaryRow("Privacy", "Everything stays on your phone")
        }
    }
}

@Composable
private fun ReadySummaryRow(label: String, value: String) {
    val colors = OutloopTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = OutloopMetrics.ListRowPaddingHorizontal, vertical = 10.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = colors.secondaryInk
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = colors.ink
        )
    }
}

@Composable
private fun InfoPointRow(
    icon: ImageVector,
    title: String,
    body: String
) {
    val colors = OutloopTheme.colors
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        OutloopIconBadge(icon = icon)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = colors.ink
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.secondaryInk
            )
        }
    }
}

@Composable
private fun NumberedStepRow(
    number: String,
    title: String,
    body: String
) {
    val colors = OutloopTheme.colors
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        OutloopStepCircleBadge(label = number)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = colors.ink
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.secondaryInk
            )
        }
    }
}
