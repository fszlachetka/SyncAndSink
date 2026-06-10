package com.example.syncandsink.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun MainMenuScreen(
    onNavigateToLobby: () -> Unit,
    onNavigateToCPU: () -> Unit,
    onNavigateToHistory: () -> Unit,
    onNavigateToStats: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = "Sync & Sink", style = MaterialTheme.typography.displayLarge)
        Spacer(modifier = Modifier.height(48.dp))
        Button(
            onClick = onNavigateToLobby,
            modifier = Modifier.fillMaxWidth(0.7f).height(56.dp)
        ) { Text("Graj (Bluetooth)") }
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = onNavigateToCPU,
            modifier = Modifier.fillMaxWidth(0.7f).height(56.dp)
        ) { Text("Graj z komputerem") }
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = onNavigateToHistory,
            modifier = Modifier.fillMaxWidth(0.7f).height(56.dp)
        ) { Text("Historia") }
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = onNavigateToStats,
            modifier = Modifier.fillMaxWidth(0.7f).height(56.dp)
        ) { Text("Statystyki") }
    }
}
