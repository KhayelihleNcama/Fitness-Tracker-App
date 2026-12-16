package com.khayelihle.fitnesstracker.data

import com.google.gson.annotations.SerializedName
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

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
}

object ApiClient {
    // Phone over USB: "adb reverse" forwards the phone's localhost to your PC.
    // Emulator: use "http://10.0.2.2:3000/" instead.
    const val BASE_URL = "http://localhost:3000/"

    // The login token. Set after login, cleared on logout.
    @Volatile
    var token: String? = null

    // Adds "Authorization: Bearer <token>" to every request when logged in
    private val authInterceptor = Interceptor { chain ->
        val request = chain.request().newBuilder().apply {
            token?.let { header("Authorization", "Bearer $it") }
        }.build()
        chain.proceed(request)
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