package com.example.syncandsink.bluetooth

import com.example.syncandsink.model.CellStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class MockBluetoothController : ConnectionController {
    private val _connectionState = MutableStateFlow(ConnectionState.CONNECTED)
    override val connectionState = _connectionState.asStateFlow()

    private val _isServer = MutableStateFlow(false)
    override val isServer = _isServer.asStateFlow()

    private val _messages = MutableSharedFlow<String>()
    override val messages = _messages.asSharedFlow()

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    override fun startServer() {
        _isServer.value = true
        _connectionState.value = ConnectionState.CONNECTED
    }

    override fun connectToDevice(device: android.bluetooth.BluetoothDevice) {
        _isServer.value = false
        _connectionState.value = ConnectionState.CONNECTED
    }

    override fun sendMessage(message: String) {
        scope.launch {
            val parts = message.split(":")
            when (parts[0]) {
                "FIRE" -> {
                    val x = parts[1].toInt()
                    val y = parts[2].toInt()
                    delay(1000)
                    
                    // Prosta logika: trafienie jeśli x+y jest parzyste
                    val isHit = (x + y) % 2 == 0
                    val status = if (isHit) CellStatus.TRAFIONY else CellStatus.PUDLO
                    
                    _messages.emit("RESULT:${status.name}:$x:$y")
                    
                    if (status == CellStatus.PUDLO) {
                        delay(1000)
                        sendBotFire()
                    }
                }
                "RESULT" -> {
                    val status = try { CellStatus.valueOf(parts[1]) } catch(e: Exception) { CellStatus.PUDLO }
                    if (status == CellStatus.TRAFIONY || status == CellStatus.ZATOPIONY) {
                        delay(1000)
                        sendBotFire()
                    }
                }
                "GAME_OVER" -> { }
            }
        }
    }

    private suspend fun sendBotFire() {
        val x = (0..9).random()
        val y = (0..9).random()
        _messages.emit("FIRE:$x:$y")
    }

    override fun disconnect() {
        _connectionState.value = ConnectionState.DISCONNECTED
    }
}
