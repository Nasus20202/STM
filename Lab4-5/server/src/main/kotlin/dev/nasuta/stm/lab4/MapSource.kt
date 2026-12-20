package dev.nasuta.stm.lab4

import dev.nasuta.stm.mapservice.MapGeometry
import java.awt.image.BufferedImage
import javax.imageio.ImageIO
import kotlin.math.PI

// Map of the chosen city (max 1000x1000 px), created with create_map.sh.
// To use another city, run the script and copy the values it prints.
object MapSource {
    const val NAME = "Gdańsk"
    const val ATTRIBUTION = "© OpenStreetMap contributors"

    private const val ZOOM = 15
    private const val LEFT = 4628380
    private const val TOP = 2678994

    val image: BufferedImage = ImageIO.read(MapSource::class.java.getResource("/map.png"))

    val geometry: MapGeometry = run {
        // LEFT and TOP are counted in pixels from the top-left corner of the world map
        val worldSize = 2 * PI * MapGeometry.EARTH_RADIUS
        val pixelSize = worldSize / (256 shl ZOOM)
        MapGeometry(
            width = image.width,
            height = image.height,
            originX = LEFT * pixelSize - worldSize / 2,
            originY = worldSize / 2 - TOP * pixelSize,
            pixelSize = pixelSize,
        )
    }
}
