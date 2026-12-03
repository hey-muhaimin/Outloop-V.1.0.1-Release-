package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.example.ui.components.OutloopIconBadge
import com.example.ui.components.OutloopStaggeredEntrance
import com.example.ui.components.OutloopSubScreenScaffold
import com.example.ui.components.OutloopTonalCard
import com.example.ui.theme.OutloopMetrics
import com.example.ui.theme.OutloopTheme

@Composable
fun PrivacyScreen(
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val colors = OutloopTheme.colors

    OutloopSubScreenScaffold(onBack = onBack) {
        OutloopStaggeredEntrance(index = 0) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Privacy",
                    style = MaterialTheme.typography.displayLarge,
                    color = colors.ink
                )
                Text(
                    text = "What Outloop can see, and what it keeps.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.secondaryInk
                )
            }
        }

        OutloopStaggeredEntrance(index = 1) {
            PrivacyDetailCard(
                icon = Icons.Outlined.AccessibilityNew,
                title = "Why Android permission is needed",
                body = "Android requires your permission before an app can tell which tab is open. Outloop uses it only to spot when a Shorts, Reels or Watch feed opens."
            )
        }
        OutloopStaggeredEntrance(index = 2) {
            PrivacyDetailCard(
                icon = Icons.Outlined.Visibility,
                title = "What it looks at",
                body = "On-screen labels in the apps you choose. It never reads your messages, passwords or videos."
            )
        }
        OutloopStaggeredEntrance(index = 3) {
            PrivacyDetailCard(
                icon = Icons.Outlined.PhoneAndroid,
                title = "What stays on your phone",
                body = "Feed detection and your daily counts stay strictly on this phone."
            )
        }
        OutloopStaggeredEntrance(index = 4) {
            PrivacyDetailCard(
                icon = Icons.Outlined.GridView,
                title = "What is saved",
                body = "Your app choices, settings and local pause counts. Activity logs stay off unless you turn them on in Connection & health."
            )
        }
        OutloopStaggeredEntrance(index = 5) {
            PrivacyDetailCard(
                icon = Icons.Outlined.Tune,
                title = "How to turn it off",
                body = "Android Settings \u203A Accessibility \u203A Outloop, at any time."
            )
        }
    }
}

@Composable
private fun PrivacyDetailCard(
    icon: ImageVector,
    title: String,
    body: String
) {
    val colors = OutloopTheme.colors
    OutloopTonalCard(
        cornerRadius = OutloopMetrics.CardCornerRadius,
        contentPadding = OutloopMetrics.CompactCardPadding
    ) {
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
}
