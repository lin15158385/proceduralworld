package com.example.proceduralworld.tiles

enum class TileType(
    val column: Int,
    val row: Int
) {
    DIRT_1(0, 0),
    DIRT_2(1, 0),

    GRASS_1(0, 2),
    GRASS_2(1, 2),
    GRASS_3(2, 2),

    GRASS_DENSE_1(0, 3),
    GRASS_DENSE_2(1, 3),
    GRASS_DENSE_3(2, 3),

    // Água
    // Água (ordem real da spritesheet)
    WATER_NORMAL(0, 10),
    WATER_NE(1, 10),
    WATER_NW(2, 10),
    WATER_SE(3, 10),
    WATER_SW(4, 10),
    WATER_TOP(5, 10),      // NW+NE
    WATER_LEFT(6, 10),     // NW+SW
    WATER_BOTTOM(7, 10),   // SE+SW
    WATER_RIGHT(8, 10),    // NE+SE
    WATER_ALL(9, 10),
    WATER_VORTEX(10, 10),

    ROCK_1(0, 6),
    ROCK_2(1, 6),
    ROCK_3(2, 6)
}