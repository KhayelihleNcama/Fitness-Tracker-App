package com.khayelihle.fitnesstracker.data

import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

data class Dashboard(
    val goals: Goals,
    val week: List<DaySummary>
)

class DashboardRepository {

    // Loads goals and the weekly totals at the same time.
    // "todayIso" comes from the phone, so "today" matches the phone's time zone.
    suspend fun load(todayIso: String): Result<Dashboard> = safeApiCall {
        coroutineScope {
            val goals = async { ApiClient.api.goals() }
            val week = async { ApiClient.api.weekSummary(todayIso) }
            Dashboard(goals.await(), week.await())
        }
    }
}