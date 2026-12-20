package dev.nasuta.stm.lab4

import dev.nasuta.stm.mapservice.SERVER_PORT
import io.grpc.ServerBuilder
import java.net.Inet4Address
import java.net.NetworkInterface

// Starts the gRPC server
fun main() {
    val server = ServerBuilder.forPort(SERVER_PORT)
        .addService(MapServiceImpl())
        .build()
        .start()
    println("Map service (${MapSource.NAME}) is running on port $SERVER_PORT")
    println("Address for the emulator: 10.0.2.2")
    println("Addresses for a phone in the same network: ${getMyIps().joinToString()}")
    server.awaitTermination()
}

private fun getMyIps(): List<String> =
    NetworkInterface.getNetworkInterfaces().toList()
        .filter { it.isUp && !it.isLoopback }
        .flatMap { it.inetAddresses.toList() }
        .filterIsInstance<Inet4Address>()
        .mapNotNull { it.hostAddress }
