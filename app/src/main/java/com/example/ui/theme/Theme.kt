package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.example.data.model.AppIconVariant
import com.example.data.model.AppThemeColor
import com.example.data.model.BackgroundAnimStyle
import com.example.data.model.CustomBgMediaType
import com.example.data.model.GatewayConfig

@Immutable
data class ObsExtendedColors(
    val themeColor: AppThemeColor = AppThemeColor.BLUE,
    val iconColor: AppIconVariant = AppIconVariant.BLUE,
    val useCustomColors: Boolean = false,
    val isLightTheme: Boolean = false,
    val resolvedAnimStyle: BackgroundAnimStyle = BackgroundAnimStyle.NETWORK_MESH,
    val customLogoPath: String = "",
    val customBgPath: String = "",
    val customBgType: CustomBgMediaType = CustomBgMediaType.NONE,
    val customBgDim: Float = 0.56f,
    val customBgVideoSoundEnabled: Boolean = true,
    val customBgVideoVolume: Float = 0.75f,
    val customBgVideoSpeed: Float = 1.0f,
    val customBgVideoPaused: Boolean = false,
    // Multi-color accent gradient stops (1..8 colors)
    val accentStops: List<Color> = listOf(ObsGradientBlue, ObsGradientCyan),
    // Backdrop & animated network
    val bgTop: Color = ObsVoidMidnight,
    val bgMid: Color = ObsDeepNavy,
    val bgLow: Color = ObsSlateNavy,
    val bgBottom: Color = ObsVoidMidnight,
    val auraPrimary: Color = Color(0xFF0E3C5C),
    val auraSecondary: Color = Color(0xFF0B3A4D),
    val networkLine: Color = ObsNetworkLine,
    val networkNode: Color = ObsNetworkNode,
    // Cards & surfaces
    val cardTop: Color = ObsCardTop,
    val cardBottom: Color = ObsCardBottom,
    val cardElevated: Color = ObsCardElevated,
    val inputFill: Color = ObsInputFill,
    val navBarBg: Color = ObsNavBarBg,
    val ringTrack: Color = Color(0xFF1F3854),
    // Borders & accents
    val borderSubtle: Color = ObsBorderSubtle,
    val borderMuted: Color = ObsBorderMuted,
    val cyanGlow: Color = ObsCyanGlow,
    val cyanSoft: Color = ObsCyanSoft,
    val gradientBlue: Color = ObsGradientBlue,
    val gradientCyan: Color = ObsGradientCyan,
    val onAccentButton: Color = Color(0xFF031422),
    // Text
    val textPrimary: Color = ObsTextPrimary,
    val textSecondary: Color = ObsTextSecondary,
    val textMuted: Color = ObsTextMuted,
    // Semantics
    val success: Color = ObsMintSuccess,
    val successBg: Color = ObsMintBg,
    val pending: Color = ObsAmberPending,
    val pendingBg: Color = ObsAmberBg,
    val danger: Color = ObsDangerRed,
    val dangerCoral: Color = ObsDangerCoral,
    val dangerBg: Color = ObsDangerBg,
    val cyanBg: Color = ObsCyanBg
)

val LocalObsColors = staticCompositionLocalOf { ObsExtendedColors() }

fun resolveAnimationFor(
    config: GatewayConfig
): BackgroundAnimStyle {
    if (config.backgroundAnim != BackgroundAnimStyle.AUTO) return config.backgroundAnim
    if (config.useCustomColors) return BackgroundAnimStyle.PRISM_AURORA
    return when (config.themeColor) {
        AppThemeColor.BLUE -> BackgroundAnimStyle.NETWORK_MESH
        AppThemeColor.WHITE -> BackgroundAnimStyle.WAVE_RIBBONS
        AppThemeColor.BLACK -> BackgroundAnimStyle.ORBIT_STARS
        AppThemeColor.RED -> BackgroundAnimStyle.RADAR_PULSE
        AppThemeColor.GREEN -> BackgroundAnimStyle.MATRIX_HEX
    }
}

