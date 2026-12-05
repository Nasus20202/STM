package dev.nasuta.stm.lab2

import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.PrintStream
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket

// Task 1: server accepting connections in a separate thread
class Server(private val drawView: DrawView) : Thread() {
    var serverSocket: ServerSocket? = null
    var socket: Socket? = null
    var serverPort: Int = 8080

    @Volatile
    var running = true

    override fun run() {
        try {
            // Change: reuseAddress lets the server restart right after "Back"
            serverSocket = ServerSocket()
            serverSocket!!.reuseAddress = true
            serverSocket!!.bind(InetSocketAddress(serverPort))
            while (running) {
                val socket = serverSocket!!.accept()
                this.socket = socket
                handleClient(socket)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // Change: one connection stays open for the whole game (template: one message per connection)
    private fun handleClient(socket: Socket) {
        try {
            socket.tcpNoDelay = true
            drawView.newGame()
            drawView.connected = true

            // Task 2: send paddle 1 and ball data to the client
            // Change: separate thread sends the state ~60 times per second
            val printStream = PrintStream(socket.getOutputStream())
            val sender = Thread {
                while (running && !printStream.checkError()) {
                    printStream.println(drawView.getServerMessage())
                    printStream.flush()
                    try {
                        Thread.sleep(16)
                    } catch (e: InterruptedException) {
                        break
                    }
                }
            }
            sender.start()

            // Task 2: receive paddle 2 position from the client
            val reader = BufferedReader(InputStreamReader(socket.getInputStream()))
            while (running) {
                val line = reader.readLine() ?: break
                drawView.applyClientMessage(line)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            // Change: client left -> wait for the next one
            drawView.connected = false
            drawView.newGame()
            socket.close()
        }
    }

    // Change: stops the server (used by "Back")
    fun close() {
        running = false
        socket?.close()
        serverSocket?.close()
    }
}
