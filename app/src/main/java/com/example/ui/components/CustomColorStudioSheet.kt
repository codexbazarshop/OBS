package com.example.ui.components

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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AppIconVariant
import com.example.data.model.GatewayConfig
import com.example.ui.theme.LocalObsColors
import com.example.ui.theme.MonoCodeStyle
import java.util.Locale

private const val MAX_CUSTOM_COLORS = 8

private data class MultiColorPreset(
    val id: String,
    val name: String,
    val colors: List<Long>,
    val isLight: Boolean = false
)

private val MULTI_COLOR_PRESETS = listOf(
    MultiColorPreset("cyber_neon", "Cyber Neon", listOf(0xFF00D2FF, 0xFF7C3AED)),
    MultiColorPreset("aurora_sunset", "Aurora", listOf(0xFF00D2FF, 0xFF7C3AED, 0xFFFF3D7F)),
    MultiColorPreset("mfs_trio", "MFS Trio", listOf(0xFFE2136E, 0xFFF26522, 0xFF8C3494)),
    MultiColorPreset("royal_gold", "Royal Gold", listOf(0xFFF59E0B, 0xFFFFE082, 0xFFEA580C)),
    MultiColorPreset("ocean_mint", "Ocean Mint", listOf(0xFF06B6D4, 0xFF10E89B)),
    MultiColorPreset("prism_5", "Prism 5", listOf(0xFFFF3D7F, 0xFFF59E0B, 0xFF10E89B, 0xFF00D2FF, 0xFF8B5CF6)),
    MultiColorPreset("cotton_light", "Daylight", listOf(0xFF0284C7, 0xFF7C3AED, 0xFFEC4899), isLight = true)
)

private val CURATED_SWATCHES = listOf(
    0xFF00D2FF, 0xFF2563EB, 0xFF6366F1, 0xFF7C3AED,
    0xFFA855F7, 0xFFEC4899, 0xFFE2136E, 0xFFFF3B5C,
    0xFFEF4444, 0xFFF26522, 0xFFF59E0B, 0xFFEAB308,
    0xFF84CC16, 0xFF10E89B, 0xFF14B8A6, 0xFFE2E8F0
)

