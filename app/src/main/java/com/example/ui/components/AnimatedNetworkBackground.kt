package com.example.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import com.example.data.model.AppThemeColor
import com.example.data.model.BackgroundAnimStyle
import com.example.data.model.CustomBgMediaType
import com.example.ui.theme.LocalObsColors
import com.example.ui.theme.ObsExtendedColors
import com.example.util.CustomMediaManager
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin

private val MATRIX_GLYPHS = charArrayOf(
    '0', '1', '0', '1', '1', '0', '0', '1', '0', '1',
    '2', '3', '4', '5', '6', '7', '8', '9',
    'A', 'B', 'C', 'D', 'E', 'F', 'X', 'Z',
    '0', '1', '1', '0', '$', '৳', '#', '>', '%', '+',
    'ア', 'イ', 'ウ', 'エ', 'オ', 'カ', 'キ', 'ク', 'ケ', 'コ',
    'サ', 'シ', 'ス', 'セ', 'ソ', 'タ', 'チ', 'ツ', 'テ', 'ト',
    '0', '1', '0', '1', 'ナ', 'ニ', 'ヌ', 'ネ', 'ノ', 'ハ'
)

private data class NetworkNode(
    val baseX: Float,
    val baseY: Float,
    val ampX: Float,
    val ampY: Float,
    val phaseX: Float,
    val phaseY: Float,
    val radiusDp: Float,
    val glowAlpha: Float
)

/**
 * Low-CPU animated background engine providing a distinct signature motion for each color theme:
 * - Blue   -> NETWORK_MESH  (geometric constellation lines & glowing drifting nodes)
 * - White  -> WAVE_RIBBONS  (silky layered sine-wave ribbons & floating glass bokeh)
 * - Black  -> ORBIT_STARS   (luxury rotating orbital rings & twinkling platinum starfield)
 * - Red    -> RADAR_PULSE   (angled ruby tech grid, expanding radar pulses & rising embers)
 * - Green  -> MATRIX_HEX    (emerald circuit diamond lattice & vertical glowing data pulses)
 * - Custom -> PRISM_AURORA  (multi-color drifting aurora orbs blending ALL selected custom colors)
 */
