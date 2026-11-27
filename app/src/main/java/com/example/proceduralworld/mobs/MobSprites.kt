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

    private val cache = HashMap<String, Animation?>()

    // Nomes possíveis do estado nos ficheiros (tenta por ordem)
    private fun animNames(s: MobState): List<String> = when (s) {
        MobState.IDLE -> listOf("idle")
        MobState.RUN -> listOf("run", "walk")
        MobState.BURROW -> listOf("burrow")
        MobState.UNBURROW -> listOf("unburrow")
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

            return build(sheet, state)
        }

        Log.w("MobSprites", "Em falta: $mob $state $dir")
        return null
    }

    private fun build(sheet: Bitmap, state: MobState): Animation? {
        val w = sheet.width
        val h = sheet.height

        val pixels = IntArray(w * h)
        sheet.getPixels(pixels, 0, w, 0, 0, w, h)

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

        val count = frameCount(w, runs)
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
        val loop = state == MobState.IDLE || state == MobState.RUN
        return Animation(
            frames, fps = 10f, loop = loop,
            frameW = frameW, frameH = h,
            footX = (minX + maxX + 1) / 2f,
            footY = bottom + 1
        )
    }

    // O número de frames tem de dividir a largura; escolhe o divisor mais próximo
    private fun frameCount(width: Int, runs: Int): Int {
        if (runs <= 1) return 1
        for (d in 0..runs) {
            val lo = runs - d
            val hi = runs + d
            if (lo >= 1 && width % lo == 0) return lo
            if (width % hi == 0) return hi
        }
        return 1
    }
}