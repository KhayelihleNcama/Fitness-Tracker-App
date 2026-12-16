package com.khayelihle.fitnesstracker
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.khayelihle.fitnesstracker.data.ApiClient

@Composable
    fun HealthCheckScreen(modifier: Modifier = Modifier) {
        var message by remember { mutableStateOf("Checking server...") }

        // Runs once when the screen appears
        LaunchedEffect(Unit) {
            message = try {
                val response = ApiClient.api.health()
                "Server says: ${response.status}"
            } catch (e: Exception) {
                "Could not reach server: ${e.message}"
            }
        }

        Text(text = message, modifier = modifier)
    }
