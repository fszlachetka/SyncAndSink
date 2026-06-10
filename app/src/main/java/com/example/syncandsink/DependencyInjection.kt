package com.example.syncandsink

import android.content.Context
import com.example.syncandsink.bluetooth.BluetoothController
import com.example.syncandsink.bluetooth.ConnectionController
import com.example.syncandsink.bluetooth.MockBluetoothController

object DependencyInjection {
    private var useMock: Boolean = false

    fun setUseMock(mock: Boolean) {
        useMock = mock
    }

    fun getConnectionController(context: Context): ConnectionController {
        return if (useMock) {
            MockBluetoothController()
        } else {
            BluetoothController.getInstance(context)
        }
    }
}
