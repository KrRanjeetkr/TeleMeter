package com.trident.telemetry.ui.onboarding

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.QueryStats
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.trident.telemetry.ui.theme.AccentCyan
import com.trident.telemetry.ui.theme.AccentEmerald
import com.trident.telemetry.ui.theme.DeepSlate
import com.trident.telemetry.ui.theme.ElevatedCard
import com.trident.telemetry.ui.theme.StatusWarn
import com.trident.telemetry.ui.theme.SubtleBorder
import com.trident.telemetry.ui.theme.TextMuted
import com.trident.telemetry.ui.theme.TextPrimary
import com.trident.telemetry.ui.theme.TextSecondary

/**
 * Permission & launcher setup gate. Surfaces the two system grants the dashboard needs,
 * each with a direct action button and a live granted/pending state.
 */
@Composable
fun OnboardingScreen(
    state: PermissionState,
    usageAccessAction: String,
    homeSettingsAction: String
) {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepSlate)
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "TELEMETRY LAUNCHER",
            color = TextPrimary,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Grant access to turn this into your system hub for app logs & device metrics.",
            color = TextSecondary,
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(Modifier.height(28.dp))

        PermissionCard(
            icon = Icons.Outlined.QueryStats,
            title = "Usage Access",
            description = "Required to read screen time, app launches, data and cache telemetry.",
            granted = state.hasUsageAccess,
            actionLabel = "Grant Usage Access",
            accent = AccentCyan,
            onAction = {
                context.startActivity(
                    Intent(usageAccessAction).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        )

        // Only while Usage access is still blocked: tell the user how to clear the Android 13+
        // "restricted setting" dialog that appears for apps installed outside the Play Store.
        if (!state.hasUsageAccess) {
            Spacer(Modifier.height(12.dp))
            RestrictedSettingsHint()
        }

        Spacer(Modifier.height(16.dp))

        PermissionCard(
            icon = Icons.Outlined.Home,
            title = "Default Home Launcher",
            description = "Set this app as your Home so it becomes the device's primary hub.",
            granted = state.isDefaultLauncher,
            actionLabel = "Set Default Launcher",
            accent = AccentEmerald,
            onAction = {
                context.startActivity(
                    Intent(homeSettingsAction).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        )

        Spacer(Modifier.height(24.dp))
        Text(
            text = if (state.hasUsageAccess) {
                "Usage access granted — open the dashboard from the Home button."
            } else {
                "The dashboard unlocks as soon as Usage access is granted."
            },
            color = TextMuted,
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun PermissionCard(
    icon: ImageVector,
    title: String,
    description: String,
    granted: Boolean,
    actionLabel: String,
    accent: androidx.compose.ui.graphics.Color,
    onAction: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, SubtleBorder, RoundedCornerShape(16.dp))
            .background(ElevatedCard, RoundedCornerShape(16.dp))
            .padding(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(12.dp))
            Text(
                text = title,
                color = TextPrimary,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f)
            )
            if (granted) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "Granted",
                    tint = AccentEmerald,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = description,
            color = TextSecondary,
            style = MaterialTheme.typography.bodySmall
        )
        Spacer(Modifier.height(14.dp))
        if (granted) {
            OutlinedButton(
                onClick = onAction,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Granted — Review Setting", color = TextSecondary)
            }
        } else {
            Button(
                onClick = onAction,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent,
                    contentColor = DeepSlate
                )
            ) {
                Text(actionLabel, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

/**
 * Troubleshooting hint for the Android 13+ "restricted setting" block. A sideloaded app's
 * Usage-access toggle is greyed out / shows "App was denied access" until the user allows it
 * from the app's three-dot menu. This walks them through that one-time step.
 */
@Composable
private fun RestrictedSettingsHint() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, StatusWarn.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
            .background(StatusWarn.copy(alpha = 0.10f), RoundedCornerShape(14.dp))
            .padding(16.dp)
    ) {
        Text(
            text = "⚠️  Toggle greyed out or \"access denied\"?",
            color = StatusWarn,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Android blocks this permission for apps installed outside the Play Store. " +
                "Allow it once like this:",
            color = TextSecondary,
            style = MaterialTheme.typography.bodySmall
        )
        Spacer(Modifier.height(10.dp))
        HintStep("1", "Open Settings → Apps → Telemetry Launcher")
        HintStep("2", "Tap the ⋮ menu (top-right) → \"Allow restricted settings\"")
        HintStep("3", "Confirm with your PIN or fingerprint")
        HintStep("4", "Return here and grant Usage Access")
    }
}

@Composable
private fun HintStep(number: String, text: String) {
    Row(modifier = Modifier.padding(top = 4.dp)) {
        Text(
            text = "$number.",
            color = StatusWarn,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(18.dp)
        )
        Text(
            text = text,
            color = TextPrimary,
            style = MaterialTheme.typography.bodySmall
        )
    }
}
