package com.mirea.weathercollector.workers

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.mirea.weathercollector.data.WeatherData
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

object WeatherProgress {
    private val _completedCities = MutableStateFlow<List<String>>(emptyList())
    val completedCities: StateFlow<List<String>> = _completedCities

    private val _cityResults = MutableStateFlow<List<WeatherData>>(emptyList())
    val cityResults: StateFlow<List<WeatherData>> = _cityResults

    fun addCompletedCity(city: String, weather: WeatherData) {
        _completedCities.value += city
        _cityResults.value += weather
    }

    fun reset() {
        _completedCities.value = emptyList()
        _cityResults.value = emptyList()
    }
}

class CityWeatherWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            val city = inputData.getString("city") ?: return Result.failure()
            Log.d("WeatherWorker", "Start loading for $city")

            // Имитация loading (2-4 seconds)
            val loadTime = (2000L..4000L).random()
            delay(loadTime)

            // generate random weather forecast
            val temperature = (-10..30).random()
            val conditions = when {
                temperature < 0 -> listOf("❄️ snow", "🌥 overcast")
                temperature in 0..10 -> listOf("🌧 rainy", "☁️ cloudy", "🌥 overcast")
                else -> listOf("☀️ clear", "☁️ cloudy")
            }
            val condition = conditions.random()

            val weatherData = WeatherData(city, temperature, condition, true)

            WeatherProgress.addCompletedCity(city, weatherData)

            Log.d("WeatherWorker", "Success for $city: $temperature°C")

            Result.success(workDataOf(
                "city" to city,
                "temperature" to temperature,
                "condition" to condition
            ))
        } catch (e: Exception) {
            Log.e("WeatherWorker", "Error", e)
            Result.failure()
        }
    }
}