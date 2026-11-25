    package com.example.proceduralworld.tiles

    data class WaterEdges(
        val up: Boolean,
        val down: Boolean,
        val left: Boolean,
        val right: Boolean
    )


    object WaterTileSelector {

        fun select(nw: Boolean, ne: Boolean, se: Boolean, sw: Boolean): TileType {
            val mask = (if (nw) 1 else 0) or (if (ne) 2 else 0) or
                    (if (se) 4 else 0) or (if (sw) 8 else 0)
            return TABLE[mask] ?: TileType.WATER_ALL
        }
        private val TABLE = mapOf(
            0  to TileType.WATER_NORMAL,
            1  to TileType.WATER_NW,
            2  to TileType.WATER_NE,
            4  to TileType.WATER_SE,
            8  to TileType.WATER_SW,
            3  to TileType.WATER_TOP,     // NW+NE
            9  to TileType.WATER_LEFT,    // NW+SW
            12 to TileType.WATER_BOTTOM,  // SE+SW
            6  to TileType.WATER_RIGHT    // NE+SE
        )


    }