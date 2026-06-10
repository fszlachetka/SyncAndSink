package com.example.syncandsink.logic

import com.example.syncandsink.model.Cell
import com.example.syncandsink.model.CellStatus

class ShipPlacementValidator {

    fun isValidPlacement(
        board: Array<Array<Cell>>,
        startX: Int,
        startY: Int,
        length: Int,
        isHorizontal: Boolean
    ): Boolean {
        //Sprawdzenie granic planszy
        if (isHorizontal) {
            if (startX + length > 10 || startY !in 0..9 || startX < 0) return false
        } else {
            if (startY + length > 10 || startX !in 0..9 || startY < 0) return false
        }

        //sprawdzenie pól zajmowanych przez statek i ich sasiadow
        for (i in 0 until length) {
            val currentX = if (isHorizontal) startX + i else startX
            val currentY = if (isHorizontal) startY else startY + i

            //sprawdzenie każdego pola i jego sąsiadów
            for (dx in -1..1) {
                for (dy in -1..1) {
                    val checkX = currentX + dx
                    val checkY = currentY + dy

                    // jesli pole jest na planszy
                    if (checkX in 0..9 && checkY in 0..9) {
                        if (board[checkY][checkX].status != CellStatus.PUSTA) {
                            return false
                        }
                    }
                }
            }
        }

        return true
    }
}
