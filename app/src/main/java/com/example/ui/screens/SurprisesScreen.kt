package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.domain.model.SurpriseItem
import com.example.domain.model.SurpriseUnlockType
import com.example.ui.components.CosmicPillBadge
import com.example.ui.components.CosmicPrimaryButton
import com.example.ui.components.CosmicSectionHeader
import com.example.ui.components.CosmicTextField
import com.example.ui.components.GlassCard
import com.example.ui.theme.AmberStarlight
import com.example.ui.theme.ColdWhite
import com.example.ui.theme.DeepSapphire
import com.example.ui.theme.EmeraldAurora
import com.example.ui.theme.LuminousBlue
import com.example.ui.theme.SoftIceMuted
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.Instant

@Composable
fun SurprisesScreen(
    surprises: List<SurpriseItem>,
    riddleFeedback: Map<String, String>,
    isOfflineFallback: Boolean,
    onSubmitRiddle: (String, String) -> Unit
) {
    var openedSurprise by remember { mutableStateOf<SurpriseItem?>(null) }

    // Anchor countdown to server timestamp + monotonic elapsed seconds so changing phone clock cannot cheat
    val baseServerInstant = remember(surprises) {
        surprises.firstOrNull()?.serverTimeIso?.let {
            runCatching { Instant.parse(it) }.getOrNull()
        } ?: Instant.now()
    }
    var elapsedSeconds by remember(surprises) { mutableLongStateOf(0L) }
    LaunchedEffect(surprises) {
        elapsedSeconds = 0L
        while (true) {
            delay(1000L)
            elapsedSeconds += 1L
        }
    }
    val serverNow = remember(baseServerInstant, elapsedSeconds) {
        baseServerInstant.plusSeconds(elapsedSeconds)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            CosmicSectionHeader(
                title = "Sorpresas secretas",
                subtitle = "Cápsulas custodiadas por tiempo oficial del servidor y acertijos."
            )
        }

        if (isOfflineFallback) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Modo sin conexión: las cápsulas secretas solo se verifican y abren con conexión al servidor.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AmberStarlight
                    )
                }
            }
        } else if (surprises.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.CardGiftcard, contentDescription = null, tint = LuminousBlue, modifier = Modifier.size(38.dp))
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Todavía no hay cápsulas preparadas.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SoftIceMuted
                        )
                    }
                }
            }
        } else {
            items(surprises.filter { it.isActive }, key = { it.id }) { surprise ->
                SurpriseCapsuleCard(
                    surprise = surprise,
                    serverNow = serverNow,
                    feedback = riddleFeedback[surprise.id],
                    onSubmitRiddle = { ans -> onSubmitRiddle(surprise.id, ans) },
                    onOpenUnlocked = { openedSurprise = surprise }
                )
            }
        }
    }

    openedSurprise?.let { item ->
        AlertDialog(
            onDismissRequest = { openedSurprise = null },
            containerColor = DeepSapphire,
            titleContentColor = ColdWhite,
            textContentColor = SoftIceMuted,
            title = { Text(item.title, style = MaterialTheme.typography.headlineLarge) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    if (!item.resolvedMediaUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = item.resolvedMediaUrl,
                            contentDescription = item.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                        Spacer(Modifier.height(12.dp))
                    }
                    if (!item.contentText.isNullOrBlank()) {
                        Text(
                            text = item.contentText,
                            style = MaterialTheme.typography.titleLarge,
                            color = ColdWhite
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { openedSurprise = null }) {
                    Text("Cerrar cápsula", color = LuminousBlue)
                }
            }
        )
    }
}

@Composable
private fun SurpriseCapsuleCard(
    surprise: SurpriseItem,
    serverNow: Instant,
    feedback: String?,
    onSubmitRiddle: (String) -> Unit,
    onOpenUnlocked: () -> Unit
) {
    var answerInput by remember(surprise.id) { mutableStateOf("") }
    val unlockInstant = remember(surprise.unlockAt) {
        surprise.unlockAt?.let { runCatching { Instant.parse(it) }.getOrNull() }
    }
    val dateReached = unlockInstant == null || !serverNow.isBefore(unlockInstant)

    GlassCard(
        glowHighlighted = surprise.isUnlocked,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("surprise_card_${surprise.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (surprise.isUnlocked) Icons.Default.LockOpen else Icons.Default.Lock,
                    contentDescription = null,
                    tint = if (surprise.isUnlocked) EmeraldAurora else LuminousBlue
                )
                Spacer(Modifier.width(8.dp))
                CosmicPillBadge(
                    text = surprise.unlockType.label,
                    color = if (surprise.isUnlocked) EmeraldAurora else LuminousBlue
                )
            }
            CosmicPillBadge(
                text = if (surprise.isUnlocked) "Desbloqueada" else "Bloqueada",
                color = if (surprise.isUnlocked) EmeraldAurora else AmberStarlight
            )
        }

        Spacer(Modifier.height(10.dp))

        Text(
            text = surprise.title,
            style = MaterialTheme.typography.titleMedium,
            color = ColdWhite
        )
        if (surprise.description.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = surprise.description,
                style = MaterialTheme.typography.bodyMedium,
                color = SoftIceMuted
            )
        }

        Spacer(Modifier.height(12.dp))

        if (surprise.isUnlocked) {
            CosmicPrimaryButton(
                text = "Abrir sorpresa",
                onClick = onOpenUnlocked,
                icon = Icons.Default.CardGiftcard,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("open_surprise_${surprise.id}")
            )
        } else {
            if ((surprise.unlockType == SurpriseUnlockType.DATE || surprise.unlockType == SurpriseUnlockType.HYBRID) &&
                unlockInstant != null && !dateReached
            ) {
                val remaining = Duration.between(serverNow, unlockInstant)
                val days = remaining.toDays()
                val hours = remaining.toHours() % 24
                val mins = remaining.toMinutes() % 60
                val secs = remaining.seconds % 60
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Schedule, contentDescription = null, tint = AmberStarlight, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Faltan ${days}d ${hours}h ${mins}m ${secs}s",
                        style = MaterialTheme.typography.labelMedium,
                        color = AmberStarlight
                    )
                }
                Spacer(Modifier.height(8.dp))
            }

            if ((surprise.unlockType == SurpriseUnlockType.RIDDLE ||
                    (surprise.unlockType == SurpriseUnlockType.HYBRID && dateReached)) &&
                !surprise.riddleQuestion.isNullOrBlank()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Psychology, contentDescription = null, tint = LuminousBlue, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = surprise.riddleQuestion,
                        style = MaterialTheme.typography.bodyLarge,
                        color = ColdWhite
                    )
                }
                Spacer(Modifier.height(10.dp))
                CosmicTextField(
                    value = answerInput,
                    onValueChange = { answerInput = it },
                    label = "Tu respuesta",
                    placeholder = "Escribe la clave...",
                    modifier = Modifier.testTag("riddle_input_${surprise.id}")
                )
                if (!feedback.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = feedback,
                        style = MaterialTheme.typography.bodyMedium,
                        color = AmberStarlight
                    )
                }
                Spacer(Modifier.height(10.dp))
                CosmicPrimaryButton(
                    text = "Comprobar respuesta",
                    onClick = { onSubmitRiddle(answerInput) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("verify_riddle_${surprise.id}")
                )
            }
        }
    }
}
