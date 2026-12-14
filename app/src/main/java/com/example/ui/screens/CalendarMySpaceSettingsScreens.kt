package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalFlorist
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.UserPreferencesModel
import com.example.ui.components.CosmicPillBadge
import com.example.ui.components.CosmicPrimaryButton
import com.example.ui.components.CosmicSecondaryButton
import com.example.ui.components.CosmicSectionHeader
import com.example.ui.components.GlassCard
import com.example.ui.theme.AmberStarlight
import com.example.ui.theme.ColdWhite
import com.example.ui.theme.DeepSapphire
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldAurora
import com.example.ui.theme.LuminousBlue
import com.example.ui.theme.SoftIceMuted
import com.example.ui.viewmodel.UniverseUiState
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun CalendarScreen(uiState: UniverseUiState) {
    val zoneId = remember(uiState.appSettings.timezone) {
        runCatching { ZoneId.of(uiState.appSettings.timezone) }.getOrElse { ZoneId.systemDefault() }
    }
    var currentMonth by remember { mutableStateOf(YearMonth.now(zoneId)) }
    var selectedDate by remember { mutableStateOf(LocalDate.now(zoneId)) }

    val eventsByDate = remember(uiState.specialEvents, zoneId) {
        uiState.specialEvents.groupBy { ev ->
            runCatching { Instant.parse(ev.eventDate).atZone(zoneId).toLocalDate() }
                .getOrElse { LocalDate.now(zoneId) }
        }
    }
    val surprisesByDate = remember(uiState.surprises, zoneId) {
        uiState.surprises.filter { it.unlockAt != null }.groupBy { s ->
            runCatching { Instant.parse(s.unlockAt).atZone(zoneId).toLocalDate() }
                .getOrElse { LocalDate.now(zoneId) }
        }
    }

    val daysInMonth = currentMonth.lengthOfMonth()
    val firstDayOffset = (currentMonth.atDay(1).dayOfWeek.value - 1) // 0=Mon

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            CosmicSectionHeader(
                title = "Calendario especial",
                subtitle = "Zona horaria: ${uiState.appSettings.timezone}"
            )
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { currentMonth = currentMonth.minusMonths(1) }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Mes anterior", tint = ColdWhite)
                    }
                    val monthName = currentMonth.month.getDisplayName(TextStyle.FULL, Locale("es", "ES"))
                        .replaceFirstChar { it.uppercase() }
                    Text(
                        text = "$monthName ${currentMonth.year}",
                        style = MaterialTheme.typography.titleMedium,
                        color = ColdWhite
                    )
                    IconButton(onClick = { currentMonth = currentMonth.plusMonths(1) }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Mes siguiente", tint = ColdWhite)
                    }
                }

                Spacer(Modifier.height(8.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                    listOf("L", "M", "X", "J", "V", "S", "D").forEach { d ->
                        Text(d, style = MaterialTheme.typography.labelSmall, color = SoftIceMuted, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                    }
                }

                Spacer(Modifier.height(6.dp))

                val totalCells = firstDayOffset + daysInMonth
                val rows = (totalCells + 6) / 7
                for (r in 0 until rows) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        for (c in 0 until 7) {
                            val cellIdx = r * 7 + c
                            val dayNum = cellIdx - firstDayOffset + 1
                            if (dayNum in 1..daysInMonth) {
                                val date = currentMonth.atDay(dayNum)
                                val hasEvent = eventsByDate.containsKey(date)
                                val hasSurprise = surprisesByDate.containsKey(date)
                                val isSelected = selectedDate == date
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .padding(2.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                isSelected -> ElectricBlue.copy(alpha = 0.55f)
                                                hasEvent || hasSurprise -> LuminousBlue.copy(alpha = 0.16f)
                                                else -> DeepSapphire.copy(alpha = 0.25f)
                                            }
                                        )
                                        .then(
                                            if (hasEvent || hasSurprise) {
                                                Modifier.border(1.dp, LuminousBlue.copy(alpha = 0.65f), CircleShape)
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .clickable { selectedDate = date },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(dayNum.toString(), style = MaterialTheme.typography.bodyMedium, color = ColdWhite)
                                        if (hasEvent || hasSurprise) {
                                            Box(
                                                modifier = Modifier
                                                    .size(4.dp)
                                                    .clip(CircleShape)
                                                    .background(if (hasSurprise) AmberStarlight else LuminousBlue)
                                            )
                                        }
                                    }
                                }
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        val dayEvents = eventsByDate[selectedDate].orEmpty()
        val daySurprises = surprisesByDate[selectedDate].orEmpty()

        item {
            Text(
                text = "Día seleccionado: $selectedDate",
                style = MaterialTheme.typography.titleMedium,
                color = LuminousBlue
            )
        }

        if (dayEvents.isEmpty() && daySurprises.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "No hay eventos ni sorpresas programadas para esta fecha. Explora los días iluminados.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SoftIceMuted
                    )
                }
            }
        } else {
            items(dayEvents, key = { it.id }) { ev ->
                GlassCard(glowHighlighted = true, modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Event, contentDescription = null, tint = LuminousBlue)
                        Spacer(Modifier.width(8.dp))
                        CosmicPillBadge(text = ev.eventType.uppercase())
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(ev.title, style = MaterialTheme.typography.titleMedium, color = ColdWhite)
                    if (ev.specialMessage.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(ev.specialMessage, style = MaterialTheme.typography.bodyLarge, color = SoftIceMuted)
                    }
                }
            }
            items(daySurprises, key = { it.id }) { s ->
                GlassCard(glowHighlighted = s.isUnlocked, modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CardGiftcard, contentDescription = null, tint = AmberStarlight)
                        Spacer(Modifier.width(8.dp))
                        CosmicPillBadge(
                            text = if (s.isUnlocked) "Desbloqueada" else "Pendiente",
                            color = if (s.isUnlocked) EmeraldAurora else AmberStarlight
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(s.title, style = MaterialTheme.typography.titleMedium, color = ColdWhite)
                }
            }
        }
    }
}

