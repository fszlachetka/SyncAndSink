package com.example.syncandsink.bluetooth

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface ConnectionController {
    val connectionState: StateFlow<ConnectionState>
    val messages: Flow<String>
    val isServer: StateFlow<Boolean>
    
    fun startServer()
    fun connectToDevice(device: android.bluetooth.BluetoothDevice)
    fun sendMessage(message: String)
    fun disconnect()
}
