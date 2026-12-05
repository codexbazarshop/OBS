package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.PaymentProvider
import com.example.ui.theme.ProviderBkash
import com.example.ui.theme.ProviderBkashDark
import com.example.ui.theme.ProviderNagad
import com.example.ui.theme.ProviderNagadDark
import com.example.ui.theme.ProviderOther
import com.example.ui.theme.ProviderOtherDark
import com.example.ui.theme.ProviderRocket
import com.example.ui.theme.ProviderRocketDark

fun PaymentProvider.accentColor(): Color = when (this) {
    PaymentProvider.BKASH -> ProviderBkash
    PaymentProvider.NAGAD -> ProviderNagad
    PaymentProvider.ROCKET -> ProviderRocket
    PaymentProvider.OTHER -> ProviderOther
}

fun PaymentProvider.containerColor(): Color = when (this) {
    PaymentProvider.BKASH -> ProviderBkashDark
    PaymentProvider.NAGAD -> ProviderNagadDark
    PaymentProvider.ROCKET -> ProviderRocketDark
    PaymentProvider.OTHER -> ProviderOtherDark
}

/**
 * Distinct, custom geometric brand logo badges for bKash, Nagad, Rocket, and Other/Bank SMS.
 */
@Composable
fun ProviderLogoBadge(
    provider: PaymentProvider,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val accent = provider.accentColor()
    val container = provider.containerColor()
    val shape = RoundedCornerShape(size * 0.30f)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        accent.copy(alpha = 0.28f),
                        container.copy(alpha = 0.92f)
                    )
                )
            )
            .border(
                width = 1.dp,
                color = accent.copy(alpha = 0.55f),
                shape = shape
            )
    ) {
        when (provider) {
            PaymentProvider.BKASH -> {
                // Stylized faceted origami bird silhouette (bKash-inspired geometric emblem)
                Canvas(modifier = Modifier.size(size * 0.58f)) {
                    val w = this.size.width
                    val h = this.size.height
                    val wingTop = Path().apply {
                        moveTo(w * 0.14f, h * 0.16f)
                        lineTo(w * 0.62f, h * 0.44f)
                        lineTo(w * 0.40f, h * 0.68f)
                        close()
                    }
                    val bodyRight = Path().apply {
                        moveTo(w * 0.62f, h * 0.44f)
                        lineTo(w * 0.92f, h * 0.24f)
                        lineTo(w * 0.72f, h * 0.58f)
                        close()
                    }
                    val tailBottom = Path().apply {
                        moveTo(w * 0.40f, h * 0.68f)
                        lineTo(w * 0.72f, h * 0.58f)
                        lineTo(w * 0.30f, h * 0.90f)
                        close()
                    }
                    drawPath(wingTop, color = Color(0xFFFF3B8B))
                    drawPath(bodyRight, color = ProviderBkash)
                    drawPath(tailBottom, color = Color(0xFFC70F5E))
                }
            }

            PaymentProvider.NAGAD -> {
                // Stylized dynamic flame / Taka-spark ring emblem (Nagad-inspired)
                Canvas(modifier = Modifier.size(size * 0.58f)) {
                    val w = this.size.width
                    val h = this.size.height
                    val outerFlame = Path().apply {
                        moveTo(w * 0.52f, h * 0.08f)
                        cubicTo(w * 0.86f, h * 0.32f, w * 0.90f, h * 0.70f, w * 0.52f, h * 0.92f)
                        cubicTo(w * 0.14f, h * 0.76f, w * 0.14f, h * 0.36f, w * 0.40f, h * 0.22f)
                        cubicTo(w * 0.35f, h * 0.36f, w * 0.46f, h * 0.40f, w * 0.52f, h * 0.08f)
                        close()
                    }
                    val innerSpark = Path().apply {
                        moveTo(w * 0.53f, h * 0.42f)
                        cubicTo(w * 0.68f, h * 0.55f, w * 0.66f, h * 0.74f, w * 0.51f, h * 0.82f)
                        cubicTo(w * 0.36f, h * 0.74f, w * 0.36f, h * 0.56f, w * 0.53f, h * 0.42f)
                        close()
                    }
                    drawPath(
                        outerFlame,
                        brush = Brush.verticalGradient(
                            colors = listOf(Color(0xFFFFA02E), ProviderNagad, Color(0xFFD93B18))
                        )
                    )
                    drawPath(innerSpark, color = Color(0xFFFFE082))
                }
            }

            PaymentProvider.ROCKET -> {
                // Sleek diagonal upward rocket & orbit arc (Rocket-inspired)
                Canvas(modifier = Modifier.size(size * 0.58f)) {
                    val w = this.size.width
                    val h = this.size.height
                    val rocket = Path().apply {
                        moveTo(w * 0.84f, h * 0.14f)
                        cubicTo(w * 0.58f, h * 0.16f, w * 0.36f, h * 0.34f, w * 0.26f, h * 0.60f)
                        lineTo(w * 0.40f, h * 0.74f)
                        cubicTo(w * 0.66f, h * 0.64f, w * 0.84f, h * 0.42f, w * 0.84f, h * 0.14f)
                        close()
                    }
                    drawPath(
                        rocket,
                        brush = Brush.linearGradient(
                            colors = listOf(Color(0xFFE07BE0), ProviderRocket),
                            start = Offset(w * 0.8f, h * 0.1f),
                            end = Offset(w * 0.2f, h * 0.8f)
                        )
                    )
                    drawCircle(
                        color = Color(0xFF1F0A26),
                        radius = w * 0.085f,
                        center = Offset(w * 0.58f, h * 0.40f)
                    )
                    drawLine(
                        color = Color(0xFFF3B4F5),
                        start = Offset(w * 0.26f, h * 0.74f),
                        end = Offset(w * 0.12f, h * 0.88f),
                        strokeWidth = w * 0.10f,
                        cap = StrokeCap.Round
                    )
                    val orbit = Path().apply {
                        moveTo(w * 0.14f, h * 0.44f)
                        quadraticTo(w * 0.46f, h * 0.90f, w * 0.88f, h * 0.76f)
                    }
                    drawPath(
                        orbit,
                        color = Color(0xFFD972DF).copy(alpha = 0.6f),
                        style = Stroke(width = w * 0.055f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
            }

            PaymentProvider.OTHER -> {
                Icon(
                    imageVector = Icons.Rounded.AccountBalance,
                    contentDescription = provider.displayName,
                    tint = ProviderOther,
                    modifier = Modifier.size(size * 0.50f)
                )
            }
        }
    }
}