@Composable
fun MySpaceScreen(uiState: UniverseUiState) {
    val favLetters = remember(uiState.letters) { uiState.letters.filter { it.isFavorite } }
    val favMemories = remember(uiState.memories) { uiState.memories.filter { it.isFavorite } }
    val discoveredFlowers = remember(uiState.flowers) { uiState.flowers.filter { it.isDiscovered } }
    val unlockedSurprises = remember(uiState.surprises) { uiState.surprises.filter { it.isUnlocked } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            CosmicSectionHeader(
                title = "Mi espacio",
                subtitle = "Tu rincón personal: favoritos, flores despertadas y sorpresas abiertas."
            )
        }

        item {
            GlassCard(glowHighlighted = true, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    SpaceStatPill("Cartas fav.", favLetters.size.toString())
                    SpaceStatPill("Recuerdos fav.", favMemories.size.toString())
                    SpaceStatPill("Flores", "${discoveredFlowers.size}/${uiState.flowers.size}")
                    SpaceStatPill("Sorpresas", unlockedSurprises.size.toString())
                }
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Favorite, contentDescription = null, tint = LuminousBlue)
                    Spacer(Modifier.width(8.dp))
                    Text("Cartas favoritas (${favLetters.size})", style = MaterialTheme.typography.titleMedium, color = ColdWhite)
                }
                Spacer(Modifier.height(8.dp))
                if (favLetters.isEmpty()) {
                    Text("Marca una carta con el corazón para guardarla aquí.", style = MaterialTheme.typography.bodyMedium, color = SoftIceMuted)
                } else {
                    favLetters.forEach {
                        Text("• ${it.title}", style = MaterialTheme.typography.bodyLarge, color = ColdWhite, modifier = Modifier.padding(vertical = 3.dp))
                    }
                }
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.LocalFlorist, contentDescription = null, tint = EmeraldAurora)
                    Spacer(Modifier.width(8.dp))
                    Text("Flores descubiertas (${discoveredFlowers.size})", style = MaterialTheme.typography.titleMedium, color = ColdWhite)
                }
                Spacer(Modifier.height(8.dp))
                if (discoveredFlowers.isEmpty()) {
                    Text("Visita el Jardín virtual y toca una flor para descubrirla.", style = MaterialTheme.typography.bodyMedium, color = SoftIceMuted)
                } else {
                    discoveredFlowers.forEach {
                        Text("• ${it.name} — ${it.meaning}", style = MaterialTheme.typography.bodyLarge, color = ColdWhite, modifier = Modifier.padding(vertical = 3.dp))
                    }
                }
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CardGiftcard, contentDescription = null, tint = AmberStarlight)
                    Spacer(Modifier.width(8.dp))
                    Text("Sorpresas desbloqueadas (${unlockedSurprises.size})", style = MaterialTheme.typography.titleMedium, color = ColdWhite)
                }
                Spacer(Modifier.height(8.dp))
                if (unlockedSurprises.isEmpty()) {
                    Text("Aquí aparecerán las cápsulas que ya hayas abierto.", style = MaterialTheme.typography.bodyMedium, color = SoftIceMuted)
                } else {
                    unlockedSurprises.forEach {
                        Text("• ${it.title}", style = MaterialTheme.typography.bodyLarge, color = ColdWhite, modifier = Modifier.padding(vertical = 3.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun SpaceStatPill(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.headlineMedium, color = LuminousBlue)
        Text(label, style = MaterialTheme.typography.labelSmall, color = SoftIceMuted)
    }
}

@Composable
fun SettingsScreen(
    uiState: UniverseUiState,
    onUpdatePreferences: (UserPreferencesModel) -> Unit,
    onRefreshSync: () -> Unit,
    onSignOut: () -> Unit
) {
    val prefs = uiState.userPreferences

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            CosmicSectionHeader(
                title = "Configuración",
                subtitle = "Preferencias personales y seguridad de sesión."
            )
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Cuenta conectada", style = MaterialTheme.typography.titleMedium, color = ColdWhite)
                Spacer(Modifier.height(6.dp))
                Text(uiState.session?.email.orEmpty(), style = MaterialTheme.typography.bodyLarge, color = LuminousBlue)
                Spacer(Modifier.height(4.dp))
                CosmicPillBadge(
                    text = if (uiState.session?.isAdmin == true) "Rol: ADMIN (Isaac)" else "Rol: USER (Ivanna)"
                )
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Accesibilidad y rendimiento", style = MaterialTheme.typography.titleMedium, color = ColdWhite)
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Reducir animaciones", style = MaterialTheme.typography.bodyLarge, color = ColdWhite)
                        Text("Optimiza batería y reduce movimiento estelar.", style = MaterialTheme.typography.bodyMedium, color = SoftIceMuted)
                    }
                    Switch(
                        checked = prefs.reduceAnimations,
                        onCheckedChange = { onUpdatePreferences(prefs.copy(reduceAnimations = it)) },
                        colors = SwitchDefaults.colors(checkedThumbColor = ColdWhite, checkedTrackColor = ElectricBlue),
                        modifier = Modifier.testTag("switch_reduce_animations")
                    )
                }

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Reproducción automática", style = MaterialTheme.typography.bodyLarge, color = ColdWhite)
                        Text("Inicia la canción principal al entrar.", style = MaterialTheme.typography.bodyMedium, color = SoftIceMuted)
                    }
                    Switch(
                        checked = prefs.autoPlayMusic,
                        onCheckedChange = { onUpdatePreferences(prefs.copy(autoPlayMusic = it)) },
                        colors = SwitchDefaults.colors(checkedThumbColor = ColdWhite, checkedTrackColor = ElectricBlue)
                    )
                }

                Spacer(Modifier.height(12.dp))

                Text("Volumen preferido", style = MaterialTheme.typography.bodyLarge, color = ColdWhite)
                Slider(
                    value = prefs.musicVolume,
                    onValueChange = { onUpdatePreferences(prefs.copy(musicVolume = it)) },
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(thumbColor = LuminousBlue, activeTrackColor = ElectricBlue)
                )
            }
        }

        item {
            CosmicSecondaryButton(
                text = stringResource(R.string.action_refresh),
                onClick = onRefreshSync,
                icon = Icons.Default.Refresh,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            CosmicPrimaryButton(
                text = stringResource(R.string.action_sign_out),
                onClick = onSignOut,
                icon = Icons.AutoMirrored.Filled.ExitToApp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sign_out_button")
            )
        }
    }
}
