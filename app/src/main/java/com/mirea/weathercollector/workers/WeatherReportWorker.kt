package com.mirea.weathercollector.workers

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

class WeatherReportWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            Log.d("WeatherWorker", "Start generating report")

            delay(1500) // Имитация формирования отчета

            val results = WeatherProgress.cityResults.first()

            if (results.isEmpty()) {
                return Result.failure()
            }

            val averageTemp = results.map { it.temperature }.average()

            Log.d("WeatherWorker", "Report ready, avg temp: $averageTemp")

            Result.success(workDataOf(
                "average_temperature" to averageTemp,
                "cities_count" to results.size
            ))
        } catch (e: Exception) {
            Log.e("WeatherWorker", "Error generating report", e)
            Result.failure()
        }
    }
}