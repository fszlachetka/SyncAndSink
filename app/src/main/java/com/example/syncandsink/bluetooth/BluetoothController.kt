package com.example.syncandsink.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothServerSocket
import android.bluetooth.BluetoothSocket
import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.UUID

enum class ConnectionState {
    DISCONNECTED, CONNECTING, CONNECTED, ERROR_DISCONNECTED
}

 // klasa zarzadzajaca bluetooth P2P klient - serwer

@SuppressLint("MissingPermission")
class BluetoothController private constructor(context: Context) : ConnectionController {
    private val bluetoothAdapter: BluetoothAdapter? = 
        (context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager).adapter

    private val _connectionState = MutableStateFlow(ConnectionState.DISCONNECTED)
    override val connectionState = _connectionState.asStateFlow()

    private val _isServer = MutableStateFlow(false)
    override val isServer = _isServer.asStateFlow()

    private val _messages = MutableSharedFlow<String>(replay = 5)
    override val messages = _messages.asSharedFlow()

    private var serverSocket: BluetoothServerSocket? = null
    private var activeSocket: BluetoothSocket? = null
    
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    companion object {
        private const val SERVICE_NAME = "SyncAndSink"
        private val APP_UUID: UUID = UUID.fromString("8ce255c0-200a-11e0-ac64-0800200c9a66")
        
        @Volatile
        private var INSTANCE: BluetoothController? = null
        
        fun getInstance(context: Context): BluetoothController {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: BluetoothController(context.applicationContext).also { INSTANCE = it }
            }
        }
    }


    // uruchamia serwer bt nasluchujacu na polaczenia

    override fun startServer() {
        scope.launch {
            if (_connectionState.value != ConnectionState.DISCONNECTED) return@launch
            
            _connectionState.value = ConnectionState.CONNECTING
            _isServer.value = true
            try {
                serverSocket = bluetoothAdapter?.listenUsingRfcommWithServiceRecord(SERVICE_NAME, APP_UUID)
                val socket = withContext(Dispatchers.IO) {
                    serverSocket?.accept()
                }
                serverSocket?.close()
                serverSocket = null
                
                socket?.let { 
                    handleConnection(it)
                } ?: run {
                    _connectionState.value = ConnectionState.DISCONNECTED
                }
            } catch (e: IOException) {
                _connectionState.value = ConnectionState.DISCONNECTED
                serverSocket?.close()
                serverSocket = null
            }
        }
    }


    //laczy się z innym urządzeniem bt jako klient.
    override fun connectToDevice(device: BluetoothDevice) {
        scope.launch {
            if (_connectionState.value != ConnectionState.DISCONNECTED) return@launch

            _connectionState.value = ConnectionState.CONNECTING
            _isServer.value = false
            try {
                val socket = device.createRfcommSocketToServiceRecord(APP_UUID)
                bluetoothAdapter?.cancelDiscovery()
                
                withContext(Dispatchers.IO) {
                    socket.connect()
                }
                handleConnection(socket)
            } catch (e: IOException) {
                _connectionState.value = ConnectionState.DISCONNECTED
            }
        }
    }


    // obluguje active socket czytając dane jakie przychodza

    private suspend fun handleConnection(socket: BluetoothSocket) {
        activeSocket = socket
        _connectionState.value = ConnectionState.CONNECTED
        
        withContext(Dispatchers.IO) {
            val reader = socket.inputStream.bufferedReader()
            try {
                while (true) {
                    val line = reader.readLine() ?: break
                    _messages.emit(line)
                }
            } catch (e: IOException) {
                _connectionState.value = ConnectionState.ERROR_DISCONNECTED
            } finally {
                disconnectInternal()
            }
        }
    }


     // wysyla txt przez aktywne polaczenie

    override fun sendMessage(message: String) {
        scope.launch {
            try {
                val formattedMessage = if (message.endsWith("\n")) message else "$message\n"
                activeSocket?.outputStream?.write(formattedMessage.toByteArray())
                activeSocket?.outputStream?.flush()
            } catch (e: IOException) {
                _connectionState.value = ConnectionState.ERROR_DISCONNECTED
                disconnectInternal()
            }
        }
    }

    private fun disconnectInternal() {
        try {
            activeSocket?.close()
            serverSocket?.close()
        } catch (e: IOException) {
            // Ignoruj błędy przy zamykaniu
        } finally {
            activeSocket = null
            serverSocket = null
        }
    }

    override fun disconnect() {
        disconnectInternal()
        _isServer.value = false
        _connectionState.value = ConnectionState.DISCONNECTED
    }
}
