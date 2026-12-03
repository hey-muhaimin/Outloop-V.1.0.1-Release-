package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.service.GuardHealthIssue
import com.example.service.OutloopHealthWatchdog
import com.example.service.OutloopPushNotifier
import com.example.ui.screens.resolveTimeOfDayGreeting
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun resolveTimeOfDayGreeting_coversThreePeriodsAndBoundaries() {
    val utc = TimeZone.getTimeZone("UTC")
    fun atHourMinute(hour: Int, minute: Int): Long = Calendar.getInstance(utc).apply {
      set(2026, Calendar.DECEMBER, 3, hour, minute, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    // Hours 0..4 -> Good evening
    assertEquals("Good evening", resolveTimeOfDayGreeting(atHourMinute(0, 0), utc))
    assertEquals("Good evening", resolveTimeOfDayGreeting(atHourMinute(4, 59), utc))
    // Hours 5..11 -> Good morning
    assertEquals("Good morning", resolveTimeOfDayGreeting(atHourMinute(5, 0), utc))
    assertEquals("Good morning", resolveTimeOfDayGreeting(atHourMinute(11, 59), utc))
    // Hours 12..16 -> Good afternoon
    assertEquals("Good afternoon", resolveTimeOfDayGreeting(atHourMinute(12, 0), utc))
    assertEquals("Good afternoon", resolveTimeOfDayGreeting(atHourMinute(16, 59), utc))
    // Hours 17..23 -> Good evening
    assertEquals("Good evening", resolveTimeOfDayGreeting(atHourMinute(17, 0), utc))
    assertEquals("Good evening", resolveTimeOfDayGreeting(atHourMinute(20, 59), utc))
    assertEquals("Good evening", resolveTimeOfDayGreeting(atHourMinute(21, 0), utc))
    assertEquals("Good evening", resolveTimeOfDayGreeting(atHourMinute(23, 59), utc))
  }

  @Test
  fun outloopHealthWatchdog_evaluatesIssuesAccurately() {
    // Before onboarding completes, no alerts should be emitted
    assertEquals(
      GuardHealthIssue.NONE,
      OutloopHealthWatchdog.evaluateHealthIssue(
        onboardingCompleted = false,
        accessibilityEnabled = false,
        serviceConnected = false,
        batteryOptimizationIgnored = false
      )
    )

    // Accessibility turned off in settings
    assertEquals(
      GuardHealthIssue.PERMISSION_DISABLED,
      OutloopHealthWatchdog.evaluateHealthIssue(
        onboardingCompleted = true,
        accessibilityEnabled = false,
        serviceConnected = true,
        batteryOptimizationIgnored = true
      )
    )

    // Accessibility enabled in settings, but service disconnected (zombie state)
    assertEquals(
      GuardHealthIssue.SERVICE_DISCONNECTED,
      OutloopHealthWatchdog.evaluateHealthIssue(
        onboardingCompleted = true,
        accessibilityEnabled = true,
        serviceConnected = false,
        batteryOptimizationIgnored = true
      )
    )

    // Accessibility enabled and service connected, but battery restricted
    assertEquals(
      GuardHealthIssue.BACKGROUND_RESTRICTED,
      OutloopHealthWatchdog.evaluateHealthIssue(
        onboardingCompleted = true,
        accessibilityEnabled = true,
        serviceConnected = true,
        batteryOptimizationIgnored = false
      )
    )

    // Everything healthy
    assertEquals(
      GuardHealthIssue.NONE,
      OutloopHealthWatchdog.evaluateHealthIssue(
        onboardingCompleted = true,
        accessibilityEnabled = true,
        serviceConnected = true,
        batteryOptimizationIgnored = true
      )
    )
  }

  @Test
  fun buildGuardBlockedNotification_containsRequiredActionsAndContent() {
    val context = ApplicationProvider.getApplicationContext<Context>()

    val disabledNotification = OutloopPushNotifier.buildGuardBlockedNotification(
      context,
      GuardHealthIssue.PERMISSION_DISABLED
    )
    assertNotNull(disabledNotification)
    assertEquals(2, disabledNotification.actions?.size ?: 0)
    assertEquals("Open settings", disabledNotification.actions[0].title)
    assertEquals("Check health", disabledNotification.actions[1].title)

    val disconnectedNotification = OutloopPushNotifier.buildGuardBlockedNotification(
      context,
      GuardHealthIssue.SERVICE_DISCONNECTED
    )
    assertNotNull(disconnectedNotification)
    assertEquals("Open settings", disconnectedNotification.actions[0].title)
    assertEquals("Check health", disconnectedNotification.actions[1].title)
  }
}
