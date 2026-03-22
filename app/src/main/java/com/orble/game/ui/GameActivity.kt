package com.orble.game.ui

import android.content.Context
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.orble.game.R
import com.orble.game.game.GameWorld
import com.orble.game.graphics.GameSurfaceView

class GameActivity : AppCompatActivity() {

    private lateinit var gameWorld: GameWorld
    private lateinit var gameSurfaceView: GameSurfaceView
    private lateinit var scoreText: TextView
    private lateinit var comboText: TextView
    private lateinit var gameOverLayout: LinearLayout
    private lateinit var finalScoreText: TextView
    private lateinit var highScoreText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            or View.SYSTEM_UI_FLAG_FULLSCREEN
            or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
            or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        )

        setContentView(R.layout.activity_game)

        // Load high score
        val prefs = getSharedPreferences("orble_prefs", Context.MODE_PRIVATE)

        gameWorld = GameWorld()
        gameWorld.highScore = prefs.getInt("high_score", 0)

        gameSurfaceView = GameSurfaceView(this, gameWorld)

        val gameContainer = findViewById<FrameLayout>(R.id.gameContainer)
        gameContainer.addView(gameSurfaceView, 0)

        scoreText = findViewById(R.id.scoreText)
        comboText = findViewById(R.id.comboText)
        gameOverLayout = findViewById(R.id.gameOverLayout)
        finalScoreText = findViewById(R.id.finalScoreText)
        highScoreText = findViewById(R.id.highScoreText)

        val retryButton = findViewById<Button>(R.id.retryButton)
        val menuButton = findViewById<Button>(R.id.menuButton)

        gameWorld.onScoreChanged = { score ->
            runOnUiThread {
                scoreText.text = score.toString()
                if (gameWorld.combo > 1) {
                    comboText.text = "x${gameWorld.combo} COMBO!"
                    comboText.visibility = View.VISIBLE
                    comboText.alpha = 1f
                    comboText.animate().alpha(0f).setDuration(2000).start()
                }
            }
        }

        gameWorld.onObstacleHit = {
            runOnUiThread {
                gameOverLayout.visibility = View.VISIBLE
                gameOverLayout.alpha = 0f
                gameOverLayout.animate().alpha(1f).setDuration(500).start()
                finalScoreText.text = "SCORE: ${gameWorld.score}"
                highScoreText.text = "BEST: ${gameWorld.highScore}"

                // Save high score
                prefs.edit().putInt("high_score", gameWorld.highScore).apply()
            }
        }

        retryButton.setOnClickListener {
            gameOverLayout.visibility = View.GONE
            gameWorld.reset()
            scoreText.text = "0"
        }

        menuButton.setOnClickListener {
            finish()
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }
    }

    override fun onResume() {
        super.onResume()
        gameSurfaceView.onResume()
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            or View.SYSTEM_UI_FLAG_FULLSCREEN
            or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
        )
    }

    override fun onPause() {
        super.onPause()
        gameSurfaceView.onPause()
    }
}
