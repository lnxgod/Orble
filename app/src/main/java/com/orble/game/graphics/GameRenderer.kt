package com.orble.game.graphics

import android.content.Context
import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.orble.game.engine.*
import com.orble.game.game.GameWorld
import com.orble.game.game.Orb
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

class GameRenderer(private val context: Context, private val gameWorld: GameWorld) :
    GLSurfaceView.Renderer {

    private lateinit var pbrShader: ShaderProgram
    private lateinit var particleShader: ShaderProgram
    private lateinit var skyboxShader: ShaderProgram
    private lateinit var bloomExtractShader: ShaderProgram
    private lateinit var blurShader: ShaderProgram
    private lateinit var compositeShader: ShaderProgram
    private lateinit var trailShader: ShaderProgram

    private lateinit var sphereMesh: Mesh
    private lateinit var planeMesh: Mesh
    private lateinit var cubeMesh: Mesh
    private lateinit var skyboxMesh: Mesh
    private lateinit var fullscreenQuad: Mesh

    private lateinit var camera: Camera
    private lateinit var particleSystem: ParticleSystem

    private var sceneFBO: FrameBuffer? = null
    private var bloomFBO1: FrameBuffer? = null
    private var bloomFBO2: FrameBuffer? = null

    private var screenWidth = 1
    private var screenHeight = 1
    private var startTime = System.nanoTime()
    private var lastFrameTime = System.nanoTime()

    private val modelMatrix = FloatArray(16)
    private val normalMatrix = FloatArray(9)
    private val lightSpaceMatrix = FloatArray(16)
    private val tempMatrix = FloatArray(16)

    // Dummy shadow map
    private var dummyShadowMap = 0

    var onFrameCallback: ((Float) -> Unit)? = null

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES30.glClearColor(0.01f, 0.01f, 0.03f, 1.0f)
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        GLES30.glEnable(GLES30.GL_CULL_FACE)
        GLES30.glCullFace(GLES30.GL_BACK)

        // Load shaders
        pbrShader = ShaderProgram(context, "shaders/pbr_vertex.glsl", "shaders/pbr_fragment.glsl")
        particleShader = ShaderProgram(context, "shaders/particle_vertex.glsl", "shaders/particle_fragment.glsl")
        skyboxShader = ShaderProgram(context, "shaders/skybox_vertex.glsl", "shaders/skybox_fragment.glsl")
        bloomExtractShader = ShaderProgram(context, "shaders/postprocess_vertex.glsl", "shaders/bloom_extract_fragment.glsl")
        blurShader = ShaderProgram(context, "shaders/postprocess_vertex.glsl", "shaders/blur_fragment.glsl")
        compositeShader = ShaderProgram(context, "shaders/postprocess_vertex.glsl", "shaders/composite_fragment.glsl")
        trailShader = ShaderProgram(context, "shaders/trail_vertex.glsl", "shaders/trail_fragment.glsl")

        // Create meshes
        sphereMesh = MeshGenerator.createSphere(1f, 32, 32)
        planeMesh = MeshGenerator.createPlane(40f)
        cubeMesh = MeshGenerator.createCube(1f)
        skyboxMesh = MeshGenerator.createSkyboxCube()
        fullscreenQuad = MeshGenerator.createFullscreenQuad()

        // Camera
        camera = Camera()

        // Particles
        particleSystem = ParticleSystem(500)

        // Create dummy shadow map (white texture)
        val texArr = IntArray(1)
        GLES30.glGenTextures(1, texArr, 0)
        dummyShadowMap = texArr[0]
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, dummyShadowMap)
        val whitePixel = java.nio.ByteBuffer.allocateDirect(4).apply {
            put(0xFF.toByte()); put(0xFF.toByte()); put(0xFF.toByte()); put(0xFF.toByte()); position(0)
        }
        GLES30.glTexImage2D(GLES30.GL_TEXTURE_2D, 0, GLES30.GL_RGBA, 1, 1, 0, GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, whitePixel)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_NEAREST)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_NEAREST)

        // Light space matrix (for shadow direction reference)
        val lightView = FloatArray(16)
        val lightProj = FloatArray(16)
        Matrix.setLookAtM(lightView, 0, 5f, 10f, 5f, 0f, 0f, 0f, 0f, 1f, 0f)
        Matrix.orthoM(lightProj, 0, -20f, 20f, -20f, 20f, 0.1f, 50f)
        Matrix.multiplyMM(lightSpaceMatrix, 0, lightProj, 0, lightView, 0)

        // Set up orb collection callback for particles
        gameWorld.onOrbCollected = { orb ->
            particleSystem.emit(
                orb.x, orb.y, orb.z,
                count = 20,
                color = floatArrayOf(orb.type.emissive[0], orb.type.emissive[1], orb.type.emissive[2], 1f),
                speed = 5f,
                size = 20f,
                lifetime = 1.2f
            )
        }

        gameWorld.onObstacleHit = {
            particleSystem.emit(
                gameWorld.player.x, gameWorld.player.y, gameWorld.player.z,
                count = 50,
                color = floatArrayOf(1f, 0.2f, 0.1f, 1f),
                speed = 8f,
                size = 25f,
                lifetime = 2f
            )
        }

        startTime = System.nanoTime()
        lastFrameTime = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        screenWidth = width
        screenHeight = height
        GLES30.glViewport(0, 0, width, height)
        camera.setAspectRatio(width, height)

        // Recreate FBOs
        sceneFBO?.delete()
        bloomFBO1?.delete()
        bloomFBO2?.delete()

        sceneFBO = FrameBuffer(width, height, true)
        bloomFBO1 = FrameBuffer(width / 2, height / 2, false)
        bloomFBO2 = FrameBuffer(width / 2, height / 2, false)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val deltaTime = ((now - lastFrameTime) / 1_000_000_000.0f).coerceAtMost(0.05f)
        lastFrameTime = now
        val time = (now - startTime) / 1_000_000_000.0f

        // Update game
        onFrameCallback?.invoke(deltaTime)
        particleSystem.update(deltaTime)

        // Update camera to follow player
        camera.updateOrbit(
            gameWorld.player.x,
            gameWorld.player.y,
            gameWorld.player.z,
            deltaTime
        )

        // === Pass 1: Render scene to FBO ===
        sceneFBO?.bind()
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)

        // Draw skybox
        renderSkybox(time)

        // Draw arena floor
        renderArenaFloor(time)

        // Draw player
        renderPlayer(time)

        // Draw orbs
        for (orb in gameWorld.orbs) {
            renderOrb(orb, time)
        }

        // Draw obstacles
        for (obs in gameWorld.obstacles) {
            renderObstacle(obs, time)
        }

        // Draw particles
        particleShader.use()
        particleShader.setMat4("uViewMatrix", camera.viewMatrix)
        particleShader.setMat4("uProjectionMatrix", camera.projectionMatrix)
        particleSystem.draw()

        // Draw trail
        renderTrail()

        sceneFBO?.unbind()

        // === Pass 2: Bloom extract ===
        bloomFBO1?.bind()
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT)
        bloomExtractShader.use()
        sceneFBO?.bindTexture(0)
        bloomExtractShader.setInt("uSceneTexture", 0)
        bloomExtractShader.setFloat("uThreshold", 0.8f)
        fullscreenQuad.draw()
        bloomFBO1?.unbind()

        // === Pass 3: Gaussian blur (ping-pong) ===
        for (i in 0 until 4) {
            // Horizontal
            bloomFBO2?.bind()
            GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT)
            blurShader.use()
            bloomFBO1?.bindTexture(0)
            blurShader.setInt("uImage", 0)
            blurShader.setBool("uHorizontal", true)
            blurShader.setFloat("uTexelSize", 1f / (screenWidth / 2f))
            fullscreenQuad.draw()
            bloomFBO2?.unbind()

            // Vertical
            bloomFBO1?.bind()
            GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT)
            blurShader.use()
            bloomFBO2?.bindTexture(0)
            blurShader.setInt("uImage", 0)
            blurShader.setBool("uHorizontal", false)
            blurShader.setFloat("uTexelSize", 1f / (screenHeight / 2f))
            fullscreenQuad.draw()
            bloomFBO1?.unbind()
        }

        // === Pass 4: Composite ===
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
        GLES30.glViewport(0, 0, screenWidth, screenHeight)
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT)

        compositeShader.use()
        sceneFBO?.bindTexture(0)
        compositeShader.setInt("uSceneTexture", 0)
        bloomFBO1?.bindTexture(1)
        compositeShader.setInt("uBloomTexture", 1)
        compositeShader.setFloat("uBloomIntensity", 0.6f)
        compositeShader.setFloat("uExposure", 1.2f)
        compositeShader.setFloat("uVignetteIntensity", 0.3f)
        fullscreenQuad.draw()
    }

    private fun renderSkybox(time: Float) {
        GLES30.glDepthFunc(GLES30.GL_LEQUAL)
        GLES30.glCullFace(GLES30.GL_FRONT)
        skyboxShader.use()
        skyboxShader.setMat4("uViewMatrix", camera.viewMatrix)
        skyboxShader.setMat4("uProjectionMatrix", camera.projectionMatrix)
        skyboxShader.setFloat("uTime", time)
        skyboxMesh.draw()
        GLES30.glCullFace(GLES30.GL_BACK)
        GLES30.glDepthFunc(GLES30.GL_LESS)
    }

    private fun setupPBRShader(time: Float) {
        pbrShader.use()
        pbrShader.setMat4("uViewMatrix", camera.viewMatrix)
        pbrShader.setMat4("uProjectionMatrix", camera.projectionMatrix)
        pbrShader.setVec3("uCameraPos", camera.position[0], camera.position[1], camera.position[2])
        pbrShader.setMat4("uLightSpaceMatrix", lightSpaceMatrix)
        pbrShader.setFloat("uTime", time)

        // Shadow map (dummy)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, dummyShadowMap)
        pbrShader.setInt("uShadowMap", 0)
        pbrShader.setFloat("uShadowBias", 0.005f)

        // Lights
        pbrShader.setInt("uNumLights", 3)

        // Main light (warm)
        pbrShader.setVec3("uLightPositions[0]", 5f, 10f, 5f)
        pbrShader.setVec3("uLightColors[0]", 1f, 0.95f, 0.9f)
        pbrShader.setFloat("uLightIntensities[0]", 80f)

        // Fill light (cool)
        pbrShader.setVec3("uLightPositions[1]", -8f, 6f, -3f)
        pbrShader.setVec3("uLightColors[1]", 0.4f, 0.5f, 1.0f)
        pbrShader.setFloat("uLightIntensities[1]", 40f)

        // Rim light
        pbrShader.setVec3("uLightPositions[2]", 0f, 3f, -10f)
        pbrShader.setVec3("uLightColors[2]", 0.8f, 0.4f, 1.0f)
        pbrShader.setFloat("uLightIntensities[2]", 30f)

        // Ambient
        pbrShader.setVec3("uAmbientColor", 0.05f, 0.05f, 0.1f)
        pbrShader.setFloat("uAmbientIntensity", 1f)
    }

    private fun setModelMatrix(x: Float, y: Float, z: Float, scaleVal: Float, rotY: Float = 0f) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        if (rotY != 0f) Matrix.rotateM(modelMatrix, 0, rotY, 0f, 1f, 0f)
        Matrix.scaleM(modelMatrix, 0, scaleVal, scaleVal, scaleVal)
        pbrShader.setMat4("uModelMatrix", modelMatrix)

        // Normal matrix (upper-left 3x3 of inverse transpose of model matrix)
        val invModel = FloatArray(16)
        Matrix.invertM(invModel, 0, modelMatrix, 0)
        normalMatrix[0] = invModel[0]; normalMatrix[1] = invModel[4]; normalMatrix[2] = invModel[8]
        normalMatrix[3] = invModel[1]; normalMatrix[4] = invModel[5]; normalMatrix[5] = invModel[9]
        normalMatrix[6] = invModel[2]; normalMatrix[7] = invModel[6]; normalMatrix[8] = invModel[10]
        pbrShader.setMat3("uNormalMatrix", normalMatrix)
    }

    private fun renderArenaFloor(time: Float) {
        setupPBRShader(time)
        setModelMatrix(0f, -0.5f, 0f, 1f)
        pbrShader.setVec3("uAlbedo", 0.05f, 0.05f, 0.08f)
        pbrShader.setFloat("uMetallic", 0.9f)
        pbrShader.setFloat("uRoughness", 0.3f)
        pbrShader.setFloat("uAO", 1f)
        pbrShader.setVec3("uEmissive", 0.0f, 0.1f, 0.15f)
        pbrShader.setFloat("uEmissiveIntensity", 0.3f)
        pbrShader.setFloat("uFresnelPower", 3f)
        pbrShader.setVec3("uFresnelColor", 0.1f, 0.3f, 0.5f)
        planeMesh.draw()
    }

    private fun renderPlayer(time: Float) {
        val p = gameWorld.player
        setupPBRShader(time)
        setModelMatrix(p.x, p.y, p.z, p.radius * p.scale)
        pbrShader.setVec3("uAlbedo", p.albedo[0], p.albedo[1], p.albedo[2])
        pbrShader.setFloat("uMetallic", p.metallic)
        pbrShader.setFloat("uRoughness", p.roughness)
        pbrShader.setFloat("uAO", 1f)
        pbrShader.setVec3("uEmissive", p.emissive[0], p.emissive[1], p.emissive[2])
        pbrShader.setFloat("uEmissiveIntensity", p.emissiveIntensity)
        pbrShader.setFloat("uFresnelPower", 4f)
        pbrShader.setVec3("uFresnelColor", p.fresnelColor[0], p.fresnelColor[1], p.fresnelColor[2])
        sphereMesh.draw()
    }

    private fun renderOrb(orb: Orb, time: Float) {
        setupPBRShader(time)
        setModelMatrix(orb.x, orb.y, orb.z, orb.type.radius, orb.spinAngle)
        pbrShader.setVec3("uAlbedo", orb.type.albedo[0], orb.type.albedo[1], orb.type.albedo[2])
        pbrShader.setFloat("uMetallic", orb.type.metallic)
        pbrShader.setFloat("uRoughness", orb.type.roughness)
        pbrShader.setFloat("uAO", 1f)
        pbrShader.setVec3("uEmissive", orb.type.emissive[0], orb.type.emissive[1], orb.type.emissive[2])
        pbrShader.setFloat("uEmissiveIntensity", orb.type.emissiveIntensity)
        pbrShader.setFloat("uFresnelPower", 3f)
        pbrShader.setVec3("uFresnelColor", orb.type.fresnelColor[0], orb.type.fresnelColor[1], orb.type.fresnelColor[2])
        sphereMesh.draw()
    }

    private fun renderObstacle(obs: com.orble.game.game.Obstacle, time: Float) {
        setupPBRShader(time)
        setModelMatrix(obs.x, obs.y, obs.z, obs.radius, obs.rotationAngle)
        pbrShader.setVec3("uAlbedo", obs.albedo[0], obs.albedo[1], obs.albedo[2])
        pbrShader.setFloat("uMetallic", 0.5f)
        pbrShader.setFloat("uRoughness", 0.4f)
        pbrShader.setFloat("uAO", 1f)
        pbrShader.setVec3("uEmissive", obs.emissive[0], obs.emissive[1], obs.emissive[2])
        pbrShader.setFloat("uEmissiveIntensity", 2f)
        pbrShader.setFloat("uFresnelPower", 2f)
        pbrShader.setVec3("uFresnelColor", 1f, 0.3f, 0.1f)
        cubeMesh.draw()
    }

    private fun renderTrail() {
        val trail = gameWorld.player.trailPositions
        if (trail.size < 2) return

        trailShader.use()
        trailShader.setMat4("uViewMatrix", camera.viewMatrix)
        trailShader.setMat4("uProjectionMatrix", camera.projectionMatrix)
        trailShader.setVec3("uColor", 0.3f, 0.6f, 1.0f)

        // Build trail vertex data
        val vertexData = FloatArray(trail.size * 4) // x, y, z, alpha
        trail.forEachIndexed { i, pos ->
            val alpha = i.toFloat() / trail.size
            vertexData[i * 4] = pos[0]
            vertexData[i * 4 + 1] = pos[1]
            vertexData[i * 4 + 2] = pos[2]
            vertexData[i * 4 + 3] = alpha
        }

        val buffer = java.nio.ByteBuffer.allocateDirect(vertexData.size * 4)
            .order(java.nio.ByteOrder.nativeOrder()).asFloatBuffer()
        buffer.put(vertexData)
        buffer.position(0)

        val vaoArr = IntArray(1)
        val vboArr = IntArray(1)
        GLES30.glGenVertexArrays(1, vaoArr, 0)
        GLES30.glGenBuffers(1, vboArr, 0)

        GLES30.glBindVertexArray(vaoArr[0])
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vboArr[0])
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, vertexData.size * 4, buffer, GLES30.GL_DYNAMIC_DRAW)

        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, 16, 0)
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(1, 1, GLES30.GL_FLOAT, false, 16, 12)
        GLES30.glEnableVertexAttribArray(1)

        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE)
        GLES30.glLineWidth(3f)
        GLES30.glDrawArrays(GLES30.GL_LINE_STRIP, 0, trail.size)
        GLES30.glDisable(GLES30.GL_BLEND)

        GLES30.glBindVertexArray(0)
        GLES30.glDeleteVertexArrays(1, vaoArr, 0)
        GLES30.glDeleteBuffers(1, vboArr, 0)
    }
}
