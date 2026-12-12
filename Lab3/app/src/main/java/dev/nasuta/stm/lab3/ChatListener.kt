package dev.nasuta.stm.lab3

import android.bluetooth.BluetoothSocket
import java.util.UUID

// Task 3: UUID generated for this application
val APP_UUID: UUID = UUID.fromString("29fa800f-c824-46b7-98c2-845b1f5920f5")
const val APP_NAME = "STM Lab3 Chat"

// Change: callbacks from the Bluetooth threads to MainActivity
interface ChatListener {
    fun onConnected(socket: BluetoothSocket)
    fun onMessage(message: String)
    fun onDisconnected()
    fun onError(message: String)
}
