package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.CustomBgMediaType
import com.example.ui.theme.LocalObsColors
import kotlin.math.abs
import kotlin.math.roundToInt

private val VIDEO_SPEED_OPTIONS = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f)

/**
 * Settings sub-panel for uploading a custom background Photo, animated GIF/WebP,
 * or unlimited full-length looping Video with live sound/music volume, mute/unmute,
 * play/pause, playback speed, and dim overlay controls.
 */
@Composable
fun CustomBackgroundMediaPanel(
    activeType: CustomBgMediaType,
    hasActiveFile: Boolean,
    dimAlpha: Float,
    videoSoundEnabled: Boolean,
    videoVolume: Float,
    videoSpeed: Float,
    videoPaused: Boolean,
    isBusy: Boolean,
    onPickImageOrGif: () -> Unit,
    onPickVideo: () -> Unit,
    onDimChange: (Float) -> Unit,
    onToggleVideoSound: (Boolean) -> Unit,
    onVideoVolumeChange: (Float) -> Unit,
    onVideoSpeedChange: (Float) -> Unit,
    onToggleVideoPaused: (Boolean) -> Unit,
    onClearCustomBg: () -> Unit,
    modifier: Modifier = Modifier
) {
    val obs = LocalObsColors.current
    val isActive = hasActiveFile && activeType != CustomBgMediaType.NONE
    val isVideoActive = isActive && activeType == CustomBgMediaType.VIDEO

    Surface(
        shape = RoundedCornerShape(15.dp),
        color = if (isActive) obs.cyanBg.copy(alpha = 0.55f) else obs.inputFill.copy(alpha = 0.72f),
        border = BorderStroke(
            width = if (isActive) 1.25.dp else 0.85.dp,
            color = if (isActive) obs.cyanGlow.copy(alpha = 0.7f) else obs.borderSubtle
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_custom_bg_title),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = obs.textPrimary
                    )
                    Text(
                        text = stringResource(R.string.settings_custom_bg_sub),
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                        color = obs.textMuted
                    )
                }
                if (isBusy) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        color = obs.cyanGlow,
                        modifier = Modifier.size(18.dp)
                    )
                } else if (isActive) {
                    Surface(
                        onClick = onClearCustomBg,
                        shape = RoundedCornerShape(10.dp),
                        color = obs.dangerBg.copy(alpha = 0.85f),
                        border = BorderStroke(0.75.dp, obs.dangerCoral.copy(alpha = 0.55f)),
                        modifier = Modifier.testTag("settings_clear_custom_bg_btn")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.action_reset),
                                tint = obs.dangerCoral,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = stringResource(R.string.action_reset),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = obs.dangerCoral
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                val imgActive = isActive && (activeType == CustomBgMediaType.IMAGE || activeType == CustomBgMediaType.GIF)
                Surface(
                    onClick = onPickImageOrGif,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(12.dp),
                    color = if (imgActive) obs.cyanBg else obs.cardBottom.copy(alpha = 0.88f),
                    border = BorderStroke(
                        width = if (imgActive) 1.3.dp else 0.9.dp,
                        color = if (imgActive) obs.cyanGlow else obs.borderSubtle
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("settings_upload_bg_image_gif_btn")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Image,
                            contentDescription = null,
                            tint = if (imgActive) obs.cyanGlow else obs.cyanSoft,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (imgActive) "${activeType.label} Active" else stringResource(R.string.action_upload_photo_gif),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (imgActive) obs.cyanGlow else obs.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    onClick = onPickVideo,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(12.dp),
                    color = if (isVideoActive) obs.cyanBg else obs.cardBottom.copy(alpha = 0.88f),
                    border = BorderStroke(
                        width = if (isVideoActive) 1.3.dp else 0.9.dp,
                        color = if (isVideoActive) obs.cyanGlow else obs.borderSubtle
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("settings_upload_bg_video_btn")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Movie,
                            contentDescription = null,
                            tint = if (isVideoActive) obs.cyanGlow else obs.cyanSoft,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isVideoActive) "Change Video" else stringResource(R.string.action_upload_video),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isVideoActive) obs.cyanGlow else obs.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (isActive) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.settings_bg_dim_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = obs.textSecondary
                    )
                    Text(
                        text = "${(dimAlpha * 100f).roundToInt()}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = obs.cyanGlow
                    )
                }
                Slider(
                    value = dimAlpha.coerceIn(0.15f, 0.85f),
                    onValueChange = onDimChange,
                    valueRange = 0.15f..0.85f,
                    colors = SliderDefaults.colors(
                        thumbColor = obs.cyanGlow,
                        activeTrackColor = obs.cyanGlow,
                        inactiveTrackColor = obs.borderSubtle
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_bg_dim_slider")
                )
            }

            // Full Video Audio, Volume Slider, Play/Pause, & Speed Controls
            if (isVideoActive) {
                HorizontalDivider(
                    color = obs.borderMuted.copy(alpha = 0.65f),
                    modifier = Modifier.padding(vertical = 6.dp)
                )

                val effectiveVolume = if (videoSoundEnabled) videoVolume.coerceIn(0f, 1f) else 0f
                val volumeIcon = when {
                    !videoSoundEnabled || effectiveVolume <= 0.01f -> Icons.AutoMirrored.Rounded.VolumeOff
                    effectiveVolume < 0.5f -> Icons.AutoMirrored.Rounded.VolumeDown
                    else -> Icons.AutoMirrored.Rounded.VolumeUp
                }

                // Quick Sound ON/OFF + Play/Pause pills
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        onClick = { onToggleVideoSound(!videoSoundEnabled) },
                        shape = RoundedCornerShape(11.dp),
                        color = if (videoSoundEnabled) obs.successBg.copy(alpha = 0.85f) else obs.cardBottom,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (videoSoundEnabled) obs.success.copy(alpha = 0.65f) else obs.borderSubtle
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .testTag("settings_video_sound_toggle")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        ) {
                            Icon(
                                imageVector = volumeIcon,
                                contentDescription = stringResource(R.string.cd_toggle_video_sound),
                                tint = if (videoSoundEnabled) obs.success else obs.textMuted,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(
                                    if (videoSoundEnabled) R.string.video_sound_on else R.string.video_sound_muted
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (videoSoundEnabled) obs.success else obs.textSecondary,
                                maxLines = 1
                            )
                        }
                    }

                    Surface(
                        onClick = { onToggleVideoPaused(!videoPaused) },
                        shape = RoundedCornerShape(11.dp),
                        color = if (!videoPaused) obs.cyanBg else obs.cardBottom,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (!videoPaused) obs.cyanGlow.copy(alpha = 0.60f) else obs.borderSubtle
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .testTag("settings_video_pause_toggle")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        ) {
                            Icon(
                                imageVector = if (videoPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                contentDescription = null,
                                tint = if (!videoPaused) obs.cyanGlow else obs.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = stringResource(
                                    if (videoPaused) R.string.video_state_paused else R.string.video_state_playing
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (!videoPaused) obs.cyanGlow else obs.textSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Live Sound Volume Slider (0% - 100%)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = volumeIcon,
                            contentDescription = null,
                            tint = if (videoSoundEnabled) obs.cyanSoft else obs.textMuted,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = stringResource(R.string.settings_video_volume_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = obs.textSecondary
                        )
                    }
                    Text(
                        text = if (videoSoundEnabled) "${(videoVolume * 100f).roundToInt()}%" else "Muted",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (videoSoundEnabled) obs.cyanGlow else obs.textMuted
                    )
                }
                Slider(
                    value = effectiveVolume,
                    onValueChange = { newVol ->
                        if (newVol <= 0.01f) {
                            onVideoVolumeChange(0f)
                            onToggleVideoSound(false)
                        } else {
                            onVideoVolumeChange(newVol)
                        }
                    },
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = if (videoSoundEnabled) obs.success else obs.textMuted,
                        activeTrackColor = if (videoSoundEnabled) obs.success else obs.textMuted,
                        inactiveTrackColor = obs.borderSubtle
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_video_volume_slider")
                )

                // Bonus: Playback Speed chips (0.5x .. 1.5x)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Speed,
                        contentDescription = null,
                        tint = obs.textMuted,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = stringResource(R.string.settings_video_speed_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = obs.textSecondary
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    VIDEO_SPEED_OPTIONS.forEach { spd ->
                        val activeSpd = abs(videoSpeed - spd) < 0.02f
                        val label = if (spd == 1.0f) "1x" else "${spd}x"
                        Surface(
                            onClick = { onVideoSpeedChange(spd) },
                            shape = RoundedCornerShape(9.dp),
                            color = if (activeSpd) obs.cyanBg else obs.cardBottom.copy(alpha = 0.85f),
                            border = BorderStroke(
                                width = if (activeSpd) 1.15.dp else 0.75.dp,
                                color = if (activeSpd) obs.cyanGlow else obs.borderMuted
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(30.dp)
                                .testTag("settings_video_speed_${label.replace(".", "_")}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.5.sp,
                                        fontWeight = if (activeSpd) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (activeSpd) obs.cyanGlow else obs.textSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(7.dp))
                Text(
                    text = stringResource(R.string.settings_video_autostop_note),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                    color = obs.textMuted
                )
            }
        }
    }
}

/**
 * Settings sub-panel allowing the user to upload any gallery photo as their custom OBS logo
 * and optionally pin a Home Screen shortcut bearing that exact photo.
 */
@Composable
fun CustomLogoUploadPanel(
    customLogoPath: String,
    isBusy: Boolean,
    onUploadLogo: () -> Unit,
    onPinShortcut: () -> Unit,
    onClearLogo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val obs = LocalObsColors.current
    val hasCustom = customLogoPath.isNotBlank()

    Surface(
        shape = RoundedCornerShape(15.dp),
        color = if (hasCustom) obs.cyanBg.copy(alpha = 0.55f) else obs.inputFill.copy(alpha = 0.72f),
        border = BorderStroke(
            width = if (hasCustom) 1.3.dp else 0.85.dp,
            color = if (hasCustom) obs.cyanGlow.copy(alpha = 0.72f) else obs.borderSubtle
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (hasCustom) {
                    ObsBrandEmblem(
                        size = 48.dp,
                        showOuterGlow = true,
                        customLogoPathOverride = customLogoPath
                    )
                } else {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(obs.cardBottom)
                            .border(1.2.dp, obs.cyanSoft.copy(alpha = 0.55f), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddPhotoAlternate,
                            contentDescription = null,
                            tint = obs.cyanGlow,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_custom_logo_title),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = obs.textPrimary
                    )
                    Text(
                        text = stringResource(R.string.settings_custom_logo_sub),
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.2.sp),
                        color = obs.textMuted
                    )
                }

                if (isBusy) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        color = obs.cyanGlow,
                        modifier = Modifier.size(18.dp)
                    )
                } else if (hasCustom) {
                    Surface(
                        onClick = onClearLogo,
                        shape = RoundedCornerShape(10.dp),
                        color = obs.dangerBg.copy(alpha = 0.85f),
                        border = BorderStroke(0.75.dp, obs.dangerCoral.copy(alpha = 0.55f)),
                        modifier = Modifier.testTag("settings_clear_custom_logo_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.action_reset),
                            tint = obs.dangerCoral,
                            modifier = Modifier
                                .padding(6.dp)
                                .size(15.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    onClick = onUploadLogo,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(12.dp),
                    color = obs.cardBottom.copy(alpha = 0.90f),
                    border = BorderStroke(1.dp, obs.cyanGlow.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .testTag("settings_upload_custom_logo_btn")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddPhotoAlternate,
                            contentDescription = null,
                            tint = obs.cyanGlow,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(
                                if (hasCustom) R.string.action_change_logo else R.string.action_upload_logo
                            ),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = obs.cyanGlow,
                            maxLines = 1
                        )
                    }
                }

                if (hasCustom) {
                    Surface(
                        onClick = onPinShortcut,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(12.dp),
                        color = obs.successBg.copy(alpha = 0.82f),
                        border = BorderStroke(1.dp, obs.success.copy(alpha = 0.58f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .testTag("settings_pin_custom_logo_btn")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddToHomeScreen,
                                contentDescription = null,
                                tint = obs.success,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.action_pin_home_icon),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = obs.success,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
