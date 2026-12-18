package com.enzatech.habitos.ui.components

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.enzatech.habitos.ui.theme.AreaPalette
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun rememberAnimationsEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) > 0f
        }.getOrDefault(true)
    }
}

private data class ConfettiParticle(
    val angleRad: Float,
    val speed: Float,
    val sizePx: Float,
    val color: Color,
)

@Composable
fun ConfettiOverlay(
    triggerKey: Int,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (triggerKey <= 0) return
    val animationsEnabled = rememberAnimationsEnabled()
    val progress = remember(triggerKey) { Animatable(0f) }

    val particles = remember(triggerKey) {
        val palette = listOf(
            AreaPalette.Study.accent,
            AreaPalette.Health.accent,
            AreaPalette.Social.accent,
            AreaPalette.Rest.accent,
            AreaPalette.Fun.accent,
            AreaPalette.Chores.accent,
        )
        val rng = Random(triggerKey)
        List(28) { idx ->
            ConfettiParticle(
                angleRad = rng.nextFloat() * (2f * Math.PI.toFloat()),
                speed = 180f + rng.nextFloat() * 340f,
                sizePx = 10f + rng.nextFloat() * 10f,
                color = palette[idx % palette.size],
            )
        }
    }

    LaunchedEffect(triggerKey, animationsEnabled) {
        if (!animationsEnabled) {
            onFinished()
            return@LaunchedEffect
        }
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 800, easing = LinearOutSlowInEasing),
        )
        onFinished()
    }

    if (!animationsEnabled) return

    Canvas(modifier = modifier.fillMaxSize()) {
        val t = progress.value
        val alpha = (1f - t).coerceIn(0f, 1f)
        val origin = Offset(size.width * 0.5f, size.height * 0.35f)
        val gravity = 420f * t * t

        particles.forEach { p ->
            val dx = cos(p.angleRad) * p.speed * t
            val dy = sin(p.angleRad) * p.speed * t + gravity
            drawRect(
                color = p.color.copy(alpha = alpha),
                topLeft = Offset(origin.x + dx, origin.y + dy),
                size = Size(p.sizePx, p.sizePx * 0.6f),
            )
        }
    }
}