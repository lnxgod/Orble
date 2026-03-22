package com.orble.game.engine

import android.opengl.GLES30
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

data class Particle(
    var x: Float = 0f, var y: Float = 0f, var z: Float = 0f,
    var vx: Float = 0f, var vy: Float = 0f, var vz: Float = 0f,
    var r: Float = 1f, var g: Float = 1f, var b: Float = 1f, var a: Float = 1f,
    var size: Float = 10f,
    var life: Float = 1f,
    var maxLife: Float = 1f,
    var active: Boolean = false
)

class ParticleSystem(private val maxParticles: Int = 500) {

    private val particles = Array(maxParticles) { Particle() }
    private val vao: Int
    private val vbo: Int
    // position(3) + color(4) + size(1) + life(1) = 9 floats per particle
    private val bufferData = FloatArray(maxParticles * 9)
    private var activeCount = 0

    init {
        val vaoArr = IntArray(1)
        val vboArr = IntArray(1)
        GLES30.glGenVertexArrays(1, vaoArr, 0)
        GLES30.glGenBuffers(1, vboArr, 0)
        vao = vaoArr[0]
        vbo = vboArr[0]

        GLES30.glBindVertexArray(vao)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbo)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, maxParticles * 9 * 4, null, GLES30.GL_DYNAMIC_DRAW)

        val stride = 9 * 4
        // Position
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, stride, 0)
        GLES30.glEnableVertexAttribArray(0)
        // Color
        GLES30.glVertexAttribPointer(1, 4, GLES30.GL_FLOAT, false, stride, 12)
        GLES30.glEnableVertexAttribArray(1)
        // Size
        GLES30.glVertexAttribPointer(2, 1, GLES30.GL_FLOAT, false, stride, 28)
        GLES30.glEnableVertexAttribArray(2)
        // Life
        GLES30.glVertexAttribPointer(3, 1, GLES30.GL_FLOAT, false, stride, 32)
        GLES30.glEnableVertexAttribArray(3)

        GLES30.glBindVertexArray(0)
    }

    fun emit(
        x: Float, y: Float, z: Float,
        count: Int = 10,
        color: FloatArray = floatArrayOf(1f, 0.5f, 0.2f, 1f),
        speed: Float = 3f,
        size: Float = 15f,
        lifetime: Float = 1.5f
    ) {
        var emitted = 0
        for (p in particles) {
            if (emitted >= count) break
            if (!p.active) {
                val angle = Random.nextFloat() * Math.PI.toFloat() * 2f
                val elevation = (Random.nextFloat() - 0.5f) * Math.PI.toFloat()
                val spd = speed * (0.5f + Random.nextFloat() * 0.5f)

                p.x = x
                p.y = y
                p.z = z
                p.vx = cos(angle) * cos(elevation) * spd
                p.vy = sin(elevation) * spd + 1f
                p.vz = sin(angle) * cos(elevation) * spd
                p.r = color[0] + (Random.nextFloat() - 0.5f) * 0.2f
                p.g = color[1] + (Random.nextFloat() - 0.5f) * 0.2f
                p.b = color[2] + (Random.nextFloat() - 0.5f) * 0.2f
                p.a = color[3]
                p.size = size * (0.7f + Random.nextFloat() * 0.6f)
                p.life = lifetime
                p.maxLife = lifetime
                p.active = true
                emitted++
            }
        }
    }

    fun update(deltaTime: Float) {
        activeCount = 0
        for (p in particles) {
            if (!p.active) continue

            p.life -= deltaTime
            if (p.life <= 0f) {
                p.active = false
                continue
            }

            p.vy -= 2f * deltaTime  // gravity
            p.x += p.vx * deltaTime
            p.y += p.vy * deltaTime
            p.z += p.vz * deltaTime

            // Slow down
            p.vx *= 0.98f
            p.vz *= 0.98f

            val lifeRatio = p.life / p.maxLife
            val idx = activeCount * 9
            bufferData[idx] = p.x
            bufferData[idx + 1] = p.y
            bufferData[idx + 2] = p.z
            bufferData[idx + 3] = p.r
            bufferData[idx + 4] = p.g
            bufferData[idx + 5] = p.b
            bufferData[idx + 6] = p.a * lifeRatio
            bufferData[idx + 7] = p.size * lifeRatio
            bufferData[idx + 8] = lifeRatio
            activeCount++
        }
    }

    fun draw() {
        if (activeCount == 0) return

        val buffer = ByteBuffer.allocateDirect(activeCount * 9 * 4)
            .order(ByteOrder.nativeOrder()).asFloatBuffer()
        buffer.put(bufferData, 0, activeCount * 9)
        buffer.position(0)

        GLES30.glBindVertexArray(vao)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbo)
        GLES30.glBufferSubData(GLES30.GL_ARRAY_BUFFER, 0, activeCount * 9 * 4, buffer)

        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE)
        GLES30.glDepthMask(false)

        GLES30.glDrawArrays(GLES30.GL_POINTS, 0, activeCount)

        GLES30.glDepthMask(true)
        GLES30.glDisable(GLES30.GL_BLEND)
        GLES30.glBindVertexArray(0)
    }

    fun delete() {
        GLES30.glDeleteVertexArrays(1, intArrayOf(vao), 0)
        GLES30.glDeleteBuffers(1, intArrayOf(vbo), 0)
    }
}
