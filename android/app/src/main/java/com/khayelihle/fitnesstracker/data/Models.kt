package com.khayelihle.fitnesstracker.data

import com.google.gson.annotations.SerializedName

data class RegisterRequest(
    val email: String,
    val password: String,
    @SerializedName("display_name") val displayName: String
)

data class LoginRequest(
    val email: String,
    val password: String
)

data class User(
    val id: Long,
    val email: String,
    @SerializedName("display_name") val displayName: String
)

data class AuthResponse(
    val token: String,
    val user: User
)

// The backend sends errors as {"error": "message"}
data class ErrorResponse(val error: String?)