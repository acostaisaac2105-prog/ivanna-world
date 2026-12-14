package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class AuthSignInRequest(
    val email: String,
    val password: String
)

@JsonClass(generateAdapter = true)
data class AuthRecoverRequest(
    val email: String
)

@JsonClass(generateAdapter = true)
data class AuthRefreshRequest(
    @Json(name = "refresh_token") val refreshToken: String
)

@JsonClass(generateAdapter = true)
data class AuthUserDto(
    val id: String,
    val email: String? = null
)

@JsonClass(generateAdapter = true)
data class AuthTokenResponse(
    @Json(name = "access_token") val accessToken: String,
    @Json(name = "refresh_token") val refreshToken: String,
    @Json(name = "expires_in") val expiresIn: Long = 3600L,
    val user: AuthUserDto? = null
)

@JsonClass(generateAdapter = true)
data class SessionContextResponse(
    @Json(name = "user_id") val userId: String,
    val email: String = "",
    @Json(name = "display_name") val displayName: String = "Ivanna",
    val status: String = "active",
    val role: String = "USER",
    @Json(name = "server_time") val serverTime: String = ""
)

@JsonClass(generateAdapter = true)
data class LetterDto(
    val id: String,
    val title: String,
    val body: String,
    @Json(name = "cover_image_path") val coverImagePath: String? = null,
    val status: String = "draft",
    @Json(name = "published_at") val publishedAt: String? = null,
    @Json(name = "author_id") val authorId: String? = null,
    @Json(name = "created_at") val createdAt: String = ""
)

@JsonClass(generateAdapter = true)
data class LetterUpsertDto(
    val title: String,
    val body: String,
    @Json(name = "cover_image_path") val coverImagePath: String? = null,
    val status: String,
    @Json(name = "published_at") val publishedAt: String? = null,
    @Json(name = "author_id") val authorId: String? = null
)

@JsonClass(generateAdapter = true)
data class LetterFavoriteDto(
    val id: String? = null,
    @Json(name = "user_id") val userId: String,
    @Json(name = "letter_id") val letterId: String
)

@JsonClass(generateAdapter = true)
data class AlbumDto(
    val id: String,
    val title: String,
    val description: String = "",
    val category: String = "Momentos",
    @Json(name = "cover_image_path") val coverImagePath: String? = null,
    @Json(name = "sort_order") val sortOrder: Int = 0
)

@JsonClass(generateAdapter = true)
data class AlbumUpsertDto(
    val title: String,
    val description: String,
    val category: String,
    @Json(name = "cover_image_path") val coverImagePath: String? = null,
    @Json(name = "sort_order") val sortOrder: Int = 0
)

@JsonClass(generateAdapter = true)
data class MemoryDto(
    val id: String,
    @Json(name = "album_id") val albumId: String? = null,
    val title: String,
    val description: String = "",
    @Json(name = "image_path") val imagePath: String,
    @Json(name = "memory_date") val memoryDate: String = "",
    val category: String = "Recuerdo",
    @Json(name = "sort_order") val sortOrder: Int = 0
)

@JsonClass(generateAdapter = true)
data class MemoryUpsertDto(
    @Json(name = "album_id") val albumId: String? = null,
    val title: String,
    val description: String,
    @Json(name = "image_path") val imagePath: String,
    @Json(name = "memory_date") val memoryDate: String,
    val category: String,
    @Json(name = "sort_order") val sortOrder: Int = 0
)

@JsonClass(generateAdapter = true)
data class MemoryFavoriteDto(
    val id: String? = null,
    @Json(name = "user_id") val userId: String,
    @Json(name = "memory_id") val memoryId: String
)

@JsonClass(generateAdapter = true)
data class FlowerDto(
    val id: String,
    val name: String,
    @Json(name = "species_key") val speciesKey: String,
    val meaning: String = "",
    @Json(name = "hidden_message") val hiddenMessage: String,
    @Json(name = "is_active") val isActive: Boolean = true,
    @Json(name = "sort_order") val sortOrder: Int = 0
)

@JsonClass(generateAdapter = true)
data class FlowerUpsertDto(
    val name: String,
    @Json(name = "species_key") val speciesKey: String,
    val meaning: String,
    @Json(name = "hidden_message") val hiddenMessage: String,
    @Json(name = "is_active") val isActive: Boolean = true,
    @Json(name = "sort_order") val sortOrder: Int = 0
)

