package com.orble.game.graphics

import android.content.Context
import android.opengl.GLSurfaceView
import android.view.MotionEvent
import com.orble.game.game.GameWorld

class GameSurfaceView(context: Context, private val gameWorld: GameWorld) : GLSurfaceView(context) {

    val renderer: GameRenderer

    init {
        setEGLContextClientVersion(3)
        setEGLConfigChooser(8, 8, 8, 8, 24, 8)

        renderer = GameRenderer(context, gameWorld)
        setRenderer(renderer)
        renderMode = RENDERMODE_CONTINUOUSLY

        renderer.onFrameCallback = { deltaTime ->
            gameWorld.update(deltaTime)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                // Map screen touch to world coordinates
                val normalizedX = (event.x / width) * 2f - 1f
                val normalizedY = (event.y / height) * 2f - 1f

                // Simple projection: map screen coords to world XZ plane
                val worldX = normalizedX * 15f
                val worldZ = normalizedY * 15f

                gameWorld.player.targetX = gameWorld.player.x + (worldX - 0f) * 0.3f
                gameWorld.player.targetZ = gameWorld.player.z + (worldZ - 0f) * 0.3f

                // Clamp to arena
                val dist = kotlin.math.sqrt(
                    gameWorld.player.targetX * gameWorld.player.targetX +
                    gameWorld.player.targetZ * gameWorld.player.targetZ
                )
                if (dist > 14f) {
                    gameWorld.player.targetX *= 14f / dist
                    gameWorld.player.targetZ *= 14f / dist
                }
            }
        }
        return true
    }
}
