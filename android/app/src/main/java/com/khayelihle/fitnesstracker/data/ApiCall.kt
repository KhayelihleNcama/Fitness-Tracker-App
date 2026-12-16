package com.khayelihle.fitnesstracker.data

import com.google.gson.Gson
import retrofit2.HttpException
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

suspend fun <T> safeApiCall(block: suspend () -> T): Result<T> {
    return try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: HttpException) {
        Result.failure(Exception(describeHttpError(e)))
    } catch (e: IOException) {
        Result.failure(Exception("Cannot reach the server. Check your connection."))
    } catch (e: Exception) {
        Result.failure(Exception("Unexpected error. Please try again."))
    }
}

private fun describeHttpError(e: HttpException): String {
    if (e.code() == 401) return "Your session has expired. Please log in again."
    return try {
        val body = e.response()?.errorBody()?.string()
        Gson().fromJson(body, ErrorResponse::class.java)?.error
            ?: "Something went wrong (${e.code()})"
    } catch (ex: Exception) {
        "Something went wrong (${e.code()})"
    }
}