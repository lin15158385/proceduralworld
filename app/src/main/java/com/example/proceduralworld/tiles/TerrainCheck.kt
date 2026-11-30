package com.example.proceduralworld.tiles

fun isWalkable(x: Int, y: Int): Boolean {

    if (getTerrainType(x, y) == TerrainType.WATER) return false

    val deco = getDecoration(x, y) ?: return true
    return deco !in BLOCKING
}

private val BLOCKING: Set<TileType> =
    (TREES + ROCKS_DIRT + ROCKS_STONE + ROCKS_WATER).toSet()