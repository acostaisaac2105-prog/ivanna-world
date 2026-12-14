package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ColdWhite
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LocalCosmicConfig
import com.example.ui.theme.LuminousBlue
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class FlowerSpecies(val key: String, val displayLabel: String) {
    LOTO_ESTELAR("loto_estelar", "Loto estelar"),
    ROSA_MEDIANOCHE("rosa_medianoche", "Rosa de medianoche"),
    ORQUIDEA_COSMICA("orquidea_cosmica", "Orquídea cósmica"),
    CAMPANILLA_LUNAR("campanilla_lunar", "Campanilla lunar"),
    FLOR_NEBULOSA("flor_nebulosa", "Flor de nebulosa"),
    FLOR_CRISTAL("flor_cristal", "Flor de cristal");

    companion object {
        fun fromKey(key: String): FlowerSpecies =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: LOTO_ESTELAR
    }
}

@Composable
fun BioluminescentFlowerArtwork(
    species: FlowerSpecies,
    isDiscovered: Boolean,
    isPulsingRipple: Boolean = false,
    size: Dp = 140.dp,
    contentDescriptionText: String = species.displayLabel,
    modifier: Modifier = Modifier
) {
    val config = LocalCosmicConfig.current
    val infinite = rememberInfiniteTransition(label = "flower_${species.key}")
    val breathe by infinite.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathe"
    )
    val swayDeg by infinite.animateFloat(
        initialValue = -2.2f,
        targetValue = 2.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(4800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sway"
    )
    val rippleProgress by animateFloatAsState(
        targetValue = if (isPulsingRipple) 1f else 0f,
        animationSpec = tween(750, easing = FastOutSlowInEasing),
        label = "ripple"
    )
    val orbitAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(14000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit"
    )

    val effectiveBreathe = if (config.reduceAnimations) 1f else breathe
    val effectiveSway = if (config.reduceAnimations) 0f else swayDeg
    val effectiveOrbit = if (config.reduceAnimations) 0f else orbitAngle

    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = contentDescriptionText }
    ) {
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val r = (this.size.minDimension / 2f) * 0.84f * effectiveBreathe
        val glowAlpha = if (isDiscovered) 0.55f else 0.28f

        // Bioluminescent radial aura
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    LuminousBlue.copy(alpha = glowAlpha),
                    ElectricBlue.copy(alpha = glowAlpha * 0.45f),
                    Color.Transparent
                ),
                center = center,
                radius = r * 1.25f
            ),
            radius = r * 1.25f,
            center = center
        )

        // Interactive light wave ripple when touched
        if (rippleProgress > 0.01f && rippleProgress < 0.99f) {
            drawCircle(
                color = LuminousBlue.copy(alpha = (1f - rippleProgress) * 0.7f),
                radius = r * (0.45f + rippleProgress * 0.8f),
                center = center,
                style = Stroke(width = 3.dp.toPx() * (1f - rippleProgress * 0.6f))
            )
        }

        rotate(degrees = effectiveSway, pivot = center) {
            when (species) {
                FlowerSpecies.LOTO_ESTELAR -> drawStarLotus(center, r, isDiscovered, effectiveOrbit)
                FlowerSpecies.ROSA_MEDIANOCHE -> drawMidnightRose(center, r, isDiscovered)
                FlowerSpecies.ORQUIDEA_COSMICA -> drawCosmicOrchid(center, r, isDiscovered)
                FlowerSpecies.CAMPANILLA_LUNAR -> drawLunarBell(center, r, isDiscovered)
                FlowerSpecies.FLOR_NEBULOSA -> drawNebulaBlossom(center, r, isDiscovered, effectiveOrbit)
                FlowerSpecies.FLOR_CRISTAL -> drawCrystalFlower(center, r, isDiscovered)
            }
        }
    }
}

