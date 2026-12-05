package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Https
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.SettingsApplications
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.ObsBrandEmblem
import com.example.ui.components.ObsGlassCard
import com.example.ui.components.ObsGlowButton
import com.example.ui.components.ObsOutlinedGlowButton
import com.example.ui.theme.LocalObsColors

@Composable
fun PermissionGateScreen(
    wasDenied: Boolean,
    isPermanentlyDenied: Boolean,
    onRequestPermission: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onContinueManualMode: () -> Unit
) {
    val obs = LocalObsColors.current

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(horizontal = 20.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .widthIn(max = 500.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 24.dp)
        ) {
            ObsBrandEmblem(size = 92.dp, showOuterGlow = true)

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.displaySmall.copy(letterSpacing = 1.5.sp),
                color = obs.textPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.perm_title),
                style = MaterialTheme.typography.titleLarge,
                color = obs.cyanGlow,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.perm_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = obs.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp)
            )

            Spacer(modifier = Modifier.height(22.dp))

            ObsGlassCard(
                cornerRadius = 22.dp,
                glowAccent = if (wasDenied) obs.pending else obs.cyanGlow,
                contentPadding = PaddingValues(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(obs.cyanBg)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Sms,
                            contentDescription = null,
                            tint = obs.cyanGlow,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        text = stringResource(R.string.perm_disclosure_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = obs.textPrimary
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = stringResource(R.string.perm_disclosure_body),
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.5.sp),
                    color = obs.textSecondary
                )

                Spacer(modifier = Modifier.height(16.dp))

                DisclosureBullet(
                    icon = Icons.Rounded.Shield,
                    text = stringResource(R.string.perm_bullet_read)
                )
                Spacer(modifier = Modifier.height(10.dp))
                DisclosureBullet(
                    icon = Icons.Rounded.Https,
                    text = stringResource(R.string.perm_bullet_https)
                )
                Spacer(modifier = Modifier.height(10.dp))
                DisclosureBullet(
                    icon = Icons.Rounded.NotificationsOff,
                    text = stringResource(R.string.perm_bullet_quiet)
                )

                if (isPermanentlyDenied) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        color = obs.pendingBg,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(0.9.dp, obs.pending.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.perm_permanently_denied_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = obs.pending,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                ObsGlowButton(
                    text = stringResource(R.string.perm_grant_cta),
                    onClick = onRequestPermission,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("grant_sms_permission_button")
                )

                if (wasDenied || isPermanentlyDenied) {
                    Spacer(modifier = Modifier.height(10.dp))
                    ObsOutlinedGlowButton(
                        text = stringResource(R.string.perm_open_settings),
                        onClick = onOpenAppSettings,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_app_settings_button")
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = stringResource(R.string.perm_system_shortcuts_label),
                style = MaterialTheme.typography.labelMedium,
                color = obs.textMuted
            )
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                QuickSystemChip(
                    icon = Icons.Rounded.SettingsApplications,
                    label = stringResource(R.string.perm_app_info),
                    onClick = onOpenAppSettings,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("perm_app_info_shortcut")
                )
                QuickSystemChip(
                    icon = Icons.Rounded.BatteryChargingFull,
                    label = stringResource(R.string.perm_battery_opt),
                    onClick = onOpenBatterySettings,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("perm_battery_shortcut")
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            TextButton(
                onClick = onContinueManualMode,
                modifier = Modifier.testTag("continue_manual_mode_button")
            ) {
                Text(
                    text = stringResource(R.string.perm_continue_manual),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                    color = obs.textSecondary
                )
            }
        }
    }
}

@Composable
private fun DisclosureBullet(
    icon: ImageVector,
    text: String
) {
    val obs = LocalObsColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = obs.cyanSoft,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
            color = obs.textPrimary
        )
    }
}

@Composable
fun QuickSystemChip(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val obs = LocalObsColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = obs.cardBottom.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, obs.borderSubtle),
        modifier = modifier.height(48.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = obs.cyanGlow,
                modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = obs.textPrimary,
                maxLines = 1
            )
        }
    }
}
