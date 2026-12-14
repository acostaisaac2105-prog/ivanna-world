package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.data.local.AuthSessionStore
import com.example.data.local.CachedAlbumEntity
import com.example.data.local.CachedAppSettingsEntity
import com.example.data.local.CachedEventEntity
import com.example.data.local.CachedFlowerEntity
import com.example.data.local.CachedLetterEntity
import com.example.data.local.CachedMemoryEntity
import com.example.data.local.CachedPrefsEntity
import com.example.data.local.CachedTrackEntity
import com.example.data.local.IvannaDatabase
import com.example.data.local.PersistedAuthTokens
import com.example.data.media.MediaUploadHelper
import com.example.data.remote.ActivityLogInsertDto
import com.example.data.remote.AdminUpdateUserRequest
import com.example.data.remote.AdminUpsertSurpriseRequest
import com.example.data.remote.AlbumUpsertDto
import com.example.data.remote.AppSettingsDto
import com.example.data.remote.AuthRecoverRequest
import com.example.data.remote.AuthRefreshRequest
import com.example.data.remote.AuthSignInRequest
import com.example.data.remote.DiscoveredFlowerDto
import com.example.data.remote.FlowerUpsertDto
import com.example.data.remote.LetterFavoriteDto
import com.example.data.remote.LetterUpsertDto
import com.example.data.remote.MemoryFavoriteDto
import com.example.data.remote.MemoryUpsertDto
import com.example.data.remote.ModulesVisibilityDto
import com.example.data.remote.PlaylistUpsertDto
import com.example.data.remote.SpecialEventUpsertDto
import com.example.data.remote.SupabaseApiService
import com.example.data.remote.SupabaseClientProvider
import com.example.data.remote.SupabaseConfig
import com.example.data.remote.TrackUpsertDto
import com.example.data.remote.UserPreferencesDto
import com.example.data.remote.VerifyRiddleRequest
import com.example.domain.model.ActivityLogItem
import com.example.domain.model.AdminDashboardStats
import com.example.domain.model.AlbumItem
import com.example.domain.model.AppSettingsModel
import com.example.domain.model.FlowerItem
import com.example.domain.model.LetterItem
import com.example.domain.model.LetterStatus
import com.example.domain.model.ManagedUserItem
import com.example.domain.model.MemoryItem
import com.example.domain.model.ModulesVisibility
import com.example.domain.model.PlaylistItem
import com.example.domain.model.SpecialEventItem
import com.example.domain.model.SurpriseItem
import com.example.domain.model.SurpriseUnlockType
import com.example.domain.model.TrackItem
import com.example.domain.model.UserPreferencesModel
import com.example.domain.model.UserRole
import com.example.domain.model.UserSession
import com.example.domain.security.DomainSecurityGuards
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Response
import java.time.Instant

data class UniverseSnapshot(
    val session: UserSession,
    val appSettings: AppSettingsModel,
    val userPreferences: UserPreferencesModel,
    val letters: List<LetterItem>,
    val albums: List<AlbumItem>,
    val memories: List<MemoryItem>,
    val flowers: List<FlowerItem>,
    val surprises: List<SurpriseItem>,
    val playlists: List<PlaylistItem>,
    val tracks: List<TrackItem>,
    val specialEvents: List<SpecialEventItem>,
    val isOfflineFallback: Boolean = false
)

class IvannaRepository(private val context: Context) {

    private val sessionStore = AuthSessionStore(context.applicationContext)
    private val db = IvannaDatabase.getInstance(context.applicationContext)
    private val cacheDao = db.cacheDao()
    private val api: SupabaseApiService? get() = SupabaseClientProvider.createApi()

    private val signedUrlCache = mutableMapOf<String, Pair<String, Long>>()

    val isBackendConfigured: Boolean
        get() = SupabaseConfig.isConfigured

    suspend fun restoreSession(): Result<UserSession?> = withContext(Dispatchers.IO) {
        val persisted = sessionStore.loadTokens() ?: return@withContext Result.success(null)
        val service = api ?: return@withContext Result.failure(IllegalStateException("Backend no configurado"))

        var activeAccess = persisted.accessToken
        var activeRefresh = persisted.refreshToken

        val ctxRes = runCatching { service.getSessionContext("Bearer $activeAccess") }.getOrNull()
        if (ctxRes == null || ctxRes.code() == 401) {
            val refreshRes = runCatching {
                service.refreshSession(AuthRefreshRequest(activeRefresh))
            }.getOrNull()

            if (refreshRes != null && refreshRes.isSuccessful && refreshRes.body() != null) {
                val refreshed = refreshRes.body()!!
                activeAccess = refreshed.accessToken
                activeRefresh = refreshed.refreshToken
                sessionStore.saveTokens(
                    persisted.copy(accessToken = activeAccess, refreshToken = activeRefresh)
                )
            } else if (ctxRes == null) {
                // Offline fallback: strictly USER role (never elevate offline)
                return@withContext Result.success(
                    UserSession(
                        userId = persisted.userId,
                        email = persisted.email,
                        displayName = persisted.displayName,
                        role = UserRole.USER,
                        status = "active",
                        serverTimeIso = Instant.now().toString()
                    )
                )
            } else {
                sessionStore.clear()
                return@withContext Result.success(null)
            }
        }

        val finalCtx = service.getSessionContext("Bearer $activeAccess")
        if (!finalCtx.isSuccessful || finalCtx.body() == null) {
            return@withContext Result.success(null)
        }
        val body = finalCtx.body()!!
        if (body.status.equals("suspended", ignoreCase = true)) {
            sessionStore.clear()
            return@withContext Result.failure(IllegalStateException("Tu cuenta ha sido suspendida por el administrador."))
        }
        Result.success(
            UserSession(
                userId = body.userId,
                email = body.email.ifBlank { persisted.email },
                displayName = body.displayName,
                role = UserRole.fromRemote(body.role),
                status = body.status,
                serverTimeIso = body.serverTime.ifBlank { Instant.now().toString() }
            )
        )
    }

