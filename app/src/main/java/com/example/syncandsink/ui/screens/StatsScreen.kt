package com.example.syncandsink.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.syncandsink.ui.viewmodel.GameViewModel

@Composable
fun StatsScreen(viewModel: GameViewModel) {
    val stats by viewModel.userStats.collectAsState(initial = null)

    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(text = "Twoje Statystyki", style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(32.dp))

        val totalGames = (stats?.wins ?: 0) + (stats?.losses ?: 0)
        val winRate = if (totalGames > 0) (stats?.wins ?: 0) * 100 / totalGames else 0

        StatRow("Całkowita liczba gier:", totalGames.toString())
        StatRow("Wygrane:", stats?.wins?.toString() ?: "0")
        StatRow("Przegrane:", stats?.losses?.toString() ?: "0")
        StatRow("Procent wygranych:", "$winRate%")
    }
}

@Composable
fun StatRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label)
        Text(text = value, style = MaterialTheme.typography.titleMedium)
    }
}
