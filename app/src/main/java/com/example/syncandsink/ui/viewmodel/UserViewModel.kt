package com.example.syncandsink.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.syncandsink.data.local.AppDatabase
import com.example.syncandsink.data.local.UserEntity
import com.example.syncandsink.data.session.SessionManager
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch

class UserViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = AppDatabase.getDatabase(application).gameDao()
    private val sessionManager = SessionManager.getInstance(application)

    private val _navigateToMenu = MutableSharedFlow<Unit>()
    val navigateToMenu = _navigateToMenu.asSharedFlow()

    fun saveUser(nickname: String) {
        if (nickname.isBlank()) return
        
        viewModelScope.launch {
            var user = dao.getUserByNickname(nickname)
            if (user == null) {
                val newUser = UserEntity(nickname = nickname)
                dao.insertOrUpdateUser(newUser)
                user = dao.getUserByNickname(nickname)
            }
            
            user?.let {
                sessionManager.saveActiveUserId(it.id)
                _navigateToMenu.emit(Unit)
            }
        }
    }
}
