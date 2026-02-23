package com.mirea.weathercollector.data

data class WeatherData(
    val city: String,
    val temperature: Int,
    val condition: String,
    val isLoaded: Boolean = false
)

data class WeatherReport(
    val cities: List<WeatherData>,
    val averageTemperature: Double,
    val completedCount: Int,
    val totalCount: Int
)