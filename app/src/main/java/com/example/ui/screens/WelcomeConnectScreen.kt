package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.GatewayConfig
import com.example.data.model.PaymentProvider
import com.example.data.model.SimSlot
import com.example.data.network.WebhookResult
import com.example.ui.components.ObsBrandEmblem
import com.example.ui.components.ObsGlassCard
import com.example.ui.components.ObsGlowButton
import com.example.ui.components.ObsLabeledTextField
import com.example.ui.components.ObsOutlinedGlowButton
import com.example.ui.components.ProviderLogoBadge
import com.example.ui.theme.LocalObsColors

@Composable
fun WelcomeConnectScreen(
    initialConfig: GatewayConfig,
    isTestingConnection: Boolean,
    lastPingResult: WebhookResult?,
    isValidUrl: (String) -> Boolean,
    onTestConnection: (url: String, apiKey: String, projectName: String) -> Unit,
    onClearPing: () -> Unit,
    onSaveAndConnect: (
        projectName: String,
        webhookUrl: String,
        secretApiKey: String,
        simSlot: SimSlot,
        enableBkash: Boolean,
        enableNagad: Boolean,
        enableRocket: Boolean,
        enableAllSms: Boolean
    ) -> Unit
) {
    var showForm by rememberSaveable { mutableStateOf(false) }

    BackHandler(enabled = showForm) {
        onClearPing()
        showForm = false
    }

    AnimatedContent(
        targetState = showForm,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "welcome_connect_switch"
    ) { inForm ->
        if (!inForm) {
            WelcomeLandingView(
                onAddProject = { showForm = true }
            )
        } else {
            NewProjectConnectForm(
                initialConfig = initialConfig,
                isTestingConnection = isTestingConnection,
                lastPingResult = lastPingResult,
                isValidUrl = isValidUrl,
                onBack = {
                    onClearPing()
                    showForm = false
                },
                onTestConnection = onTestConnection,
                onSaveAndConnect = onSaveAndConnect
            )
        }
    }
}

@Composable
private fun WelcomeLandingView(
    onAddProject: () -> Unit
) {
    val obs = LocalObsColors.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(horizontal = 24.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 32.dp)
        ) {
            ObsBrandEmblem(size = 112.dp, showOuterGlow = true)

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = stringResource(R.string.welcome_headline),
                style = MaterialTheme.typography.displaySmall.copy(
                    fontSize = 38.sp,
                    letterSpacing = 2.5.sp
                ),
                color = obs.textPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.brand_subtitle),
                style = MaterialTheme.typography.titleMedium,
                color = obs.cyanGlow,
                letterSpacing = 0.6.sp
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = stringResource(R.string.welcome_desc),
                style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 23.sp),
                color = obs.textSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(28.dp))

            ObsGlassCard(
                cornerRadius = 20.dp,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    WelcomeFeatureBadge(
                        icon = Icons.Rounded.Lock,
                        label = "AES-256 Key"
                    )
                    WelcomeFeatureBadge(
                        icon = Icons.Rounded.Storage,
                        label = "SQLite Queue"
                    )
                    WelcomeFeatureBadge(
                        icon = Icons.Rounded.VerifiedUser,
                        label = "TrxID Lock"
                    )
                }
            }

            Spacer(modifier = Modifier.height(26.dp))

            // Supported providers strip
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                PaymentProvider.entries.forEach { provider ->
                    ProviderLogoBadge(provider = provider, size = 40.dp)
                }
            }

            Spacer(modifier = Modifier.height(34.dp))

            ObsGlowButton(
                text = stringResource(R.string.welcome_add_project),
                onClick = onAddProject,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = obs.onAccentButton,
                        modifier = Modifier.size(20.dp)
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("welcome_add_project_button")
            )
        }
    }
}

@Composable
private fun WelcomeFeatureBadge(
    icon: ImageVector,
    label: String
) {
    val obs = LocalObsColors.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = obs.cyanGlow,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = obs.textSecondary
        )
    }
}

