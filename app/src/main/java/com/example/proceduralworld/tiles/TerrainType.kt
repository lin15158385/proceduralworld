package com.example.proceduralworld.tiles

import com.example.proceduralworld.WorldGen

enum class TerrainType {
    GRASS,
    DIRT,
    WATER
}

fun getTerrainType(x: Int, y: Int): TerrainType {
    val h = WorldGen.height(x, y)
    return when {
        h < 0.38f -> TerrainType.WATER
        else -> TerrainType.GRASS
    }
}
