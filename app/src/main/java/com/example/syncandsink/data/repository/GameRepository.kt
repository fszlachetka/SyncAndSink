package com.example.syncandsink.data.repository

import com.example.syncandsink.data.local.GameDao
import com.example.syncandsink.data.local.GameResultEntity
import com.example.syncandsink.data.local.UserEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class GameRepository(private val gameDao: GameDao) {

    fun getHistoryForUser(userId: Int): Flow<List<GameResultEntity>> {
        return gameDao.getHistoryForUser(userId)
    }

    suspend fun insertGameResult(userId: Int, opponentName: String, result: String, duration: Long) {
        val gameResult = GameResultEntity(
            userId = userId,
            date = System.currentTimeMillis(),
            opponentName = opponentName,
            result = result,
            duration = duration
        )
        gameDao.insertGameResult(gameResult)
    }

    fun getUserStats(userId: Int): Flow<UserEntity?> {
        return gameDao.getUserStats(userId)
    }

    suspend fun updatePlayerStats(userId: Int, isWin: Boolean) {
        val currentUser = gameDao.getUserStats(userId).first()
        if (currentUser != null) {
            val updatedUser = currentUser.copy(
                wins = if (isWin) currentUser.wins + 1 else currentUser.wins,
                losses = if (!isWin) currentUser.losses + 1 else currentUser.losses
            )
            gameDao.insertOrUpdateUser(updatedUser)
        }
    }
}
