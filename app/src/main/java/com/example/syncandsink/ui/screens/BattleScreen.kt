package com.example.syncandsink.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.shape.CircleShape
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.syncandsink.model.Board
import com.example.syncandsink.model.Cell
import com.example.syncandsink.model.CellStatus
import com.example.syncandsink.model.TurnState
import com.example.syncandsink.ui.viewmodel.BattleViewModel
import com.example.syncandsink.ui.components.ShipPartView
import com.example.syncandsink.util.ShakeDetector

@Composable
fun BattleScreen(
    gameMode: String,
    setupComplete: Boolean,
    onEndGame: (Boolean) -> Unit,
    playerBoardData: Board? = null,
    viewModel: BattleViewModel = viewModel()
) {
    val turnState by viewModel.turnState.collectAsState()
    val playerBoard by viewModel.playerBoard.collectAsState()
    val opponentBoard by viewModel.opponentBoard.collectAsState()
    val gameResult by viewModel.gameResult.collectAsState()
    val showConnectionError by viewModel.showConnectionError.collectAsState()
    val isOpponentReady by viewModel.isOpponentReady.collectAsState()
    val isStormUsed by viewModel.isStormUsed.collectAsState()
    val isOpponentStormUsed by viewModel.isOpponentStormUsed.collectAsState()
    val context = LocalContext.current

    val shakeDetector = remember {
        ShakeDetector(context) {
            viewModel.triggerSuddenStorm()
        }
    }

    DisposableEffect(Unit) {
        shakeDetector.start()
        onDispose {
            shakeDetector.stop()
        }
    }

    if (showConnectionError) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Błąd połączenia") },
            text = { Text("Utracono połączenie z przeciwnikiem! Bitwa przerwana.") },
            confirmButton = {
                Button(onClick = {
                    viewModel.handleConnectionErrorExit()
                }) {
                    Text("Wróć do Menu")
                }
            }
        )
    }

    androidx.compose.runtime.LaunchedEffect(setupComplete) {
        if (setupComplete && playerBoardData != null) {
            viewModel.setGameMode(gameMode)
            viewModel.initializeGame(playerBoardData)
        }
    }

    if (gameMode == "P2P" && !isOpponentReady) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator()
                Spacer(modifier = Modifier.height(16.dp))
                Text("Oczekiwanie na statki przeciwnika...")
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = when (turnState) {
                    TurnState.PLAYER_TURN -> "TWOJA TURA"
                    TurnState.OPPONENT_TURN -> "TURA PRZECIWNIKA"
                    TurnState.GAME_OVER -> "KONIEC GRY"
                },
                style = MaterialTheme.typography.titleMedium,
                color = if (turnState == TurnState.PLAYER_TURN) Color.Blue else Color.Red
            )

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("PRZECIWNIK", style = MaterialTheme.typography.labelSmall)
                    if (isOpponentStormUsed) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("🌪️", style = MaterialTheme.typography.labelSmall)
                    }
                }
                Box(modifier = Modifier.size(240.dp).border(1.dp, Color.Black)) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(10),
                        modifier = Modifier.fillMaxSize(),
                        userScrollEnabled = false
                    ) {
                        opponentBoard.grid.forEachIndexed { y, row ->
                            row.forEachIndexed { x, cell ->
                                item {
                                    BattleCellItem(
                                        cell = cell,
                                        isPlayerBoard = false,
                                        onClick = {
                                            if (turnState == TurnState.PLAYER_TURN) {
                                                viewModel.fireAtOpponent(x, y)
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("TY", style = MaterialTheme.typography.labelSmall)
                    if (isStormUsed) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("🌪️", style = MaterialTheme.typography.labelSmall)
                    } else {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("📱⚡", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                    }
                }
                Box(modifier = Modifier.size(180.dp).border(1.dp, Color.Gray)) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(10),
                        modifier = Modifier.fillMaxSize(),
                        userScrollEnabled = false
                    ) {
                        playerBoard.grid.forEachIndexed { y, row ->
                            row.forEachIndexed { x, cell ->
                                item {
                                    BattleCellItem(
                                        cell = cell,
                                        isPlayerBoard = true,
                                        onClick = {}
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (turnState == TurnState.GAME_OVER) {
                    Text(
                        text = gameResult ?: "KONIEC GRY",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.Black
                    )
                }

                Button(
                    onClick = { viewModel.simulateOpponentMove() },
                    modifier = Modifier.fillMaxWidth().height(40.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = if (turnState == TurnState.OPPONENT_TURN) Color.Red else Color.Gray),
                    enabled = turnState == TurnState.OPPONENT_TURN && gameMode == "CPU"
                ) {
                    Text(if (gameMode == "CPU") "Ruch Przeciwnika" else "Oczekiwanie na ruch...", style = MaterialTheme.typography.labelLarge)
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { viewModel.endGame(true) },
                        modifier = Modifier.weight(1f).height(40.dp)
                    ) { Text("Win", style = MaterialTheme.typography.labelLarge) }

                    Button(
                        onClick = { viewModel.endGame(false) },
                        modifier = Modifier.weight(1f).height(40.dp)
                    ) { Text("Lose", style = MaterialTheme.typography.labelLarge) }
                }
            }
        }
    }
}

@Composable
fun BattleCellItem(cell: Cell, isPlayerBoard: Boolean, onClick: () -> Unit) {
    val backgroundColor = when (cell.status) {
        CellStatus.PUSTA -> Color.Transparent
        CellStatus.STATEK -> if (isPlayerBoard) Color.Blue.copy(alpha = 0.05f) else Color.Transparent
        CellStatus.PUDLO -> Color.Gray.copy(alpha = 0.3f)
        CellStatus.TRAFIONY -> Color.Red.copy(alpha = 0.3f)
        CellStatus.ZATOPIONY -> Color(0xFF121212)
    }

    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .border(0.5.dp, Color.Gray.copy(alpha = 0.3f))
            .background(backgroundColor)
            .clickable(enabled = !isPlayerBoard) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        // Rysuj statek jeśli istnieje (na mojej planszy zawsze, na wroga tylko jak zatopiony)
        if (cell.shipPart != null && (isPlayerBoard || cell.status == CellStatus.ZATOPIONY)) {
            // Kontrastowy kolor dla zatopionych statków
            val shipColor = if (cell.status == CellStatus.ZATOPIONY) Color(0xFFBDBDBD) else Color.DarkGray
            ShipPartView(part = cell.shipPart, color = shipColor)
        }

        // Marker (Pudło / Trafienie) - precyzyjne wyśrodkowanie za pomocą Canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            val markSize = size.minDimension * 0.25f
            
            when (cell.status) {
                CellStatus.PUDLO -> {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.8f),
                        radius = size.minDimension * 0.1f,
                        center = center
                    )
                }
                CellStatus.TRAFIONY -> {
                    val strokeWidth = 2.dp.toPx()
                    drawLine(
                        color = Color.White,
                        start = Offset(center.x - markSize, center.y - markSize),
                        end = Offset(center.x + markSize, center.y + markSize),
                        strokeWidth = strokeWidth
                    )
                    drawLine(
                        color = Color.White,
                        start = Offset(center.x + markSize, center.y - markSize),
                        end = Offset(center.x - markSize, center.y + markSize),
                        strokeWidth = strokeWidth
                    )
                }
                else -> {}
            }
        }
    }
}
