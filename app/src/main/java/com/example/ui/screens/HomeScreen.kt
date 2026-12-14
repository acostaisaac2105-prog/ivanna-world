package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.LocalFlorist
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.components.CosmicPillBadge
import com.example.ui.components.GlassCard
import com.example.ui.theme.ColdWhite
import com.example.ui.theme.LuminousBlue
import com.example.ui.theme.SoftIceMuted
import com.example.ui.viewmodel.AppDestination
import com.example.ui.viewmodel.UniverseUiState
import kotlinx.coroutines.delay
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private data class HomePortalItem(
    val destination: AppDestination,
    val title: String,
    val description: String,
    val countLabel: String,
    val icon: ImageVector,
    val testTag: String
)

@Composable
fun HomeScreen(
    uiState: UniverseUiState,
    onNavigate: (AppDestination) -> Unit
) {
    val zoneId = remember(uiState.appSettings.timezone) {
        runCatching { ZoneId.of(uiState.appSettings.timezone) }.getOrElse { ZoneId.systemDefault() }
    }
    var now by remember { mutableStateOf(ZonedDateTime.now(zoneId)) }

    LaunchedEffect(zoneId) {
        while (true) {
            now = ZonedDateTime.now(zoneId)
            delay(15_000L)
        }
    }

    val greeting = when (now.hour) {
        in 5..11 -> "Buenos días, Ivanna"
        in 12..18 -> "Buenas tardes, Ivanna"
        else -> "Buenas noches, Ivanna"
    }
    val dateFormatter = remember {
        DateTimeFormatter.ofPattern("EEEE d 'de' MMMM, yyyy", Locale("es", "ES"))
    }
    val timeFormatter = remember {
        DateTimeFormatter.ofPattern("HH:mm", Locale("es", "ES"))
    }

    val portals = remember(uiState) {
        buildList {
            if (uiState.appSettings.modulesVisibility.letters) {
                add(
                    HomePortalItem(
                        destination = AppDestination.LETTERS,
                        title = "Cartas",
                        description = "Sobres azules escritos especialmente para ti.",
                        countLabel = "${uiState.letters.size} disponibles",
                        icon = Icons.Default.MailOutline,
                        testTag = "portal_letters"
                    )
                )
            }
            if (uiState.appSettings.modulesVisibility.memories) {
                add(
                    HomePortalItem(
                        destination = AppDestination.MEMORIES,
                        title = "Recuerdos",
                        description = "Galería privada de instantes y álbumes.",
                        countLabel = "${uiState.memories.size} fotos",
                        icon = Icons.Default.PhotoLibrary,
                        testTag = "portal_memories"
                    )
                )
            }
            if (uiState.appSettings.modulesVisibility.garden) {
                val discovered = uiState.flowers.count { it.isDiscovered }
                add(
                    HomePortalItem(
                        destination = AppDestination.GARDEN,
                        title = "Jardín virtual",
                        description = "Flores azules bioluminiscentes con mensajes ocultos.",
                        countLabel = "$discovered / ${uiState.flowers.size} descubiertas",
                        icon = Icons.Default.LocalFlorist,
                        testTag = "portal_garden"
                    )
                )
            }
            if (uiState.appSettings.modulesVisibility.surprises) {
                val unlocked = uiState.surprises.count { it.isUnlocked }
                add(
                    HomePortalItem(
                        destination = AppDestination.SURPRISES,
                        title = "Sorpresas",
                        description = "Cápsulas secretas por fecha o acertijo.",
                        countLabel = "$unlocked / ${uiState.surprises.size} abiertas",
                        icon = Icons.Default.CardGiftcard,
                        testTag = "portal_surprises"
                    )
                )
            }
            if (uiState.appSettings.modulesVisibility.music) {
                add(
                    HomePortalItem(
                        destination = AppDestination.MUSIC,
                        title = "Música",
                        description = "Banda sonora seleccionada para tu universo.",
                        countLabel = "${uiState.tracks.size} canciones",
                        icon = Icons.Default.MusicNote,
                        testTag = "portal_music"
                    )
                )
            }
        }
    }

    var revealed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { revealed = true }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = now.format(dateFormatter).replaceFirstChar { it.uppercase() },
                        style = MaterialTheme.typography.bodyMedium,
                        color = SoftIceMuted
                    )
                    CosmicPillBadge(
                        text = now.format(timeFormatter),
                        color = LuminousBlue
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = greeting,
                    style = MaterialTheme.typography.displayMedium,
                    color = ColdWhite
                )
            }
        }

        item {
            GlassCard(
                glowHighlighted = true,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = LuminousBlue,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "MENSAJE DEL DÍA",
                        style = MaterialTheme.typography.labelMedium,
                        color = LuminousBlue
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = uiState.appSettings.dailyMessage,
                    style = MaterialTheme.typography.titleLarge,
                    color = ColdWhite
                )
            }
        }

        itemsIndexed(portals, key = { _, item -> item.destination.route }) { index, portal ->
            AnimatedVisibility(
                visible = revealed,
                enter = fadeIn(tween(300, delayMillis = index * 55)) +
                    slideInVertically(tween(300, delayMillis = index * 55)) { it / 6 }
            ) {
                GlassCard(
                    onClick = { onNavigate(portal.destination) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(portal.testTag)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GlassCard(
                            contentPadding = PaddingValues(12.dp),
                            glowHighlighted = true
                        ) {
                            Icon(
                                imageVector = portal.icon,
                                contentDescription = portal.title,
                                tint = LuminousBlue,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = portal.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = ColdWhite
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = portal.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = SoftIceMuted
                            )
                            Spacer(Modifier.height(8.dp))
                            CosmicPillBadge(text = portal.countLabel)
                        }
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = LuminousBlue.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }
    }
}
