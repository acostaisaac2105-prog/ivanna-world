package com.example.domain.model

enum class UserRole {
    USER,
    ADMIN;

    companion object {
        fun fromRemote(value: String?): UserRole =
            if (value.equals("ADMIN", ignoreCase = true)) ADMIN else USER
    }
}

enum class LetterStatus(val raw: String, val label: String) {
    DRAFT("draft", "Borrador"),
    SCHEDULED("scheduled", "Programada"),
    PUBLISHED("published", "Publicada");

    companion object {
        fun fromRemote(value: String?): LetterStatus =
            entries.firstOrNull { it.raw.equals(value, ignoreCase = true) } ?: DRAFT
    }
}

enum class SurpriseUnlockType(val raw: String, val label: String) {
    DATE("date", "Por fecha"),
    RIDDLE("riddle", "Por acertijo"),
    HYBRID("hybrid", "Híbrida (Fecha + Acertijo)");

    companion object {
        fun fromRemote(value: String?): SurpriseUnlockType =
            entries.firstOrNull { it.raw.equals(value, ignoreCase = true) } ?: DATE
    }
}

data class UserSession(
    val userId: String,
    val email: String,
    val displayName: String,
    val role: UserRole,
    val status: String,
    val serverTimeIso: String
) {
    val isAdmin: Boolean get() = role == UserRole.ADMIN
    val isSuspended: Boolean get() = status.equals("suspended", ignoreCase = true)
}

data class LetterItem(
    val id: String,
    val title: String,
    val body: String,
    val coverImagePath: String?,
    val resolvedCoverUrl: String? = null,
    val status: LetterStatus,
    val publishedAt: String?,
    val createdAt: String,
    val isFavorite: Boolean = false
)

data class AlbumItem(
    val id: String,
    val title: String,
    val description: String,
    val category: String,
    val coverImagePath: String?,
    val resolvedCoverUrl: String? = null,
    val sortOrder: Int = 0
)

data class MemoryItem(
    val id: String,
    val albumId: String?,
    val title: String,
    val description: String,
    val imagePath: String,
    val resolvedImageUrl: String? = null,
    val memoryDate: String,
    val category: String,
    val sortOrder: Int = 0,
    val isFavorite: Boolean = false
)

data class FlowerItem(
    val id: String,
    val name: String,
    val speciesKey: String,
    val meaning: String,
    val hiddenMessage: String,
    val isActive: Boolean,
    val sortOrder: Int,
    val isDiscovered: Boolean = false,
    val discoveredAt: String? = null
)

data class SurpriseItem(
    val id: String,
    val title: String,
    val description: String,
    val unlockType: SurpriseUnlockType,
    val unlockAt: String?,
    val riddleQuestion: String?,
    val contentType: String,
    val contentText: String?,
    val contentMediaPath: String?,
    val resolvedMediaUrl: String? = null,
    val isActive: Boolean,
    val isUnlocked: Boolean,
    val serverTimeIso: String
)

data class PlaylistItem(
    val id: String,
    val title: String,
    val description: String,
    val coverImagePath: String?,
    val resolvedCoverUrl: String? = null
)

data class TrackItem(
    val id: String,
    val playlistId: String?,
    val title: String,
    val artist: String,
    val audioPath: String?,
    val externalUrl: String?,
    val resolvedAudioUrl: String? = null,
    val coverImagePath: String?,
    val resolvedCoverUrl: String? = null,
    val durationSeconds: Int,
    val isFeatured: Boolean,
    val sortOrder: Int
)

data class SpecialEventItem(
    val id: String,
    val title: String,
    val description: String,
    val eventDate: String,
    val eventType: String,
    val specialMessage: String,
    val relatedSurpriseId: String?
)

data class UserPreferencesModel(
    val reduceAnimations: Boolean = false,
    val autoPlayMusic: Boolean = false,
    val musicVolume: Float = 0.85f,
    val favoriteAmbientNote: String = ""
)

data class ModulesVisibility(
    val letters: Boolean = true,
    val memories: Boolean = true,
    val garden: Boolean = true,
    val surprises: Boolean = true,
    val music: Boolean = true,
    val calendar: Boolean = true
)

data class AppSettingsModel(
    val appTitle: String = "IVANNA WORLD",
    val welcomeSubtitle: String = "DE ISAAC PARA IVANNA",
    val dailyMessage: String = "Cada estrella en este cielo privado guarda algo pensado solo para ti.",
    val themeAccentHex: String = "#2563EB",
    val starIntensity: Float = 1.0f,
    val backgroundStyle: String = "nebula_azul",
    val timezone: String = "America/Mexico_City",
    val modulesVisibility: ModulesVisibility = ModulesVisibility()
)

data class AdminDashboardStats(
    val totalLetters: Int = 0,
    val publishedLetters: Int = 0,
    val scheduledLetters: Int = 0,
    val totalMemories: Int = 0,
    val totalAlbums: Int = 0,
    val totalSurprises: Int = 0,
    val unlockedSurprises: Int = 0,
    val activeFlowers: Int = 0,
    val totalTracks: Int = 0
)

data class ManagedUserItem(
    val userId: String,
    val email: String,
    val displayName: String,
    val role: UserRole,
    val status: String,
    val lastActiveAt: String?
)

data class ActivityLogItem(
    val id: String,
    val userId: String?,
    val action: String,
    val entityType: String,
    val entityId: String?,
    val createdAt: String
)

sealed interface UiResult<out T> {
    data object Loading : UiResult<Nothing>
    data class Success<T>(val data: T) : UiResult<T>
    data class Error(val message: String) : UiResult<Nothing>
}
