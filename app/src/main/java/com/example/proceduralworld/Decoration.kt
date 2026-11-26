package com.example.proceduralworld

import androidx.compose.remote.creation.compose.state.rand
import com.example.proceduralworld.tiles.TerrainType
import com.example.proceduralworld.tiles.TileType
import com.example.proceduralworld.tiles.getTerrainType

fun getDecoration(x: Int, y: Int): TileType? {

    val r = WorldGen.rand(x, y, 1)
    val v = WorldGen.rand(x, y, 2)

    return when (getTerrainType(x, y)) {

        TerrainType.GRASS -> {
            when {
                // Árvores só dentro da relva densa, e espaçadas
                WorldGen.isDenseGrass(x, y) && r < 0.10f -> pick(v, TREES)
                r < 0.03f -> pick(v, BUSHES)
                r < 0.07f -> pick(v, FLOWERS)
                else -> null
            }
        }

        TerrainType.DIRT ->
            if (r < 0.05f) pick(v, ROCKS_DIRT) else null

        TerrainType.SHALLOW ->
            if (r < 0.04f) pick(v, ROCKS_STONE) else null

        // Só em água funda, longe da margem
        TerrainType.WATER ->
            if (r < 0.03f && isOpenWater(x, y)) pick(v, ROCKS_WATER) else null
    }
}

private fun isOpenWater(x: Int, y: Int) =
    getTerrainType(x - 1, y) == TerrainType.WATER &&
            getTerrainType(x + 1, y) == TerrainType.WATER &&
            getTerrainType(x, y - 1) == TerrainType.WATER &&
            getTerrainType(x, y + 1) == TerrainType.WATER

private fun pick(v: Float, list: List<TileType>) =
    list[(v * list.size).toInt().coerceAtMost(list.size - 1)]

 val TREES = listOf(
    TileType.WOODS_1, TileType.WOODS_2, TileType.WOODS_3,
    TileType.WOODS_4, TileType.WOODS_5
)
 val BUSHES = listOf(TileType.BUSH_1, TileType.BUSH_2)
 val FLOWERS = listOf(
    TileType.FLOWER_1, TileType.FLOWER_2, TileType.FLOWER_3,
    TileType.FLOWER_4, TileType.FLOWER_5
)
 val ROCKS_DIRT = listOf(
    TileType.ROCK_DIRT_1, TileType.ROCK_DIRT_2, TileType.ROCK_DIRT_3,
    TileType.ROCK_DIRT_4, TileType.ROCK_DIRT_5, TileType.ROCK_DIRT_6,
    TileType.ROCK_DIRT_7, TileType.ROCK_DIRT_8
)
 val ROCKS_STONE = listOf(
    TileType.ROCK_1, TileType.ROCK_2, TileType.ROCK_3, TileType.ROCK_4
)
 val ROCKS_WATER = listOf(
    TileType.ROCK_WATER_1, TileType.ROCK_WATER_2, TileType.ROCK_WATER_3,
    TileType.ROCK_WATER_4, TileType.ROCK_WATER_5, TileType.ROCK_WATER_6,
    TileType.ROCK_WATER_7, TileType.ROCK_WATER_8, TileType.ROCK_WATER_9,
    TileType.ROCK_WATER_10, TileType.ROCK_WATER_11
)

 val STONE_BASES = listOf(TileType.STONE_BASE_1, TileType.STONE_BASE_2, TileType.STONE_BASE_3)
 val STONE_TOPS = listOf(TileType.STONE_WATER_1, TileType.STONE_WATER_2, TileType.STONE_WATER_3)
 val GRASS_TILES = listOf(TileType.GRASS_1, TileType.GRASS_2, TileType.GRASS_3)
 val GRASS_DENSE_TILES = listOf(TileType.GRASS_DENSE_1, TileType.GRASS_DENSE_2, TileType.GRASS_DENSE_3)
 val GRASS_DIRT = listOf(TileType.GRASS_DIRT_1, TileType.GRASS_DIRT_2, TileType.GRASS_DIRT_3)
 val DIRT_DENSE = listOf(TileType.DIRT_GRASS_DENSE1, TileType.DIRT_GRASS_DENSE2, TileType.DIRT_GRASS_DENSE3)
 val GRASS_DENSE_MIX = listOf(TileType.GRASS_GRASS_DENSE_1, TileType.GRASS_GRASS_DENSE_2, TileType.GRASS_GRASS_DENSE_3)

 val WET_DIRT = listOf(TileType.WET_DIRT_1, TileType.WET_DIRT_2, TileType.WET_DIRT_3)
 val DRY_DIRT = listOf(
    TileType.DRY_DIRT_1, TileType.DRY_DIRT_2, TileType.DRY_DIRT_3,
    TileType.DRY_DIRT_4, TileType.DRY_DIRT_5, TileType.DRY_DIRT_6
)
 val NORMAL_DIRT = listOf(
    TileType.DIRT_1, TileType.DIRT_2, TileType.DIRT_3,
    TileType.DIRT_4, TileType.DIRT_5, TileType.DIRT_6
)

