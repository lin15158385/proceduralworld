package com.example.proceduralworld.mobs

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.util.Log

class Animation(
    val frames: List<Bitmap>,
    val fps: Float,
    val loop: Boolean,
    val frameW: Int,
    val frameH: Int,
    val footX: Float,       // centro horizontal do corpo dentro do frame
    val footY: Int          // linha dos pés dentro do frame
) {
    fun frameAt(t: Float): Bitmap {
        val i = (t * fps).toInt()
        return if (loop) frames[i % frames.size] else frames[i.coerceAtMost(frames.size - 1)]
    }
}

class MobSprites(private val context: Context) {

    private val animFps = 10f
    private val cache = HashMap<String, Animation?>()

    // Número de frames de cada animação (igual nas 4 direções)
    private val frameCounts: Map<Pair<MobType, MobState>, Int> = mapOf(
        (MobType.BOAR to MobState.IDLE) to 7,
        (MobType.BOAR to MobState.RUN) to 4,

        (MobType.BADGER to MobState.IDLE) to 22,
        (MobType.BADGER to MobState.RUN) to 9,
        (MobType.BADGER to MobState.BURROW) to 25,
        (MobType.BADGER to MobState.UNBURROW) to 13,
        (MobType.BADGER to MobState.TUNNEL) to 5,

        (MobType.STAG to MobState.IDLE) to 24,
        (MobType.STAG to MobState.RUN) to 10
    )

    // Duração de uma animação, para os estados que têm de acabar
    fun duration(type: MobType, state: MobState): Float =
        (frameCounts[type to state] ?: 8) / animFps

    // Nomes possíveis do estado nos ficheiros (tenta por ordem)
    private fun animNames(s: MobState): List<String> = when (s) {
        MobState.IDLE -> listOf("idle")
        MobState.RUN -> listOf("run", "walk")
        MobState.BURROW -> listOf("burrow")
        MobState.UNBURROW -> listOf("unburrow")
        MobState.TUNNEL -> listOf("tunnel")
    }

    fun get(type: MobType, state: MobState, dir: Dir): Animation? {
        val key = "$type-$state-$dir"
        if (!cache.containsKey(key)) {
            cache[key] = load(type, state, dir)
        }
        return cache[key]
    }

    private fun load(type: MobType, state: MobState, dir: Dir): Animation? {
        val mob = type.name.lowercase()

        for (anim in animNames(state)) {
            // Ex.: sprites/mobs/boar/critter_boar_NE_run.png
            val path = "sprites/mobs/$mob/critter_${mob}_${dir.name}_$anim.png"
            val sheet = try {
                context.assets.open(path).use { BitmapFactory.decodeStream(it) }
            } catch (e: Exception) {
                null
            } ?: continue

            Log.d("MobSprites", "$path ${sheet.width}x${sheet.height}")
            return build(sheet, state, frameCounts[type to state])
        }

        Log.w("MobSprites", "Em falta: $mob $state $dir")
        return null
    }

    private fun build(sheet: Bitmap, state: MobState, forcedCount: Int?): Animation? {
        val w = sheet.width
        val h = sheet.height

        val pixels = IntArray(w * h)
        sheet.getPixels(pixels, 0, w, 0, 0, w, h)

        // Número de frames: o da tabela, ou o detetado se não estiver na tabela
        val count: Int = forcedCount ?: detectFrameCount(pixels, w, h)
        if (count < 1) return null

        if (w % count != 0) {
            Log.w("MobSprites", "Largura $w não divide por $count frames")
        }
        val frameW = w / count

        // Caixa que contém o corpo em todos os frames (posição relativa ao frame)
        var minX = frameW
        var maxX = 0
        var bottom = 0
        for (y in 0 until h) for (x in 0 until w) {
            if (Color.alpha(pixels[y * w + x]) > 0) {
                val rx = x % frameW
                if (rx < minX) minX = rx
                if (rx > maxX) maxX = rx
                if (y > bottom) bottom = y
            }
        }

        val frames = (0 until count).map {
            Bitmap.createBitmap(sheet, it * frameW, 0, frameW, h)
        }
        val loop = state == MobState.IDLE || state == MobState.RUN || state == MobState.TUNNEL
        return Animation(
            frames = frames,
            fps = animFps,
            loop = loop,
            frameW = frameW,
            frameH = h,
            footX = (minX + maxX + 1) / 2f,
            footY = bottom + 1
        )
    }

    // Só para mobs que ainda não estão na tabela: conta blocos de colunas opacas
    private fun detectFrameCount(pixels: IntArray, w: Int, h: Int): Int {
        val colOpaque = BooleanArray(w)
        for (y in 0 until h) for (x in 0 until w) {
            if (Color.alpha(pixels[y * w + x]) > 0) colOpaque[x] = true
        }

        var runs = 0
        var inRun = false
        for (x in 0 until w) {
            if (colOpaque[x] && !inRun) { runs++; inRun = true }
            if (!colOpaque[x]) inRun = false
        }

        if (runs <= 1) return 1
        for (d in 0..runs) {
            val lo = runs - d
            val hi = runs + d
            if (lo >= 1 && w % lo == 0) return lo
            if (w % hi == 0) return hi
        }
        return 1
    }
}