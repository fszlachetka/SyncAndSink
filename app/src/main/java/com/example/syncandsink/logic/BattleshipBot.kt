package com.example.syncandsink.logic

import com.example.syncandsink.model.*

class BattleshipBot {
    private val validator = ShipPlacementValidator()

    fun generateRandomBoard(): Board {
        var grid = List(10) { y -> List(10) { x -> Cell(x, y) } }
        val ships = mutableListOf<Ship>()
        val shipTypes = listOf(
            ShipType.CZTEROMASZTOWIEC,
            ShipType.TRZYMASZTOWIEC, ShipType.TRZYMASZTOWIEC,
            ShipType.DWUMASZTOWIEC, ShipType.DWUMASZTOWIEC, ShipType.DWUMASZTOWIEC,
            ShipType.JEDNOMASZTOWIEC, ShipType.JEDNOMASZTOWIEC, ShipType.JEDNOMASZTOWIEC, ShipType.JEDNOMASZTOWIEC
        )

        for (type in shipTypes) {
            var placed = false
            while (!placed) {
                val x = (0..9).random()
                val y = (0..9).random()
                val isHorizontal = (0..1).random() == 0

                val currentGridArray = Array(10) { row -> grid[row].toTypedArray() }
                if (validator.isValidPlacement(currentGridArray, x, y, type.size, isHorizontal)) {
                    val shipCells = mutableListOf<Cell>()
                    val newGrid = grid.map { it.toMutableList() }
                    for (i in 0 until type.size) {
                        val curX = if (isHorizontal) x + i else x
                        val curY = if (isHorizontal) y else y + i
                        
                        val part = when {
                            type.size == 1 -> ShipPart.SINGLE
                            i == 0 -> if (isHorizontal) ShipPart.HORIZONTAL_BOW else ShipPart.VERTICAL_BOW
                            i == type.size - 1 -> if (isHorizontal) ShipPart.HORIZONTAL_STERN else ShipPart.VERTICAL_STERN
                            else -> if (isHorizontal) ShipPart.HORIZONTAL_MIDDLE else ShipPart.VERTICAL_MIDDLE
                        }
                        
                        val cell = Cell(curX, curY, CellStatus.STATEK, part)
                        newGrid[curY][curX] = cell
                        shipCells.add(cell)
                    }
                    grid = newGrid.map { it.toList() }
                    ships.add(Ship(shipCells, type))
                    placed = true
                }
            }
        }
        return Board(grid, ships)
    }

