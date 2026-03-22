package com.orble.game.game

import kotlin.math.sqrt

enum class OrbType(
    val albedo: FloatArray,
    val emissive: FloatArray,
    val emissiveIntensity: Float,
    val metallic: Float,
    val roughness: Float,
    val fresnelColor: FloatArray,
    val points: Int,
    val radius: Float,
    val speed: Float
) {
    CYAN(
        floatArrayOf(0.0f, 0.9f, 1.0f),
        floatArrayOf(0.0f, 0.9f, 1.0f),
        1.5f, 0.8f, 0.2f,
        floatArrayOf(0.3f, 1.0f, 1.0f),
        10, 0.5f, 3f
    ),
    ORANGE(
        floatArrayOf(1.0f, 0.42f, 0.13f),
        floatArrayOf(1.0f, 0.4f, 0.1f),
        2.0f, 0.6f, 0.3f,
        floatArrayOf(1.0f, 0.6f, 0.2f),
        25, 0.6f, 4f
    ),
    PURPLE(
        floatArrayOf(0.7f, 0.22f, 1.0f),
        floatArrayOf(0.7f, 0.2f, 1.0f),
        1.8f, 0.9f, 0.15f,
        floatArrayOf(0.8f, 0.4f, 1.0f),
        50, 0.45f, 5f
    ),
    GOLD(
        floatArrayOf(1.0f, 0.84f, 0.0f),
        floatArrayOf(1.0f, 0.84f, 0.0f),
        3.0f, 1.0f, 0.1f,
        floatArrayOf(1.0f, 0.95f, 0.5f),
        100, 0.4f, 6f
    );
}

class Orb(val type: OrbType) {
    var x = 0f
    var y = 0f
    var z = 0f
    var targetX = 0f
    var targetZ = 0f
    var active = true
    var bobPhase = (Math.random() * Math.PI * 2).toFloat()
    var spinAngle = 0f

    fun update(deltaTime: Float) {
        // Move toward target
        val dx = targetX - x
        val dz = targetZ - z
        val dist = sqrt(dx * dx + dz * dz)
        if (dist > 0.1f) {
            x += (dx / dist) * type.speed * deltaTime
            z += (dz / dist) * type.speed * deltaTime
        }

        // Bob up and down
        bobPhase += deltaTime * 2.5f
        y = 1.0f + kotlin.math.sin(bobPhase) * 0.3f

        // Spin
        spinAngle += deltaTime * 90f
    }

    fun distanceTo(px: Float, pz: Float): Float {
        val dx = x - px
        val dz = z - pz
        return sqrt(dx * dx + dz * dz)
    }
}
