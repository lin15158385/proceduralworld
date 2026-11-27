package com.example.proceduralworld

import com.example.proceduralworld.tiles.ROCKS_DIRT
import com.example.proceduralworld.tiles.ROCKS_STONE
import com.example.proceduralworld.tiles.ROCKS_WATER
import com.example.proceduralworld.tiles.TREES
import com.example.proceduralworld.tiles.TerrainType
import com.example.proceduralworld.tiles.TileType
import com.example.proceduralworld.tiles.getTerrainType

fun isWalkable(x: Int, y: Int): Boolean {

    if (getTerrainType(x, y) == TerrainType.WATER) return false

    val deco = getDecoration(x, y) ?: return true
    return deco !in BLOCKING
}

private val BLOCKING: Set<TileType> =
    (TREES + ROCKS_DIRT + ROCKS_STONE + ROCKS_WATER).toSet()