private fun DrawScope.drawStarLotus(center: Offset, r: Float, discovered: Boolean, orbitDeg: Float) {
    val petalCount = 8
    val strokeW = 1.5.dp.toPx()
    // Outer petals
    for (i in 0 until petalCount) {
        rotate(degrees = i * (360f / petalCount), pivot = center) {
            val path = Path().apply {
                moveTo(center.x, center.y)
                cubicTo(
                    center.x - r * 0.28f, center.y - r * 0.38f,
                    center.x - r * 0.16f, center.y - r * 0.78f,
                    center.x, center.y - r * 0.95f
                )
                cubicTo(
                    center.x + r * 0.16f, center.y - r * 0.78f,
                    center.x + r * 0.28f, center.y - r * 0.38f,
                    center.x, center.y
                )
                close()
            }
            drawPath(
                path = path,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        LuminousBlue.copy(alpha = if (discovered) 0.92f else 0.58f),
                        ElectricBlue.copy(alpha = 0.28f)
                    ),
                    startY = center.y - r,
                    endY = center.y
                )
            )
            drawPath(
                path = path,
                color = ColdWhite.copy(alpha = if (discovered) 0.7f else 0.35f),
                style = Stroke(width = strokeW)
            )
        }
    }
    // Inner glowing petals
    for (i in 0 until petalCount) {
        rotate(degrees = i * (360f / petalCount) + 22.5f, pivot = center) {
            val path = Path().apply {
                moveTo(center.x, center.y)
                quadraticTo(center.x - r * 0.18f, center.y - r * 0.45f, center.x, center.y - r * 0.65f)
                quadraticTo(center.x + r * 0.18f, center.y - r * 0.45f, center.x, center.y)
                close()
            }
            drawPath(path, color = LuminousBlue.copy(alpha = if (discovered) 0.55f else 0.32f))
            drawPath(path, color = LuminousBlue.copy(alpha = 0.85f), style = Stroke(width = 1.dp.toPx()))
        }
    }
    // Orbiting starlight specks
    for (j in 0 until 4) {
        val rad = ((orbitDeg + j * 90f) * PI / 180.0).toFloat()
        val p = Offset(center.x + cos(rad) * r * 0.78f, center.y + sin(rad) * r * 0.78f)
        drawCircle(ColdWhite.copy(alpha = 0.85f), radius = 2.dp.toPx(), center = p)
    }
    drawFlowerCore(center, r * 0.16f, discovered)
}

private fun DrawScope.drawMidnightRose(center: Offset, r: Float, discovered: Boolean) {
    val layers = listOf(0.9f to 7, 0.68f to 6, 0.46f to 5)
    layers.forEachIndexed { layerIdx, (scale, count) ->
        val layerR = r * scale
        for (i in 0 until count) {
            rotate(degrees = i * (360f / count) + layerIdx * 28f, pivot = center) {
                val path = Path().apply {
                    moveTo(center.x, center.y - layerR * 0.12f)
                    cubicTo(
                        center.x - layerR * 0.65f, center.y - layerR * 0.35f,
                        center.x - layerR * 0.52f, center.y - layerR * 0.96f,
                        center.x, center.y - layerR * 0.88f
                    )
                    cubicTo(
                        center.x + layerR * 0.52f, center.y - layerR * 0.96f,
                        center.x + layerR * 0.65f, center.y - layerR * 0.35f,
                        center.x, center.y - layerR * 0.12f
                    )
                    close()
                }
                drawPath(
                    path = path,
                    brush = Brush.radialGradient(
                        colors = listOf(
                            ElectricBlue.copy(alpha = 0.32f + layerIdx * 0.15f),
                            LuminousBlue.copy(alpha = if (discovered) 0.75f else 0.4f)
                        ),
                        center = Offset(center.x, center.y - layerR * 0.6f),
                        radius = layerR
                    )
                )
                drawPath(
                    path = path,
                    color = LuminousBlue.copy(alpha = if (discovered) 0.9f else 0.45f),
                    style = Stroke(width = 1.3.dp.toPx())
                )
            }
        }
    }
    drawFlowerCore(center, r * 0.14f, discovered)
}

