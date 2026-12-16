package com.khayelihle.fitnesstracker.data

import com.google.gson.annotations.SerializedName
import okhttp3.Interceptor
import retrofit2.http.DELETE
import retrofit2.http.Path
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

data class HealthResponse(
    @SerializedName("status") val status: String
)

// The list of server endpoints the app can call
interface ApiService {
    @GET("health")
    suspend fun health(): HealthResponse

    @POST("api/auth/register")
    suspend fun register(@Body body: RegisterRequest): AuthResponse

    @POST("api/auth/login")
    suspend fun login(@Body body: LoginRequest): AuthResponse

    @GET("api/auth/me")
    suspend fun me(): User

    @GET("api/activity-types")
    suspend fun activityTypes(): List<ActivityType>

    @POST("api/activities")
    suspend fun addActivity(@Body body: NewActivityRequest): SavedActivity

    @GET("api/goals")
    suspend fun goals(): Goals

    @GET("api/activities/summary/week")
    suspend fun weekSummary(@Query("end") end: String): List<DaySummary>

    @GET("api/activities")
    suspend fun activities(): List<ActivityItem>

    @DELETE("api/activities/{id}")
    suspend fun deleteActivity(@Path("id") id: Long)
}
object ApiClient {
    // Phone over USB: "adb reverse" forwards the phone's localhost to your PC.
    // Emulator: use "http://10.0.2.2:3000/" instead.
    const val BASE_URL = "http://localhost:3000/"

    // The login token. Set after login, cleared on logout.
    @Volatile
    var token: String? = null

    // Called when the server rejects our token (expired or invalid)
    @Volatile
    var onUnauthorized: (() -> Unit)? = null

    // Adds "Authorization: Bearer <token>" and watches for rejected tokens
    private val authInterceptor = Interceptor { chain ->
        val sentToken = token
        val request = chain.request().newBuilder().apply {
            sentToken?.let { header("Authorization", "Bearer $it") }
        }.build()
        val response = chain.proceed(request)
        // A 401 on a request that carried a token means the session is no longer valid.
        // (A wrong password at login carries no token, so it doesn't trigger this.)
        if (response.code == 401 && sentToken != null) {
            onUnauthorized?.invoke()
        }
        response
    }

    // BASIC logs only the method, URL and status, never passwords or tokens
    private val logging = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BASIC
    }

    private val client = OkHttpClient.Builder()
        .addInterceptor(authInterceptor)
        .addInterceptor(logging)
        .build()

    val api: ApiService = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(client)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(ApiService::class.java)
}