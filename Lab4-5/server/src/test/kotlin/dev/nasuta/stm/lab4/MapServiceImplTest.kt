package dev.nasuta.stm.lab4

import dev.nasuta.stm.mapservice.LatLonArea
import dev.nasuta.stm.mapservice.MapImage
import dev.nasuta.stm.mapservice.MetricArea
import dev.nasuta.stm.mapservice.PixelArea
import io.grpc.Status
import io.grpc.StatusException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.awt.image.BufferedImage
import javax.imageio.ImageIO

class MapServiceImplTest {
    private val service = MapServiceImpl()
    private val geometry = MapSource.geometry

    private fun byPixels(left: Int, top: Int, right: Int, bottom: Int) = runBlocking {
        service.getMapByPixels(
            PixelArea.newBuilder().setLeft(left).setTop(top).setRight(right).setBottom(bottom).build()
        )
    }

    private fun byLatLon(west: Double, north: Double, east: Double, south: Double) = runBlocking {
        service.getMapByLatLon(
            LatLonArea.newBuilder().setWest(west).setNorth(north).setEast(east).setSouth(south).build()
        )
    }

    private fun decode(image: MapImage): BufferedImage = ImageIO.read(image.png.newInput())

    private fun assertRejected(block: () -> Unit) {
        val error = assertThrows(StatusException::class.java) { block() }
        assertEquals(Status.Code.INVALID_ARGUMENT, error.status.code)
    }

    @Test
    fun pixelsReturnTheRightPartOfTheMap() {
        val part = decode(byPixels(100, 200, 399, 349))
        assertEquals(300, part.width)
        assertEquals(150, part.height)
        for (y in 0 until part.height) {
            for (x in 0 until part.width) {
                assertEquals(MapSource.image.getRGB(100 + x, 200 + y), part.getRGB(x, y))
            }
        }
    }

    @Test
    fun wholeMapCanBeRequested() {
        val part = decode(byPixels(0, 0, 999, 999))
        assertEquals(1000, part.width)
        assertEquals(1000, part.height)
    }

    @Test
    fun allCoordinateTypesReturnTheSameImage() {
        val expected = byPixels(100, 200, 399, 349).png
        val meters = runBlocking {
            service.getMapByMeters(
                MetricArea.newBuilder()
                    .setLeft(geometry.pixelToX(100)).setTop(geometry.pixelToY(200))
                    .setRight(geometry.pixelToX(399)).setBottom(geometry.pixelToY(349))
                    .build()
            )
        }
        val latLon = byLatLon(
            geometry.pixelToLon(100), geometry.pixelToLat(200),
            geometry.pixelToLon(399), geometry.pixelToLat(349),
        )
        assertEquals(expected, meters.png)
        assertEquals(expected, latLon.png)
    }

    @Test
    fun mapIsCenteredOnTheCoordinatesGivenToCreateMap() {
        // create_map.sh 54.3500 18.6500
        assertEquals(54.35, geometry.pixelToLat(500), 0.0001)
        assertEquals(18.65, geometry.pixelToLon(500), 0.0001)
    }

    @Test
    fun wrongParametersAreRejected() {
        assertRejected { byPixels(-1, 0, 10, 10) }
        assertRejected { byPixels(0, 0, 1000, 10) }
        assertRejected { byPixels(20, 0, 10, 10) }
        assertRejected { byLatLon(21.0, 52.3, 21.1, 52.2) } // Warsaw
        assertRejected { byLatLon(18.65, 95.0, 18.66, 54.35) }
        assertRejected { byLatLon(Double.NaN, 54.36, 18.66, 54.35) }
    }
}