private fun DrawScope.drawCosmicOrchid(center: Offset, r: Float, discovered: Boolean) {
    val angles = listOf(-65f, 65f, -135f, 135f, 0f)
    angles.forEachIndexed { idx, angle ->
        rotate(degrees = angle, pivot = center) {
            val petalLen = if (idx == 4) r * 0.94f else r * 0.82f
            val petalWidth = if (idx < 2) r * 0.36f else r * 0.24f
            val path = Path().apply {
                moveTo(center.x, center.y)
                cubicTo(
                    center.x - petalWidth, center.y - petalLen * 0.32f,
                    center.x - petalWidth * 0.75f, center.y - petalLen * 0.88f,
                    center.x, center.y - petalLen
                )
                cubicTo(
                    center.x + petalWidth * 0.75f, center.y - petalLen * 0.88f,
                    center.x + petalWidth, center.y - petalLen * 0.32f,
                    center.x, center.y
                )
                close()
            }
            drawPath(
                path = path,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        LuminousBlue.copy(alpha = if (discovered) 0.82f else 0.45f),
                        ElectricBlue.copy(alpha = 0.22f)
                    ),
                    startY = center.y - petalLen,
                    endY = center.y
                )
            )
            drawPath(path, color = ColdWhite.copy(alpha = 0.7f), style = Stroke(width = 1.4.dp.toPx()))
        }
    }
    // Glowing orchid lip
    val lipPath = Path().apply {
        moveTo(center.x, center.y)
        cubicTo(
            center.x - r * 0.28f, center.y + r * 0.1f,
            center.x - r * 0.22f, center.y + r * 0.56f,
            center.x, center.y + r * 0.62f
        )
        cubicTo(
            center.x + r * 0.22f, center.y + r * 0.56f,
            center.x + r * 0.28f, center.y + r * 0.1f,
            center.x, center.y
        )
        close()
    }
    drawPath(lipPath, color = LuminousBlue.copy(alpha = if (discovered) 0.75f else 0.45f))
    drawPath(lipPath, color = ColdWhite, style = Stroke(width = 1.5.dp.toPx()))
    drawFlowerCore(center, r * 0.14f, discovered)
}

private fun DrawScope.drawLunarBell(center: Offset, r: Float, discovered: Boolean) {
    // Graceful arched stem
    val stem = Path().apply {
        moveTo(center.x - r * 0.35f, center.y + r * 0.88f)
        cubicTo(
            center.x - r * 0.48f, center.y - r * 0.2f,
            center.x - r * 0.1f, center.y - r * 0.85f,
            center.x + r * 0.38f, center.y - r * 0.55f
        )
    }
    drawPath(stem, color = LuminousBlue.copy(alpha = 0.75f), style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round))

    val bells = listOf(
        Offset(center.x - r * 0.08f, center.y - r * 0.38f) to 0.34f,
        Offset(center.x + r * 0.22f, center.y - r * 0.18f) to 0.38f,
        Offset(center.x + r * 0.38f, center.y - r * 0.52f) to 0.28f
    )
    bells.forEach { (bellTop, bellScale) ->
        val br = r * bellScale
        val bellPath = Path().apply {
            moveTo(bellTop.x, bellTop.y)
            cubicTo(
                bellTop.x - br * 0.72f, bellTop.y + br * 0.2f,
                bellTop.x - br * 0.88f, bellTop.y + br * 1.15f,
                bellTop.x - br * 1.0f, bellTop.y + br * 1.32f
            )
            quadraticTo(bellTop.x - br * 0.35f, bellTop.y + br * 1.12f, bellTop.x, bellTop.y + br * 1.42f)
            quadraticTo(bellTop.x + br * 0.35f, bellTop.y + br * 1.12f, bellTop.x + br * 1.0f, bellTop.y + br * 1.32f)
            cubicTo(
                bellTop.x + br * 0.88f, bellTop.y + br * 1.15f,
                bellTop.x + br * 0.72f, bellTop.y + br * 0.2f,
                bellTop.x, bellTop.y
            )
            close()
        }
        drawPath(
            path = bellPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    ElectricBlue.copy(alpha = 0.45f),
                    LuminousBlue.copy(alpha = if (discovered) 0.9f else 0.5f)
                ),
                startY = bellTop.y,
                endY = bellTop.y + br * 1.4f
            )
        )
        drawPath(bellPath, color = ColdWhite.copy(alpha = 0.85f), style = Stroke(width = 1.4.dp.toPx()))
        drawCircle(ColdWhite, radius = 2.6.dp.toPx(), center = Offset(bellTop.x, bellTop.y + br * 1.25f))
    }
}

