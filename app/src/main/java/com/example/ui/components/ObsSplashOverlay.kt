package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.LocalObsColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

/**
 * Clean full-screen launch splash overlay with ZERO circular spinning ring:
 * displays the user's active OBS logo (including custom uploaded logo photo) centered with a
 * soft static breathing glow, plus 5 large glowing dots smoothly bouncing up and down below.
 */
@Composable
fun ObsSplashOverlay(
    visible: Boolean,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(visible) {
        if (visible) {
            delay(1_450L)
            onFinished()
        }
    }

    AnimatedVisibility(
        visible = visible,
        exit = fadeOut(animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing)) +
            scaleOut(targetScale = 1.04f, animationSpec = tween(durationMillis = 380)),
        modifier = modifier
            .fillMaxSize()
            .testTag("obs_splash_overlay")
    ) {
        val obs = LocalObsColors.current
        val logoScale = remember { Animatable(0.78f) }
        val logoAlpha = remember { Animatable(0f) }

        LaunchedEffect(Unit) {
            launch {
                logoAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 340, easing = FastOutSlowInEasing)
                )
            }
            launch {
                logoScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessLow
                    )
                )
            }
        }

        val infinite = rememberInfiniteTransition(label = "obs_splash_motion")
        val wavePhase by infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1_150, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "dots_wave_phase"
        )
        val auraPulse by infinite.animateFloat(
            initialValue = 0.88f,
            targetValue = 1.08f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1_400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "logo_aura_pulse"
        )

        val backdropBrush = Brush.verticalGradient(
            colors = listOf(
                obs.bgTop.copy(alpha = 0.96f),
                obs.bgMid.copy(alpha = 0.94f),
                obs.bgBottom.copy(alpha = 0.98f)
            )
        )
        val dotColors = remember(obs.accentStops, obs.cyanGlow, obs.gradientBlue, obs.cyanSoft) {
            if (obs.useCustomColors && obs.accentStops.size >= 2) {
                obs.accentStops
            } else {
                listOf(obs.gradientBlue, obs.cyanGlow, obs.cyanSoft)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(backdropBrush)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Centered brand logo standing steady with subtle ambient glow (no spinning circle!)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(bottom = 28.dp)
                    .alpha(logoAlpha.value)
                    .scale(logoScale.value)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(196.dp)
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .scale(auraPulse)
                    ) {
                        val radius = size.minDimension * 0.5f
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    obs.cyanGlow.copy(alpha = if (obs.isLightTheme) 0.22f else 0.30f),
                                    obs.gradientBlue.copy(alpha = if (obs.isLightTheme) 0.08f else 0.12f),
                                    Color.Transparent
                                ),
                                center = center,
                                radius = radius
                            ),
                            radius = radius
                        )
                    }
                    ObsBrandEmblem(
                        size = 128.dp,
                        showOuterGlow = true
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontSize = 30.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 5.sp
                    ),
                    color = obs.textPrimary
                )
            }

            // Large smooth bouncing wave dots at the bottom (no spinning ring)
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 78.dp)
                    .height(48.dp)
                    .alpha(logoAlpha.value)
                    .testTag("obs_splash_bouncing_dots")
            ) {
                val dotCount = 5
                for (i in 0 until dotCount) {
                    val phase = wavePhase - (i * 0.72f)
                    val wave = sin(phase.toDouble()).toFloat() // -1f .. +1f
                    val yOffsetDp = (-wave * 11f).dp
                    val dotScale = 0.86f + ((wave + 1f) * 0.5f) * 0.32f
                    val dotAlpha = 0.42f + ((wave + 1f) * 0.5f) * 0.58f
                    val color = dotColors[i % dotColors.size]

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .offset(y = yOffsetDp)
                            .scale(dotScale)
                            .size(16.dp)
                    ) {
                        // Soft outer dot glow
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(color.copy(alpha = dotAlpha * 0.28f))
                        )
                        // Crisp glowing dot core
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(color.copy(alpha = dotAlpha))
                        )
                    }
                }
            }
        }
    }
}