    fun shuffleOnlyHealthyShips(board: Board): Board {
        val healthyShips = board.ships.filter { ship ->
            ship.cells.all { cell -> board.grid[cell.y][cell.x].status == CellStatus.STATEK }
        }
        val damagedShips = board.ships.filter { ship ->
            ship.cells.any { cell -> 
                val status = board.grid[cell.y][cell.x].status
                status == CellStatus.TRAFIONY || status == CellStatus.ZATOPIONY 
            }
        }

        var success = false
        var finalBoard = board
        var overallAttempts = 0

        while (!success && overallAttempts < 50) {
            overallAttempts++
            val newGrid = List(10) { y ->
                List(10) { x ->
                    val oldCell = board.grid[y][x]
                    // Blokujemy miejsca gdzie są pudła, trafienia lub zatopienia
                    if (oldCell.status == CellStatus.PUDLO || oldCell.status == CellStatus.TRAFIONY || oldCell.status == CellStatus.ZATOPIONY) {
                        oldCell.copy()
                    } else {
                        Cell(x, y)
                    }
                }
            }.map { it.toMutableList() }

            // Umieść części uszkodzonych statków (też blokują miejsce)
            for (ship in damagedShips) {
                for (cell in ship.cells) {
                    if (board.grid[cell.y][cell.x].status == CellStatus.STATEK) {
                        newGrid[cell.y][cell.x] = board.grid[cell.y][cell.x].copy()
                    }
                }
            }

            val newShips = damagedShips.toMutableList()
            var allPlaced = true

            for (ship in healthyShips) {
                var placed = false
                var attempts = 0
                while (!placed && attempts < 100) {
                    val x = (0..9).random()
                    val y = (0..9).random()
                    val isHorizontal = (0..1).random() == 0

                    val currentGridArray = Array(10) { row -> newGrid[row].toTypedArray() }
                    if (validator.isValidPlacement(currentGridArray, x, y, ship.type.size, isHorizontal)) {
                        val shipCells = mutableListOf<Cell>()
                        for (i in 0 until ship.type.size) {
                            val curX = if (isHorizontal) x + i else x
                            val curY = if (isHorizontal) y else y + i
                            val part = when {
                                ship.type.size == 1 -> ShipPart.SINGLE
                                i == 0 -> if (isHorizontal) ShipPart.HORIZONTAL_BOW else ShipPart.VERTICAL_BOW
                                i == ship.type.size - 1 -> if (isHorizontal) ShipPart.HORIZONTAL_STERN else ShipPart.VERTICAL_STERN
                                else -> if (isHorizontal) ShipPart.HORIZONTAL_MIDDLE else ShipPart.VERTICAL_MIDDLE
                            }
                            val cell = Cell(curX, curY, CellStatus.STATEK, part)
                            newGrid[curY][curX] = cell
                            shipCells.add(cell)
                        }
                        newShips.add(Ship(shipCells, ship.type))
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
                finalBoard = Board(newGrid.map { it.toList() }, newShips)
                success = true
            }
        }
        return finalBoard
    }

    fun shuffleExistingBoard(board: Board): Board {
        val ships = board.ships
        var success = false
        var newBoard = board
        
        while (!success) {
            var grid = List(10) { y -> List(10) { x -> Cell(x, y) } }
            val newShips = mutableListOf<Ship>()
            var allPlaced = true

            for (oldShip in ships) {
                var placed = false
                var attempts = 0
                while (!placed && attempts < 100) {
                    val x = (0..9).random()
                    val y = (0..9).random()
                    val isHorizontal = (0..1).random() == 0

                    val currentGridArray = Array(10) { row -> grid[row].toTypedArray() }
                    if (validator.isValidPlacement(currentGridArray, x, y, oldShip.type.size, isHorizontal)) {
                        val shipCells = mutableListOf<Cell>()
                        val newGrid = grid.map { it.toMutableList() }
                        for (i in 0 until oldShip.type.size) {
                            val curX = if (isHorizontal) x + i else x
                            val curY = if (isHorizontal) y else y + i
                            val part = when {
                                oldShip.type.size == 1 -> ShipPart.SINGLE
                                i == 0 -> if (isHorizontal) ShipPart.HORIZONTAL_BOW else ShipPart.VERTICAL_BOW
                                i == oldShip.type.size - 1 -> if (isHorizontal) ShipPart.HORIZONTAL_STERN else ShipPart.VERTICAL_STERN
                                else -> if (isHorizontal) ShipPart.HORIZONTAL_MIDDLE else ShipPart.VERTICAL_MIDDLE
                            }
                            val cell = Cell(curX, curY, CellStatus.STATEK, part)
                            newGrid[curY][curX] = cell
                            shipCells.add(cell)
                        }
                        grid = newGrid.map { it.toList() }
                        newShips.add(Ship(shipCells, oldShip.type))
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
                newBoard = Board(grid, newShips)
                success = true
            }
        }
        return newBoard
    }

    fun makeMove(playerBoard: Board): Cell {
        val grid = playerBoard.grid
        val hitCells = mutableListOf<Cell>()

        for (row in grid) {
            for (cell in row) {
                if (cell.status == CellStatus.TRAFIONY) {
                    hitCells.add(cell)
                }
            }
        }

        if (hitCells.isNotEmpty()) {
            val shuffledHits = hitCells.shuffled()
            for (hit in shuffledHits) {
                val targets = listOf(
                    hit.x to hit.y - 1,
                    hit.x to hit.y + 1,
                    hit.x - 1 to hit.y,
                    hit.x + 1 to hit.y
                )

                val validTargets = targets.filter { (tx, ty) ->
                    tx in 0..9 && ty in 0..9 &&
                            (grid[ty][tx].status == CellStatus.PUSTA || grid[ty][tx].status == CellStatus.STATEK)
                }

                if (validTargets.isNotEmpty()) {
                    val (finalX, finalY) = validTargets.random()
                    return grid[finalY][finalX]
                }
            }
        }

        val availableCells = mutableListOf<Cell>()
        for (row in grid) {
            for (cell in row) {
                if (cell.status == CellStatus.PUSTA || cell.status == CellStatus.STATEK) {
                    availableCells.add(cell)
                }
            }
        }

        return if (availableCells.isNotEmpty()) {
            availableCells.random()
        } else {
            grid[0][0]
        }
    }
}
