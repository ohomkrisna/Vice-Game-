package com.example.game

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

class GameRenderer(
    private val engine: GameEngine,
) : GLSurfaceView.Renderer {
    private lateinit var worldShader: ShaderProgram
    private lateinit var skyShader: ShaderProgram
    private lateinit var flatShader: ShaderProgram
    private val textures = TexturePack()

    // Base & architectural meshes
    private lateinit var cubeMesh: Mesh
    private lateinit var groundQuad: Mesh
    private lateinit var oceanMesh: Mesh
    private lateinit var skyDome: Mesh
    private lateinit var wheelMesh: Mesh
    private lateinit var rimMesh: Mesh
    private lateinit var palmTrunk: Mesh
    private lateinit var palmLeaves: Mesh
    private lateinit var umbrellaMesh: Mesh
    private lateinit var rampMesh: Mesh
    private lateinit var beaconMesh: Mesh
    private lateinit var shadowDisc: Mesh
    private lateinit var ferrisRim: Mesh
    private lateinit var yachtHull: Mesh
    private lateinit var sphereMesh: Mesh
    private lateinit var roofMesh: Mesh
    private lateinit var seagullMesh: Mesh

    // Smooth organic realistic human meshes (zero blocky cubes!)
    private lateinit var humanHeadMesh: Mesh
    private lateinit var humanTorsoMesh: Mesh
    private lateinit var humanThighMesh: Mesh
    private lateinit var humanCalfMesh: Mesh
    private lateinit var humanUpperArmMesh: Mesh
    private lateinit var humanForearmMesh: Mesh
    private lateinit var humanShoeMesh: Mesh
    private lateinit var humanHairShort: Mesh
    private lateinit var humanHairLong: Mesh
    private lateinit var humanHairCap: Mesh
    private lateinit var weaponMesh: Mesh

    private val carChassisMeshes = HashMap<VehicleModel, Mesh>()
    private val carCabinMeshes = HashMap<VehicleModel, Mesh>()

    // Pre-allocated matrices
    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val childMatrix = FloatArray(16)
    private val childMatrix2 = FloatArray(16)
    private val jointMatrix = FloatArray(16)

    // Pre-computed rain streaks (52 crisp high-speed streaks for silky FPS)
    private val rainDrops = FloatArray(52 * 3)

    // Uniform handles
    private var wPos = 0; private var wNorm = 0; private var wUv = 0
    private var wMvp = 0; private var wModel = 0; private var wUvScale = 0; private var wUvOffset = 0
    private var wWaveAmp = 0; private var wTime = 0; private var wTex = 0; private var wUseTex = 0
    private var wBaseColor = 0; private var wEmission = 0; private var wSpecular = 0; private var wShininess = 0
    private var wNightFactor = 0; private var wWindowGlow = 0; private var wRimPower = 0
    private var wWetness = 0; private var wWetReflective = 0; private var wLightning = 0
    private var wCamPos = 0; private var wSunDir = 0; private var wSunColor = 0
    private var wAmbSky = 0; private var wAmbGround = 0; private var wFogColor = 0; private var wFogDensity = 0

    private var sPos = 0; private var sMvp = 0; private var sZenith = 0; private var sHorizon = 0
    private var sSunDir = 0; private var sSunDisc = 0; private var sTime = 0; private var sNight = 0
    private var sStorm = 0; private var sLightning = 0

    private var fPos = 0; private var fMvp = 0; private var fColor = 0

    // Frame culling & state caching
    private var camFwdX = 0f
    private var camFwdZ = 1f
    private var lastBoundTex = -1
    private var lastUseTex = -1
    private var lastFov = -1f
    private var smoothFovBoost = 0f

    private var lastFrameNs = System.nanoTime()
    private var aspect = 16f / 9f

    init {
        val rnd = Random(314)
        for (i in 0 until 52) {
            rainDrops[i * 3] = (rnd.nextFloat() - 0.5f) * 32f
            rainDrops[i * 3 + 1] = rnd.nextFloat() * 20f
            rainDrops[i * 3 + 2] = (rnd.nextFloat() - 0.5f) * 32f
        }
    }

    private fun isVisible(x: Float, z: Float, radius: Float, maxDistSq: Float): Boolean {
        val dx = x - engine.camX
        val dz = z - engine.camZ
        val dSq = dx * dx + dz * dz
        if (dSq > maxDistSq) return false
        val dot = dx * camFwdX + dz * camFwdZ
        return dot > -radius - 6f
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)

        worldShader = ShaderProgram(Shaders.WORLD_VERT, Shaders.WORLD_FRAG, "WorldShader")
        skyShader = ShaderProgram(Shaders.SKY_VERT, Shaders.SKY_FRAG, "SkyShader")
        flatShader = ShaderProgram(Shaders.FLAT_VERT, Shaders.FLAT_FRAG, "FlatShader")
        cacheHandles()

        textures.initAll()
        cubeMesh = MeshBuilder.unitCube()
        groundQuad = MeshBuilder.unitGroundQuad()
        oceanMesh = MeshBuilder.subdividedOcean(1200f, segs = 24)
        skyDome = MeshBuilder.skyDome(820f, rings = 10, sectors = 20)
        wheelMesh = MeshBuilder.wheelMesh()
        rimMesh = MeshBuilder.rimMesh()
        palmTrunk = MeshBuilder.palmTrunkMesh()
        palmLeaves = MeshBuilder.palmLeavesMesh()
        umbrellaMesh = MeshBuilder.umbrellaMesh()
        rampMesh = MeshBuilder.wedgeRampMesh()
        beaconMesh = MeshBuilder.beaconColumnMesh()
        shadowDisc = MeshBuilder.flatShadowDisc()
        ferrisRim = MeshBuilder.ferrisRimMesh(CityWorld.FERRIS_RADIUS)
        yachtHull = MeshBuilder.yachtHullMesh()
        sphereMesh = MeshBuilder.smoothSphere()
        roofMesh = MeshBuilder.pitchedRoofMesh()
        seagullMesh = MeshBuilder.seagullWingMesh()

        // Smooth organic character parts
        humanHeadMesh = MeshBuilder.humanHead()
        humanTorsoMesh = MeshBuilder.humanTorso()
        humanThighMesh = MeshBuilder.humanLimb(0.41f, 0.088f, 0.068f)
        humanCalfMesh = MeshBuilder.humanLimb(0.40f, 0.068f, 0.052f)
        humanUpperArmMesh = MeshBuilder.humanLimb(0.28f, 0.064f, 0.052f)
        humanForearmMesh = MeshBuilder.humanLimb(0.26f, 0.050f, 0.042f)
        humanShoeMesh = MeshBuilder.humanShoe()
        humanHairShort = MeshBuilder.humanHairCap(0)
        humanHairLong = MeshBuilder.humanHairCap(1)
        humanHairCap = MeshBuilder.humanHairCap(2)
        weaponMesh = MeshBuilder.weaponMesh()

        for (m in VehicleModel.entries) {
            carChassisMeshes[m] = MeshBuilder.carChassisMesh(m)
            carCabinMeshes[m] = MeshBuilder.carCabinMesh(m)
        }
        lastFrameNs = System.nanoTime()
    }

    private fun cacheHandles() {
        wPos = worldShader.attr("aPos"); wNorm = worldShader.attr("aNormal"); wUv = worldShader.attr("aTexCoord")
        wMvp = worldShader.uni("uMVP"); wModel = worldShader.uni("uModel")
        wUvScale = worldShader.uni("uUvScale"); wUvOffset = worldShader.uni("uUvOffset")
        wWaveAmp = worldShader.uni("uWaveAmp"); wTime = worldShader.uni("uTime")
        wTex = worldShader.uni("uTex"); wUseTex = worldShader.uni("uUseTex")
        wBaseColor = worldShader.uni("uBaseColor"); wEmission = worldShader.uni("uEmission")
        wSpecular = worldShader.uni("uSpecular"); wShininess = worldShader.uni("uShininess")
        wNightFactor = worldShader.uni("uNightFactor"); wWindowGlow = worldShader.uni("uWindowGlow")
        wRimPower = worldShader.uni("uRimPower")
        wWetness = worldShader.uni("uWetness"); wWetReflective = worldShader.uni("uWetReflective")
        wLightning = worldShader.uni("uLightning")
        wCamPos = worldShader.uni("uCameraPos"); wSunDir = worldShader.uni("uSunDir")
        wSunColor = worldShader.uni("uSunColor"); wAmbSky = worldShader.uni("uAmbientSky")
        wAmbGround = worldShader.uni("uAmbientGround"); wFogColor = worldShader.uni("uFogColor")
        wFogDensity = worldShader.uni("uFogDensity")

        sPos = skyShader.attr("aPos"); sMvp = skyShader.uni("uMVP")
        sZenith = skyShader.uni("uZenithColor"); sHorizon = skyShader.uni("uHorizonColor")
        sSunDir = skyShader.uni("uSunDir"); sSunDisc = skyShader.uni("uSunDiscColor")
        sTime = skyShader.uni("uTime"); sNight = skyShader.uni("uNightFactor")
        sStorm = skyShader.uni("uStormFactor"); sLightning = skyShader.uni("uLightning")

        fPos = flatShader.attr("aPos"); fMvp = flatShader.uni("uMVP"); fColor = flatShader.uni("uColor")
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        aspect = width.toFloat() / height.coerceAtLeast(1).toFloat()
        Matrix.perspectiveM(projMatrix, 0, 56f, aspect, 1.0f, 1050f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastFrameNs) / 1_000_000_000.0f).coerceIn(0.001f, 0.05f)
        lastFrameNs = now

        engine.step(dt)

        val tod = engine.timeOfDay
        val wx = engine.weather
        val targetBoost = (if (engine.activeVehicle?.nosActive == true) 10f else 0f) +
            (if (engine.activeVehicle == null && engine.playerSpeed > 12f) 5.5f else 0f) +
            (if (engine.slowMoActive) -5f else 0f)
        smoothFovBoost += (targetBoost - smoothFovBoost) * (dt * 7f).coerceAtMost(1f)
        val curFov = 56f + smoothFovBoost
        if (kotlin.math.abs(curFov - lastFov) > 0.05f) {
            lastFov = curFov
            Matrix.perspectiveM(projMatrix, 0, curFov, aspect, 1.0f, 1050f)
        }

        val lx = engine.camLookX - engine.camX
        val lz = engine.camLookZ - engine.camZ
        val lLen = hypot(lx, lz).coerceAtLeast(0.001f)
        camFwdX = lx / lLen
        camFwdZ = lz / lLen

        Matrix.setLookAtM(
            viewMatrix, 0,
            engine.camX, engine.camY, engine.camZ,
            engine.camLookX, engine.camLookY, engine.camLookZ,
            0f, 1f, 0f,
        )
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        val stormFogR = tod.fogColor[0] * (0.45f + 0.55f * wx.ambientDim)
        val stormFogG = tod.fogColor[1] * (0.45f + 0.55f * wx.ambientDim)
        val stormFogB = tod.fogColor[2] * (0.55f + 0.45f * wx.ambientDim)
        GLES20.glClearColor(stormFogR, stormFogG, stormFogB, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        drawSkyDome(tod, wx)

        worldShader.use()
        lastBoundTex = -1
        lastUseTex = -1
        val dim = wx.ambientDim
        GLES20.glUniform3f(wCamPos, engine.camX, engine.camY, engine.camZ)
        GLES20.glUniform3f(wSunDir, tod.sunDir[0], tod.sunDir[1], tod.sunDir[2])
        GLES20.glUniform3f(wSunColor, tod.sunColor[0] * dim, tod.sunColor[1] * dim, tod.sunColor[2] * dim)
        GLES20.glUniform3f(wAmbSky, tod.ambientSky[0] * (0.5f + 0.5f * dim), tod.ambientSky[1] * (0.5f + 0.5f * dim), tod.ambientSky[2] * (0.6f + 0.4f * dim))
        GLES20.glUniform3f(wAmbGround, tod.ambientGround[0] * dim, tod.ambientGround[1] * dim, tod.ambientGround[2] * dim)
        GLES20.glUniform3f(wFogColor, stormFogR, stormFogG, stormFogB)
        GLES20.glUniform1f(wFogDensity, tod.fogDensity * wx.fogMultiplier)
        GLES20.glUniform1f(wTime, engine.worldTime)
        GLES20.glUniform1f(wNightFactor, (tod.nightFactor + (1f - wx.ambientDim) * 0.6f).coerceAtMost(1f))
        GLES20.glUniform1f(wWetness, engine.rainWetness)
        GLES20.glUniform1f(wLightning, engine.lightningFlash)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glUniform1i(wTex, 0)

        drawOceanAndBeach(tod)
        drawRoadsAndSidewalkBlocks()
        drawBuildings(tod)
        drawLandmarks(tod)
        drawPalmsAndProps(tod)
        drawRamps()
        drawVehicles(tod)
        drawCharacters()
        drawPickups()

        drawShadows()
        drawHeadlightBeams(tod)
        drawBeaconsAndFX()
        if (wx.rainIntensity > 0.05f) {
            drawRain(wx.rainIntensity)
        }
    }

    private fun bindMesh(mesh: Mesh, posAttr: Int, normAttr: Int = -1, uvAttr: Int = -1) {
        if (posAttr >= 0) {
            mesh.buffer.position(0)
            GLES20.glEnableVertexAttribArray(posAttr)
            GLES20.glVertexAttribPointer(posAttr, 3, GLES20.GL_FLOAT, false, 32, mesh.buffer)
        }
        if (normAttr >= 0) {
            mesh.buffer.position(3)
            GLES20.glEnableVertexAttribArray(normAttr)
            GLES20.glVertexAttribPointer(normAttr, 3, GLES20.GL_FLOAT, false, 32, mesh.buffer)
        }
        if (uvAttr >= 0) {
            mesh.buffer.position(6)
            GLES20.glEnableVertexAttribArray(uvAttr)
            GLES20.glVertexAttribPointer(uvAttr, 2, GLES20.GL_FLOAT, false, 32, mesh.buffer)
        }
    }

    private fun unbindMesh(posAttr: Int, normAttr: Int = -1, uvAttr: Int = -1) {
        if (posAttr >= 0) GLES20.glDisableVertexAttribArray(posAttr)
        if (normAttr >= 0) GLES20.glDisableVertexAttribArray(normAttr)
        if (uvAttr >= 0) GLES20.glDisableVertexAttribArray(uvAttr)
    }

    private fun drawWorldMesh(
        mesh: Mesh,
        mat: FloatArray,
        texId: Int,
        r: Float, g: Float, b: Float, a: Float = 1f,
        uvScaleX: Float = 1f, uvScaleY: Float = 1f,
        uvOffX: Float = 0f, uvOffY: Float = 0f,
        emR: Float = 0f, emG: Float = 0f, emB: Float = 0f,
        spec: Float = 0.25f, shininess: Float = 18f,
        windowGlow: Float = 0f, rimPower: Float = 0.08f, waveAmp: Float = 0f,
        wetReflective: Boolean = false,
    ) {
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, mat, 0)
        GLES20.glUniformMatrix4fv(wMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(wModel, 1, false, mat, 0)
        GLES20.glUniform2f(wUvScale, uvScaleX, uvScaleY)
        GLES20.glUniform2f(wUvOffset, uvOffX, uvOffY)
        GLES20.glUniform1f(wWaveAmp, waveAmp)
        GLES20.glUniform4f(wBaseColor, r, g, b, a)
        GLES20.glUniform3f(wEmission, emR, emG, emB)
        GLES20.glUniform1f(wSpecular, spec)
        GLES20.glUniform1f(wShininess, shininess)
        GLES20.glUniform1f(wWindowGlow, windowGlow)
        GLES20.glUniform1f(wRimPower, rimPower)
        GLES20.glUniform1f(wWetReflective, if (wetReflective) 1f else 0f)
        if (texId != 0) {
            if (lastBoundTex != texId) {
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
                lastBoundTex = texId
            }
            if (lastUseTex != 1) {
                GLES20.glUniform1f(wUseTex, 1f)
                lastUseTex = 1
            }
        } else if (lastUseTex != 0) {
            GLES20.glUniform1f(wUseTex, 0f)
            lastUseTex = 0
        }
        bindMesh(mesh, wPos, wNorm, wUv)
        GLES20.glDrawArrays(mesh.mode, 0, mesh.vertexCount)
        unbindMesh(wPos, wNorm, wUv)
    }

    private fun drawSkyDome(tod: TimeOfDay, wx: WeatherType) {
        if (!skyShader.isValid) return
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glDepthMask(false)
        skyShader.use()
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, engine.camX, engine.camY - 25f, engine.camZ)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(sMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniform3f(sZenith, tod.skyZenith[0], tod.skyZenith[1], tod.skyZenith[2])
        GLES20.glUniform3f(sHorizon, tod.skyHorizon[0], tod.skyHorizon[1], tod.skyHorizon[2])
        GLES20.glUniform3f(sSunDir, tod.sunDir[0], tod.sunDir[1], tod.sunDir[2])
        GLES20.glUniform3f(sSunDisc, tod.sunDiscColor[0], tod.sunDiscColor[1], tod.sunDiscColor[2])
        GLES20.glUniform1f(sTime, engine.worldTime)
        GLES20.glUniform1f(sNight, tod.nightFactor)
        GLES20.glUniform1f(sStorm, wx.rainIntensity * 0.9f + (if (wx == WeatherType.COASTAL_FOG) 0.45f else 0f))
        GLES20.glUniform1f(sLightning, engine.lightningFlash)
        bindMesh(skyDome, sPos)
        GLES20.glDrawArrays(skyDome.mode, 0, skyDome.vertexCount)
        unbindMesh(sPos)
        GLES20.glDepthMask(true)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
    }

    private fun drawOceanAndBeach(tod: TimeOfDay) {
        val waveHeight = 0.36f + engine.weather.rainIntensity * 0.36f
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, 120f, -0.78f, 0f)
        drawWorldMesh(
            oceanMesh, modelMatrix, textures.ocean,
            tod.oceanShallow[0] * 1.48f, tod.oceanShallow[1] * 1.38f, tod.oceanShallow[2] * 1.38f,
            uvOffX = engine.worldTime * 0.038f, uvOffY = engine.worldTime * 0.025f,
            spec = 1.65f, shininess = 52f, rimPower = 0.44f, waveAmp = waveHeight,
        )

        // Sloping Golden Sandy Beach
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, 124f, -0.22f, 0f)
        Matrix.rotateM(modelMatrix, 0, -1.1f, 0f, 0f, 1f)
        Matrix.scaleM(modelMatrix, 0, 62f, 1f, 410f)
        drawWorldMesh(groundQuad, modelMatrix, textures.sand, 1f, 0.96f, 0.90f, uvScaleX = 6f, uvScaleY = 28f, spec = 0.08f)

        // Raised Wooden Boardwalk Promenade along Beach
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, 89f, 0.11f, 0f)
        Matrix.scaleM(modelMatrix, 0, 18f, 0.22f, 392f)
        drawWorldMesh(cubeMesh, modelMatrix, textures.woodPlank, 0.96f, 0.92f, 0.88f, uvScaleX = 2f, uvScaleY = 38f, spec = 0.16f, wetReflective = true)

        // Sunset Pier extending over the ocean
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, 146f, 0.28f, 0f)
        Matrix.scaleM(modelMatrix, 0, 112f, 0.72f, 14.5f)
        drawWorldMesh(cubeMesh, modelMatrix, textures.woodPlank, 0.94f, 0.88f, 0.82f, uvScaleX = 12f, uvScaleY = 2f, spec = 0.18f, wetReflective = true)

        for (px in 108..196 step 22) {
            for (pz in floatArrayOf(-6.2f, 6.2f)) {
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, px.toFloat(), -2.0f, pz)
                Matrix.scaleM(modelMatrix, 0, 0.85f, 5.2f, 0.85f)
                drawWorldMesh(cubeMesh, modelMatrix, textures.palmBark, 0.56f, 0.44f, 0.34f, spec = 0.05f)
            }
        }
    }

    /**
     * ZERO Z-FIGHTING ground layout:
     * - Base dark asphalt plane sits EXACTLY at Y = 0.00f matching CityWorld.getGroundHeight()!
     * - Raised 3D Concrete Sidewalk Curbs sit strictly INSIDE each city block at Y = 0.00..0.16f!
     * - Road markings, intersections, and crosswalks use polygonOffset for razor-sharp rendering!
     */
    private fun drawRoadsAndSidewalkBlocks() {
        // Unified asphalt foundation at exact Y = 0.00f (so car tires touch the road cleanly!)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, -64f, 0.00f, 0f)
        Matrix.scaleM(modelMatrix, 0, 288f, 1f, 396f)
        drawWorldMesh(groundQuad, modelMatrix, textures.asphaltPlain, 0.96f, 0.96f, 1.0f, uvScaleX = 36f, uvScaleY = 48f, spec = 0.30f, shininess = 26f, wetReflective = true)

        GLES20.glEnable(GLES20.GL_POLYGON_OFFSET_FILL)
        // North-South & East-West road lane markings
        GLES20.glPolygonOffset(-1f, -1f)
        for (rx in CityWorld.roadXs) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, rx, 0.01f, 0f)
            Matrix.scaleM(modelMatrix, 0, CityWorld.ROAD_WIDTH, 1f, 384f)
            drawWorldMesh(groundQuad, modelMatrix, textures.asphaltRoad, 1f, 1f, 1f, uvScaleX = 1f, uvScaleY = 16f, spec = 0.34f, shininess = 28f, wetReflective = true)
        }
        GLES20.glPolygonOffset(-2f, -2f)
        for (rz in CityWorld.roadZs) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, -56f, 0.015f, rz)
            Matrix.rotateM(modelMatrix, 0, 90f, 0f, 1f, 0f)
            Matrix.scaleM(modelMatrix, 0, CityWorld.ROAD_WIDTH, 1f, 290f)
            drawWorldMesh(groundQuad, modelMatrix, textures.asphaltRoad, 1f, 1f, 1f, uvScaleX = 1f, uvScaleY = 12f, spec = 0.34f, shininess = 28f, wetReflective = true)
        }
        // Clean Dark Intersections
        GLES20.glPolygonOffset(-3f, -3f)
        for (rx in CityWorld.roadXs) {
            for (rz in CityWorld.roadZs) {
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, rx, 0.02f, rz)
                Matrix.scaleM(modelMatrix, 0, CityWorld.ROAD_WIDTH, 1f, CityWorld.ROAD_WIDTH)
                drawWorldMesh(groundQuad, modelMatrix, textures.asphaltPlain, 1f, 1f, 1f, uvScaleX = 2f, uvScaleY = 2f, spec = 0.36f, shininess = 28f, wetReflective = true)
            }
        }
        // Crisp Zebra Crosswalks on main intersections
        GLES20.glPolygonOffset(-4f, -4f)
        for (rx in floatArrayOf(-72f, 0f, 72f)) {
            for (rz in floatArrayOf(-72f, 0f, 72f)) {
                for (side in floatArrayOf(-9.6f, 9.6f)) {
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, rx, 0.025f, rz + side)
                    Matrix.scaleM(modelMatrix, 0, 14.5f, 1f, 2.8f)
                    drawWorldMesh(groundQuad, modelMatrix, textures.crosswalk, 1f, 1f, 1f, spec = 0.25f, wetReflective = true)
                }
            }
        }
        GLES20.glDisable(GLES20.GL_POLYGON_OFFSET_FILL)

        // Real 3D Raised Concrete Sidewalk Blocks (with crisp curb drop edges!) strictly inside each city block
        val blockXCenters = floatArrayOf(-108f, -36f, 36f)
        val blockZCenters = floatArrayOf(-108f, -36f, 36f, 108f)
        for ((bx, cx) in blockXCenters.withIndex()) {
            for ((bz, cz) in blockZCenters.withIndex()) {
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, cx, 0.08f, cz)
                Matrix.scaleM(modelMatrix, 0, 56f, 0.16f, 56f)
                drawWorldMesh(cubeMesh, modelMatrix, textures.sidewalk, 0.90f, 0.88f, 0.85f, uvScaleX = 8f, uvScaleY = 8f, spec = 0.12f, wetReflective = true)

                // Central Park lush green lawn & tiled cross pathways leading to aqua fountain!
                if (bx == 1 && bz == 1) {
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, cx, 0.18f, cz)
                    Matrix.scaleM(modelMatrix, 0, 48f, 1f, 48f)
                    drawWorldMesh(groundQuad, modelMatrix, textures.grass, 0.96f, 1.0f, 0.90f, uvScaleX = 8f, uvScaleY = 8f, spec = 0.05f)
                    // Cross paths
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, cx, 0.195f, cz)
                    Matrix.scaleM(modelMatrix, 0, 6.5f, 1f, 48f)
                    drawWorldMesh(groundQuad, modelMatrix, textures.sidewalk, 0.94f, 0.90f, 0.84f, uvScaleX = 2f, uvScaleY = 8f)
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, cx, 0.20f, cz)
                    Matrix.scaleM(modelMatrix, 0, 48f, 1f, 6.5f)
                    drawWorldMesh(groundQuad, modelMatrix, textures.sidewalk, 0.94f, 0.90f, 0.84f, uvScaleX = 8f, uvScaleY = 2f)
                    // Multi-tier glowing Aqua Fountain centerpiece
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, cx, 0.55f, cz)
                    Matrix.scaleM(modelMatrix, 0, 11f, 0.8f, 11f)
                    drawWorldMesh(cubeMesh, modelMatrix, textures.concreteWall, 0.92f, 0.90f, 0.88f)
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, cx, 0.98f, cz)
                    Matrix.scaleM(modelMatrix, 0, 9.2f, 1f, 9.2f)
                    drawWorldMesh(groundQuad, modelMatrix, textures.ocean, 0.22f, 0.94f, 1.0f, emR = 0.14f, emG = 0.52f, emB = 0.65f, spec = 1.4f, shininess = 46f)
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, cx, 2.0f, cz)
                    Matrix.scaleM(modelMatrix, 0, 2.4f, 2.4f, 2.4f)
                    drawWorldMesh(sphereMesh, modelMatrix, textures.concreteWall, 0.96f, 0.94f, 0.92f, spec = 0.6f)
                } else if (bx == 0 && (bz == 2 || bz == 3)) {
                    // Lush suburban lawns under the Palm Villas residential neighborhood
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, cx, 0.175f, cz)
                    Matrix.scaleM(modelMatrix, 0, 50f, 1f, 50f)
                    drawWorldMesh(groundQuad, modelMatrix, textures.grass, 0.94f, 1.0f, 0.88f, uvScaleX = 8f, uvScaleY = 8f, spec = 0.04f)
                    // Cross garden pathways
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, cx, 0.19f, cz)
                    Matrix.scaleM(modelMatrix, 0, 4.2f, 1f, 50f)
                    drawWorldMesh(groundQuad, modelMatrix, textures.sidewalk, 0.92f, 0.90f, 0.86f, uvScaleX = 1f, uvScaleY = 8f)
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, cx, 0.195f, cz)
                    Matrix.scaleM(modelMatrix, 0, 50f, 1f, 4.2f)
                    drawWorldMesh(groundQuad, modelMatrix, textures.sidewalk, 0.92f, 0.90f, 0.86f, uvScaleX = 8f, uvScaleY = 1f)
                }
            }
        }
        // West Harbor sidewalk pad
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, -180f, 0.08f, 0f)
        Matrix.scaleM(modelMatrix, 0, 56f, 0.16f, 340f)
        drawWorldMesh(cubeMesh, modelMatrix, textures.sidewalk, 0.82f, 0.80f, 0.78f, uvScaleX = 6f, uvScaleY = 30f, wetReflective = true)
    }

    private fun drawBuildings(tod: TimeOfDay) {
        val neonBoost = 0.42f + tod.nightFactor * 0.98f + engine.rainWetness * 0.22f
        for (b in CityWorld.buildings) {
            val tex = when (b.style) {
                0 -> textures.glassTowerBlue
                1 -> textures.glassTowerWarm
                2 -> textures.artDecoFacade
                4 -> textures.marbleWall
                5 -> textures.artDecoFacade
                6 -> textures.houseFacade
                else -> textures.concreteWall
            }
            val uvX = when (b.style) {
                6 -> 2f
                4 -> 4f
                else -> (b.w / 14f).coerceAtLeast(1f)
            }
            val uvY = when (b.style) {
                6 -> 1f
                4 -> 2f
                else -> (b.h / 16f).coerceAtLeast(1f)
            }
            val winGlow = when (b.style) { 0, 1 -> 1.25f; 2, 5 -> 0.62f; 6 -> 0.45f; else -> 0.15f }
            val spec = if (b.style <= 1) 1.05f else if (b.style == 4) 0.55f else 0.20f
            val rim = if (b.style <= 1) 0.28f else 0.08f

            // Main building structure resting firmly on the sidewalk block (Y = 0.16f)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, b.x, 0.16f + b.h * 0.5f, b.z)
            Matrix.scaleM(modelMatrix, 0, b.w, b.h, b.d)
            drawWorldMesh(cubeMesh, modelMatrix, tex, b.r, b.g, b.b, uvScaleX = uvX, uvScaleY = uvY, spec = spec, shininess = 36f, windowGlow = winGlow, rimPower = rim)

            // Grand Neoclassical VICE BANK columns, gold doorway & roof cornice
            if (b.style == 4) {
                for (ci in 0..5) {
                    val colX = b.x - b.w * 0.40f + ci * (b.w * 0.16f)
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, colX, 0.16f + b.h * 0.44f, b.z - b.d * 0.5f - 1.2f)
                    Matrix.scaleM(modelMatrix, 0, 1.35f, b.h * 0.88f, 1.35f)
                    drawWorldMesh(cubeMesh, modelMatrix, textures.marbleWall, 0.98f, 0.97f, 0.94f, spec = 0.55f)
                }
                // Grand portico roof ledge + glowing bank entrance doors
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, b.x, 0.16f + b.h * 0.92f, b.z - b.d * 0.5f - 1.1f)
                Matrix.scaleM(modelMatrix, 0, b.w + 1.2f, 2.2f, 4.2f)
                drawWorldMesh(cubeMesh, modelMatrix, textures.marbleWall, 0.98f, 0.95f, 0.88f, spec = 0.4f)
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, b.x, 2.4f, b.z - b.d * 0.5f - 0.18f)
                Matrix.scaleM(modelMatrix, 0, 10.5f, 4.4f, 0.3f)
                drawWorldMesh(cubeMesh, modelMatrix, 0, 1.0f, 0.88f, 0.48f, emR = 0.72f, emG = 0.58f, emB = 0.22f, spec = 1.4f)
            }

            // Residential Palm Villas: Pitched Terracotta Tiled Roof & Front Door
            if (b.style == 6) {
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, b.x, 0.16f + b.h, b.z)
                Matrix.scaleM(modelMatrix, 0, b.w + 1.2f, 4.4f, b.d + 1.2f)
                drawWorldMesh(roofMesh, modelMatrix, textures.terracottaRoof, 1f, 0.95f, 0.90f, uvScaleX = 3f, uvScaleY = 2f, spec = 0.16f)
                // Warm front wooden doorway
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, b.x, 1.45f, b.z + b.d * 0.5f + 0.12f)
                Matrix.scaleM(modelMatrix, 0, 1.9f, 2.6f, 0.22f)
                drawWorldMesh(cubeMesh, modelMatrix, textures.woodPlank, 0.66f, 0.42f, 0.26f)
            }

            // Ocean Drive Art Deco & Retail Shops: Ground-Floor Cafe Awnings & Glowing Storefronts!
            if ((b.style == 2 || b.style == 5) && b.x > 0f) {
                val nc = b.neonColor ?: floatArrayOf(1f, 0.4f, 0.6f)
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, b.x + b.w * 0.5f + 1.8f, 3.8f, b.z)
                Matrix.rotateM(modelMatrix, 0, -14f, 0f, 0f, 1f)
                Matrix.scaleM(modelMatrix, 0, 3.8f, 0.22f, b.d * 0.86f)
                drawWorldMesh(cubeMesh, modelMatrix, 0, nc[0] * 0.9f, nc[1] * 0.9f, nc[2] * 0.9f, spec = 0.25f)
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, b.x + b.w * 0.5f + 0.15f, 1.9f, b.z)
                Matrix.scaleM(modelMatrix, 0, 0.2f, 3.0f, b.d * 0.82f)
                drawWorldMesh(cubeMesh, modelMatrix, 0, 1.0f, 0.88f, 0.64f, emR = 0.55f + tod.nightFactor * 0.7f, emG = 0.42f + tod.nightFactor * 0.5f, emB = 0.24f + tod.nightFactor * 0.3f)
            }

            // Illuminated District Signboards (VICE BANK / SUNSET MART / OCEAN HOTEL)
            if (b.hasSign > 0) {
                val signTex = when (b.hasSign) {
                    1 -> textures.bankSign
                    2 -> textures.shopSign
                    else -> textures.hotelSign
                }
                val isOceanFace = b.x > 0f
                Matrix.setIdentityM(modelMatrix, 0)
                if (isOceanFace) {
                    Matrix.translateM(modelMatrix, 0, b.x + b.w * 0.5f + 0.45f, 6.2f, b.z)
                    Matrix.scaleM(modelMatrix, 0, 0.4f, 3.2f, 12.8f)
                } else {
                    Matrix.translateM(modelMatrix, 0, b.x, if (b.style == 4) b.h * 0.96f else 6.6f, b.z - b.d * 0.5f - (if (b.style == 4) 3.3f else 0.45f))
                    Matrix.scaleM(modelMatrix, 0, 13.5f, 3.4f, 0.45f)
                }
                drawWorldMesh(cubeMesh, modelMatrix, signTex, 1f, 1f, 1f, emR = 0.48f + tod.nightFactor * 0.55f, emG = 0.48f + tod.nightFactor * 0.50f, emB = 0.52f + tod.nightFactor * 0.55f)
            }

            if (b.hasCrown && b.style != 4 && b.style != 6) {
                val crownH = 4.0f
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, b.x, 0.16f + b.h + crownH * 0.5f, b.z)
                Matrix.scaleM(modelMatrix, 0, b.w * 0.72f, crownH, b.d * 0.72f)
                drawWorldMesh(cubeMesh, modelMatrix, textures.concreteWall, b.r * 1.05f, b.g * 1.04f, b.b * 1.04f, spec = 0.22f)
                if (b.h > 48f) {
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, b.x, 0.16f + b.h + crownH + 6f, b.z)
                    Matrix.scaleM(modelMatrix, 0, 0.45f, 12f, 0.45f)
                    drawWorldMesh(cubeMesh, modelMatrix, 0, 0.85f, 0.88f, 0.92f)
                    val blink = if (sin(engine.realTime * 4f + b.x) > 0.2f) 2.2f else 0.2f
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, b.x, 0.16f + b.h + crownH + 12.2f, b.z)
                    Matrix.scaleM(modelMatrix, 0, 0.85f, 0.85f, 0.85f)
                    drawWorldMesh(sphereMesh, modelMatrix, 0, 1f, 0.14f, 0.22f, emR = blink, emG = 0.08f, emB = 0.12f)
                }
            }

            if (b.hasBillboard) {
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, b.x + b.w * 0.5f + 0.5f, b.h * 0.72f, b.z)
                Matrix.scaleM(modelMatrix, 0, 0.4f, 7.2f, 14.4f)
                drawWorldMesh(cubeMesh, modelMatrix, textures.billboardVice, 1f, 1f, 1f, emR = 0.35f + tod.nightFactor * 0.5f, emG = 0.35f + tod.nightFactor * 0.4f, emB = 0.42f + tod.nightFactor * 0.5f)
            }

            b.neonColor?.let { nc ->
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, b.x, 0.16f + b.h - 0.5f, b.z)
                Matrix.scaleM(modelMatrix, 0, b.w + 0.35f, 0.58f, b.d + 0.35f)
                drawWorldMesh(cubeMesh, modelMatrix, 0, nc[0], nc[1], nc[2], emR = nc[0] * neonBoost, emG = nc[1] * neonBoost, emB = nc[2] * neonBoost, spec = 0.1f)
                if (b.style == 2) {
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, b.x + b.w * 0.5f + 0.25f, 0.16f + b.h * 0.5f, b.z)
                    Matrix.scaleM(modelMatrix, 0, 0.42f, b.h * 0.88f, 0.55f)
                    drawWorldMesh(cubeMesh, modelMatrix, 0, nc[0], nc[1], nc[2], emR = nc[0] * neonBoost, emG = nc[1] * neonBoost, emB = nc[2] * neonBoost, spec = 0.1f)
                }
            }
        }
    }

    private fun drawLandmarks(tod: TimeOfDay) {
        val neon = 0.65f + tod.nightFactor * 1.15f
        // 1. VICE EYE FERRIS WHEEL (smooth circular neon torus rim + upright cabins!)
        val fx = CityWorld.FERRIS_X; val fz = CityWorld.FERRIS_Z; val r = CityWorld.FERRIS_RADIUS
        val hubY = r + 3.2f
        for (side in floatArrayOf(-2.8f, 2.8f)) {
            for (leg in floatArrayOf(-1f, 1f)) {
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, fx + side, hubY * 0.5f, fz + leg * 4.5f)
                Matrix.rotateM(modelMatrix, 0, leg * 21f, 1f, 0f, 0f)
                Matrix.scaleM(modelMatrix, 0, 0.8f, hubY * 1.08f, 0.8f)
                drawWorldMesh(cubeMesh, modelMatrix, 0, 0.90f, 0.92f, 0.96f, spec = 0.9f)
            }
        }
        // Center axle hub
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, fx, hubY, fz)
        Matrix.scaleM(modelMatrix, 0, 6.2f, 2.8f, 2.8f)
        drawWorldMesh(sphereMesh, modelMatrix, 0, 0.95f, 0.96f, 0.98f, emR = 0.2f * neon, emG = 0.8f * neon, emB = 1.0f * neon)

        // Smooth continuous outer neon torus rim
        val rotDeg = (engine.worldTime * 10f) % 360f
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, fx, hubY, fz)
        Matrix.rotateM(modelMatrix, 0, rotDeg, 1f, 0f, 0f)
        drawWorldMesh(ferrisRim, modelMatrix, 0, 0.95f, 0.36f, 0.62f, emR = 0.95f * neon, emG = 0.28f * neon, emB = 0.56f * neon, spec = 1.2f)

        val spokeCount = 12
        for (i in 0 until spokeCount) {
            val ang = Math.toRadians((rotDeg + i * (360f / spokeCount)).toDouble()).toFloat()
            val cy = hubY + sin(ang) * r
            val cz = fz + cos(ang) * r
            // Spokes
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, fx, (hubY + cy) * 0.5f, (fz + cz) * 0.5f)
            Matrix.rotateM(modelMatrix, 0, -(rotDeg + i * (360f / spokeCount)), 1f, 0f, 0f)
            Matrix.scaleM(modelMatrix, 0, 0.20f, 0.20f, r * 1.0f)
            drawWorldMesh(cubeMesh, modelMatrix, 0, 0.85f, 0.92f, 1.0f, emR = 0.14f * neon, emG = 0.88f * neon, emB = 0.92f * neon)
            // Upright smooth capsule passenger gondola cabin
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, fx, cy - 1.5f, cz)
            Matrix.scaleM(modelMatrix, 0, 2.5f, 2.0f, 2.1f)
            drawWorldMesh(sphereMesh, modelMatrix, 0, 0.96f, 0.96f, 0.98f, emR = 0.18f * neon, emG = 0.24f * neon, emB = 0.30f * neon, spec = 1.4f, shininess = 48f)
        }

        // 2. Elevated Glass SKYBRIDGE connecting Downtown skyscrapers cleanly over Z=72!
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, CityWorld.SKYBRIDGE_X, CityWorld.SKYBRIDGE_Y, CityWorld.SKYBRIDGE_Z)
        Matrix.scaleM(modelMatrix, 0, 8.5f, 4.4f, 48f)
        drawWorldMesh(cubeMesh, modelMatrix, textures.glassTowerBlue, 0.72f, 0.92f, 1.0f, emR = 0.14f * neon, emG = 0.42f * neon, emB = 0.56f * neon, spec = 1.5f, shininess = 56f)

        // 3. Sleek Pointed LUXURY YACHTS bobbing in Ocean Marina!
        for (y in CityWorld.yachts) {
            val bobY = -0.35f + sin(engine.worldTime * 1.4f + y.bobPhase) * 0.28f
            val roll = sin(engine.worldTime * 1.1f + y.bobPhase) * 2.4f
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, y.x, bobY, y.z)
            Matrix.rotateM(modelMatrix, 0, Math.toDegrees(y.yaw.toDouble()).toFloat(), 0f, 1f, 0f)
            Matrix.rotateM(modelMatrix, 0, roll, 0f, 0f, 1f)
            Matrix.scaleM(modelMatrix, 0, y.scale, y.scale, y.scale)

            drawWorldMesh(yachtHull, modelMatrix, 0, 0.97f, 0.98f, 1.0f, spec = 1.3f, shininess = 56f)
            // Tinted wrap-around bridge cabin
            Matrix.translateM(childMatrix, 0, modelMatrix, 0, 0f, 2.7f, -1.6f)
            Matrix.scaleM(childMatrix, 0, 4.6f, 1.5f, 11.2f)
            drawWorldMesh(cubeMesh, childMatrix, 0, 0.12f, 0.20f, 0.30f, spec = 1.6f, shininess = 68f, emR = 0.18f * neon, emG = 0.16f * neon, emB = 0.12f * neon)
            // Upper deck roof + glowing cyan waterline LED strip
            Matrix.translateM(childMatrix, 0, modelMatrix, 0, 0f, 3.7f, -1.4f)
            Matrix.scaleM(childMatrix, 0, 4.8f, 0.32f, 9.6f)
            drawWorldMesh(cubeMesh, childMatrix, 0, 0.98f, 0.98f, 1.0f, emR = 0.14f * neon, emG = 0.78f * neon, emB = 0.92f * neon)
        }

        // 4. Miami Beach Lifeguard Towers
        for (lt in CityWorld.lifeguardTowers) {
            val gy = CityWorld.getGroundHeight(lt.x, lt.z)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, lt.x, gy, lt.z)
            Matrix.translateM(childMatrix, 0, modelMatrix, 0, 0f, 1.6f, 0f)
            Matrix.scaleM(childMatrix, 0, 2.8f, 3.2f, 2.8f)
            drawWorldMesh(cubeMesh, childMatrix, textures.woodPlank, 0.86f, 0.82f, 0.76f)
            Matrix.translateM(childMatrix, 0, modelMatrix, 0, 0f, 4.1f, 0f)
            Matrix.scaleM(childMatrix, 0, 3.4f, 2.6f, 3.4f)
            drawWorldMesh(cubeMesh, childMatrix, 0, lt.r, lt.g, lt.b, spec = 0.25f)
            Matrix.translateM(childMatrix, 0, modelMatrix, 0, 0f, 5.6f, 0f)
            Matrix.scaleM(childMatrix, 0, 4.4f, 0.45f, 4.4f)
            drawWorldMesh(cubeMesh, childMatrix, 0, 0.98f, 0.98f, 0.98f)
        }

        // 5. Animated coastal seagulls gliding in circles over the beach & pier!
        for (i in 0 until 7) {
            val orbitAngle = engine.worldTime * (0.28f + i * 0.04f) + i * 0.92f
            val rad = 26f + (i % 3) * 14f
            val gx = 128f + cos(orbitAngle) * rad
            val gz = -14f + sin(orbitAngle) * rad
            val gy = 26f + (i % 4) * 5.5f + sin(engine.worldTime * 2.2f + i) * 1.4f
            val flap = 0.72f + sin(engine.worldTime * 7.5f + i * 1.4f) * 0.42f
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, gx, gy, gz)
            Matrix.rotateM(modelMatrix, 0, Math.toDegrees(-orbitAngle.toDouble()).toFloat(), 0f, 1f, 0f)
            Matrix.scaleM(modelMatrix, 0, 1.15f, flap, 1.0f)
            drawWorldMesh(seagullMesh, modelMatrix, 0, 0.98f, 0.98f, 0.99f, spec = 0.2f)
        }
    }

    private fun drawPalmsAndProps(tod: TimeOfDay) {
        val t = engine.worldTime
        val windBoost = 1.0f + engine.weather.rainIntensity * 1.4f
        for (p in CityWorld.palms) {
            if (!isVisible(p.x, p.z, 8f, 130f * 130f)) continue
            val sway = sin(t * (1.4f + windBoost * 0.4f) + p.swayPhase) * (2.6f * windBoost)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, p.x, 0.16f, p.z)
            Matrix.rotateM(modelMatrix, 0, Math.toDegrees(p.yaw.toDouble()).toFloat(), 0f, 1f, 0f)
            Matrix.rotateM(modelMatrix, 0, sway, 0f, 0f, 1f)
            Matrix.scaleM(modelMatrix, 0, p.scale, p.scale, p.scale)
            drawWorldMesh(palmTrunk, modelMatrix, textures.palmBark, 0.86f, 0.78f, 0.72f, spec = 0.06f)
            drawWorldMesh(palmLeaves, modelMatrix, 0, 0.15f, 0.60f, 0.24f, spec = 0.26f, shininess = 18f, rimPower = 0.16f)
        }

        for (u in CityWorld.umbrellas) {
            if (!isVisible(u.x, u.z, 4f, 105f * 105f)) continue
            val groundY = CityWorld.getGroundHeight(u.x, u.z)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, u.x, groundY, u.z)
            Matrix.translateM(childMatrix, 0, modelMatrix, 0, 0f, 1.3f, 0f)
            Matrix.scaleM(childMatrix, 0, 0.14f, 2.7f, 0.14f)
            drawWorldMesh(cubeMesh, childMatrix, 0, 0.86f, 0.86f, 0.90f)
            drawWorldMesh(umbrellaMesh, modelMatrix, 0, u.r, u.g, u.b, spec = 0.15f)
        }

        val lampGlow = 0.48f + tod.nightFactor * 1.45f + engine.rainWetness * 0.4f
        for (l in CityWorld.lamps) {
            if (!isVisible(l.x, l.z, 5f, 115f * 115f)) continue
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, l.x, 0.16f, l.z)
            Matrix.rotateM(modelMatrix, 0, Math.toDegrees(l.yaw.toDouble()).toFloat(), 0f, 1f, 0f)
            Matrix.translateM(childMatrix, 0, modelMatrix, 0, 0f, 3.6f, 0f)
            Matrix.scaleM(childMatrix, 0, 0.18f, 7.2f, 0.18f)
            drawWorldMesh(cubeMesh, childMatrix, 0, 0.16f, 0.18f, 0.22f, spec = 0.45f)
            Matrix.translateM(childMatrix, 0, modelMatrix, 0, 0f, 7.1f, 0.9f)
            Matrix.scaleM(childMatrix, 0, 0.14f, 0.14f, 1.9f)
            drawWorldMesh(cubeMesh, childMatrix, 0, 0.18f, 0.20f, 0.24f, spec = 0.45f)
            Matrix.translateM(childMatrix, 0, modelMatrix, 0, 0f, 6.9f, 1.7f)
            Matrix.scaleM(childMatrix, 0, 0.56f, 0.28f, 0.56f)
            drawWorldMesh(sphereMesh, childMatrix, 0, 1.0f, 0.90f, 0.65f, emR = lampGlow, emG = lampGlow * 0.84f, emB = lampGlow * 0.48f)
        }

        val cycle = (engine.worldTime % 12f)
        for (sig in CityWorld.signals) {
            if (!isVisible(sig.x, sig.z, 4f, 105f * 105f)) continue
            val isGreen = if (sig.axisX) cycle > 6f else cycle < 5f
            val isYellow = (cycle in 5f..6f) || (cycle in 11f..12f)
            val sr = if (isGreen) 0.1f else 1.0f
            val sg = if (isGreen) 0.98f else if (isYellow) 0.82f else 0.15f
            val sb = if (isGreen) 0.45f else 0.15f
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, sig.x, 2.8f, sig.z)
            Matrix.scaleM(modelMatrix, 0, 0.18f, 5.6f, 0.18f)
            drawWorldMesh(cubeMesh, modelMatrix, 0, 0.15f, 0.17f, 0.22f)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, sig.x, 5.4f, sig.z)
            Matrix.scaleM(modelMatrix, 0, 0.52f, 1.1f, 0.52f)
            drawWorldMesh(cubeMesh, modelMatrix, 0, sr, sg, sb, emR = sr * 1.4f, emG = sg * 1.4f, emB = sb * 1.4f)
        }
    }

    private fun drawRamps() {
        for (r in CityWorld.ramps) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, r.x, if (r.x > 140f) 0.6f else 0.0f, r.z)
            Matrix.rotateM(modelMatrix, 0, Math.toDegrees(r.yaw.toDouble()).toFloat(), 0f, 1f, 0f)
            drawWorldMesh(rampMesh, modelMatrix, textures.hazardRamp, 1f, 1f, 1f, spec = 0.34f, wetReflective = true)
        }
    }

    private fun drawVehicles(tod: TimeOfDay) {
        val headlightGlow = 0.72f + tod.nightFactor * 1.7f + engine.rainWetness * 0.6f
        for (v in engine.vehicles) {
            if (!isVisible(v.x, v.z, 6f, 145f * 145f)) continue
            val dx = v.x - engine.camX; val dz = v.z - engine.camZ
            val highDetail = (dx * dx + dz * dz) < 62f * 62f
            val m = v.model
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, v.x, v.y, v.z)
            Matrix.rotateM(modelMatrix, 0, Math.toDegrees(v.yaw.toDouble()).toFloat(), 0f, 1f, 0f)
            Matrix.rotateM(modelMatrix, 0, Math.toDegrees(v.pitchTilt.toDouble()).toFloat(), -1f, 0f, 0f)
            Matrix.rotateM(modelMatrix, 0, Math.toDegrees(v.rollTilt.toDouble()).toFloat(), 0f, 0f, 1f)

            val chassis = carChassisMeshes[m] ?: continue
            drawWorldMesh(chassis, modelMatrix, textures.carBodyNoise, v.colorR, v.colorG, v.colorB, spec = 1.45f + engine.rainWetness * 0.6f, shininess = 62f, rimPower = 0.44f)

            if (m.isPolice) {
                Matrix.translateM(childMatrix, 0, modelMatrix, 0, 0f, 0.56f, -0.05f)
                Matrix.scaleM(childMatrix, 0, m.width + 0.04f, 0.54f, m.length * 0.44f)
                drawWorldMesh(cubeMesh, childMatrix, 0, 0.95f, 0.96f, 0.98f, spec = 0.9f, shininess = 42f)
            }

            carCabinMeshes[m]?.let { cabin ->
                drawWorldMesh(cabin, modelMatrix, 0, if (m.isPolice) 0.14f else 0.08f, if (m.isPolice) 0.16f else 0.12f, if (m.isPolice) 0.22f else 0.22f, spec = 1.9f, shininess = 76f, rimPower = 0.54f)
            }

            if (highDetail && m == VehicleModel.SUNSET_GT) {
                Matrix.translateM(childMatrix, 0, modelMatrix, 0, 0f, 1.02f, -m.length * 0.43f)
                Matrix.scaleM(childMatrix, 0, m.width * 0.94f, 0.06f, 0.36f)
                drawWorldMesh(cubeMesh, childMatrix, 0, 0.10f, 0.10f, 0.14f, spec = 1.0f)
            }

            if (highDetail) {
                for (si in 0..1) {
                    val side = if (si == 0) -1f else 1f
                    Matrix.translateM(childMatrix, 0, modelMatrix, 0, side * (m.width * 0.34f), 0.54f, m.length * 0.49f)
                    Matrix.scaleM(childMatrix, 0, 0.36f, 0.14f, 0.08f)
                    drawWorldMesh(cubeMesh, childMatrix, 0, 1.0f, 0.96f, 0.82f, emR = headlightGlow, emG = headlightGlow * 0.96f, emB = headlightGlow * 0.82f)
                }
            }
            val tailGlow = if (v.braking) 2.5f else (0.62f + tod.nightFactor * 0.72f)
            Matrix.translateM(childMatrix, 0, modelMatrix, 0, 0f, 0.62f, -m.length * 0.49f)
            Matrix.scaleM(childMatrix, 0, m.width * 0.80f, 0.11f, 0.08f)
            drawWorldMesh(cubeMesh, childMatrix, 0, 1.0f, 0.12f, 0.16f, emR = tailGlow, emG = 0.08f, emB = 0.12f)

            if (m.isPolice) {
                val flashRed = sin(v.sirenPhase) > 0f
                val active = v.isPoliceActive || (engine.wantedStars > 0 && v.id == engine.activeVehicle?.id)
                val rBoost = if (active && flashRed) 2.8f else 0.45f
                val bBoost = if (active && !flashRed) 2.8f else 0.45f
                Matrix.translateM(childMatrix, 0, modelMatrix, 0, -0.34f, 1.46f, -0.15f)
                Matrix.scaleM(childMatrix, 0, 0.54f, 0.15f, 0.24f)
                drawWorldMesh(cubeMesh, childMatrix, 0, 1f, 0.12f, 0.2f, emR = rBoost, emG = 0.05f, emB = 0.1f)
                Matrix.translateM(childMatrix, 0, modelMatrix, 0, 0.34f, 1.46f, -0.15f)
                Matrix.scaleM(childMatrix, 0, 0.54f, 0.15f, 0.24f)
                drawWorldMesh(cubeMesh, childMatrix, 0, 0.12f, 0.45f, 1f, emR = 0.05f, emG = 0.25f, emB = bBoost)
            }

            // 4 Spinning Rounded Tires sitting cleanly on Y = 0.00f road (zero allocations!)
            val wheelZOff = m.length * 0.31f
            val wheelXOff = m.width * 0.48f
            val steerDeg = Math.toDegrees(-v.steerAngle.toDouble()).toFloat()
            val spinDeg = Math.toDegrees(v.wheelSpin.toDouble()).toFloat()
            for (wi in 0..3) {
                val wx = if (wi == 0 || wi == 2) -wheelXOff else wheelXOff
                val wz = if (wi < 2) wheelZOff else -wheelZOff
                Matrix.translateM(childMatrix, 0, modelMatrix, 0, wx, 0.39f, wz)
                if (wi < 2) Matrix.rotateM(childMatrix, 0, steerDeg, 0f, 1f, 0f)
                Matrix.rotateM(childMatrix, 0, spinDeg, 1f, 0f, 0f)
                drawWorldMesh(wheelMesh, childMatrix, 0, 0.08f, 0.08f, 0.10f, spec = 0.18f)
                if (highDetail) {
                    drawWorldMesh(rimMesh, childMatrix, 0, 0.86f, 0.88f, 0.92f, spec = 1.3f, shininess = 58f)
                }
            }
        }
    }

    private fun drawCharacters() {
        if (engine.activeVehicle == null) {
            drawSmoothRealisticHuman(
                x = engine.playerX, y = engine.playerY, z = engine.playerZ,
                yaw = engine.playerYaw, walkPhase = engine.playerWalkPhase,
                speedNorm = (engine.playerSpeed / 10.5f).coerceIn(0f, 1.5f),
                shirtR = 0.12f, shirtG = 0.84f, shirtB = 0.86f,
                pantsR = 0.12f, pantsG = 0.14f, pantsB = 0.22f,
                skinR = 0.84f, skinG = 0.65f, skinB = 0.50f,
                hairR = 0.14f, hairG = 0.10f, hairB = 0.07f,
                hairStyle = 0, hasGlasses = true,
                isHero = true, holdingGun = true,
                highDetail = true,
            )
        }
        for (p in engine.pedestrians) {
            if (!p.alive) continue
            if (!isVisible(p.x, p.z, 3f, 82f * 82f)) continue
            val dx = p.x - engine.camX; val dz = p.z - engine.camZ
            drawSmoothRealisticHuman(
                x = p.x, y = p.y, z = p.z,
                yaw = p.yaw, walkPhase = p.walkPhase,
                speedNorm = if (p.fleeing) 1.25f else 0.55f,
                shirtR = p.shirtR, shirtG = p.shirtG, shirtB = p.shirtB,
                pantsR = p.pantsR, pantsG = p.pantsG, pantsB = p.pantsB,
                skinR = p.skinR, skinG = p.skinG, skinB = p.skinB,
                hairR = p.hairR, hairG = p.hairG, hairB = p.hairB,
                hairStyle = p.hairStyle, hasGlasses = p.hasGlasses,
                isHero = false, holdingGun = p.isHostile,
                highDetail = (dx * dx + dz * dz) < 34f * 34f,
            )
        }
    }

    /**
     * Smooth organic articulated human rendering with LOD, athletic forward lean when sprinting,
     * conformed hair caps, reflective aviator shades, and forearm-parented weapon.
     */
    private fun drawSmoothRealisticHuman(
        x: Float, y: Float, z: Float, yaw: Float,
        walkPhase: Float, speedNorm: Float,
        shirtR: Float, shirtG: Float, shirtB: Float,
        pantsR: Float, pantsG: Float, pantsB: Float,
        skinR: Float, skinG: Float, skinB: Float,
        hairR: Float, hairG: Float, hairB: Float,
        hairStyle: Int, hasGlasses: Boolean,
        isHero: Boolean, holdingGun: Boolean,
        highDetail: Boolean,
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        Matrix.rotateM(modelMatrix, 0, Math.toDegrees(yaw.toDouble()).toFloat(), 0f, 1f, 0f)
        // Subtle energetic forward lean when jogging/sprinting!
        val leanDeg = (speedNorm * 8.5f).coerceAtMost(13f)
        if (leanDeg > 0.5f) {
            Matrix.rotateM(modelMatrix, 0, leanDeg, 1f, 0f, 0f)
        }
        val swing = sin(walkPhase) * 34f * speedNorm.coerceAtMost(1.35f)
        val breathe = sin(engine.worldTime * 2.8f + x * 0.5f) * 0.018f * (1f - speedNorm.coerceIn(0f, 1f))

        // 1. Two smooth articulated legs + rounded sneakers (hip at Y=0.86f)
        for (si in 0..1) {
            val side = if (si == 0) -1f else 1f
            val legSwing = if (side < 0f) swing else -swing
            Matrix.translateM(jointMatrix, 0, modelMatrix, 0, side * 0.115f, 0.86f, 0f)
            Matrix.rotateM(jointMatrix, 0, legSwing, 1f, 0f, 0f)
            drawWorldMesh(humanThighMesh, jointMatrix, 0, pantsR, pantsG, pantsB, spec = 0.12f)

            Matrix.translateM(childMatrix, 0, jointMatrix, 0, 0f, -0.41f, 0f)
            Matrix.rotateM(childMatrix, 0, max(0f, -legSwing * 0.62f), 1f, 0f, 0f)
            drawWorldMesh(humanCalfMesh, childMatrix, 0, pantsR * 0.94f, pantsG * 0.94f, pantsB * 0.94f)

            if (highDetail) {
                Matrix.translateM(childMatrix2, 0, childMatrix, 0, 0f, -0.42f, 0f)
                drawWorldMesh(humanShoeMesh, childMatrix2, 0, if (isHero) 0.96f else 0.18f, if (isHero) 0.96f else 0.18f, if (isHero) 0.98f else 0.22f, spec = 0.45f)
            }
        }

        // 2. Smooth tapered torso / tailored jacket + glowing hero collar
        Matrix.translateM(childMatrix, 0, modelMatrix, 0, 0f, 1.14f + breathe, 0f)
        drawWorldMesh(
            humanTorsoMesh, childMatrix, 0, shirtR, shirtG, shirtB,
            spec = if (isHero) 0.52f else 0.20f, rimPower = if (isHero) 0.40f else 0.14f,
            emR = if (isHero && engine.slowMoActive) 0.08f else 0f,
            emG = if (isHero && engine.slowMoActive) 0.48f else 0f,
            emB = if (isHero && engine.slowMoActive) 0.58f else 0f,
        )
        if (isHero) {
            Matrix.translateM(childMatrix, 0, modelMatrix, 0, 0f, 1.43f, 0f)
            Matrix.scaleM(childMatrix, 0, 0.22f, 0.07f, 0.18f)
            drawWorldMesh(sphereMesh, childMatrix, 0, 0.22f, 0.96f, 1.0f, emR = 0.18f, emG = 0.85f, emB = 0.96f)
        }

        // 3. Smooth neck & organic ellipsoid head
        if (highDetail) {
            Matrix.translateM(childMatrix, 0, modelMatrix, 0, 0f, 1.49f, 0f)
            Matrix.scaleM(childMatrix, 0, 0.12f, 0.14f, 0.12f)
            drawWorldMesh(sphereMesh, childMatrix, 0, skinR, skinG, skinB, spec = 0.16f)
        }
        Matrix.translateM(jointMatrix, 0, modelMatrix, 0, 0f, 1.63f, 0f)
        drawWorldMesh(humanHeadMesh, jointMatrix, 0, skinR, skinG, skinB, spec = 0.18f)

        val hairMesh = when (hairStyle) {
            1 -> humanHairLong
            2 -> humanHairCap
            else -> humanHairShort
        }
        drawWorldMesh(
            hairMesh, jointMatrix, 0,
            if (hairStyle == 2) 0.14f else hairR,
            if (hairStyle == 2) 0.16f else hairG,
            if (hairStyle == 2) 0.22f else hairB,
            spec = if (hairStyle == 2) 0.65f else 0.28f,
        )

        if (highDetail && hasGlasses) {
            Matrix.translateM(childMatrix, 0, jointMatrix, 0, 0f, 0.03f, 0.118f)
            Matrix.scaleM(childMatrix, 0, 0.20f, 0.062f, 0.055f)
            drawWorldMesh(sphereMesh, childMatrix, 0, 0.08f, 0.12f, 0.20f, spec = 2.0f, shininess = 88f, rimPower = 0.50f)
        }

        // 4. Left arm
        Matrix.translateM(jointMatrix, 0, modelMatrix, 0, -0.245f, 1.35f, 0f)
        Matrix.rotateM(jointMatrix, 0, -swing * 0.85f, 1f, 0f, 0f)
        drawWorldMesh(humanUpperArmMesh, jointMatrix, 0, shirtR, shirtG, shirtB, spec = 0.25f)
        if (highDetail) {
            Matrix.translateM(childMatrix, 0, jointMatrix, 0, 0f, -0.28f, 0f)
            Matrix.rotateM(childMatrix, 0, -18f, 1f, 0f, 0f)
            drawWorldMesh(humanForearmMesh, childMatrix, 0, skinR, skinG, skinB, spec = 0.18f)
        }

        // 5. Right arm + parented weapon
        Matrix.translateM(jointMatrix, 0, modelMatrix, 0, 0.245f, 1.35f, 0f)
        val upperAngle = if (holdingGun && engine.playerRecoil > 0.05f) -66f - engine.playerRecoil * 12f else if (holdingGun) -52f else swing * 0.85f
        Matrix.rotateM(jointMatrix, 0, upperAngle, 1f, 0f, 0f)
        drawWorldMesh(humanUpperArmMesh, jointMatrix, 0, shirtR, shirtG, shirtB, spec = 0.25f)
        if (highDetail || holdingGun) {
            Matrix.translateM(childMatrix, 0, jointMatrix, 0, 0f, -0.28f, 0f)
            val foreAngle = if (holdingGun) -36f else -18f
            Matrix.rotateM(childMatrix, 0, foreAngle, 1f, 0f, 0f)
            drawWorldMesh(humanForearmMesh, childMatrix, 0, skinR, skinG, skinB, spec = 0.18f)
            if (holdingGun) {
                Matrix.translateM(childMatrix2, 0, childMatrix, 0, 0f, -0.24f, 0.06f)
                Matrix.rotateM(childMatrix2, 0, 88f, 1f, 0f, 0f)
                val wScale = when {
                    isHero && engine.currentWeapon == WeaponType.SHOTGUN -> 1.45f
                    isHero && engine.currentWeapon == WeaponType.CARBINE -> 1.25f
                    else -> 1.0f
                }
                Matrix.scaleM(childMatrix2, 0, 1.0f, 1.0f, wScale)
                drawWorldMesh(weaponMesh, childMatrix2, 0, 0.14f, 0.16f, 0.20f, spec = 1.2f)
            }
        }
    }

    private fun drawPickups() {
        val t = engine.worldTime
        for (pk in engine.pickups) {
            if (!pk.active) continue
            if (!isVisible(pk.x, pk.z, 3f, 100f * 100f)) continue
            val groundY = CityWorld.getGroundHeight(pk.x, pk.z)
            val bob = sin(t * 3.2f + pk.id) * 0.22f + 1.1f
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, pk.x, groundY + bob, pk.z)
            Matrix.rotateM(modelMatrix, 0, (t * 95f) % 360f, 0f, 1f, 0f)
            val r: Float; val g: Float; val b: Float
            when (pk.type) {
                PickupType.CASH -> { r = 0.18f; g = 0.95f; b = 0.45f }
                PickupType.HEALTH -> { r = 0.98f; g = 0.24f; b = 0.32f }
                PickupType.ARMOR -> { r = 0.20f; g = 0.85f; b = 1.0f }
                PickupType.REPAIR -> { r = 1.0f; g = 0.80f; b = 0.18f }
            }
            Matrix.scaleM(modelMatrix, 0, 0.78f, 0.78f, 0.78f)
            drawWorldMesh(sphereMesh, modelMatrix, 0, r, g, b, emR = r * 0.75f, emG = g * 0.75f, emB = b * 0.75f, spec = 1.1f)
        }
    }

    private fun drawShadows() {
        flatShader.use()
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glEnable(GLES20.GL_POLYGON_OFFSET_FILL)
        GLES20.glPolygonOffset(-5f, -5f)
        GLES20.glDepthMask(false)
        for (v in engine.vehicles) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, v.x, CityWorld.getGroundHeight(v.x, v.z) + 0.055f, v.z)
            Matrix.rotateM(modelMatrix, 0, Math.toDegrees(v.yaw.toDouble()).toFloat(), 0f, 1f, 0f)
            Matrix.scaleM(modelMatrix, 0, v.model.width * 0.74f, 1f, v.model.length * 0.64f)
            drawFlatMesh(shadowDisc, modelMatrix, 0f, 0f, 0f, 0.42f)
        }
        if (engine.activeVehicle == null) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, engine.playerX, CityWorld.getGroundHeight(engine.playerX, engine.playerZ) + 0.055f, engine.playerZ)
            Matrix.scaleM(modelMatrix, 0, 0.56f, 1f, 0.56f)
            drawFlatMesh(shadowDisc, modelMatrix, 0f, 0f, 0f, 0.38f)
        }
        GLES20.glDepthMask(true)
        GLES20.glDisable(GLES20.GL_POLYGON_OFFSET_FILL)
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    private fun drawHeadlightBeams(tod: TimeOfDay) {
        val alpha = (tod.nightFactor * 0.14f + engine.rainWetness * 0.09f).coerceIn(0f, 0.22f)
        if (alpha < 0.03f) return
        flatShader.use()
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
        GLES20.glEnable(GLES20.GL_POLYGON_OFFSET_FILL)
        GLES20.glPolygonOffset(-6f, -6f)
        GLES20.glDepthMask(false)
        for (v in engine.vehicles) {
            if (hypot(v.x - engine.camX, v.z - engine.camZ) > 95f) continue
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, v.x, CityWorld.getGroundHeight(v.x, v.z) + 0.07f, v.z)
            Matrix.rotateM(modelMatrix, 0, Math.toDegrees(v.yaw.toDouble()).toFloat(), 0f, 1f, 0f)
            Matrix.translateM(modelMatrix, 0, 0f, 0f, v.model.length * 0.5f + 5.2f)
            Matrix.scaleM(modelMatrix, 0, v.model.width * 1.15f, 1f, 10.5f)
            drawFlatMesh(groundQuad, modelMatrix, 1.0f, 0.94f, 0.78f, alpha)
        }
        GLES20.glDepthMask(true)
        GLES20.glDisable(GLES20.GL_POLYGON_OFFSET_FILL)
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    private fun drawBeaconsAndFX() {
        flatShader.use()
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
        GLES20.glDepthMask(false)
        GLES20.glDisable(GLES20.GL_CULL_FACE)

        val pulse = 0.24f + sin(engine.worldTime * 4.5f) * 0.08f
        val active = engine.activeMission
        if (active == null) {
            for (m in CityWorld.missions) {
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, m.startX, CityWorld.getGroundHeight(m.startX, m.startZ), m.startZ)
                drawFlatMesh(beaconMesh, modelMatrix, 1.0f, 0.34f, 0.62f, pulse)
            }
        } else {
            val wp = active.waypoints.getOrNull(engine.activeWaypointIndex)
            if (wp != null && active.kind != MissionKind.SYNDICATE_TAKEDOWN) {
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, wp.first, CityWorld.getGroundHeight(wp.first, wp.second), wp.second)
                drawFlatMesh(beaconMesh, modelMatrix, 1.0f, 0.84f, 0.20f, 0.38f)
            }
        }

        for (tr in engine.tracers) {
            val mx = (tr.x1 + tr.x2) * 0.5f; val my = (tr.y1 + tr.y2) * 0.5f; val mz = (tr.z1 + tr.z2) * 0.5f
            val dx = tr.x2 - tr.x1; val dz = tr.z2 - tr.z1
            val len = hypot(dx, dz).coerceAtLeast(0.1f)
            val yaw = Math.toDegrees(kotlin.math.atan2(dx.toDouble(), dz.toDouble())).toFloat()
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, mx, my, mz)
            Matrix.rotateM(modelMatrix, 0, yaw, 0f, 1f, 0f)
            Matrix.scaleM(modelMatrix, 0, 0.09f, 0.09f, len)
            drawFlatMesh(cubeMesh, modelMatrix, tr.r, tr.g, tr.b, (tr.life / 0.14f).coerceIn(0f, 1f))
        }

        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        for (p in engine.particles) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, p.x, p.y, p.z)
            Matrix.scaleM(modelMatrix, 0, p.size, p.size, p.size)
            drawFlatMesh(sphereMesh, modelMatrix, p.r, p.g, p.b, p.alpha * 0.72f)
        }

        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glDepthMask(true)
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    private fun drawRain(intensity: Float) {
        flatShader.use()
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
        GLES20.glDepthMask(false)
        val count = (52 * intensity).toInt().coerceIn(12, 52)
        val fallSpeed = 28f
        val t = engine.worldTime
        val baseCamX = engine.camX; val baseCamZ = engine.camZ; val baseCamY = engine.camY
        for (i in 0 until count) {
            val rx = baseCamX + rainDrops[i * 3]
            val rz = baseCamZ + rainDrops[i * 3 + 2]
            val ry = baseCamY + 12f - ((rainDrops[i * 3 + 1] + t * fallSpeed) % 22f)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, rx, ry, rz)
            Matrix.rotateM(modelMatrix, 0, 8f, 0f, 0f, 1f)
            Matrix.scaleM(modelMatrix, 0, 0.035f, 1.35f, 0.035f)
            drawFlatMesh(cubeMesh, modelMatrix, 0.76f, 0.88f, 1.0f, 0.28f * intensity)
        }
        GLES20.glDepthMask(true)
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    private fun drawFlatMesh(mesh: Mesh, mat: FloatArray, r: Float, g: Float, b: Float, a: Float) {
        if (fPos < 0 || !flatShader.isValid) return
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, mat, 0)
        GLES20.glUniformMatrix4fv(fMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniform4f(fColor, r, g, b, a)
        bindMesh(mesh, fPos)
        GLES20.glDrawArrays(mesh.mode, 0, mesh.vertexCount)
        unbindMesh(fPos)
    }
}
