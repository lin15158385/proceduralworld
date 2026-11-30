package com.example.proceduralworld.mobs

import com.example.proceduralworld.WorldGen
import com.example.proceduralworld.isWalkable
import com.example.proceduralworld.save.MobSave
import com.example.proceduralworld.tiles.*
import kotlin.math.*
import kotlin.random.Random

class MobManager(
    private val canStand: (Float, Float) -> Boolean,
    private val durationOf: (MobType, MobState) -> Float
) {

    val mobs = ArrayList<Mob>()
    private val loadedChunks = HashSet<Long>()
    private val chunkSize = 16
    private val loadRadius = 2

    val ENABLED_MOBS = listOf(MobType.STAG, MobType.BOAR, MobType.BADGER)

    private fun key(cx: Int, cy: Int) = (cx.toLong() shl 32) xor (cy.toLong() and 0xffffffffL)

    private fun speed(t: MobType) = when (t) {
        MobType.STAG -> 2.0f
        MobType.BOAR -> 1.6f
        MobType.BADGER -> 1.2f
    }

    fun update(dt: Float, playerX: Float, playerY: Float) {
        updateChunks(playerX, playerY)
        for (m in mobs) updateMob(m, dt)
    }

    private fun updateChunks(px: Float, py: Float) {
        val pcx = floor(px / chunkSize).toInt()
        val pcy = floor(py / chunkSize).toInt()

        for (cx in pcx - loadRadius..pcx + loadRadius)
            for (cy in pcy - loadRadius..pcy + loadRadius)
                if (loadedChunks.add(key(cx, cy))) spawnChunk(cx, cy)

        val far = loadRadius + 1
        mobs.removeAll { m ->
            val cx = floor(m.x / chunkSize).toInt()
            val cy = floor(m.y / chunkSize).toInt()
            abs(cx - pcx) > far || abs(cy - pcy) > far
        }
        loadedChunks.removeAll { k ->
            val cx = (k shr 32).toInt(); val cy = k.toInt()
            abs(cx - pcx) > far || abs(cy - pcy) > far
        }
    }

    private fun spawnChunk(cx: Int, cy: Int) {
        val count = (WorldGen.rand(cx, cy, 20) * 4).toInt()
        for (i in 0 until count) {
            val tx = cx * chunkSize + (WorldGen.rand(cx, cy, 30 + i * 3) * chunkSize).toInt()
            val ty = cy * chunkSize + (WorldGen.rand(cx, cy, 31 + i * 3) * chunkSize).toInt()
            if (!isWalkable(tx, ty)) continue
            val typeIdx = (WorldGen.rand(tx, ty, 32) * ENABLED_MOBS.size).toInt()
                .coerceAtMost(ENABLED_MOBS.size - 1)
            val m = Mob(ENABLED_MOBS[typeIdx], tx.toFloat(), ty.toFloat())
            m.timer = 1f + WorldGen.rand(tx, ty, 33) * 3f
            mobs.add(m)
        }
    }

    // ------------------------------------------------------------------ IA

    private fun updateMob(m: Mob, dt: Float) {
        m.animTime += dt
        m.timer -= dt

        when (m.state) {

            MobState.IDLE -> if (m.timer <= 0f) decide(m)

            MobState.RUN -> {
                if (step(m, speed(m.type), dt)) {
                    goIdle(m, 1.5f + Random.nextFloat() * 3f)
                } else if (m.stuck > 0.4f) {
                    goIdle(m, 0.5f)          // bloqueado: desiste do destino
                }
            }

            // Texugo: enterra-se, anda por baixo da terra, volta a sair
            MobState.BURROW -> if (m.animTime >= durationOf(m.type, MobState.BURROW)) {
                m.stuck = 0f
                m.setState(MobState.TUNNEL)
            }

            MobState.TUNNEL -> {
                val arrived = step(m, speed(m.type) * 0.7f, dt)
                if (arrived || m.stuck > 0.4f) m.setState(MobState.UNBURROW)
            }

            MobState.UNBURROW -> if (m.animTime >= durationOf(m.type, MobState.UNBURROW)) {
                goIdle(m, 2f)
            }
        }
    }

    private fun goIdle(m: Mob, wait: Float) {
        m.setState(MobState.IDLE)
        m.timer = wait
        m.stuck = 0f
        m.targetX = m.x
        m.targetY = m.y
    }

    // Anda em direção ao destino. Devolve true se chegou.
    private fun step(m: Mob, speed: Float, dt: Float): Boolean {
        val dx = m.targetX - m.x
        val dy = m.targetY - m.y
        val dist = sqrt(dx * dx + dy * dy)
        val stepLen = speed * dt

        if (dist <= stepLen || dist < 0.05f) {
            m.x = m.targetX
            m.y = m.targetY
            return true
        }

        val ox = m.x
        val oy = m.y
        val nx = m.x + dx / dist * stepLen
        val ny = m.y + dy / dist * stepLen
        if (canStand(nx, m.y)) m.x = nx
        if (canStand(m.x, ny)) m.y = ny

        // Progresso real: se quase não avançou, está encostado a um obstáculo
        val progress = hypot(m.x - ox, m.y - oy)
        if (progress < stepLen * 0.5f) m.stuck += dt else m.stuck = 0f
        return false
    }

    // Há caminho livre em linha reta entre os dois pontos?
    private fun pathClear(x0: Float, y0: Float, x1: Float, y1: Float): Boolean {
        val dist = hypot(x1 - x0, y1 - y0)
        val steps = ceil(dist * 3f).toInt().coerceAtLeast(1)
        for (i in 1..steps) {
            val t = i / steps.toFloat()
            if (!canStand(x0 + (x1 - x0) * t, y0 + (y1 - y0) * t)) return false
        }
        return true
    }

    private fun decide(m: Mob) {
        val tunnel = m.type == MobType.BADGER && Random.nextFloat() < 0.25f
        val range = if (tunnel) 6 else 4

        repeat(8) {
            val tx = (m.x + Random.nextInt(-range, range + 1)).roundToInt()
            val ty = (m.y + Random.nextInt(-range, range + 1)).roundToInt()

            val far = hypot(tx - m.x, ty - m.y) > 1.5f
            if (far && isWalkable(tx, ty) && pathClear(m.x, m.y, tx.toFloat(), ty.toFloat())) {
                m.targetX = tx.toFloat()
                m.targetY = ty.toFloat()
                m.dir = dirFromWorldDelta(m.targetX - m.x, m.targetY - m.y, m.dir)
                m.stuck = 0f
                m.setState(if (tunnel) MobState.BURROW else MobState.RUN)
                return
            }
        }
        m.timer = 1f   // nada encontrado, tenta mais tarde
    }

    fun snapshot(): List<MobSave> =
        mobs.map { MobSave(it.type.name, it.x, it.y, it.dir.name) }

    fun restore(saved: List<MobSave>, px: Float, py: Float) {
        mobs.clear()
        for (s in saved) {
            val type = runCatching { MobType.valueOf(s.type) }.getOrNull() ?: continue
            val m = Mob(type, s.x, s.y)
            m.dir = runCatching { Dir.valueOf(s.dir) }.getOrDefault(Dir.SE)
            m.timer = 1f + Random.nextFloat() * 3f
            mobs.add(m)
        }

        // Marca os chunks à volta como já gerados, para não nascerem mobs duplicados
        val pcx = floor(px / chunkSize).toInt()
        val pcy = floor(py / chunkSize).toInt()
        for (cx in pcx - loadRadius..pcx + loadRadius)
            for (cy in pcy - loadRadius..pcy + loadRadius)
                loadedChunks.add(key(cx, cy))
    }
}