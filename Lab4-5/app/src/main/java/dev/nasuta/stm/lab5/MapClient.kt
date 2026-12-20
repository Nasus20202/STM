package dev.nasuta.stm.lab5

import dev.nasuta.stm.mapservice.LatLonArea
import dev.nasuta.stm.mapservice.MapImage
import dev.nasuta.stm.mapservice.MapInfo
import dev.nasuta.stm.mapservice.MapInfoRequest
import dev.nasuta.stm.mapservice.MapServiceGrpcKt
import dev.nasuta.stm.mapservice.MetricArea
import dev.nasuta.stm.mapservice.PixelArea
import dev.nasuta.stm.mapservice.SERVER_PORT
import io.grpc.ManagedChannel
import io.grpc.ManagedChannelBuilder
import java.util.concurrent.TimeUnit

// Lab 5, task 1: generating requests to the service (gRPC)
class MapClient(host: String) {
    private val channel: ManagedChannel =
        ManagedChannelBuilder.forAddress(host, SERVER_PORT).usePlaintext().build()

    // Every call has a time limit, so the app never waits forever
    private val stub
        get() = MapServiceGrpcKt.MapServiceCoroutineStub(channel)
            .withDeadlineAfter(10, TimeUnit.SECONDS)

    suspend fun getInfo(): MapInfo = stub.getMapInfo(MapInfoRequest.getDefaultInstance())

    suspend fun getByPixels(left: Int, top: Int, right: Int, bottom: Int): MapImage =
        stub.getMapByPixels(
            PixelArea.newBuilder()
                .setLeft(left).setTop(top).setRight(right).setBottom(bottom)
                .build()
        )

    suspend fun getByMeters(left: Double, top: Double, right: Double, bottom: Double): MapImage =
        stub.getMapByMeters(
            MetricArea.newBuilder()
                .setLeft(left).setTop(top).setRight(right).setBottom(bottom)
                .build()
        )

    suspend fun getByLatLon(west: Double, north: Double, east: Double, south: Double): MapImage =
        stub.getMapByLatLon(
            LatLonArea.newBuilder()
                .setWest(west).setNorth(north).setEast(east).setSouth(south)
                .build()
        )

    fun close() {
        channel.shutdownNow()
    }
}
