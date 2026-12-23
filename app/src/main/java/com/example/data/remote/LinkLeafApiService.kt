package com.example.data.remote

import com.example.data.ClickTrackRequest
import com.example.data.ClickTrackResponse
import com.example.data.IncrementClickRpcRequest
import com.example.data.LinkPreviewMetaDto
import com.example.data.LinkRowDto
import com.example.data.ProfileDto
import com.example.data.ProfileUpdateRequest
import com.example.data.SocialLinkDto
import com.example.data.SupabaseAuthRequest
import com.example.data.SupabaseAuthResponse
import com.example.data.SupabaseLinkIdentityResponse
import com.example.data.SupabasePkceRequest
import com.example.data.SupabaseRecoverRequest
import com.example.data.SupabaseRefreshRequest
import com.example.data.SupabaseUserDto
import com.example.data.UsernameCheckResponse
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

/**
 * Next.js App Router API routes from https://github.com/sahimplanet/Linkleaf:
 * - GET  /api/username/check?u={username}
 * - POST /api/links/{id}/click
 * - GET  /api/link-preview?url={url}
 */
interface LinkLeafApiService {
    @GET("api/username/check")
    suspend fun checkUsername(
        @Query("u") username: String,
    ): Response<UsernameCheckResponse>

    @POST("api/links/{id}/click")
    suspend fun trackLinkClick(
        @Path("id") id: String,
        @Body body: ClickTrackRequest = ClickTrackRequest(),
    ): Response<ClickTrackResponse>

    @GET("api/link-preview")
    suspend fun getLinkPreview(
        @Query("url") url: String,
    ): Response<LinkPreviewMetaDto>
}

/**
 * Supabase Auth + PostgREST + RPC endpoints matching
 * https://github.com/sahimplanet/Linkleaf/supabase/migrations/0001..0004
 */
interface SupabaseApiService {
    @POST("auth/v1/signup")
    suspend fun signUp(
        @Header("apikey") apiKey: String,
        @Body body: SupabaseAuthRequest,
    ): Response<SupabaseAuthResponse>

    @POST("auth/v1/token")
    suspend fun signInWithPassword(
        @Header("apikey") apiKey: String,
        @Query("grant_type") grantType: String = "password",
        @Body body: SupabaseAuthRequest,
    ): Response<SupabaseAuthResponse>

    @POST("auth/v1/token")
    suspend fun exchangePkceCode(
        @Header("apikey") apiKey: String,
        @Query("grant_type") grantType: String = "pkce",
        @Body body: SupabasePkceRequest,
    ): Response<SupabaseAuthResponse>

    @POST("auth/v1/token")
    suspend fun refreshSession(
        @Header("apikey") apiKey: String,
        @Query("grant_type") grantType: String = "refresh_token",
        @Body body: SupabaseRefreshRequest,
    ): Response<SupabaseAuthResponse>

    @GET("auth/v1/user")
    suspend fun getUser(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearerToken: String,
    ): Response<SupabaseUserDto>

    @GET("auth/v1/user/identities/authorize")
    suspend fun linkIdentity(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearerToken: String,
        @Query("provider") provider: String,
        @Query("redirect_to") redirectTo: String,
        @Query("code_challenge") codeChallenge: String,
        @Query("code_challenge_method") codeChallengeMethod: String = "s256",
        @Query("skip_http_redirect") skipHttpRedirect: Boolean = true,
    ): Response<SupabaseLinkIdentityResponse>

    @POST("auth/v1/logout")
    suspend fun signOut(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearerToken: String,
    ): Response<Unit>

    @POST("auth/v1/recover")
    suspend fun recoverPassword(
        @Header("apikey") apiKey: String,
        @Body body: SupabaseRecoverRequest,
    ): Response<Unit>

    @GET("rest/v1/profiles")
    suspend fun getProfileById(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearerToken: String,
        @Query("id") idFilter: String,
        @Query("select") select: String = "*",
    ): Response<List<ProfileDto>>

    @GET("rest/v1/profiles")
    suspend fun getPublicProfileByUsername(
        @Header("apikey") apiKey: String,
        @Query("username") usernameFilter: String,
        @Query("select") select: String = "*",
    ): Response<List<ProfileDto>>

    @PATCH("rest/v1/profiles")
    suspend fun updateProfile(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearerToken: String,
        @Query("id") idFilter: String,
        @Header("Prefer") prefer: String = "return=representation",
        @Body body: ProfileUpdateRequest,
    ): Response<List<ProfileDto>>

    @GET("rest/v1/links")
    suspend fun getLinks(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearerToken: String,
        @Query("user_id") userIdFilter: String,
        @Query("order") order: String = "position.asc",
        @Query("select") select: String = "*",
    ): Response<List<LinkRowDto>>

    @GET("rest/v1/links")
    suspend fun getPublicActiveLinks(
        @Header("apikey") apiKey: String,
        @Query("user_id") userIdFilter: String,
        @Query("is_active") activeFilter: String = "eq.true",
        @Query("order") order: String = "position.asc",
        @Query("select") select: String = "*",
    ): Response<List<LinkRowDto>>

    @POST("rest/v1/links")
    suspend fun upsertLinks(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearerToken: String,
        @Header("Prefer") prefer: String = "resolution=merge-duplicates,return=representation",
        @Body rows: List<LinkRowDto>,
    ): Response<List<LinkRowDto>>

    @DELETE("rest/v1/links")
    suspend fun deleteLink(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearerToken: String,
        @Query("id") idFilter: String,
    ): Response<Unit>

    @GET("rest/v1/social_links")
    suspend fun getSocialLinks(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearerToken: String,
        @Query("user_id") userIdFilter: String,
        @Query("order") order: String = "position.asc",
        @Query("select") select: String = "*",
    ): Response<List<SocialLinkDto>>

    @POST("rest/v1/rpc/increment_link_click")
    suspend fun incrementLinkClick(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearerToken: String,
        @Body body: IncrementClickRpcRequest,
    ): Response<Unit>
}

object LinkLeafApiFactory {
    val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private fun buildClient(): OkHttpClient {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        return OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .addInterceptor(logging)
            .build()
    }

    fun createWebApi(siteUrl: String): LinkLeafApiService {
        return Retrofit.Builder()
            .baseUrl(normalizeBaseUrl(siteUrl))
            .client(buildClient())
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(LinkLeafApiService::class.java)
    }

    fun createSupabaseApi(supabaseUrl: String): SupabaseApiService {
        return Retrofit.Builder()
            .baseUrl(normalizeBaseUrl(supabaseUrl))
            .client(buildClient())
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(SupabaseApiService::class.java)
    }

    fun normalizeBaseUrl(raw: String): String {
        val trimmed = raw.trim()
        require(
            trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true),
        ) {
            "URL must start with http:// or https://"
        }
        return if (trimmed.endsWith('/')) trimmed else "$trimmed/"
    }
}
