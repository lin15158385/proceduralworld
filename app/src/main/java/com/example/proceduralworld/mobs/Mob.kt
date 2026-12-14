package com.example.proceduralworld.mobs

enum class MobType(val nocturnal: Boolean = false) {
    STAG,
    BOAR,
    BADGER,
    WOLF(nocturnal = true)
}

enum class MobState {
    IDLE, RUN, FLEE,
    BURROW, TUNNEL, UNBURROW,
    HOWL, BITE, DEATH
}

// Lados no ecrã
enum class Dir { NE, NW, SE, SW }

// Estados que cada mob tem
val MOB_STATES: Map<MobType, List<MobState>> = mapOf(
    MobType.STAG to listOf(MobState.IDLE, MobState.RUN,MobState.FLEE),
    MobType.BOAR to listOf(MobState.IDLE, MobState.RUN,MobState.FLEE),
    MobType.BADGER to listOf(
        MobState.IDLE, MobState.RUN,MobState.FLEE,
        MobState.BURROW, MobState.TUNNEL, MobState.UNBURROW
    ),
    MobType.WOLF to listOf(
        MobState.IDLE, MobState.RUN,
        MobState.HOWL, MobState.BITE, MobState.DEATH
    )
)

fun dirFromWorldDelta(dx: Float, dy: Float, fallback: Dir): Dir {
    if (dx == 0f && dy == 0f) return fallback
    val sx = dx - dy          // movimento horizontal no ecrã
    val sy = dx + dy          // movimento vertical no ecrã
    return when {
        sx >= 0 && sy < 0 -> Dir.NE
        sx < 0 && sy < 0 -> Dir.NW
        sx >= 0 -> Dir.SE
        else -> Dir.SW
    }
}

class Mob(val type: MobType, var x: Float, var y: Float) {

    companion object {
        // Nos últimos segundos de vida o mob vai ficando mais lento
        const val WEAKEN_TIME = 20f
        const val MIN_VIGOR = 0.4f
    }

    var state = MobState.IDLE
    var dir = Dir.SE
    var animTime = 0f          // segundos desde o início da animação atual
    var timer = 0f             // tempo até a IA decidir outra coisa
    var targetX = x
    var targetY = y
    var stuck = 0f             // segundos encostado a um obstáculo

    var fleeTime = 0f
    var attackerX = x
    var attackerY = y

    // Mobs noturnos: segundos de luz do dia que ainda aguentam.
    // null = não está a ser afetado (é de noite, ou o mob não é noturno).
    var daylightLeft: Float? = null

    val isDying: Boolean get() = state == MobState.DEATH

    var huntTarget: Mob? = null
    var biteApplied = false

    var huntingPlayer = false

    var hitFlashTime = 0f
    fun canDo(s: MobState): Boolean = s in (MOB_STATES[type] ?: emptyList())

    // 1.0 = em forma; desce até MIN_VIGOR quando está perto de morrer
    fun vigor(): Float {
        val left = daylightLeft ?: return 1f
        return (left / WEAKEN_TIME).coerceIn(MIN_VIGOR, 1f)
    }

    @JvmName("changeState")
    fun setState(s: MobState) {
        if (state == MobState.DEATH) return   // quem morreu não volta atrás
        if (!canDo(s)) return                 // ignora estados que o mob não tem
        if (state != s) { state = s; animTime = 0f }
    }
}