    suspend fun signIn(email: String, password: String): Result<UserSession> = withContext(Dispatchers.IO) {
        val service = api ?: return@withContext Result.failure(
            IllegalStateException("Configura SUPABASE_URL y SUPABASE_ANON_KEY en Secrets.")
        )
        runCatching {
            val authRes = service.signInWithPassword(AuthSignInRequest(email.trim(), password))
            if (!authRes.isSuccessful || authRes.body() == null) {
                error(DomainSecurityGuards.sanitizeAuthError(authRes.code(), null))
            }
            val tokenBody = authRes.body()!!
            val ctxRes = service.getSessionContext("Bearer ${tokenBody.accessToken}")
            if (!ctxRes.isSuccessful || ctxRes.body() == null) {
                error(DomainSecurityGuards.sanitizeAuthError(ctxRes.code(), null))
            }
            val ctx = ctxRes.body()!!
            if (ctx.status.equals("suspended", ignoreCase = true)) {
                runCatching { service.signOut("Bearer ${tokenBody.accessToken}") }
                error("Tu acceso se encuentra suspendido. Contacta a Isaac.")
            }

            sessionStore.saveTokens(
                PersistedAuthTokens(
                    accessToken = tokenBody.accessToken,
                    refreshToken = tokenBody.refreshToken,
                    userId = ctx.userId,
                    email = ctx.email.ifBlank { email.trim() },
                    displayName = ctx.displayName
                )
            )

            runCatching {
                service.insertActivityLog(
                    "Bearer ${tokenBody.accessToken}",
                    ActivityLogInsertDto(userId = ctx.userId, action = "login", entityType = "session")
                )
            }

            UserSession(
                userId = ctx.userId,
                email = ctx.email.ifBlank { email.trim() },
                displayName = ctx.displayName,
                role = UserRole.fromRemote(ctx.role),
                status = ctx.status,
                serverTimeIso = ctx.serverTime.ifBlank { Instant.now().toString() }
            )
        }.recoverCatching { throwable ->
            val msg = if (throwable.message?.contains("suspendido") == true ||
                throwable.message?.contains("incorrectos") == true ||
                throwable.message?.contains("Configura") == true
            ) {
                throwable.message!!
            } else {
                DomainSecurityGuards.sanitizeAuthError(null, throwable.message)
            }
            throw IllegalStateException(msg)
        }
    }

    suspend fun sendPasswordRecovery(email: String): Result<Unit> = withContext(Dispatchers.IO) {
        val service = api ?: return@withContext Result.failure(IllegalStateException("Backend no configurado."))
        runCatching {
            val res = service.recoverPassword(AuthRecoverRequest(email.trim()))
            if (!res.isSuccessful) {
                error(DomainSecurityGuards.sanitizeAuthError(res.code(), null))
            }
        }
    }

    suspend fun signOut(): Result<Unit> = withContext(Dispatchers.IO) {
        val tokens = sessionStore.loadTokens()
        if (tokens != null && api != null) {
            runCatching { api?.signOut("Bearer ${tokens.accessToken}") }
        }
        sessionStore.clear()
        signedUrlCache.clear()
        cacheDao.clearLetters()
        cacheDao.clearAlbums()
        cacheDao.clearMemories()
        cacheDao.clearFlowers()
        cacheDao.clearTracks()
        cacheDao.clearEvents()
        cacheDao.clearPrefs()
        Result.success(Unit)
    }

    private suspend fun requireBearer(): String {
        val tokens = sessionStore.loadTokens() ?: error("Sesión expirada. Inicia sesión nuevamente.")
        return "Bearer ${tokens.accessToken}"
    }

