package dev.nasuta.stm.lab1

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View

class DrawView : View {
    constructor(context: Context) : super(context)
    constructor(context: Context, attrs: AttributeSet) : super(context, attrs)
    constructor(context: Context, attrs: AttributeSet, defStyle: Int) : super(context, attrs, defStyle)

    private val paddleWidth = 250f
    private val paddleHeight = 40f
    private val paddleMargin = 100f
    private var paddle1X = 0f
    private var paddle2X = 0f

    private val ballRadius = 25f
    private var ballX = 0f
    private var ballY = 0f
    private var ballSpeedX = 0f
    private var ballSpeedY = 0f
    private val startSpeed = 500f
    private val acceleration = 50f

    private var score1 = 0
    private var score2 = 0

    private var lastFrameTime = 0L

    private val paint = Paint()

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        paddle1X = w / 2f
        paddle2X = w / 2f
        resetBall(1)
    }

    // Task 3: reset ball speed and position (screen centre)
    private fun resetBall(direction: Int) {
        ballX = width / 2f
        ballY = height / 2f
        ballSpeedX = startSpeed * 0.5f
        ballSpeedY = startSpeed * direction
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val now = System.nanoTime()
        val dt = if (lastFrameTime == 0L) 0f else (now - lastFrameTime) / 1_000_000_000f
        lastFrameTime = now

        update(dt)

        // Task 1: draw two paddles and the ball
        paint.setARGB(255, 0, 0, 0)
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)

        paint.setARGB(255, 255, 255, 255)
        canvas.drawRect(paddle1X - paddleWidth / 2, paddleMargin,
            paddle1X + paddleWidth / 2, paddleMargin + paddleHeight, paint)
        canvas.drawRect(paddle2X - paddleWidth / 2, height - paddleMargin - paddleHeight,
            paddle2X + paddleWidth / 2, height - paddleMargin, paint)

        canvas.drawCircle(ballX, ballY, ballRadius, paint)

        // Extra task: display both players' scores
        paint.textSize = 80f
        canvas.drawText("$score1", 40f, height / 2f - 40f, paint)
        canvas.drawText("$score2", 40f, height / 2f + 100f, paint)

        invalidate()
    }

    // Task 3: game logic
    private fun update(dt: Float) {
        // Task 3: uniformly accelerated motion
        val speed = Math.hypot(ballSpeedX.toDouble(), ballSpeedY.toDouble()).toFloat()
        val factor = (speed + acceleration * dt) / speed
        ballSpeedX *= factor
        ballSpeedY *= factor

        ballX += ballSpeedX * dt
        ballY += ballSpeedY * dt

        // Task 3: bounce off the screen edges perpendicular to the paddles
        if (ballX - ballRadius < 0) {
            ballX = ballRadius
            ballSpeedX = -ballSpeedX
        }
        if (ballX + ballRadius > width) {
            ballX = width - ballRadius
            ballSpeedX = -ballSpeedX
        }

        // Task 3: bounce off both players' paddles
        val paddle1Bottom = paddleMargin + paddleHeight
        if (ballSpeedY < 0 && ballY - ballRadius < paddle1Bottom && ballY > paddleMargin &&
            ballX > paddle1X - paddleWidth / 2 && ballX < paddle1X + paddleWidth / 2) {
            ballY = paddle1Bottom + ballRadius
            ballSpeedY = -ballSpeedY
        }

        val paddle2Top = height - paddleMargin - paddleHeight
        if (ballSpeedY > 0 && ballY + ballRadius > paddle2Top && ballY < height - paddleMargin &&
            ballX > paddle2X - paddleWidth / 2 && ballX < paddle2X + paddleWidth / 2) {
            ballY = paddle2Top - ballRadius
            ballSpeedY = -ballSpeedY
        }

        // Task 3: ball hits one of the remaining edges -> reset (extra task: count the point)
        if (ballY < 0) {
            score2++
            resetBall(-1)
        }
        if (ballY > height) {
            score1++
            resetBall(1)
        }
    }

    // Task 2: move both paddles independently with the touch screen
    override fun onTouchEvent(event: MotionEvent): Boolean {
        for (i in 0 until event.pointerCount) {
            val x = event.getX(i)
            val y = event.getY(i)
            if (y < height / 2) {
                paddle1X = x
            } else {
                paddle2X = x
            }
        }
        return true
    }
}
