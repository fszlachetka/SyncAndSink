package com.example.syncandsink.model

enum class CellStatus {
    PUSTA, STATEK, PUDLO, TRAFIONY, ZATOPIONY
}

enum class ShipType(val size: Int) {
    JEDNOMASZTOWIEC(1),
    DWUMASZTOWIEC(2),
    TRZYMASZTOWIEC(3),
    CZTEROMASZTOWIEC(4)
}

enum class ShipPart {
    SINGLE,
    HORIZONTAL_BOW, HORIZONTAL_MIDDLE, HORIZONTAL_STERN,
    VERTICAL_BOW, VERTICAL_MIDDLE, VERTICAL_STERN
}

data class Cell(
    val x: Int,
    val y: Int,
    val status: CellStatus = CellStatus.PUSTA,
    val shipPart: ShipPart? = null
)

data class Ship(
    val cells: List<Cell>,
    val type: ShipType,
    val isSunk: Boolean = false
)

data class Board(
    val grid: List<List<Cell>> = List(10) { y ->
        List(10) { x ->
            Cell(x, y)
        }
    },
    val ships: List<Ship> = emptyList()
)

enum class TurnState {
    PLAYER_TURN, OPPONENT_TURN, GAME_OVER
}
