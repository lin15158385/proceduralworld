package com.example.proceduralworld.mobs

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.example.proceduralworld.tiles.TileType

class SpriteSheet(context: Context) {

    private val sheet: Bitmap = BitmapFactory.decodeStream(
        context.assets.open("sprites/original/spritesheet.png")
    )

    private val tileSize = 32

    private val cache = mutableMapOf<String, Bitmap>()

    fun getTile(column: Int, row: Int): Bitmap {

        val key = "$column-$row"

        return cache.getOrPut(key) {

            Bitmap.createBitmap(
                sheet,
                column * tileSize,
                row * tileSize,
                tileSize,
                tileSize
            )
        }
    }

    fun getTile(type: TileType): Bitmap {
        return getTile(type.column, type.row)
    }
}