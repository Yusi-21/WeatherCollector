package com.mirea.weathercollector.notification

import android.app.*
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat

object WeatherNotificationManager {

    private const val CHANNEL_ID = "weather_channel"
    private const val NOTIFICATION_ID = 2001

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Weather forecast",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Notifications about weather downloads"
            }

            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    fun buildProgressNotification(
        context: Context,
        completed: Int,
        total: Int,
        completedCities: List<String>
    ): Notification {
        val contentText = when {
            completed == 0 -> "Loading weather forecast for $total cities..."
            completed < total -> {
                val pending = total - completed
                "Done: ${completedCities.joinToString()} ($pending in process)"
            }
            else -> "All data has been received, generating a report...."
        }

        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setContentTitle("Collecting the weather forecast")
            .setContentText(contentText)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(completed < total)
            .setProgress(total, completed, false)
            .build()
    }

    fun buildFinalNotification(
        context: Context,
        averageTemp: Double
    ): Notification {
        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setContentTitle("The report is ready!")
            .setContentText("Average temperature: ${averageTemp}°C")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()
    }

    fun updateNotification(context: Context, notification: Notification) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(NOTIFICATION_ID, notification)
    }
}