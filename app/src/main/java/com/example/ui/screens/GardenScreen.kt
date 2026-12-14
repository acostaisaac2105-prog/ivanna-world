package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.model.FlowerItem
import com.example.ui.components.BioluminescentFlowerArtwork
import com.example.ui.components.CosmicPillBadge
import com.example.ui.components.CosmicSectionHeader
import com.example.ui.components.FlowerSpecies
import com.example.ui.components.GlassCard
import com.example.ui.theme.ColdWhite
import com.example.ui.theme.DeepSapphire
import com.example.ui.theme.EmeraldAurora
import com.example.ui.theme.LocalCosmicConfig
import com.example.ui.theme.LuminousBlue
import com.example.ui.theme.SoftIceMuted
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun GardenScreen(
    flowers: List<FlowerItem>,
    onDiscoverFlower: (FlowerItem) -> Unit
) {
    val activeFlowers = remember(flowers) { flowers.filter { it.isActive } }
    val discoveredCount = remember(activeFlowers) { activeFlowers.count { it.isDiscovered } }
    var pulsingFlowerId by remember { mutableStateOf<String?>(null) }
    var inspectedFlower by remember { mutableStateOf<FlowerItem?>(null) }

    val config = LocalCosmicConfig.current
    val fireflies = remember {
        val rng = Random(777)
        List(16) {
            Triple(rng.nextFloat(), rng.nextFloat(), rng.nextFloat() * 6.28f)
        }
    }
    val phase = if (config.reduceAnimations) 0f else {
        val inf = rememberInfiniteTransition(label = "garden_fireflies")
        val v by inf.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
            label = "ff_phase"
        )
        v
    }

    LaunchedEffect(pulsingFlowerId) {
        if (pulsingFlowerId != null) {
            delay(800)
            pulsingFlowerId = null
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Ambient firefly layer
        Canvas(modifier = Modifier.fillMaxSize()) {
            fireflies.forEachIndexed { idx, (fx, fy, fPhase) ->
                val x = (fx * size.width + cos(phase + fPhase) * 18f).coerceIn(0f, size.width)
                val y = (fy * size.height + sin(phase * 1.3f + fPhase) * 22f).coerceIn(0f, size.height)
                val alpha = 0.25f + 0.45f * (0.5f + 0.5f * sin(phase * 2f + idx))
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(LuminousBlue.copy(alpha = alpha), Color.Transparent),
                        center = Offset(x, y),
                        radius = 12.dp.toPx()
                    ),
                    radius = 12.dp.toPx(),
                    center = Offset(x, y)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 12.dp)
        ) {
            CosmicSectionHeader(
                title = "Jardín virtual",
                subtitle = "Toca cada flor bioluminiscente para despertar su luz y descubrir su mensaje.",
                trailing = {
                    CosmicPillBadge(
                        text = "$discoveredCount / ${activeFlowers.size}",
                        color = if (discoveredCount == activeFlowers.size && activeFlowers.isNotEmpty()) EmeraldAurora else LuminousBlue
                    )
                }
            )

            Spacer(Modifier.height(14.dp))

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 156.dp),
                contentPadding = PaddingValues(bottom = 104.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(activeFlowers, key = { it.id }) { flower ->
                    val species = FlowerSpecies.fromKey(flower.speciesKey)
                    GlassCard(
                        glowHighlighted = flower.isDiscovered,
                        onClick = {
                            pulsingFlowerId = flower.id
                            onDiscoverFlower(flower)
                            inspectedFlower = flower.copy(isDiscovered = true)
                        },
                        modifier = Modifier.testTag("flower_card_${flower.speciesKey}")
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            BioluminescentFlowerArtwork(
                                species = species,
                                isDiscovered = flower.isDiscovered,
                                isPulsingRipple = pulsingFlowerId == flower.id,
                                size = 118.dp,
                                contentDescriptionText = flower.name
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = flower.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = ColdWhite,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(4.dp))
                            CosmicPillBadge(
                                text = if (flower.isDiscovered) "Descubierta" else "Por descubrir",
                                color = if (flower.isDiscovered) EmeraldAurora else LuminousBlue
                            )
                        }
                    }
                }
            }
        }
    }

    inspectedFlower?.let { flower ->
        AlertDialog(
            onDismissRequest = { inspectedFlower = null },
            containerColor = DeepSapphire,
            titleContentColor = ColdWhite,
            textContentColor = SoftIceMuted,
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(flower.name, style = MaterialTheme.typography.headlineLarge)
                }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    BioluminescentFlowerArtwork(
                        species = FlowerSpecies.fromKey(flower.speciesKey),
                        isDiscovered = true,
                        isPulsingRipple = true,
                        size = 128.dp
                    )
                    if (flower.meaning.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        CosmicPillBadge(text = flower.meaning)
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = flower.hiddenMessage,
                        style = MaterialTheme.typography.titleLarge,
                        color = ColdWhite,
                        textAlign = TextAlign.Center
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { inspectedFlower = null },
                    modifier = Modifier.testTag("close_flower_dialog")
                ) {
                    Text("Guardar en mi jardín", color = LuminousBlue)
                }
            }
        )
    }
}
