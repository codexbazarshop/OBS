package com.example.ui.components

import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppIconVariant
import com.example.ui.theme.LocalObsColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@DrawableRes
fun AppIconVariant.logoDrawableRes(): Int = when (this) {
    AppIconVariant.BLUE -> R.drawable.obs_launcher_icon_1796420152015
    AppIconVariant.WHITE -> R.drawable.obs_logo_white_1796453237005
    AppIconVariant.BLACK -> R.drawable.obs_logo_black_1796453238353
    AppIconVariant.RED -> R.drawable.obs_logo_red_1796453239141
    AppIconVariant.GREEN -> R.drawable.obs_logo_green_1796453241762
    AppIconVariant.PURPLE -> R.drawable.obs_logo_purple_1796454524113
    AppIconVariant.GOLD -> R.drawable.obs_logo_gold_1796454524980
    AppIconVariant.ORANGE -> R.drawable.obs_logo_orange_1796454525809
    AppIconVariant.MATRIX -> R.drawable.obs_logo_matrix_1796454525820
}

private fun AppIconVariant.logoZoomScale(): Float = when (this) {
    AppIconVariant.BLUE -> 1.46f
    AppIconVariant.WHITE -> 1.42f
    AppIconVariant.BLACK -> 1.40f
    AppIconVariant.RED -> 1.42f
    AppIconVariant.GREEN -> 1.30f
    AppIconVariant.PURPLE -> 1.24f
    AppIconVariant.GOLD -> 1.18f
    AppIconVariant.ORANGE -> 1.16f
    AppIconVariant.MATRIX -> 1.18f
}

/**
 * Circular OBS brand emblem — displays the user's custom uploaded logo photo when set,
 * or any of the 9 unique built-in geometric logo designs independently of the app color theme.
 */
@Composable
fun ObsBrandEmblem(
    size: Dp = 44.dp,
    modifier: Modifier = Modifier,
    showOuterGlow: Boolean = true,
    iconColorOverride: AppIconVariant? = null,
    customLogoPathOverride: String? = null
) {
    val obs = LocalObsColors.current
    val resolvedIcon = iconColorOverride ?: obs.iconColor
    val effectiveCustomPath = when {
        customLogoPathOverride != null -> customLogoPathOverride
        iconColorOverride != null -> ""
        else -> obs.customLogoPath
    }

    val customBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = effectiveCustomPath) {
        value = if (effectiveCustomPath.isBlank()) {
            null
        } else {
            withContext(Dispatchers.IO) {
                runCatching {
                    val file = File(effectiveCustomPath)
                    if (!file.exists()) return@runCatching null
                    BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
                }.getOrNull()
            }
        }
    }

    val ringColors = if (iconColorOverride == null && (obs.useCustomColors || customBitmap != null) && obs.accentStops.size >= 2) {
        obs.accentStops
    } else {
        val c = Color(resolvedIcon.ringHex)
        listOf(c.copy(alpha = 0.95f), c.copy(alpha = 0.52f), c.copy(alpha = 0.90f))
    }
    val glowPrimary = ringColors.first()
    val glowAlpha = if (obs.isLightTheme) 0.22f else 0.36f
    val zoom = resolvedIcon.logoZoomScale()

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .then(
                if (showOuterGlow) {
                    Modifier.drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    glowPrimary.copy(alpha = glowAlpha),
                                    ringColors.last().copy(alpha = glowAlpha * 0.35f),
                                    Color.Transparent
                                ),
                                radius = this.size.minDimension * 0.80f
                            ),
                            radius = this.size.minDimension * 0.80f
                        )
                    }
                } else {
                    Modifier
                }
            )
            .clip(CircleShape)
            .background(Color(resolvedIcon.bgHex))
            .border(
                width = if (size >= 72.dp) 2.2.dp else 1.4.dp,
                brush = Brush.sweepGradient(colors = ringColors + ringColors.first()),
                shape = CircleShape
            )
    ) {
        val userImg = customBitmap
        if (userImg != null) {
            Image(
                bitmap = userImg,
                contentDescription = stringResource(R.string.cd_obs_logo),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Image(
                painter = painterResource(id = resolvedIcon.logoDrawableRes()),
                contentDescription = stringResource(R.string.cd_obs_logo),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        scaleX = zoom,
                        scaleY = zoom
                    )
            )
        }
    }
}
