package dev.nasuta.stm.lab5

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

// Lab 5, task 2: scaled-down map of the whole area with the selected rectangle
class OverviewMapView(context: Context, attrs: AttributeSet?) : View(context, attrs) {

    var map: Bitmap? = null
        set(value) {
            field = value
            invalidate()
        }

    // Selected area in map pixels (both corner pixels included)
    var selection: Rect? = null
        set(value) {
            field = value
            invalidate()
        }

    // Called when the user draws a rectangle
    var onSelectionDrawn: (Rect) -> Unit = {}

    private val mapPaint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val fillPaint = Paint().apply { color = Color.argb(60, 255, 0, 0) }
    private val borderPaint = Paint().apply {
        color = Color.RED
        style = Paint.Style.STROKE
        strokeWidth = 2 * resources.displayMetrics.density
    }

    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private var startX = 0f
    private var startY = 0f
    private var drawing = false

    // Position of the map inside the view
    private fun mapRect(map: Bitmap): RectF {
        val scale = min(width.toFloat() / map.width, height.toFloat() / map.height)
        val left = (width - map.width * scale) / 2
        val top = (height - map.height * scale) / 2
        return RectF(left, top, left + map.width * scale, top + map.height * scale)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val map = map ?: return
        val target = mapRect(map)
        canvas.drawBitmap(map, null, target, mapPaint)

        val selection = selection ?: return
        val scale = target.width() / map.width
        val rect = RectF(
            target.left + selection.left * scale,
            target.top + selection.top * scale,
            target.left + (selection.right + 1) * scale,
            target.top + (selection.bottom + 1) * scale,
        )
        canvas.drawRect(rect, fillPaint)
        canvas.drawRect(rect, borderPaint)
    }

    // Lab 5, task 2: drawing the rectangle with a finger
    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        val map = map ?: return false
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                startX = event.x
                startY = event.y
                drawing = false
                // Do not scroll the screen while drawing
                parent.requestDisallowInterceptTouchEvent(true)
            }

            MotionEvent.ACTION_MOVE -> {
                if (abs(event.x - startX) > touchSlop || abs(event.y - startY) > touchSlop) {
                    drawing = true
                }
                if (drawing) {
                    val area = toMapPixels(map, event.x, event.y)
                    selection = area
                    onSelectionDrawn(area)
                }
            }
        }
        return true
    }

    private fun toMapPixels(map: Bitmap, endX: Float, endY: Float): Rect {
        val target = mapRect(map)
        val scale = target.width() / map.width
        fun column(x: Float) = ((x - target.left) / scale).toInt().coerceIn(0, map.width - 1)
        fun row(y: Float) = ((y - target.top) / scale).toInt().coerceIn(0, map.height - 1)
        return Rect(
            column(min(startX, endX)), row(min(startY, endY)),
            column(max(startX, endX)), row(max(startY, endY)),
        )
    }
}