@Composable
fun AnimatedNetworkBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val obs = LocalObsColors.current
    val nodes = remember {
        listOf(
            NetworkNode(0.08f, 0.08f, 0.025f, 0.018f, 0.0f, 1.1f, 2.2f, 0.45f),
            NetworkNode(0.28f, 0.05f, 0.020f, 0.022f, 1.4f, 0.4f, 1.8f, 0.30f),
            NetworkNode(0.56f, 0.10f, 0.030f, 0.016f, 2.3f, 2.1f, 2.4f, 0.40f),
            NetworkNode(0.88f, 0.07f, 0.022f, 0.024f, 3.8f, 0.7f, 2.6f, 0.50f),
            NetworkNode(0.94f, 0.24f, 0.018f, 0.026f, 0.9f, 3.2f, 2.0f, 0.35f),
            NetworkNode(0.76f, 0.28f, 0.024f, 0.020f, 4.1f, 1.8f, 1.7f, 0.28f),
            NetworkNode(0.14f, 0.27f, 0.026f, 0.022f, 2.7f, 4.2f, 2.1f, 0.36f),
            NetworkNode(0.42f, 0.34f, 0.022f, 0.018f, 5.1f, 2.6f, 1.6f, 0.22f),
            NetworkNode(0.05f, 0.48f, 0.020f, 0.028f, 1.8f, 5.0f, 2.4f, 0.42f),
            NetworkNode(0.90f, 0.47f, 0.025f, 0.024f, 3.3f, 1.3f, 2.5f, 0.48f),
            NetworkNode(0.25f, 0.58f, 0.022f, 0.020f, 4.7f, 3.8f, 1.7f, 0.26f),
            NetworkNode(0.68f, 0.62f, 0.028f, 0.019f, 0.5f, 2.9f, 2.0f, 0.32f),
            NetworkNode(0.09f, 0.74f, 0.024f, 0.026f, 2.1f, 0.9f, 2.6f, 0.46f),
            NetworkNode(0.48f, 0.79f, 0.026f, 0.018f, 3.6f, 4.4f, 1.8f, 0.28f),
            NetworkNode(0.89f, 0.76f, 0.020f, 0.025f, 5.5f, 1.7f, 2.3f, 0.40f),
            NetworkNode(0.22f, 0.93f, 0.024f, 0.016f, 1.2f, 3.5f, 2.1f, 0.36f),
            NetworkNode(0.75f, 0.92f, 0.022f, 0.020f, 4.4f, 5.2f, 2.2f, 0.38f)
        )
    }

    val transition = rememberInfiniteTransition(label = "obs_theme_bg")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 20_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bg_phase"
    )
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bg_linear"
    )
    val pulse by transition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6_000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bg_pulse"
    )

    val matrixCycle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 28_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bg_matrix"
    )
    val matrixTrailPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.MONOSPACE
            textAlign = Paint.Align.CENTER
        }
    }
    val matrixHeadPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
    }

    val context = LocalContext.current
    val hasCustomBg = remember(obs.customBgType, obs.customBgPath) {
        obs.customBgType != CustomBgMediaType.NONE &&
            CustomMediaManager.isMediaSourceAvailable(context, obs.customBgPath)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(obs.bgTop, obs.bgMid, obs.bgLow, obs.bgBottom)
                )
            )
    ) {
        if (hasCustomBg) {
            CustomMediaBackgroundLayer(
                path = obs.customBgPath,
                type = obs.customBgType,
                dimAlpha = obs.customBgDim,
                obs = obs,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (size.width <= 0f || size.height <= 0f) return@Canvas
                when (obs.resolvedAnimStyle) {
                    BackgroundAnimStyle.AUTO,
                    BackgroundAnimStyle.NETWORK_MESH -> drawNetworkMesh(obs, nodes, phase, pulse)
                    BackgroundAnimStyle.WAVE_RIBBONS -> drawSilkWaveRibbons(obs, phase, pulse)
                    BackgroundAnimStyle.ORBIT_STARS -> drawOrbitStars(obs, nodes, phase, pulse)
                    BackgroundAnimStyle.RADAR_PULSE -> drawRadarPulseGrid(obs, progress, phase)
                    BackgroundAnimStyle.MATRIX_HEX -> drawMatrixRain(
                        obs = obs,
                        cycle = matrixCycle,
                        trailPaint = matrixTrailPaint,
                        headPaint = matrixHeadPaint
                    )
                    BackgroundAnimStyle.PRISM_AURORA -> drawPrismAurora(obs, nodes, phase, pulse)
                }
            }
        }

        content()
    }
}

/** 1. Blue Signature — Geometric Constellation Network Lines & Glowing Nodes */
private fun DrawScope.drawNetworkMesh(
    obs: ObsExtendedColors,
    nodes: List<NetworkNode>,
    phase: Float,
    pulse: Float
) {
    val w = size.width
    val h = size.height
    val auraAlpha = if (obs.isLightTheme) 0.22f else 0.32f
    val linePeakAlpha = if (obs.isLightTheme) 0.14f else 0.20f

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(obs.auraPrimary.copy(alpha = auraAlpha), Color.Transparent),
            center = Offset(w * 0.5f, h * 0.16f),
            radius = maxOf(w, h) * 0.55f
        ),
        radius = maxOf(w, h) * 0.55f,
        center = Offset(w * 0.5f, h * 0.16f)
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(obs.auraSecondary.copy(alpha = auraAlpha * 0.7f), Color.Transparent),
            center = Offset(w * 0.88f, h * 0.84f),
            radius = maxOf(w, h) * 0.42f
        ),
        radius = maxOf(w, h) * 0.42f,
        center = Offset(w * 0.88f, h * 0.84f)
    )

    val positions = Array(nodes.size) { i ->
        val n = nodes[i]
        Offset(
            (n.baseX + sin(phase + n.phaseX) * n.ampX) * w,
            (n.baseY + cos(phase + n.phaseY) * n.ampY) * h
        )
    }

    val maxDist = minOf(w, h) * 0.42f
    val strokePx = 0.85f * density
    for (i in positions.indices) {
        val p1 = positions[i]
        for (j in (i + 1) until positions.size) {
            val p2 = positions[j]
            val dist = hypot(p2.x - p1.x, p2.y - p1.y)
            if (dist < maxDist) {
                val edgeAlpha = ((1f - dist / maxDist) * linePeakAlpha).coerceIn(0f, linePeakAlpha)
                drawLine(obs.networkLine.copy(alpha = edgeAlpha), p1, p2, strokePx)
            }
        }
    }

    for (i in nodes.indices) {
        val n = nodes[i]
        val pos = positions[i]
        val r = n.radiusDp * density
        val mod = if (i % 2 == 0) pulse else (1.9f - pulse)
        val a = (n.glowAlpha * mod * (if (obs.isLightTheme) 0.55f else 1f)).coerceIn(0.10f, 0.58f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(obs.networkNode.copy(alpha = a * 0.48f), Color.Transparent),
                center = pos,
                radius = r * 4.4f
            ),
            radius = r * 4.4f,
            center = pos
        )
        drawCircle(obs.networkNode.copy(alpha = a), r, pos)
    }
}

