package dev.nasuta.stm.lab2

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.view.MotionEvent
import android.view.View

class DrawView(context: Context, private val isServer: Boolean) : View(context) {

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

    // Change: the game runs only while both players are connected
    @Volatile
    var connected = false

    private val paint = Paint()

    // Change: new game (score 0:0) when a client connects or disconnects
    fun newGame() = synchronized(this) {
        score1 = 0
        score2 = 0
        resetBall(1)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        paddle1X = w / 2f
        paddle2X = w / 2f
        resetBall(1)
    }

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

        // Task 2: game logic runs on the server; the client extrapolates (extra task)
        synchronized(this) {
            if (connected) {
                if (isServer) {
                    update(dt)
                } else {
                    extrapolate(dt)
                }
            }
        }

        // Task 2: both devices display the current game world
        paint.setARGB(255, 0, 0, 0)
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)

        paint.setARGB(255, 255, 255, 255)
        canvas.drawRect(paddle1X - paddleWidth / 2, paddleMargin,
            paddle1X + paddleWidth / 2, paddleMargin + paddleHeight, paint)
        canvas.drawRect(paddle2X - paddleWidth / 2, height - paddleMargin - paddleHeight,
            paddle2X + paddleWidth / 2, height - paddleMargin, paint)

        canvas.drawCircle(ballX, ballY, ballRadius, paint)

        paint.textSize = 80f
        canvas.drawText("$score1", 40f, height / 2f - 40f, paint)
        canvas.drawText("$score2", 40f, height / 2f + 100f, paint)

        // Change: waiting screen
        if (!connected) {
            paint.textSize = 60f
            paint.textAlign = Paint.Align.CENTER
            val text = if (isServer) "Waiting for client..." else "Waiting for server..."
            canvas.drawText(text, width / 2f, height / 2f - 100f, paint)
            paint.textAlign = Paint.Align.LEFT
        }

        invalidate()
    }

    private fun update(dt: Float) {
        val speed = Math.hypot(ballSpeedX.toDouble(), ballSpeedY.toDouble()).toFloat()
        val factor = (speed + acceleration * dt) / speed
        ballSpeedX *= factor
        ballSpeedY *= factor

        ballX += ballSpeedX * dt
        ballY += ballSpeedY * dt

        if (ballX - ballRadius < 0) {
            ballX = ballRadius
            ballSpeedX = -ballSpeedX
        }
        if (ballX + ballRadius > width) {
            ballX = width - ballRadius
            ballSpeedX = -ballSpeedX
        }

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

        if (ballY < 0) {
            score2++
            resetBall(-1)
        }
        if (ballY > height) {
            score1++
            resetBall(1)
        }
    }

    // Extra task: extrapolate the ball position on the client between server updates
    private fun extrapolate(dt: Float) {
        ballX += ballSpeedX * dt
        ballY += ballSpeedY * dt
        if (ballX - ballRadius < 0 || ballX + ballRadius > width) {
            ballSpeedX = -ballSpeedX
        }
    }

    // Task 2: each player controls only their own paddle
    override fun onTouchEvent(event: MotionEvent): Boolean {
        synchronized(this) {
            if (isServer) {
                paddle1X = event.x
            } else {
                paddle2X = event.x
            }
        }
        return true
    }

    // Task 2: server -> client message (paddle 1, ball position and speed, score)
    // Change: positions are sent as screen fractions (0-1), so different screen sizes work
    fun getServerMessage(): String = synchronized(this) {
        val w = width.toFloat()
        val h = height.toFloat()
        "${paddle1X / w};${ballX / w};${ballY / h};${ballSpeedX / w};${ballSpeedY / h};$score1;$score2"
    }

    fun applyServerMessage(message: String) = synchronized(this) {
        val parts = message.split(";")
        val w = width.toFloat()
        val h = height.toFloat()
        paddle1X = parts[0].toFloat() * w
        ballX = parts[1].toFloat() * w
        ballY = parts[2].toFloat() * h
        ballSpeedX = parts[3].toFloat() * w
        ballSpeedY = parts[4].toFloat() * h
        score1 = parts[5].toInt()
        score2 = parts[6].toInt()
    }

    // Task 2: client -> server message (paddle 2)
    fun getClientMessage(): String = synchronized(this) {
        "${paddle2X / width}"
    }

    fun applyClientMessage(message: String) = synchronized(this) {
        paddle2X = message.toFloat() * width
    }
}