@JsonClass(generateAdapter = true)
data class DiscoveredFlowerDto(
    val id: String? = null,
    @Json(name = "user_id") val userId: String,
    @Json(name = "flower_id") val flowerId: String,
    @Json(name = "discovered_at") val discoveredAt: String? = null
)

@JsonClass(generateAdapter = true)
data class SurpriseSafeDto(
    val id: String,
    val title: String,
    val description: String = "",
    @Json(name = "unlock_type") val unlockType: String,
    @Json(name = "unlock_at") val unlockAt: String? = null,
    @Json(name = "riddle_question") val riddleQuestion: String? = null,
    @Json(name = "content_type") val contentType: String = "text",
    @Json(name = "content_text") val contentText: String? = null,
    @Json(name = "content_media_path") val contentMediaPath: String? = null,
    @Json(name = "is_active") val isActive: Boolean = true,
    @Json(name = "is_unlocked") val isUnlocked: Boolean = false,
    @Json(name = "server_time") val serverTime: String = ""
)

@JsonClass(generateAdapter = true)
data class VerifyRiddleRequest(
    @Json(name = "p_surprise_id") val surpriseId: String,
    @Json(name = "p_answer") val answer: String
)

@JsonClass(generateAdapter = true)
data class VerifyRiddleResponse(
    val unlocked: Boolean = false,
    val message: String = "",
    @Json(name = "server_time") val serverTime: String = ""
)

@JsonClass(generateAdapter = true)
data class AdminUpsertSurpriseRequest(
    @Json(name = "p_id") val id: String? = null,
    @Json(name = "p_title") val title: String,
    @Json(name = "p_description") val description: String,
    @Json(name = "p_unlock_type") val unlockType: String,
    @Json(name = "p_unlock_at") val unlockAt: String? = null,
    @Json(name = "p_riddle_question") val riddleQuestion: String? = null,
    @Json(name = "p_riddle_plain_answer") val riddlePlainAnswer: String? = null,
    @Json(name = "p_content_type") val contentType: String,
    @Json(name = "p_content_text") val contentText: String? = null,
    @Json(name = "p_content_media_path") val contentMediaPath: String? = null,
    @Json(name = "p_is_active") val isActive: Boolean = true
)

@JsonClass(generateAdapter = true)
data class PlaylistDto(
    val id: String,
    val title: String,
    val description: String = "",
    @Json(name = "cover_image_path") val coverImagePath: String? = null
)

@JsonClass(generateAdapter = true)
data class PlaylistUpsertDto(
    val title: String,
    val description: String,
    @Json(name = "cover_image_path") val coverImagePath: String? = null
)

@JsonClass(generateAdapter = true)
data class TrackDto(
    val id: String,
    @Json(name = "playlist_id") val playlistId: String? = null,
    val title: String,
    val artist: String = "Para Ivanna",
    @Json(name = "audio_path") val audioPath: String? = null,
    @Json(name = "external_url") val externalUrl: String? = null,
    @Json(name = "cover_image_path") val coverImagePath: String? = null,
    @Json(name = "duration_seconds") val durationSeconds: Int = 0,
    @Json(name = "is_featured") val isFeatured: Boolean = false,
    @Json(name = "sort_order") val sortOrder: Int = 0
)

@JsonClass(generateAdapter = true)
data class TrackUpsertDto(
    @Json(name = "playlist_id") val playlistId: String? = null,
    val title: String,
    val artist: String,
    @Json(name = "audio_path") val audioPath: String? = null,
    @Json(name = "external_url") val externalUrl: String? = null,
    @Json(name = "cover_image_path") val coverImagePath: String? = null,
    @Json(name = "duration_seconds") val durationSeconds: Int = 0,
    @Json(name = "is_featured") val isFeatured: Boolean = false,
    @Json(name = "sort_order") val sortOrder: Int = 0
)

@JsonClass(generateAdapter = true)
data class SpecialEventDto(
    val id: String,
    val title: String,
    val description: String = "",
    @Json(name = "event_date") val eventDate: String,
    @Json(name = "event_type") val eventType: String = "especial",
    @Json(name = "special_message") val specialMessage: String = "",
    @Json(name = "related_surprise_id") val relatedSurpriseId: String? = null
)

