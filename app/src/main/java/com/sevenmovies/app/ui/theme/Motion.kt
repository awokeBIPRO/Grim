package com.sevenmovies.app.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Exact website easing curve: cubic-bezier(0.22, 1, 0.36, 1) */
val SevenEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

object SevenMotion {
    const val FastMs = 200
    const val NavMs = 280
    const val IndicatorMs = 280
    const val SlowMs = 500
}

/**
 * Tactile press-scale modifier using SevenEase for cards and pill buttons.
 */
fun Modifier.pressableScale(
    pressedScale: Float = 0.965f,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = tween(durationMillis = SevenMotion.FastMs, easing = SevenEase),
        label = "pressScale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick
        )
}

/**
 * Animated poster/card shimmer matching .sk-sweep / .sk-shimmer from the website CSS.
 */
@Composable
fun ShimmerBox(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val progress by transition.animateFloat(
        initialValue = -1f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerX"
    )
    Box(
        modifier = modifier.background(
            brush = Brush.linearGradient(
                colors = listOf(
                    SevenColors.PosterFallback,
                    Color(0xFF28262B),
                    SevenColors.PosterFallback
                ),
                start = Offset(progress * 400f, 0f),
                end = Offset(progress * 400f + 320f, 200f)
            )
        )
    )
}

/**
 * Ambient top wash matching .page-glow / .page-glow-wash on Discover, My List, Person, Genre, and Settings screens.
 */
@Composable
fun PageGlowWash(
    primaryColor: Color = Color(0xFF29435C),
    secondaryColor: Color = Color(0xFF3E2D4C),
    height: Dp = 320.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .background(
                Brush.verticalGradient(
                    0.0f to primaryColor.copy(alpha = 0.34f),
                    0.45f to secondaryColor.copy(alpha = 0.14f),
                    1.0f to Color.Transparent
                )
            )
    )
}
