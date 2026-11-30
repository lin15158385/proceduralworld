package com.example.proceduralworld

import androidx.compose.remote.creation.compose.state.rand
import com.example.proceduralworld.tiles.BUSHES
import com.example.proceduralworld.tiles.FLOWERS
import com.example.proceduralworld.tiles.ROCKS_DIRT
import com.example.proceduralworld.tiles.ROCKS_STONE
import com.example.proceduralworld.tiles.ROCKS_WATER
import com.example.proceduralworld.tiles.TREES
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
                WorldGen.isDenseGrass(x, y) && r < 0.115f -> pick(v, TREES)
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


