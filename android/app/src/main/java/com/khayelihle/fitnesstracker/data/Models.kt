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
data class ActivityType(
    val id: Int,
    val name: String,
    @SerializedName("counts_steps") val countsSteps: Boolean
)

data class NewActivityRequest(
    @SerializedName("activity_type_id") val activityTypeId: Int,
    @SerializedName("activity_date") val activityDate: String,
    @SerializedName("duration_minutes") val durationMinutes: Int,
    @SerializedName("calories_burned") val caloriesBurned: Int,
    val steps: Int,
    val notes: String?
)

// The server replies with the saved row; for now we only need its id
data class SavedActivity(val id: Long)

data class Goals(
    @SerializedName("daily_steps_goal") val stepsGoal: Int,
    @SerializedName("daily_calories_goal") val caloriesGoal: Int,
    @SerializedName("daily_minutes_goal") val minutesGoal: Int
)

data class DaySummary(
    val day: String,
    @SerializedName("total_steps") val steps: Int,
    @SerializedName("total_calories") val calories: Int,
    @SerializedName("total_minutes") val minutes: Int
)

data class ActivityItem(
    val id: Long,
    @SerializedName("activity_date") val date: String,
    @SerializedName("activity_type") val type: String,
    @SerializedName("duration_minutes") val minutes: Int,
    @SerializedName("calories_burned") val calories: Int,
    val steps: Int,
    val notes: String?
)