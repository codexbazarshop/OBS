package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.SettingsApplications
import androidx.compose.material.icons.rounded.SimCardDownload
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AppIconVariant
import com.example.data.model.AppThemeColor
import com.example.data.model.BackgroundAnimStyle
import com.example.data.model.CustomBgMediaType
import com.example.data.model.PaymentProvider
import com.example.data.model.SimSlot
import com.example.ui.components.CirclePlusButton
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.CustomBackgroundMediaPanel
import com.example.ui.components.CustomColorStudioSheet
import com.example.ui.components.CustomLogoUploadPanel
import com.example.ui.components.ObsBrandEmblem
import com.example.ui.components.ObsDangerButton
import com.example.ui.components.ObsDashedActionButton
import com.example.ui.components.ObsGlassCard
import com.example.ui.components.ObsLabeledTextField
import com.example.ui.components.ObsOutlinedGlowButton
import com.example.ui.components.ObsSwitch
import com.example.ui.components.accentColor
import com.example.ui.theme.LocalObsColors
import com.example.ui.viewmodel.ObsUiState

@Composable
fun SettingsScreen(
    state: ObsUiState,
    hasSmsPermission: Boolean,
    isBatteryUnrestricted: Boolean,
    onAddManualSms: () -> Unit,
    onSaveApiConfig: (projectName: String, url: String, apiKey: String) -> Unit,
    onTestPing: (url: String, apiKey: String, projectName: String) -> Unit,
    onSelectThemeColor: (AppThemeColor) -> Unit,
    onSelectIconColor: (AppIconVariant) -> Unit,
    onUpdateCustomPalette: (enabled: Boolean, isLight: Boolean, colorsHex: List<Long>) -> Unit,
    onSelectBackgroundAnim: (BackgroundAnimStyle) -> Unit,
    isProcessingMedia: Boolean,
    onUploadCustomLogo: () -> Unit,
    onPinCustomLogoShortcut: () -> Unit,
    onClearCustomLogo: () -> Unit,
    onUploadCustomBgImageGif: () -> Unit,
    onUploadCustomBgVideo: () -> Unit,
    onChangeCustomBgDim: (Float) -> Unit,
    onToggleVideoSound: (Boolean) -> Unit,
    onChangeVideoVolume: (Float) -> Unit,
    onChangeVideoSpeed: (Float) -> Unit,
    onToggleVideoPaused: (Boolean) -> Unit,
    onClearCustomBg: () -> Unit,
    onToggleBkash: (Boolean) -> Unit,
    onToggleNagad: (Boolean) -> Unit,
    onToggleRocket: (Boolean) -> Unit,
    onToggleAllSms: (Boolean) -> Unit,
    onToggleAutoDetectSim: (Boolean) -> Unit,
    onToggleAutoForward: (Boolean) -> Unit,
    onToggleAutoSyncUsed: (Boolean) -> Unit,
    onSelectSimSlot: (SimSlot) -> Unit,
    onToggleDuplicateLock: (Boolean) -> Unit,
    onRetryFailedSync: () -> Unit,
    onSyncUsedStatus: () -> Unit,
    onScanSimInbox: () -> Unit,
    onRequestSmsPermission: () -> Unit,
    onInjectSampleSms: (PaymentProvider?) -> Unit,
    onExportJsonLogs: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onOpenBatteryOpt: () -> Unit,
    onResetDismissedBlocklist: () -> Unit,
    onClearHistoryConfirmed: () -> Unit,
    onDisconnectConfirmed: () -> Unit,
    modifier: Modifier = Modifier
) {
    val obs = LocalObsColors.current
    val clipboard = LocalClipboardManager.current

    var projectName by rememberSaveable { mutableStateOf(state.config.projectName) }
    var gatewayUrl by rememberSaveable { mutableStateOf(state.config.webhookUrl) }
    var secretApiKey by rememberSaveable { mutableStateOf(state.config.secretApiKey) }
    var showApiKey by rememberSaveable { mutableStateOf(false) }

    var showSamplePicker by remember { mutableStateOf(false) }
    var showColorStudio by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var showResetBlocklistConfirm by remember { mutableStateOf(false) }
    var showDisconnectConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(state.config.projectName, state.config.webhookUrl, state.config.secretApiKey) {
        if (projectName.isEmpty() && state.config.projectName.isNotEmpty()) projectName = state.config.projectName
        if (gatewayUrl.isEmpty() && state.config.webhookUrl.isNotEmpty()) gatewayUrl = state.config.webhookUrl
        if (secretApiKey.isEmpty() && state.config.secretApiKey.isNotEmpty()) secretApiKey = state.config.secretApiKey
    }

    val hasUnsavedApiChanges = projectName.trim() != state.config.projectName ||
        gatewayUrl.trim() != state.config.webhookUrl ||
        secretApiKey.trim() != state.config.secretApiKey

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier.fillMaxSize()
    ) {
        // Top Bar
        item(key = "settings_top_bar") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                ObsBrandEmblem(size = 40.dp, showOuterGlow = true)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = obs.textPrimary
                    )
                    if (state.config.projectName.isNotBlank()) {
                        Text(
                            text = state.config.projectName,
                            style = MaterialTheme.typography.bodySmall,
                            color = obs.cyanSoft,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                CirclePlusButton(
                    onClick = onAddManualSms,
                    modifier = Modifier.testTag("settings_add_sms_button")
                )
            }
        }

        // 1. Gateway & API card
        item(key = "settings_gateway_card") {
            ObsGlassCard(
                cornerRadius = 20.dp,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                SectionHeaderLabel(text = stringResource(R.string.settings_gateway_api))
                Spacer(modifier = Modifier.height(12.dp))

                ObsLabeledTextField(
                    label = stringResource(R.string.field_project_name),
                    value = projectName,
                    onValueChange = { projectName = it },
                    placeholder = stringResource(R.string.hint_project_name),
                    fieldTestTag = "settings_project_name_input"
                )
                Spacer(modifier = Modifier.height(12.dp))

                ObsLabeledTextField(
                    label = stringResource(R.string.field_webhook_url),
                    value = gatewayUrl,
                    onValueChange = { gatewayUrl = it },
                    placeholder = stringResource(R.string.hint_webhook_url),
                    isMonospace = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    fieldTestTag = "settings_gateway_url_input"
                )
                Spacer(modifier = Modifier.height(12.dp))

                ObsLabeledTextField(
                    label = stringResource(R.string.field_secret_api_key),
                    value = secretApiKey,
                    onValueChange = { secretApiKey = it },
                    placeholder = stringResource(R.string.hint_secret_api_key),
                    isMonospace = true,
                    visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                    fieldTestTag = "settings_api_key_input",
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { showApiKey = !showApiKey },
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("settings_toggle_api_key")
                            ) {
                                Icon(
                                    imageVector = if (showApiKey) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                    contentDescription = stringResource(R.string.cd_toggle_api_key),
                                    tint = obs.textSecondary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    clipboard.getText()?.text?.trim()?.let { secretApiKey = it }
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentPaste,
                                    contentDescription = stringResource(R.string.cd_paste_clipboard),
                                    tint = obs.cyanGlow,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                )

                state.lastPingResult?.let { result ->
                    Spacer(modifier = Modifier.height(12.dp))
                    PingResultBanner(result = result)
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (hasUnsavedApiChanges) {
                        ObsOutlinedGlowButton(
                            text = stringResource(R.string.settings_save_changes),
                            accent = obs.success,
                            onClick = { onSaveApiConfig(projectName, gatewayUrl, secretApiKey) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_save_api_button")
                        )
                    }
                    ObsOutlinedGlowButton(
                        text = stringResource(if (state.isTestingConnection) R.string.action_testing else R.string.settings_test_ping),
                        enabled = !state.isTestingConnection,
                        onClick = { onTestPing(gatewayUrl, secretApiKey, projectName) },
                        leadingIcon = if (state.isTestingConnection) {
                            {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    color = obs.cyanGlow,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else null,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_test_ping_button")
                    )
                }
            }
        }

        // 2. Appearance & App Logo Switcher (5 full themes + inside/outside home screen icons)
        item(key = "settings_appearance_card") {
            ObsGlassCard(
                cornerRadius = 20.dp,
                glowAccent = obs.cyanGlow.copy(alpha = 0.45f),
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                SectionHeaderLabel(text = stringResource(R.string.settings_appearance))
                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = stringResource(R.string.settings_theme_label),
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.5.sp),
                    color = obs.textPrimary
                )
                Text(
                    text = stringResource(R.string.settings_theme_sub),
                    style = MaterialTheme.typography.bodySmall,
                    color = obs.textMuted
                )
                Spacer(modifier = Modifier.height(12.dp))

                val studioPreviewStops = remember(state.config.customColorsHex) {
                    val raw = state.config.customColorsHex.map { Color(it or 0xFF000000L) }
                    when {
                        raw.isEmpty() -> listOf(Color(0xFF00D2FF), Color(0xFF7C3AED), Color(0xFFFF3D7F))
                        raw.size == 1 -> listOf(raw[0], raw[0])
                        else -> raw
                    }
                }
                val isCustomActive = state.config.useCustomColors

                // 3x2 Theme Color Grid: 5 presets + direct "+ Custom" multi-color option right inside!
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        listOf(AppThemeColor.BLUE, AppThemeColor.WHITE, AppThemeColor.BLACK).forEach { color ->
                            val selected = !isCustomActive && state.config.themeColor == color
                            ThemeColorSwatchItem(
                                color = color,
                                selected = selected,
                                onClick = { onSelectThemeColor(color) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("theme_swatch_${color.code}")
                            )
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        listOf(AppThemeColor.RED, AppThemeColor.GREEN).forEach { color ->
                            val selected = !isCustomActive && state.config.themeColor == color
                            ThemeColorSwatchItem(
                                color = color,
                                selected = selected,
                                onClick = { onSelectThemeColor(color) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("theme_swatch_${color.code}")
                            )
                        }
                        CustomThemeSwatchItem(
                            stops = studioPreviewStops,
                            colorCount = state.config.customColorsHex.size,
                            selected = isCustomActive,
                            onClick = { showColorStudio = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_custom_color_studio_btn")
                        )
                    }
                }

                // Live custom gradient strip shortcut when custom multi-color theme is active
                if (isCustomActive) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        onClick = { showColorStudio = true },
                        shape = RoundedCornerShape(14.dp),
                        color = obs.cyanBg.copy(alpha = 0.72f),
                        border = BorderStroke(1.2.dp, Brush.horizontalGradient(studioPreviewStops)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_edit_custom_colors_strip")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Palette,
                                contentDescription = null,
                                tint = obs.cyanGlow,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(8.dp)
                                    .clip(CircleShape)
                                    .background(Brush.horizontalGradient(studioPreviewStops))
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Edit (${state.config.customColorsHex.size})",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = obs.cyanGlow
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = obs.cyanGlow,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                HorizontalDivider(
                    color = obs.borderMuted.copy(alpha = 0.7f),
                    modifier = Modifier.padding(vertical = 14.dp)
                )

                // Unique Background Animation Selector
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_bg_anim_label),
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.5.sp),
                            color = obs.textPrimary
                        )
                        Text(
                            text = stringResource(R.string.settings_bg_anim_sub),
                            style = MaterialTheme.typography.bodySmall,
                            color = obs.textMuted
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = obs.cyanBg,
                        border = BorderStroke(0.75.dp, obs.cyanGlow.copy(alpha = 0.45f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = obs.cyanGlow,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (state.config.customBgType != CustomBgMediaType.NONE && state.config.customBgPath.isNotBlank()) {
                                    state.config.customBgType.label
                                } else {
                                    obs.resolvedAnimStyle.label
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = obs.cyanGlow
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                val hasCustomBgMedia = state.config.customBgType != CustomBgMediaType.NONE &&
                    state.config.customBgPath.isNotBlank()
                Row(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    BackgroundAnimStyle.entries.forEach { style ->
                        val active = !hasCustomBgMedia && state.config.backgroundAnim == style
                        Surface(
                            onClick = { onSelectBackgroundAnim(style) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) obs.cyanBg else obs.inputFill.copy(alpha = 0.75f),
                            border = BorderStroke(
                                width = if (active) 1.3.dp else 0.85.dp,
                                color = if (active) obs.cyanGlow else obs.borderSubtle
                            ),
                            modifier = Modifier
                                .height(36.dp)
                                .testTag("bg_anim_${style.code}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            ) {
                                Text(
                                    text = style.label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (active) obs.cyanGlow else obs.textSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                CustomBackgroundMediaPanel(
                    activeType = state.config.customBgType,
                    hasActiveFile = state.config.customBgPath.isNotBlank(),
                    dimAlpha = state.config.customBgDim,
                    videoSoundEnabled = state.config.customBgVideoSoundEnabled,
                    videoVolume = state.config.customBgVideoVolume,
                    videoSpeed = state.config.customBgVideoSpeed,
                    videoPaused = state.config.customBgVideoPaused,
                    isBusy = isProcessingMedia,
                    onPickImageOrGif = onUploadCustomBgImageGif,
                    onPickVideo = onUploadCustomBgVideo,
                    onDimChange = onChangeCustomBgDim,
                    onToggleVideoSound = onToggleVideoSound,
                    onVideoVolumeChange = onChangeVideoVolume,
                    onVideoSpeedChange = onChangeVideoSpeed,
                    onToggleVideoPaused = onToggleVideoPaused,
                    onClearCustomBg = onClearCustomBg
                )

                HorizontalDivider(
                    color = obs.borderMuted.copy(alpha = 0.7f),
                    modifier = Modifier.padding(vertical = 14.dp)
                )

                // Independent 9-Icon Launcher & Custom Uploaded Photo Logo
                val hasCustomLogo = state.config.customLogoPath.isNotBlank()
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_logo_label),
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.5.sp),
                            color = obs.textPrimary
                        )
                        Text(
                            text = stringResource(R.string.settings_logo_sub),
                            style = MaterialTheme.typography.bodySmall,
                            color = obs.textMuted
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = obs.inputFill,
                        border = BorderStroke(
                            0.75.dp,
                            (if (hasCustomLogo) obs.cyanGlow else Color(state.config.iconColor.ringHex)).copy(alpha = 0.6f)
                        )
                    ) {
                        Text(
                            text = if (hasCustomLogo) "Custom" else state.config.iconColor.logoTitle,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (hasCustomLogo) obs.cyanGlow else Color(state.config.iconColor.ringHex),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))

                CustomLogoUploadPanel(
                    customLogoPath = state.config.customLogoPath,
                    isBusy = isProcessingMedia,
                    onUploadLogo = onUploadCustomLogo,
                    onPinShortcut = onPinCustomLogoShortcut,
                    onClearLogo = onClearCustomLogo
                )

                Spacer(modifier = Modifier.height(10.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppIconVariant.entries.chunked(3).forEach { rowIcons ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            rowIcons.forEach { variant ->
                                val selected = !hasCustomLogo && state.config.iconColor == variant
                                LogoVariantPickerItem(
                                    variant = variant,
                                    selected = selected,
                                    onClick = { onSelectIconColor(variant) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("logo_picker_${variant.code}")
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Reading & Auto-Forward card
        item(key = "settings_reading_card") {
            ObsGlassCard(
                cornerRadius = 20.dp,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                SectionHeaderLabel(text = stringResource(R.string.settings_reading_forward))
                Spacer(modifier = Modifier.height(8.dp))

                SettingsSwitchRow(
                    label = stringResource(R.string.settings_bkash_reader),
                    checked = state.config.enableBkash,
                    onCheckedChange = onToggleBkash,
                    testTag = "switch_bkash_reader"
                )
                SettingsSwitchRow(
                    label = stringResource(R.string.settings_nagad_reader),
                    checked = state.config.enableNagad,
                    onCheckedChange = onToggleNagad,
                    testTag = "switch_nagad_reader"
                )
                SettingsSwitchRow(
                    label = stringResource(R.string.settings_rocket_reader),
                    checked = state.config.enableRocket,
                    onCheckedChange = onToggleRocket,
                    testTag = "switch_rocket_reader"
                )
                SettingsSwitchRow(
                    label = stringResource(R.string.settings_other_reader),
                    checked = state.config.enableAllSms,
                    onCheckedChange = onToggleAllSms,
                    testTag = "switch_other_reader"
                )

                HorizontalDivider(
                    color = obs.borderMuted.copy(alpha = 0.7f),
                    modifier = Modifier.padding(vertical = 6.dp)
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onToggleAutoDetectSim(!state.config.autoDetectSimPayments) }
                        .padding(vertical = 6.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_auto_detect_sim),
                            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.5.sp),
                            color = obs.textPrimary
                        )
                        Text(
                            text = stringResource(R.string.settings_auto_detect_sim_sub),
                            style = MaterialTheme.typography.bodySmall,
                            color = obs.textMuted
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    ObsSwitch(
                        checked = state.config.autoDetectSimPayments,
                        onCheckedChange = onToggleAutoDetectSim,
                        modifier = Modifier.testTag("switch_auto_detect_sim")
                    )
                }

                SettingsSwitchRow(
                    label = stringResource(R.string.settings_auto_forward),
                    checked = state.config.autoForward,
                    onCheckedChange = onToggleAutoForward,
                    testTag = "switch_auto_forward"
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onToggleAutoSyncUsed(!state.config.autoSyncUsedStatus) }
                        .padding(vertical = 6.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_auto_sync_used),
                            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.5.sp),
                            color = obs.textPrimary
                        )
                        Text(
                            text = stringResource(R.string.settings_auto_sync_used_sub),
                            style = MaterialTheme.typography.bodySmall,
                            color = obs.textMuted
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (state.config.autoSyncUsedStatus) "ON" else "OFF",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (state.config.autoSyncUsedStatus) obs.cyanGlow else obs.textMuted
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    ObsSwitch(
                        checked = state.config.autoSyncUsedStatus,
                        onCheckedChange = onToggleAutoSyncUsed,
                        modifier = Modifier.testTag("switch_auto_sync_used")
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.section_select_sim),
                    style = MaterialTheme.typography.labelMedium,
                    color = obs.textMuted
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SimSlot.entries.forEach { slot ->
                        val active = state.config.simSlot == slot
                        Surface(
                            onClick = { onSelectSimSlot(slot) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) obs.cyanBg else obs.inputFill,
                            border = BorderStroke(1.dp, if (active) obs.cyanGlow else obs.borderSubtle),
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .testTag("settings_sim_${slot.code}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = slot.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) obs.cyanGlow else obs.textSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Actions & Demo Tools card
        item(key = "settings_actions_card") {
            ObsGlassCard(
                cornerRadius = 20.dp,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                SectionHeaderLabel(text = stringResource(R.string.settings_actions))
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ObsDashedActionButton(
                        text = stringResource(R.string.settings_add_manual),
                        onClick = onAddManualSms,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_manual_sms_pill")
                    )
                    ObsOutlinedGlowButton(
                        text = if (state.isRetryingSync) {
                            "Syncing…"
                        } else if (state.unsentQueueCount > 0) {
                            "Retry (${state.unsentQueueCount})"
                        } else {
                            stringResource(R.string.settings_retry_failed)
                        },
                        enabled = !state.isRetryingSync,
                        accent = if (state.unsentQueueCount > 0) obs.pending else obs.textSecondary,
                        onClick = onRetryFailedSync,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Sync,
                                contentDescription = null,
                                tint = if (state.unsentQueueCount > 0) obs.pending else obs.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_retry_failed_button")
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onToggleDuplicateLock(!state.config.duplicateTrxLock) }
                        .padding(vertical = 4.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_duplicate_lock),
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.5.sp),
                            color = obs.textPrimary
                        )
                        Text(
                            text = stringResource(R.string.settings_duplicate_lock_sub),
                            style = MaterialTheme.typography.bodySmall,
                            color = obs.textMuted
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (state.config.duplicateTrxLock) "ON" else "OFF",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (state.config.duplicateTrxLock) obs.cyanGlow else obs.textMuted
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    ObsSwitch(
                        checked = state.config.duplicateTrxLock,
                        onCheckedChange = onToggleDuplicateLock,
                        modifier = Modifier.testTag("switch_duplicate_lock")
                    )
                }

                HorizontalDivider(
                    color = obs.borderMuted.copy(alpha = 0.7f),
                    modifier = Modifier.padding(vertical = 10.dp)
                )

                SettingsActionTile(
                    icon = Icons.Rounded.Sync,
                    title = if (state.isSyncingClaims) {
                        "Checking website status…"
                    } else {
                        stringResource(R.string.settings_sync_used_now)
                    },
                    subtitle = run {
                        val unusedTotal = state.allPayments.count { !it.isUsed }
                        val lastLabel = state.lastClaimSyncAt?.let { ts ->
                            val fmt = java.text.SimpleDateFormat("hh:mm:ss a", java.util.Locale.US)
                            " • Last: ${fmt.format(java.util.Date(ts))}"
                        }.orEmpty()
                        "$unusedTotal unclaimed locally$lastLabel"
                    },
                    onClick = { if (!state.isSyncingClaims) onSyncUsedStatus() },
                    testTag = "settings_sync_used_now_button"
                )

                Spacer(modifier = Modifier.height(8.dp))

                SettingsActionTile(
                    icon = Icons.Rounded.Science,
                    title = stringResource(R.string.settings_sample_injector),
                    subtitle = "Inject test bKash, Nagad, Rocket, or Bank SMS",
                    onClick = { showSamplePicker = !showSamplePicker },
                    testTag = "settings_sample_injector_button"
                )
                if (showSamplePicker) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        PaymentProvider.entries.forEach { provider ->
                            val accent = provider.accentColor()
                            Surface(
                                onClick = { onInjectSampleSms(provider) },
                                shape = RoundedCornerShape(12.dp),
                                color = accent.copy(alpha = 0.16f),
                                border = BorderStroke(0.9.dp, accent.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                                    .testTag("inject_sample_${provider.code}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = if (provider == PaymentProvider.OTHER) "Bank" else provider.displayName,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = obs.textPrimary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                SettingsActionTile(
                    icon = Icons.Rounded.FileDownload,
                    title = stringResource(R.string.settings_export_json),
                    subtitle = "Save ${state.allPayments.size} local records as JSON file",
                    onClick = onExportJsonLogs,
                    testTag = "settings_export_json_button"
                )

                Spacer(modifier = Modifier.height(8.dp))

                SettingsActionTile(
                    icon = Icons.Rounded.SimCardDownload,
                    title = if (hasSmsPermission) {
                        stringResource(R.string.settings_sync_inbox)
                    } else {
                        stringResource(R.string.perm_grant_cta)
                    },
                    subtitle = if (hasSmsPermission) {
                        if (state.isScanningInbox) "Scanning recent SIM inbox messages…"
                        else "Read existing payment SMS from device inbox"
                    } else {
                        "Enable automatic SIM SMS capture"
                    },
                    onClick = {
                        if (hasSmsPermission) onScanSimInbox() else onRequestSmsPermission()
                    },
                    testTag = "settings_scan_inbox_button"
                )

                if (state.dismissedSmsCount > 0) {
                    Spacer(modifier = Modifier.height(8.dp))
                    SettingsActionTile(
                        icon = Icons.Rounded.Block,
                        title = stringResource(R.string.settings_dismissed_title, state.dismissedSmsCount),
                        subtitle = stringResource(R.string.settings_dismissed_sub),
                        onClick = { showResetBlocklistConfirm = true },
                        testTag = "settings_reset_blocklist_button"
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                TextButton(
                    onClick = { showClearConfirm = true },
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .testTag("settings_clear_history_button")
                ) {
                    Text(
                        text = stringResource(R.string.settings_clear_history),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = obs.dangerCoral
                    )
                }
            }
        }

        // 5. Required Permissions & App Info Setup Checklist
        item(key = "settings_permissions_card") {
            val allReady = hasSmsPermission && isBatteryUnrestricted
            ObsGlassCard(
                cornerRadius = 20.dp,
                glowAccent = if (allReady) obs.success.copy(alpha = 0.55f) else obs.pending.copy(alpha = 0.65f),
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        SectionHeaderLabel(text = stringResource(R.string.settings_permissions_title))
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.settings_permissions_sub),
                            style = MaterialTheme.typography.bodySmall,
                            color = obs.textMuted
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (allReady) obs.successBg else obs.pendingBg,
                        border = BorderStroke(
                            0.8.dp,
                            (if (allReady) obs.success else obs.pending).copy(alpha = 0.5f)
                        )
                    ) {
                        val readyCount = (if (hasSmsPermission) 1 else 0) + (if (isBatteryUnrestricted) 1 else 0)
                        Text(
                            text = "$readyCount/2 Ready",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (allReady) obs.success else obs.pending,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                PermissionSetupRow(
                    icon = Icons.Rounded.Sms,
                    title = stringResource(R.string.perm_item_sms_title),
                    subtitle = stringResource(R.string.perm_item_sms_desc),
                    statusLabel = stringResource(
                        if (hasSmsPermission) R.string.perm_badge_allowed else R.string.perm_badge_needed
                    ),
                    isComplete = hasSmsPermission,
                    onClick = {
                        if (hasSmsPermission) onOpenAppInfo() else onRequestSmsPermission()
                    },
                    testTag = "settings_perm_sms_row"
                )

                Spacer(modifier = Modifier.height(8.dp))

                PermissionSetupRow(
                    icon = Icons.Rounded.BatteryChargingFull,
                    title = stringResource(R.string.perm_item_bg_title),
                    subtitle = stringResource(R.string.perm_item_bg_desc),
                    statusLabel = stringResource(
                        if (isBatteryUnrestricted) R.string.perm_badge_enabled else R.string.perm_badge_needed
                    ),
                    isComplete = isBatteryUnrestricted,
                    onClick = onOpenBatteryOpt,
                    testTag = "settings_battery_opt_btn"
                )

                Spacer(modifier = Modifier.height(8.dp))

                PermissionSetupRow(
                    icon = Icons.Rounded.SettingsApplications,
                    title = stringResource(R.string.perm_item_appinfo_title),
                    subtitle = stringResource(R.string.perm_item_appinfo_desc),
                    statusLabel = stringResource(R.string.perm_badge_open),
                    isComplete = null,
                    onClick = onOpenAppInfo,
                    testTag = "settings_app_info_btn"
                )
            }
        }

        // 6. Danger Zone card
        item(key = "settings_danger_card") {
            ObsGlassCard(
                cornerRadius = 20.dp,
                glowAccent = obs.danger.copy(alpha = 0.45f),
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                SectionHeaderLabel(
                    text = stringResource(R.string.settings_danger_zone),
                    color = obs.dangerCoral
                )
                Spacer(modifier = Modifier.height(12.dp))
                ObsDangerButton(
                    text = stringResource(R.string.settings_disconnect),
                    onClick = { showDisconnectConfirm = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_disconnect_button")
                )
            }
        }
    }

    if (showClearConfirm) {
        ConfirmActionDialog(
            title = stringResource(R.string.confirm_clear_title),
            body = stringResource(R.string.confirm_clear_body),
            confirmLabel = stringResource(R.string.action_clear_all),
            onDismiss = { showClearConfirm = false },
            onConfirm = {
                showClearConfirm = false
                onClearHistoryConfirmed()
            }
        )
    }

    if (showResetBlocklistConfirm) {
        ConfirmActionDialog(
            title = stringResource(R.string.confirm_reset_blocklist_title),
            body = stringResource(R.string.confirm_reset_blocklist_body),
            confirmLabel = stringResource(R.string.action_reset),
            onDismiss = { showResetBlocklistConfirm = false },
            onConfirm = {
                showResetBlocklistConfirm = false
                onResetDismissedBlocklist()
            }
        )
    }

    if (showColorStudio) {
        CustomColorStudioSheet(
            initialColorsHex = state.config.customColorsHex,
            initialIsLight = state.config.customIsLight,
            iconColor = state.config.iconColor,
            onDismiss = { showColorStudio = false },
            onApply = { isLight, colorsHex ->
                showColorStudio = false
                onUpdateCustomPalette(true, isLight, colorsHex)
            }
        )
    }

    if (showDisconnectConfirm) {
        ConfirmActionDialog(
            title = stringResource(R.string.confirm_disconnect_title),
            body = stringResource(R.string.confirm_disconnect_body),
            confirmLabel = stringResource(R.string.action_disconnect),
            onDismiss = { showDisconnectConfirm = false },
            onConfirm = {
                showDisconnectConfirm = false
                onDisconnectConfirmed()
            }
        )
    }
}

@Composable
private fun ThemeColorSwatchItem(
    color: AppThemeColor,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val obs = LocalObsColors.current
    val fill = Color(color.swatchHex)
    val ring = Color(color.ringHex)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) obs.cyanBg else obs.inputFill.copy(alpha = 0.65f))
            .border(
                width = if (selected) 1.5.dp else 0.85.dp,
                color = if (selected) obs.cyanGlow else obs.borderSubtle,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp, horizontal = 4.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(fill, ring.copy(alpha = if (color == AppThemeColor.WHITE) 0.25f else 0.45f))
                    )
                )
                .border(
                    width = 2.dp,
                    color = ring,
                    shape = CircleShape
                )
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = color.label,
                    tint = if (color == AppThemeColor.WHITE) Color(0xFF0369A1) else Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Text(
            text = color.label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) obs.cyanGlow else obs.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CustomThemeSwatchItem(
    stops: List<Color>,
    colorCount: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val obs = LocalObsColors.current
    val rainbowRing = remember(stops) {
        if (selected && stops.size >= 2) stops + stops.first()
        else listOf(Color(0xFF00D2FF), Color(0xFF7C3AED), Color(0xFFFF3D7F), Color(0xFFF59E0B), Color(0xFF10E89B), Color(0xFF00D2FF))
    }
    val iconTint = if (selected && stops.map { it.luminance() }.average() > 0.48) {
        Color(0xFF070C14)
    } else {
        Color.White
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) obs.cyanBg else obs.inputFill.copy(alpha = 0.65f))
            .border(
                width = if (selected) 1.6.dp else 1.dp,
                brush = Brush.horizontalGradient(
                    if (selected) stops else rainbowRing.map { it.copy(alpha = 0.55f) }
                ),
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp, horizontal = 4.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(Brush.sweepGradient(rainbowRing))
                .border(
                    width = 2.dp,
                    color = if (selected) Color.White else Color.White.copy(alpha = 0.55f),
                    shape = CircleShape
                )
        ) {
            Icon(
                imageVector = if (selected) Icons.Rounded.Check else Icons.Rounded.Add,
                contentDescription = stringResource(R.string.settings_custom_studio_title),
                tint = iconTint,
                modifier = Modifier.size(18.dp)
            )
        }
        Text(
            text = if (selected) "Custom ($colorCount)" else "Custom +",
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
            ),
            color = if (selected) obs.cyanGlow else obs.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun LogoVariantPickerItem(
    variant: AppIconVariant,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val obs = LocalObsColors.current
    val ring = Color(variant.ringHex)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier
            .clip(RoundedCornerShape(15.dp))
            .background(if (selected) ring.copy(alpha = 0.16f) else obs.inputFill.copy(alpha = 0.60f))
            .border(
                width = if (selected) 1.6.dp else 0.85.dp,
                color = if (selected) ring else obs.borderSubtle,
                shape = RoundedCornerShape(15.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 6.dp)
    ) {
        Box(contentAlignment = Alignment.BottomEnd) {
            ObsBrandEmblem(
                size = 44.dp,
                showOuterGlow = selected,
                iconColorOverride = variant
            )
            if (selected) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(ring)
                        .border(1.2.dp, obs.cardBottom, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = if (ring.luminance() > 0.52f) Color(0xFF070C14) else Color.White,
                        modifier = Modifier.size(10.dp)
                    )
                }
            }
        }
        Text(
            text = variant.label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) obs.textPrimary else obs.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = variant.logoTitle,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = if (selected) ring else obs.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PermissionSetupRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    statusLabel: String,
    isComplete: Boolean?,
    onClick: () -> Unit,
    testTag: String
) {
    val obs = LocalObsColors.current
    val badgeColor = when (isComplete) {
        true -> obs.success
        false -> obs.pending
        null -> obs.cyanGlow
    }
    val badgeBg = when (isComplete) {
        true -> obs.successBg
        false -> obs.pendingBg
        null -> obs.cyanBg
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = obs.inputFill.copy(alpha = 0.82f),
        border = BorderStroke(
            width = 0.9.dp,
            color = if (isComplete == false) obs.pending.copy(alpha = 0.45f) else obs.borderSubtle.copy(alpha = 0.85f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(badgeBg)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = badgeColor,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(modifier = Modifier.width(11.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = obs.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 15.5.sp),
                    color = obs.textMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = badgeBg,
                border = BorderStroke(0.75.dp, badgeColor.copy(alpha = 0.45f))
            ) {
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = badgeColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = obs.textMuted,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun SectionHeaderLabel(
    text: String,
    color: Color? = null
) {
    val obs = LocalObsColors.current
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall.copy(
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.4.sp
        ),
        color = color ?: obs.textSecondary
    )
}

@Composable
private fun SettingsSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val obs = LocalObsColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable { onCheckedChange(!checked) }
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.5.sp),
            color = obs.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = if (checked) "ON" else "OFF",
            style = MaterialTheme.typography.labelMedium,
            color = if (checked) obs.cyanGlow else obs.textMuted
        )
        Spacer(modifier = Modifier.width(8.dp))
        ObsSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun SettingsActionTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    val obs = LocalObsColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = obs.inputFill.copy(alpha = 0.78f),
        border = BorderStroke(0.9.dp, obs.borderSubtle.copy(alpha = 0.8f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = obs.cyanGlow,
                modifier = Modifier.size(21.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = obs.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = obs.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
