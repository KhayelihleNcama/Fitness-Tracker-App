package com.khayelihle.fitnesstracker.data

class ActivityRepository {

    suspend fun loadTypes(): Result<List<ActivityType>> =
        safeApiCall { ApiClient.api.activityTypes() }

    suspend fun addActivity(request: NewActivityRequest): Result<SavedActivity> =
        safeApiCall { ApiClient.api.addActivity(request) }

    suspend fun loadAll(): Result<List<ActivityItem>> =
        safeApiCall { ApiClient.api.activities() }

    suspend fun delete(id: Long): Result<Unit> =
        safeApiCall { ApiClient.api.deleteActivity(id) }
}
