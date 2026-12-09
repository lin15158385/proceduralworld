package com.example.proceduralworld.world
import kotlin.math.floor

object WorldGen {

    var seed = (1..10).random()

    fun isDenseGrass(x: Int, y: Int): Boolean = forestNoise(x, y) > 0.55f
    private fun hash(x: Int, y: Int): Float {
        var h = x * 374761393 + y * 668265263 + seed * 1274126177
        h = (h xor (h ushr 13)) * 1274126177
        h = h xor (h ushr 16)
        return (h and 0x7fffffff) / 2147483647f
    }

    private fun smooth(t: Float) = t * t * (3 - 2 * t)

    fun rand(x: Int, y: Int, salt: Int): Float =
        hash(x + salt * 7919, y - salt * 104729)

    fun forestNoise(x: Int, y: Int): Float =
        noise(x / 10f + 500f, y / 10f + 500f)
    fun noise(x: Float, y: Float): Float {
        val x0 = floor(x).toInt()
        val y0 = floor(y).toInt()
        val fx = smooth(x - x0)
        val fy = smooth(y - y0)

        val a = hash(x0, y0)
        val b = hash(x0 + 1, y0)
        val c = hash(x0, y0 + 1)
        val d = hash(x0 + 1, y0 + 1)

        val top = a + (b - a) * fx
        val bottom = c + (d - c) * fx
        return top + (bottom - top) * fy
    }
    fun pathNoise(x: Int, y: Int): Float =
        noise(x / 25f + 100f, y / 25f + 100f)

    // Duas escalas somadas dão formas mais naturais
    fun height(x: Int, y: Int): Float =
        noise(x / 12f, y / 12f) * 0.7f + noise(x / 5f, y / 5f) * 0.3f
}