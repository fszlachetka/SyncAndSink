package com.example.syncandsink.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface GameDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateUser(user: UserEntity)

    @Query("SELECT * FROM users WHERE nickname = :nickname LIMIT 1")
    suspend fun getUserByNickname(nickname: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :userId")
    fun getUserStats(userId: Int): Flow<UserEntity?>

    @Insert
    suspend fun insertGameResult(result: GameResultEntity): Long

    @Query("SELECT * FROM game_results WHERE userId = :userId ORDER BY date DESC")
    fun getHistoryForUser(userId: Int): Flow<List<GameResultEntity>>
}