private fun DrawScope.drawNebulaBlossom(center: Offset, r: Float, discovered: Boolean, orbitDeg: Float) {
    val petalCount = 6
    for (i in 0 until petalCount) {
        rotate(degrees = i * (360f / petalCount) + orbitDeg * 0.15f, pivot = center) {
            val path = Path().apply {
                moveTo(center.x, center.y)
                cubicTo(
                    center.x - r * 0.55f, center.y - r * 0.25f,
                    center.x - r * 0.2f, center.y - r * 0.88f,
                    center.x + r * 0.18f, center.y - r * 0.92f
                )
                cubicTo(
                    center.x + r * 0.48f, center.y - r * 0.65f,
                    center.x + r * 0.25f, center.y - r * 0.2f,
                    center.x, center.y
                )
                close()
            }
            drawPath(
                path = path,
                brush = Brush.radialGradient(
                    colors = listOf(
                        ColdWhite.copy(alpha = if (discovered) 0.65f else 0.3f),
                        LuminousBlue.copy(alpha = if (discovered) 0.7f else 0.4f),
                        ElectricBlue.copy(alpha = 0.2f)
                    ),
                    center = center,
                    radius = r
                )
            )
            drawPath(path, color = LuminousBlue, style = Stroke(width = 1.4.dp.toPx()))
        }
    }
    drawCircle(
        color = LuminousBlue.copy(alpha = 0.45f),
        radius = r * 0.56f,
        center = center,
        style = Stroke(width = 1.dp.toPx())
    )
    drawFlowerCore(center, r * 0.18f, discovered)
}

private fun DrawScope.drawCrystalFlower(center: Offset, r: Float, discovered: Boolean) {
    val facets = 8
    for (i in 0 until facets) {
        rotate(degrees = i * (360f / facets), pivot = center) {
            val path = Path().apply {
                moveTo(center.x, center.y)
                lineTo(center.x - r * 0.17f, center.y - r * 0.52f)
                lineTo(center.x, center.y - r * 0.94f)
                lineTo(center.x + r * 0.17f, center.y - r * 0.52f)
                close()
            }
            drawPath(
                path = path,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        ColdWhite.copy(alpha = if (discovered) 0.85f else 0.45f),
                        LuminousBlue.copy(alpha = 0.52f),
                        ElectricBlue.copy(alpha = 0.25f)
                    ),
                    startY = center.y - r,
                    endY = center.y
                )
            )
            drawPath(path, color = ColdWhite.copy(alpha = 0.85f), style = Stroke(width = 1.3.dp.toPx()))
            // Crystal facet spine
            drawLine(
                color = ColdWhite.copy(alpha = 0.55f),
                start = center,
                end = Offset(center.x, center.y - r * 0.92f),
                strokeWidth = 0.9.dp.toPx()
            )
        }
    }
    drawFlowerCore(center, r * 0.15f, discovered)
}

private fun DrawScope.drawFlowerCore(center: Offset, coreRadius: Float, discovered: Boolean) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                ColdWhite,
                LuminousBlue.copy(alpha = if (discovered) 0.95f else 0.65f),
                Color.Transparent
            ),
            center = center,
            radius = coreRadius * 2.1f
        ),
        radius = coreRadius * 2.1f,
        center = center
    )
    drawCircle(
        color = ColdWhite,
        radius = coreRadius * 0.62f,
        center = center
    )
}
