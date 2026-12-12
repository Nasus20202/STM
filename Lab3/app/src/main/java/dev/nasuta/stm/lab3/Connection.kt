package dev.nasuta.stm.lab3

import android.bluetooth.BluetoothSocket
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStreamReader
import java.io.PrintStream
import java.util.concurrent.Executors

// Task 5: exchanging text messages over the open socket
// Change: one message per line (UTF-8), read with BufferedReader
class Connection(
    private val socket: BluetoothSocket,
    private val listener: ChatListener,
) : Thread() {
    private val output = PrintStream(socket.outputStream, true, Charsets.UTF_8.name())
    private val sender = Executors.newSingleThreadExecutor()

    @Volatile
    private var running = true

    // Task 5: receiving runs in this thread
    override fun run() {
        try {
            val reader = BufferedReader(InputStreamReader(socket.inputStream, Charsets.UTF_8))
            while (running) {
                val line = reader.readLine() ?: break
                listener.onMessage(line)
            }
        } catch (_: IOException) {
        }
        if (running) {
            close()
            listener.onDisconnected()
        }
    }

    // Task 5: sending runs in a separate thread so the UI is not blocked
    fun send(message: String) {
        if (!running) return
        sender.execute {
            output.println(message)
            if (output.checkError()) {
                listener.onError("Could not send the message")
            }
        }
    }

    fun close() {
        running = false
        sender.shutdown()
        try {
            socket.close()
        } catch (_: IOException) {
        }
    }
}
