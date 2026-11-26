package com.example.proceduralworld

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import com.example.proceduralworld.tiles.DIRT_DENSE
import com.example.proceduralworld.tiles.DRY_DIRT
import com.example.proceduralworld.tiles.GRASS_DENSE_MIX
import com.example.proceduralworld.tiles.GRASS_DENSE_TILES
import com.example.proceduralworld.tiles.GRASS_DIRT
import com.example.proceduralworld.tiles.GRASS_TILES
import com.example.proceduralworld.tiles.NORMAL_DIRT
import com.example.proceduralworld.tiles.REGROWTH
import com.example.proceduralworld.tiles.STONE_BASES
import com.example.proceduralworld.tiles.STONE_TOPS
import com.example.proceduralworld.tiles.TerrainType
import com.example.proceduralworld.tiles.TileType
import com.example.proceduralworld.tiles.WET_DIRT
import com.example.proceduralworld.tiles.WaterTileSelector
import com.example.proceduralworld.tiles.getTerrainType
import kotlin.math.floor
import kotlin.math.sqrt

class GameView(context: Context) : SurfaceView(context), SurfaceHolder.Callback {

    private val paint = Paint().apply {
        isAntiAlias = false
        isFilterBitmap = false
    }

    private val spriteSheet = SpriteSheet(context)

    private var gameThread: Thread? = null

    @Volatile
    private var running = false

    private var surfaceReady = false

    // Dimensões da projeção isométrica
    private val tileWidth = 64f
    private val tileHeight = 32f

    // Dimensões visuais dos sprites
    private val spriteWidth = 64f
    private val spriteHeight = 64f

    // Posição do jogador no mundo
    private var playerWorldX = 0f
    private var playerWorldY = 0f

    // Destino do jogador
    private var targetWorldX = 0f
    private var targetWorldY = 0f

    // Câmara em coordenadas de ecrã
    private var cameraX = 0f
    private var cameraY = 0f

    // Velocidade de movimento
    private val playerSpeed = 3f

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
    private fun worldToScreen(
        worldX: Float,
        worldY: Float
    ): Pair<Float, Float> {

        val screenX = (worldX - worldY) * tileWidth / 2f

        val screenY = (worldX + worldY) * tileHeight / 2f

        return Pair(screenX, screenY)
    }

    private fun screenToWorld(
        screenX: Float,
        screenY: Float
    ): Pair<Float, Float> {

        val worldX =
            screenX / tileWidth + screenY / tileHeight

        val worldY =
            screenY / tileHeight - screenX / tileWidth

        return Pair(worldX, worldY)
    }

    private fun update(deltaTime: Float) {

        val dx = targetWorldX - playerWorldX
        val dy = targetWorldY - playerWorldY

        val distance = sqrt(dx * dx + dy * dy)

        if (distance > 0.05f) {

            val movement = playerSpeed * deltaTime

            if (movement >= distance) {

                playerWorldX = targetWorldX
                playerWorldY = targetWorldY

            } else {

                playerWorldX += (dx / distance) * movement
                playerWorldY += (dy / distance) * movement
            }
        }

        // Posição projetada do jogador
        val (playerScreenX, playerScreenY) =
            worldToScreen(playerWorldX, playerWorldY)

        // Câmara acompanha o jogador
        cameraX = playerScreenX - width / 2f
        cameraY = playerScreenY - height / 2f
    }

    private fun render(canvas: Canvas) {

        canvas.drawColor(Color.rgb(20, 25, 35))

        drawWorld(canvas)
        //drawDebugRaw(canvas)

        drawPlayer(canvas)
    }

    private fun drawWorld(canvas: Canvas) {

        val visibleRange = 20

        val startX = floor(playerWorldX).toInt() - visibleRange
        val endX = floor(playerWorldX).toInt() + visibleRange
        val startY = floor(playerWorldY).toInt() - visibleRange
        val endY = floor(playerWorldY).toInt() + visibleRange

        // Passagem 1: chão
        forEachVisibleTile(startX, endX, startY, endY) { x, y, sx, sy ->
            if (getTerrainType(x, y) == TerrainType.SHALLOW) {
                val b = (WorldGen.rand(x, y, 4) * 3).toInt().coerceAtMost(2)
                val t = (WorldGen.rand(x, y, 5) * 3).toInt().coerceAtMost(2)
                drawIsoTile(canvas, spriteSheet.getTile(STONE_BASES[b]), sx, sy)
                drawIsoTile(canvas, spriteSheet.getTile(STONE_TOPS[t]), sx, sy)
            } else {
                drawIsoTile(canvas, getTerrainTile(x, y), sx, sy)
            }
        }

        // Passagem 2: objetos por cima de todo o chão
        forEachVisibleTile(startX, endX, startY, endY) { x, y, sx, sy ->
            getDecoration(x, y)?.let {
                drawIsoTile(canvas, spriteSheet.getTile(it), sx, sy)
            }
        }
    }

    private inline fun forEachVisibleTile(
        startX: Int, endX: Int, startY: Int, endY: Int,
        action: (x: Int, y: Int, sx: Float, sy: Float) -> Unit
    ) {
        for (sum in startX + startY..endX + endY) {
            for (x in startX..endX) {
                val y = sum - x
                if (y !in startY..endY) continue

                val (wx, wy) = worldToScreen(x.toFloat(), y.toFloat())
                val sx = wx - cameraX
                val sy = wy - cameraY

                if (sx < -spriteWidth || sx > width + spriteWidth ||
                    sy < -spriteHeight || sy > height + spriteHeight
                ) continue

                action(x, y, sx, sy)
            }
        }
    }

