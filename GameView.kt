package com.neondashrose.game

import android.content.Context
import android.graphics.*
import android.media.AudioManager
import android.media.ToneGenerator
import android.view.MotionEvent
import android.view.View
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

class GameView(context: Context, private val showRewardAd: () -> Unit) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val random = Random.Default
    private val tone = ToneGenerator(AudioManager.STREAM_MUSIC, 65)
    private var running = true
    private var started = false
    private var gameOver = false
    private var playerX = 0f
    private var playerY = 0f
    private var velocityY = 0f
    private var groundY = 0f
    private var score = 0
    private var coins = 0
    private var best = 0
    private var speed = 6f
    private var spawnTimer = 0
    private var coinTimer = 0
    private var reviveUsed = false
    private val obstacles = mutableListOf<Obstacle>()
    private val pickups = mutableListOf<Pickup>()
    private val stars = List(65) { Star(random.nextFloat(), random.nextFloat(), random.nextFloat() * 2f + 1f) }

    private data class Obstacle(var x: Float, val width: Float, val height: Float)
    private data class Pickup(var x: Float, var y: Float, var taken: Boolean = false)
    private data class Star(val x: Float, val y: Float, val radius: Float)

    private val density = resources.displayMetrics.density
    private fun dp(v: Float) = v * density

    init { isFocusable = true }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0 || h <= 0) return
        if (playerX == 0f) {
            playerX = w * 0.22f
            groundY = h * 0.82f
            playerY = groundY - dp(22f)
        }
        drawBackground(canvas, w, h)
        drawHud(canvas)
        drawGround(canvas, w)
        obstacles.forEach { drawObstacle(canvas, it) }
        pickups.filter { !it.taken }.forEach { drawCoin(canvas, it) }
        drawPlayer(canvas)
        if (!started && !gameOver) drawCenterMessage(canvas, "NEON DASH ROSE", "TAP TO START • TAP TO JUMP")
        if (gameOver) drawGameOver(canvas)
        if (running && started && !gameOver) update(w, h)
        if (running) postInvalidateDelayed(16)
    }

    private fun drawBackground(c: Canvas, w: Float, h: Float) {
        c.drawColor(Color.rgb(8, 6, 20))
        val glow = Paint(Paint.ANTI_ALIAS_FLAG)
        glow.shader = RadialGradient(w * .72f, h * .25f, w * .8f,
            intArrayOf(Color.rgb(75, 15, 85), Color.rgb(8, 6, 20)),
            null, Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, w, h, glow)
        paint.color = Color.argb(110, 255, 95, 190)
        stars.forEach { c.drawCircle(it.x * w, it.y * h, it.radius * density, paint) }
        paint.color = Color.argb(35, 255, 80, 190)
        for (i in 0..8) c.drawLine(0f, h * (.38f + i * .055f), w, h * (.38f + i * .055f), paint)
    }

    private fun drawHud(c: Canvas) {
        paint.color = Color.WHITE
        paint.textSize = dp(20f)
        paint.typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
        c.drawText("SCORE  $score", dp(18f), dp(34f), paint)
        paint.textSize = dp(15f)
        paint.color = Color.rgb(255, 115, 205)
        c.drawText("◆ $coins", dp(18f), dp(58f), paint)
        paint.color = Color.LTGRAY
        paint.textAlign = Paint.Align.RIGHT
        c.drawText("BEST $best", width - dp(18f), dp(34f), paint)
        paint.textAlign = Paint.Align.LEFT
    }

    private fun drawGround(c: Canvas, w: Float) {
        paint.color = Color.rgb(255, 65, 170)
        paint.strokeWidth = dp(3f)
        c.drawLine(0f, groundY, w, groundY, paint)
        paint.color = Color.argb(35, 255, 65, 170)
        c.drawRect(0f, groundY, w, height.toFloat(), paint)
    }

    private fun drawPlayer(c: Canvas) {
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        glowPaint.setShadowLayer(dp(18f), 0f, 0f, Color.MAGENTA)
        glowPaint.color = Color.rgb(255, 105, 200)
        c.drawCircle(playerX, playerY, dp(17f), glowPaint)
        paint.color = Color.WHITE
        c.drawCircle(playerX - dp(5f), playerY - dp(5f), dp(4f), paint)
    }

    private fun drawObstacle(c: Canvas, o: Obstacle) {
        val p = Path().apply {
            moveTo(o.x, groundY)
            lineTo(o.x + o.width / 2, groundY - o.height)
            lineTo(o.x + o.width, groundY)
            close()
        }
        paint.color = Color.rgb(255, 65, 120)
        paint.setShadowLayer(dp(12f), 0f, 0f, Color.RED)
        c.drawPath(p, paint)
        paint.clearShadowLayer()
    }

    private fun drawCoin(c: Canvas, coin: Pickup) {
        paint.color = Color.rgb(255, 220, 90)
        paint.setShadowLayer(dp(10f), 0f, 0f, Color.YELLOW)
        c.drawCircle(coin.x, coin.y, dp(8f), paint)
        paint.clearShadowLayer()
    }

    private fun drawCenterMessage(c: Canvas, title: String, subtitle: String) {
        paint.textAlign = Paint.Align.CENTER
        paint.typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
        paint.textSize = dp(32f)
        paint.color = Color.WHITE
        c.drawText(title, width / 2f, height * .43f, paint)
        paint.textSize = dp(14f)
        paint.color = Color.rgb(255, 145, 215)
        c.drawText(subtitle, width / 2f, height * .43f + dp(34f), paint)
        paint.textAlign = Paint.Align.LEFT
    }

    private fun drawGameOver(c: Canvas) {
        paint.color = Color.argb(190, 5, 3, 15)
        c.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
        drawCenterMessage(c, "GAME OVER", "SCORE $score  •  COINS $coins")
        paint.textAlign = Paint.Align.CENTER
        paint.textSize = dp(16f)
        paint.color = Color.WHITE
        c.drawText(if (!reviveUsed) "TAP TO RESTART  •  HOLD FOR REVIVE AD" else "TAP TO PLAY AGAIN",
            width / 2f, height * .53f, paint)
        paint.textAlign = Paint.Align.LEFT
    }

    private fun update(w: Float, h: Float) {
        val gravity = dp(.72f)
        velocityY += gravity
        playerY += velocityY
        if (playerY > groundY - dp(17f)) {
            playerY = groundY - dp(17f)
            velocityY = 0f
        }
        val difficulty = min(13f, 6f + score / 140f)
        speed = difficulty * density
        spawnTimer++
        coinTimer++
        if (spawnTimer > max(34, 92 - score / 12)) {
            val oh = dp(random.nextInt(28, 58).toFloat())
            obstacles.add(Obstacle(w + dp(20f), dp(random.nextInt(24, 38).toFloat()), oh))
            spawnTimer = 0
        }
        if (coinTimer > 105) {
            pickups.add(Pickup(w + dp(20f), groundY - dp(random.nextInt(65, 125).toFloat())))
            coinTimer = 0
        }
        obstacles.forEach { it.x -= speed }
        obstacles.removeAll { it.x + it.width < 0 }
        pickups.forEach { it.x -= speed }
        pickups.removeAll { it.x < -dp(20f) || it.taken }

        val playerRadius = dp(14f)
        for (o in obstacles) {
            val near = playerX + playerRadius > o.x && playerX - playerRadius < o.x + o.width
            val vertical = playerY + playerRadius > groundY - o.height
            if (near && vertical) { endGame(); break }
        }
        pickups.forEach {
            if (kotlin.math.abs(it.x - playerX) < dp(22f) && kotlin.math.abs(it.y - playerY) < dp(24f)) {
                it.taken = true
                coins++
                tone.startTone(ToneGenerator.TONE_PROP_BEEP, 80)
            }
        }
        score++
        best = max(best, score)
    }

    private fun jump() {
        if (playerY >= groundY - dp(18f)) {
            velocityY = -dp(13.5f)
            tone.startTone(ToneGenerator.TONE_PROP_ACK, 70)
        }
    }

    private fun endGame() {
        gameOver = true
        tone.startTone(ToneGenerator.TONE_PROP_NACK, 220)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_DOWN) {
            if (gameOver) return true
            if (!started) { started = true; jump(); return true }
            jump()
            return true
        }
        if (event.action == MotionEvent.ACTION_UP && gameOver) {
            if (!reviveUsed && event.eventTime - event.downTime > 500) showRewardAd()
            else restart()
            return true
        }
        return true
    }

    private fun restart() {
        score = 0
        coins = 0
        speed = 6f
        obstacles.clear()
        pickups.clear()
        velocityY = 0f
        playerY = groundY - dp(22f)
        spawnTimer = 0
        coinTimer = 0
        reviveUsed = false
        gameOver = false
        started = true
    }

    fun onRewardEarned() {
        if (gameOver && !reviveUsed) {
            reviveUsed = true
            gameOver = false
            obstacles.clear()
            playerY = groundY - dp(22f)
            velocityY = 0f
        }
    }

    fun onRewardUnavailable() { /* No reward is granted when an ad is unavailable. */ }
    fun pauseGame() { running = false }
    fun resumeGame() { running = true; invalidate() }
}
