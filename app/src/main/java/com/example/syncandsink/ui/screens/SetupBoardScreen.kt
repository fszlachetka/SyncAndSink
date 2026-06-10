package com.example.syncandsink.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.syncandsink.ui.components.ShipPartView
import com.example.syncandsink.model.Cell
import com.example.syncandsink.model.CellStatus
import com.example.syncandsink.ui.viewmodel.SetupBoardViewModel
import com.example.syncandsink.util.ShakeDetector

@Composable
fun SetupBoardScreen(
    gameMode: String,
    onReady: () -> Unit,
    viewModel: SetupBoardViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    // Akcelerometr do naglego sztormu
    val shakeDetector = remember {
        ShakeDetector(context) {
            viewModel.shuffleShips()
            Toast.makeText(context, "Nagły Sztorm: Przetasowano statki!", Toast.LENGTH_SHORT).show()
        }
    }

    DisposableEffect(Unit) {
        shakeDetector.start()
        onDispose {
            shakeDetector.stop()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Rozmieść swoje statki ($gameMode)",
            style = MaterialTheme.typography.headlineMedium
        )
        Spacer(modifier = Modifier.height(16.dp))

        if (!uiState.placementComplete) {
            val currentShip = uiState.availableShips.firstOrNull()
            Text(
                text = "Ustaw statek: ${currentShip?.size ?: 0}-masztowiec",
                style = MaterialTheme.typography.bodyLarge
            )
        } else {
            Text(
                text = "Wszystkie statki gotowe!",
                style = MaterialTheme.typography.bodyLarge,
                color = Color(0xFF4CAF50)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Siatka 10x10
        Box(modifier = Modifier.weight(1f)) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(10),
                modifier = Modifier
                    .aspectRatio(1f)
                    .border(2.dp, Color.Gray)
            ) {
                uiState.grid.forEachIndexed { y, row ->
                    row.forEachIndexed { x, cell ->
                        item {
                            CellItem(cell = cell) {
                                viewModel.placeShip(x, y)
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            Button(onClick = { viewModel.toggleRotation() }) {
                Text(text = if (uiState.isHorizontal) "Orientacja: Pozioma" else "Orientacja: Pionowa")
            }
            
            Button(onClick = { viewModel.reset() }) {
                Text("Resetuj")
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = onReady,
            enabled = uiState.placementComplete,
            modifier = Modifier.fillMaxWidth().height(56.dp)
        ) {
            Text("Gotowe")
        }
    }
}

@Composable
fun CellItem(cell: Cell, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .border(0.5.dp, Color.Gray.copy(alpha = 0.3f))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        if (cell.status == CellStatus.STATEK && cell.shipPart != null) {
            ShipPartView(part = cell.shipPart, color = Color.DarkGray)
        }
    }
}