    private fun drawIsoTile(
        canvas: Canvas,
        bitmap: Bitmap,
        screenX: Float,
        screenY: Float
    ) {

        // O ponto de referência é o centro inferior do tile
        val destination = RectF(
            screenX - spriteWidth / 2f,
            screenY - spriteHeight,
            screenX + spriteWidth / 2f,
            screenY
        )

        canvas.drawBitmap(
            bitmap,
            null,
            destination,
            paint
        )
    }

    private fun isWater(x: Int, y: Int): Boolean {
        val t = getTerrainType(x, y)
        return t == TerrainType.WATER || t == TerrainType.SHALLOW
    }

    private fun getTerrainTile(x: Int, y: Int): Bitmap {

        val terrain = getTerrainType(x, y)

        when (terrain) {

            TerrainType.WATER -> {
                return spriteSheet.getTile(getWaterTile(x, y))
            }

            TerrainType.SHALLOW ->
                return spriteSheet.getTile(TileType.STONE_BASE_1)

            TerrainType.DIRT -> {
                val h = WorldGen.height(x, y)

                // Faixa de transição entre terra molhada e terra normal
                if (h in 0.40f..0.50f && WorldGen.rand(x, y, 9) < 0.75f) {
                    val t = (h - 0.40f) / 0.10f                      // 0..1
                    val stage = (t * REGROWTH.size).toInt().coerceIn(0, REGROWTH.size - 1)
                    // pequeno desvio aleatório para não ficar em anéis perfeitos
                    val jitter = if (WorldGen.rand(x, y, 10) < 0.3f) 1 else 0
                    val i = (stage + jitter).coerceAtMost(REGROWTH.size - 1)
                    return spriteSheet.getTile(REGROWTH[i])
                }

                val list = when {
                    h < 0.44f -> WET_DIRT
                    h > 0.58f -> DRY_DIRT
                    else -> NORMAL_DIRT
                }
                return spriteSheet.getTile(pickRand(list, x, y, 6))
            }

            TerrainType.GRASS -> {
                val dense = WorldGen.isDenseGrass(x, y)
                val tile = when {
                    // Relva junto a terra
                    anyNeighbor(x, y, ::isDirt) ->
                        pickRand(if (dense) DIRT_DENSE else GRASS_DIRT, x, y, 7)
                    // Relva normal junto a relva densa
                    !dense && anyNeighbor(x, y, ::isDenseGrassTile) ->
                        pickRand(GRASS_DENSE_MIX, x, y, 8)
                    dense -> pickRand(GRASS_DENSE_TILES, x, y, 3)
                    else -> pickRand(GRASS_TILES, x, y, 3)
                }
                return spriteSheet.getTile(tile)
            }
        }
    }


    private fun getWaterTile(x: Int, y: Int): TileType =
        WaterTileSelector.select(
            nw = !isWater(x - 1, y),
            ne = !isWater(x, y - 1),
            se = !isWater(x + 1, y),
            sw = !isWater(x, y + 1)
        )
    //DEBUG--------------------------------

    private val textPaint = Paint().apply { color = Color.WHITE; textSize = 20f }


    private fun drawDebugRaw(canvas: Canvas) {
        val size = 128f
        textPaint.textSize = 28f
        for (col in 0..10) {
            val left = 20f + (col % 5) * (size + 20f)
            val top = 40f + (col / 5) * (size + 70f)
            canvas.drawBitmap(
                spriteSheet.getTile(col, 10),
                null,
                RectF(left, top, left + size, top + size),
                paint
            )
            canvas.drawText("col $col", left, top + size + 30f, textPaint)
        }
    }
    //------------------------------------

    private fun pickRand(list: List<TileType>, x: Int, y: Int, salt: Int): TileType {
        val i = (WorldGen.rand(x, y, salt) * list.size).toInt().coerceAtMost(list.size - 1)
        return list[i]
    }

    private fun anyNeighbor(x: Int, y: Int, test: (Int, Int) -> Boolean): Boolean =
        test(x - 1, y) || test(x + 1, y) || test(x, y - 1) || test(x, y + 1)

    private fun isDirt(x: Int, y: Int) = getTerrainType(x, y) == TerrainType.DIRT

    private fun isDenseGrassTile(x: Int, y: Int) =
        getTerrainType(x, y) == TerrainType.GRASS && WorldGen.isDenseGrass(x, y)
    private fun drawPlayer(canvas: Canvas) {

        val (worldScreenX, worldScreenY) =
            worldToScreen(playerWorldX, playerWorldY)

        val screenX = worldScreenX - cameraX
        val screenY = worldScreenY - cameraY

        paint.color = Color.BLUE

        canvas.drawCircle(
            screenX,
            screenY - 10f,
            12f,
            paint
        )
    }


    override fun onTouchEvent(event: MotionEvent): Boolean {

        if (event.action == MotionEvent.ACTION_DOWN) {

            // Coordenadas relativas à câmara
            val worldScreenX = event.x + cameraX
            val worldScreenY = event.y + cameraY

            // Converter para coordenadas do mundo
            val (worldX, worldY) =
                screenToWorld(worldScreenX, worldScreenY)

            targetWorldX = worldX
            targetWorldY = worldY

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