    suspend fun loadUniverseSnapshot(session: UserSession): Result<UniverseSnapshot> = withContext(Dispatchers.IO) {
        val service = api
        if (service == null) {
            return@withContext Result.failure(IllegalStateException("Backend no configurado."))
        }

        val networkAttempt = runCatching {
            val bearer = requireBearer()

            // Verify fresh server context & role on every full sync
            val ctxRes = service.getSessionContext(bearer)
            val freshSession = if (ctxRes.isSuccessful && ctxRes.body() != null) {
                val c = ctxRes.body()!!
                if (c.status.equals("suspended", ignoreCase = true)) {
                    sessionStore.clear()
                    error("Tu cuenta ha sido suspendida.")
                }
                UserSession(
                    userId = c.userId,
                    email = c.email,
                    displayName = c.displayName,
                    role = UserRole.fromRemote(c.role),
                    status = c.status,
                    serverTimeIso = c.serverTime
                )
            } else {
                session
            }

            // Sync pending local preference changes first if any
            val cachedPrefs = cacheDao.getPrefs(freshSession.userId)
            if (cachedPrefs?.pendingSync == true) {
                service.upsertUserPreferences(
                    bearer,
                    UserPreferencesDto(
                        userId = freshSession.userId,
                        reduceAnimations = cachedPrefs.reduceAnimations,
                        autoPlayMusic = cachedPrefs.autoPlayMusic,
                        musicVolume = cachedPrefs.musicVolume,
                        favoriteAmbientNote = cachedPrefs.favoriteAmbientNote
                    )
                )
            }

            val settingsDto = service.getAppSettings(bearer).body()?.firstOrNull()
            val appSettings = settingsDto?.toDomain() ?: AppSettingsModel()

            val prefsDto = service.getUserPreferences(bearer, "eq.${freshSession.userId}").body()?.firstOrNull()
            val userPrefs = prefsDto?.let {
                UserPreferencesModel(
                    reduceAnimations = it.reduceAnimations,
                    autoPlayMusic = it.autoPlayMusic,
                    musicVolume = it.musicVolume,
                    favoriteAmbientNote = it.favoriteAmbientNote
                )
            } ?: UserPreferencesModel()

            val favLetters = service.getLetterFavorites(bearer).body().orEmpty().map { it.letterId }.toSet()
            val rawLetters = service.getLetters(bearer).body().orEmpty()
            val serverInstant = runCatching { Instant.parse(freshSession.serverTimeIso) }.getOrElse { Instant.now() }
            val letters = rawLetters.map { dto ->
                val resolvedCover = resolveSignedUrlIfNeeded(bearer, SupabaseConfig.BUCKET_MEDIA, dto.coverImagePath)
                LetterItem(
                    id = dto.id,
                    title = dto.title,
                    body = dto.body,
                    coverImagePath = dto.coverImagePath,
                    resolvedCoverUrl = resolvedCover,
                    status = LetterStatus.fromRemote(dto.status),
                    publishedAt = dto.publishedAt,
                    createdAt = dto.createdAt,
                    isFavorite = favLetters.contains(dto.id)
                )
            }.filter { DomainSecurityGuards.isLetterVisibleToUser(it, freshSession.role, serverInstant) }

            val albums = service.getAlbums(bearer).body().orEmpty().map { dto ->
                AlbumItem(
                    id = dto.id,
                    title = dto.title,
                    description = dto.description,
                    category = dto.category,
                    coverImagePath = dto.coverImagePath,
                    resolvedCoverUrl = resolveSignedUrlIfNeeded(bearer, SupabaseConfig.BUCKET_MEDIA, dto.coverImagePath),
                    sortOrder = dto.sortOrder
                )
            }

            val favMemories = service.getMemoryFavorites(bearer).body().orEmpty().map { it.memoryId }.toSet()
            val memories = service.getMemories(bearer).body().orEmpty().map { dto ->
                MemoryItem(
                    id = dto.id,
                    albumId = dto.albumId,
                    title = dto.title,
                    description = dto.description,
                    imagePath = dto.imagePath,
                    resolvedImageUrl = resolveSignedUrlIfNeeded(bearer, SupabaseConfig.BUCKET_MEDIA, dto.imagePath),
                    memoryDate = dto.memoryDate,
                    category = dto.category,
                    sortOrder = dto.sortOrder,
                    isFavorite = favMemories.contains(dto.id)
                )
            }

            val discoveredMap = service.getDiscoveredFlowers(bearer).body().orEmpty()
                .associateBy { it.flowerId }
            val flowers = service.getFlowers(bearer).body().orEmpty().map { dto ->
                val disc = discoveredMap[dto.id]
                FlowerItem(
                    id = dto.id,
                    name = dto.name,
                    speciesKey = dto.speciesKey,
                    meaning = dto.meaning,
                    hiddenMessage = dto.hiddenMessage,
                    isActive = dto.isActive,
                    sortOrder = dto.sortOrder,
                    isDiscovered = disc != null,
                    discoveredAt = disc?.discoveredAt
                )
            }

            val surprises = service.getSurprisesSafe(bearer).body().orEmpty().map { dto ->
                val resolvedMedia = if (dto.isUnlocked || freshSession.isAdmin) {
                    resolveSignedUrlIfNeeded(bearer, SupabaseConfig.BUCKET_MEDIA, dto.contentMediaPath)
                } else {
                    null
                }
                SurpriseItem(
                    id = dto.id,
                    title = dto.title,
                    description = dto.description,
                    unlockType = SurpriseUnlockType.fromRemote(dto.unlockType),
                    unlockAt = dto.unlockAt,
                    riddleQuestion = dto.riddleQuestion,
                    contentType = dto.contentType,
                    contentText = dto.contentText,
                    contentMediaPath = dto.contentMediaPath,
                    resolvedMediaUrl = resolvedMedia,
                    isActive = dto.isActive,
                    isUnlocked = dto.isUnlocked,
                    serverTimeIso = dto.serverTime
                )
            }

            val playlists = service.getPlaylists(bearer).body().orEmpty().map { dto ->
                PlaylistItem(
                    id = dto.id,
                    title = dto.title,
                    description = dto.description,
                    coverImagePath = dto.coverImagePath,
                    resolvedCoverUrl = resolveSignedUrlIfNeeded(bearer, SupabaseConfig.BUCKET_MEDIA, dto.coverImagePath)
                )
            }

            val tracks = service.getTracks(bearer).body().orEmpty().map { dto ->
                val audioUrl = dto.externalUrl?.takeIf { it.isNotBlank() }
                    ?: resolveSignedUrlIfNeeded(bearer, SupabaseConfig.BUCKET_MUSIC, dto.audioPath)
                TrackItem(
                    id = dto.id,
                    playlistId = dto.playlistId,
                    title = dto.title,
                    artist = dto.artist,
                    audioPath = dto.audioPath,
                    externalUrl = dto.externalUrl,
                    resolvedAudioUrl = audioUrl,
                    coverImagePath = dto.coverImagePath,
                    resolvedCoverUrl = resolveSignedUrlIfNeeded(bearer, SupabaseConfig.BUCKET_MEDIA, dto.coverImagePath),
                    durationSeconds = dto.durationSeconds,
                    isFeatured = dto.isFeatured,
                    sortOrder = dto.sortOrder
                )
            }

            val events = service.getSpecialEvents(bearer).body().orEmpty().map { dto ->
                SpecialEventItem(
                    id = dto.id,
                    title = dto.title,
                    description = dto.description,
                    eventDate = dto.eventDate,
                    eventType = dto.eventType,
                    specialMessage = dto.specialMessage,
                    relatedSurpriseId = dto.relatedSurpriseId
                )
            }

            // Persist safe read-only offline cache (never caches locked surprise payloads)
            persistSafeOfflineCache(freshSession.userId, appSettings, userPrefs, letters, albums, memories, flowers, tracks, events)

            UniverseSnapshot(
                session = freshSession,
                appSettings = appSettings,
                userPreferences = userPrefs,
                letters = letters,
                albums = albums,
                memories = memories,
                flowers = flowers,
                surprises = surprises,
                playlists = playlists,
                tracks = tracks,
                specialEvents = events,
                isOfflineFallback = false
            )
        }

        if (networkAttempt.isSuccess) {
            return@withContext networkAttempt
        }

        // Offline fallback (only if Room has cached data, strictly downgrades role to USER)
        val cachedLetters = cacheDao.getLetters()
        val cachedSettings = cacheDao.getAppSettings()
        if (cachedLetters.isNotEmpty() || cachedSettings != null) {
            val offlineSession = session.copy(role = UserRole.USER)
            val appSettings = cachedSettings?.let {
                AppSettingsModel(
                    appTitle = it.appTitle,
                    welcomeSubtitle = it.welcomeSubtitle,
                    dailyMessage = it.dailyMessage,
                    themeAccentHex = it.themeAccentHex,
                    starIntensity = it.starIntensity,
                    backgroundStyle = it.backgroundStyle,
                    timezone = it.timezone,
                    modulesVisibility = ModulesVisibility(
                        letters = it.showLetters,
                        memories = it.showMemories,
                        garden = it.showGarden,
                        surprises = it.showSurprises,
                        music = it.showMusic,
                        calendar = it.showCalendar
                    )
                )
            } ?: AppSettingsModel()
            val prefs = cacheDao.getPrefs(session.userId)?.let {
                UserPreferencesModel(
                    reduceAnimations = it.reduceAnimations,
                    autoPlayMusic = it.autoPlayMusic,
                    musicVolume = it.musicVolume,
                    favoriteAmbientNote = it.favoriteAmbientNote
                )
            } ?: UserPreferencesModel()

            return@withContext Result.success(
                UniverseSnapshot(
                    session = offlineSession,
                    appSettings = appSettings,
                    userPreferences = prefs,
                    letters = cachedLetters.map {
                        LetterItem(
                            id = it.id,
                            title = it.title,
                            body = it.body,
                            coverImagePath = it.coverImagePath,
                            status = LetterStatus.fromRemote(it.status),
                            publishedAt = it.publishedAt,
                            createdAt = it.createdAt,
                            isFavorite = it.isFavorite
                        )
                    },
                    albums = cacheDao.getAlbums().map {
                        AlbumItem(it.id, it.title, it.description, it.category, it.coverImagePath, null, it.sortOrder)
                    },
                    memories = cacheDao.getMemories().map {
                        MemoryItem(it.id, it.albumId, it.title, it.description, it.imagePath, null, it.memoryDate, it.category, it.sortOrder, it.isFavorite)
                    },
                    flowers = cacheDao.getFlowers().map {
                        FlowerItem(it.id, it.name, it.speciesKey, it.meaning, it.hiddenMessage, it.isActive, it.sortOrder, it.isDiscovered, it.discoveredAt)
                    },
                    surprises = emptyList(), // Never unlock or expose surprises offline
                    playlists = emptyList(),
                    tracks = cacheDao.getTracks().map {
                        TrackItem(it.id, it.playlistId, it.title, it.artist, it.audioPath, it.externalUrl, it.externalUrl, it.coverImagePath, null, it.durationSeconds, it.isFeatured, it.sortOrder)
                    },
                    specialEvents = cacheDao.getEvents().map {
                        SpecialEventItem(it.id, it.title, it.description, it.eventDate, it.eventType, it.specialMessage, it.relatedSurpriseId)
                    },
                    isOfflineFallback = true
                )
            )
        }

        Result.failure(networkAttempt.exceptionOrNull() ?: IllegalStateException("No se pudo cargar el universo."))
    }

