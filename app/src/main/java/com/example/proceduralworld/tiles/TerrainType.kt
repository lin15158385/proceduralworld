package com.example.proceduralworld.tiles

import com.example.proceduralworld.world.WorldGen
import kotlin.math.abs

enum class TerrainType {
    GRASS,
    DIRT,
    WATER,
    SHALLOW
}

fun getTerrainType(x: Int, y: Int): TerrainType {
    val h = WorldGen.height(x, y)
    if (h < 0.30f) return TerrainType.WATER
    if (h < 0.38f) return TerrainType.SHALLOW

    // 2. Caminho
    val p = WorldGen.pathNoise(x, y)
    if (abs(p - 0.5f) < 0.03f) {
        return TerrainType.DIRT
    }

    // 3. Resto é relva
    return TerrainType.GRASS
}
