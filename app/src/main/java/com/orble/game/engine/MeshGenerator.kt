package com.orble.game.engine

import android.opengl.GLES30
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import kotlin.math.cos
import kotlin.math.sin

data class Mesh(
    val vao: Int,
    val indexCount: Int,
    val vbo: Int,
    val ebo: Int
) {
    fun bind() = GLES30.glBindVertexArray(vao)
    fun unbind() = GLES30.glBindVertexArray(0)
    fun draw() {
        bind()
        GLES30.glDrawElements(GLES30.GL_TRIANGLES, indexCount, GLES30.GL_UNSIGNED_SHORT, 0)
        unbind()
    }

    fun delete() {
        GLES30.glDeleteVertexArrays(1, intArrayOf(vao), 0)
        GLES30.glDeleteBuffers(2, intArrayOf(vbo, ebo), 0)
    }
}

object MeshGenerator {

    fun createSphere(radius: Float, rings: Int = 32, sectors: Int = 32): Mesh {
        val vertices = mutableListOf<Float>()
        val indices = mutableListOf<Short>()

        val ringStep = 1.0f / (rings - 1)
        val sectorStep = 1.0f / (sectors - 1)

        for (r in 0 until rings) {
            val phi = (Math.PI * r * ringStep).toFloat()
            for (s in 0 until sectors) {
                val theta = (2.0 * Math.PI * s * sectorStep).toFloat()

                val x = cos(theta.toDouble()).toFloat() * sin(phi.toDouble()).toFloat()
                val y = cos(phi.toDouble()).toFloat()
                val z = sin(theta.toDouble()).toFloat() * sin(phi.toDouble()).toFloat()

                // Position
                vertices.add(x * radius)
                vertices.add(y * radius)
                vertices.add(z * radius)

                // Normal
                vertices.add(x)
                vertices.add(y)
                vertices.add(z)

                // TexCoord
                vertices.add(s * sectorStep)
                vertices.add(r * ringStep)
            }
        }

        for (r in 0 until rings - 1) {
            for (s in 0 until sectors - 1) {
                val curr = (r * sectors + s).toShort()
                val next = (curr + sectors).toShort()

                indices.add(curr)
                indices.add(next)
                indices.add((curr + 1).toShort())

                indices.add((curr + 1).toShort())
                indices.add(next)
                indices.add((next + 1).toShort())
            }
        }

        return createMeshFromData(vertices.toFloatArray(), indices.toShortArray())
    }

    fun createPlane(size: Float): Mesh {
        val half = size / 2f
        val vertices = floatArrayOf(
            // pos              normal          texcoord
            -half, 0f, -half,   0f, 1f, 0f,    0f, 0f,
             half, 0f, -half,   0f, 1f, 0f,    1f, 0f,
             half, 0f,  half,   0f, 1f, 0f,    1f, 1f,
            -half, 0f,  half,   0f, 1f, 0f,    0f, 1f,
        )
        val indices = shortArrayOf(0, 1, 2, 0, 2, 3)
        return createMeshFromData(vertices, indices)
    }

    fun createCube(size: Float): Mesh {
        val h = size / 2f
        val vertices = floatArrayOf(
            // Front
            -h,-h, h,  0f,0f,1f, 0f,0f,   h,-h, h,  0f,0f,1f, 1f,0f,
             h, h, h,  0f,0f,1f, 1f,1f,  -h, h, h,  0f,0f,1f, 0f,1f,
            // Back
             h,-h,-h,  0f,0f,-1f, 0f,0f,  -h,-h,-h,  0f,0f,-1f, 1f,0f,
            -h, h,-h,  0f,0f,-1f, 1f,1f,   h, h,-h,  0f,0f,-1f, 0f,1f,
            // Top
            -h, h, h,  0f,1f,0f, 0f,0f,   h, h, h,  0f,1f,0f, 1f,0f,
             h, h,-h,  0f,1f,0f, 1f,1f,  -h, h,-h,  0f,1f,0f, 0f,1f,
            // Bottom
            -h,-h,-h,  0f,-1f,0f, 0f,0f,   h,-h,-h,  0f,-1f,0f, 1f,0f,
             h,-h, h,  0f,-1f,0f, 1f,1f,  -h,-h, h,  0f,-1f,0f, 0f,1f,
            // Right
             h,-h, h,  1f,0f,0f, 0f,0f,   h,-h,-h,  1f,0f,0f, 1f,0f,
             h, h,-h,  1f,0f,0f, 1f,1f,   h, h, h,  1f,0f,0f, 0f,1f,
            // Left
            -h,-h,-h,  -1f,0f,0f, 0f,0f,  -h,-h, h,  -1f,0f,0f, 1f,0f,
            -h, h, h,  -1f,0f,0f, 1f,1f,  -h, h,-h,  -1f,0f,0f, 0f,1f,
        )
        val indices = ShortArray(36) { i ->
            val face = i / 6
            val idx = i % 6
            val offsets = shortArrayOf(0, 1, 2, 0, 2, 3)
            (face * 4 + offsets[idx]).toShort()
        }
        return createMeshFromData(vertices, indices)
    }

