package com.internship.quizapp.data.remote

import com.internship.quizapp.data.model.OpenTdbResponse
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

interface QuizApiService {
    @GET("api.php")
    suspend fun getTriviaQuestions(
        @Query("amount") amount: Int,
        @Query("category") categoryId: Int? = null,
        @Query("type") type: String = "multiple"
    ): OpenTdbResponse
}

object QuizApiClient {
    private const val DEFAULT_BASE_URL = "https://opentdb.com/"

    @Volatile
    private var baseUrlOverride: String? = null

    @Volatile
    private var cachedService: QuizApiService? = null

    fun overrideBaseUrlForTesting(url: String?) {
        baseUrlOverride = url
        cachedService = null
    }

    val service: QuizApiService
        get() {
            return cachedService ?: synchronized(this) {
                cachedService ?: buildService(baseUrlOverride ?: DEFAULT_BASE_URL).also {
                    cachedService = it
                }
            }
        }

    fun buildService(baseUrl: String): QuizApiService {
        val client = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()

        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(QuizApiService::class.java)
    }
}
