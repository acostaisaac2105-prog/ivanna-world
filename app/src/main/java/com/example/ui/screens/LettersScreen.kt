package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.domain.model.LetterItem
import com.example.ui.components.CosmicPillBadge
import com.example.ui.components.CosmicSectionHeader
import com.example.ui.components.GlassCard
import com.example.ui.theme.ColdWhite
import com.example.ui.theme.CosmicVoid
import com.example.ui.theme.DeepSapphire
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LuminousBlue
import com.example.ui.theme.SoftIceMuted
import kotlinx.coroutines.delay

private enum class LetterFilter(val label: String) {
    ALL("Todas"),
    FAVORITES("Favoritas"),
    OLDEST("Más antiguas")
}

@Composable
fun LettersScreen(
    letters: List<LetterItem>,
    onToggleFavorite: (LetterItem) -> Unit
) {
    var selectedFilter by remember { mutableStateOf(LetterFilter.ALL) }
    var openingLetter by remember { mutableStateOf<LetterItem?>(null) }

    val filteredLetters = remember(letters, selectedFilter) {
        when (selectedFilter) {
            LetterFilter.ALL -> letters
            LetterFilter.FAVORITES -> letters.filter { it.isFavorite }
            LetterFilter.OLDEST -> letters.reversed()
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            CosmicSectionHeader(
                title = "Cartas para Ivanna",
                subtitle = "Toca un sobre luminoso para abrirlo y leer su mensaje."
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(LetterFilter.entries) { filter ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter },
                        label = { Text(filter.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricBlue.copy(alpha = 0.35f),
                            selectedLabelColor = ColdWhite,
                            containerColor = DeepSapphire.copy(alpha = 0.45f),
                            labelColor = SoftIceMuted
                        )
                    )
                }
            }
        }

        if (filteredLetters.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.MailOutline,
                            contentDescription = null,
                            tint = LuminousBlue,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = if (selectedFilter == LetterFilter.FAVORITES) {
                                "Aún no marcas cartas como favoritas."
                            } else {
                                "Las cartas aparecerán aquí en cuanto Isaac las publique."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = SoftIceMuted
                        )
                    }
                }
            }
        } else {
            items(filteredLetters, key = { it.id }) { letter ->
                EnvelopeLetterCard(
                    letter = letter,
                    onOpen = { openingLetter = letter },
                    onToggleFavorite = { onToggleFavorite(letter) }
                )
            }
        }
    }

    openingLetter?.let { selected ->
        LetterReaderDialog(
            letter = letters.firstOrNull { it.id == selected.id } ?: selected,
            onToggleFavorite = { onToggleFavorite(selected) },
            onDismiss = { openingLetter = null }
        )
    }
}

@Composable
private fun EnvelopeLetterCard(
    letter: LetterItem,
    onOpen: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    GlassCard(
        onClick = onOpen,
        glowHighlighted = letter.isFavorite,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("letter_envelope_${letter.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Custom vector glowing blue envelope seal
            Box(
                modifier = Modifier
                    .size(width = 76.dp, height = 56.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(DeepSapphire.copy(alpha = 0.85f)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val flap = Path().apply {
                        moveTo(0f, 0f)
                        lineTo(w / 2f, h * 0.56f)
                        lineTo(w, 0f)
                    }
                    drawPath(
                        path = flap,
                        color = LuminousBlue.copy(alpha = 0.75f),
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(LuminousBlue, ElectricBlue),
                            center = Offset(w / 2f, h * 0.56f),
                            radius = 12.dp.toPx()
                        ),
                        radius = 7.dp.toPx(),
                        center = Offset(w / 2f, h * 0.56f)
                    )
                }
            }

            Spacer(Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = letter.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = ColdWhite
                )
                Spacer(Modifier.height(4.dp))
                val dateLabel = (letter.publishedAt ?: letter.createdAt).take(10)
                CosmicPillBadge(text = dateLabel)
            }

            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.testTag("letter_fav_${letter.id}")
            ) {
                Icon(
                    imageVector = if (letter.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = "Marcar carta como favorita",
                    tint = if (letter.isFavorite) LuminousBlue else SoftIceMuted
                )
            }
        }
    }
}

@Composable
private fun LetterReaderDialog(
    letter: LetterItem,
    onToggleFavorite: () -> Unit,
    onDismiss: () -> Unit
) {
    var envelopeOpened by remember(letter.id) { mutableStateOf(false) }
    var contentVisible by remember(letter.id) { mutableStateOf(false) }

    LaunchedEffect(letter.id) {
        delay(120)
        envelopeOpened = true
        delay(320)
        contentVisible = true
    }

    val flapLift by animateFloatAsState(
        targetValue = if (envelopeOpened) 1f else 0f,
        animationSpec = tween(360),
        label = "envelope_flap"
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(CosmicVoid.copy(alpha = 0.94f))
                .padding(18.dp),
            contentAlignment = Alignment.Center
        ) {
            GlassCard(
                glowHighlighted = true,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CosmicPillBadge(
                        text = (letter.publishedAt ?: letter.createdAt).take(10),
                        color = LuminousBlue
                    )
                    Row {
                        IconButton(onClick = onToggleFavorite) {
                            Icon(
                                imageVector = if (letter.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = "Favorito",
                                tint = LuminousBlue
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("close_letter_dialog")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Cerrar carta",
                                tint = ColdWhite
                            )
                        }
                    }
                }

                // Animated envelope seal header
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                ) {
                    val w = size.width
                    val midY = size.height * (0.85f - flapLift * 0.65f)
                    drawLine(
                        color = LuminousBlue.copy(alpha = 0.55f),
                        start = Offset(0f, size.height * 0.8f),
                        end = Offset(w / 2f, midY),
                        strokeWidth = 1.5.dp.toPx()
                    )
                    drawLine(
                        color = LuminousBlue.copy(alpha = 0.55f),
                        start = Offset(w, size.height * 0.8f),
                        end = Offset(w / 2f, midY),
                        strokeWidth = 1.5.dp.toPx()
                    )
                }

                AnimatedVisibility(
                    visible = contentVisible,
                    enter = fadeIn(tween(420)) + scaleIn(tween(420), initialScale = 0.96f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                    ) {
                        if (!letter.resolvedCoverUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = letter.resolvedCoverUrl,
                                contentDescription = letter.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp)
                                    .clip(RoundedCornerShape(16.dp))
                            )
                            Spacer(Modifier.height(16.dp))
                        }

                        Text(
                            text = letter.title,
                            style = MaterialTheme.typography.headlineLarge,
                            color = ColdWhite
                        )
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = letter.body,
                            style = MaterialTheme.typography.titleLarge,
                            color = ColdWhite.copy(alpha = 0.94f)
                        )
                        Spacer(Modifier.height(18.dp))
                    }
                }
            }
        }
    }
}