    fun createFullscreenQuad(): Mesh {
        val vertices = floatArrayOf(
            -1f, -1f,  0f, 0f,
             1f, -1f,  1f, 0f,
             1f,  1f,  1f, 1f,
            -1f,  1f,  0f, 1f,
        )
        val indices = shortArrayOf(0, 1, 2, 0, 2, 3)

        val vaoArr = IntArray(1)
        val buffers = IntArray(2)
        GLES30.glGenVertexArrays(1, vaoArr, 0)
        GLES30.glGenBuffers(2, buffers, 0)

        GLES30.glBindVertexArray(vaoArr[0])

        val vertexBuffer = ByteBuffer.allocateDirect(vertices.size * 4)
            .order(ByteOrder.nativeOrder()).asFloatBuffer().apply { put(vertices); position(0) }
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, buffers[0])
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, vertices.size * 4, vertexBuffer, GLES30.GL_STATIC_DRAW)

        val indexBuffer = ByteBuffer.allocateDirect(indices.size * 2)
            .order(ByteOrder.nativeOrder()).asShortBuffer().apply { put(indices); position(0) }
        GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, buffers[1])
        GLES30.glBufferData(GLES30.GL_ELEMENT_ARRAY_BUFFER, indices.size * 2, indexBuffer, GLES30.GL_STATIC_DRAW)

        // Position
        GLES30.glVertexAttribPointer(0, 2, GLES30.GL_FLOAT, false, 16, 0)
        GLES30.glEnableVertexAttribArray(0)
        // TexCoord
        GLES30.glVertexAttribPointer(1, 2, GLES30.GL_FLOAT, false, 16, 8)
        GLES30.glEnableVertexAttribArray(1)

        GLES30.glBindVertexArray(0)

        return Mesh(vaoArr[0], indices.size, buffers[0], buffers[1])
    }

    private fun createMeshFromData(vertices: FloatArray, indices: ShortArray): Mesh {
        val vaoArr = IntArray(1)
        val buffers = IntArray(2)
        GLES30.glGenVertexArrays(1, vaoArr, 0)
        GLES30.glGenBuffers(2, buffers, 0)

        GLES30.glBindVertexArray(vaoArr[0])

        val vertexBuffer: FloatBuffer = ByteBuffer.allocateDirect(vertices.size * 4)
            .order(ByteOrder.nativeOrder()).asFloatBuffer().apply { put(vertices); position(0) }
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, buffers[0])
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, vertices.size * 4, vertexBuffer, GLES30.GL_STATIC_DRAW)

        val indexBuffer: ShortBuffer = ByteBuffer.allocateDirect(indices.size * 2)
            .order(ByteOrder.nativeOrder()).asShortBuffer().apply { put(indices); position(0) }
        GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, buffers[1])
        GLES30.glBufferData(GLES30.GL_ELEMENT_ARRAY_BUFFER, indices.size * 2, indexBuffer, GLES30.GL_STATIC_DRAW)

        val stride = 8 * 4 // 3 pos + 3 normal + 2 texcoord
        // Position
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, stride, 0)
        GLES30.glEnableVertexAttribArray(0)
        // Normal
        GLES30.glVertexAttribPointer(1, 3, GLES30.GL_FLOAT, false, stride, 12)
        GLES30.glEnableVertexAttribArray(1)
        // TexCoord
        GLES30.glVertexAttribPointer(2, 2, GLES30.GL_FLOAT, false, stride, 24)
        GLES30.glEnableVertexAttribArray(2)

        GLES30.glBindVertexArray(0)

        return Mesh(vaoArr[0], indices.size, buffers[0], buffers[1])
    }

    fun createSkyboxCube(): Mesh {
        val vertices = floatArrayOf(
            -1f,  1f, -1f,  -1f, -1f, -1f,   1f, -1f, -1f,
             1f, -1f, -1f,   1f,  1f, -1f,  -1f,  1f, -1f,
            -1f, -1f,  1f,  -1f, -1f, -1f,  -1f,  1f, -1f,
            -1f,  1f, -1f,  -1f,  1f,  1f,  -1f, -1f,  1f,
             1f, -1f, -1f,   1f, -1f,  1f,   1f,  1f,  1f,
             1f,  1f,  1f,   1f,  1f, -1f,   1f, -1f, -1f,
            -1f, -1f,  1f,  -1f,  1f,  1f,   1f,  1f,  1f,
             1f,  1f,  1f,   1f, -1f,  1f,  -1f, -1f,  1f,
            -1f,  1f, -1f,   1f,  1f, -1f,   1f,  1f,  1f,
             1f,  1f,  1f,  -1f,  1f,  1f,  -1f,  1f, -1f,
            -1f, -1f, -1f,  -1f, -1f,  1f,   1f, -1f, -1f,
             1f, -1f, -1f,  -1f, -1f,  1f,   1f, -1f,  1f,
        )
        val indices = ShortArray(36) { it.toShort() }

        val vaoArr = IntArray(1)
        val buffers = IntArray(2)
        GLES30.glGenVertexArrays(1, vaoArr, 0)
        GLES30.glGenBuffers(2, buffers, 0)

        GLES30.glBindVertexArray(vaoArr[0])

        val vertexBuffer = ByteBuffer.allocateDirect(vertices.size * 4)
            .order(ByteOrder.nativeOrder()).asFloatBuffer().apply { put(vertices); position(0) }
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, buffers[0])
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, vertices.size * 4, vertexBuffer, GLES30.GL_STATIC_DRAW)

        val indexBuffer = ByteBuffer.allocateDirect(indices.size * 2)
            .order(ByteOrder.nativeOrder()).asShortBuffer().apply { put(indices); position(0) }
        GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, buffers[1])
        GLES30.glBufferData(GLES30.GL_ELEMENT_ARRAY_BUFFER, indices.size * 2, indexBuffer, GLES30.GL_STATIC_DRAW)

        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, 12, 0)
        GLES30.glEnableVertexAttribArray(0)

        GLES30.glBindVertexArray(0)

        return Mesh(vaoArr[0], indices.size, buffers[0], buffers[1])
    }
}
