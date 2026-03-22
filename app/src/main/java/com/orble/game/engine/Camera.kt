package com.orble.game.engine

import android.opengl.Matrix
import kotlin.math.cos
import kotlin.math.sin

class Camera {
    val position = floatArrayOf(0f, 5f, 12f)
    private val target = floatArrayOf(0f, 0f, 0f)
    private val up = floatArrayOf(0f, 1f, 0f)

    val viewMatrix = FloatArray(16)
    val projectionMatrix = FloatArray(16)

    var fov = 60f
    var aspectRatio = 1f
    var nearPlane = 0.1f
    var farPlane = 100f

    // Orbit camera
    var orbitAngle = 0f
    var orbitHeight = 5f
    var orbitDistance = 12f
    var targetOrbitAngle = 0f

    fun updateOrbit(targetX: Float, targetY: Float, targetZ: Float, deltaTime: Float) {
        // Smooth orbit
        orbitAngle += (targetOrbitAngle - orbitAngle) * 3f * deltaTime

        position[0] = targetX + sin(orbitAngle) * orbitDistance
        position[1] = targetY + orbitHeight
        position[2] = targetZ + cos(orbitAngle) * orbitDistance

        this.target[0] = targetX
        this.target[1] = targetY
        this.target[2] = targetZ

        update()
    }

    fun update() {
        Matrix.setLookAtM(
            viewMatrix, 0,
            position[0], position[1], position[2],
            target[0], target[1], target[2],
            up[0], up[1], up[2]
        )
        Matrix.perspectiveM(projectionMatrix, 0, fov, aspectRatio, nearPlane, farPlane)
    }

    fun setAspectRatio(width: Int, height: Int) {
        aspectRatio = width.toFloat() / height.toFloat()
    }
}
