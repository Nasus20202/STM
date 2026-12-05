package dev.nasuta.stm.lab2

import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.PrintStream
import java.net.InetSocketAddress
import java.net.Socket

// Task 1: client receiving messages from the server in a separate thread
class Client(private val drawView: DrawView) : Thread() {
    var dstAddress: String = "0.0.0.0"
    var dstPort: Int = 8080
    var messageInput: String = "NO RESPONSE YET"
    var socket: Socket? = null

    @Volatile
    var running = true

    override fun run() {
        while (running) {
            try {
                // Change: one connection stays open for the whole game (template: one message per connection)
                val socket = Socket()
                this.socket = socket
                socket.connect(InetSocketAddress(dstAddress, dstPort), 2000)
                socket.tcpNoDelay = true

                // Task 2: send paddle 2 position to the server
                // Change: separate thread sends the paddle ~60 times per second
                val printStream = PrintStream(socket.getOutputStream())
                val sender = Thread {
                    while (running && !printStream.checkError()) {
                        printStream.println(drawView.getClientMessage())
                        printStream.flush()
                        try {
                            Thread.sleep(16)
                        } catch (e: InterruptedException) {
                            break
                        }
                    }
                }
                sender.start()

                // Task 2: receive paddle 1 and ball data from the server
                // Change: read line by line with BufferedReader (template: ByteArray buffer)
                val reader = BufferedReader(InputStreamReader(socket.getInputStream()))
                while (running) {
                    messageInput = reader.readLine() ?: break
                    drawView.applyServerMessage(messageInput)
                    drawView.connected = true
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }

            // Change: connection lost -> retry every second
            drawView.connected = false
            socket?.close()
            if (running) {
                try {
                    sleep(1000)
                } catch (e: InterruptedException) {
                    break
                }
            }
        }
    }

    // Change: stops the client (used by "Back")
    fun close() {
        running = false
        socket?.close()
        interrupt()
    }
}
