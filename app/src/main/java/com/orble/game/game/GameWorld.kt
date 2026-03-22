package com.orble.game.game

import kotlin.random.Random

class GameWorld {
    val player = Player()
    val orbs = mutableListOf<Orb>()
    val obstacles = mutableListOf<Obstacle>()

    var score = 0
    var highScore = 0
    var isGameOver = false
    var gameTime = 0f
    var difficulty = 1f
    var combo = 0
    var comboTimer = 0f

    private var spawnTimer = 0f
    private var obstacleSpawnTimer = 0f
    private val arenaRadius = 15f

    var onOrbCollected: ((Orb) -> Unit)? = null
    var onObstacleHit: (() -> Unit)? = null
    var onScoreChanged: ((Int) -> Unit)? = null

    fun update(deltaTime: Float) {
        if (isGameOver) return

        gameTime += deltaTime
        difficulty = 1f + gameTime / 30f // Increases over time

        player.update(deltaTime)

        // Combo timer
        if (comboTimer > 0) {
            comboTimer -= deltaTime
            if (comboTimer <= 0) combo = 0
        }

        // Update orbs
        val orbIterator = orbs.iterator()
        while (orbIterator.hasNext()) {
            val orb = orbIterator.next()
            orb.update(deltaTime)

            if (player.checkCollision(orb)) {
                val points = orb.type.points * (1 + combo)
                score += points
                combo++
                comboTimer = 3f
                onOrbCollected?.invoke(orb)
                onScoreChanged?.invoke(score)
                orbIterator.remove()
                continue
            }

            // Remove if out of arena
            if (orb.distanceTo(0f, 0f) > arenaRadius + 5f) {
                orbIterator.remove()
            }
        }

        // Update obstacles
        val obsIterator = obstacles.iterator()
        while (obsIterator.hasNext()) {
            val obs = obsIterator.next()
            obs.update(deltaTime)

            if (obs.checkCollision(player.x, player.z, player.radius * player.scale)) {
                isGameOver = true
                if (score > highScore) highScore = score
                onObstacleHit?.invoke()
                return
            }

            if (obs.distanceTo(0f, 0f) > arenaRadius + 5f) {
                obsIterator.remove()
            }
        }

        // Spawn orbs
        spawnTimer += deltaTime
        val spawnInterval = (2.0f / difficulty).coerceAtLeast(0.5f)
        if (spawnTimer >= spawnInterval) {
            spawnTimer = 0f
            spawnOrb()
        }

        // Spawn obstacles
        obstacleSpawnTimer += deltaTime
        val obsInterval = (4.0f / difficulty).coerceAtLeast(1f)
        if (obstacleSpawnTimer >= obsInterval && gameTime > 5f) {
            obstacleSpawnTimer = 0f
            spawnObstacle()
        }
    }

    private fun spawnOrb() {
        val type = when {
            Random.nextFloat() < 0.05f -> OrbType.GOLD
            Random.nextFloat() < 0.15f -> OrbType.PURPLE
            Random.nextFloat() < 0.35f -> OrbType.ORANGE
            else -> OrbType.CYAN
        }

        val orb = Orb(type)
        val angle = Random.nextFloat() * Math.PI.toFloat() * 2f
        val dist = 8f + Random.nextFloat() * 5f
        orb.x = kotlin.math.cos(angle) * dist
        orb.z = kotlin.math.sin(angle) * dist
        orb.y = 1f

        // Random target within arena
        val targetAngle = Random.nextFloat() * Math.PI.toFloat() * 2f
        val targetDist = Random.nextFloat() * arenaRadius * 0.7f
        orb.targetX = kotlin.math.cos(targetAngle) * targetDist
        orb.targetZ = kotlin.math.sin(targetAngle) * targetDist

        orbs.add(orb)
    }

    private fun spawnObstacle() {
        val obs = Obstacle()
        val angle = Random.nextFloat() * Math.PI.toFloat() * 2f
        val dist = arenaRadius
        obs.x = kotlin.math.cos(angle) * dist
        obs.z = kotlin.math.sin(angle) * dist
        obs.y = 0.5f

        // Move toward center area
        val targetAngle = angle + Math.PI.toFloat() + (Random.nextFloat() - 0.5f) * 1f
        obs.vx = kotlin.math.cos(targetAngle) * obs.speed * difficulty
        obs.vz = kotlin.math.sin(targetAngle) * obs.speed * difficulty

        obstacles.add(obs)
    }

    fun reset() {
        player.reset()
        orbs.clear()
        obstacles.clear()
        score = 0
        isGameOver = false
        gameTime = 0f
        difficulty = 1f
        combo = 0
        comboTimer = 0f
        spawnTimer = 0f
        obstacleSpawnTimer = 0f
    }
}

class Obstacle {
    var x = 0f
    var y = 0.5f
    var z = 0f
    var vx = 0f
    var vz = 0f
    val speed = 4f
    val radius = 0.7f
    var rotationAngle = 0f

    val albedo = floatArrayOf(0.8f, 0.1f, 0.1f)
    val emissive = floatArrayOf(1.0f, 0.1f, 0.05f)

    fun update(deltaTime: Float) {
        x += vx * deltaTime
        z += vz * deltaTime
        y = 0.5f + kotlin.math.sin(System.nanoTime() / 150000000.0).toFloat() * 0.15f
        rotationAngle += deltaTime * 120f
    }

    fun checkCollision(px: Float, pz: Float, pRadius: Float): Boolean {
        val dx = x - px
        val dz = z - pz
        return kotlin.math.sqrt(dx * dx + dz * dz) < (radius + pRadius)
    }

    fun distanceTo(px: Float, pz: Float): Float {
        val dx = x - px
        val dz = z - pz
        return kotlin.math.sqrt(dx * dx + dz * dz)
    }
}
