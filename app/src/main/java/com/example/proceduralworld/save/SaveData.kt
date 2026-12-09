package com.example.proceduralworld.save

data class MobSave(val type: String, val x: Float, val y: Float, val dir: String)

data class SaveData(
    val seed: Int,
    val playerX: Float? = null,        // null = ainda nunca guardou
    val playerY: Float? = null,
    val mobs: List<MobSave>? = null,    // null = nunca guardou mobs
    val gameTimeMinutes: Float = 480f
)