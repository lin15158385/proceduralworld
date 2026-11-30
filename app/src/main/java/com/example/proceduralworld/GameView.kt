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
import com.example.proceduralworld.mobs.Mob
import com.example.proceduralworld.mobs.MobManager
import com.example.proceduralworld.mobs.MobSprites
import com.example.proceduralworld.save.SaveData
import com.example.proceduralworld.tiles.*
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.sqrt

class GameView(context: Context, private val save: SaveData) :
    SurfaceView(context), SurfaceHolder.Callback {

    var onAutoSave: ((SaveData) -> Unit)? = null
    private var autoSaveTimer = 0f

    private val paint = Paint().apply {
        isAntiAlias = false
        isFilterBitmap = false
    }

    private val spriteSheet = SpriteSheet(context)
    private val mobSprites = MobSprites(context)
    private var gameThread: Thread? = null

    @Volatile
    private var running = false
    private var surfaceReady = false

    // Projeção isométrica
    private val tileWidth = 64f
    private val tileHeight = 32f

    // Tamanho dos sprites no ecrã
    private val spriteWidth = 64f
    private val spriteHeight = 64f

    // Jogador
    private var playerWorldX = 0f
    private var playerWorldY = 0f
    private var targetWorldX = 0f
    private var targetWorldY = 0f
    private val playerSpeed = 3f

    // Câmara
    private var cameraX = 0f
    private var cameraY = 0f

    private val mobManager = MobManager(
        { x, y -> canStand(x, y) },
        { t, s -> mobSprites.duration(t, s) }
    )

    private val menuButton = RectF(20f, 20f, 220f, 100f)

    init {
        holder.addCallback(this)

        val sx = save.playerX
        val sy = save.playerY
        if (sx != null && sy != null && canStand(sx, sy)) {
            playerWorldX = sx
            playerWorldY = sy
        } else {
            val (fx, fy) = findSpawn()
            playerWorldX = fx.toFloat()
            playerWorldY = fy.toFloat()
        }
        targetWorldX = playerWorldX
        targetWorldY = playerWorldY

        save.mobs?.let { mobManager.restore(it, playerWorldX, playerWorldY) }
    }


    // ---------------------------------------------------------------- loop

    private fun startGameLoop() {
        if (!surfaceReady || running) return
        running = true

        gameThread = Thread {
            var lastTime = System.nanoTime()

            while (running) {
                val currentTime = System.nanoTime()
                val deltaTime = (currentTime - lastTime) / 1_000_000_000f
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
                if (sleepTime > 0) Thread.sleep(sleepTime / 1_000_000L)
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

    // ---------------------------------------------------------- coordenadas

    private fun worldToScreen(worldX: Float, worldY: Float): Pair<Float, Float> {
        val screenX = (worldX - worldY) * tileWidth / 2f
        val screenY = (worldX + worldY) * tileHeight / 2f
        return Pair(screenX, screenY)
    }

    private fun screenToWorld(screenX: Float, screenY: Float): Pair<Float, Float> {
        val worldX = screenX / tileWidth + screenY / tileHeight
        val worldY = screenY / tileHeight - screenX / tileWidth
        return Pair(worldX, worldY)
    }

    // O tile x cobre [x - 0.5, x + 0.5)
    private fun canStand(wx: Float, wy: Float): Boolean =
        isWalkable(floor(wx + 0.5f).toInt(), floor(wy + 0.5f).toInt())

    private fun findSpawn(): Pair<Int, Int> {
        for (r in 0..30) {
            for (x in -r..r) for (y in -r..r) {
                if (maxOf(abs(x), abs(y)) == r && isWalkable(x, y)) return x to y
            }
        }
        return 0 to 0
    }

    // --------------------------------------------------------------- update

    private fun update(deltaTime: Float) {

        val dx = targetWorldX - playerWorldX
        val dy = targetWorldY - playerWorldY
        val distance = sqrt(dx * dx + dy * dy)

        if (distance > 0.05f) {
            val movement = minOf(playerSpeed * deltaTime, distance)
            val nx = playerWorldX + (dx / distance) * movement
            val ny = playerWorldY + (dy / distance) * movement

            var moved = false
            if (canStand(nx, playerWorldY)) { playerWorldX = nx; moved = true }
            if (canStand(playerWorldX, ny)) { playerWorldY = ny; moved = true }

            if (!moved) {
                targetWorldX = playerWorldX
                targetWorldY = playerWorldY
            }
        }

        mobManager.update(deltaTime, playerWorldX, playerWorldY)

        autoSaveTimer += deltaTime
        if (autoSaveTimer >= 30f) {
            autoSaveTimer = 0f
            onAutoSave?.invoke(snapshot())
        }

        val (px, py) = worldToScreen(playerWorldX, playerWorldY)
        cameraX = px - width / 2f
        cameraY = py - height / 2f
    }

    fun snapshot() = SaveData(
        seed = WorldGen.seed,
        playerX = playerWorldX,
        playerY = playerWorldY,
        mobs = mobManager.snapshot()
    )

    // --------------------------------------------------------------- render

    private fun render(canvas: Canvas) {
        canvas.drawColor(Color.rgb(20, 25, 35))
        drawWorld(canvas)
        drawMenuButton(canvas)
    }

    private fun drawMenuButton(canvas: Canvas) {
        paint.color = Color.rgb(50, 60, 75)
        canvas.drawRoundRect(menuButton, 12f, 12f, paint)

        paint.color = Color.WHITE
        paint.textSize = 28f
        paint.textAlign = Paint.Align.CENTER

        canvas.drawText(
            "Menu",
            menuButton.centerX(),
            menuButton.centerY() + 10f,
            paint
        )

        paint.textAlign = Paint.Align.LEFT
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

        // Agrupar mobs por tile
        val byTile = HashMap<Long, MutableList<Mob>>()
        for (m in mobManager.mobs) {
            val k = tileKey(tileOf(m.x), tileOf(m.y))
            byTile.getOrPut(k) { ArrayList() }.add(m)
        }
        val playerKey = tileKey(tileOf(playerWorldX), tileOf(playerWorldY))

        // Passagem 2: objetos, mobs e jogador, de trás para a frente
        forEachVisibleTile(startX, endX, startY, endY) { x, y, sx, sy ->
            getDecoration(x, y)?.let {
                drawIsoTile(canvas, spriteSheet.getTile(it), sx, sy)
            }

            val key = tileKey(x, y)
            byTile[key]?.forEach { drawMob(canvas, it) }
            if (key == playerKey) drawPlayer(canvas)
        }
    }

    private fun tileOf(v: Float): Int = floor(v + 0.5f).toInt()

    private fun tileKey(x: Int, y: Int): Long =
        (x.toLong() shl 32) xor (y.toLong() and 0xffffffffL)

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

    private fun drawIsoTile(canvas: Canvas, bitmap: Bitmap, screenX: Float, screenY: Float) {
        val destination = RectF(
            screenX - spriteWidth / 2f,
            screenY - spriteHeight,
            screenX + spriteWidth / 2f,
            screenY
        )
        canvas.drawBitmap(bitmap, null, destination, paint)
    }

    // ------------------------------------------------------------- terreno

    private fun isWater(x: Int, y: Int): Boolean {
        val t = getTerrainType(x, y)
        return t == TerrainType.WATER || t == TerrainType.SHALLOW
    }

    private fun isDirt(x: Int, y: Int) = getTerrainType(x, y) == TerrainType.DIRT

    private fun isDenseGrassTile(x: Int, y: Int) =
        getTerrainType(x, y) == TerrainType.GRASS && WorldGen.isDenseGrass(x, y)

    private fun anyNeighbor(x: Int, y: Int, test: (Int, Int) -> Boolean): Boolean =
        test(x - 1, y) || test(x + 1, y) || test(x, y - 1) || test(x, y + 1)

    private fun pickRand(list: List<TileType>, x: Int, y: Int, salt: Int): TileType {
        val i = (WorldGen.rand(x, y, salt) * list.size).toInt().coerceAtMost(list.size - 1)
        return list[i]
    }

    private fun getTerrainTile(x: Int, y: Int): Bitmap {

        when (getTerrainType(x, y)) {

            TerrainType.WATER ->
                return spriteSheet.getTile(getWaterTile(x, y))

            TerrainType.SHALLOW ->
                return spriteSheet.getTile(TileType.STONE_BASE_1)

            TerrainType.DIRT -> {
                val h = WorldGen.height(x, y)

                // Faixa de transição entre terra molhada e terra normal
                if (h in 0.40f..0.45f && WorldGen.rand(x, y, 9) < 0.75f) {
                    val t = (h - 0.40f) / 0.05f                      // 0..1
                    val stage = (t * REGROWTH.size).toInt().coerceIn(0, REGROWTH.size - 1)
                    val jitter = if (WorldGen.rand(x, y, 10) < 0.3f) 1 else 0
                    val i = (stage + jitter).coerceAtMost(REGROWTH.size - 1)
                    return spriteSheet.getTile(REGROWTH[i])
                }

                val list = when {
                    h < 0.43f -> WET_DIRT
                    h > 0.56f -> DRY_DIRT
                    else -> NORMAL_DIRT
                }
                return spriteSheet.getTile(pickRand(list, x, y, 6))
            }

            TerrainType.GRASS -> {
                val dense = WorldGen.isDenseGrass(x, y)
                val tile = when {
                    anyNeighbor(x, y, ::isDirt) ->
                        pickRand(if (dense) DIRT_DENSE else GRASS_DIRT, x, y, 7)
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

    // ---------------------------------------------------- jogador e mobs

    private fun drawPlayer(canvas: Canvas) {
        val (wx, wy) = worldToScreen(playerWorldX, playerWorldY)
        val sx = wx - cameraX
        val sy = wy - cameraY - tileHeight / 2f   // centro do losango

        paint.color = Color.BLUE
        canvas.drawCircle(sx, sy - 10f, 12f, paint)
    }

    private fun drawMob(canvas: Canvas, m: Mob) {
        val (wx, wy) = worldToScreen(m.x, m.y)
        val sx = wx - cameraX
        val sy = wy - cameraY - tileHeight / 2f

        val anim = mobSprites.get(m.type, m.state, m.dir)
        if (anim != null) {
            val s = 2f
            val left = sx - anim.footX * s
            val top = sy - anim.footY * s
            canvas.drawBitmap(
                anim.frameAt(m.animTime), null,
                RectF(left, top, left + anim.frameW * s, top + anim.frameH * s),
                paint
            )
        } else {
            paint.color = Color.RED
            canvas.drawCircle(sx, sy - 10f, 10f, paint)
        }
        paint.color = Color.YELLOW
        canvas.drawCircle(sx, sy, 3f, paint)
    }

    // --------------------------------------------------------------- input

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_DOWN) {
            android.util.Log.d("GAME_MENU", "Botão Menu clicado!")
            // Botão Menu
            if (menuButton.contains(event.x, event.y)) {
                context.startActivity(
                    android.content.Intent(
                        context,
                        WorldMenuActivity::class.java
                    )
                )
                return true
            }

            // Movimento do jogador
            val worldScreenX = event.x + cameraX
            val worldScreenY = event.y + cameraY + tileHeight / 2f

            val (worldX, worldY) = screenToWorld(worldScreenX, worldScreenY)
            targetWorldX = worldX
            targetWorldY = worldY
        }

        return true
    }

    // ------------------------------------------------------------ surface

    override fun surfaceCreated(holder: SurfaceHolder) {
        surfaceReady = true
        startGameLoop()
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        surfaceReady = false
        stopGameLoop()
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {}

    fun pauseGame() = stopGameLoop()
    fun resumeGame() = startGameLoop()
}