fun extendedColorsFor(config: GatewayConfig): ObsExtendedColors {
    val anim = resolveAnimationFor(config)
    val icon = config.iconColor

    if (config.useCustomColors) {
        val rawColors = config.customColorsHex
            .ifEmpty { GatewayConfig.DEFAULT_CUSTOM_COLORS }
            .map { Color(it or 0xFF000000L) }
        val primary = rawColors.first()
        val secondary = if (rawColors.size >= 2) rawColors[1] else lerp(primary, Color.White, 0.25f)
        val tertiary = if (rawColors.size >= 3) rawColors.last() else secondary
        val stops = if (rawColors.size == 1) {
            listOf(lerp(primary, Color.Black, 0.14f), primary, lerp(primary, Color.White, 0.18f))
        } else {
            rawColors
        }

        val avgLuminance = stops.map { it.luminance() }.average().toFloat()
        val onButton = if (avgLuminance > 0.44f) Color(0xFF070C14) else Color.White

        return if (config.customIsLight) {
            val readableAccent = if (primary.luminance() > 0.56f) lerp(primary, Color(0xFF0B1320), 0.45f) else primary
            val readableSoft = if (secondary.luminance() > 0.58f) lerp(secondary, Color(0xFF0B1320), 0.38f) else secondary
            ObsExtendedColors(
                themeColor = config.themeColor,
                iconColor = icon,
                useCustomColors = true,
                isLightTheme = true,
                resolvedAnimStyle = anim,
                accentStops = stops,
                bgTop = lerp(Color(0xFFF6F8FC), primary, 0.12f),
                bgMid = lerp(Color(0xFFEEF3FA), secondary, 0.13f),
                bgLow = lerp(Color(0xFFE6EDF7), tertiary, 0.15f),
                bgBottom = lerp(Color(0xFFF4F7FC), primary, 0.11f),
                auraPrimary = primary,
                auraSecondary = secondary,
                networkLine = lerp(Color(0xFF475569), readableAccent, 0.62f),
                networkNode = readableAccent,
                cardTop = lerp(Color(0xFFFFFFFF), primary, 0.06f),
                cardBottom = lerp(Color(0xFFF9FBFE), secondary, 0.09f),
                cardElevated = lerp(Color(0xFFEDF2FA), primary, 0.16f),
                inputFill = lerp(Color(0xFFF1F5FA), secondary, 0.11f),
                navBarBg = lerp(Color(0xFFFFFFFF), primary, 0.06f),
                ringTrack = lerp(Color(0xFFD6E0EE), primary, 0.26f),
                borderSubtle = lerp(Color(0xFFBAC8DC), readableAccent, 0.48f),
                borderMuted = lerp(Color(0xFFD7E0ED), readableSoft, 0.32f),
                cyanGlow = readableAccent,
                cyanSoft = readableSoft,
                gradientBlue = stops.first(),
                gradientCyan = stops.last(),
                onAccentButton = onButton,
                textPrimary = lerp(Color(0xFF0B1524), readableAccent, 0.12f),
                textSecondary = lerp(Color(0xFF3A4C66), readableSoft, 0.18f),
                textMuted = lerp(Color(0xFF60718A), readableAccent, 0.14f),
                success = Color(0xFF059669),
                successBg = Color(0xFFD1FAE5),
                pending = Color(0xFFB45309),
                pendingBg = Color(0xFFFEF3C7),
                danger = Color(0xFFDC2626),
                dangerCoral = Color(0xFFDC2626),
                dangerBg = Color(0xFFFEE2E2),
                cyanBg = lerp(Color.White, primary, 0.22f)
            )
        } else {
            val baseDark = Color(0xFF070A12)
            val brightAccent = if (primary.luminance() < 0.16f) lerp(primary, Color.White, 0.48f) else primary
            val brightSoft = if (secondary.luminance() < 0.16f) lerp(secondary, Color.White, 0.46f) else secondary
            ObsExtendedColors(
                themeColor = config.themeColor,
                iconColor = icon,
                useCustomColors = true,
                isLightTheme = false,
                resolvedAnimStyle = anim,
                accentStops = stops,
                bgTop = lerp(baseDark, primary, 0.23f),
                bgMid = lerp(Color(0xFF0A0E18), secondary, 0.21f),
                bgLow = lerp(Color(0xFF0D1322), tertiary, 0.25f),
                bgBottom = lerp(baseDark, primary, 0.19f),
                auraPrimary = primary,
                auraSecondary = secondary,
                networkLine = lerp(brightAccent, brightSoft, 0.5f),
                networkNode = brightAccent,
                cardTop = lerp(Color(0xFF121826), primary, 0.27f),
                cardBottom = lerp(Color(0xFF0C111C), secondary, 0.23f),
                cardElevated = lerp(Color(0xFF192235), primary, 0.34f),
                inputFill = lerp(Color(0xFF090D16), secondary, 0.19f),
                navBarBg = lerp(Color(0xFF080C15), primary, 0.22f),
                ringTrack = lerp(Color(0xFF1E283B), primary, 0.36f),
                borderSubtle = lerp(Color(0xFF314059), brightAccent, 0.56f),
                borderMuted = lerp(Color(0xFF1E293B), brightSoft, 0.36f),
                cyanGlow = brightAccent,
                cyanSoft = brightSoft,
                gradientBlue = stops.first(),
                gradientCyan = stops.last(),
                onAccentButton = onButton,
                textPrimary = Color(0xFFF8FAFE),
                textSecondary = lerp(Color(0xFFB7C5D8), brightSoft, 0.26f),
                textMuted = lerp(Color(0xFF7B8CA5), brightAccent, 0.22f),
                success = Color(0xFF14D9A0),
                successBg = Color(0xFF0B2E26),
                pending = Color(0xFFF5B742),
                pendingBg = Color(0xFF332914),
                danger = Color(0xFFDC4331),
                dangerCoral = Color(0xFFFF6B57),
                dangerBg = Color(0xFF36191B),
                cyanBg = lerp(Color(0xFF090F1A), primary, 0.40f)
            )
        }
    }

    return when (config.themeColor) {
        AppThemeColor.BLUE -> ObsExtendedColors(
            themeColor = config.themeColor,
            iconColor = icon,
            useCustomColors = false,
            isLightTheme = false,
            resolvedAnimStyle = anim,
            accentStops = listOf(ObsGradientBlue, ObsGradientCyan)
        )

        AppThemeColor.WHITE -> ObsExtendedColors(
            themeColor = config.themeColor,
            iconColor = icon,
            useCustomColors = false,
            isLightTheme = true,
            resolvedAnimStyle = anim,
            accentStops = listOf(Color(0xFF0369A1), Color(0xFF0EA5E9), Color(0xFF38BDF8)),
            bgTop = Color(0xFFF5F8FD),
            bgMid = Color(0xFFEEF3FA),
            bgLow = Color(0xFFE7EFF8),
            bgBottom = Color(0xFFF4F7FC),
            auraPrimary = Color(0xFF93C5FD),
            auraSecondary = Color(0xFFA5F3FC),
            networkLine = Color(0xFF64748B),
            networkNode = Color(0xFF0284C7),
            cardTop = Color(0xFFFFFFFF),
            cardBottom = Color(0xFFF8FAFE),
            cardElevated = Color(0xFFEEF4FB),
            inputFill = Color(0xFFF1F5FA),
            navBarBg = Color(0xFFFFFFFF),
            ringTrack = Color(0xFFDCE6F2),
            borderSubtle = Color(0xFFCBD7E6),
            borderMuted = Color(0xFFDDE5F0),
            cyanGlow = Color(0xFF0284C7),
            cyanSoft = Color(0xFF0EA5E9),
            gradientBlue = Color(0xFF0369A1),
            gradientCyan = Color(0xFF0EA5E9),
            onAccentButton = Color.White,
            textPrimary = Color(0xFF0D1B2A),
            textSecondary = Color(0xFF42566E),
            textMuted = Color(0xFF6B7F96),
            success = Color(0xFF059669),
            successBg = Color(0xFFD1FAE5),
            pending = Color(0xFFB45309),
            pendingBg = Color(0xFFFEF3C7),
            danger = Color(0xFFDC2626),
            dangerCoral = Color(0xFFDC2626),
            dangerBg = Color(0xFFFEE2E2),
            cyanBg = Color(0xFFE0F2FE)
        )

        AppThemeColor.BLACK -> ObsExtendedColors(
            themeColor = config.themeColor,
            iconColor = icon,
            useCustomColors = false,
            isLightTheme = false,
            resolvedAnimStyle = anim,
            accentStops = listOf(Color(0xFFCBD5E1), Color(0xFFF8FAFC), Color(0xFFD6C7A9)),
            bgTop = Color(0xFF020304),
            bgMid = Color(0xFF06070A),
            bgLow = Color(0xFF0B0D12),
            bgBottom = Color(0xFF020304),
            auraPrimary = Color(0xFF2B313C),
            auraSecondary = Color(0xFF2A261E),
            networkLine = Color(0xFF525A68),
            networkNode = Color(0xFFE2E8F0),
            cardTop = Color(0xFF15181F),
            cardBottom = Color(0xFF0E1016),
            cardElevated = Color(0xFF1D212B),
            inputFill = Color(0xFF0A0C10),
            navBarBg = Color(0xFF07080B),
            ringTrack = Color(0xFF262B36),
            borderSubtle = Color(0xFF2E3440),
            borderMuted = Color(0xFF1F232C),
            cyanGlow = Color(0xFFE2E8F0),
            cyanSoft = Color(0xFF94A3B8),
            gradientBlue = Color(0xFFCBD5E1),
            gradientCyan = Color(0xFFF8FAFC),
            onAccentButton = Color(0xFF06070A),
            textPrimary = Color(0xFFF8FAFC),
            textSecondary = Color(0xFFA1AAB8),
            textMuted = Color(0xFF687180),
            success = Color(0xFF22D3A6),
            successBg = Color(0xFF0B2A23),
            pending = Color(0xFFF5B742),
            pendingBg = Color(0xFF2F2510),
            danger = Color(0xFFDC4331),
            dangerCoral = Color(0xFFFF6B57),
            dangerBg = Color(0xFF331518),
            cyanBg = Color(0xFF222731)
        )

        AppThemeColor.RED -> ObsExtendedColors(
            themeColor = config.themeColor,
            iconColor = icon,
            useCustomColors = false,
            isLightTheme = false,
            resolvedAnimStyle = anim,
            accentStops = listOf(Color(0xFFD91E48), Color(0xFFFF3B5C), Color(0xFFFF758F)),
            bgTop = Color(0xFF120407),
            bgMid = Color(0xFF1A070C),
            bgLow = Color(0xFF240B13),
            bgBottom = Color(0xFF100306),
            auraPrimary = Color(0xFF661124),
            auraSecondary = Color(0xFF4F0E1D),
            networkLine = Color(0xFF8C263E),
            networkNode = Color(0xFFFF4D73),
            cardTop = Color(0xFF2C1119),
            cardBottom = Color(0xFF200B12),
            cardElevated = Color(0xFF381620),
            inputFill = Color(0xFF17070C),
            navBarBg = Color(0xFF16060B),
            ringTrack = Color(0xFF471B27),
            borderSubtle = Color(0xFF5A2433),
            borderMuted = Color(0xFF3D1722),
            cyanGlow = Color(0xFFFF476F),
            cyanSoft = Color(0xFFFF7A96),
            gradientBlue = Color(0xFFD91E48),
            gradientCyan = Color(0xFFFF5C7C),
            onAccentButton = Color.White,
            textPrimary = Color(0xFFFFF4F6),
            textSecondary = Color(0xFFD6A8B3),
            textMuted = Color(0xFF9C6D78),
            success = Color(0xFF1EDB9E),
            successBg = Color(0xFF0C2E24),
            pending = Color(0xFFFBBF24),
            pendingBg = Color(0xFF38290E),
            danger = Color(0xFFEF4444),
            dangerCoral = Color(0xFFFF8080),
            dangerBg = Color(0xFF45141A),
            cyanBg = Color(0xFF421220)
        )

        AppThemeColor.GREEN -> ObsExtendedColors(
            themeColor = config.themeColor,
            iconColor = icon,
            useCustomColors = false,
            isLightTheme = false,
            resolvedAnimStyle = anim,
            accentStops = listOf(Color(0xFF059669), Color(0xFF10E89B), Color(0xFF6EE7B7)),
            bgTop = Color(0xFF03110D),
            bgMid = Color(0xFF051A14),
            bgLow = Color(0xFF0A261E),
            bgBottom = Color(0xFF03110D),
            auraPrimary = Color(0xFF0B4F3B),
            auraSecondary = Color(0xFF0A4235),
            networkLine = Color(0xFF1D7A5E),
            networkNode = Color(0xFF10E89B),
            cardTop = Color(0xFF0F3026),
            cardBottom = Color(0xFF0A241C),
            cardElevated = Color(0xFF143D31),
            inputFill = Color(0xFF071B15),
            navBarBg = Color(0xFF061913),
            ringTrack = Color(0xFF194739),
            borderSubtle = Color(0xFF235C4B),
            borderMuted = Color(0xFF163D31),
            cyanGlow = Color(0xFF10E89B),
            cyanSoft = Color(0xFF34D399),
            gradientBlue = Color(0xFF059669),
            gradientCyan = Color(0xFF10F0A0),
            onAccentButton = Color(0xFF021A12),
            textPrimary = Color(0xFFF0FDF8),
            textSecondary = Color(0xFF9ECBB9),
            textMuted = Color(0xFF639481),
            success = Color(0xFF10E89B),
            successBg = Color(0xFF0A3325),
            pending = Color(0xFFF5B742),
            pendingBg = Color(0xFF332914),
            danger = Color(0xFFDC4331),
            dangerCoral = Color(0xFFFF6B57),
            dangerBg = Color(0xFF36191B),
            cyanBg = Color(0xFF0B382A)
        )
    }
}