private val HUE_RAINBOW = listOf(
    Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomColorStudioSheet(
    initialColorsHex: List<Long>,
    initialIsLight: Boolean,
    iconColor: AppIconVariant,
    onDismiss: () -> Unit,
    onApply: (isLight: Boolean, colorsHex: List<Long>) -> Unit
) {
    val obs = LocalObsColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val selectedColors = remember {
        mutableStateListOf<Long>().apply {
            val seed = initialColorsHex
                .ifEmpty { GatewayConfig.DEFAULT_CUSTOM_COLORS }
                .take(MAX_CUSTOM_COLORS)
                .map { it or 0xFF000000L }
            addAll(seed)
        }
    }
    var isLightBase by remember { mutableStateOf(initialIsLight) }

    // Interactive HSV custom color builder state
    var hue by remember { mutableFloatStateOf(195f) }
    var sat by remember { mutableFloatStateOf(0.88f) }
    var brightness by remember { mutableFloatStateOf(0.96f) }
    var hexInput by remember { mutableStateOf("#1FCFF5") }
    var hexError by remember { mutableStateOf(false) }

    val builderColor = remember(hue, sat, brightness) {
        Color.hsv(hue.coerceIn(0f, 360f), sat.coerceIn(0f, 1f), brightness.coerceIn(0f, 1f))
    }
    val builderHexLong = remember(builderColor) {
        (builderColor.toArgb().toLong() and 0xFFFFFFFFL) or 0xFF000000L
    }

    fun syncHexFromHsv(h: Float, s: Float, v: Float) {
        val c = Color.hsv(h.coerceIn(0f, 360f), s.coerceIn(0f, 1f), v.coerceIn(0f, 1f))
        hexInput = formatRgbHex(c.toArgb().toLong() and 0xFFFFFFFFL)
        hexError = false
    }

    fun addOrReplaceColor(argb: Long) {
        val normalized = argb or 0xFF000000L
        if (selectedColors.size < MAX_CUSTOM_COLORS) {
            selectedColors.add(normalized)
        } else {
            selectedColors[selectedColors.lastIndex] = normalized
        }
    }

    val previewStops = remember(selectedColors.toList()) {
        val list = selectedColors.map { Color(it) }
        when {
            list.isEmpty() -> listOf(obs.gradientBlue, obs.gradientCyan)
            list.size == 1 -> listOf(list[0], list[0])
            else -> list
        }
    }
    val previewAvgLum = remember(previewStops) {
        previewStops.map { it.luminance() }.average().toFloat()
    }
    val previewOnButton = if (previewAvgLum > 0.44f) Color(0xFF070C14) else Color.White

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = obs.cardBottom,
        contentColor = obs.textPrimary,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(previewStops))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = previewOnButton,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(11.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.studio_title),
                        style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp),
                        color = obs.textPrimary
                    )
                    Text(
                        text = stringResource(R.string.studio_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = obs.textMuted
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("studio_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_cancel),
                        tint = obs.textSecondary
                    )
                }
            }

            // Live Preview Card
            val previewSurface = if (isLightBase) Color(0xFFF6F9FD) else Color(0xFF0C121E)
            val previewText = if (isLightBase) Color(0xFF0D1726) else Color(0xFFF5F8FC)
            val previewMuted = if (isLightBase) Color(0xFF52637A) else Color(0xFF94A3B8)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(previewSurface)
                    .border(
                        width = 1.6.dp,
                        brush = Brush.linearGradient(previewStops),
                        shape = RoundedCornerShape(18.dp)
                    )
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .border(2.dp, Brush.sweepGradient(previewStops + previewStops.first()), CircleShape)
                            .padding(3.dp)
                    ) {
                        ObsBrandEmblem(
                            size = 38.dp,
                            showOuterGlow = false,
                            iconColorOverride = iconColor
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "OBS Live Preview",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = previewText
                        )
                        Text(
                            text = "${selectedColors.size} ${if (selectedColors.size == 1) "color" else "colors"} • ${if (isLightBase) "Light" else "Dark"} mode",
                            style = MaterialTheme.typography.bodySmall,
                            color = previewMuted
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .background(Brush.horizontalGradient(previewStops))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "৳ 2,500",
                            style = MonoCodeStyle.copy(fontSize = 11.5.sp, fontWeight = FontWeight.Bold),
                            color = previewOnButton
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape)
                        .background(Brush.horizontalGradient(previewStops))
                )
            }

            // Base Surface Mode (Dark / Light)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                BaseModeChip(
                    label = stringResource(R.string.studio_dark_base),
                    icon = Icons.Rounded.DarkMode,
                    selected = !isLightBase,
                    onClick = { isLightBase = false },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("studio_mode_dark")
                )
                BaseModeChip(
                    label = stringResource(R.string.studio_light_base),
                    icon = Icons.Rounded.LightMode,
                    selected = isLightBase,
                    onClick = { isLightBase = true },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("studio_mode_light")
                )
            }

            // Active Selected Colors Stack (1..8)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.studio_selected_colors, selectedColors.size, MAX_CUSTOM_COLORS),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = obs.textPrimary
                    )
                    if (selectedColors.size > 1) {
                        Text(
                            text = stringResource(R.string.studio_clear_extra),
                            style = MaterialTheme.typography.labelMedium,
                            color = obs.cyanGlow,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    val first = selectedColors.first()
                                    selectedColors.clear()
                                    selectedColors.add(first)
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .testTag("studio_keep_one_button")
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    selectedColors.forEachIndexed { index, hex ->
                        val chipColor = Color(hex)
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = obs.inputFill,
                            border = BorderStroke(1.2.dp, chipColor.copy(alpha = 0.85f)),
                            modifier = Modifier.testTag("studio_active_color_$index")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(start = 7.dp, end = if (selectedColors.size > 1) 4.dp else 10.dp, top = 6.dp, bottom = 6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(chipColor)
                                        .border(1.dp, Color.White.copy(alpha = 0.45f), CircleShape)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = formatRgbHex(hex),
                                    style = MonoCodeStyle.copy(fontSize = 11.sp),
                                    color = obs.textPrimary
                                )
                                if (selectedColors.size > 1) {
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .clickable { selectedColors.removeAt(index) }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Remove color",
                                            tint = obs.textMuted,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 1-Tap Multi-Color Presets
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.studio_presets_label),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = obs.textPrimary
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    MULTI_COLOR_PRESETS.forEach { preset ->
                        val stops = preset.colors.map { Color(it) }
                        Surface(
                            onClick = {
                                selectedColors.clear()
                                selectedColors.addAll(preset.colors)
                                isLightBase = preset.isLight
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = obs.inputFill,
                            border = BorderStroke(1.dp, obs.borderSubtle),
                            modifier = Modifier.testTag("studio_preset_${preset.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(74.dp)
                                        .height(14.dp)
                                        .clip(CircleShape)
                                        .background(Brush.horizontalGradient(stops))
                                )
                                Text(
                                    text = "${preset.name} (${preset.colors.size})",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                    color = obs.textSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // 16 Curated Swatch Grid (2 rows of 8)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.studio_swatches_label),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = obs.textPrimary
                )
                CURATED_SWATCHES.chunked(8).forEach { rowColors ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        rowColors.forEach { hex ->
                            val swatch = Color(hex)
                            val isSelected = selectedColors.contains(hex)
                            val checkTint = if (swatch.luminance() > 0.52f) Color(0xFF0A0F18) else Color.White
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(swatch)
                                    .border(
                                        width = if (isSelected) 2.2.dp else 0.8.dp,
                                        color = if (isSelected) Color.White else Color.White.copy(alpha = 0.25f),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable {
                                        if (isSelected && selectedColors.size > 1) {
                                            selectedColors.remove(hex)
                                        } else if (!isSelected) {
                                            addOrReplaceColor(hex)
                                        }
                                        val hsv = FloatArray(3)
                                        android.graphics.Color.colorToHSV(swatch.toArgb(), hsv)
                                        hue = hsv[0]
                                        sat = hsv[1]
                                        brightness = hsv[2]
                                        hexInput = formatRgbHex(hex)
                                        hexError = false
                                    }
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = formatRgbHex(hex),
                                        tint = checkTint,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Custom HSV Color Mixer + Hex Input
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(obs.inputFill.copy(alpha = 0.85f))
                    .border(0.9.dp, obs.borderSubtle, RoundedCornerShape(16.dp))
                    .padding(13.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.studio_custom_mixer),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = obs.textPrimary
                    )
                    Text(
                        text = formatRgbHex(builderHexLong),
                        style = MonoCodeStyle.copy(fontSize = 11.5.sp, fontWeight = FontWeight.Bold),
                        color = obs.textSecondary
                    )
                }

                // Rainbow Hue Slider
                Text(
                    text = "Hue (${hue.toInt()}°)",
                    style = MaterialTheme.typography.labelSmall,
                    color = obs.textMuted
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .clip(CircleShape)
                            .background(Brush.horizontalGradient(HUE_RAINBOW))
                    )
                    Slider(
                        value = hue,
                        onValueChange = {
                            hue = it
                            syncHexFromHsv(hue, sat, brightness)
                        },
                        valueRange = 0f..360f,
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = Color.Transparent,
                            inactiveTrackColor = Color.Transparent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                    )
                }

                // Saturation Slider
                Text(
                    text = "Saturation (${(sat * 100).toInt()}%)",
                    style = MaterialTheme.typography.labelSmall,
                    color = obs.textMuted
                )
                Slider(
                    value = sat,
                    onValueChange = {
                        sat = it
                        syncHexFromHsv(hue, sat, brightness)
                    },
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = builderColor,
                        activeTrackColor = builderColor,
                        inactiveTrackColor = obs.borderSubtle
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(30.dp)
                )

                // Brightness Slider
                Text(
                    text = "Brightness (${(brightness * 100).toInt()}%)",
                    style = MaterialTheme.typography.labelSmall,
                    color = obs.textMuted
                )
                Slider(
                    value = brightness,
                    onValueChange = {
                        brightness = it
                        syncHexFromHsv(hue, sat, brightness)
                    },
                    valueRange = 0.12f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = builderColor,
                        activeTrackColor = builderColor,
                        inactiveTrackColor = obs.borderSubtle
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(30.dp)
                )

                // Hex input + Add Color button
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(builderColor)
                            .border(1.2.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                    )
                    OutlinedTextField(
                        value = hexInput,
                        onValueChange = { raw ->
                            val cleaned = raw.uppercase(Locale.US).filter { it == '#' || it in '0'..'9' || it in 'A'..'F' }.take(7)
                            hexInput = cleaned
                            val parsed = parseHexColor(cleaned)
                            if (parsed != null) {
                                hexError = false
                                val hsv = FloatArray(3)
                                android.graphics.Color.colorToHSV(parsed.toInt(), hsv)
                                hue = hsv[0]
                                sat = hsv[1]
                                brightness = hsv[2]
                            } else {
                                hexError = cleaned.length >= 6
                            }
                        },
                        singleLine = true,
                        isError = hexError,
                        placeholder = {
                            Text("#FF3D7F", style = MonoCodeStyle.copy(fontSize = 13.sp), color = obs.textMuted)
                        },
                        textStyle = MonoCodeStyle.copy(color = obs.textPrimary, fontSize = 13.sp),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = obs.cardBottom,
                            unfocusedContainerColor = obs.cardBottom,
                            focusedBorderColor = builderColor,
                            unfocusedBorderColor = obs.borderSubtle,
                            errorBorderColor = obs.dangerCoral
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("studio_hex_input")
                    )
                    val addTextColor = if (builderColor.luminance() > 0.46f) Color(0xFF070C14) else Color.White
                    Surface(
                        onClick = {
                            val toAdd = parseHexColor(hexInput) ?: builderHexLong
                            addOrReplaceColor(toAdd)
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = builderColor,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("studio_add_color_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = addTextColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = if (selectedColors.size < MAX_CUSTOM_COLORS) "Add" else "Swap",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = addTextColor
                            )
                        }
                    }
                }
            }

            // Apply primary CTA showing the exact live gradient
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(Brush.horizontalGradient(previewStops))
                    .clickable {
                        onApply(isLightBase, selectedColors.toList())
                    }
                    .padding(horizontal = 20.dp, vertical = 14.dp)
                    .testTag("studio_apply_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = previewOnButton,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.studio_apply_cta),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        ),
                        color = previewOnButton,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun BaseModeChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val obs = LocalObsColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) obs.cyanBg else obs.inputFill,
        border = BorderStroke(if (selected) 1.4.dp else 0.9.dp, if (selected) obs.cyanGlow else obs.borderSubtle),
        modifier = modifier.height(44.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) obs.cyanGlow else obs.textMuted,
                modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) obs.cyanGlow else obs.textSecondary,
                maxLines = 1
            )
        }
    }
}

private fun formatRgbHex(argb: Long): String {
    val rgb = (argb and 0xFFFFFFL).toInt()
    return String.format(Locale.US, "#%06X", rgb)
}

private fun parseHexColor(raw: String): Long? {
    val cleaned = raw.trim().removePrefix("#")
    if (cleaned.length != 6) return null
    val rgb = cleaned.toLongOrNull(16) ?: return null
    return 0xFF000000L or rgb
}
