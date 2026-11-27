package com.example.proceduralworld.tiles

enum class TileType(val column: Int, val row: Int) {

    // Terra
    DIRT_1(0, 0),
    DIRT_2(1, 0),
    DIRT_3(2, 0),
    DIRT_4(3, 0),
    DIRT_5(4, 0),
    DIRT_6(5, 0),
    DIRT_7(6, 0),
    DIRT_8(7, 0),
    DIRT_9(8, 0),
    DIRT_10(9, 0),
    DIRT_11(10, 0),
    DRY_DIRT_1(0, 1),
    DRY_DIRT_2(1, 1),
    DRY_DIRT_3(2, 1),
    DRY_DIRT_4(3, 1),
    DRY_DIRT_5(4, 1),
    DRY_DIRT_6(5, 1),
    WET_DIRT_1(6, 1),
    WET_DIRT_2(7, 1),
    WET_DIRT_3(8, 1),

    // Relva
    GRASS_1(0, 2),
    GRASS_2(1, 2),
    GRASS_3(2, 2),
    GRASS_DENSE_1(0, 3),
    GRASS_DENSE_2(1, 3),
    GRASS_DENSE_3(2, 3),

    GRASS_DENSE_4(7, 3),

    // Relva a voltar a crescer sobre terra (estágios 1 a 8)
    REGROW_1(3, 2),
    REGROW_2(4, 2),
    REGROW_3(5, 2),
    REGROW_4(6, 2),
    REGROW_5(7, 2),
    REGROW_6(8, 2),
    REGROW_7(9, 2),
    REGROW_8(10, 2),

    // Água (ordem real da spritesheet)
    WATER_NORMAL(0, 10),
    WATER_NE(1, 10),
    WATER_NW(2, 10),
    WATER_SE(3, 10),
    WATER_SW(4, 10),
    WATER_TOP(5, 10),
    WATER_LEFT(6, 10),
    WATER_BOTTOM(7, 10),
    WATER_RIGHT(8, 10),
    WATER_ALL(9, 10),
    WATER_VORTEX(10, 10),


    DEEP_WATER_1(6,8),
    DEEP_WATER_2(6,9),

    DEEP_WATER_1_ANIM_1(0,8),
    DEEP_WATER_1_ANIM_2(1,8),
    DEEP_WATER_1_ANIM_3(2,8),
    DEEP_WATER_1_ANIM_4(3,8),
    DEEP_WATER_1_ANIM_5(4,8),
    DEEP_WATER_1_ANIM_6(5,8),
    DEEP_WATER_1_ANIM_7(6,8),
    DEEP_WATER_1_ANIM_8(7,8),
    DEEP_WATER_1_ANIM_9(8,8),

    DEEP_WATER_2_ANIM_1(0,9),
    DEEP_WATER_2_ANIM_2(1,9),
    DEEP_WATER_2_ANIM_3(2,9),
    DEEP_WATER_2_ANIM_4(3,9),
    DEEP_WATER_2_ANIM_5(4,9),
    DEEP_WATER_2_ANIM_6(5,9),
    DEEP_WATER_2_ANIM_7(6,9),
    DEEP_WATER_2_ANIM_8(7,9),
    DEEP_WATER_2_ANIM_9(8,9),

    // Rocha que spawn cima de stonebase ou stone water
    ROCK_1(0, 6),
    ROCK_2(1, 6),
    ROCK_3(9, 5),
    ROCK_4(10, 5),

    // Rocha que spawn cima de terra
    ROCK_DIRT_1(9, 4),
    ROCK_DIRT_2(10, 4),
    ROCK_DIRT_3(0, 5),
    ROCK_DIRT_4(1, 5),
    ROCK_DIRT_5(2, 5),
    ROCK_DIRT_6(3, 5),
    ROCK_DIRT_7(4, 5),
    ROCK_DIRT_8(5, 5),

    // rocha que spawn cima de deep water
    ROCK_WATER_1(5, 6),
    ROCK_WATER_2(6, 6),
    ROCK_WATER_3(7, 6),
    ROCK_WATER_4(8, 6),
    ROCK_WATER_5(9, 6),
    ROCK_WATER_6(10, 6),
    ROCK_WATER_7(0, 7),
    ROCK_WATER_8(1, 7),
    ROCK_WATER_9(2, 7),
    ROCK_WATER_10(3, 7),
    ROCK_WATER_11(4, 7),

    // pavimento inferior de agua
    STONE_BASE_1(6, 5),
    STONE_BASE_2(7, 5),
    STONE_BASE_3(8, 5),

    //pavimento supeior da agua
    STONE_WATER_1(2, 6),
    STONE_WATER_2(3, 6),
    STONE_WATER_3(4, 6),

    // Vegetação
    BUSH_1(10, 3),
    BUSH_2(1, 4),

    // Flor
    FLOWER_1(8, 3),
    FLOWER_2(9, 3),
    FLOWER_3(2, 4),
    FLOWER_4(3, 4),
    FLOWER_5(0, 4),
    WOODS_1(4, 4),
    WOODS_2(5, 4),
    WOODS_3(6, 4),
    WOODS_4(7, 4),
    WOODS_5(8, 4),

    // Transições
    GRASS_DIRT_1(8, 1),
    GRASS_DIRT_2(9, 1),
    GRASS_DIRT_3(10, 1),

    DIRT_GRASS_DENSE1(3, 2),
    DIRT_GRASS_DENSE2(4, 2),
    DIRT_GRASS_DENSE3(5, 2),

    GRASS_GRASS_DENSE_1(4,3),
    GRASS_GRASS_DENSE_2(5,3),
    GRASS_GRASS_DENSE_3(6,3),
}