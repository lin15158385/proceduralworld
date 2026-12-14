package com.example.proceduralworld.mobs

import com.example.proceduralworld.world.WorldGen
import com.example.proceduralworld.tiles.isWalkable
import com.example.proceduralworld.save.MobSave
import kotlin.collections.minusAssign
import kotlin.compareTo
import kotlin.math.*
import kotlin.random.Random

class MobManager(
    private val canStand: (Float, Float) -> Boolean,
    private val durationOf: (MobType, MobState) -> Float
) {

    companion object {
        // Lobos
        const val MAX_WOLVES = 3
        const val WOLF_SPAWN_CHANCE = 0.6f      // por tentativa
        const val MIN_DAYLIGHT = 40f            // segundos de dia que um lobo aguenta
        const val MAX_DAYLIGHT = 160f
        const val CORPSE_LINGER = 6f            // tempo que o corpo fica no chão
        const val HOWL_CHANCE = 0.2f

        const val FLEE_DURATION = 4f
    }

    val mobs = ArrayList<Mob>()
    private val loadedChunks = HashSet<Long>()
    private val chunkSize = 16
    private val loadRadius = 2

    // Mobs que nascem com o chunk (os noturnos nascem pelo spawner da noite)
    val ENABLED_MOBS = listOf(MobType.STAG, MobType.BOAR, MobType.BADGER)

    private var isNight = false
    private var wolfTimer = 3f

    private fun key(cx: Int, cy: Int) = (cx.toLong() shl 32) xor (cy.toLong() and 0xffffffffL)

    private fun speed(t: MobType) = when (t) {
        MobType.STAG -> 2.0f
        MobType.BOAR -> 1.6f
        MobType.BADGER -> 1.2f
        MobType.WOLF -> 2.4f
    }

    var onPlayerAttacked: (() -> Unit)? = null

    fun update(dt: Float, playerX: Float, playerY: Float, night: Boolean) {
        isNight = night

        updateChunks(playerX, playerY)
        updateNocturnal(dt, playerX, playerY)

        for (m in mobs) {
            updateMob(m, dt, playerX, playerY)
        }
        // Remove os corpos depois de a animação acabar e de o corpo ficar um tempo
        mobs.removeAll {
            it.isDying && it.animTime >= durationOf(it.type, MobState.DEATH) + CORPSE_LINGER
        }

    }

    // ------------------------------------------------------------- chunks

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

    // ------------------------------------------------------ mobs noturnos

    private fun updateNocturnal(dt: Float, px: Float, py: Float) {

        // De noite: tenta fazer nascer lobos
        if (isNight) {
            wolfTimer -= dt
            if (wolfTimer <= 0f) {
                wolfTimer = 6f + Random.nextFloat() * 8f
                if (Random.nextFloat() < WOLF_SPAWN_CHANCE) trySpawnWolf(px, py)
            }
        }

        // Ciclo de vida: de dia gastam a reserva de luz, de noite recuperam
        for (m in mobs) {
            if (!m.type.nocturnal || m.isDying) continue

            if (isNight) {
                m.daylightLeft = null
            } else {
                val left = m.daylightLeft
                    ?: (MIN_DAYLIGHT + Random.nextFloat() * (MAX_DAYLIGHT - MIN_DAYLIGHT))
                val remaining = left - dt
                m.daylightLeft = remaining
                if (remaining <= 0f) die(m)
            }
        }
    }

    private fun die(m: Mob) {
        m.hitFlashTime = 0.2f
        m.targetX = m.x
        m.targetY = m.y
        m.huntTarget = null
        m.huntingPlayer = false
        m.biteApplied = false
        m.setState(MobState.DEATH)
    }

    private fun trySpawnWolf(px: Float, py: Float) {
        val alive = mobs.count { it.type == MobType.WOLF && !it.isDying }
        if (alive >= MAX_WOLVES) return

        repeat(10) {
            val angle = Random.nextFloat() * (2 * PI).toFloat()
            val dist = 10f + Random.nextFloat() * 8f
            val tx = (px + cos(angle) * dist).roundToInt()
            val ty = (py + sin(angle) * dist).roundToInt()
            if (isWalkable(tx, ty)) {
                val m = Mob(MobType.WOLF, tx.toFloat(), ty.toFloat())
                m.timer = 1f + Random.nextFloat() * 2f
                mobs.add(m)
                return
            }
        }
    }

    // ------------------------------------------------------------------ IA
    private fun canHuntPlayer(wolf: Mob, playerX: Float, playerY: Float): Boolean {
        val distance = hypot(playerX - wolf.x, playerY - wolf.y)

        return distance <= 7f &&
                pathClear(wolf.x, wolf.y, playerX, playerY)
    }

    private fun updateWolfPlayerHunt(
        m: Mob,
        dt: Float,
        playerX: Float,
        playerY: Float
    ) {
        val distance = hypot(playerX - m.x, playerY - m.y)

        if (distance <= 1.25f) {
            m.targetX = m.x
            m.targetY = m.y
            m.biteApplied = false
            m.setState(MobState.BITE)
            return
        }

        m.targetX = playerX
        m.targetY = playerY

        m.dir = dirFromWorldDelta(
            playerX - m.x,
            playerY - m.y,
            m.dir
        )

        step(m, speed(MobType.WOLF), dt)

        if (m.stuck > 0.8f) {
            m.huntingPlayer = false
            goIdle(m, 2f)
        }
    }
    private fun updateWolfHunt(m: Mob, dt: Float) {
        val prey = m.huntTarget

        // O alvo já não existe ou morreu
        if (prey == null || prey.isDying || prey !in mobs) {
            m.huntTarget = null
            goIdle(m, 1.5f)
            return
        }

        val distance = hypot(prey.x - m.x, prey.y - m.y)

        // Chegou à distância de ataque
        if (distance <= 1.25f) {
            m.targetX = m.x
            m.targetY = m.y
            m.biteApplied = false
            m.setState(MobState.BITE)
            return
        }

        // Atualiza o destino porque o animal pode estar a mover-se
        m.targetX = prey.x
        m.targetY = prey.y

        m.dir = dirFromWorldDelta(
            prey.x - m.x,
            prey.y - m.y,
            m.dir
        )

        step(m, speed(MobType.WOLF), dt)

        // Desiste se ficar bloqueado
        if (m.stuck > 0.8f) {
            m.huntTarget = null
            goIdle(m, 2f)
        }
    }
    private fun updateMob(
        m: Mob,
        dt: Float,
        playerX: Float,
        playerY: Float
    ) {
        m.animTime += dt
        m.timer -= dt
        m.hitFlashTime = (m.hitFlashTime - dt).coerceAtLeast(0f)

        when (m.state) {

            MobState.IDLE -> if (m.timer <= 0f) {
                decide(m, playerX, playerY)
            }

            MobState.RUN -> {
                if (m.type == MobType.WOLF && m.huntingPlayer) {
                    updateWolfPlayerHunt(m, dt, playerX, playerY)
                } else if (m.type == MobType.WOLF && m.huntTarget != null) {
                    updateWolfHunt(m, dt)
                } else {
                    if (step(m, speed(m.type) * m.vigor(), dt)) {
                        goIdle(m, 1.5f + Random.nextFloat() * 3f)
                    } else if (m.stuck > 0.4f) {
                        goIdle(m, 0.5f)
                    }
                }
            }

            MobState.FLEE -> {
                m.fleeTime -= dt

                if (m.fleeTime <= 0f) {
                    goIdle(m, 2f + Random.nextFloat() * 2f)
                } else if (step(m, speed(m.type) * 1.8f, dt)) {
                    goIdle(m, 2f)
                } else if (m.stuck > 0.4f) {
                    goIdle(m, 1f)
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

            // Lobo: uiva até a animação acabar
            MobState.HOWL -> if (m.animTime >= durationOf(m.type, MobState.HOWL)) {
                goIdle(m, 2f + Random.nextFloat() * 3f)
            }

            MobState.BITE -> {
                val biteDuration = durationOf(m.type, MobState.BITE)

                if (!m.biteApplied && m.animTime >= biteDuration * 0.5f) {

                    if (m.huntingPlayer) {
                        // O lobo só atinge o jogador se este ainda estiver perto.
                        if (hypot(playerX - m.x, playerY - m.y) <= 1.75f) {
                            onPlayerAttacked?.invoke()
                        }
                    } else {
                        val prey = m.huntTarget

                        if (prey != null && !prey.isDying && prey in mobs) {
                            onAttacked(prey, m.x, m.y)
                        }
                    }

                    m.biteApplied = true
                }

                if (m.animTime >= biteDuration) {
                    m.huntTarget = null
                    m.huntingPlayer = false
                    m.biteApplied = false
                    goIdle(m, 1.5f)
                }
            }

            // A remoção do corpo é feita no update()
            MobState.DEATH -> Unit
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

    private fun decide(m: Mob, playerX: Float, playerY: Float) {

        // Lobo procura animais/jogador para caçar
        if (m.type == MobType.WOLF) {
            val prey = findPrey(m)
            val playerDistance = hypot(playerX - m.x, playerY - m.y)
            val preyDistance = prey?.let {
                hypot(it.x - m.x, it.y - m.y)
            } ?: Float.MAX_VALUE

            if (canHuntPlayer(m, playerX, playerY) &&
                playerDistance < preyDistance
            ) {
                m.huntTarget = null
                m.huntingPlayer = true
                m.biteApplied = false
                m.targetX = playerX
                m.targetY = playerY
                m.dir = dirFromWorldDelta(playerX - m.x, playerY - m.y, m.dir)
                m.stuck = 0f
                m.setState(MobState.RUN)
                return
            }

            if (prey != null) {
                m.huntTarget = prey
                m.huntingPlayer = false
                m.biteApplied = false
                m.targetX = prey.x
                m.targetY = prey.y
                m.dir = dirFromWorldDelta(prey.x - m.x, prey.y - m.y, m.dir)
                m.stuck = 0f
                m.setState(MobState.RUN)
                return
            }
        }
        // Lobo em forma uiva de vez em quando, só de noite
        if (m.type == MobType.WOLF && isNight && m.vigor() >= 1f &&
            Random.nextFloat() < HOWL_CHANCE
        ) {
            m.setState(MobState.HOWL)
            return
        }

        val tunnel = m.type == MobType.BADGER && Random.nextFloat() < 0.25f
        val range = when {
            tunnel -> 6
            m.type == MobType.WOLF -> 7
            else -> 4
        }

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

    fun playerAttack(m: Mob, playerX: Float, playerY: Float): Boolean {
        if (m.isDying) return false

        val distance = hypot(m.x - playerX, m.y - playerY)

        if (distance > 2f) return false

        if (m.type == MobType.WOLF) {
            die(m)
        } else {
            onAttacked(m, playerX, playerY)
        }

        return true
    }
    fun onAttacked(m: Mob, attackerX: Float, attackerY: Float) {
        m.hitFlashTime = 0.2f
        if (m.isDying || m.type == MobType.WOLF) return

        val dx = m.x - attackerX
        val dy = m.y - attackerY
        val distance = hypot(dx, dy)

        if (distance == 0f) return

        val range = 6f
        val targetX = m.x + (dx / distance) * range
        val targetY = m.y + (dy / distance) * range

        if (!canStand(targetX, targetY)) return

        m.attackerX = attackerX
        m.attackerY = attackerY
        m.targetX = targetX
        m.targetY = targetY
        m.fleeTime = FLEE_DURATION
        m.stuck = 0f
        m.dir = dirFromWorldDelta(dx, dy, m.dir)
        m.setState(MobState.FLEE)
    }

    private fun findPrey(wolf: Mob): Mob? {
        return mobs
            .asSequence()
            .filter {
                it.type != MobType.WOLF &&
                        !it.isDying &&
                        hypot(it.x - wolf.x, it.y - wolf.y) <= 9f
            }
            .filter {
                pathClear(wolf.x, wolf.y, it.x, it.y)
            }
            .minByOrNull {
                hypot(it.x - wolf.x, it.y - wolf.y)
            }
    }
    // --------------------------------------------------------------- save

    fun snapshot(): List<MobSave> =
        mobs.filter { !it.isDying }
            .map { MobSave(it.type.name, it.x, it.y, it.dir.name) }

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