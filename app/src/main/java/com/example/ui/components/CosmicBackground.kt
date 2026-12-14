package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.ui.theme.CosmicVoid
import com.example.ui.theme.DeepSapphire
import com.example.ui.theme.LocalCosmicConfig
import com.example.ui.theme.NocturnalBlue
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class StarPoint(
    val xFraction: Float,
    val yFraction: Float,
    val radiusDp: Float,
    val baseAlpha: Float,
    val phase: Float,
    val speed: Float,
    val depth: Float,
    val isCyanTint: Boolean
)

private data class DustParticle(
    val xFraction: Float,
    val yFraction: Float,
    val radiusDp: Float,
    val driftX: Float,
    val driftY: Float,
    val phase: Float
)

@Composable
fun CosmicUniverseBackground(
    modifier: Modifier = Modifier,
    showNebulaImage: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val config = LocalCosmicConfig.current
    val starCount = remember(config.starIntensity) {
        (55 * config.starIntensity.coerceIn(0.25f, 1.8f)).toInt().coerceIn(20, 110)
    }

    val stars = remember(starCount) {
        val rng = Random(2105)
        List(starCount) { idx ->
            StarPoint(
                xFraction = rng.nextFloat(),
                yFraction = rng.nextFloat(),
                radiusDp = 0.7f + rng.nextFloat() * 1.9f,
                baseAlpha = 0.25f + rng.nextFloat() * 0.7f,
                phase = rng.nextFloat() * (2f * PI.toFloat()),
                speed = 0.7f + rng.nextFloat() * 1.8f,
                depth = 0.4f + rng.nextFloat() * 0.6f,
                isCyanTint = idx % 4 == 0
            )
        }
    }

    val particles = remember {
        val rng = Random(4242)
        List(18) {
            DustParticle(
                xFraction = rng.nextFloat(),
                yFraction = rng.nextFloat(),
                radiusDp = 1.6f + rng.nextFloat() * 2.4f,
                driftX = (rng.nextFloat() - 0.5f) * 0.04f,
                driftY = -0.02f - rng.nextFloat() * 0.04f,
                phase = rng.nextFloat() * (2f * PI.toFloat())
            )
        }
    }

    val animProgress = if (config.reduceAnimations) {
        0.35f
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "cosmic_universe")
        val value by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 16000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "star_phase"
        )
        value
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(CosmicVoid, NocturnalBlue, DeepSapphire, CosmicVoid)
                )
            )
    ) {
        if (showNebulaImage) {
            Image(
                painter = painterResource(id = R.drawable.img_cosmic_nebula),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 0.26f,
                modifier = Modifier.fillMaxSize()
            )
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Deep ambient nebula blooms
            val driftOffset = if (config.reduceAnimations) 0f else sin(animProgress) * w * 0.03f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        config.accentColor.copy(alpha = 0.16f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.22f + driftOffset, h * 0.18f),
                    radius = w * 0.72f
                ),
                radius = w * 0.72f,
                center = Offset(w * 0.22f + driftOffset, h * 0.18f)
            )

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        config.luminousColor.copy(alpha = 0.11f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.82f - driftOffset, h * 0.68f),
                    radius = w * 0.68f
                ),
                radius = w * 0.68f,
                center = Offset(w * 0.82f - driftOffset, h * 0.68f)
            )

            // Twinkling stars
            for (star in stars) {
                val twinkle = if (config.reduceAnimations) {
                    star.baseAlpha
                } else {
                    val wave = 0.5f + 0.5f * sin(animProgress * star.speed + star.phase)
                    (star.baseAlpha * (0.4f + 0.6f * wave)).coerceIn(0.1f, 1f)
                }
                val parallaxX = if (config.reduceAnimations) 0f else cos(animProgress + star.phase) * 2.5f * star.depth
                val cx = (star.xFraction * w + parallaxX).coerceIn(0f, w)
                val cy = star.yFraction * h
                val radiusPx = star.radiusDp * density
                val color = if (star.isCyanTint) config.luminousColor else Color(0xFFEAF4FF)

                drawCircle(
                    color = color.copy(alpha = twinkle),
                    radius = radiusPx,
                    center = Offset(cx, cy)
                )
                if (star.radiusDp > 1.8f) {
                    drawCircle(
                        color = color.copy(alpha = twinkle * 0.25f),
                        radius = radiusPx * 2.8f,
                        center = Offset(cx, cy)
                    )
                }
            }

            // Ambient drifting light particles
            for (p in particles) {
                val t = if (config.reduceAnimations) 0.5f else (animProgress / (2f * PI.toFloat()))
                val px = ((p.xFraction + sin(animProgress + p.phase) * 0.02f) * w).coerceIn(0f, w)
                val pyFraction = (p.yFraction + p.driftY * t + 1f) % 1f
                val py = pyFraction * h
                val pulse = if (config.reduceAnimations) 0.45f else 0.25f + 0.35f * sin(animProgress * 2f + p.phase)
                val r = p.radiusDp * density
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            config.luminousColor.copy(alpha = pulse.coerceIn(0.1f, 0.7f)),
                            Color.Transparent
                        ),
                        center = Offset(px, py),
                        radius = r * 3.5f
                    ),
                    radius = r * 3.5f,
                    center = Offset(px, py)
                )
            }
        }

        content()
    }
}