/** 2. White Signature — Layered Silky Sine-Wave Ribbons & Floating Glass Bokeh */
private fun DrawScope.drawSilkWaveRibbons(
    obs: ObsExtendedColors,
    phase: Float,
    pulse: Float
) {
    val w = size.width
    val h = size.height
    val stops = obs.accentStops
    val c1 = stops.first()
    val c2 = stops.last()
    val ribbonAlpha = if (obs.isLightTheme) 0.14f else 0.18f

    // Soft corner daylight blooms
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(c1.copy(alpha = if (obs.isLightTheme) 0.16f else 0.24f), Color.Transparent),
            center = Offset(w * (0.18f + sin(phase) * 0.06f), h * 0.14f),
            radius = maxOf(w, h) * 0.48f
        ),
        radius = maxOf(w, h) * 0.48f,
        center = Offset(w * (0.18f + sin(phase) * 0.06f), h * 0.14f)
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(c2.copy(alpha = if (obs.isLightTheme) 0.15f else 0.22f), Color.Transparent),
            center = Offset(w * (0.84f + cos(phase) * 0.05f), h * 0.80f),
            radius = maxOf(w, h) * 0.44f
        ),
        radius = maxOf(w, h) * 0.44f,
        center = Offset(w * (0.84f + cos(phase) * 0.05f), h * 0.80f)
    )

    // 4 flowing sine wave silk ribbons
    val waveHeights = floatArrayOf(0.24f, 0.46f, 0.68f, 0.85f)
    val steps = 28
    for (band in waveHeights.indices) {
        val baseY = h * waveHeights[band]
        val amp = (20f + band * 7f) * density
        val freq = 1.6f + band * 0.35f
        val speed = if (band % 2 == 0) phase else -phase * 1.15f
        val path = Path()
        for (s in 0..steps) {
            val frac = s.toFloat() / steps
            val x = frac * w
            val y = baseY + sin(frac * (2f * PI.toFloat()) * freq + speed + band * 1.3f) * amp
            if (s == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        val color = stops[band % stops.size]
        drawPath(
            path = path,
            color = color.copy(alpha = ribbonAlpha + (band % 2) * 0.05f),
            style = Stroke(width = (1.6f + band * 0.4f) * density, cap = StrokeCap.Round)
        )
        // Soft filled mist below upper ribbons
        val fillPath = Path().apply {
            addPath(path)
            lineTo(w, baseY + amp * 2.2f)
            lineTo(0f, baseY + amp * 2.2f)
            close()
        }
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(color.copy(alpha = ribbonAlpha * 0.45f), Color.Transparent),
                startY = baseY - amp,
                endY = baseY + amp * 2.2f
            )
        )
    }

    // Floating translucent glass bokeh bubbles
    for (i in 0 until 8) {
        val bx = w * (0.10f + ((i * 0.13f + sin(phase * 0.5f + i) * 0.04f) % 0.86f))
        val by = h * (0.12f + ((i * 0.11f + cos(phase * 0.6f + i * 1.7f) * 0.03f) % 0.78f))
        val br = (14f + (i % 3) * 10f) * density * (if (i % 2 == 0) pulse * 0.9f else 1f)
        val col = stops[i % stops.size]
        drawCircle(
            color = col.copy(alpha = if (obs.isLightTheme) 0.07f else 0.09f),
            radius = br,
            center = Offset(bx, by)
        )
        drawCircle(
            color = col.copy(alpha = if (obs.isLightTheme) 0.18f else 0.22f),
            radius = br,
            center = Offset(bx, by),
            style = Stroke(width = 0.8f.dpPx(density))
        )
    }
}

