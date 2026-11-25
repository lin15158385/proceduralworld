package com.example.proceduralworld

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import kotlin.math.sqrt

class GameView(context: Context) : SurfaceView(context), SurfaceHolder.Callback {

    private val paint = Paint().apply {
        isAntiAlias = false
        isFilterBitmap = false
    }

    private val spriteSheet = SpriteSheet(context)
    private var gameThread: Thread? = null
    @Volatile private var running = false
    private var surfaceReady = false
    private val tileSize = 64f
    private var playerX = 0f
    private var playerY = 0f
    private var targetX = 0f
    private var targetY = 0f
    private var cameraX = 0f
    private var cameraY = 0f

    init {
        holder.addCallback(this)
    }

    private fun startGameLoop() {
        if (!surfaceReady || running) return

        running = true

        gameThread = Thread {
            var lastTime = System.nanoTime()

            while (running) {
                val currentTime = System.nanoTime()

                val deltaTime =
                    (currentTime - lastTime) / 1_000_000_000f

                lastTime = currentTime

                update(deltaTime)

                if (holder.surface.isValid) {
                    val canvas = holder.lockCanvas()

                    if (canvas != null) {
                        try {
                            render(canvas)
                        } finally {
                            holder.unlockCanvasAndPost(canvas)
                        }
                    }
                }

                val frameTime = System.nanoTime() - currentTime
                val sleepTime = 16_000_000L - frameTime

                if (sleepTime > 0) {
                    Thread.sleep(sleepTime / 1_000_000L)
                }
            }
        }

        gameThread?.start()
    }

    private fun stopGameLoop() {
        running = false

        try {
            gameThread?.join()
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
        }

        gameThread = null
    }
    private fun update(deltaTime: Float) {

        val dx = targetX - playerX
        val dy = targetY - playerY

        val distance = sqrt(dx * dx + dy * dy)

        val speed = 250f

        if (distance > 2f) {

            val movement = speed * deltaTime

            if (movement >= distance) {
                playerX = targetX
                playerY = targetY
            } else {
                playerX += (dx / distance) * movement
                playerY += (dy / distance) * movement
            }
        }

        cameraX = playerX - width / 2f
        cameraY = playerY - height / 2f
    }

    private fun render(canvas: Canvas) {

        canvas.drawColor(Color.rgb(20, 25, 35))

        drawWorld(canvas)

        drawPlayer(canvas)

    }


    private fun drawWorld(canvas: Canvas) {

        val startX = (cameraX / tileSize).toInt() - 1
        val startY = (cameraY / tileSize).toInt() - 1

        val endX = startX + (width / tileSize).toInt() + 2
        val endY = startY + (height / tileSize).toInt() + 2

        for (x in startX..endX) {
            for (y in startY..endY) {

                val screenX = x * tileSize - cameraX
                val screenY = y * tileSize - cameraY

                val tile = getTerrainTile(x, y)

                canvas.drawBitmap(
                    tile,
                    null,
                    android.graphics.RectF(
                        screenX,
                        screenY,
                        screenX + tileSize,
                        screenY + tileSize
                    ),
                    paint
                )
            }
        }
    }


    private fun getTerrainTile(x: Int, y: Int): Bitmap {

        // Zona de água
        if (x in 5..9 && y in 5..8) {

            return spriteSheet.getTile(
                (x + y) % 8,
                8
            )
        }

        // Zona de terra
        if (x in -4..-1 && y in 2..5) {

            return spriteSheet.getTile(
                (x + y).mod(11),
                0
            )
        }

        // Terreno principal: relva
        return spriteSheet.getTile(
            (x + y).mod(3),
            2
        )
    }


    private fun drawPlayer(canvas: Canvas) {

        val screenX = playerX - cameraX
        val screenY = playerY - cameraY

        paint.color = Color.BLUE

        canvas.drawCircle(
            screenX,
            screenY,
            25f,
            paint
        )
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {

        if (event.action == MotionEvent.ACTION_DOWN) {

            targetX = event.x + cameraX
            targetY = event.y + cameraY

            return true
        }

        return true
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        surfaceReady = true
        startGameLoop()
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        surfaceReady = false
        stopGameLoop()
    }

    override fun surfaceChanged(
        holder: SurfaceHolder,
        format: Int,
        width: Int,
        height: Int
    ) {
    }

    fun pauseGame() {
        stopGameLoop()
    }

    fun resumeGame() {
        startGameLoop()
    }
}