package com.example.proceduralworld.mobs

import com.example.proceduralworld.WorldGen
import com.example.proceduralworld.isWalkable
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
    private val loadRadius = 2   // chunks à volta do jogador

    val ENABLED_MOBS = listOf(MobType.STAG, MobType.BOAR, MobType.BADGER)
    private fun key(cx: Int, cy: Int) = (cx.toLong() shl 32) xor (cy.toLong() and 0xffffffffL)

    private fun speed(t: MobType) = when (t) {
        MobType.STAG -> 2.0f
        MobType.BOAR -> 1.6f
        MobType.BADGER -> 1.2f
        else -> 1.5f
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

        // Descarregar chunks longe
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
        val count = (WorldGen.rand(cx, cy, 20) * 4).toInt()   // 0 a 3 mobs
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

    private fun updateMob(m: Mob, dt: Float) {
        m.animTime += dt
        m.timer -= dt

        when (m.state) {
            MobState.IDLE -> if (m.timer <= 0f) decide(m)

            MobState.RUN -> {
                val dx = m.targetX - m.x
                val dy = m.targetY - m.y
                val dist = sqrt(dx * dx + dy * dy)
                val step = speed(m.type) * dt
                if (dist <= step || dist < 0.05f) {
                    m.x = m.targetX; m.y = m.targetY
                    m.setState(MobState.IDLE)
                    m.timer = 1.5f + Random.nextFloat() * 3f
                } else {
                    val nx = m.x + dx / dist * step
                    val ny = m.y + dy / dist * step
                    var moved = false
                    if (canStand(nx, m.y)) { m.x = nx; moved = true }
                    if (canStand(m.x, ny)) { m.y = ny; moved = true }
                    if (!moved) { m.setState(MobState.IDLE); m.timer = 0.5f }
                }
            }

            MobState.BURROW -> if (m.animTime >= durationOf(m.type, MobState.BURROW)) {
                m.hidden = true; m.timer = 4f + Random.nextFloat() * 4f
                m.state = MobState.IDLE; m.animTime = 0f
            }
            MobState.UNBURROW -> if (m.animTime >= durationOf(m.type, MobState.UNBURROW)) {
                m.setState(MobState.IDLE); m.timer = 2f
            }

            else -> m.setState(MobState.IDLE)   // BITE/HOWL/DEATH: ainda não usados
        }

        // Texugo escondido: espera o timer e sai
        if (m.hidden && m.timer <= 0f) {
            m.hidden = false
            m.setState(MobState.UNBURROW)
        }
    }

    private fun decide(m: Mob) {
        if (m.hidden) return

        // Texugo, às vezes, enterra-se
        if (m.type == MobType.BADGER && Random.nextFloat() < 0.25f) {
            m.setState(MobState.BURROW); return
        }

        // Escolhe um tile pisável perto
        repeat(6) {
            val tx = (m.x + Random.nextInt(-4, 5)).roundToInt()
            val ty = (m.y + Random.nextInt(-4, 5)).roundToInt()
            if (isWalkable(tx, ty)) {
                m.targetX = tx.toFloat(); m.targetY = ty.toFloat()
                m.dir = dirFromWorldDelta(m.targetX - m.x, m.targetY - m.y, m.dir)
                m.setState(MobState.RUN)
                return
            }
        }
        m.timer = 1f   // nada encontrado, tenta mais tarde
    }
}