/** 3. Black Signature — Luxury Rotating Orbital Rings & Twinkling Platinum Starfield */
private fun DrawScope.drawOrbitStars(
    obs: ObsExtendedColors,
    nodes: List<NetworkNode>,
    phase: Float,
    pulse: Float
) {
    val w = size.width
    val h = size.height
    val center = Offset(w * 0.5f, h * 0.28f)
    val baseRadius = minOf(w, h) * 0.24f
    val ringColor = obs.networkNode
    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f * density, 14f * density), phase * 42f)

    // Subtle soft metallic zenith halo
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(obs.auraPrimary.copy(alpha = 0.28f), Color.Transparent),
            center = center,
            radius = maxOf(w, h) * 0.52f
        ),
        radius = maxOf(w, h) * 0.52f,
        center = center
    )

    // 4 concentric orbital rings with orbiting platinum satellites
    for (ring in 1..4) {
        val r = baseRadius * ring * 0.68f
        drawCircle(
            color = ringColor.copy(alpha = (0.14f - ring * 0.022f).coerceAtLeast(0.04f)),
            radius = r,
            center = center,
            style = Stroke(
                width = (if (ring == 2) 1.1f else 0.75f) * density,
                pathEffect = if (ring % 2 == 0) dashEffect else null
            )
        )
        val angle = (if (ring % 2 == 0) phase else -phase) * (0.7f + ring * 0.15f) + ring * 1.4f
        val sat = Offset(center.x + cos(angle) * r, center.y + sin(angle) * r)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(obs.accentStops[ring % obs.accentStops.size].copy(alpha = 0.55f), Color.Transparent),
                center = sat,
                radius = 11f * density
            ),
            radius = 11f * density,
            center = sat
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.78f),
            radius = 2.2f * density,
            center = sat
        )
    }

    // Quiet twinkling star-dust specks
    for (i in nodes.indices) {
        val n = nodes[i]
        val pos = Offset(n.baseX * w, n.baseY * h)
        val twinkle = ((sin(phase * 2.2f + i * 1.9f) + 1f) * 0.5f) * pulse
        val a = (0.12f + twinkle * 0.42f).coerceIn(0.08f, 0.65f)
        val r = (1.1f + (i % 3) * 0.55f) * density
        drawCircle(ringColor.copy(alpha = a), r, pos)
    }
}

