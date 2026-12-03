package com.example.service

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.animation.DecelerateInterpolator
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class AccessibilityOverlayShield(private val context: Context) {

    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val mainHandler = Handler(Looper.getMainLooper())
    private var overlayView: View? = null

    fun isShowing(): Boolean = overlayView != null

    fun show(
        appName: String,
        feedLabel: String,
        useDarkTheme: Boolean = false,
        hapticsEnabled: Boolean = true,
        onExitFeed: () -> Unit,
        onAllowOnce: () -> Unit,
        onSnooze15Minutes: () -> Unit = {},
        onAttachmentFailed: () -> Unit = {}
    ) {
        mainHandler.post {
            if (overlayView != null) return@post

            val density = context.resources.displayMetrics.density
            fun dp(value: Int): Int = (value * density).toInt()

            val cardBg = if (useDarkTheme) Color.parseColor("#19211B") else Color.parseColor("#FAF9F5")
            val cardStroke = if (useDarkTheme) Color.parseColor("#1CF1F0E9") else Color.parseColor("#1A1C231D")
            val dividerColor = if (useDarkTheme) Color.parseColor("#1AF1F0E9") else Color.parseColor("#1A1C231D")
            val markColor = if (useDarkTheme) Color.parseColor("#A8B3A0") else Color.parseColor("#29362E")
            val primaryBtnBg = if (useDarkTheme) Color.parseColor("#A8B3A0") else Color.parseColor("#29362E")
            val primaryBtnText = if (useDarkTheme) Color.parseColor("#16201A") else Color.parseColor("#FAF9F5")
            val secondaryBtnBg = if (useDarkTheme) Color.parseColor("#202A23") else Color.parseColor("#ECE9DF")
            val secondaryBtnStroke = cardStroke
            val headlineColor = if (useDarkTheme) Color.parseColor("#F1F0E9") else Color.parseColor("#1C231D")
            val secondaryText = if (useDarkTheme) Color.parseColor("#B7C0B5") else Color.parseColor("#4A544C")
            val footnoteColor = if (useDarkTheme) Color.parseColor("#DBB7C0B5") else Color.parseColor("#DB4A544C")
            val subtleTint = if (useDarkTheme) Color.parseColor("#A8B3A0") else Color.parseColor("#435A4A")

            val baseMargin = dp(20)
            val root = FrameLayout(context).apply {
                setBackgroundColor(Color.parseColor("#880A0E0B"))
                setPadding(baseMargin, baseMargin, baseMargin, baseMargin)
                isFocusable = true
                isFocusableInTouchMode = true
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
                contentDescription = "Take a moment. Outloop paused $appName $feedLabel."
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    accessibilityPaneTitle = "Outloop Mindful Pause"
                }
                setOnKeyListener { _, keyCode, event ->
                    if (keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP) {
                        dismiss()
                        onExitFeed()
                        true
                    } else {
                        false
                    }
                }
            }
            ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
                val bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
                )
                v.setPadding(
                    baseMargin + bars.left,
                    baseMargin + bars.top,
                    baseMargin + bars.right,
                    baseMargin + bars.bottom
                )
                insets
            }

            val scrollContainer = ScrollView(context).apply {
                isFillViewport = false
                overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
                isVerticalScrollBarEnabled = false
            }

            val card = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                setPadding(dp(22), dp(22), dp(22), dp(18))
                background = GradientDrawable().apply {
                    setColor(cardBg)
                    cornerRadius = dp(28).toFloat()
                    setStroke(dp(1), cardStroke)
                }
            }

            val contextPill = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(12), dp(6), dp(14), dp(6))
                background = GradientDrawable().apply {
                    setColor(secondaryBtnBg)
                    cornerRadius = dp(100).toFloat()
                    setStroke(dp(1), secondaryBtnStroke)
                }
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            }

            val markView = object : View(context) {
                private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeCap = Paint.Cap.ROUND
                    color = markColor
                }

                override fun onDraw(canvas: Canvas) {
                    super.onDraw(canvas)
                    val strokeW = 2.5f * density
                    paint.strokeWidth = strokeW
                    val inset = strokeW / 2f + 1f * density
                    val rect = RectF(inset, inset, width - inset, height - inset)
                    // Matching Outloop open-loop arc (-27 deg start sweeping -324 deg)
                    canvas.drawArc(rect, -27f, -324f, false, paint)
                }
            }.apply {
                layoutParams = LinearLayout.LayoutParams(dp(16), dp(16))
                contentDescription = null
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            }

            val pillGap = View(context).apply {
                layoutParams = LinearLayout.LayoutParams(dp(7), 1)
            }

            val contextLabel = TextView(context).apply {
                text = "$appName \u00B7 $feedLabel"
                textSize = 12.5f
                setTypeface(Typeface.SANS_SERIF, Typeface.BOLD)
                setTextColor(subtleTint)
                gravity = Gravity.CENTER
            }

            contextPill.addView(markView)
            contextPill.addView(pillGap)
            contextPill.addView(contextLabel)

            val title = TextView(context).apply {
                text = "Take a moment."
                textSize = 24f
                setTypeface(Typeface.DEFAULT_BOLD)
                letterSpacing = -0.02f
                setTextColor(headlineColor)
                gravity = Gravity.CENTER
                setPadding(0, dp(16), 0, 0)
                isFocusable = true
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
            }

            val body = TextView(context).apply {
                text = "Is this what you came here for?"
                textSize = 14.5f
                setTextColor(secondaryText)
                gravity = Gravity.CENTER
                setPadding(0, dp(6), 0, 0)
            }

            val divider = View(context).apply {
                setBackgroundColor(dividerColor)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    dp(1).coerceAtLeast(1)
                ).apply {
                    topMargin = dp(18)
                    bottomMargin = dp(18)
                }
            }

            val exitButton = Button(context).apply {
                text = "Return to my intention"
                contentDescription = "Return to my intention and leave $appName $feedLabel"
                isAllCaps = false
                textSize = 15f
                setTypeface(Typeface.DEFAULT_BOLD)
                setTextColor(primaryBtnText)
                stateListAnimator = null
                setPadding(dp(18), dp(13), dp(18), dp(13))
                background = GradientDrawable().apply {
                    setColor(primaryBtnBg)
                    cornerRadius = dp(100).toFloat()
                }
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
                minimumHeight = dp(52)
                minHeight = dp(52)
                setOnClickListener { view ->
                    if (hapticsEnabled) {
                        view.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
                    }
                    dismiss()
                    onExitFeed()
                }
            }

            val secondaryRow = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = dp(10)
                }
            }

            val allowButton = Button(context).apply {
                text = "Allow once"
                contentDescription = "Allow $appName $feedLabel once for 5 minutes"
                isAllCaps = false
                textSize = 13.5f
                setTypeface(Typeface.DEFAULT_BOLD)
                setTextColor(headlineColor)
                stateListAnimator = null
                gravity = Gravity.CENTER
                setPadding(dp(10), dp(10), dp(10), dp(10))
                background = GradientDrawable().apply {
                    setColor(secondaryBtnBg)
                    cornerRadius = dp(100).toFloat()
                    setStroke(dp(1), secondaryBtnStroke)
                }
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
                )
                minimumHeight = dp(48)
                minHeight = dp(48)
                setOnClickListener { view ->
                    if (hapticsEnabled) {
                        view.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
                    }
                    dismiss()
                    onAllowOnce()
                }
            }

            val secondaryGap = View(context).apply {
                layoutParams = LinearLayout.LayoutParams(dp(8), 1)
            }

            val snoozeButton = Button(context).apply {
                text = "Snooze 15 min"
                contentDescription = "Snooze guard for $appName for 15 minutes"
                isAllCaps = false
                textSize = 13.5f
                setTypeface(Typeface.DEFAULT_BOLD)
                setTextColor(subtleTint)
                stateListAnimator = null
                gravity = Gravity.CENTER
                setPadding(dp(10), dp(10), dp(10), dp(10))
                background = GradientDrawable().apply {
                    setColor(secondaryBtnBg)
                    cornerRadius = dp(100).toFloat()
                    setStroke(dp(1), secondaryBtnStroke)
                }
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
                )
                minimumHeight = dp(48)
                minHeight = dp(48)
                setOnClickListener { view ->
                    if (hapticsEnabled) {
                        view.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
                    }
                    dismiss()
                    onSnooze15Minutes()
                }
            }

            secondaryRow.addView(allowButton)
            secondaryRow.addView(secondaryGap)
            secondaryRow.addView(snoozeButton)

            val footnote = TextView(context).apply {
                text = "Allow once lets this feed open for 5 min"
                textSize = 11.5f
                setTextColor(footnoteColor)
                gravity = Gravity.CENTER
                setPadding(0, dp(12), 0, 0)
            }

            card.addView(contextPill)
            card.addView(title)
            card.addView(body)
            card.addView(divider)
            card.addView(exitButton)
            card.addView(secondaryRow)
            card.addView(footnote)

            scrollContainer.addView(
                card,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT
                )
            )

            val targetCardWidth = (context.resources.displayMetrics.widthPixels - dp(40))
                .coerceAtMost(dp(400))
                .coerceAtLeast(dp(240))

            val scrollParams = FrameLayout.LayoutParams(
                targetCardWidth,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
            )
            root.addView(scrollContainer, scrollParams)

            val layoutParams = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.CENTER
            }

            try {
                card.alpha = 0f
                card.scaleX = 0.94f
                card.scaleY = 0.94f
                windowManager.addView(root, layoutParams)
                overlayView = root
                card.animate()
                    .alpha(1f)
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(220L)
                    .setInterpolator(DecelerateInterpolator())
                    .start()
                root.requestFocus()
                title.post {
                    title.sendAccessibilityEvent(AccessibilityEvent.TYPE_VIEW_FOCUSED)
                }
            } catch (_: Exception) {
                overlayView = null
                onAttachmentFailed()
            }
        }
    }

    fun dismiss() {
        mainHandler.post {
            val view = overlayView ?: return@post
            try {
                windowManager.removeView(view)
            } catch (_: Exception) {
            } finally {
                overlayView = null
            }
        }
    }
}
