package dev.nasuta.stm.lab4

import com.google.protobuf.ByteString
import dev.nasuta.stm.mapservice.LatLonArea
import dev.nasuta.stm.mapservice.MapGeometry
import dev.nasuta.stm.mapservice.MapImage
import dev.nasuta.stm.mapservice.MapInfo
import dev.nasuta.stm.mapservice.MapInfoRequest
import dev.nasuta.stm.mapservice.MapServiceGrpcKt
import dev.nasuta.stm.mapservice.MetricArea
import dev.nasuta.stm.mapservice.PixelArea
import io.grpc.Status
import io.grpc.StatusException
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import javax.imageio.ImageIO

// GRPC service returning a part of the map
class MapServiceImpl(
    private val image: BufferedImage = MapSource.image,
    private val geometry: MapGeometry = MapSource.geometry,
) : MapServiceGrpcKt.MapServiceCoroutineImplBase() {

    override suspend fun getMapInfo(request: MapInfoRequest): MapInfo =
        MapInfo.newBuilder()
            .setName(MapSource.NAME)
            .setAttribution(MapSource.ATTRIBUTION)
            .setWidth(geometry.width)
            .setHeight(geometry.height)
            .setOriginX(geometry.originX)
            .setOriginY(geometry.originY)
            .setPixelSize(geometry.pixelSize)
            .build()

    // Lab 4, task 1: parameters as pixel coordinates
    override suspend fun getMapByPixels(request: PixelArea): MapImage = handle("pixels") {
        crop(request.left, request.top, request.right, request.bottom)
    }

    // Lab 4, task 2: parameters as geographic coordinates in meters (EPSG:3857)
    override suspend fun getMapByMeters(request: MetricArea): MapImage = handle("meters") {
        crop(
            geometry.xToPixel(request.left),
            geometry.yToPixel(request.top),
            geometry.xToPixel(request.right),
            geometry.yToPixel(request.bottom),
        )
    }

    // Lab 4, task 2: parameters as longitude and latitude
    override suspend fun getMapByLatLon(request: LatLonArea): MapImage = handle("lat/lon") {
        crop(
            geometry.lonToPixel(request.west),
            geometry.latToPixel(request.north),
            geometry.lonToPixel(request.east),
            geometry.latToPixel(request.south),
        )
    }

    // Lab 4, task 3: cut the requested area out of the map (both corner pixels included)
    private fun crop(left: Int, top: Int, right: Int, bottom: Int): MapImage {
        geometry.requireValidArea(left, top, right, bottom)
        println("  -> pixels ($left, $top) - ($right, $bottom)")
        val part = image.getSubimage(left, top, right - left + 1, bottom - top + 1)
        val output = ByteArrayOutputStream()
        ImageIO.write(part, "png", output)
        return MapImage.newBuilder().setPng(ByteString.copyFrom(output.toByteArray())).build()
    }

    // Wrong parameters are reported to the client as INVALID_ARGUMENT
    private fun handle(type: String, block: () -> MapImage): MapImage {
        println("Request with coordinates in $type")
        try {
            return block()
        } catch (e: IllegalArgumentException) {
            println("  -> rejected: ${e.message}")
            throw StatusException(Status.INVALID_ARGUMENT.withDescription(e.message))
        }
    }
}
