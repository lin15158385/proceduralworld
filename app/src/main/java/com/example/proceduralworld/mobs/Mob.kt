package com.example.proceduralworld.mobs

enum class MobType {  STAG, BOAR, BADGER }

enum class MobState { IDLE, RUN, BURROW, UNBURROW, TUNNEL }

// Lados no ecrã
enum class Dir { NE, NW, SE, SW }

val MOB_STATES: Map<MobType, List<MobState>> = mapOf(
    MobType.STAG to listOf(MobState.IDLE, MobState.RUN),
    MobType.BOAR to listOf(MobState.IDLE, MobState.RUN),
    MobType.BADGER to listOf(MobState.IDLE, MobState.RUN, MobState.BURROW, MobState.UNBURROW)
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
    var state = MobState.IDLE
    var dir = Dir.SE
    var animTime = 0f          // segundos desde o início da animação atual
    var timer = 0f             // tempo até a IA decidir outra coisa
    var targetX = x
    var targetY = y
    var stuck = 0f             // segundos encostado a um obstáculo

    @JvmName("changeState")
    fun setState(s: MobState) {
        if (state != s) { state = s; animTime = 0f }
    }
}