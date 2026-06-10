package com.example.syncandsink.ui.viewmodel

import androidx.lifecycle.ViewModel
import com.example.syncandsink.logic.ShipPlacementValidator
import com.example.syncandsink.model.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class SetupBoardUiState(
    val grid: List<List<Cell>> = List(10) { y -> List(10) { x -> Cell(x, y) } },
    val isHorizontal: Boolean = true,
    val availableShips: List<ShipType> = listOf(
        ShipType.CZTEROMASZTOWIEC,
        ShipType.TRZYMASZTOWIEC, ShipType.TRZYMASZTOWIEC,
        ShipType.DWUMASZTOWIEC, ShipType.DWUMASZTOWIEC, ShipType.DWUMASZTOWIEC,
        ShipType.JEDNOMASZTOWIEC, ShipType.JEDNOMASZTOWIEC, ShipType.JEDNOMASZTOWIEC, ShipType.JEDNOMASZTOWIEC
    ),
    val placementComplete: Boolean = false,
    val ships: List<Ship> = emptyList()
)

class SetupBoardViewModel : ViewModel() {
    private val validator = ShipPlacementValidator()
    
    private val _uiState = MutableStateFlow(SetupBoardUiState())
    val uiState: StateFlow<SetupBoardUiState> = _uiState.asStateFlow()

    fun toggleRotation() {
        _uiState.update { it.copy(isHorizontal = !it.isHorizontal) }
    }

    fun placeShip(x: Int, y: Int) {
        val currentState = _uiState.value
        val shipType = currentState.availableShips.firstOrNull() ?: return
        
        // Konwersja List<List<Cell>> na Array<Array<Cell>> dla walidatora
        val currentGridArray = Array(10) { row -> currentState.grid[row].toTypedArray() }
        
        if (validator.isValidPlacement(currentGridArray, x, y, shipType.size, currentState.isHorizontal)) {
            val newGrid = currentState.grid.map { it.toMutableList() }
            val shipCells = mutableListOf<Cell>()
            
            for (i in 0 until shipType.size) {
                val curX = if (currentState.isHorizontal) x + i else x
                val curY = if (currentState.isHorizontal) y else y + i
                
                val part = when {
                    shipType.size == 1 -> ShipPart.SINGLE
                    i == 0 -> if (currentState.isHorizontal) ShipPart.HORIZONTAL_BOW else ShipPart.VERTICAL_BOW
                    i == shipType.size - 1 -> if (currentState.isHorizontal) ShipPart.HORIZONTAL_STERN else ShipPart.VERTICAL_STERN
                    else -> if (currentState.isHorizontal) ShipPart.HORIZONTAL_MIDDLE else ShipPart.VERTICAL_MIDDLE
                }
                
                val newCell = Cell(curX, curY, CellStatus.STATEK, part)
                newGrid[curY][curX] = newCell
                shipCells.add(newCell)
            }
            
            val remainingShips = currentState.availableShips.drop(1)
            val newShips = currentState.ships + Ship(shipCells, shipType)
            
            _uiState.update { it.copy(
                grid = newGrid.map { it.toList() },
                availableShips = remainingShips,
                placementComplete = remainingShips.isEmpty(),
                ships = newShips
            ) }
        }
    }

    fun reset() {
        _uiState.value = SetupBoardUiState()
    }

    fun shuffleShips() {
        var success = false
        while (!success) {
            val tempGrid = Array(10) { y -> Array(10) { x -> Cell(x, y) } }
            val tempShips = mutableListOf<Ship>()
            val allTypes = listOf(
                ShipType.CZTEROMASZTOWIEC,
                ShipType.TRZYMASZTOWIEC, ShipType.TRZYMASZTOWIEC,
                ShipType.DWUMASZTOWIEC, ShipType.DWUMASZTOWIEC, ShipType.DWUMASZTOWIEC,
                ShipType.JEDNOMASZTOWIEC, ShipType.JEDNOMASZTOWIEC, ShipType.JEDNOMASZTOWIEC, ShipType.JEDNOMASZTOWIEC
            )
            var allPlaced = true

            for (type in allTypes) {
                var placed = false
                var attempts = 0
                while (!placed && attempts < 100) {
                    val startX = (0..9).random()
                    val startY = (0..9).random()
                    val isHorizontal = (0..1).random() == 0
                    
                    if (validator.isValidPlacement(tempGrid, startX, startY, type.size, isHorizontal)) {
                        val shipCells = mutableListOf<Cell>()
                        for (i in 0 until type.size) {
                            val curX = if (isHorizontal) startX + i else startX
                            val curY = if (isHorizontal) startY else startY + i
                            
                            val part = when {
                                type.size == 1 -> ShipPart.SINGLE
                                i == 0 -> if (isHorizontal) ShipPart.HORIZONTAL_BOW else ShipPart.VERTICAL_BOW
                                i == type.size - 1 -> if (isHorizontal) ShipPart.HORIZONTAL_STERN else ShipPart.VERTICAL_STERN
                                else -> if (isHorizontal) ShipPart.HORIZONTAL_MIDDLE else ShipPart.VERTICAL_MIDDLE
                            }
                            
                            val newCell = Cell(curX, curY, CellStatus.STATEK, part)
                            tempGrid[curY][curX] = newCell
                            shipCells.add(newCell)
                        }
                        tempShips.add(Ship(shipCells, type))
                        placed = true
                    }
                    attempts++
                }
                if (!placed) {
                    allPlaced = false
                    break
                }
            }

            if (allPlaced) {
                _uiState.update { it.copy(
                    grid = tempGrid.map { it.toList() },
                    availableShips = emptyList(),
                    placementComplete = true,
                    ships = tempShips
                ) }
                success = true
            }
        }
    }
}
