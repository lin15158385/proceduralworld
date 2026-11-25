package com.example.proceduralworld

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

    WATER_1(0, 10),
    WATER_2(1, 10),
    WATER_3(2, 10),

    ROCK_1(0, 6),
    ROCK_2(1, 6),
    ROCK_3(2, 6)
}