    private suspend fun persistSafeOfflineCache(
        userId: String,
        appSettings: AppSettingsModel,
        prefs: UserPreferencesModel,
        letters: List<LetterItem>,
        albums: List<AlbumItem>,
        memories: List<MemoryItem>,
        flowers: List<FlowerItem>,
        tracks: List<TrackItem>,
        events: List<SpecialEventItem>
    ) {
        cacheDao.upsertAppSettings(
            CachedAppSettingsEntity(
                id = 1,
                appTitle = appSettings.appTitle,
                welcomeSubtitle = appSettings.welcomeSubtitle,
                dailyMessage = appSettings.dailyMessage,
                themeAccentHex = appSettings.themeAccentHex,
                starIntensity = appSettings.starIntensity,
                backgroundStyle = appSettings.backgroundStyle,
                timezone = appSettings.timezone,
                showLetters = appSettings.modulesVisibility.letters,
                showMemories = appSettings.modulesVisibility.memories,
                showGarden = appSettings.modulesVisibility.garden,
                showSurprises = appSettings.modulesVisibility.surprises,
                showMusic = appSettings.modulesVisibility.music,
                showCalendar = appSettings.modulesVisibility.calendar
            )
        )
        cacheDao.upsertPrefs(
            CachedPrefsEntity(
                userId = userId,
                reduceAnimations = prefs.reduceAnimations,
                autoPlayMusic = prefs.autoPlayMusic,
                musicVolume = prefs.musicVolume,
                favoriteAmbientNote = prefs.favoriteAmbientNote,
                pendingSync = false
            )
        )
        cacheDao.clearLetters()
        cacheDao.upsertLetters(
            letters.filter { it.status != LetterStatus.DRAFT }.map {
                CachedLetterEntity(it.id, it.title, it.body, it.coverImagePath, it.status.raw, it.publishedAt, it.createdAt, it.isFavorite)
            }
        )
        cacheDao.clearAlbums()
        cacheDao.upsertAlbums(albums.map { CachedAlbumEntity(it.id, it.title, it.description, it.category, it.coverImagePath, it.sortOrder) })
        cacheDao.clearMemories()
        cacheDao.upsertMemories(memories.map { CachedMemoryEntity(it.id, it.albumId, it.title, it.description, it.imagePath, it.memoryDate, it.category, it.sortOrder, it.isFavorite) })
        cacheDao.clearFlowers()
        cacheDao.upsertFlowers(flowers.filter { it.isActive }.map { CachedFlowerEntity(it.id, it.name, it.speciesKey, it.meaning, it.hiddenMessage, it.isActive, it.sortOrder, it.isDiscovered, it.discoveredAt) })
        cacheDao.clearTracks()
        cacheDao.upsertTracks(tracks.map { CachedTrackEntity(it.id, it.playlistId, it.title, it.artist, it.audioPath, it.externalUrl, it.coverImagePath, it.durationSeconds, it.isFeatured, it.sortOrder) })
        cacheDao.clearEvents()
        cacheDao.upsertEvents(events.map { CachedEventEntity(it.id, it.title, it.description, it.eventDate, it.eventType, it.specialMessage, it.relatedSurpriseId) })
    }

