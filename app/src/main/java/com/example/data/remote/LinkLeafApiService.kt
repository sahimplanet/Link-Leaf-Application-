package com.example.data.remote

import com.example.data.FeedDto
import com.example.data.LinkDto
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
import retrofit2.http.POST
import retrofit2.http.Path
import java.util.concurrent.TimeUnit

/**
 * Retrofit contract ready to align with any LinkLeaf HTTP backend exposing linkleaf.v1 JSON.
 */
interface LinkLeafApiService {
    @GET("api/v1/feed")
    suspend fun getFeed(): Response<FeedDto>

    @POST("api/v1/links")
    suspend fun upsertLink(@Body link: LinkDto): Response<LinkDto>

    @DELETE("api/v1/links/{id}")
    suspend fun deleteLink(@Path("id") id: String): Response<Unit>
}

object LinkLeafApiFactory {
    val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    fun create(baseUrl: String): LinkLeafApiService {
        val normalized = normalizeBaseUrl(baseUrl)
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        val client = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .addInterceptor(logging)
            .build()

        return Retrofit.Builder()
            .baseUrl(normalized)
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(LinkLeafApiService::class.java)
    }

    fun normalizeBaseUrl(raw: String): String {
        val trimmed = raw.trim()
        require(trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            "Backend URL must start with http:// or https://"
        }
        return if (trimmed.endsWith('/')) trimmed else "$trimmed/"
    }
}
