package com.example.syncandsink.ui.viewmodel

import androidx.lifecycle.ViewModel
import com.example.syncandsink.model.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class SetupViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(SetupUiState())
    val uiState: StateFlow<SetupUiState> = _uiState.asStateFlow()

    private val shipsToPlace = mutableListOf(
        ShipType.CZTEROMASZTOWIEC,
        ShipType.TRZYMASZTOWIEC, ShipType.TRZYMASZTOWIEC,
        ShipType.DWUMASZTOWIEC, ShipType.DWUMASZTOWIEC, ShipType.DWUMASZTOWIEC,
        ShipType.JEDNOMASZTOWIEC, ShipType.JEDNOMASZTOWIEC, ShipType.JEDNOMASZTOWIEC, ShipType.JEDNOMASZTOWIEC
    )

    init {
        _uiState.update { it.copy(currentShipType = shipsToPlace.firstOrNull()) }
    }

    fun toggleOrientation() {
        _uiState.update { it.copy(isHorizontal = !it.isHorizontal) }
    }

    fun onCellClick(x: Int, y: Int) {
        val currentType = _uiState.value.currentShipType ?: return
        val isHorizontal = _uiState.value.isHorizontal
        
        if (canPlaceShip(x, y, currentType, isHorizontal)) {
            placeShip(x, y, currentType, isHorizontal)
        }
    }

    private fun canPlaceShip(startX: Int, startY: Int, type: ShipType, isHorizontal: Boolean): Boolean {
        val size = type.size
        val board = _uiState.value.board
        
        for (i in 0 until size) {
            val x = if (isHorizontal) startX + i else startX
            val y = if (isHorizontal) startY else startY + i

            if (x >= 10 || y >= 10) return false
            
            // Sprawdź czy ten i sasiedzi zajeci
            for (dx in -1..1) {
                for (dy in -1..1) {
                    val nx = x + dx
                    val ny = y + dy
                    if (nx in 0..9 && ny in 0..9) {
                        if (board.grid[ny][nx].status == CellStatus.STATEK) return false
                    }
                }
            }
        }
        return true
    }

    private fun placeShip(startX: Int, startY: Int, type: ShipType, isHorizontal: Boolean) {
        val size = type.size
        val newCells = mutableListOf<Cell>()
        
        _uiState.update { currentState ->
            val newGrid = currentState.board.grid.map { row -> row.toMutableList() }
            
            for (i in 0 until size) {
                val x = if (isHorizontal) startX + i else startX
                val y = if (isHorizontal) startY else startY + i
                val cell = Cell(x, y, CellStatus.STATEK)
                newGrid[y][x] = cell
                newCells.add(cell)
            }
            
            val newShip = Ship(cells = newCells, type = type)
            val updatedShips = currentState.board.ships + newShip
            
            shipsToPlace.removeAt(0)
            val nextShipType = shipsToPlace.firstOrNull()
            
            currentState.copy(
                board = Board(grid = newGrid, ships = updatedShips),
                currentShipType = nextShipType,
                allShipsPlaced = nextShipType == null
            )
        }
    }

    fun resetBoard() {
        shipsToPlace.clear()
        shipsToPlace.addAll(listOf(
            ShipType.CZTEROMASZTOWIEC,
            ShipType.TRZYMASZTOWIEC, ShipType.TRZYMASZTOWIEC,
            ShipType.DWUMASZTOWIEC, ShipType.DWUMASZTOWIEC, ShipType.DWUMASZTOWIEC,
            ShipType.JEDNOMASZTOWIEC, ShipType.JEDNOMASZTOWIEC, ShipType.JEDNOMASZTOWIEC, ShipType.JEDNOMASZTOWIEC
        ))
        _uiState.value = SetupUiState(currentShipType = shipsToPlace.firstOrNull())
    }

    fun shuffleShips() {
        resetBoard()
        val allTypes = listOf(
            ShipType.CZTEROMASZTOWIEC,
            ShipType.TRZYMASZTOWIEC, ShipType.TRZYMASZTOWIEC,
            ShipType.DWUMASZTOWIEC, ShipType.DWUMASZTOWIEC, ShipType.DWUMASZTOWIEC,
            ShipType.JEDNOMASZTOWIEC, ShipType.JEDNOMASZTOWIEC, ShipType.JEDNOMASZTOWIEC, ShipType.JEDNOMASZTOWIEC
        )

        var success = false
        while (!success) {
            val tempGrid = Array(10) { Array(10) { Cell(it, it, CellStatus.PUSTA) } }

            for (y in 0 until 10) {
                for (x in 0 until 10) {
                    tempGrid[y][x] = Cell(x, y, CellStatus.PUSTA)
                }
            }
            val tempShips = mutableListOf<Ship>()
            var allPlaced = true

            for (type in allTypes) {
                var placed = false
                var attempts = 0
                while (!placed && attempts < 100) {
                    val startX = (0..9).random()
                    val startY = (0..9).random()
                    val isHorizontal = (0..1).random() == 0
                    
                    if (canPlaceShipInGrid(tempGrid, startX, startY, type, isHorizontal)) {
                        val newCells = mutableListOf<Cell>()
                        for (i in 0 until type.size) {
                            val x = if (isHorizontal) startX + i else startX
                            val y = if (isHorizontal) startY else startY + i
                            val cell = Cell(x, y, CellStatus.STATEK)
                            tempGrid[y][x] = cell
                            newCells.add(cell)
                        }
                        tempShips.add(Ship(cells = newCells, type = type))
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
                _uiState.update { currentState ->
                    currentState.copy(
                        board = Board(grid = tempGrid.map { it.toList() }.toList(), ships = tempShips),
                        currentShipType = null,
                        allShipsPlaced = true
                    )
                }
                shipsToPlace.clear()
                success = true
            }
        }
    }

    private fun canPlaceShipInGrid(grid: Array<Array<Cell>>, startX: Int, startY: Int, type: ShipType, isHorizontal: Boolean): Boolean {
        val size = type.size
        for (i in 0 until size) {
            val x = if (isHorizontal) startX + i else startX
            val y = if (isHorizontal) startY else startY + i
            if (x >= 10 || y >= 10) return false
            for (dx in -1..1) {
                for (dy in -1..1) {
                    val nx = x + dx
                    val ny = y + dy
                    if (nx in 0..9 && ny in 0..9) {
                        if (grid[ny][nx].status == CellStatus.STATEK) return false
                    }
                }
            }
        }
        return true
    }
}

data class SetupUiState(
    val board: Board = Board(),
    val isHorizontal: Boolean = true,
    val currentShipType: ShipType? = null,
    val allShipsPlaced: Boolean = false
)