    private suspend fun resolveSignedUrlIfNeeded(bearer: String, bucket: String, path: String?): String? {
        if (path.isNullOrBlank()) return null
        if (path.startsWith("http://") || path.startsWith("https://")) return path
        val cacheKey = "$bucket/$path"
        val now = System.currentTimeMillis()
        signedUrlCache[cacheKey]?.let { (url, expiresAt) ->
            if (now < expiresAt) return url
        }
        val service = api ?: return null
        val res = runCatching { service.signObjectUrl(bearer, bucket, path.trimStart('/')) }.getOrNull()
        val signedPath = res?.body()?.signedURL ?: return null
        val fullUrl = if (signedPath.startsWith("http")) signedPath else "${SupabaseConfig.url}/storage/v1$signedPath"
        signedUrlCache[cacheKey] = fullUrl to (now + 45 * 60 * 1000L)
        return fullUrl
    }

    // ---- USER INTERACTIONS ----

    suspend fun toggleLetterFavorite(userId: String, letterId: String, targetFav: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val service = api ?: error("Sin conexión al servidor.")
            val bearer = requireBearer()
            val res = if (targetFav) {
                service.addLetterFavorite(bearer, LetterFavoriteDto(userId = userId, letterId = letterId))
            } else {
                service.removeLetterFavorite(bearer, "eq.$userId", "eq.$letterId")
            }
            ensureSuccess(res)
        }
    }

    suspend fun toggleMemoryFavorite(userId: String, memoryId: String, targetFav: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val service = api ?: error("Sin conexión al servidor.")
            val bearer = requireBearer()
            val res = if (targetFav) {
                service.addMemoryFavorite(bearer, MemoryFavoriteDto(userId = userId, memoryId = memoryId))
            } else {
                service.removeMemoryFavorite(bearer, "eq.$userId", "eq.$memoryId")
            }
            ensureSuccess(res)
        }
    }

    suspend fun markFlowerDiscovered(userId: String, flowerId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val service = api ?: error("Sin conexión al servidor.")
            val bearer = requireBearer()
            val res = service.discoverFlower(bearer, DiscoveredFlowerDto(userId = userId, flowerId = flowerId))
            ensureSuccess(res)
        }
    }

    suspend fun verifySurpriseRiddle(surpriseId: String, answer: String): Result<Pair<Boolean, String>> = withContext(Dispatchers.IO) {
        runCatching {
            val service = api ?: error("Requiere conexión a internet para validar en el servidor.")
            val bearer = requireBearer()
            val res = service.verifySurpriseRiddle(bearer, VerifyRiddleRequest(surpriseId, answer.trim()))
            if (!res.isSuccessful || res.body() == null) {
                error("No se pudo verificar la respuesta en el servidor.")
            }
            val body = res.body()!!
            body.unlocked to body.message
        }
    }

    suspend fun saveUserPreferences(userId: String, prefs: UserPreferencesModel): Result<Unit> = withContext(Dispatchers.IO) {
        cacheDao.upsertPrefs(
            CachedPrefsEntity(
                userId = userId,
                reduceAnimations = prefs.reduceAnimations,
                autoPlayMusic = prefs.autoPlayMusic,
                musicVolume = prefs.musicVolume,
                favoriteAmbientNote = prefs.favoriteAmbientNote,
                pendingSync = true
            )
        )
        val service = api ?: return@withContext Result.success(Unit)
        runCatching {
            val bearer = requireBearer()
            val res = service.upsertUserPreferences(
                bearer,
                UserPreferencesDto(
                    userId = userId,
                    reduceAnimations = prefs.reduceAnimations,
                    autoPlayMusic = prefs.autoPlayMusic,
                    musicVolume = prefs.musicVolume,
                    favoriteAmbientNote = prefs.favoriteAmbientNote
                )
            )
            ensureSuccess(res)
            cacheDao.upsertPrefs(
                CachedPrefsEntity(
                    userId = userId,
                    reduceAnimations = prefs.reduceAnimations,
                    autoPlayMusic = prefs.autoPlayMusic,
                    musicVolume = prefs.musicVolume,
                    favoriteAmbientNote = prefs.favoriteAmbientNote,
                    pendingSync = false
                )
            )
        }
    }

    // ---- ADMIN OPERATIONS ----

    suspend fun uploadImageWebP(uri: Uri, folder: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val service = api ?: error("Sin conexión al servidor.")
            val bearer = requireBearer()
            val payload = MediaUploadHelper.prepareOptimizedWebPImage(context, uri).getOrThrow()
            val path = "$folder/${payload.fileName}"
            val body = payload.bytes.toRequestBody(payload.contentType.toMediaType())
            val res = service.uploadObject(bearer, payload.contentType, "true", SupabaseConfig.BUCKET_MEDIA, path, body)
            ensureSuccess(res)
            path
        }
    }

    suspend fun uploadAudioFile(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val service = api ?: error("Sin conexión al servidor.")
            val bearer = requireBearer()
            val payload = MediaUploadHelper.prepareAudioFile(context, uri).getOrThrow()
            val path = "tracks/${payload.fileName}"
            val body = payload.bytes.toRequestBody(payload.contentType.toMediaType())
            val res = service.uploadObject(bearer, payload.contentType, "true", SupabaseConfig.BUCKET_MUSIC, path, body)
            ensureSuccess(res)
            path
        }
    }

    suspend fun upsertLetter(
        id: String?,
        title: String,
        body: String,
        status: LetterStatus,
        publishedAt: String?,
        coverImagePath: String?,
        authorId: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val service = api ?: error("Sin conexión.")
            val bearer = requireBearer()
            val dto = LetterUpsertDto(title.trim(), body.trim(), coverImagePath, status.raw, publishedAt, authorId)
            val res = if (id == null) service.createLetter(bearer, dto) else service.updateLetter(bearer, "eq.$id", dto)
            ensureSuccess(res)
        }
    }

    suspend fun deleteLetter(id: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val service = api ?: error("Sin conexión.")
            ensureSuccess(service.deleteLetter(requireBearer(), "eq.$id"))
        }
    }

    suspend fun createAlbum(title: String, description: String, category: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val service = api ?: error("Sin conexión.")
            ensureSuccess(service.createAlbum(requireBearer(), AlbumUpsertDto(title.trim(), description.trim(), category.trim())))
        }
    }

    suspend fun deleteAlbum(id: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val service = api ?: error("Sin conexión.")
            ensureSuccess(service.deleteAlbum(requireBearer(), "eq.$id"))
        }
    }

    suspend fun upsertMemory(
        id: String?,
        albumId: String?,
        title: String,
        description: String,
        imagePath: String,
        memoryDate: String,
        category: String,
        sortOrder: Int
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val service = api ?: error("Sin conexión.")
            val bearer = requireBearer()
            val dto = MemoryUpsertDto(albumId, title.trim(), description.trim(), imagePath, memoryDate, category.trim(), sortOrder)
            val res = if (id == null) service.createMemory(bearer, dto) else service.updateMemory(bearer, "eq.$id", dto)
            ensureSuccess(res)
        }
    }

    suspend fun deleteMemory(id: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val service = api ?: error("Sin conexión.")
            ensureSuccess(service.deleteMemory(requireBearer(), "eq.$id"))
        }
    }

    suspend fun upsertFlower(
        id: String?,
        name: String,
        speciesKey: String,
        meaning: String,
        hiddenMessage: String,
        isActive: Boolean,
        sortOrder: Int
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val service = api ?: error("Sin conexión.")
            val bearer = requireBearer()
            val dto = FlowerUpsertDto(name.trim(), speciesKey, meaning.trim(), hiddenMessage.trim(), isActive, sortOrder)
            val res = if (id == null) service.createFlower(bearer, dto) else service.updateFlower(bearer, "eq.$id", dto)
            ensureSuccess(res)
        }
    }

    suspend fun deleteFlower(id: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val service = api ?: error("Sin conexión.")
            ensureSuccess(service.deleteFlower(requireBearer(), "eq.$id"))
        }
    }

    suspend fun upsertSurprise(
        id: String?,
        title: String,
        description: String,
        unlockType: SurpriseUnlockType,
        unlockAt: String?,
        riddleQuestion: String?,
        riddlePlainAnswer: String?,
        contentType: String,
        contentText: String?,
        contentMediaPath: String?,
        isActive: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val service = api ?: error("Sin conexión.")
            val res = service.adminUpsertSurprise(
                requireBearer(),
                AdminUpsertSurpriseRequest(
                    id = id,
                    title = title.trim(),
                    description = description.trim(),
                    unlockType = unlockType.raw,
                    unlockAt = unlockAt?.takeIf { it.isNotBlank() },
                    riddleQuestion = riddleQuestion?.takeIf { it.isNotBlank() },
                    riddlePlainAnswer = riddlePlainAnswer?.takeIf { it.isNotBlank() },
                    contentType = contentType,
                    contentText = contentText,
                    contentMediaPath = contentMediaPath,
                    isActive = isActive
                )
            )
            ensureSuccess(res)
        }
    }

    suspend fun deleteSurprise(id: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val service = api ?: error("Sin conexión.")
            ensureSuccess(service.deleteSurprise(requireBearer(), "eq.$id"))
        }
    }

    suspend fun createPlaylist(title: String, description: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val service = api ?: error("Sin conexión.")
            ensureSuccess(service.createPlaylist(requireBearer(), PlaylistUpsertDto(title.trim(), description.trim())))
        }
    }

    suspend fun upsertTrack(
        id: String?,
        playlistId: String?,
        title: String,
        artist: String,
        audioPath: String?,
        externalUrl: String?,
        coverImagePath: String?,
        isFeatured: Boolean,
        sortOrder: Int
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val service = api ?: error("Sin conexión.")
            val bearer = requireBearer()
            val dto = TrackUpsertDto(
                playlistId = playlistId,
                title = title.trim(),
                artist = artist.trim(),
                audioPath = audioPath,
                externalUrl = externalUrl?.takeIf { it.isNotBlank() },
                coverImagePath = coverImagePath,
                isFeatured = isFeatured,
                sortOrder = sortOrder
            )
            val res = if (id == null) service.createTrack(bearer, dto) else service.updateTrack(bearer, "eq.$id", dto)
            ensureSuccess(res)
        }
    }

    suspend fun deleteTrack(id: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val service = api ?: error("Sin conexión.")
            ensureSuccess(service.deleteTrack(requireBearer(), "eq.$id"))
        }
    }

    suspend fun createSpecialEvent(
        title: String,
        description: String,
        eventDateIso: String,
        eventType: String,
        specialMessage: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val service = api ?: error("Sin conexión.")
            ensureSuccess(
                service.createSpecialEvent(
                    requireBearer(),
                    SpecialEventUpsertDto(title.trim(), description.trim(), eventDateIso, eventType, specialMessage.trim())
                )
            )
        }
    }

    suspend fun deleteSpecialEvent(id: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val service = api ?: error("Sin conexión.")
            ensureSuccess(service.deleteSpecialEvent(requireBearer(), "eq.$id"))
        }
    }

    suspend fun updateAppSettings(settings: AppSettingsModel): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val service = api ?: error("Sin conexión.")
            ensureSuccess(
                service.updateAppSettings(
                    requireBearer(),
                    AppSettingsDto(
                        id = 1,
                        appTitle = settings.appTitle.trim(),
                        welcomeSubtitle = settings.welcomeSubtitle.trim(),
                        dailyMessage = settings.dailyMessage.trim(),
                        themeAccent = settings.themeAccentHex,
                        starIntensity = settings.starIntensity,
                        backgroundStyle = settings.backgroundStyle,
                        timezone = settings.timezone,
                        modulesVisibility = ModulesVisibilityDto(
                            letters = settings.modulesVisibility.letters,
                            memories = settings.modulesVisibility.memories,
                            garden = settings.modulesVisibility.garden,
                            surprises = settings.modulesVisibility.surprises,
                            music = settings.modulesVisibility.music,
                            calendar = settings.modulesVisibility.calendar
                        )
                    )
                )
            )
        }
    }

    suspend fun loadAdminPanelData(): Result<Triple<AdminDashboardStats, List<ManagedUserItem>, List<ActivityLogItem>>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val service = api ?: error("Sin conexión.")
                val bearer = requireBearer()
                val statsRes = service.getAdminDashboardStats(bearer)
                ensureSuccess(statsRes)
                val s = statsRes.body()!!
                val stats = AdminDashboardStats(
                    totalLetters = s.totalLetters,
                    publishedLetters = s.publishedLetters,
                    scheduledLetters = s.scheduledLetters,
                    totalMemories = s.totalMemories,
                    totalAlbums = s.totalAlbums,
                    totalSurprises = s.totalSurprises,
                    unlockedSurprises = s.unlockedSurprises,
                    activeFlowers = s.activeFlowers,
                    totalTracks = s.totalTracks
                )
                val users = service.getManagedUsers(bearer).body().orEmpty().map {
                    ManagedUserItem(it.userId, it.email, it.displayName, UserRole.fromRemote(it.role), it.status, it.lastActiveAt)
                }
                val logs = service.getRecentActivityLogs(bearer).body().orEmpty().map {
                    ActivityLogItem(it.id, it.userId, it.action, it.entityType, it.entityId, it.createdAt)
                }
                Triple(stats, users, logs)
            }
        }

    suspend fun updateManagedUserStatus(targetUserId: String, newStatus: String, revokeSessions: Boolean): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val service = api ?: error("Sin conexión.")
                ensureSuccess(
                    service.adminUpdateUserStatus(
                        requireBearer(),
                        AdminUpdateUserRequest(targetUserId, newStatus, revokeSessions)
                    )
                )
            }
        }

    private fun <T> ensureSuccess(response: Response<T>) {
        if (!response.isSuccessful) {
            when (response.code()) {
                401 -> error("Tu sesión expiró. Vuelve a iniciar sesión.")
                403 -> error("No tienes permisos para realizar esta acción.")
                else -> error("Error del servidor (${response.code()}). Intenta nuevamente.")
            }
        }
    }

    private fun AppSettingsDto.toDomain() = AppSettingsModel(
        appTitle = appTitle,
        welcomeSubtitle = welcomeSubtitle,
        dailyMessage = dailyMessage,
        themeAccentHex = themeAccent,
        starIntensity = starIntensity,
        backgroundStyle = backgroundStyle,
        timezone = timezone,
        modulesVisibility = ModulesVisibility(
            letters = modulesVisibility.letters,
            memories = modulesVisibility.memories,
            garden = modulesVisibility.garden,
            surprises = modulesVisibility.surprises,
            music = modulesVisibility.music,
            calendar = modulesVisibility.calendar
        )
    )
}
