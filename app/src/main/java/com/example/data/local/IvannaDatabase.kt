package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase

@Entity(tableName = "cached_letters")
data class CachedLetterEntity(
    @PrimaryKey val id: String,
    val title: String,
    val body: String,
    val coverImagePath: String?,
    val status: String,
    val publishedAt: String?,
    val createdAt: String,
    val isFavorite: Boolean
)

@Entity(tableName = "cached_albums")
data class CachedAlbumEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val category: String,
    val coverImagePath: String?,
    val sortOrder: Int
)

@Entity(tableName = "cached_memories")
data class CachedMemoryEntity(
    @PrimaryKey val id: String,
    val albumId: String?,
    val title: String,
    val description: String,
    val imagePath: String,
    val memoryDate: String,
    val category: String,
    val sortOrder: Int,
    val isFavorite: Boolean
)

@Entity(tableName = "cached_flowers")
data class CachedFlowerEntity(
    @PrimaryKey val id: String,
    val name: String,
    val speciesKey: String,
    val meaning: String,
    val hiddenMessage: String,
    val isActive: Boolean,
    val sortOrder: Int,
    val isDiscovered: Boolean,
    val discoveredAt: String?
)

@Entity(tableName = "cached_tracks")
data class CachedTrackEntity(
    @PrimaryKey val id: String,
    val playlistId: String?,
    val title: String,
    val artist: String,
    val audioPath: String?,
    val externalUrl: String?,
    val coverImagePath: String?,
    val durationSeconds: Int,
    val isFeatured: Boolean,
    val sortOrder: Int
)

@Entity(tableName = "cached_events")
data class CachedEventEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val eventDate: String,
    val eventType: String,
    val specialMessage: String,
    val relatedSurpriseId: String?
)

@Entity(tableName = "cached_user_prefs")
data class CachedPrefsEntity(
    @PrimaryKey val userId: String,
    val reduceAnimations: Boolean,
    val autoPlayMusic: Boolean,
    val musicVolume: Float,
    val favoriteAmbientNote: String,
    val pendingSync: Boolean = false
)

@Entity(tableName = "cached_app_settings")
data class CachedAppSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val appTitle: String,
    val welcomeSubtitle: String,
    val dailyMessage: String,
    val themeAccentHex: String,
    val starIntensity: Float,
    val backgroundStyle: String,
    val timezone: String,
    val showLetters: Boolean,
    val showMemories: Boolean,
    val showGarden: Boolean,
    val showSurprises: Boolean,
    val showMusic: Boolean,
    val showCalendar: Boolean
)

@Dao
interface IvannaCacheDao {
    @Query("SELECT * FROM cached_letters ORDER BY publishedAt DESC, createdAt DESC")
    suspend fun getLetters(): List<CachedLetterEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLetters(items: List<CachedLetterEntity>)

    @Query("DELETE FROM cached_letters")
    suspend fun clearLetters()

    @Query("SELECT * FROM cached_albums ORDER BY sortOrder ASC")
    suspend fun getAlbums(): List<CachedAlbumEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAlbums(items: List<CachedAlbumEntity>)

    @Query("DELETE FROM cached_albums")
    suspend fun clearAlbums()

    @Query("SELECT * FROM cached_memories ORDER BY sortOrder ASC, memoryDate DESC")
    suspend fun getMemories(): List<CachedMemoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMemories(items: List<CachedMemoryEntity>)

    @Query("DELETE FROM cached_memories")
    suspend fun clearMemories()

    @Query("SELECT * FROM cached_flowers ORDER BY sortOrder ASC")
    suspend fun getFlowers(): List<CachedFlowerEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFlowers(items: List<CachedFlowerEntity>)

    @Query("DELETE FROM cached_flowers")
    suspend fun clearFlowers()

    @Query("SELECT * FROM cached_tracks ORDER BY isFeatured DESC, sortOrder ASC")
    suspend fun getTracks(): List<CachedTrackEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTracks(items: List<CachedTrackEntity>)

    @Query("DELETE FROM cached_tracks")
    suspend fun clearTracks()

    @Query("SELECT * FROM cached_events ORDER BY eventDate ASC")
    suspend fun getEvents(): List<CachedEventEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEvents(items: List<CachedEventEntity>)

    @Query("DELETE FROM cached_events")
    suspend fun clearEvents()

    @Query("SELECT * FROM cached_user_prefs WHERE userId = :uid LIMIT 1")
    suspend fun getPrefs(uid: String): CachedPrefsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPrefs(prefs: CachedPrefsEntity)

    @Query("SELECT * FROM cached_app_settings WHERE id = 1 LIMIT 1")
    suspend fun getAppSettings(): CachedAppSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAppSettings(settings: CachedAppSettingsEntity)

    @Query("DELETE FROM cached_user_prefs")
    suspend fun clearPrefs()
}

@Database(
    entities = [
        CachedLetterEntity::class,
        CachedAlbumEntity::class,
        CachedMemoryEntity::class,
        CachedFlowerEntity::class,
        CachedTrackEntity::class,
        CachedEventEntity::class,
        CachedPrefsEntity::class,
        CachedAppSettingsEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class IvannaDatabase : RoomDatabase() {
    abstract fun cacheDao(): IvannaCacheDao

    companion object {
        @Volatile
        private var INSTANCE: IvannaDatabase? = null

        fun getInstance(context: Context): IvannaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    IvannaDatabase::class.java,
                    "ivanna_world_offline_cache.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
