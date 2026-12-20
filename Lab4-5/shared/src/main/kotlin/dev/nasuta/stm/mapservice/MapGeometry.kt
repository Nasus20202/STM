package dev.nasuta.stm.mapservice

import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.tan

const val SERVER_PORT = 50051

// Lab 4, task 2: conversion between pixels, meters (EPSG:3857) and longitude/latitude.
// The map uses the Web Mercator projection, so pixels and meters differ only by scale and offset.
class MapGeometry(
    val width: Int,
    val height: Int,
    val originX: Double,
    val originY: Double,
    val pixelSize: Double,
) {
    // Geographic coordinates of the center of a pixel
    fun pixelToX(column: Int): Double = originX + (column + 0.5) * pixelSize
    fun pixelToY(row: Int): Double = originY - (row + 0.5) * pixelSize
    fun pixelToLon(column: Int): Double = Math.toDegrees(pixelToX(column) / EARTH_RADIUS)
    fun pixelToLat(row: Int): Double =
        Math.toDegrees(2 * atan(exp(pixelToY(row) / EARTH_RADIUS)) - PI / 2)

    // Pixel containing the given point (may be outside the map)
    fun xToPixel(x: Double): Int = toPixel((x - originX) / pixelSize)
    fun yToPixel(y: Double): Int = toPixel((originY - y) / pixelSize)
    fun lonToPixel(lon: Double): Int = xToPixel(EARTH_RADIUS * Math.toRadians(lon))
    fun latToPixel(lat: Double): Int {
        require(lat > -90 && lat < 90) { "Latitude must be between -90 and 90" }
        return yToPixel(EARTH_RADIUS * ln(tan(PI / 4 + Math.toRadians(lat) / 2)))
    }

    private fun toPixel(value: Double): Int {
        require(value.isFinite()) { "Coordinates must be finite numbers" }
        return floor(value).toInt()
    }

    // Checks the order of the corners and whether the area lies inside the map
    fun requireValidArea(left: Int, top: Int, right: Int, bottom: Int) {
        require(left <= right && top <= bottom) {
            "The first point must be the top-left corner and the second one the bottom-right corner"
        }
        require(left >= 0 && top >= 0 && right < width && bottom < height) {
            "The area is outside the map"
        }
    }

    companion object {
        const val EARTH_RADIUS = 6378137.0
    }
}
