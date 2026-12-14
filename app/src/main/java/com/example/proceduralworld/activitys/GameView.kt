package com.example.proceduralworld.activitys

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.util.Log
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import com.example.proceduralworld.world.WorldGen
import com.example.proceduralworld.mobs.Mob
import com.example.proceduralworld.mobs.MobManager
import com.example.proceduralworld.mobs.MobSprites
import com.example.proceduralworld.mobs.SpriteSheet
import com.example.proceduralworld.save.SaveData
import com.example.proceduralworld.tiles.*
import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.sqrt
import kotlin.math.hypot
import android.graphics.PorterDuffColorFilter

class GameView(context: Context, private val save: SaveData) :
    SurfaceView(context), SurfaceHolder.Callback {

    // 30 segundos reais correspondem a 60 minutos no jogo
    private val gameTimeSpeed = 2f // minutos de jogo por segundo real

    private var gameTimeMinutes = save.gameTimeMinutes

    // Iluminação noturna: a luz acompanha a posição do jogador.
    private val nightCutoutPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT)
    }
    private val nightGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    // Contador de FPS
    private var fps = 0
    private var fpsFrameCount = 0
    private var fpsTimer = 0f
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
        mobManager.onPlayerAttacked = {
            Log.d("GAME", "O jogador foi atacado pelo lobo!")
        }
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

    private var selectedSlot = 0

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

        gameTimeMinutes += deltaTime * gameTimeSpeed

        if (gameTimeMinutes >= 24f * 60f) {
            gameTimeMinutes %= 24f * 60f
        }
        // Atualizar FPS
        fpsFrameCount++
        fpsTimer += deltaTime

        if (fpsTimer >= 1f) {
            fps = (fpsFrameCount / fpsTimer).toInt()
            fpsFrameCount = 0
            fpsTimer = 0f
        }

        val hour = gameTimeMinutes / 60f
        val isNight = hour >= 20f || hour < 5f

        mobManager.update(deltaTime, playerWorldX, playerWorldY, isNight)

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
        mobs = mobManager.snapshot(),
        gameTimeMinutes = gameTimeMinutes
    )

    // --------------------------------------------------------------- render

    private fun render(canvas: Canvas) {
        canvas.drawColor(getBackgroundColor())
        drawWorld(canvas)
        drawNightLighting(canvas)
        drawMenuButton(canvas)
        drawGameHud(canvas)
        drawInventoryBar(canvas)
    }

    // Cor do fundo de acordo com a hora do jogo.
    private fun getBackgroundColor(): Int {
        val dayColor = Color.rgb(110, 176, 201)   // azul claro
        val nightColor = Color.rgb(8, 18, 55)    // azul escuro

        // getNightIntensity varia entre 0 (dia) e 0.65 (noite).
        val nightAmount = (getNightIntensity() / 0.65f).coerceIn(0f, 1f)

        fun blend(start: Int, end: Int): Int {
            return (Color.red(start) +
                    (Color.red(end) - Color.red(start)) * nightAmount).toInt().coerceIn(0, 255)
        }

        val red = blend(dayColor, nightColor)
        val green = (Color.green(dayColor) +
                (Color.green(nightColor) - Color.green(dayColor)) * nightAmount)
            .toInt().coerceIn(0, 255)
        val blue = (Color.blue(dayColor) +
                (Color.blue(nightColor) - Color.blue(dayColor)) * nightAmount)
            .toInt().coerceIn(0, 255)

        return Color.rgb(red, green, blue)
    }

    // Intensidade da noite: escurece gradualmente ao anoitecer e clareia ao amanhecer.
    private fun getNightIntensity(): Float {
        val hour = gameTimeMinutes / 60f

        fun smoothStep(value: Float): Float {
            val t = value.coerceIn(0f, 1f)
            return t * t * (3f - 2f * t)
        }

        return when {
            hour >= 20f || hour < 5f -> 0.65f
            hour >= 18f -> smoothStep((hour - 18f) / 2f) * 0.65f
            hour >= 5f && hour < 7f -> (1f - smoothStep((hour - 5f) / 2f)) * 0.65f
            else -> 0f
        }
    }

    // Escurece o cenário sem modificar os sprites e deixa uma zona iluminada
    // à volta do jogador. A camada é desenhada depois do mundo e antes do HUD.
    private fun drawNightLighting(canvas: Canvas) {
        val intensity = getNightIntensity()
        if (intensity <= 0f || width <= 0 || height <= 0) return

        val overlayAlpha = (intensity * 255f).toInt().coerceIn(0, 255)
        val (worldScreenX, worldScreenY) = worldToScreen(playerWorldX, playerWorldY)
        val playerScreenX = worldScreenX - cameraX
        val playerScreenY = worldScreenY - cameraY - tileHeight / 2f - 10f

        // Criar uma camada isolada para a sombra não apagar o desenho original.
        canvas.saveLayer(0f, 0f, width.toFloat(), height.toFloat(), null)
        paint.shader = null
        paint.xfermode = null
        paint.color = Color.argb(overlayAlpha, 10, 15, 40)
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)

        // A máscara DST_OUT remove parte da camada escura perto do jogador.
        val lightRadius = 230f
        nightCutoutPaint.shader = RadialGradient(
            playerScreenX,
            playerScreenY,
            lightRadius,
            intArrayOf(Color.BLACK, Color.TRANSPARENT),
            floatArrayOf(0.58f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(playerScreenX, playerScreenY, lightRadius, nightCutoutPaint)
        nightCutoutPaint.shader = null
        canvas.restore()

        // Um brilho quente e subtil no centro da zona iluminada.
        val glowAlpha = (intensity * 55f).toInt().coerceIn(0, 55)
        nightGlowPaint.shader = RadialGradient(
            playerScreenX,
            playerScreenY,
            145f,
            intArrayOf(
                Color.argb(glowAlpha, 255, 220, 150),
                Color.argb(glowAlpha / 2, 255, 205, 125),
                Color.TRANSPARENT
            ),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(playerScreenX, playerScreenY, 145f, nightGlowPaint)
        nightGlowPaint.shader = null

        // Deixar o Paint principal limpo para os desenhos seguintes.
        paint.shader = null
        paint.xfermode = null
        paint.color = Color.WHITE
    }

    private fun drawMenuButton(canvas: Canvas) {
        paint.color = Color.rgb(50, 60, 75)
        canvas.drawRoundRect(menuButton, 16f, 16f, paint)

        paint.color = Color.WHITE
        paint.textSize = 36f
        paint.textAlign = Paint.Align.CENTER

        canvas.drawText(
            "MENU",
            menuButton.centerX(),
            menuButton.centerY() + 12f,
            paint
        )

        paint.textAlign = Paint.Align.LEFT
    }

    private fun drawInventoryBar(canvas: Canvas) {

        val slotCount = 9
        val slotSize = 100f
        val slotSpacing = 13f

        val totalWidth = slotCount * slotSize +
                (slotCount - 1) * slotSpacing

        val startX = (width - totalWidth) / 2f
        val startY = height - slotSize - 50f

        // Fundo da barra
        paint.color = Color.argb(190, 20, 25, 35)

        val background = RectF(
            startX - 10f,
            startY - 10f,
            startX + totalWidth + 10f,
            startY + slotSize + 10f
        )

        canvas.drawRoundRect(background, 12f, 12f, paint)

        // Desenhar os 9 slots
        for (i in 0 until slotCount) {

            val left = startX + i * (slotSize + slotSpacing)

            val slot = RectF(
                left,
                startY,
                left + slotSize,
                startY + slotSize
            )

            // Cor do slot selecionado
            paint.color = if (i == selectedSlot) {
                Color.rgb(110, 140, 90)
            } else {
                Color.rgb(55, 65, 60)
            }

            canvas.drawRoundRect(slot, 6f, 6f, paint)

            // Contorno
            paint.color = if (i == selectedSlot) {
                Color.WHITE
            } else {
                Color.rgb(120, 130, 120)
            }

            paint.style = Paint.Style.STROKE
            paint.strokeWidth = if (i == selectedSlot) 3f else 1.5f

            canvas.drawRoundRect(slot, 6f, 6f, paint)

            paint.style = Paint.Style.FILL
        }
    }

    private fun selectInventorySlot(x: Float, y: Float): Boolean {

        val slotCount = 9
        val slotSize = 100f
        val slotSpacing = 13f

        val totalWidth = slotCount * slotSize +
                (slotCount - 1) * slotSpacing

        val startX = (width - totalWidth) / 2f
        val startY = height - slotSize - 50f

        for (i in 0 until slotCount) {

            val left = startX + i * (slotSize + slotSpacing)

            val slot = RectF(
                left,
                startY,
                left + slotSize,
                startY + slotSize
            )

            if (slot.contains(x, y)) {
                selectedSlot = i
                return true
            }
        }

        return false
    }
    private fun drawGameHud(canvas: Canvas) {

        // Fundo dos indicadores
        paint.color = Color.argb(190, 20, 25, 35)

        val clockBox = RectF(
            width / 2f - 110f, 20f,
            width / 2f + 110f, 130f
        )

        val fpsBox = RectF(
            width - 210f, 20f,
            width - 20f, 130f
        )

        canvas.drawRoundRect(clockBox, 16f, 16f, paint)
        canvas.drawRoundRect(fpsBox, 16f, 16f, paint)

        // Calcular horas e minutos
        val totalMinutes = gameTimeMinutes.toInt() % (24 * 60)
        val hours = totalMinutes / 60
        val minutes = totalMinutes % 60

        val timeText = String.format(
            Locale.getDefault(),
            "%02d:%02d",
            hours,
            minutes
        )

        // Dia ou noite
        val period = if (hours in 6..17) "DAY" else "NIGHT"

        // Desenhar relógio
        paint.color = Color.WHITE
        paint.textSize = 42f
        paint.textAlign = Paint.Align.CENTER

        canvas.drawText(
            timeText,
            clockBox.centerX(),
            72f,
            paint
        )

        paint.textSize = 22f
        paint.color = if (period == "DAY") {
            Color.rgb(255, 210, 90)
        } else {
            Color.rgb(140, 170, 255)
        }

        canvas.drawText(
            period,
            clockBox.centerX(),
            108f,
            paint
        )

        // Desenhar FPS
        paint.color = Color.WHITE
        paint.textSize = 32f
        paint.textAlign = Paint.Align.CENTER

        canvas.drawText(
            "FPS: $fps",
            fpsBox.centerX(),
            fpsBox.centerY() + 11f,
            paint
        )

        // Restaurar alinhamento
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

            // Efeito vermelho quando o mob é atacado
            if (m.hitFlashTime > 0f) {
                paint.colorFilter = PorterDuffColorFilter(
                    Color.argb(120, 255, 0, 0),
                    PorterDuff.Mode.SRC_ATOP
                )
            } else {
                paint.colorFilter = null
            }

            canvas.drawBitmap(
                anim.frameAt(m.animTime), null,
                RectF(left, top, left + anim.frameW * s, top + anim.frameH * s),
                paint
            )

            // Limpar o filtro para os desenhos seguintes
            paint.colorFilter = null

        } else {
            paint.colorFilter = null
            paint.color = Color.RED
            canvas.drawCircle(sx, sy - 10f, 10f, paint)
        }

        // Ponto amarelo de debug
        paint.color = Color.YELLOW
        canvas.drawCircle(sx, sy, 3f, paint)
    }

    // --------------------------------------------------------------- input

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_DOWN) {
            Log.d("GAME_MENU", "Botão Menu clicado!")
            // Botão Menu
            if (menuButton.contains(event.x, event.y)) {
                context.startActivity(
                    Intent(
                        context,
                        WorldMenuActivity::class.java
                    )
                )
                return true
            }
            if (selectInventorySlot(event.x, event.y)) {
                return true
            }
            // Movimento do jogador
            // Converter o toque para coordenadas do mundo
            val worldScreenX = event.x + cameraX
            val worldScreenY = event.y + cameraY + tileHeight / 2f

            val (worldX, worldY) = screenToWorld(worldScreenX, worldScreenY)

            // Procurar o mob mais próximo do ponto tocado
            val touchedMob = mobManager.mobs
                .filter { !it.isDying }
                .minByOrNull {
                    hypot(it.x - worldX, it.y - worldY)
                }

            // Se tocou num mob, tentar atacar
            if (touchedMob != null &&
                hypot(touchedMob.x - worldX, touchedMob.y - worldY) <= 1.5f
            ) {
                if (mobManager.playerAttack(
                        touchedMob,
                        playerWorldX,
                        playerWorldY
                    )
                ) {
                    return true
                }
            }

            // Caso contrário, movimentar o jogador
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