private val ObsShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ObsTheme(
    config: GatewayConfig = GatewayConfig(),
    content: @Composable () -> Unit
) {
    val obs = extendedColorsFor(config).copy(
        customLogoPath = config.customLogoPath,
        customBgPath = config.customBgPath,
        customBgType = config.customBgType,
        customBgDim = config.customBgDim,
        customBgVideoSoundEnabled = config.customBgVideoSoundEnabled,
        customBgVideoVolume = config.customBgVideoVolume,
        customBgVideoSpeed = config.customBgVideoSpeed,
        customBgVideoPaused = config.customBgVideoPaused
    )
    val colorScheme = if (obs.isLightTheme) {
        lightColorScheme(
            primary = obs.cyanGlow,
            onPrimary = obs.onAccentButton,
            primaryContainer = obs.cyanBg,
            onPrimaryContainer = obs.cyanGlow,
            secondary = obs.success,
            onSecondary = Color.White,
            secondaryContainer = obs.successBg,
            onSecondaryContainer = obs.success,
            tertiary = obs.pending,
            onTertiary = Color.White,
            tertiaryContainer = obs.pendingBg,
            onTertiaryContainer = obs.pending,
            background = obs.bgMid,
            onBackground = obs.textPrimary,
            surface = obs.cardTop,
            onSurface = obs.textPrimary,
            surfaceVariant = obs.cardElevated,
            onSurfaceVariant = obs.textSecondary,
            outline = obs.borderSubtle,
            outlineVariant = obs.borderMuted,
            error = obs.danger,
            onError = Color.White,
            errorContainer = obs.dangerBg,
            onErrorContainer = obs.danger
        )
    } else {
        darkColorScheme(
            primary = obs.cyanGlow,
            onPrimary = obs.onAccentButton,
            primaryContainer = obs.cyanBg,
            onPrimaryContainer = obs.cyanGlow,
            secondary = obs.success,
            onSecondary = obs.bgTop,
            secondaryContainer = obs.successBg,
            onSecondaryContainer = obs.success,
            tertiary = obs.pending,
            onTertiary = obs.bgTop,
            tertiaryContainer = obs.pendingBg,
            onTertiaryContainer = obs.pending,
            background = obs.bgMid,
            onBackground = obs.textPrimary,
            surface = obs.bgLow,
            onSurface = obs.textPrimary,
            surfaceVariant = obs.cardTop,
            onSurfaceVariant = obs.textSecondary,
            surfaceContainerLowest = obs.bgTop,
            surfaceContainerLow = obs.bgMid,
            surfaceContainer = obs.cardBottom,
            surfaceContainerHigh = obs.cardTop,
            surfaceContainerHighest = obs.cardElevated,
            outline = obs.borderSubtle,
            outlineVariant = obs.borderMuted,
            error = obs.dangerCoral,
            onError = obs.bgTop,
            errorContainer = obs.dangerBg,
            onErrorContainer = obs.dangerCoral
        )
    }

    CompositionLocalProvider(LocalObsColors provides obs) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ObsTypography,
            shapes = ObsShapes,
            content = content
        )
    }
}
