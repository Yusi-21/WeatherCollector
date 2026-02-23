package com.mirea.weathercollector.viewmodel

import android.annotation.SuppressLint
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.asFlow
import androidx.lifecycle.viewModelScope
import androidx.work.*
import com.mirea.weathercollector.data.*
import com.mirea.weathercollector.notification.WeatherNotificationManager
import com.mirea.weathercollector.workers.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID

data class WeatherUiState(
    val cities: List<WeatherData> = listOf(
        WeatherData("Moscow", 0, "waiting", false),
        WeatherData("London", 0, "waiting", false),
        WeatherData("New-York", 0, "waiting", false),
        WeatherData("Tokyo", 0, "waiting", false),
        WeatherData("Beijing", 0, "waiting", false),
        WeatherData("Dubai", 0, "waiting", false),
        WeatherData("Paris", 0, "waiting", false),
        WeatherData("Rome", 0, "waiting", false)
    ),
    val isCollecting: Boolean = false,
    val completedCount: Int = 0,
    val totalCount: Int = 8,
    val report: WeatherReport? = null,
    val error: String? = null
)

class WeatherViewModel(application: Application) : AndroidViewModel(application) {

    private val workManager = WorkManager.getInstance(application)
    @SuppressLint("StaticFieldLeak")
    private val context = application.applicationContext

    private val _uiState = MutableStateFlow(WeatherUiState())
    val uiState: StateFlow<WeatherUiState> = _uiState.asStateFlow()

    private var weatherWorkIds = mutableListOf<UUID>()

    init {
        // creating notification channel
        WeatherNotificationManager.createNotificationChannel(context)

        // tracking the progress of loading cities
        viewModelScope.launch {
            WeatherProgress.completedCities.collect { completedCities ->
                updateUiWithProgress(completedCities)
                updateNotification(completedCities)
            }
        }
    }

    fun startCollecting() {
        _uiState.update {
            it.copy(
                isCollecting = true,
                report = null,
                error = null,
                cities = it.cities.map { city ->
                    city.copy(isLoaded = false)
                }
            )
        }

        WeatherProgress.reset()
        weatherWorkIds.clear()

        // Showing the initial notification
        val notification = WeatherNotificationManager.buildProgressNotification(
            context,
            0,
            _uiState.value.totalCount,
            emptyList()
        )
        WeatherNotificationManager.updateNotification(context, notification)

        // launching a parallel download for each city
        _uiState.value.cities.forEach { city ->
            val workRequest = OneTimeWorkRequestBuilder<CityWeatherWorker>()
                .setInputData(workDataOf("city" to city.city))
                .build()

            weatherWorkIds.add(workRequest.id)
            workManager.enqueue(workRequest)
        }

        // tracking the completion of all tasks
        viewModelScope.launch {
            val allWork = weatherWorkIds.map { workId ->
                workManager.getWorkInfoByIdLiveData(workId).asFlow()
            }

            combine(allWork) { workInfos ->
                workInfos.all { it?.state == WorkInfo.State.SUCCEEDED }
            }.collect { allCompleted ->
                if (allCompleted) {
                    startReportGeneration()
                }
            }
        }
    }

    private fun updateUiWithProgress(completedCities: List<String>) {
        val updatedCities = _uiState.value.cities.map { city ->
            if (city.city in completedCities) {
                val result = WeatherProgress.cityResults.value.find { it.city == city.city }
                result ?: city
            } else if (_uiState.value.isCollecting) {
                city.copy(condition = "Loading...")
            } else {
                city
            }
        }

        _uiState.update {
            it.copy(
                cities = updatedCities,
                completedCount = completedCities.size
            )
        }
    }

    private fun updateNotification(completedCities: List<String>) {
        val notification = WeatherNotificationManager.buildProgressNotification(
            context,
            completedCities.size,
            _uiState.value.totalCount,
            completedCities
        )
        WeatherNotificationManager.updateNotification(context, notification)
    }

    private fun startReportGeneration() {
        _uiState.update {
            it.copy(
                cities = it.cities.map { city ->
                    city.copy(condition = when(city.city) {
                        "Moscow" -> "-12°C ❄️"
                        "London" -> "-2°C 🌧"
                        "New-York" -> "-3°C 🌧"
                        "Tokyo" -> "15°C ☀️"
                        "Beijing" -> "-5°C 🌧"
                        "Dubai" -> "25°C ☀️"
                        "Paris" -> "7°C 🌧"
                        "Rome" -> "9°C ☁️"
                        else -> city.condition
                    })
                }
            )
        }

        viewModelScope.launch {
            // Имитация формирования отчета
            delay(2000)

            val reportWork = OneTimeWorkRequestBuilder<WeatherReportWorker>()
                .build()

            workManager.enqueue(reportWork)

            workManager.getWorkInfoByIdLiveData(reportWork.id)
                .asFlow()
                .collect { info ->
                    if (info?.state == WorkInfo.State.SUCCEEDED) {
                        val avgTemp = info.outputData.getDouble("average_temperature", 0.0)

                        // Final notification
                        val finalNotification = WeatherNotificationManager.buildFinalNotification(
                            context,
                            avgTemp
                        )
                        WeatherNotificationManager.updateNotification(context, finalNotification)

                        val cities = WeatherProgress.cityResults.value
                        val report = WeatherReport(cities, avgTemp, cities.size, cities.size)

                        _uiState.update {
                            it.copy(
                                isCollecting = false,
                                report = report,
                                cities = it.cities.map { city ->
                                    val result = cities.find { c -> c.city == city.city }
                                    result ?: city
                                }
                            )
                        }
                    }
                }
        }
    }

    fun cancelCollecting() {
        weatherWorkIds.forEach { workInfo ->
            workManager.cancelWorkById(workInfo)
        }
        _uiState.update {
            it.copy(
                isCollecting = false,
                cities = it.cities.map { city ->
                    city.copy(condition = "Cancelled")
                }
            )
        }
    }
}