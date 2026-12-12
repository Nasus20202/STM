package dev.nasuta.stm.lab3

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import java.io.IOException

// Task 4: client thread connecting to the server selected from the list
@SuppressLint("MissingPermission")
class Client(
    private val device: BluetoothDevice,
    private val listener: ChatListener,
) : Thread() {
    private var socket: BluetoothSocket? = null

    @Volatile
    private var running = true

    override fun run() {
        try {
            val socket = device.createRfcommSocketToServiceRecord(APP_UUID)
            this.socket = socket
            socket.connect()
            listener.onConnected(socket)
        } catch (e: IOException) {
            if (running) {
                close()
                listener.onError("Could not connect: ${e.message}")
            }
        }
    }

    fun close() {
        if (!running) return
        running = false
        try {
            socket?.close()
        } catch (_: IOException) {
        }
    }
}
