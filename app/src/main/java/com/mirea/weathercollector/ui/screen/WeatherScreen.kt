package com.mirea.weathercollector.ui.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mirea.weathercollector.data.WeatherData
import com.mirea.weathercollector.viewmodel.WeatherViewModel

@Composable
fun WeatherScreen(
    viewModel: WeatherViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .padding(top = 24.dp),
        verticalArrangement = Arrangement.Top,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Weather forecast",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(vertical = 16.dp)
        )

        Text(
            text = if (uiState.isCollecting)
                "Loading... (${uiState.completedCount}/${uiState.totalCount} in progress)"
            else "Click button to start",
            fontSize = 18.sp,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        // list of cities
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(uiState.cities) { city ->
                CityWeatherItem(city)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Final report
        if (uiState.report != null) {
            ReportCard(uiState.report!!.averageTemperature)
        }

        Spacer(modifier = Modifier.padding(bottom = 16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { viewModel.startCollecting() },
                enabled = !uiState.isCollecting,
                modifier = Modifier.weight(1f)
            ) {
                Text("Collect a forecast")
            }

            if (uiState.isCollecting) {
                Button(
                    onClick = { viewModel.cancelCollecting() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel")
                }
            }
        }
    }
}

@Composable
fun CityWeatherItem(city: WeatherData) {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = city.city,
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium
            )

            Text(
                text = if (city.isLoaded) "${city.temperature}°C ${city.condition}"
                else city.condition,
                fontSize = 16.sp,
                color = when {
                    city.isLoaded -> MaterialTheme.colorScheme.primary
                    city.condition == "Loading..." -> MaterialTheme.colorScheme.secondary
                    else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                }
            )
        }
    }
}

@Composable
fun ReportCard(averageTemp: Double) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = "Final forecast:",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Average temperature: ${"%.1f".format(averageTemp)}°C",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}