package dev.nasuta.stm.lab3

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothServerSocket
import java.io.IOException

// Task 4: server thread waiting for a client
@SuppressLint("MissingPermission")
class Server(
    private val adapter: BluetoothAdapter,
    private val listener: ChatListener,
) : Thread() {
    private var serverSocket: BluetoothServerSocket? = null

    @Volatile
    private var running = true

    override fun run() {
        try {
            serverSocket = adapter.listenUsingRfcommWithServiceRecord(APP_NAME, APP_UUID)
            val socket = serverSocket!!.accept()
            // Change: only one client at a time - stop listening after accept()
            serverSocket?.close()
            listener.onConnected(socket)
        } catch (e: IOException) {
            if (running) {
                listener.onError("Server error: ${e.message}")
            }
        }
    }

    fun close() {
        running = false
        try {
            serverSocket?.close()
        } catch (_: IOException) {
        }
    }
}
