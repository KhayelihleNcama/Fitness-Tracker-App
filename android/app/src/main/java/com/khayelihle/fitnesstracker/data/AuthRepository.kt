package com.khayelihle.fitnesstracker.data

import com.google.gson.Gson
import retrofit2.HttpException
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

class AuthRepository(private val sessionStore: SessionStore) {

    // Called when the app starts: is there a saved login?
    suspend fun restoreSession(): Session? {
        val session = sessionStore.read()
        ApiClient.token = session?.token
        return session
    }

    suspend fun login(email: String, password: String): Result<Session> =
        authenticate { ApiClient.api.login(LoginRequest(email.trim(), password)) }

    suspend fun register(name: String, email: String, password: String): Result<Session> =
        authenticate { ApiClient.api.register(RegisterRequest(email.trim(), password, name.trim())) }

    suspend fun logout() {
        ApiClient.token = null
        sessionStore.clear()
    }

    private suspend fun authenticate(call: suspend () -> AuthResponse): Result<Session> {
        return try {
            val response = call()
            val session = Session(response.token, response.user.displayName)
            sessionStore.save(session)
            ApiClient.token = session.token
            Result.success(session)
        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpException) {
            Result.failure(Exception(readServerError(e)))
        } catch (e: IOException) {
            Result.failure(Exception("Cannot reach the server. Check your connection."))
        } catch (e: Exception) {
            Result.failure(Exception("Unexpected error. Please try again."))
        }
    }

    // Turns {"error":"Invalid email or password"} into a readable message
    private fun readServerError(e: HttpException): String {
        return try {
            val body = e.response()?.errorBody()?.string()
            Gson().fromJson(body, ErrorResponse::class.java)?.error
                ?: "Something went wrong (${e.code()})"
        } catch (ex: Exception) {
            "Something went wrong (${e.code()})"
        }
    }
}