@JsonClass(generateAdapter = true)
data class SpecialEventUpsertDto(
    val title: String,
    val description: String,
    @Json(name = "event_date") val eventDate: String,
    @Json(name = "event_type") val eventType: String,
    @Json(name = "special_message") val specialMessage: String,
    @Json(name = "related_surprise_id") val relatedSurpriseId: String? = null
)

@JsonClass(generateAdapter = true)
data class UserPreferencesDto(
    @Json(name = "user_id") val userId: String,
    @Json(name = "reduce_animations") val reduceAnimations: Boolean = false,
    @Json(name = "auto_play_music") val autoPlayMusic: Boolean = false,
    @Json(name = "music_volume") val musicVolume: Float = 0.85f,
    @Json(name = "favorite_ambient_note") val favoriteAmbientNote: String = ""
)

@JsonClass(generateAdapter = true)
data class ModulesVisibilityDto(
    val letters: Boolean = true,
    val memories: Boolean = true,
    val garden: Boolean = true,
    val surprises: Boolean = true,
    val music: Boolean = true,
    val calendar: Boolean = true
)

@JsonClass(generateAdapter = true)
data class AppSettingsDto(
    val id: Int = 1,
    @Json(name = "app_title") val appTitle: String = "IVANNA WORLD",
    @Json(name = "welcome_subtitle") val welcomeSubtitle: String = "DE ISAAC PARA IVANNA",
    @Json(name = "daily_message") val dailyMessage: String = "",
    @Json(name = "theme_accent") val themeAccent: String = "#2563EB",
    @Json(name = "star_intensity") val starIntensity: Float = 1.0f,
    @Json(name = "background_style") val backgroundStyle: String = "nebula_azul",
    val timezone: String = "America/Mexico_City",
    @Json(name = "modules_visibility") val modulesVisibility: ModulesVisibilityDto = ModulesVisibilityDto()
)

@JsonClass(generateAdapter = true)
data class AdminDashboardStatsDto(
    @Json(name = "total_letters") val totalLetters: Int = 0,
    @Json(name = "published_letters") val publishedLetters: Int = 0,
    @Json(name = "scheduled_letters") val scheduledLetters: Int = 0,
    @Json(name = "total_memories") val totalMemories: Int = 0,
    @Json(name = "total_albums") val totalAlbums: Int = 0,
    @Json(name = "total_surprises") val totalSurprises: Int = 0,
    @Json(name = "unlocked_surprises") val unlockedSurprises: Int = 0,
    @Json(name = "active_flowers") val activeFlowers: Int = 0,
    @Json(name = "total_tracks") val totalTracks: Int = 0
)

@JsonClass(generateAdapter = true)
data class ManagedUserDto(
    @Json(name = "user_id") val userId: String,
    val email: String = "",
    @Json(name = "display_name") val displayName: String = "",
    val role: String = "USER",
    val status: String = "active",
    @Json(name = "last_active_at") val lastActiveAt: String? = null
)

@JsonClass(generateAdapter = true)
data class AdminUpdateUserRequest(
    @Json(name = "p_target_user_id") val targetUserId: String,
    @Json(name = "p_status") val status: String,
    @Json(name = "p_revoke_sessions") val revokeSessions: Boolean = false
)

@JsonClass(generateAdapter = true)
data class ActivityLogDto(
    val id: String = "",
    @Json(name = "user_id") val userId: String? = null,
    val action: String = "",
    @Json(name = "entity_type") val entityType: String = "",
    @Json(name = "entity_id") val entityId: String? = null,
    @Json(name = "created_at") val createdAt: String = ""
)

@JsonClass(generateAdapter = true)
data class ActivityLogInsertDto(
    @Json(name = "user_id") val userId: String,
    val action: String,
    @Json(name = "entity_type") val entityType: String,
    @Json(name = "entity_id") val entityId: String? = null
)

@JsonClass(generateAdapter = true)
data class SignUrlRequest(
    val expiresIn: Int = 3600
)

@JsonClass(generateAdapter = true)
data class SignUrlResponse(
    val signedURL: String
)
