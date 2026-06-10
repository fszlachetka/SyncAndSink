package com.example.syncandsink.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.syncandsink.data.local.AppDatabase
import com.example.syncandsink.data.local.GameResultEntity
import com.example.syncandsink.data.local.UserEntity
import com.example.syncandsink.data.session.SessionManager
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = AppDatabase.getDatabase(application).gameDao()
    private val sessionManager = SessionManager.getInstance(application)

    @OptIn(ExperimentalCoroutinesApi::class)
    val history: Flow<List<GameResultEntity>> = sessionManager.activeUserIdFlow
        .filterNotNull()
        .flatMapLatest { userId ->
            dao.getHistoryForUser(userId)
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    val userStats: Flow<UserEntity?> = sessionManager.activeUserIdFlow
        .filterNotNull()
        .flatMapLatest { userId ->
            dao.getUserStats(userId)
        }
}