/** 4. Red Signature — Angled Crimson Tech Grid, Expanding Radar Pulses & Rising Embers */
private fun DrawScope.drawRadarPulseGrid(
    obs: ObsExtendedColors,
    progress: Float,
    phase: Float
) {
    val w = size.width
    val h = size.height
    val accent = obs.networkNode

    // Faint diagonal tech lattice
    val spacing = 54f * density
    val gridColor = obs.networkLine.copy(alpha = if (obs.isLightTheme) 0.10f else 0.11f)
    var x = -h
    while (x < w + h) {
        drawLine(gridColor, Offset(x, 0f), Offset(x + h * 0.55f, h), 0.7f * density)
        drawLine(gridColor, Offset(x + h * 0.55f, 0f), Offset(x, h), 0.7f * density)
        x += spacing
    }

    // Expanding concentric radar shockwaves from upper center
    val origin = Offset(w * 0.5f, h * 0.22f)
    val maxR = maxOf(w, h) * 0.72f
    for (wave in 0..2) {
        val t = (progress + wave / 3f) % 1f
        val r = maxR * t
        val alpha = ((1f - t) * (1f - t) * 0.30f).coerceIn(0f, 0.30f)
        drawCircle(
            color = accent.copy(alpha = alpha),
            radius = r,
            center = origin,
            style = Stroke(width = (1.6f * (1f - t) + 0.6f) * density)
        )
    }

    // Warm lower crimson glow
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(obs.auraPrimary.copy(alpha = 0.38f), Color.Transparent),
            center = Offset(w * 0.5f, h * 0.96f),
            radius = maxOf(w, h) * 0.55f
        ),
        radius = maxOf(w, h) * 0.55f,
        center = Offset(w * 0.5f, h * 0.96f)
    )

    // Gently rising ruby ember sparks
    for (i in 0 until 14) {
        val seed = (i * 0.37f) % 1f
        val yFrac = 1f - ((progress * (0.7f + (i % 3) * 0.25f) + seed) % 1f)
        val xFrac = ((i * 0.19f + 0.08f) % 0.90f) + sin(phase + i * 2.1f) * 0.025f
        val pos = Offset(xFrac * w, yFrac * h)
        val fade = sin(yFrac * PI.toFloat()).coerceIn(0f, 1f)
        val r = (1.5f + (i % 3) * 0.7f) * density
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accent.copy(alpha = fade * 0.48f), Color.Transparent),
                center = pos,
                radius = r * 4f
            ),
            radius = r * 4f,
            center = pos
        )
        drawCircle(accent.copy(alpha = fade * 0.75f), r, pos)
    }
}

/**
 * 5. Green Signature — Authentic Matrix Cyber-Hacking Digital Rain
 * Two parallax depth layers of falling binary/hex/katakana code columns with
 * glowing white-hot lead characters, rapidly mutating trails, seamless integer-cycle
 * wrapping (zero teleport jumps), and subtle CRT scanlines.
 */