@Composable
private fun NewProjectConnectForm(
    initialConfig: GatewayConfig,
    isTestingConnection: Boolean,
    lastPingResult: WebhookResult?,
    isValidUrl: (String) -> Boolean,
    onBack: () -> Unit,
    onTestConnection: (url: String, apiKey: String, projectName: String) -> Unit,
    onSaveAndConnect: (
        projectName: String,
        webhookUrl: String,
        secretApiKey: String,
        simSlot: SimSlot,
        enableBkash: Boolean,
        enableNagad: Boolean,
        enableRocket: Boolean,
        enableAllSms: Boolean
    ) -> Unit
) {
    val obs = LocalObsColors.current
    val clipboard = LocalClipboardManager.current

    var projectName by rememberSaveable { mutableStateOf(initialConfig.projectName) }
    var webhookUrl by rememberSaveable { mutableStateOf(initialConfig.webhookUrl) }
    var apiKey by rememberSaveable { mutableStateOf(initialConfig.secretApiKey) }
    var showApiKey by rememberSaveable { mutableStateOf(false) }
    var simSlot by rememberSaveable { mutableStateOf(initialConfig.simSlot) }
    var enableBkash by rememberSaveable { mutableStateOf(initialConfig.enableBkash) }
    var enableNagad by rememberSaveable { mutableStateOf(initialConfig.enableNagad) }
    var enableRocket by rememberSaveable { mutableStateOf(initialConfig.enableRocket) }
    var enableAllSms by rememberSaveable { mutableStateOf(initialConfig.enableAllSms) }

    var nameError by remember { mutableStateOf<String?>(null) }
    var urlError by remember { mutableStateOf<String?>(null) }
    var keyError by remember { mutableStateOf<String?>(null) }

    val errEmptyName = stringResource(R.string.error_empty_project_name)
    val errInvalidUrl = stringResource(R.string.error_invalid_webhook)
    val errEmptyKey = stringResource(R.string.error_empty_api_key)

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header row matching New Project mockup
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("connect_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = obs.textSecondary
                    )
                }
                ObsBrandEmblem(size = 44.dp, showOuterGlow = true)
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = stringResource(R.string.connect_new_project_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = obs.textPrimary
                    )
                    Text(
                        text = stringResource(R.string.connect_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = obs.textSecondary
                    )
                }
            }

            ObsGlassCard(
                cornerRadius = 22.dp,
                glowAccent = obs.cyanSoft.copy(alpha = 0.55f),
                contentPadding = PaddingValues(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                ObsLabeledTextField(
                    label = stringResource(R.string.field_project_name),
                    value = projectName,
                    onValueChange = {
                        projectName = it
                        nameError = null
                    },
                    placeholder = stringResource(R.string.hint_project_name),
                    isError = nameError != null,
                    errorText = nameError,
                    fieldTestTag = "project_name_input"
                )

                Spacer(modifier = Modifier.height(14.dp))

                ObsLabeledTextField(
                    label = stringResource(R.string.field_webhook_url),
                    value = webhookUrl,
                    onValueChange = {
                        webhookUrl = it
                        urlError = null
                    },
                    placeholder = stringResource(R.string.hint_webhook_url),
                    isMonospace = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    isError = urlError != null,
                    errorText = urlError,
                    fieldTestTag = "webhook_url_input"
                )

                Spacer(modifier = Modifier.height(14.dp))

                ObsLabeledTextField(
                    label = stringResource(R.string.field_secret_api_key),
                    value = apiKey,
                    onValueChange = {
                        apiKey = it
                        keyError = null
                    },
                    placeholder = stringResource(R.string.hint_secret_api_key),
                    isMonospace = true,
                    visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                    isError = keyError != null,
                    errorText = keyError,
                    fieldTestTag = "secret_api_key_input",
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { showApiKey = !showApiKey },
                                modifier = Modifier
                                    .size(38.dp)
                                    .testTag("toggle_api_key_visibility")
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
                                    clipboard.getText()?.text?.trim()?.let {
                                        apiKey = it
                                        keyError = null
                                    }
                                },
                                modifier = Modifier
                                    .size(38.dp)
                                    .testTag("paste_api_key_button")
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

                Spacer(modifier = Modifier.height(18.dp))

                // SIM Selector radio row
                Text(
                    text = stringResource(R.string.section_select_sim),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = obs.textPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SimSlot.entries.forEach { slot ->
                        val selected = simSlot == slot
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { simSlot = slot }
                                .padding(vertical = 4.dp)
                                .testTag("sim_radio_${slot.code}")
                        ) {
                            RadioButton(
                                selected = selected,
                                onClick = { simSlot = slot },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = obs.cyanGlow,
                                    unselectedColor = obs.textMuted
                                ),
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = slot.label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (selected) obs.textPrimary else obs.textSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Provider Checkboxes matching New Project mockup
                Text(
                    text = stringResource(R.string.section_provider_selection),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = obs.textPrimary
                )
                Text(
                    text = stringResource(R.string.section_provider_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = obs.textMuted
                )
                Spacer(modifier = Modifier.height(8.dp))

                ProviderCheckboxRow(
                    provider = PaymentProvider.BKASH,
                    label = stringResource(R.string.provider_bkash),
                    checked = enableBkash,
                    onCheckedChange = { enableBkash = it },
                    testTag = "provider_cb_bkash"
                )
                ProviderCheckboxRow(
                    provider = PaymentProvider.NAGAD,
                    label = stringResource(R.string.provider_nagad),
                    checked = enableNagad,
                    onCheckedChange = { enableNagad = it },
                    testTag = "provider_cb_nagad"
                )
                ProviderCheckboxRow(
                    provider = PaymentProvider.ROCKET,
                    label = stringResource(R.string.provider_rocket),
                    checked = enableRocket,
                    onCheckedChange = { enableRocket = it },
                    testTag = "provider_cb_rocket"
                )
                ProviderCheckboxRow(
                    provider = PaymentProvider.OTHER,
                    label = stringResource(R.string.provider_all_sms),
                    checked = enableAllSms,
                    onCheckedChange = { enableAllSms = it },
                    testTag = "provider_cb_all_sms"
                )

                // Live ping result banner
                lastPingResult?.let { result ->
                    Spacer(modifier = Modifier.height(12.dp))
                    PingResultBanner(result = result)
                }

                Spacer(modifier = Modifier.height(18.dp))

                ObsOutlinedGlowButton(
                    text = stringResource(if (isTestingConnection) R.string.action_testing else R.string.action_test_connection),
                    enabled = !isTestingConnection,
                    onClick = {
                        if (!isValidUrl(webhookUrl)) {
                            urlError = errInvalidUrl
                            return@ObsOutlinedGlowButton
                        }
                        onTestConnection(webhookUrl, apiKey, projectName)
                    },
                    leadingIcon = if (isTestingConnection) {
                        {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = obs.cyanGlow,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    } else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("test_connection_button")
                )

                Spacer(modifier = Modifier.height(12.dp))

                ObsGlowButton(
                    text = stringResource(R.string.action_save_and_connect),
                    onClick = {
                        var valid = true
                        if (projectName.trim().isEmpty()) {
                            nameError = errEmptyName
                            valid = false
                        }
                        if (!isValidUrl(webhookUrl)) {
                            urlError = errInvalidUrl
                            valid = false
                        }
                        if (apiKey.trim().isEmpty()) {
                            keyError = errEmptyKey
                            valid = false
                        }
                        if (valid) {
                            onSaveAndConnect(
                                projectName.trim(),
                                webhookUrl.trim(),
                                apiKey.trim(),
                                simSlot,
                                enableBkash,
                                enableNagad,
                                enableRocket,
                                enableAllSms
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("save_and_connect_button")
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun ProviderCheckboxRow(
    provider: PaymentProvider,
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
            .height(44.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 2.dp)
            .testTag(testTag)
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = CheckboxDefaults.colors(
                checkedColor = obs.cyanGlow,
                uncheckedColor = obs.textMuted,
                checkmarkColor = obs.onAccentButton
            )
        )
        Spacer(modifier = Modifier.width(6.dp))
        ProviderLogoBadge(provider = provider, size = 26.dp)
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.5.sp),
            color = if (checked) obs.textPrimary else obs.textSecondary
        )
    }
}

@Composable
fun PingResultBanner(
    result: WebhookResult,
    modifier: Modifier = Modifier
) {
    val obs = LocalObsColors.current
    val accent = if (result.success) obs.success else obs.dangerCoral
    val bg = if (result.success) obs.successBg else obs.dangerBg
    Surface(
        color = bg,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(0.9.dp, accent.copy(alpha = 0.55f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
        ) {
            Icon(
                imageVector = if (result.success) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = result.message,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = accent
            )
        }
    }
}
