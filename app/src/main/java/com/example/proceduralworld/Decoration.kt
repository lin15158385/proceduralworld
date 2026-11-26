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

private val TREES = listOf(
    TileType.WOODS_1, TileType.WOODS_2, TileType.WOODS_3,
    TileType.WOODS_4, TileType.WOODS_5
)
private val BUSHES = listOf(TileType.BUSH_1, TileType.BUSH_2)
private val FLOWERS = listOf(
    TileType.FLOWER_1, TileType.FLOWER_2, TileType.FLOWER_3,
    TileType.FLOWER_4, TileType.FLOWER_5
)
private val ROCKS_DIRT = listOf(
    TileType.ROCK_DIRT_1, TileType.ROCK_DIRT_2, TileType.ROCK_DIRT_3,
    TileType.ROCK_DIRT_4, TileType.ROCK_DIRT_5, TileType.ROCK_DIRT_6,
    TileType.ROCK_DIRT_7, TileType.ROCK_DIRT_8
)
private val ROCKS_STONE = listOf(
    TileType.ROCK_1, TileType.ROCK_2, TileType.ROCK_3, TileType.ROCK_4
)
private val ROCKS_WATER = listOf(
    TileType.ROCK_WATER_1, TileType.ROCK_WATER_2, TileType.ROCK_WATER_3,
    TileType.ROCK_WATER_4, TileType.ROCK_WATER_5, TileType.ROCK_WATER_6,
    TileType.ROCK_WATER_7, TileType.ROCK_WATER_8, TileType.ROCK_WATER_9,
    TileType.ROCK_WATER_10, TileType.ROCK_WATER_11
)