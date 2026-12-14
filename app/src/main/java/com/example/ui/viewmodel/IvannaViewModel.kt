package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.media.AudioPlaybackController
import com.example.data.media.AudioPlayerState
import com.example.data.repository.IvannaRepository
import com.example.domain.model.ActivityLogItem
import com.example.domain.model.AdminDashboardStats
import com.example.domain.model.AlbumItem
import com.example.domain.model.AppSettingsModel
import com.example.domain.model.FlowerItem
import com.example.domain.model.LetterItem
import com.example.domain.model.LetterStatus
import com.example.domain.model.ManagedUserItem
import com.example.domain.model.MemoryItem
import com.example.domain.model.PlaylistItem
import com.example.domain.model.SpecialEventItem
import com.example.domain.model.SurpriseItem
import com.example.domain.model.SurpriseUnlockType
import com.example.domain.model.TrackItem
import com.example.domain.model.UserPreferencesModel
import com.example.domain.model.UserSession
import com.example.domain.security.DomainSecurityGuards
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppDestination(val route: String) {
    HOME("home"),
    LETTERS("letters"),
    MEMORIES("memories"),
    GARDEN("garden"),
    SURPRISES("surprises"),
    MUSIC("music"),
    CALENDAR("calendar"),
    MY_SPACE("my_space"),
    SETTINGS("settings"),
    ADMIN("admin")
}

data class UniverseUiState(
    val isCheckingSession: Boolean = true,
    val showWelcomeCover: Boolean = true,
    val session: UserSession? = null,
    val isLoadingData: Boolean = false,
    val isOfflineFallback: Boolean = false,
    val isBackendConfigured: Boolean = true,
    val authLoading: Boolean = false,
    val authError: String? = null,
    val recoveryMessage: String? = null,
    val statusBanner: String? = null,
    val appSettings: AppSettingsModel = AppSettingsModel(),
    val userPreferences: UserPreferencesModel = UserPreferencesModel(),
    val letters: List<LetterItem> = emptyList(),
    val albums: List<AlbumItem> = emptyList(),
    val memories: List<MemoryItem> = emptyList(),
    val flowers: List<FlowerItem> = emptyList(),
    val surprises: List<SurpriseItem> = emptyList(),
    val playlists: List<PlaylistItem> = emptyList(),
    val tracks: List<TrackItem> = emptyList(),
    val specialEvents: List<SpecialEventItem> = emptyList(),
    val riddleFeedback: Map<String, String> = emptyMap(),
    val adminStats: AdminDashboardStats = AdminDashboardStats(),
    val managedUsers: List<ManagedUserItem> = emptyList(),
    val activityLogs: List<ActivityLogItem> = emptyList(),
    val isAdminBusy: Boolean = false
)