private fun DrawScope.drawMatrixRain(
    obs: ObsExtendedColors,
    cycle: Float,
    trailPaint: Paint,
    headPaint: Paint
) {
    val w = size.width
    val h = size.height
    val isPureGreen = !obs.useCustomColors && obs.themeColor == AppThemeColor.GREEN
    val primaryRain = if (isPureGreen) Color(0xFF00FF6A) else obs.networkNode
    val deepRain = if (isPureGreen) Color(0xFF009E46) else obs.networkLine
    val headCore = if (obs.isLightTheme) primaryRain else Color(0xFFE8FFF2)
    val stops = if (obs.useCustomColors && obs.accentStops.size >= 2) obs.accentStops else listOf(primaryRain)
    val glyphLen = MATRIX_GLYPHS.size

    // Soft terminal zenith & bottom phosphor glow
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                primaryRain.copy(alpha = if (obs.isLightTheme) 0.12f else 0.18f),
                Color.Transparent
            ),
            center = Offset(w * 0.5f, h * 0.14f),
            radius = maxOf(w, h) * 0.52f
        ),
        radius = maxOf(w, h) * 0.52f,
        center = Offset(w * 0.5f, h * 0.14f)
    )

    val native = drawContext.canvas.nativeCanvas
    val charTick = (cycle * 210f).toInt()

    // Layer A: Far background parallax code streams (smaller, dimmer, slower)
    val farCell = (13.5f * density).coerceAtLeast(14f)
    val farCols = (w / (farCell * 1.45f)).toInt().coerceIn(10, 34)
    val farColStep = w / farCols
    val farTotalRows = (h / farCell).toInt() + 14
    trailPaint.textSize = farCell * 0.80f

    for (c in 0 until farCols) {
        val hash = ((c * 2654435761L) and 0x7FFFFFFFL).toInt()
        val speedCycles = 2 + (hash % 2) // integer cycles -> seamless loop
        val startOffset = ((hash shr 4) % 1000) / 1000f
        val streamProgress = (cycle * speedCycles + startOffset) % 1f
        val headRowFloat = streamProgress * (farTotalRows + 12) - 4f
        val headRow = floor(headRowFloat).toInt()
        val trailLen = 8 + ((hash shr 8) % 7)
        val cx = (c + 0.5f) * farColStep
        val colColor = if (stops.size > 1) stops[c % stops.size] else deepRain
        val baseRgb = colColor.toArgb() and 0x00FFFFFF

        for (step in 0 until trailLen) {
            val row = headRow - step
            val y = row * farCell
            if (y < -farCell || y > h + farCell) continue
            val t = 1f - (step.toFloat() / trailLen)
            val maxAlpha = if (obs.isLightTheme) 0.15f else 0.21f
            val alphaInt = (t.pow(1.7f) * maxAlpha * 255f).toInt().coerceIn(0, 255)
            if (alphaInt < 8) continue
            val mutate = (charTick + c * 5) / (4 + (step % 3))
            val gIdx = ((hash + row * 19 + mutate * 7) and 0x7FFFFFFF) % glyphLen
            trailPaint.color = (alphaInt shl 24) or baseRgb
            native.drawText(MATRIX_GLYPHS, gIdx, 1, cx, y, trailPaint)
        }
    }

    // Layer B: Crisp foreground Matrix hacking rain streams with luminous white-mint heads
    val cell = (16.5f * density).coerceAtLeast(18f)
    val cols = (w / (cell * 1.28f)).toInt().coerceIn(10, 30)
    val colStep = w / cols
    val totalRows = (h / cell).toInt() + 18
    trailPaint.textSize = cell * 0.86f
    headPaint.textSize = cell * 0.90f

    for (c in 0 until cols) {
        val hash = (((c + 17) * 1103515245L + 12345L) and 0x7FFFFFFFL).toInt()
        val speedCycles = 3 + (hash % 4) // 3, 4, 5, or 6 full passes per 28s cycle -> seamless
        val startOffset = ((hash shr 5) % 1000) / 1000f
        val trailLen = 11 + ((hash shr 10) % 9)
        val cx = (c + 0.5f) * colStep
        val streamColor = if (stops.size > 1) stops[c % stops.size] else primaryRain
        val streamRgb = streamColor.toArgb() and 0x00FFFFFF
        val headRgb = headCore.toArgb() and 0x00FFFFFF

        // Up to 2 spaced drops in faster/taller columns for authentic dense hacker look
        val dropsInCol = if (c % 2 == 0) 2 else 1
        for (d in 0 until dropsInCol) {
            val dropOffset = (startOffset + d * 0.52f) % 1f
            val streamProgress = (cycle * speedCycles + dropOffset) % 1f
            val headRowFloat = streamProgress * (totalRows + trailLen) - 2f
            val headRow = floor(headRowFloat).toInt()
            val headY = headRow * cell

            // Soft phosphor glow halo behind the falling lead character
            if (headY in -cell..(h + cell) && !obs.isLightTheme) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(streamColor.copy(alpha = 0.28f), Color.Transparent),
                        center = Offset(cx, headY - cell * 0.30f),
                        radius = cell * 1.55f
                    ),
                    radius = cell * 1.55f,
                    center = Offset(cx, headY - cell * 0.30f)
                )
            }

            // Draw glowing lead character (white-mint hot tip)
            if (headY in 0f..(h + cell)) {
                val headGlyph = ((hash + headRow * 31 + charTick * 3 + d * 13) and 0x7FFFFFFF) % glyphLen
                val headAlpha = if (obs.isLightTheme) 0xB8 else 0xDC
                headPaint.color = (headAlpha shl 24) or headRgb
                native.drawText(MATRIX_GLYPHS, headGlyph, 1, cx, headY, headPaint)
            }

            // Draw fading mutating glyph tail behind the lead character
            for (step in 1 until trailLen) {
                val row = headRow - step
                val y = row * cell
                if (y < -cell || y > h + cell) continue
                val t = 1f - (step.toFloat() / trailLen)
                // Occasional live glitch flicker on mid-trail characters
                val isFlicker = ((hash + row * 13 + charTick + d * 7) and 31) == 0
                val peakAlpha = when {
                    step <= 2 -> if (obs.isLightTheme) 0.42f else 0.56f
                    isFlicker -> if (obs.isLightTheme) 0.44f else 0.62f
                    else -> if (obs.isLightTheme) 0.30f else 0.42f
                }
                val alphaInt = (t.pow(1.45f) * peakAlpha * 255f).toInt().coerceIn(0, 255)
                if (alphaInt < 10) continue

                val mutateRate = if (isFlicker) 1 else (5 + (row and 3))
                val mutateStep = (charTick + c * 11) / mutateRate
                val gIdx = ((hash + row * 23 + mutateStep * 9 + d * 17) and 0x7FFFFFFF) % glyphLen
                trailPaint.color = (alphaInt shl 24) or (if (isFlicker && !obs.isLightTheme) headRgb else streamRgb)
                native.drawText(MATRIX_GLYPHS, gIdx, 1, cx, y, trailPaint)
            }
        }
    }

    // Subtle CRT terminal horizontal scanlines for authentic hacker screen polish
    if (!obs.isLightTheme) {
        val scanStep = 4.5f * density
        var sy = 0f
        val scanColor = Color.Black.copy(alpha = 0.08f)
        while (sy < h) {
            drawLine(scanColor, Offset(0f, sy), Offset(w, sy), strokeWidth = 1f * density)
            sy += scanStep
        }
    }
}

