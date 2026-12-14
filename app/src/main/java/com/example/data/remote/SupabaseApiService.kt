package com.example.data.remote

import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface SupabaseApiService {

    // ---- AUTH ----
    @POST("auth/v1/token?grant_type=password")
    suspend fun signInWithPassword(
        @Body body: AuthSignInRequest
    ): Response<AuthTokenResponse>

    @POST("auth/v1/token?grant_type=refresh_token")
    suspend fun refreshSession(
        @Body body: AuthRefreshRequest
    ): Response<AuthTokenResponse>

    @POST("auth/v1/recover")
    suspend fun recoverPassword(
        @Body body: AuthRecoverRequest
    ): Response<Unit>

    @POST("auth/v1/logout")
    suspend fun signOut(
        @Header("Authorization") bearerToken: String
    ): Response<Unit>

    // ---- SESSION & ROLES RPC ----
    @POST("rest/v1/rpc/get_my_session_context")
    suspend fun getSessionContext(
        @Header("Authorization") bearerToken: String
    ): Response<SessionContextResponse>

    // ---- LETTERS ----
    @GET("rest/v1/letters?select=*&order=published_at.desc.nullslast,created_at.desc")
    suspend fun getLetters(
        @Header("Authorization") bearerToken: String
    ): Response<List<LetterDto>>

    @Headers("Prefer: return=representation")
    @POST("rest/v1/letters")
    suspend fun createLetter(
        @Header("Authorization") bearerToken: String,
        @Body body: LetterUpsertDto
    ): Response<List<LetterDto>>

    @Headers("Prefer: return=representation")
    @PATCH("rest/v1/letters")
    suspend fun updateLetter(
        @Header("Authorization") bearerToken: String,
        @Query("id") idEq: String,
        @Body body: LetterUpsertDto
    ): Response<List<LetterDto>>

    @DELETE("rest/v1/letters")
    suspend fun deleteLetter(
        @Header("Authorization") bearerToken: String,
        @Query("id") idEq: String
    ): Response<Unit>

    @GET("rest/v1/letter_favorites?select=*")
    suspend fun getLetterFavorites(
        @Header("Authorization") bearerToken: String
    ): Response<List<LetterFavoriteDto>>

    @POST("rest/v1/letter_favorites")
    suspend fun addLetterFavorite(
        @Header("Authorization") bearerToken: String,
        @Body body: LetterFavoriteDto
    ): Response<Unit>

    @DELETE("rest/v1/letter_favorites")
    suspend fun removeLetterFavorite(
        @Header("Authorization") bearerToken: String,
        @Query("user_id") userIdEq: String,
        @Query("letter_id") letterIdEq: String
    ): Response<Unit>

    // ---- ALBUMS & MEMORIES ----
    @GET("rest/v1/albums?select=*&order=sort_order.asc,created_at.desc")
    suspend fun getAlbums(
        @Header("Authorization") bearerToken: String
    ): Response<List<AlbumDto>>

    @Headers("Prefer: return=representation")
    @POST("rest/v1/albums")
    suspend fun createAlbum(
        @Header("Authorization") bearerToken: String,
        @Body body: AlbumUpsertDto
    ): Response<List<AlbumDto>>

    @DELETE("rest/v1/albums")
    suspend fun deleteAlbum(
        @Header("Authorization") bearerToken: String,
        @Query("id") idEq: String
    ): Response<Unit>

    @GET("rest/v1/memories?select=*&order=sort_order.asc,memory_date.desc")
    suspend fun getMemories(
        @Header("Authorization") bearerToken: String
    ): Response<List<MemoryDto>>

    @Headers("Prefer: return=representation")
    @POST("rest/v1/memories")
    suspend fun createMemory(
        @Header("Authorization") bearerToken: String,
        @Body body: MemoryUpsertDto
    ): Response<List<MemoryDto>>

    @Headers("Prefer: return=representation")
    @PATCH("rest/v1/memories")
    suspend fun updateMemory(
        @Header("Authorization") bearerToken: String,
        @Query("id") idEq: String,
        @Body body: MemoryUpsertDto
    ): Response<List<MemoryDto>>

    @DELETE("rest/v1/memories")
    suspend fun deleteMemory(
        @Header("Authorization") bearerToken: String,
        @Query("id") idEq: String
    ): Response<Unit>

    @GET("rest/v1/memory_favorites?select=*")
    suspend fun getMemoryFavorites(
        @Header("Authorization") bearerToken: String
    ): Response<List<MemoryFavoriteDto>>

    @POST("rest/v1/memory_favorites")
    suspend fun addMemoryFavorite(
        @Header("Authorization") bearerToken: String,
        @Body body: MemoryFavoriteDto
    ): Response<Unit>

    @DELETE("rest/v1/memory_favorites")
    suspend fun removeMemoryFavorite(
        @Header("Authorization") bearerToken: String,
        @Query("user_id") userIdEq: String,
        @Query("memory_id") memoryIdEq: String
    ): Response<Unit>

    // ---- GARDEN & FLOWERS ----
    @GET("rest/v1/flowers?select=*&order=sort_order.asc")
    suspend fun getFlowers(
        @Header("Authorization") bearerToken: String
    ): Response<List<FlowerDto>>

    @Headers("Prefer: return=representation")
    @POST("rest/v1/flowers")
    suspend fun createFlower(
        @Header("Authorization") bearerToken: String,
        @Body body: FlowerUpsertDto
    ): Response<List<FlowerDto>>

    @Headers("Prefer: return=representation")
    @PATCH("rest/v1/flowers")
    suspend fun updateFlower(
        @Header("Authorization") bearerToken: String,
        @Query("id") idEq: String,
        @Body body: FlowerUpsertDto
    ): Response<List<FlowerDto>>

    @DELETE("rest/v1/flowers")
    suspend fun deleteFlower(
        @Header("Authorization") bearerToken: String,
        @Query("id") idEq: String
    ): Response<Unit>

    @GET("rest/v1/discovered_flowers?select=*")
    suspend fun getDiscoveredFlowers(
        @Header("Authorization") bearerToken: String
    ): Response<List<DiscoveredFlowerDto>>

    @Headers("Prefer: resolution=ignore-duplicates")
    @POST("rest/v1/discovered_flowers")
    suspend fun discoverFlower(
        @Header("Authorization") bearerToken: String,
        @Body body: DiscoveredFlowerDto
    ): Response<Unit>

    // ---- SURPRISES ----
    @POST("rest/v1/rpc/get_surprises_safe")
    suspend fun getSurprisesSafe(
        @Header("Authorization") bearerToken: String
    ): Response<List<SurpriseSafeDto>>

    @POST("rest/v1/rpc/verify_surprise_riddle")
    suspend fun verifySurpriseRiddle(
        @Header("Authorization") bearerToken: String,
        @Body body: VerifyRiddleRequest
    ): Response<VerifyRiddleResponse>

    @POST("rest/v1/rpc/admin_upsert_surprise")
    suspend fun adminUpsertSurprise(
        @Header("Authorization") bearerToken: String,
        @Body body: AdminUpsertSurpriseRequest
    ): Response<String>

    @DELETE("rest/v1/surprises")
    suspend fun deleteSurprise(
        @Header("Authorization") bearerToken: String,
        @Query("id") idEq: String
    ): Response<Unit>

    // ---- MUSIC ----
    @GET("rest/v1/playlists?select=*&order=created_at.desc")
    suspend fun getPlaylists(
        @Header("Authorization") bearerToken: String
    ): Response<List<PlaylistDto>>

    @Headers("Prefer: return=representation")
    @POST("rest/v1/playlists")
    suspend fun createPlaylist(
        @Header("Authorization") bearerToken: String,
        @Body body: PlaylistUpsertDto
    ): Response<List<PlaylistDto>>

    @DELETE("rest/v1/playlists")
    suspend fun deletePlaylist(
        @Header("Authorization") bearerToken: String,
        @Query("id") idEq: String
    ): Response<Unit>

    @GET("rest/v1/tracks?select=*&order=is_featured.desc,sort_order.asc,created_at.desc")
    suspend fun getTracks(
        @Header("Authorization") bearerToken: String
    ): Response<List<TrackDto>>

    @Headers("Prefer: return=representation")
    @POST("rest/v1/tracks")
    suspend fun createTrack(
        @Header("Authorization") bearerToken: String,
        @Body body: TrackUpsertDto
    ): Response<List<TrackDto>>

    @Headers("Prefer: return=representation")
    @PATCH("rest/v1/tracks")
    suspend fun updateTrack(
        @Header("Authorization") bearerToken: String,
        @Query("id") idEq: String,
        @Body body: TrackUpsertDto
    ): Response<List<TrackDto>>

    @DELETE("rest/v1/tracks")
    suspend fun deleteTrack(
        @Header("Authorization") bearerToken: String,
        @Query("id") idEq: String
    ): Response<Unit>

    // ---- CALENDAR SPECIAL EVENTS ----
    @GET("rest/v1/special_events?select=*&order=event_date.asc")
    suspend fun getSpecialEvents(
        @Header("Authorization") bearerToken: String
    ): Response<List<SpecialEventDto>>

    @Headers("Prefer: return=representation")
    @POST("rest/v1/special_events")
    suspend fun createSpecialEvent(
        @Header("Authorization") bearerToken: String,
        @Body body: SpecialEventUpsertDto
    ): Response<List<SpecialEventDto>>

    @DELETE("rest/v1/special_events")
    suspend fun deleteSpecialEvent(
        @Header("Authorization") bearerToken: String,
        @Query("id") idEq: String
    ): Response<Unit>

    // ---- PREFERENCES & SETTINGS ----
    @GET("rest/v1/user_preferences?select=*")
    suspend fun getUserPreferences(
        @Header("Authorization") bearerToken: String,
        @Query("user_id") userIdEq: String
    ): Response<List<UserPreferencesDto>>

    @Headers("Prefer: resolution=merge-duplicates")
    @POST("rest/v1/user_preferences")
    suspend fun upsertUserPreferences(
        @Header("Authorization") bearerToken: String,
        @Body body: UserPreferencesDto
    ): Response<Unit>

    @GET("rest/v1/app_settings?select=*&id=eq.1")
    suspend fun getAppSettings(
        @Header("Authorization") bearerToken: String
    ): Response<List<AppSettingsDto>>

    @PATCH("rest/v1/app_settings?id=eq.1")
    suspend fun updateAppSettings(
        @Header("Authorization") bearerToken: String,
        @Body body: AppSettingsDto
    ): Response<Unit>

    // ---- ADMIN & LOGS ----
    @POST("rest/v1/rpc/admin_dashboard_stats")
    suspend fun getAdminDashboardStats(
        @Header("Authorization") bearerToken: String
    ): Response<AdminDashboardStatsDto>

    @POST("rest/v1/rpc/admin_list_users")
    suspend fun getManagedUsers(
        @Header("Authorization") bearerToken: String
    ): Response<List<ManagedUserDto>>

    @POST("rest/v1/rpc/admin_update_user_status")
    suspend fun adminUpdateUserStatus(
        @Header("Authorization") bearerToken: String,
        @Body body: AdminUpdateUserRequest
    ): Response<Unit>

    @GET("rest/v1/activity_logs?select=*&order=created_at.desc&limit=30")
    suspend fun getRecentActivityLogs(
        @Header("Authorization") bearerToken: String
    ): Response<List<ActivityLogDto>>

    @POST("rest/v1/activity_logs")
    suspend fun insertActivityLog(
        @Header("Authorization") bearerToken: String,
        @Body body: ActivityLogInsertDto
    ): Response<Unit>

    // ---- STORAGE ----
    @PUT("storage/v1/object/{bucket}/{path}")
    suspend fun uploadObject(
        @Header("Authorization") bearerToken: String,
        @Header("Content-Type") contentType: String,
        @Header("x-upsert") upsert: String = "true",
        @Path("bucket") bucket: String,
        @Path(value = "path", encoded = true) objectPath: String,
        @Body body: RequestBody
    ): Response<Unit>

    @POST("storage/v1/object/sign/{bucket}/{path}")
    suspend fun signObjectUrl(
        @Header("Authorization") bearerToken: String,
        @Path("bucket") bucket: String,
        @Path(value = "path", encoded = true) objectPath: String,
        @Body body: SignUrlRequest = SignUrlRequest(3600)
    ): Response<SignUrlResponse>
}