class IvannaViewModel @JvmOverloads constructor(
    application: Application,
    private val repository: IvannaRepository = IvannaRepository(application.applicationContext)
) : AndroidViewModel(application) {

    val audioController = AudioPlaybackController(application.applicationContext)
    val audioState: StateFlow<AudioPlayerState> = audioController.state

    private val _uiState = MutableStateFlow(
        UniverseUiState(isBackendConfigured = repository.isBackendConfigured)
    )
    val uiState: StateFlow<UniverseUiState> = _uiState.asStateFlow()

    init {
        restoreSessionOnLaunch()
    }

    private fun restoreSessionOnLaunch() {
        viewModelScope.launch {
            val result = repository.restoreSession()
            result.onSuccess { restored ->
                _uiState.update { it.copy(isCheckingSession = false, session = restored) }
                if (restored != null) {
                    refreshUniverse()
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isCheckingSession = false,
                        session = null,
                        authError = err.message
                    )
                }
            }
        }
    }

    fun dismissWelcomeCover() {
        _uiState.update { it.copy(showWelcomeCover = false) }
    }

    fun clearStatusBanner() {
        _uiState.update { it.copy(statusBanner = null) }
    }

    fun clearAuthMessages() {
        _uiState.update { it.copy(authError = null, recoveryMessage = null) }
    }

    fun signIn(email: String, password: String) {
        val emailErr = DomainSecurityGuards.validateEmail(email)
        val passErr = DomainSecurityGuards.validatePassword(password)
        if (emailErr != null || passErr != null) {
            _uiState.update { it.copy(authError = emailErr ?: passErr) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(authLoading = true, authError = null, recoveryMessage = null) }
            repository.signIn(email, password)
                .onSuccess { session ->
                    _uiState.update {
                        it.copy(
                            authLoading = false,
                            session = session,
                            showWelcomeCover = false,
                            authError = null
                        )
                    }
                    refreshUniverse()
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(authLoading = false, authError = err.message ?: "No se pudo iniciar sesión.")
                    }
                }
        }
    }

    fun recoverPassword(email: String) {
        val emailErr = DomainSecurityGuards.validateEmail(email)
        if (emailErr != null) {
            _uiState.update { it.copy(authError = emailErr) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(authLoading = true, authError = null, recoveryMessage = null) }
            repository.sendPasswordRecovery(email)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            authLoading = false,
                            recoveryMessage = "Si el correo está registrado, recibirás un enlace de recuperación."
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(authLoading = false, authError = err.message ?: "No se pudo enviar el enlace.")
                    }
                }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            audioController.stopAndRelease()
            repository.signOut()
            _uiState.update {
                UniverseUiState(
                    isCheckingSession = false,
                    showWelcomeCover = false,
                    isBackendConfigured = repository.isBackendConfigured
                )
            }
        }
    }

    fun refreshUniverse() {
        val currentSession = _uiState.value.session ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingData = true) }
            repository.loadUniverseSnapshot(currentSession)
                .onSuccess { snap ->
                    _uiState.update {
                        it.copy(
                            isLoadingData = false,
                            session = snap.session,
                            isOfflineFallback = snap.isOfflineFallback,
                            appSettings = snap.appSettings,
                            userPreferences = snap.userPreferences,
                            letters = snap.letters,
                            albums = snap.albums,
                            memories = snap.memories,
                            flowers = snap.flowers,
                            surprises = snap.surprises,
                            playlists = snap.playlists,
                            tracks = snap.tracks,
                            specialEvents = snap.specialEvents
                        )
                    }
                    audioController.setVolume(snap.userPreferences.musicVolume)
                    audioController.updateQueueSilently(snap.tracks)
                    if (snap.userPreferences.autoPlayMusic &&
                        audioController.state.value.currentTrack == null &&
                        snap.tracks.isNotEmpty()
                    ) {
                        val featured = snap.tracks.firstOrNull { it.isFeatured } ?: snap.tracks.first()
                        audioController.setQueueAndPlay(snap.tracks, featured.id)
                    }
                    if (DomainSecurityGuards.canAccessAdminPanel(snap.session.role, snap.isOfflineFallback)) {
                        refreshAdminData()
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoadingData = false,
                            statusBanner = err.message ?: "Error al sincronizar el universo."
                        )
                    }
                }
        }
    }

    fun toggleLetterFavorite(letter: LetterItem) {
        val uid = _uiState.value.session?.userId ?: return
        val nextFav = !letter.isFavorite
        _uiState.update { state ->
            state.copy(letters = state.letters.map { if (it.id == letter.id) it.copy(isFavorite = nextFav) else it })
        }
        viewModelScope.launch {
            repository.toggleLetterFavorite(uid, letter.id, nextFav).onFailure {
                _uiState.update { state ->
                    state.copy(
                        letters = state.letters.map { if (it.id == letter.id) it.copy(isFavorite = !nextFav) else it },
                        statusBanner = "No se pudo actualizar favorito."
                    )
                }
            }
        }
    }

    fun toggleMemoryFavorite(memory: MemoryItem) {
        val uid = _uiState.value.session?.userId ?: return
        val nextFav = !memory.isFavorite
        _uiState.update { state ->
            state.copy(memories = state.memories.map { if (it.id == memory.id) it.copy(isFavorite = nextFav) else it })
        }
        viewModelScope.launch {
            repository.toggleMemoryFavorite(uid, memory.id, nextFav).onFailure {
                _uiState.update { state ->
                    state.copy(
                        memories = state.memories.map { if (it.id == memory.id) it.copy(isFavorite = !nextFav) else it },
                        statusBanner = "No se pudo actualizar favorito."
                    )
                }
            }
        }
    }

    fun discoverFlower(flower: FlowerItem) {
        val uid = _uiState.value.session?.userId ?: return
        if (flower.isDiscovered) return
        _uiState.update { state ->
            state.copy(flowers = state.flowers.map { if (it.id == flower.id) it.copy(isDiscovered = true) else it })
        }
        viewModelScope.launch {
            repository.markFlowerDiscovered(uid, flower.id).onFailure {
                _uiState.update { it.copy(statusBanner = "Sincronización pendiente al volver la conexión.") }
            }
        }
    }

    fun submitSurpriseRiddle(surpriseId: String, answer: String) {
        if (answer.isBlank()) {
            _uiState.update {
                it.copy(riddleFeedback = it.riddleFeedback + (surpriseId to "Escribe una respuesta antes de enviar."))
            }
            return
        }
        viewModelScope.launch {
            repository.verifySurpriseRiddle(surpriseId, answer)
                .onSuccess { (unlocked, message) ->
                    _uiState.update {
                        it.copy(riddleFeedback = it.riddleFeedback + (surpriseId to message))
                    }
                    if (unlocked) {
                        refreshUniverse()
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(riddleFeedback = it.riddleFeedback + (surpriseId to (err.message ?: "Error al validar.")))
                    }
                }
        }
    }

    fun updateUserPreferences(updated: UserPreferencesModel) {
        val uid = _uiState.value.session?.userId ?: return
        _uiState.update { it.copy(userPreferences = updated) }
        audioController.setVolume(updated.musicVolume)
        viewModelScope.launch {
            repository.saveUserPreferences(uid, updated)
        }
    }

    fun playTrack(track: TrackItem) {
        audioController.setQueueAndPlay(_uiState.value.tracks, track.id)
    }

    // ---- ADMIN ACTIONS (Strictly server-enforced + role gated) ----

    private inline fun runAdminTask(crossinline block: suspend (UserSession) -> Unit) {
        val session = _uiState.value.session ?: return
        if (!DomainSecurityGuards.canAccessAdminPanel(session.role, _uiState.value.isOfflineFallback)) {
            _uiState.update { it.copy(statusBanner = "Acceso administrativo no disponible.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isAdminBusy = true) }
            runCatching { block(session) }
                .onFailure { err ->
                    _uiState.update { it.copy(isAdminBusy = false, statusBanner = err.message ?: "Error en operación.") }
                }
        }
    }

    fun refreshAdminData() {
        val session = _uiState.value.session ?: return
        if (!DomainSecurityGuards.canAccessAdminPanel(session.role, _uiState.value.isOfflineFallback)) return
        viewModelScope.launch {
            repository.loadAdminPanelData()
                .onSuccess { (stats, users, logs) ->
                    _uiState.update {
                        it.copy(adminStats = stats, managedUsers = users, activityLogs = logs, isAdminBusy = false)
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isAdminBusy = false, statusBanner = err.message) }
                }
        }
    }

    fun adminSaveLetter(
        id: String?,
        title: String,
        body: String,
        status: LetterStatus,
        publishedAt: String?,
        coverUri: Uri?,
        existingCoverPath: String?
    ) = runAdminTask { session ->
        val coverPath = if (coverUri != null) {
            repository.uploadImageWebP(coverUri, "letters").getOrThrow()
        } else {
            existingCoverPath
        }
        repository.upsertLetter(id, title, body, status, publishedAt, coverPath, session.userId).getOrThrow()
        _uiState.update { it.copy(isAdminBusy = false, statusBanner = "Carta guardada correctamente.") }
        refreshUniverse()
    }

    fun adminDeleteLetter(id: String) = runAdminTask {
        repository.deleteLetter(id).getOrThrow()
        _uiState.update { it.copy(isAdminBusy = false, statusBanner = "Carta eliminada.") }
        refreshUniverse()
    }

    fun adminCreateAlbum(title: String, description: String, category: String) = runAdminTask {
        repository.createAlbum(title, description, category).getOrThrow()
        _uiState.update { it.copy(isAdminBusy = false, statusBanner = "Álbum creado.") }
        refreshUniverse()
    }

    fun adminDeleteAlbum(id: String) = runAdminTask {
        repository.deleteAlbum(id).getOrThrow()
        _uiState.update { it.copy(isAdminBusy = false, statusBanner = "Álbum eliminado.") }
        refreshUniverse()
    }

    fun adminUploadMemories(
        albumId: String?,
        titlePrefix: String,
        description: String,
        memoryDate: String,
        category: String,
        uris: List<Uri>
    ) = runAdminTask {
        uris.forEachIndexed { idx, uri ->
            val path = repository.uploadImageWebP(uri, "memories").getOrThrow()
            val title = if (uris.size > 1) "$titlePrefix (${idx + 1})" else titlePrefix
            repository.upsertMemory(null, albumId, title, description, path, memoryDate, category, idx).getOrThrow()
        }
        _uiState.update { it.copy(isAdminBusy = false, statusBanner = "${uris.size} recuerdo(s) subidos en WebP.") }
        refreshUniverse()
    }

    fun adminUpdateMemory(memory: MemoryItem, title: String, description: String, date: String, category: String, sortOrder: Int) = runAdminTask {
        repository.upsertMemory(memory.id, memory.albumId, title, description, memory.imagePath, date, category, sortOrder).getOrThrow()
        _uiState.update { it.copy(isAdminBusy = false, statusBanner = "Recuerdo actualizado.") }
        refreshUniverse()
    }

    fun adminDeleteMemory(id: String) = runAdminTask {
        repository.deleteMemory(id).getOrThrow()
        _uiState.update { it.copy(isAdminBusy = false, statusBanner = "Recuerdo eliminado.") }
        refreshUniverse()
    }

    fun adminSaveFlower(id: String?, name: String, speciesKey: String, meaning: String, hiddenMessage: String, isActive: Boolean, sortOrder: Int) = runAdminTask {
        repository.upsertFlower(id, name, speciesKey, meaning, hiddenMessage, isActive, sortOrder).getOrThrow()
        _uiState.update { it.copy(isAdminBusy = false, statusBanner = "Flor guardada en el jardín.") }
        refreshUniverse()
    }

    fun adminDeleteFlower(id: String) = runAdminTask {
        repository.deleteFlower(id).getOrThrow()
        _uiState.update { it.copy(isAdminBusy = false, statusBanner = "Flor eliminada.") }
        refreshUniverse()
    }

    fun adminSaveSurprise(
        id: String?,
        title: String,
        description: String,
        unlockType: SurpriseUnlockType,
        unlockAt: String?,
        riddleQuestion: String?,
        riddlePlainAnswer: String?,
        contentType: String,
        contentText: String?,
        mediaUri: Uri?,
        existingMediaPath: String?,
        isActive: Boolean
    ) = runAdminTask {
        val mediaPath = if (mediaUri != null) {
            repository.uploadImageWebP(mediaUri, "surprises").getOrThrow()
        } else {
            existingMediaPath
        }
        repository.upsertSurprise(
            id, title, description, unlockType, unlockAt,
            riddleQuestion, riddlePlainAnswer, contentType, contentText, mediaPath, isActive
        ).getOrThrow()
        _uiState.update { it.copy(isAdminBusy = false, statusBanner = "Cápsula sorpresa guardada.") }
        refreshUniverse()
    }

    fun adminDeleteSurprise(id: String) = runAdminTask {
        repository.deleteSurprise(id).getOrThrow()
        _uiState.update { it.copy(isAdminBusy = false, statusBanner = "Sorpresa eliminada.") }
        refreshUniverse()
    }

    fun adminCreatePlaylist(title: String, description: String) = runAdminTask {
        repository.createPlaylist(title, description).getOrThrow()
        _uiState.update { it.copy(isAdminBusy = false, statusBanner = "Lista de reproducción creada.") }
        refreshUniverse()
    }

    fun adminSaveTrack(
        id: String?,
        playlistId: String?,
        title: String,
        artist: String,
        audioUri: Uri?,
        externalUrl: String?,
        coverUri: Uri?,
        isFeatured: Boolean
    ) = runAdminTask {
        val audioPath = if (audioUri != null) repository.uploadAudioFile(audioUri).getOrThrow() else null
        val coverPath = if (coverUri != null) repository.uploadImageWebP(coverUri, "covers").getOrThrow() else null
        repository.upsertTrack(id, playlistId, title, artist, audioPath, externalUrl, coverPath, isFeatured, 0).getOrThrow()
        _uiState.update { it.copy(isAdminBusy = false, statusBanner = "Pista musical guardada.") }
        refreshUniverse()
    }

    fun adminDeleteTrack(id: String) = runAdminTask {
        repository.deleteTrack(id).getOrThrow()
        _uiState.update { it.copy(isAdminBusy = false, statusBanner = "Pista eliminada.") }
        refreshUniverse()
    }

    fun adminCreateEvent(title: String, description: String, dateIso: String, type: String, message: String) = runAdminTask {
        repository.createSpecialEvent(title, description, dateIso, type, message).getOrThrow()
        _uiState.update { it.copy(isAdminBusy = false, statusBanner = "Evento añadido al calendario.") }
        refreshUniverse()
    }

    fun adminDeleteEvent(id: String) = runAdminTask {
        repository.deleteSpecialEvent(id).getOrThrow()
        _uiState.update { it.copy(isAdminBusy = false, statusBanner = "Evento eliminado.") }
        refreshUniverse()
    }

    fun adminSaveAppSettings(settings: AppSettingsModel) = runAdminTask {
        repository.updateAppSettings(settings).getOrThrow()
        _uiState.update { it.copy(isAdminBusy = false, statusBanner = "Personalización guardada en el servidor.") }
        refreshUniverse()
    }

    fun adminUpdateUserStatus(userId: String, status: String, revokeSessions: Boolean) = runAdminTask {
        repository.updateManagedUserStatus(userId, status, revokeSessions).getOrThrow()
        _uiState.update { it.copy(isAdminBusy = false, statusBanner = "Usuario actualizado.") }
        refreshAdminData()
    }

    override fun onCleared() {
        super.onCleared()
        audioController.stopAndRelease()
    }
}
