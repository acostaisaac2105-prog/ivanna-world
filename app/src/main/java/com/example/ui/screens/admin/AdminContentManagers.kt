package com.example.ui.screens.admin

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import com.example.domain.model.LetterStatus
import com.example.domain.model.SurpriseUnlockType
import com.example.ui.components.CosmicPillBadge
import com.example.ui.components.CosmicPrimaryButton
import com.example.ui.components.CosmicSecondaryButton
import com.example.ui.components.CosmicTextField
import com.example.ui.components.FlowerSpecies
import com.example.ui.components.GlassCard
import com.example.ui.theme.ColdWhite
import com.example.ui.theme.CrimsonNebula
import com.example.ui.theme.DeepSapphire
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldAurora
import com.example.ui.theme.LuminousBlue
import com.example.ui.theme.SoftIceMuted
import com.example.ui.viewmodel.IvannaViewModel
import com.example.ui.viewmodel.UniverseUiState
import java.time.Instant
import java.time.LocalDate

@Composable
fun AdminLettersTab(uiState: UniverseUiState, viewModel: IvannaViewModel) {
    var editingId by remember { mutableStateOf<String?>(null) }
    var existingCoverPath by remember { mutableStateOf<String?>(null) }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var status by remember { mutableStateOf(LetterStatus.PUBLISHED) }
    var publishedAt by remember { mutableStateOf(Instant.now().toString()) }
    var pickedCoverUri by remember { mutableStateOf<Uri?>(null) }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        pickedCoverUri = uri
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassCard(glowHighlighted = true, modifier = Modifier.fillMaxWidth()) {
                Text(if (editingId == null) "Nueva carta" else "Editando carta", style = MaterialTheme.typography.titleMedium, color = ColdWhite)
                Spacer(Modifier.height(10.dp))
                CosmicTextField(value = title, onValueChange = { title = it }, label = "Título de la carta")
                Spacer(Modifier.height(10.dp))
                CosmicTextField(value = body, onValueChange = { body = it }, label = "Contenido", singleLine = false, minLines = 4)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LetterStatus.entries.forEach { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st },
                            label = { Text(st.label) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ElectricBlue.copy(alpha = 0.4f), selectedLabelColor = ColdWhite)
                        )
                    }
                }
                if (status == LetterStatus.SCHEDULED) {
                    Spacer(Modifier.height(8.dp))
                    CosmicTextField(
                        value = publishedAt,
                        onValueChange = { publishedAt = it },
                        label = "Fecha publicación ISO-8601 (UTC)",
                        placeholder = "2026-12-24T06:00:00Z"
                    )
                }
                Spacer(Modifier.height(10.dp))
                CosmicSecondaryButton(
                    text = if (pickedCoverUri != null) "Portada WebP lista" else "Adjuntar imagen de portada",
                    icon = Icons.Default.AddPhotoAlternate,
                    onClick = { imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CosmicPrimaryButton(
                        text = if (editingId == null) "Guardar carta" else "Actualizar",
                        enabled = title.isNotBlank() && body.isNotBlank(),
                        onClick = {
                            val pubIso = when (status) {
                                LetterStatus.DRAFT -> null
                                LetterStatus.PUBLISHED -> Instant.now().toString()
                                LetterStatus.SCHEDULED -> publishedAt.trim()
                            }
                            viewModel.adminSaveLetter(editingId, title, body, status, pubIso, pickedCoverUri, existingCoverPath)
                            editingId = null; existingCoverPath = null; title = ""; body = ""; pickedCoverUri = null
                        },
                        modifier = Modifier.weight(1f)
                    )
                    if (editingId != null) {
                        CosmicSecondaryButton(
                            text = "Cancelar",
                            onClick = { editingId = null; existingCoverPath = null; title = ""; body = ""; pickedCoverUri = null }
                        )
                    }
                }
            }
        }

        items(uiState.letters, key = { it.id }) { letter ->
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(letter.title, style = MaterialTheme.typography.titleMedium, color = ColdWhite)
                        Spacer(Modifier.height(4.dp))
                        CosmicPillBadge(text = letter.status.label)
                    }
                    Row {
                        IconButton(onClick = {
                            editingId = letter.id
                            existingCoverPath = letter.coverImagePath
                            title = letter.title
                            body = letter.body
                            status = letter.status
                            publishedAt = letter.publishedAt ?: Instant.now().toString()
                        }) {
                            Icon(Icons.Default.Edit, contentDescription = "Editar", tint = LuminousBlue)
                        }
                        IconButton(onClick = { viewModel.adminDeleteLetter(letter.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Eliminar", tint = CrimsonNebula)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminMemoriesTab(uiState: UniverseUiState, viewModel: IvannaViewModel) {
    var albumTitle by remember { mutableStateOf("") }
    var albumCategory by remember { mutableStateOf("Nosotros") }
    var selectedAlbumId by remember { mutableStateOf<String?>(null) }
    var memTitle by remember { mutableStateOf("") }
    var memDesc by remember { mutableStateOf("") }
    var memDate by remember { mutableStateOf(LocalDate.now().toString()) }
    var memCategory by remember { mutableStateOf("Momento") }
    var pickedUris by remember { mutableStateOf<List<Uri>>(emptyList()) }

    val multiPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(10)) { uris ->
        pickedUris = uris
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Crear álbum", style = MaterialTheme.typography.titleMedium, color = ColdWhite)
                Spacer(Modifier.height(8.dp))
                CosmicTextField(value = albumTitle, onValueChange = { albumTitle = it }, label = "Nombre del álbum")
                Spacer(Modifier.height(8.dp))
                CosmicTextField(value = albumCategory, onValueChange = { albumCategory = it }, label = "Categoría")
                Spacer(Modifier.height(10.dp))
                CosmicPrimaryButton(
                    text = "Crear álbum",
                    enabled = albumTitle.isNotBlank(),
                    onClick = {
                        viewModel.adminCreateAlbum(albumTitle, "", albumCategory)
                        albumTitle = ""
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item {
            GlassCard(glowHighlighted = true, modifier = Modifier.fillMaxWidth()) {
                Text("Subir fotografías (compresión WebP automática)", style = MaterialTheme.typography.titleMedium, color = ColdWhite)
                Spacer(Modifier.height(8.dp))
                if (uiState.albums.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(uiState.albums, key = { it.id }) { al ->
                            FilterChip(
                                selected = selectedAlbumId == al.id,
                                onClick = { selectedAlbumId = if (selectedAlbumId == al.id) null else al.id },
                                label = { Text(al.title) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ElectricBlue.copy(alpha = 0.4f), selectedLabelColor = ColdWhite)
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                CosmicTextField(value = memTitle, onValueChange = { memTitle = it }, label = "Título")
                Spacer(Modifier.height(8.dp))
                CosmicTextField(value = memDesc, onValueChange = { memDesc = it }, label = "Descripción", singleLine = false)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CosmicTextField(value = memDate, onValueChange = { memDate = it }, label = "Fecha (YYYY-MM-DD)", modifier = Modifier.weight(1f))
                    CosmicTextField(value = memCategory, onValueChange = { memCategory = it }, label = "Categoría", modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(10.dp))
                CosmicSecondaryButton(
                    text = if (pickedUris.isEmpty()) "Seleccionar fotos desde Android" else "${pickedUris.size} foto(s) seleccionadas",
                    icon = Icons.Default.AddPhotoAlternate,
                    onClick = { multiPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                CosmicPrimaryButton(
                    text = "Subir recuerdos",
                    enabled = memTitle.isNotBlank() && pickedUris.isNotEmpty(),
                    onClick = {
                        viewModel.adminUploadMemories(selectedAlbumId, memTitle, memDesc, memDate, memCategory, pickedUris)
                        memTitle = ""; memDesc = ""; pickedUris = emptyList()
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        items(uiState.memories, key = { it.id }) { mem ->
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(mem.title, style = MaterialTheme.typography.titleMedium, color = ColdWhite)
                        Text("${mem.memoryDate} • ${mem.category}", style = MaterialTheme.typography.bodyMedium, color = SoftIceMuted)
                    }
                    IconButton(onClick = { viewModel.adminDeleteMemory(mem.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Eliminar recuerdo", tint = CrimsonNebula)
                    }
                }
            }
        }
    }
}

@Composable
fun AdminGardenTab(uiState: UniverseUiState, viewModel: IvannaViewModel) {
    var editingId by remember { mutableStateOf<String?>(null) }
    var name by remember { mutableStateOf("") }
    var species by remember { mutableStateOf(FlowerSpecies.LOTO_ESTELAR) }
    var meaning by remember { mutableStateOf("") }
    var hiddenMsg by remember { mutableStateOf("") }
    var isActive by remember { mutableStateOf(true) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassCard(glowHighlighted = true, modifier = Modifier.fillMaxWidth()) {
                Text(if (editingId == null) "Nueva flor bioluminiscente" else "Editando flor", style = MaterialTheme.typography.titleMedium, color = ColdWhite)
                Spacer(Modifier.height(8.dp))
                CosmicTextField(value = name, onValueChange = { name = it }, label = "Nombre de la flor")
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(FlowerSpecies.entries) { sp ->
                        FilterChip(
                            selected = species == sp,
                            onClick = { species = sp },
                            label = { Text(sp.displayLabel) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ElectricBlue.copy(alpha = 0.4f), selectedLabelColor = ColdWhite)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                CosmicTextField(value = meaning, onValueChange = { meaning = it }, label = "Significado")
                Spacer(Modifier.height(8.dp))
                CosmicTextField(value = hiddenMsg, onValueChange = { hiddenMsg = it }, label = "Mensaje oculto", singleLine = false, minLines = 3)
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Visible en el jardín", style = MaterialTheme.typography.bodyLarge, color = ColdWhite)
                    Switch(checked = isActive, onCheckedChange = { isActive = it }, colors = SwitchDefaults.colors(checkedThumbColor = ColdWhite, checkedTrackColor = ElectricBlue))
                }
                Spacer(Modifier.height(10.dp))
                CosmicPrimaryButton(
                    text = if (editingId == null) "Crear flor" else "Actualizar flor",
                    enabled = name.isNotBlank() && hiddenMsg.isNotBlank(),
                    onClick = {
                        viewModel.adminSaveFlower(editingId, name, species.key, meaning, hiddenMsg, isActive, uiState.flowers.size + 1)
                        editingId = null; name = ""; meaning = ""; hiddenMsg = ""; isActive = true
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        items(uiState.flowers, key = { it.id }) { fl ->
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(fl.name, style = MaterialTheme.typography.titleMedium, color = ColdWhite)
                        Text(fl.meaning, style = MaterialTheme.typography.bodyMedium, color = SoftIceMuted)
                        Spacer(Modifier.height(4.dp))
                        CosmicPillBadge(text = if (fl.isActive) "Activa" else "Inactiva", color = if (fl.isActive) EmeraldAurora else CrimsonNebula)
                    }
                    Row {
                        IconButton(onClick = {
                            editingId = fl.id
                            name = fl.name
                            species = FlowerSpecies.fromKey(fl.speciesKey)
                            meaning = fl.meaning
                            hiddenMsg = fl.hiddenMessage
                            isActive = fl.isActive
                        }) { Icon(Icons.Default.Edit, contentDescription = "Editar", tint = LuminousBlue) }
                        IconButton(onClick = { viewModel.adminDeleteFlower(fl.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Eliminar", tint = CrimsonNebula)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminSurprisesTab(uiState: UniverseUiState, viewModel: IvannaViewModel) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var unlockType by remember { mutableStateOf(SurpriseUnlockType.DATE) }
    var unlockAt by remember { mutableStateOf(Instant.now().plusSeconds(86400).toString()) }
    var riddleQuestion by remember { mutableStateOf("") }
    var riddleAnswer by remember { mutableStateOf("") }
    var contentText by remember { mutableStateOf("") }
    var mediaUri by remember { mutableStateOf<Uri?>(null) }

    val mediaPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        mediaUri = uri
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassCard(glowHighlighted = true, modifier = Modifier.fillMaxWidth()) {
                Text("Crear cápsula secreta", style = MaterialTheme.typography.titleMedium, color = ColdWhite)
                Spacer(Modifier.height(8.dp))
                CosmicTextField(value = title, onValueChange = { title = it }, label = "Título de la sorpresa")
                Spacer(Modifier.height(8.dp))
                CosmicTextField(value = description, onValueChange = { description = it }, label = "Descripción visible")
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(SurpriseUnlockType.entries) { t ->
                        FilterChip(
                            selected = unlockType == t,
                            onClick = { unlockType = t },
                            label = { Text(t.label) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ElectricBlue.copy(alpha = 0.4f), selectedLabelColor = ColdWhite)
                        )
                    }
                }
                if (unlockType == SurpriseUnlockType.DATE || unlockType == SurpriseUnlockType.HYBRID) {
                    Spacer(Modifier.height(8.dp))
                    CosmicTextField(value = unlockAt, onValueChange = { unlockAt = it }, label = "Fecha desbloqueo ISO-8601 (UTC)")
                }
                if (unlockType == SurpriseUnlockType.RIDDLE || unlockType == SurpriseUnlockType.HYBRID) {
                    Spacer(Modifier.height(8.dp))
                    CosmicTextField(value = riddleQuestion, onValueChange = { riddleQuestion = it }, label = "Pregunta o acertijo")
                    Spacer(Modifier.height(8.dp))
                    CosmicTextField(value = riddleAnswer, onValueChange = { riddleAnswer = it }, label = "Respuesta correcta (se cifra en servidor)")
                }
                Spacer(Modifier.height(8.dp))
                CosmicTextField(value = contentText, onValueChange = { contentText = it }, label = "Mensaje secreto al desbloquear", singleLine = false, minLines = 3)
                Spacer(Modifier.height(8.dp))
                CosmicSecondaryButton(
                    text = if (mediaUri != null) "Imagen adjunta lista" else "Adjuntar foto sorpresa (opcional)",
                    icon = Icons.Default.AddPhotoAlternate,
                    onClick = { mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                CosmicPrimaryButton(
                    text = "Guardar sorpresa",
                    enabled = title.isNotBlank() && (contentText.isNotBlank() || mediaUri != null),
                    onClick = {
                        viewModel.adminSaveSurprise(
                            id = null,
                            title = title,
                            description = description,
                            unlockType = unlockType,
                            unlockAt = if (unlockType != SurpriseUnlockType.RIDDLE) unlockAt else null,
                            riddleQuestion = if (unlockType != SurpriseUnlockType.DATE) riddleQuestion else null,
                            riddlePlainAnswer = if (unlockType != SurpriseUnlockType.DATE) riddleAnswer else null,
                            contentType = if (mediaUri != null) "photo" else "text",
                            contentText = contentText,
                            mediaUri = mediaUri,
                            existingMediaPath = null,
                            isActive = true
                        )
                        title = ""; description = ""; riddleQuestion = ""; riddleAnswer = ""; contentText = ""; mediaUri = null
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        items(uiState.surprises, key = { it.id }) { s ->
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(s.title, style = MaterialTheme.typography.titleMedium, color = ColdWhite)
                        Spacer(Modifier.height(4.dp))
                        CosmicPillBadge(text = "${s.unlockType.label} • ${if (s.isUnlocked) "Abierta" else "Cerrada"}")
                    }
                    IconButton(onClick = { viewModel.adminDeleteSurprise(s.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Eliminar", tint = CrimsonNebula)
                    }
                }
            }
        }
    }
}

@Composable
fun AdminMusicTab(uiState: UniverseUiState, viewModel: IvannaViewModel) {
    var playlistTitle by remember { mutableStateOf("") }
    var trackTitle by remember { mutableStateOf("") }
    var artist by remember { mutableStateOf("Para Ivanna") }
    var externalUrl by remember { mutableStateOf("") }
    var selectedPlaylistId by remember { mutableStateOf<String?>(null) }
    var isFeatured by remember { mutableStateOf(false) }
    var audioUri by remember { mutableStateOf<Uri?>(null) }
    var coverUri by remember { mutableStateOf<Uri?>(null) }

    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        audioUri = uri
    }
    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        coverUri = uri
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Crear lista de reproducción", style = MaterialTheme.typography.titleMedium, color = ColdWhite)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CosmicTextField(value = playlistTitle, onValueChange = { playlistTitle = it }, label = "Nombre de lista", modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(8.dp))
                    CosmicPrimaryButton(
                        text = "Crear",
                        enabled = playlistTitle.isNotBlank(),
                        onClick = { viewModel.adminCreatePlaylist(playlistTitle, ""); playlistTitle = "" }
                    )
                }
            }
        }

        item {
            GlassCard(glowHighlighted = true, modifier = Modifier.fillMaxWidth()) {
                Text("Añadir pista musical (MP3, WAV, M4A o enlace autorizado)", style = MaterialTheme.typography.titleMedium, color = ColdWhite)
                Spacer(Modifier.height(8.dp))
                if (uiState.playlists.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(uiState.playlists, key = { it.id }) { pl ->
                            FilterChip(
                                selected = selectedPlaylistId == pl.id,
                                onClick = { selectedPlaylistId = if (selectedPlaylistId == pl.id) null else pl.id },
                                label = { Text(pl.title) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ElectricBlue.copy(alpha = 0.4f), selectedLabelColor = ColdWhite)
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                CosmicTextField(value = trackTitle, onValueChange = { trackTitle = it }, label = "Título de la canción")
                Spacer(Modifier.height(8.dp))
                CosmicTextField(value = artist, onValueChange = { artist = it }, label = "Artista / Dedicatoria")
                Spacer(Modifier.height(8.dp))
                CosmicSecondaryButton(
                    text = if (audioUri != null) "Audio seleccionado listo" else "Subir archivo MP3 / WAV / M4A",
                    icon = Icons.Default.AudioFile,
                    onClick = { audioPicker.launch(arrayOf("audio/mpeg", "audio/wav", "audio/mp4", "audio/*")) },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                CosmicTextField(value = externalUrl, onValueChange = { externalUrl = it }, label = "O enlace directo autorizado (HTTPS)")
                Spacer(Modifier.height(8.dp))
                CosmicSecondaryButton(
                    text = if (coverUri != null) "Portada seleccionada" else "Subir portada (opcional)",
                    icon = Icons.Default.AddPhotoAlternate,
                    onClick = { coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Canción principal del universo", style = MaterialTheme.typography.bodyLarge, color = ColdWhite)
                    Switch(checked = isFeatured, onCheckedChange = { isFeatured = it }, colors = SwitchDefaults.colors(checkedThumbColor = ColdWhite, checkedTrackColor = ElectricBlue))
                }
                Spacer(Modifier.height(10.dp))
                CosmicPrimaryButton(
                    text = "Guardar canción",
                    enabled = trackTitle.isNotBlank() && (audioUri != null || externalUrl.isNotBlank()),
                    onClick = {
                        viewModel.adminSaveTrack(null, selectedPlaylistId, trackTitle, artist, audioUri, externalUrl, coverUri, isFeatured)
                        trackTitle = ""; externalUrl = ""; audioUri = null; coverUri = null; isFeatured = false
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        items(uiState.tracks, key = { it.id }) { tr ->
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tr.title, style = MaterialTheme.typography.titleMedium, color = ColdWhite)
                        Text(tr.artist, style = MaterialTheme.typography.bodyMedium, color = SoftIceMuted)
                    }
                    IconButton(onClick = { viewModel.adminDeleteTrack(tr.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Eliminar pista", tint = CrimsonNebula)
                    }
                }
            }
        }
    }
}

@Composable
fun AdminCalendarTab(uiState: UniverseUiState, viewModel: IvannaViewModel) {
    var title by remember { mutableStateOf("") }
    var dateIso by remember { mutableStateOf("${LocalDate.now()}T18:00:00Z") }
    var type by remember { mutableStateOf("aniversario") }
    var message by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassCard(glowHighlighted = true, modifier = Modifier.fillMaxWidth()) {
                Text("Añadir fecha especial", style = MaterialTheme.typography.titleMedium, color = ColdWhite)
                Spacer(Modifier.height(8.dp))
                CosmicTextField(value = title, onValueChange = { title = it }, label = "Título del evento")
                Spacer(Modifier.height(8.dp))
                CosmicTextField(value = dateIso, onValueChange = { dateIso = it }, label = "Fecha ISO-8601 (UTC)")
                Spacer(Modifier.height(8.dp))
                CosmicTextField(value = type, onValueChange = { type = it }, label = "Tipo (ej. aniversario, cita)")
                Spacer(Modifier.height(8.dp))
                CosmicTextField(value = message, onValueChange = { message = it }, label = "Mensaje especial", singleLine = false, minLines = 2)
                Spacer(Modifier.height(10.dp))
                CosmicPrimaryButton(
                    text = "Guardar evento",
                    enabled = title.isNotBlank(),
                    onClick = {
                        viewModel.adminCreateEvent(title, "", dateIso, type, message)
                        title = ""; message = ""
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        items(uiState.specialEvents, key = { it.id }) { ev ->
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(ev.title, style = MaterialTheme.typography.titleMedium, color = ColdWhite)
                        Text(ev.eventDate.take(10), style = MaterialTheme.typography.bodyMedium, color = SoftIceMuted)
                    }
                    IconButton(onClick = { viewModel.adminDeleteEvent(ev.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Eliminar evento", tint = CrimsonNebula)
                    }
                }
            }
        }
    }
}
