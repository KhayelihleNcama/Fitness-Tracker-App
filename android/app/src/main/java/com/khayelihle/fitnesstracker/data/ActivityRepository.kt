package com.khayelihle.fitnesstracker.data

class ActivityRepository {

    suspend fun loadTypes(): Result<List<ActivityType>> =
        safeApiCall { ApiClient.api.activityTypes() }

    suspend fun addActivity(request: NewActivityRequest): Result<SavedActivity> =
        safeApiCall { ApiClient.api.addActivity(request) }
}