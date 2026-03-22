package com.orble.game.game

import kotlin.math.sqrt

class Player {
    var x = 0f
    var y = 0.5f
    var z = 0f
    var targetX = 0f
    var targetZ = 0f
    val speed = 8f
    val radius = 0.6f
    var scale = 1f

    // Visual properties
    val albedo = floatArrayOf(0.9f, 0.95f, 1.0f)
    val metallic = 0.95f
    val roughness = 0.1f
    val emissive = floatArrayOf(0.4f, 0.6f, 1.0f)
    var emissiveIntensity = 0.8f
    val fresnelColor = floatArrayOf(0.5f, 0.7f, 1.0f)

    // Trail
    val trailPositions = ArrayDeque<FloatArray>(60)
    private var trailTimer = 0f

    fun update(deltaTime: Float) {
        val dx = targetX - x
        val dz = targetZ - z
        val dist = sqrt(dx * dx + dz * dz)

        if (dist > 0.1f) {
            val moveSpeed = speed * deltaTime
            if (dist < moveSpeed) {
                x = targetX
                z = targetZ
            } else {
                x += (dx / dist) * moveSpeed
                z += (dz / dist) * moveSpeed
            }
        }

        // Bob
        y = 0.5f + kotlin.math.sin(System.nanoTime() / 200000000.0).toFloat() * 0.1f

        // Trail
        trailTimer += deltaTime
        if (trailTimer >= 0.03f) {
            trailTimer = 0f
            trailPositions.addLast(floatArrayOf(x, y, z))
            if (trailPositions.size > 50) {
                trailPositions.removeFirst()
            }
        }
    }

    fun checkCollision(orb: Orb): Boolean {
        val dist = orb.distanceTo(x, z)
        return dist < (radius * scale + orb.type.radius)
    }

    fun reset() {
        x = 0f
        y = 0.5f
        z = 0f
        targetX = 0f
        targetZ = 0f
        scale = 1f
        trailPositions.clear()
    }
}