/** 6. Custom Multi-Color Signature — Drifting Prism Aurora Blending ALL Chosen Colors */
private fun DrawScope.drawPrismAurora(
    obs: ObsExtendedColors,
    nodes: List<NetworkNode>,
    phase: Float,
    pulse: Float
) {
    val w = size.width
    val h = size.height
    val stops = obs.accentStops.ifEmpty { listOf(obs.cyanGlow) }
    val orbAlpha = if (obs.isLightTheme) 0.22f else 0.30f

    // Render one softly drifting radial aurora orb for each user-selected color (up to 6 visible orbs)
    val orbCount = stops.size.coerceIn(2, 6)
    for (i in 0 until orbCount) {
        val color = stops[i % stops.size]
        val angle = phase * (0.55f + (i % 3) * 0.18f) + i * (2f * PI.toFloat() / orbCount)
        val cx = w * (0.5f + cos(angle) * (0.28f + (i % 2) * 0.14f))
        val cy = h * (0.16f + (i.toFloat() / orbCount) * 0.72f + sin(angle) * 0.08f)
        val r = maxOf(w, h) * (0.36f + (i % 2) * 0.10f) * (if (i % 2 == 0) pulse * 0.92f else 1f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(color.copy(alpha = orbAlpha), color.copy(alpha = orbAlpha * 0.25f), Color.Transparent),
                center = Offset(cx, cy),
                radius = r
            ),
            radius = r,
            center = Offset(cx, cy)
        )
    }

    // Subtle multi-color constellation lines connecting drifting prismatic nodes
    val positions = Array(nodes.size) { i ->
        val n = nodes[i]
        Offset(
            (n.baseX + sin(phase + n.phaseX) * n.ampX * 1.15f) * w,
            (n.baseY + cos(phase + n.phaseY) * n.ampY * 1.15f) * h
        )
    }
    val maxDist = minOf(w, h) * 0.38f
    for (i in positions.indices) {
        val p1 = positions[i]
        val c1 = stops[i % stops.size]
        for (j in (i + 1) until positions.size) {
            val p2 = positions[j]
            val dist = hypot(p2.x - p1.x, p2.y - p1.y)
            if (dist < maxDist) {
                val a = ((1f - dist / maxDist) * (if (obs.isLightTheme) 0.14f else 0.20f))
                drawLine(c1.copy(alpha = a), p1, p2, 0.8f * density)
            }
        }
    }
    for (i in nodes.indices) {
        val pos = positions[i]
        val col = stops[i % stops.size]
        val r = nodes[i].radiusDp * density
        drawCircle(col.copy(alpha = if (obs.isLightTheme) 0.38f else 0.55f), r, pos)
    }
}

private fun Float.dpPx(density: Float): Float = this * density
