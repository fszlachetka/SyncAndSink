package com.example.syncandsink.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.syncandsink.ui.viewmodel.UserViewModel

@Composable
fun StartScreen(
    viewModel: UserViewModel,
    onNavigateToMenu: () -> Unit
) {
    var nickname by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        viewModel.navigateToMenu.collect {
            onNavigateToMenu()
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = "Witaj w Sync & Sink", style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(24.dp))
        TextField(
            value = nickname,
            onValueChange = { nickname = it },
            label = { Text("Pseudonim") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = { viewModel.saveUser(nickname) },
            modifier = Modifier.fillMaxWidth().height(56.dp)
        ) {
            Text("Zapisz i przejdź do menu")
        }
    }
}
