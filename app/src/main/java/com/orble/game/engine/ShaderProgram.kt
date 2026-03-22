package com.orble.game.engine

import android.content.Context
import android.opengl.GLES30
import android.util.Log

class ShaderProgram(context: Context, vertexAsset: String, fragmentAsset: String) {

    val programId: Int

    init {
        val vertexSource = context.assets.open(vertexAsset).bufferedReader().readText()
        val fragmentSource = context.assets.open(fragmentAsset).bufferedReader().readText()

        val vertexShader = compileShader(GLES30.GL_VERTEX_SHADER, vertexSource)
        val fragmentShader = compileShader(GLES30.GL_FRAGMENT_SHADER, fragmentSource)

        programId = GLES30.glCreateProgram()
        GLES30.glAttachShader(programId, vertexShader)
        GLES30.glAttachShader(programId, fragmentShader)
        GLES30.glLinkProgram(programId)

        val linkStatus = IntArray(1)
        GLES30.glGetProgramiv(programId, GLES30.GL_LINK_STATUS, linkStatus, 0)
        if (linkStatus[0] == 0) {
            val log = GLES30.glGetProgramInfoLog(programId)
            Log.e(TAG, "Program link failed: $log")
            GLES30.glDeleteProgram(programId)
        }

        GLES30.glDeleteShader(vertexShader)
        GLES30.glDeleteShader(fragmentShader)
    }

    fun use() {
        GLES30.glUseProgram(programId)
    }

    fun getUniformLocation(name: String): Int =
        GLES30.glGetUniformLocation(programId, name)

    fun setFloat(name: String, value: Float) {
        GLES30.glUniform1f(getUniformLocation(name), value)
    }

    fun setInt(name: String, value: Int) {
        GLES30.glUniform1i(getUniformLocation(name), value)
    }

    fun setVec3(name: String, x: Float, y: Float, z: Float) {
        GLES30.glUniform3f(getUniformLocation(name), x, y, z)
    }

    fun setMat4(name: String, matrix: FloatArray) {
        GLES30.glUniformMatrix4fv(getUniformLocation(name), 1, false, matrix, 0)
    }

    fun setMat3(name: String, matrix: FloatArray) {
        GLES30.glUniformMatrix3fv(getUniformLocation(name), 1, false, matrix, 0)
    }

    fun setBool(name: String, value: Boolean) {
        GLES30.glUniform1i(getUniformLocation(name), if (value) 1 else 0)
    }

    fun delete() {
        GLES30.glDeleteProgram(programId)
    }

    private fun compileShader(type: Int, source: String): Int {
        val shader = GLES30.glCreateShader(type)
        GLES30.glShaderSource(shader, source)
        GLES30.glCompileShader(shader)

        val compileStatus = IntArray(1)
        GLES30.glGetShaderiv(shader, GLES30.GL_COMPILE_STATUS, compileStatus, 0)
        if (compileStatus[0] == 0) {
            val log = GLES30.glGetShaderInfoLog(shader)
            val typeName = if (type == GLES30.GL_VERTEX_SHADER) "vertex" else "fragment"
            Log.e(TAG, "$typeName shader compile failed: $log")
            GLES30.glDeleteShader(shader)
            return 0
        }
        return shader
    }

    companion object {
        private const val TAG = "ShaderProgram"
    }
}
