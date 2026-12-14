package com.example.ui.screens.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppSettingsModel
import com.example.ui.components.CosmicPillBadge
import com.example.ui.components.CosmicPrimaryButton
import com.example.ui.components.CosmicSecondaryButton
import com.example.ui.components.CosmicSectionHeader
import com.example.ui.components.CosmicTextField
import com.example.ui.components.GlassCard
import com.example.ui.theme.AmberStarlight
import com.example.ui.theme.ColdWhite
import com.example.ui.theme.CrimsonNebula
import com.example.ui.theme.DeepSapphire
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldAurora
import com.example.ui.theme.LuminousBlue
import com.example.ui.theme.SoftIceMuted
import com.example.ui.viewmodel.IvannaViewModel
import com.example.ui.viewmodel.UniverseUiState

private enum class AdminTab(val label: String) {
    DASHBOARD("Dashboard"),
    LETTERS("Cartas"),
    MEMORIES("Recuerdos"),
    GARDEN("Jardín"),
    SURPRISES("Sorpresas"),
    MUSIC("Música"),
    CALENDAR("Calendario"),
    CUSTOMIZE("Personalización"),
    USERS("Usuarios")
}

@Composable
fun AdminPanelScreen(
    uiState: UniverseUiState,
    viewModel: IvannaViewModel
) {
    if (uiState.session?.isAdmin != true || uiState.isOfflineFallback) {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            Text(
                text = "Acceso restringido",
                style = MaterialTheme.typography.headlineMedium,
                color = CrimsonNebula
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "El panel de administración requiere sesión verificada como ADMIN y conexión activa con el servidor.",
                style = MaterialTheme.typography.bodyMedium,
                color = SoftIceMuted
            )
        }
        return
    }

    var activeTab by remember { mutableStateOf(AdminTab.DASHBOARD) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 10.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 18.dp)) {
            CosmicSectionHeader(
                title = "Panel de Isaac",
                subtitle = "Control creativo y administrativo en tiempo real.",
                trailing = {
                    IconButton(onClick = { viewModel.refreshAdminData() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Actualizar métricas", tint = LuminousBlue)
                    }
                }
            )
            if (uiState.isAdminBusy) {
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    color = LuminousBlue,
                    trackColor = DeepSapphire,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        LazyRow(
            contentPadding = PaddingValues(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(AdminTab.entries) { tab ->
                FilterChip(
                    selected = activeTab == tab,
                    onClick = { activeTab = tab },
                    label = { Text(tab.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricBlue.copy(alpha = 0.42f),
                        selectedLabelColor = ColdWhite,
                        containerColor = DeepSapphire.copy(alpha = 0.5f),
                        labelColor = SoftIceMuted
                    ),
                    modifier = Modifier.testTag("admin_tab_${tab.name.lowercase()}")
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        when (activeTab) {
            AdminTab.DASHBOARD -> AdminDashboardTab(uiState)
            AdminTab.LETTERS -> AdminLettersTab(uiState, viewModel)
            AdminTab.MEMORIES -> AdminMemoriesTab(uiState, viewModel)
            AdminTab.GARDEN -> AdminGardenTab(uiState, viewModel)
            AdminTab.SURPRISES -> AdminSurprisesTab(uiState, viewModel)
            AdminTab.MUSIC -> AdminMusicTab(uiState, viewModel)
            AdminTab.CALENDAR -> AdminCalendarTab(uiState, viewModel)
            AdminTab.CUSTOMIZE -> AdminCustomizationTab(uiState.appSettings) { viewModel.adminSaveAppSettings(it) }
            AdminTab.USERS -> AdminUsersTab(uiState, viewModel)
        }
    }
}

@Composable
private fun AdminDashboardTab(uiState: UniverseUiState) {
    val s = uiState.adminStats
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassCard(glowHighlighted = true, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = LuminousBlue)
                    Spacer(Modifier.width(8.dp))
                    Text("Estadísticas del universo", style = MaterialTheme.typography.titleMedium, color = ColdWhite)
                }
                Spacer(Modifier.height(12.dp))
                AdminStatRow("Total de cartas", "${s.totalLetters}", "Publicadas: ${s.publishedLetters} • Programadas: ${s.scheduledLetters}")
                AdminStatRow("Recuerdos y álbumes", "${s.totalMemories}", "En ${s.totalAlbums} álbumes")
                AdminStatRow("Sorpresas secretas", "${s.totalSurprises}", "Desbloqueadas: ${s.unlockedSurprises}")
                AdminStatRow("Jardín y música", "${s.activeFlowers} flores", "${s.totalTracks} canciones disponibles")
            }
        }

        item {
            Text("Actividad reciente", style = MaterialTheme.typography.titleMedium, color = LuminousBlue)
        }

        if (uiState.activityLogs.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Aún no hay registros de actividad.", style = MaterialTheme.typography.bodyMedium, color = SoftIceMuted)
                }
            }
        } else {
            items(uiState.activityLogs, key = { it.id }) { log ->
                GlassCard(contentPadding = PaddingValues(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(log.action, style = MaterialTheme.typography.titleSmall, color = ColdWhite)
                        Text(log.createdAt.take(16).replace("T", " "), style = MaterialTheme.typography.labelSmall, color = LuminousBlue)
                    }
                    if (log.entityType.isNotBlank()) {
                        Text("${log.entityType} ${log.entityId.orEmpty()}", style = MaterialTheme.typography.bodyMedium, color = SoftIceMuted)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminStatRow(label: String, main: String, sub: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge, color = ColdWhite)
            Text(sub, style = MaterialTheme.typography.bodyMedium, color = SoftIceMuted)
        }
        CosmicPillBadge(text = main)
    }
}

@Composable
private fun AdminCustomizationTab(
    current: AppSettingsModel,
    onSave: (AppSettingsModel) -> Unit
) {
    var title by remember(current) { mutableStateOf(current.appTitle) }
    var subtitle by remember(current) { mutableStateOf(current.welcomeSubtitle) }
    var dailyMsg by remember(current) { mutableStateOf(current.dailyMessage) }
    var accentHex by remember(current) { mutableStateOf(current.themeAccentHex) }
    var starIntensity by remember(current) { mutableFloatStateOf(current.starIntensity) }
    var timezone by remember(current) { mutableStateOf(current.timezone) }
    var mods by remember(current) { mutableStateOf(current.modulesVisibility) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Identidad y textos", style = MaterialTheme.typography.titleMedium, color = ColdWhite)
                Spacer(Modifier.height(10.dp))
                CosmicTextField(value = title, onValueChange = { title = it }, label = "Nombre de la app")
                Spacer(Modifier.height(10.dp))
                CosmicTextField(value = subtitle, onValueChange = { subtitle = it }, label = "Subtítulo de bienvenida")
                Spacer(Modifier.height(10.dp))
                CosmicTextField(
                    value = dailyMsg,
                    onValueChange = { dailyMsg = it },
                    label = "Mensaje del día (Home)",
                    singleLine = false,
                    minLines = 3
                )
                Spacer(Modifier.height(10.dp))
                CosmicTextField(value = timezone, onValueChange = { timezone = it }, label = "Zona horaria (IANA, ej. America/Mexico_City)")
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Atmósfera y color de acento", style = MaterialTheme.typography.titleMedium, color = ColdWhite)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("#2563EB" to "Eléctrico", "#38BDF8" to "Cian", "#1D4ED8" to "Zafiro", "#6366F1" to "Índigo").forEach { (hex, name) ->
                        FilterChip(
                            selected = accentHex.equals(hex, ignoreCase = true),
                            onClick = { accentHex = hex },
                            label = { Text(name) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricBlue.copy(alpha = 0.4f),
                                selectedLabelColor = ColdWhite
                            )
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("Intensidad de estrellas (${"%.1f".format(starIntensity)}x)", style = MaterialTheme.typography.bodyMedium, color = SoftIceMuted)
                Slider(
                    value = starIntensity,
                    onValueChange = { starIntensity = it },
                    valueRange = 0.3f..1.8f,
                    colors = SliderDefaults.colors(thumbColor = LuminousBlue, activeTrackColor = ElectricBlue)
                )
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Visibilidad de módulos para Ivanna", style = MaterialTheme.typography.titleMedium, color = ColdWhite)
                Spacer(Modifier.height(8.dp))
                ModuleToggleRow("Cartas", mods.letters) { mods = mods.copy(letters = it) }
                ModuleToggleRow("Recuerdos", mods.memories) { mods = mods.copy(memories = it) }
                ModuleToggleRow("Jardín virtual", mods.garden) { mods = mods.copy(garden = it) }
                ModuleToggleRow("Sorpresas", mods.surprises) { mods = mods.copy(surprises = it) }
                ModuleToggleRow("Música", mods.music) { mods = mods.copy(music = it) }
                ModuleToggleRow("Calendario", mods.calendar) { mods = mods.copy(calendar = it) }
            }
        }

        item {
            CosmicPrimaryButton(
                text = "Publicar personalización",
                onClick = {
                    onSave(
                        current.copy(
                            appTitle = title,
                            welcomeSubtitle = subtitle,
                            dailyMessage = dailyMsg,
                            themeAccentHex = accentHex,
                            starIntensity = starIntensity,
                            timezone = timezone,
                            modulesVisibility = mods
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun ModuleToggleRow(name: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(name, style = MaterialTheme.typography.bodyLarge, color = ColdWhite)
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedThumbColor = ColdWhite, checkedTrackColor = ElectricBlue)
        )
    }
}

@Composable
private fun AdminUsersTab(uiState: UniverseUiState, viewModel: IvannaViewModel) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(uiState.managedUsers, key = { it.userId }) { user ->
            val isSuspended = user.status.equals("suspended", ignoreCase = true)
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(user.displayName, style = MaterialTheme.typography.titleMedium, color = ColdWhite)
                        Text(user.email, style = MaterialTheme.typography.bodyMedium, color = SoftIceMuted)
                    }
                    CosmicPillBadge(
                        text = "${user.role.name} • ${user.status}",
                        color = if (isSuspended) CrimsonNebula else EmeraldAurora
                    )
                }
                if (!user.lastActiveAt.isNullOrBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text("Último acceso: ${user.lastActiveAt.take(16).replace("T", " ")}", style = MaterialTheme.typography.labelSmall, color = SoftIceMuted)
                }
                if (user.userId != uiState.session?.userId) {
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CosmicSecondaryButton(
                            text = if (isSuspended) "Reactivar" else "Suspender",
                            icon = if (isSuspended) Icons.Default.CheckCircle else Icons.Default.Block,
                            onClick = {
                                viewModel.adminUpdateUserStatus(
                                    user.userId,
                                    if (isSuspended) "active" else "suspended",
                                    revokeSessions = !isSuspended
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                        CosmicSecondaryButton(
                            text = "Revocar sesión",
                            onClick = { viewModel.adminUpdateUserStatus(user.userId, user.status, revokeSessions = true) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}
