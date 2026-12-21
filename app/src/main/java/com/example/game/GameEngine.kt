package com.example.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

class GameEngine(
    val audio: AudioEngine,
    private val onStatsChanged: (cash: Int, completed: Int, driftBonus: Int) -> Unit = { _, _, _ -> },
) {
    val vehicles = ArrayList<Vehicle>()
    val pedestrians = ArrayList<Pedestrian>()
    val pickups = ArrayList<WorldPickup>()
    val particles = ArrayList<Particle>()
    val tracers = ArrayList<BulletTracer>()

    @Volatile var phase: GamePhase = GamePhase.TITLE
    @Volatile var timeOfDay: TimeOfDay = TimeOfDay.GOLDEN_HOUR
    @Volatile var weather: WeatherType = WeatherType.CLEAR
    @Volatile var cameraMode: CameraMode = CameraMode.CHASE_FAR

    // Dynamic weather atmospheric state
    var rainWetness = 0f
        private set
    var lightningFlash = 0f
        private set
    private var lightningTimer = 5.5f

    // Player on-foot state
    var playerX = 68.5f
    var playerY = 0.16f
    var playerZ = -4.0f
    var playerVy = 0f
    var playerVx = 0f
    var playerVz = 0f
    var playerYaw = 0.65f
    var playerWalkPhase = 0f
    var playerSpeed = 0f
    var playerGrounded = true
    private var coyoteTimer = 0f
    private var jumpBufferTimer = 0f
    var playerHealth = 100f
    var playerArmor = 100f
    var playerRecoil = 0f
    var activeVehicle: Vehicle? = null

    // Weapons & Super-Abilities
    @Volatile var currentWeapon: WeaponType = WeaponType.PISTOL
    var ammo = WeaponType.PISTOL.magSize
    private var fireCooldown = 0f
    private var reloadTimer = 0f
    var focusEnergy = 1f
        private set
    @Volatile var slowMoActive = false
    private var dashCooldown = 0f
    private var dashBurstTimer = 0f
    private var dashDirX = 0f
    private var dashDirZ = 0f

    // Progression & Economy
    var cash = 2500
    var completedMissions = 0
    var totalDriftBonus = 0
    private var cashDeltaPopup = 0
    private var cashPopupSeq = 0
    private var activeDriftScore = 0f
    private var nosLevel = 1f

    // Wanted / Police system
    var wantedStars = 0
        private set
    private var wantedDecayTimer = 0f
    private var policeAlertFlash = 0f
    private var policeSpawnTimer = 0f

    // Mission state
    var activeMission: MissionDef? = null
    var activeWaypointIndex = 0
    var missionTimeRemaining = 0f
    private var nearMission: MissionDef? = null
    private var bannerTitle: String? = null
    private var bannerSubtitle: String? = null
    private var bannerTimer = 0f
    private var bannerSeq = 0

    // Camera state
    var camX = 95f
    var camY = 18f
    var camZ = -30f
    var camLookX = 68f
    var camLookY = 4f
    var camLookZ = 8f
    var camYaw = 0f
    var camPitch = 0.24f
    private var camOrbitOffset = 0f
    private var camShake = 0f
    var worldTime = 0f
        private set
    var realTime = 0f
        private set

    // Input controls
    @Volatile var joyX = 0f
    @Volatile var joyY = 0f
    @Volatile var gasPressed = false
    @Volatile var brakePressed = false
    @Volatile var steerLeft = false
    @Volatile var steerRight = false
    @Volatile var driftPressed = false
    @Volatile var nosPressed = false
    @Volatile var sprintPressed = false
    @Volatile var jumpQueued = false
    @Volatile var firePressed = false
    @Volatile var enterExitQueued = false
    @Volatile var dashQueued = false
    @Volatile private var pendingCamDragX = 0f
    @Volatile private var pendingCamDragY = 0f

    @Volatile var snapshot: HudSnapshot = HudSnapshot()
        private set
    private var snapshotTimer = 0f
    private var frameCount = 0
    private var fpsAccum = 0f
    private var currentFps = 60
    private var nextId = 100
    private val rnd = Random(777)

    init {
        resetWorld(keepStats = false)
    }

    fun addCameraDrag(dx: Float, dy: Float) {
        pendingCamDragX += dx
        pendingCamDragY += dy
    }

    fun cycleTimeOfDay() {
        val all = TimeOfDay.entries
        timeOfDay = all[(timeOfDay.ordinal + 1) % all.size]
    }

    fun cycleWeather() {
        val all = WeatherType.entries
        weather = all[(weather.ordinal + 1) % all.size]
        showBanner("WEATHER", weather.displayName.uppercase(), 1.8f)
    }

    fun cycleWeapon() {
        val all = WeaponType.entries
        currentWeapon = all[(currentWeapon.ordinal + 1) % all.size]
        ammo = currentWeapon.magSize
        reloadTimer = 0f
        audio.playChime()
        showBanner("WEAPON EQUIPPED", currentWeapon.displayName.uppercase(), 1.5f)
    }

    fun toggleSlowMo() {
        if (!slowMoActive && focusEnergy > 0.2f) {
            slowMoActive = true
            audio.playDash()
        } else {
            slowMoActive = false
        }
    }

    fun cycleCameraMode() {
        val all = CameraMode.entries
        cameraMode = all[(cameraMode.ordinal + 1) % all.size]
    }

    fun startGame() {
        if (phase == GamePhase.TITLE) {
            phase = GamePhase.PLAYING
            camYaw = playerYaw
            showBanner("VICE HORIZON", "OCEAN DRIVE • FREE ROAM", 3.0f)
        } else if (phase == GamePhase.PAUSED) {
            phase = GamePhase.PLAYING
        }
    }

    fun pauseGame() {
        if (phase == GamePhase.PLAYING) phase = GamePhase.PAUSED
    }

    fun respawnAfterWasted() {
        playerHealth = 100f
        playerArmor = 100f
        focusEnergy = 1f
        slowMoActive = false
        applyWantedStars(0)
        activeVehicle = null
        playerX = 68.5f
        playerZ = -4.0f
        playerY = CityWorld.getGroundHeight(playerX, playerZ)
        playerYaw = 0f
        playerVx = 0f
        playerVz = 0f
        playerVy = 0f
        playerSpeed = 0f
        activeMission = null
        phase = GamePhase.PLAYING
        showBanner("RESPAWNED", "Back on Ocean Drive", 2.4f)
    }

    fun restartFull() {
        resetWorld(keepStats = true)
        phase = GamePhase.PLAYING
        showBanner("VICE HORIZON", "Fresh Session", 2.4f)
    }

    fun applyGaragePaint(swatch: PaintSwatch): Boolean {
        val target = activeVehicle ?: findNearestVehicle(10f) ?: return false
        if (swatch.cost > 0 && cash < swatch.cost) return false
        if (swatch.cost > 0) addCash(-swatch.cost)
        target.colorR = swatch.r
        target.colorG = swatch.g
        target.colorB = swatch.b
        target.health = target.model.maxHealth
        audio.playChime()
        showBanner("RESPRAYED", "${target.model.displayName} • ${swatch.name}", 2.0f)
        return true
    }

    fun spawnGarageVehicle(model: VehicleModel) {
        val px = activeVehicle?.x ?: playerX
        val pz = activeVehicle?.z ?: playerZ
        val pyaw = activeVehicle?.yaw ?: playerYaw
        val sx = px + cos(pyaw) * 4.5f
        val sz = pz - sin(pyaw) * 4.5f
        val safe = CityWorld.resolveCircleBuildingCollision(sx, sz, 2.2f)
        val col = when (model) {
            VehicleModel.SUNSET_GT -> floatArrayOf(0.98f, 0.36f, 0.32f)
            VehicleModel.V8_STALLION -> floatArrayOf(0.98f, 0.78f, 0.18f)
            VehicleModel.PALM_SPYDER -> floatArrayOf(0.16f, 0.86f, 0.84f)
            VehicleModel.COASTAL_TITAN -> floatArrayOf(0.92f, 0.94f, 0.96f)
            VehicleModel.VPD_CRUISER -> floatArrayOf(0.12f, 0.14f, 0.18f)
            VehicleModel.METRO_VAN -> floatArrayOf(0.84f, 0.86f, 0.90f)
        }
        val v = Vehicle(
            id = nextId++,
            model = model,
            x = safe[0],
            y = CityWorld.getGroundHeight(safe[0], safe[1]),
            z = safe[1],
            yaw = pyaw,
            colorR = col[0], colorG = col[1], colorB = col[2],
            isAiTraffic = false, isPoliceActive = false,
        )
        vehicles.add(v)
        activeVehicle = v
        playerX = v.x; playerZ = v.z; playerY = v.y
        phase = GamePhase.PLAYING
        audio.playChime()
        showBanner("DELIVERED", model.displayName, 2.0f)
    }

    fun startMissionById(id: String) {
        val def = CityWorld.missions.firstOrNull { it.id == id } ?: return
        launchMission(def)
        phase = GamePhase.PLAYING
    }

    private fun launchMission(m: MissionDef) {
        activeMission = m
        activeWaypointIndex = 0
        missionTimeRemaining = m.timeLimitSec
        audio.playChime()
        showBanner(m.title, m.subtitle, 3.0f)
        if (m.kind == MissionKind.GETAWAY_ESCAPE) {
            applyWantedStars(2)
        } else if (m.kind == MissionKind.SYNDICATE_TAKEDOWN) {
            repeat(6) { i ->
                val ang = i * (2f * PI.toFloat() / 6f)
                pedestrians.add(
                    Pedestrian(
                        id = nextId++,
                        x = -36f + cos(ang) * 14f,
                        z = -36f + sin(ang) * 14f,
                        yaw = ang + PI.toFloat(),
                        speed = 3.6f,
                        walkPhase = rnd.nextFloat() * 6f,
                        shirtR = 0.88f, shirtG = 0.10f, shirtB = 0.24f,
                        pantsR = 0.10f, pantsG = 0.11f, pantsB = 0.15f,
                        skinR = 0.84f, skinG = 0.66f, skinB = 0.52f,
                        hairR = 0.12f, hairG = 0.12f, hairB = 0.14f,
                        hairStyle = 2, // tactical helmet
                        hasGlasses = true,
                        isHostile = true,
                        health = 65f,
                        patrolAxisX = i % 2 == 0,
                        patrolMin = -52f,
                        patrolMax = -20f,
                    )
                )
            }
        }
    }

    fun loadPersistedStats(savedCash: Int, savedCompleted: Int, savedDrift: Int) {
        if (savedCash > 0) cash = savedCash
        completedMissions = savedCompleted
        totalDriftBonus = savedDrift
    }

    fun resetWorld(keepStats: Boolean) {
        vehicles.clear(); pedestrians.clear(); pickups.clear(); particles.clear(); tracers.clear()
        if (!keepStats) {
            cash = 2500; completedMissions = 0; totalDriftBonus = 0
        }
        playerX = 67.5f
        playerZ = -5.5f
        playerY = CityWorld.getGroundHeight(playerX, playerZ)
        playerYaw = 0.15f
        playerVx = 0f
        playerVz = 0f
        playerVy = 0f
        playerSpeed = 0f
        playerGrounded = true
        coyoteTimer = 0f
        jumpBufferTimer = 0f
        playerHealth = 100f
        playerArmor = 100f
        focusEnergy = 1f
        slowMoActive = false
        dashCooldown = 0f
        ammo = currentWeapon.magSize
        applyWantedStars(0)
        nosLevel = 1f
        activeVehicle = null
        activeMission = null
        camYaw = 0.08f
        camPitch = 0.22f
        camOrbitOffset = 0f

        // Hero Sunset GT parked beside player on Ocean Drive
        vehicles.add(Vehicle(nextId++, VehicleModel.SUNSET_GT, 72.0f, 0.0f, 0.0f, 0f, colorR = 0.99f, colorG = 0.36f, colorB = 0.32f))
        vehicles.add(Vehicle(nextId++, VehicleModel.PALM_SPYDER, 76f, 0f, 30f, 0f, colorR = 0.16f, colorG = 0.88f, colorB = 0.86f))
        vehicles.add(Vehicle(nextId++, VehicleModel.V8_STALLION, -4f, 0f, -18f, 0f, colorR = 0.98f, colorG = 0.78f, colorB = 0.18f))
        vehicles.add(Vehicle(nextId++, VehicleModel.COASTAL_TITAN, 4f, 0f, 38f, PI.toFloat(), colorR = 0.94f, colorG = 0.94f, colorB = 0.96f))
        vehicles.add(Vehicle(nextId++, VehicleModel.VPD_CRUISER, -68f, 0f, 18f, 0f, colorR = 0.12f, colorG = 0.14f, colorB = 0.18f))
        vehicles.add(Vehicle(nextId++, VehicleModel.METRO_VAN, -140f, 0f, -20f, 0f, colorR = 0.82f, colorG = 0.86f, colorB = 0.90f))
        vehicles.add(Vehicle(nextId++, VehicleModel.SUNSET_GT, 118f, 0.65f, 0f, PI.toFloat() * 0.5f, colorR = 0.92f, colorG = 0.22f, colorB = 0.64f))

        // AI Traffic
        val trafficPalette = arrayOf(
            floatArrayOf(0.92f, 0.94f, 0.97f),
            floatArrayOf(0.14f, 0.20f, 0.34f),
            floatArrayOf(0.94f, 0.22f, 0.30f),
            floatArrayOf(0.16f, 0.78f, 0.82f),
            floatArrayOf(0.98f, 0.74f, 0.18f),
            floatArrayOf(0.56f, 0.58f, 0.66f),
            floatArrayOf(0.22f, 0.52f, 0.90f),
        )
        val trafficModels = arrayOf(
            VehicleModel.V8_STALLION, VehicleModel.COASTAL_TITAN,
            VehicleModel.PALM_SPYDER, VehicleModel.SUNSET_GT, VehicleModel.METRO_VAN,
        )
        for ((i, rx) in CityWorld.roadXs.withIndex()) {
            val zStart = -120f + i * 62f
            val dir = if (i % 2 == 0) 1f else -1f
            val col = trafficPalette[i % trafficPalette.size]
            vehicles.add(Vehicle(nextId++, trafficModels[i % trafficModels.size], rx + dir * 3.8f, 0f, zStart, if (dir > 0f) 0f else PI.toFloat(), colorR = col[0], colorG = col[1], colorB = col[2], isAiTraffic = true, targetAxisX = false, dirSign = dir, aiCruiseSpeed = 12f + rnd.nextFloat() * 5f))
            val col2 = trafficPalette[(i + 3) % trafficPalette.size]
            vehicles.add(Vehicle(nextId++, trafficModels[(i + 2) % trafficModels.size], rx - dir * 3.8f, 0f, -zStart * 0.7f, if (dir > 0f) PI.toFloat() else 0f, colorR = col2[0], colorG = col2[1], colorB = col2[2], isAiTraffic = true, targetAxisX = false, dirSign = -dir, aiCruiseSpeed = 11f + rnd.nextFloat() * 5f))
        }
        for ((i, rz) in CityWorld.roadZs.withIndex()) {
            val dir = if (i % 2 == 0) 1f else -1f
            val col = trafficPalette[(i + 2) % trafficPalette.size]
            vehicles.add(Vehicle(nextId++, trafficModels[(i + 1) % trafficModels.size], -90f + i * 40f, 0f, rz - dir * 3.8f, if (dir > 0f) PI.toFloat() * 0.5f else -PI.toFloat() * 0.5f, colorR = col[0], colorG = col[1], colorB = col[2], isAiTraffic = true, targetAxisX = true, dirSign = dir, aiCruiseSpeed = 12f + rnd.nextFloat() * 4f))
        }

        // Rich diverse real-world pedestrians (varied skin tones, hair styles, outfits, sunglasses!)
        val shirts = arrayOf(
            floatArrayOf(0.98f, 0.42f, 0.56f),
            floatArrayOf(0.22f, 0.84f, 0.82f),
            floatArrayOf(0.98f, 0.86f, 0.34f),
            floatArrayOf(0.96f, 0.96f, 0.98f),
            floatArrayOf(0.62f, 0.40f, 0.96f),
            floatArrayOf(0.98f, 0.58f, 0.24f),
            floatArrayOf(0.20f, 0.26f, 0.38f),
        )
        val skins = arrayOf(
            floatArrayOf(0.94f, 0.78f, 0.64f),
            floatArrayOf(0.84f, 0.64f, 0.48f),
            floatArrayOf(0.68f, 0.48f, 0.34f),
            floatArrayOf(0.46f, 0.30f, 0.20f),
        )
        val hairs = arrayOf(
            floatArrayOf(0.12f, 0.08f, 0.06f),
            floatArrayOf(0.32f, 0.20f, 0.12f),
            floatArrayOf(0.82f, 0.66f, 0.32f),
            floatArrayOf(0.18f, 0.18f, 0.20f),
        )
        repeat(28) { i ->
            val s = shirts[i % shirts.size]
            val sk = skins[i % skins.size]
            val hr = hairs[i % hairs.size]
            val onBoardwalk = i < 12
            val px = if (onBoardwalk) 84f + rnd.nextFloat() * 9f else (if (i % 2 == 0) 62f else -10f) + rnd.nextFloat() * 2f
            val pz = -132f + i * 9.5f
            pedestrians.add(
                Pedestrian(
                    id = nextId++,
                    x = px,
                    y = CityWorld.getGroundHeight(px, pz),
                    z = pz.coerceIn(-140f, 140f),
                    yaw = if (i % 2 == 0) 0f else PI.toFloat(),
                    speed = 1.65f + rnd.nextFloat() * 0.9f,
                    walkPhase = rnd.nextFloat() * 6.28f,
                    shirtR = s[0], shirtG = s[1], shirtB = s[2],
                    pantsR = if (i % 3 == 0) 0.18f else 0.24f,
                    pantsG = if (i % 3 == 0) 0.22f else 0.26f,
                    pantsB = if (i % 3 == 0) 0.34f else 0.30f,
                    skinR = sk[0], skinG = sk[1], skinB = sk[2],
                    hairR = hr[0], hairG = hr[1], hairB = hr[2],
                    hairStyle = i % 4,
                    hasGlasses = i % 2 == 0,
                    patrolAxisX = false,
                    patrolDir = if (i % 2 == 0) 1f else -1f,
                    patrolMin = -135f,
                    patrolMax = 135f,
                )
            )
        }

        // World Pickups
        val cashSpots = listOf(
            Pair(72f, 52f), Pair(88f, -28f), Pair(88f, 64f), Pair(118f, 36f),
            Pair(0f, -36f), Pair(-36f, -36f), Pair(-72f, 36f), Pair(-72f, -108f),
            Pair(0f, 108f), Pair(-144f, 44f), Pair(156f, 0f), Pair(108f, -84f),
        )
        for (spot in cashSpots) {
            pickups.add(WorldPickup(nextId++, PickupType.CASH, spot.first, spot.second, value = 400))
        }
        pickups.add(WorldPickup(nextId++, PickupType.HEALTH, 88f, 12f, value = 60))
        pickups.add(WorldPickup(nextId++, PickupType.HEALTH, -36f, -18f, value = 60))
        pickups.add(WorldPickup(nextId++, PickupType.ARMOR, 60f, -72f, value = 60))
        pickups.add(WorldPickup(nextId++, PickupType.ARMOR, -72f, -36f, value = 60))
        pickups.add(WorldPickup(nextId++, PickupType.REPAIR, 72f, -72f, value = 100))
        pickups.add(WorldPickup(nextId++, PickupType.REPAIR, -4f, 72f, value = 100))
    }

    fun step(rawDt: Float) {
        val realDt = rawDt.coerceIn(0.001f, 0.05f)
        realTime += realDt

        // Smooth dynamic weather wetness & thunderstorm lightning flashes
        rainWetness += (weather.targetWetness - rainWetness) * (realDt * 0.9f).coerceAtMost(1f)
        if (weather.hasLightning) {
            lightningTimer -= realDt
            if (lightningTimer <= 0f) {
                lightningFlash = 1.0f
                lightningTimer = 4.2f + rnd.nextFloat() * 5.8f
                audio.playThunder()
            }
        }
        if (lightningFlash > 0f) {
            lightningFlash = (lightningFlash - realDt * 2.6f).coerceAtLeast(0f)
        }

        // Bullet-Time / Focus energy handling
        if (slowMoActive && phase == GamePhase.PLAYING) {
            focusEnergy = (focusEnergy - realDt * 0.28f).coerceAtLeast(0f)
            if (focusEnergy <= 0.01f) slowMoActive = false
        } else {
            focusEnergy = (focusEnergy + realDt * 0.14f).coerceAtMost(1f)
        }
        val timeScale = if (slowMoActive && phase == GamePhase.PLAYING) 0.36f else 1.0f
        val dt = realDt * timeScale
        worldTime += dt

        frameCount++
        fpsAccum += realDt
        if (fpsAccum >= 0.5f) {
            currentFps = (frameCount / fpsAccum).toInt().coerceIn(1, 144)
            frameCount = 0
            fpsAccum = 0f
        }

        val dragX = pendingCamDragX; val dragY = pendingCamDragY
        pendingCamDragX = 0f; pendingCamDragY = 0f

        if (phase == GamePhase.TITLE) {
            updateTrafficAi(realDt)
            updatePedestrians(realDt)
            updateTitleCamera()
            audio.updateLoopState(false, false, 0f, false, false, false, weather.rainIntensity, 1f)
            publishSnapshot(realDt)
            return
        }
        if (phase != GamePhase.PLAYING) {
            audio.updateLoopState(false, false, 0f, false, false, false, weather.rainIntensity * 0.35f, 1f)
            publishSnapshot(realDt)
            return
        }

        if (abs(dragX) > 0.001f || abs(dragY) > 0.001f) {
            if (activeVehicle != null) {
                camOrbitOffset -= dragX * 0.0055f
            } else {
                camYaw -= dragX * 0.0062f
                camOrbitOffset = 0f
            }
            camPitch = (camPitch + dragY * 0.0038f).coerceIn(0.06f, 0.72f)
        } else if (activeVehicle != null && abs(activeVehicle!!.speed) > 2f) {
            camOrbitOffset *= (1f - realDt * 1.4f)
        }

        if (enterExitQueued) {
            enterExitQueued = false
            handleEnterExitVehicle()
        }
        if (dashCooldown > 0f) dashCooldown = (dashCooldown - realDt).coerceAtLeast(0f)
        if (dashQueued) {
            dashQueued = false
            if (dashCooldown <= 0f) triggerPowerDash()
        }

        if (activeVehicle != null) {
            updatePlayerVehicle(activeVehicle!!, dt)
        } else {
            updatePlayerOnFoot(dt, realDt)
        }

        updateTrafficAi(dt)
        updatePoliceSystem(dt)
        updatePedestrians(dt)
        updatePickups(dt)
        updateMissions(dt)
        updateParticles(dt)
        updateTracers(dt)
        updateCamera(realDt)

        if (bannerTimer > 0f) {
            bannerTimer -= realDt
            if (bannerTimer <= 0f) {
                bannerTitle = null
                bannerSubtitle = null
            }
        }
        if (camShake > 0f) camShake = (camShake - realDt * 2.4f).coerceAtLeast(0f)

        val veh = activeVehicle
        val policeNear = wantedStars > 0 && vehicles.any {
            it.isPoliceActive && hypot(it.x - playerX, it.z - playerZ) < 68f
        }
        audio.updateLoopState(
            playing = true,
            driving = veh != null,
            speedNorm = if (veh != null) (abs(veh.speed) / veh.model.maxSpeed) else 0f,
            drifting = veh?.drifting == true,
            nos = veh?.nosActive == true,
            policeActive = policeNear,
            rainIntensity = weather.rainIntensity,
            timeScale = timeScale,
        )

        publishSnapshot(realDt)
    }

    private fun triggerPowerDash() {
        dashCooldown = 3.2f
        audio.playDash()
        camShake = 0.25f
        val veh = activeVehicle
        if (veh != null) {
            // EMP Shockwave + Instant Speed Surge!
            val fx = sin(veh.yaw); val fz = cos(veh.yaw)
            veh.vx += fx * 18f; veh.vz += fz * 18f
            spawnShockwaveRing(veh.x, veh.y + 0.8f, veh.z, 0.18f, 0.94f, 1.0f)
            // Knock back nearby police / traffic
            for (other in vehicles) {
                if (other.id == veh.id) continue
                val dx = other.x - veh.x; val dz = other.z - veh.z
                val d = hypot(dx, dz)
                if (d < 16f && d > 0.1f) {
                    other.vx += (dx / d) * 22f
                    other.vz += (dz / d) * 22f
                }
            }
            showBanner("EMP SURGE", "Nearby units repelled!", 1.4f)
        } else {
            // Hero Super Dash + Shockwave!
            dashBurstTimer = 0.24f
            dashDirX = sin(playerYaw)
            dashDirZ = cos(playerYaw)
            spawnShockwaveRing(playerX, playerY + 1.0f, playerZ, 0.22f, 0.96f, 1.0f)
            for (p in pedestrians) {
                if (!p.alive) continue
                val dx = p.x - playerX; val dz = p.z - playerZ
                val d = hypot(dx, dz)
                if (d < 10f && d > 0.1f) {
                    if (p.isHostile) {
                        p.health -= 40f
                        if (p.health <= 0f) {
                            p.alive = false
                            addCash(350)
                        }
                    } else {
                        p.fleeing = true
                    }
                    p.x += (dx / d) * 4.5f
                    p.z += (dz / d) * 4.5f
                }
            }
        }
    }

    private fun spawnShockwaveRing(x: Float, y: Float, z: Float, r: Float, g: Float, b: Float) {
        val count = 18
        for (i in 0 until count) {
            val a = i * (2f * PI.toFloat() / count)
            spawnParticle(x + cos(a) * 0.8f, y, z + sin(a) * 0.8f, cos(a) * 14f, 0.6f, sin(a) * 14f, 0.45f, r, g, b, 0.36f)
        }
    }

    private fun handleEnterExitVehicle() {
        val current = activeVehicle
        if (current != null) {
            val exitX = current.x - cos(current.yaw) * (current.model.width * 0.85f + 0.9f)
            val exitZ = current.z + sin(current.yaw) * (current.model.width * 0.85f + 0.9f)
            val safe = CityWorld.resolveCircleBuildingCollision(exitX, exitZ, 0.5f)
            playerX = safe[0]; playerZ = safe[1]
            playerY = CityWorld.getGroundHeight(playerX, playerZ)
            playerYaw = current.yaw
            current.braking = false; current.drifting = false; current.nosActive = false
            activeVehicle = null
        } else {
            val nearest = findNearestVehicle(7.2f) ?: return
            activeVehicle = nearest
            if (nearest.model.isPolice) addWantedHeat(1)
            nearest.isAiTraffic = false; nearest.isPoliceActive = false
            playerX = nearest.x; playerZ = nearest.z; playerY = nearest.y
            playerVx = 0f; playerVz = 0f; playerSpeed = 0f
            camOrbitOffset = 0f
            audio.playChime()
            showBanner(nearest.model.displayName, if (nearest.model.isPolice) "VPD INTERCEPTOR STOLEN" else "Press NOS or DASH to surge!", 1.8f)
        }
    }

    private fun findNearestVehicle(maxDist: Float): Vehicle? {
        var best: Vehicle? = null
        var bestD = maxDist
        for (v in vehicles) {
            val d = hypot(v.x - playerX, v.z - playerZ)
            if (d < bestD) { bestD = d; best = v }
        }
        return best
    }

    private fun updatePlayerOnFoot(dt: Float, realDt: Float) {
        if (jumpQueued) {
            jumpQueued = false
            jumpBufferTimer = 0.14f
        } else if (jumpBufferTimer > 0f) {
            jumpBufferTimer = (jumpBufferTimer - realDt).coerceAtLeast(0f)
        }

        if (dashBurstTimer > 0f) {
            dashBurstTimer -= realDt
            playerVx = dashDirX * 34f
            playerVz = dashDirZ * 34f
            playerX += playerVx * realDt
            playerZ += playerVz * realDt
            playerSpeed = 34f
            spawnParticle(playerX, playerY + 1.0f, playerZ, 0f, 0.4f, 0f, 0.35f, 0.22f, 0.96f, 1.0f, 0.28f)
        } else {
            val rawMag = hypot(joyX, joyY).coerceAtMost(1f)
            val deadzone = 0.06f
            if (rawMag > deadzone) {
                val mag = ((rawMag - deadzone) / (1f - deadzone)).coerceIn(0f, 1f)
                val autoSprint = mag > 0.72f || sprintPressed
                val targetSpeed = if (autoSprint) 15.8f else (4.8f + mag * 7.8f)
                val camForwardX = sin(camYaw); val camForwardZ = cos(camYaw)
                val camRightX = -cos(camYaw); val camRightZ = sin(camYaw)
                val inX = joyX / rawMag
                val inY = joyY / rawMag
                val dirX = camRightX * inX + camForwardX * (-inY)
                val dirZ = camRightZ * inX + camForwardZ * (-inY)
                val dirLen = hypot(dirX, dirZ).coerceAtLeast(0.001f)
                val nDirX = dirX / dirLen
                val nDirZ = dirZ / dirLen
                val targetYaw = atan2(nDirX, nDirZ)

                // Ultra-responsive frame-rate-independent acceleration & turning!
                val accelLerp = 1f - kotlin.math.exp(-20f * realDt)
                playerVx += (nDirX * targetSpeed - playerVx) * accelLerp
                playerVz += (nDirZ * targetSpeed - playerVz) * accelLerp
                val turnLerp = 1f - kotlin.math.exp(-19f * realDt)
                playerYaw = lerpAngle(playerYaw, targetYaw, turnLerp)
            } else {
                val decelLerp = 1f - kotlin.math.exp(-18f * realDt)
                playerVx -= playerVx * decelLerp
                playerVz -= playerVz * decelLerp
                if (abs(playerVx) < 0.08f) playerVx = 0f
                if (abs(playerVz) < 0.08f) playerVz = 0f
            }
            playerX += playerVx * realDt
            playerZ += playerVz * realDt
            playerSpeed = hypot(playerVx, playerVz)
            if (playerSpeed > 0.35f) {
                playerWalkPhase += realDt * (3.2f + playerSpeed * 0.92f)
            }
        }

        val col = CityWorld.resolveCircleBuildingCollision(playerX, playerZ, 0.55f)
        if (col[2] > 0.5f) {
            // Smooth wall-sliding along buildings instead of sticking!
            val vn = playerVx * col[3] + playerVz * col[4]
            if (vn < 0f) {
                playerVx -= col[3] * vn
                playerVz -= col[4] * vn
            }
        }
        playerX = col[0]; playerZ = col[1]

        // Coyote time + Jump buffering so jumps NEVER feel missed or delayed!
        if (playerGrounded) {
            coyoteTimer = 0.13f
        } else if (coyoteTimer > 0f) {
            coyoteTimer = (coyoteTimer - realDt).coerceAtLeast(0f)
        }
        if (jumpBufferTimer > 0f && coyoteTimer > 0f) {
            playerVy = 10.2f
            playerGrounded = false
            coyoteTimer = 0f
            jumpBufferTimer = 0f
        }

        val groundY = CityWorld.getGroundHeight(playerX, playerZ)
        if (!playerGrounded || playerY > groundY + 0.06f) {
            playerVy -= 22f * dt
            playerY += playerVy * dt
            if (playerY <= groundY) {
                playerY = groundY; playerVy = 0f; playerGrounded = true
            }
        } else {
            playerY = groundY; playerVy = 0f; playerGrounded = true
        }

        if (playerRecoil > 0f) playerRecoil = (playerRecoil - realDt * 6f).coerceAtLeast(0f)
        if (fireCooldown > 0f) fireCooldown -= realDt
        if (reloadTimer > 0f) {
            reloadTimer -= realDt
            if (reloadTimer <= 0f) ammo = currentWeapon.magSize
        }
        if (firePressed && fireCooldown <= 0f && reloadTimer <= 0f) {
            fireWeapon()
        }
    }

    private fun fireWeapon() {
        val w = currentWeapon
        if (ammo <= 0) { reloadTimer = 1.0f; return }
        ammo--
        fireCooldown = w.fireInterval
        playerRecoil = 1.0f
        camShake = if (w == WeaponType.SHOTGUN) 0.30f else 0.14f
        audio.playShot(pitch = if (w == WeaponType.SHOTGUN) 0.55f else if (w == WeaponType.CARBINE) 1.25f else 1.0f)

        // Smart soft auto-aim toward closest hostile in front cone
        var baseYaw = playerYaw
        var bestTarget: Pedestrian? = null
        var bestDist = w.range
        for (p in pedestrians) {
            if (!p.alive || !p.isHostile) continue
            val d = hypot(p.x - playerX, p.z - playerZ)
            if (d < bestDist) {
                val angDiff = abs(wrapAngle(atan2(p.x - playerX, p.z - playerZ) - playerYaw))
                if (angDiff < 0.78f) { bestDist = d; bestTarget = p }
            }
        }
        if (bestTarget != null) {
            baseYaw = atan2(bestTarget.x - playerX, bestTarget.z - playerZ)
            playerYaw = baseYaw
        }

        val sx = playerX + sin(baseYaw) * 0.8f
        val sy = playerY + 1.38f
        val sz = playerZ + cos(baseYaw) * 0.8f

        repeat(w.pellets) {
            val spreadYaw = baseYaw + (rnd.nextFloat() - 0.5f) * w.spread * 2f
            val fx = sin(spreadYaw)
            val fz = cos(spreadYaw)
            var hitX = sx + fx * w.range
            var hitZ = sz + fz * w.range
            for (p in pedestrians) {
                if (!p.alive) continue
                val dx = p.x - sx; val dz = p.z - sz
                val proj = dx * fx + dz * fz
                if (proj in 0f..w.range) {
                    val perp = abs(dx * fz - dz * fx)
                    if (perp < 1.2f) {
                        p.health -= w.damage
                        hitX = p.x; hitZ = p.z
                        spawnBurst(p.x, p.y + 1.2f, p.z, 6, w.tracerR, w.tracerG, w.tracerB, 5.5f)
                        if (p.health <= 0f) {
                            p.alive = false
                            if (p.isHostile) addCash(350) else addWantedHeat(1)
                        }
                        break
                    }
                }
            }
            tracers.add(BulletTracer(sx, sy, sz, hitX, sy - 0.08f, hitZ, 0.11f, w.tracerR, w.tracerG, w.tracerB))
        }

        for (p in pedestrians) {
            if (hypot(p.x - playerX, p.z - playerZ) < 26f && !p.isHostile) p.fleeing = true
        }
        addWantedHeat(1, onlyIfZero = true)
        spawnBurst(sx, sy, sz, 4, w.tracerR, w.tracerG, w.tracerB, 4f)
        if (ammo == 0) reloadTimer = 1.0f
    }

    private fun updatePlayerVehicle(v: Vehicle, dt: Float) {
        val model = v.model
        val surface = CityWorld.getSurfaceType(v.x, v.z)
        val fwdX = sin(v.yaw); val fwdZ = cos(v.yaw)
        val rightX = cos(v.yaw); val rightZ = -sin(v.yaw)

        val rawSteer = (if (steerLeft) -1f else 0f) + (if (steerRight) 1f else 0f) + joyX
        val steerInput = rawSteer.coerceIn(-1f, 1f)
        v.steerAngle += (steerInput * 0.56f - v.steerAngle) * (dt * 11f).coerceAtMost(1f)

        val throttle = if (gasPressed) 1f else if (joyY < -0.25f) (-joyY).coerceAtMost(1f) else 0f
        val brake = if (brakePressed) 1f else if (joyY > 0.25f) joyY.coerceAtMost(1f) else 0f
        v.braking = brake > 0.1f

        val wantsNos = nosPressed && nosLevel > 0.05f && throttle > 0.1f
        v.nosActive = wantsNos
        if (wantsNos) {
            nosLevel = (nosLevel - dt * 0.32f).coerceAtLeast(0f)
            val exX = v.x - fwdX * (model.length * 0.52f)
            val exZ = v.z - fwdZ * (model.length * 0.52f)
            spawnParticle(exX + rightX * 0.45f, v.y + 0.38f, exZ + rightZ * 0.45f, -fwdX * 9f, 0.4f, -fwdZ * 9f, 0.38f, 0.18f, 0.85f, 1.0f, 0.18f)
            spawnParticle(exX - rightX * 0.45f, v.y + 0.38f, exZ - rightZ * 0.45f, -fwdX * 9f, 0.4f, -fwdZ * 9f, 0.38f, 1.0f, 0.52f, 0.18f, 0.16f)
        } else {
            nosLevel = (nosLevel + dt * 0.12f).coerceAtMost(1f)
        }

        var fwdSpeed = v.vx * fwdX + v.vz * fwdZ
        var latSpeed = v.vx * rightX + v.vz * rightZ

        // Surface physics modifiers: Sand & Grass drag, Wet asphalt slick drift!
        val surfaceDrag = when (surface) {
            SurfaceType.SAND -> 1.85f
            SurfaceType.GRASS -> 1.5f
            else -> 1.2f
        }
        val surfaceGripMult = when (surface) {
            SurfaceType.SAND -> 0.58f
            SurfaceType.GRASS -> 0.68f
            SurfaceType.ASPHALT, SurfaceType.SIDEWALK -> 1.0f - rainWetness * 0.42f
            else -> 0.9f
        }

        val maxSpd = if (wantsNos) model.maxSpeed * 1.35f else model.maxSpeed * (if (surface == SurfaceType.SAND) 0.78f else 1f)
        val accMult = if (wantsNos) 1.8f else 1.0f
        if (throttle > 0f) fwdSpeed += model.accel * throttle * accMult * dt
        if (brake > 0f) {
            if (fwdSpeed > 1.5f) fwdSpeed -= model.brake * brake * dt
            else fwdSpeed -= model.accel * 0.55f * brake * dt
        }
        if (throttle == 0f && brake == 0f) {
            fwdSpeed *= (1f - dt * surfaceDrag).coerceAtLeast(0f)
        }
        fwdSpeed = fwdSpeed.coerceIn(-18f, maxSpd)

        val steerFactor = (abs(fwdSpeed) / 14f).coerceIn(0f, 1f) * (if (fwdSpeed >= -0.1f) 1f else -1f)
        val driftBoostTurn = if (driftPressed) 1.4f else 1.0f
        v.yaw += steerInput * model.turnRate * driftBoostTurn * steerFactor * dt * (-1f)

        val isSliding = driftPressed || (abs(latSpeed) > 3.8f && abs(fwdSpeed) > 9f)
        v.drifting = isSliding && abs(fwdSpeed) > 7f && v.grounded
        val lateralGrip = (if (driftPressed) 1.65f else model.grip) * surfaceGripMult
        latSpeed *= (1f - lateralGrip * dt).coerceIn(0f, 1f)

        val nfx = sin(v.yaw); val nfz = cos(v.yaw)
        val nrx = cos(v.yaw); val nrz = -sin(v.yaw)
        v.vx = nfx * fwdSpeed + nrx * latSpeed
        v.vz = nfz * fwdSpeed + nrz * latSpeed
        v.speed = fwdSpeed
        v.wheelSpin += fwdSpeed * dt * 2.5f

        val targetPitch = (throttle * 0.048f - brake * 0.058f) * (if (wantsNos) 1.65f else 1f)
        val targetRoll = steerInput * (abs(fwdSpeed) / model.maxSpeed) * 0.09f
        v.pitchTilt += (targetPitch - v.pitchTilt) * (dt * 8f).coerceAtMost(1f)
        v.rollTilt += (targetRoll - v.rollTilt) * (dt * 8f).coerceAtMost(1f)

        // Realistic tire effects: Water spray in rain, golden dust on sand, white smoke on dry drift!
        val rearX = v.x - nfx * (model.length * 0.36f)
        val rearZ = v.z - nfz * (model.length * 0.36f)
        if (v.grounded && abs(fwdSpeed) > 10f && (rainWetness > 0.3f || surface == SurfaceType.SAND)) {
            if (rnd.nextFloat() > 0.45f) {
                val isSand = surface == SurfaceType.SAND
                val pr = if (isSand) 0.90f else 0.84f
                val pg = if (isSand) 0.78f else 0.92f
                val pb = if (isSand) 0.56f else 0.98f
                spawnParticle(rearX + nrx * 0.85f, v.y + 0.2f, rearZ + nrz * 0.85f, -nfx * 3f, 1.4f, -nfz * 3f, 0.42f, pr, pg, pb, 0.35f)
                spawnParticle(rearX - nrx * 0.85f, v.y + 0.2f, rearZ - nrz * 0.85f, -nfx * 3f, 1.4f, -nfz * 3f, 0.42f, pr, pg, pb, 0.35f)
            }
        }
        if (v.drifting) {
            activeDriftScore += abs(latSpeed) * dt * 24f
            if (rnd.nextFloat() > 0.28f) {
                spawnParticle(rearX + nrx * 0.85f, v.y + 0.14f, rearZ + nrz * 0.85f, (rnd.nextFloat() - 0.5f) * 1.4f, 1.1f, (rnd.nextFloat() - 0.5f) * 1.4f, 0.58f, 0.88f, 0.88f, 0.92f, 0.65f)
                spawnParticle(rearX - nrx * 0.85f, v.y + 0.14f, rearZ - nrz * 0.85f, (rnd.nextFloat() - 0.5f) * 1.4f, 1.1f, (rnd.nextFloat() - 0.5f) * 1.4f, 0.58f, 0.88f, 0.88f, 0.92f, 0.65f)
            }
        } else if (activeDriftScore > 40f) {
            val bonus = (activeDriftScore * 0.85f).toInt()
            if (bonus >= 50) {
                totalDriftBonus += bonus
                addCash(bonus)
                showBanner("DRIFT BONUS", "+$$bonus", 1.5f)
            }
            activeDriftScore = 0f
        }

        val prevGround = CityWorld.getGroundHeight(v.x, v.z)
        v.x += v.vx * dt
        v.z += v.vz * dt
        val newGround = CityWorld.getGroundHeight(v.x, v.z)

        if (v.grounded && newGround > prevGround + 0.04f && abs(fwdSpeed) > 8f) {
            v.y = newGround
            v.vy = ((newGround - prevGround) / dt).coerceIn(2f, 16f)
            v.grounded = true
        } else if (!v.grounded || v.y > newGround + 0.25f) {
            v.grounded = false
            v.vy -= 19.5f * dt
            v.y += v.vy * dt
            if (v.y <= newGround) {
                v.y = newGround
                if (v.vy < -6f) {
                    camShake = 0.30f
                    audio.playCrash(0.45f)
                    spawnBurst(v.x, v.y + 0.2f, v.z, 10, 1.0f, 0.85f, 0.45f, 4f)
                }
                v.vy = 0f; v.grounded = true
            }
        } else {
            v.y = newGround; v.vy = 0f; v.grounded = true
        }

        val col = CityWorld.resolveCircleBuildingCollision(v.x, v.z, model.width * 0.58f)
        if (col[2] > 0.5f) {
            v.x = col[0]; v.z = col[1]
            val impact = abs(v.vx * col[3] + v.vz * col[4])
            if (impact > 4.5f) {
                v.vx -= col[3] * impact * 1.35f; v.vz -= col[4] * impact * 1.35f
                v.vx *= 0.65f; v.vz *= 0.65f
                v.health = (v.health - impact * 0.55f).coerceAtLeast(10f)
                camShake = (impact / 28f).coerceIn(0.15f, 0.55f)
                audio.playCrash((impact / 25f).coerceIn(0.3f, 1f))
                spawnBurst(v.x - col[3] * 1.1f, v.y + 0.8f, v.z - col[4] * 1.1f, 10, 1.0f, 0.72f, 0.22f, 7f)
            }
        }

        for (other in vehicles) {
            if (other.id == v.id) continue
            val dx = v.x - other.x; val dz = v.z - other.z
            val minDist = (v.model.width + other.model.width) * 0.62f
            val distSq = dx * dx + dz * dz
            if (distSq < minDist * minDist && distSq > 1e-5f) {
                val dist = sqrt(distSq)
                val nx = dx / dist; val nz = dz / dist
                val push = (minDist - dist) * 0.5f
                v.x += nx * push; v.z += nz * push
                other.x -= nx * push; other.z -= nz * push
                val relSpeed = abs((v.vx - other.vx) * nx + (v.vz - other.vz) * nz)
                if (relSpeed > 3.5f) {
                    other.vx -= nx * relSpeed * 0.7f; other.vz -= nz * relSpeed * 0.7f
                    v.vx += nx * relSpeed * 0.35f; v.vz += nz * relSpeed * 0.35f
                    camShake = 0.32f
                    audio.playCrash((relSpeed / 22f).coerceIn(0.35f, 1f))
                    spawnBurst((v.x + other.x) * 0.5f, v.y + 0.8f, (v.z + other.z) * 0.5f, 12, 1.0f, 0.75f, 0.25f, 8f)
                    if (other.model.isPolice) addWantedHeat(1)
                    else if (relSpeed > 16f && rnd.nextFloat() > 0.6f) addWantedHeat(1, onlyIfZero = true)
                }
            }
        }

        if (v.health < v.model.maxHealth * 0.38f && rnd.nextFloat() > 0.6f) {
            spawnParticle(v.x + nfx * 1.4f, v.y + 1.0f, v.z + nfz * 1.4f, 0f, 2.2f, 0f, 0.65f, 0.22f, 0.22f, 0.26f, 0.9f)
        }
        playerX = v.x; playerY = v.y; playerZ = v.z; playerYaw = v.yaw
    }

    private fun updateTrafficAi(dt: Float) {
        for (v in vehicles) {
            if (!v.isAiTraffic || v.id == activeVehicle?.id) continue
            val fx = sin(v.yaw); val fz = cos(v.yaw)
            val blocked = hypot(v.x + fx * 8f - playerX, v.z + fz * 8f - playerZ) < 6.0f
            val targetSpd = if (blocked) 0f else v.aiCruiseSpeed
            v.speed += (targetSpd - v.speed) * (dt * 3f).coerceAtMost(1f)
            v.vx = fx * v.speed; v.vz = fz * v.speed
            v.x += v.vx * dt; v.z += v.vz * dt
            v.wheelSpin += v.speed * dt * 2.5f
            v.y = CityWorld.getGroundHeight(v.x, v.z)
            if (v.targetAxisX) {
                if (v.x > 110f) v.x = -190f
                if (v.x < -195f) v.x = 104f
            } else {
                if (v.z > 175f) v.z = -175f
                if (v.z < -175f) v.z = 175f
            }
        }
    }

    private fun updatePoliceSystem(dt: Float) {
        if (wantedStars > 0) {
            policeAlertFlash = sin(realTime * 9f) * 0.5f + 0.5f
            val activePol = vehicles.count { it.isPoliceActive && it.id != activeVehicle?.id }
            val desired = min(3, wantedStars)
            policeSpawnTimer -= dt
            if (activePol < desired && policeSpawnTimer <= 0f) {
                policeSpawnTimer = 4.0f
                val ang = rnd.nextFloat() * 6.28f
                val sx = (playerX + cos(ang) * 58f).coerceIn(-180f, 120f)
                val sz = (playerZ + sin(ang) * 58f).coerceIn(-160f, 160f)
                val safe = CityWorld.resolveCircleBuildingCollision(sx, sz, 2.5f)
                vehicles.add(Vehicle(nextId++, VehicleModel.VPD_CRUISER, safe[0], CityWorld.getGroundHeight(safe[0], safe[1]), safe[1], atan2(playerX - safe[0], playerZ - safe[1]), colorR = 0.12f, colorG = 0.14f, colorB = 0.18f, isPoliceActive = true))
            }

            var closestPolDist = 999f
            for (v in vehicles) {
                if (!v.isPoliceActive || v.id == activeVehicle?.id) continue
                v.sirenPhase += realTime.let { dt * 11f }
                val dx = playerX - v.x; val dz = playerZ - v.z
                val dist = hypot(dx, dz)
                closestPolDist = min(closestPolDist, dist)
                val targetYaw = atan2(dx, dz)
                v.yaw = lerpAngle(v.yaw, targetYaw, dt * 2.8f)
                val chaseSpeed = if (dist > 7f) (18f + wantedStars * 2.5f).coerceAtMost(30f) else 6f
                v.speed += (chaseSpeed - v.speed) * (dt * 2.5f).coerceAtMost(1f)
                v.vx = sin(v.yaw) * v.speed; v.vz = cos(v.yaw) * v.speed
                v.x += v.vx * dt; v.z += v.vz * dt
                val col = CityWorld.resolveCircleBuildingCollision(v.x, v.z, 1.8f)
                v.x = col[0]; v.z = col[1]
                v.y = CityWorld.getGroundHeight(v.x, v.z)
                v.wheelSpin += v.speed * dt * 2.5f
                if (dist < 4.2f && activeVehicle == null) applyPlayerDamage(dt * 12f)
            }

            if (closestPolDist > 64f) {
                wantedDecayTimer += dt
                if (wantedDecayTimer >= 10f) {
                    wantedDecayTimer = 0f
                    wantedStars = (wantedStars - 1).coerceAtLeast(0)
                    if (wantedStars == 0) {
                        vehicles.forEach { it.isPoliceActive = false }
                        addCash(600)
                        audio.playFanfare()
                        showBanner("ESCAPED!", "Wanted Cleared • +$600", 2.8f)
                    }
                }
            } else {
                wantedDecayTimer = (wantedDecayTimer - dt * 0.5f).coerceAtLeast(0f)
            }
        } else {
            policeAlertFlash = 0f
            vehicles.forEach { if (it.isPoliceActive) it.isPoliceActive = false }
        }
    }

    private fun updatePedestrians(dt: Float) {
        for (p in pedestrians) {
            if (!p.alive) continue
            if (p.isHostile) {
                val dx = playerX - p.x; val dz = playerZ - p.z
                val d = hypot(dx, dz)
                p.yaw = atan2(dx, dz)
                if (d > 10f && d < 52f) {
                    p.x += sin(p.yaw) * p.speed * dt
                    p.z += cos(p.yaw) * p.speed * dt
                    p.walkPhase += dt * 7.5f
                }
                p.fireCooldown -= dt
                if (d < 36f && p.fireCooldown <= 0f) {
                    p.fireCooldown = 1.5f + rnd.nextFloat() * 0.8f
                    tracers.add(BulletTracer(p.x, p.y + 1.35f, p.z, playerX, playerY + 1.1f, playerZ, 0.14f, 1.0f, 0.28f, 0.28f))
                    applyPlayerDamage(7f)
                    audio.playShot(1.05f)
                }
            } else if (p.fleeing || weather.rainIntensity > 0.6f) {
                val speedMult = if (p.fleeing) 4.8f else 2.9f // hustle in rain!
                if (p.fleeing) {
                    val dx = p.x - playerX; val dz = p.z - playerZ
                    val d = hypot(dx, dz).coerceAtLeast(0.1f)
                    if (d > 38f) p.fleeing = false
                    else {
                        p.yaw = atan2(dx, dz)
                        p.x += (dx / d) * speedMult * dt
                        p.z += (dz / d) * speedMult * dt
                        p.walkPhase += dt * 11f
                    }
                } else {
                    p.z += p.patrolDir * speedMult * dt
                    if (p.z > p.patrolMax) { p.patrolDir = -1f; p.yaw = PI.toFloat() }
                    if (p.z < p.patrolMin) { p.patrolDir = 1f; p.yaw = 0f }
                    p.walkPhase += dt * 8.2f
                }
            } else {
                p.z += p.patrolDir * p.speed * dt
                if (p.z > p.patrolMax) { p.patrolDir = -1f; p.yaw = PI.toFloat() }
                if (p.z < p.patrolMin) { p.patrolDir = 1f; p.yaw = 0f }
                p.walkPhase += dt * 5.2f
            }
            val safe = CityWorld.resolveCircleBuildingCollision(p.x, p.z, 0.45f)
            p.x = safe[0]; p.z = safe[1]
            p.y = CityWorld.getGroundHeight(p.x, p.z)
        }
    }

    private fun updatePickups(dt: Float) {
        val reach = if (activeVehicle != null) 4.4f else 2.8f
        for (pk in pickups) {
            if (!pk.active) {
                pk.respawnTimer -= dt
                if (pk.respawnTimer <= 0f) pk.active = true
                continue
            }
            if (hypot(pk.x - playerX, pk.z - playerZ) < reach) {
                pk.active = false; pk.respawnTimer = 25f
                audio.playChime()
                when (pk.type) {
                    PickupType.CASH -> {
                        addCash(pk.value)
                        spawnBurst(pk.x, 1.2f, pk.z, 10, 0.25f, 1.0f, 0.55f, 5f)
                    }
                    PickupType.HEALTH -> {
                        playerHealth = (playerHealth + pk.value).coerceAtMost(100f)
                        showBanner("MEDKIT", "Health Restored", 1.5f)
                    }
                    PickupType.ARMOR -> {
                        playerArmor = (playerArmor + pk.value).coerceAtMost(100f)
                        showBanner("ARMOR VEST", "Armor Restored", 1.5f)
                    }
                    PickupType.REPAIR -> {
                        activeVehicle?.let { it.health = it.model.maxHealth }
                        nosLevel = 1f
                        focusEnergy = 1f
                        showBanner("GARAGE REPAIR", "Car Fixed • NOS & Focus Full", 1.7f)
                    }
                }
            }
        }
    }

    private fun updateMissions(dt: Float) {
        val m = activeMission
        if (m == null) {
            nearMission = CityWorld.missions.firstOrNull { hypot(it.startX - playerX, it.startZ - playerZ) < 6.5f }
            nearMission?.let { if (hypot(it.startX - playerX, it.startZ - playerZ) < 3.8f) launchMission(it) }
            return
        }
        missionTimeRemaining -= dt
        if (missionTimeRemaining <= 0f) {
            activeMission = null
            showBanner("MISSION FAILED", "Time expired! Try again.", 2.8f)
            return
        }
        if (m.kind == MissionKind.SYNDICATE_TAKEDOWN) {
            if (pedestrians.count { it.alive && it.isHostile } == 0) completeActiveMission()
            return
        }
        val wp = m.waypoints.getOrNull(activeWaypointIndex) ?: return
        val dist = hypot(wp.first - playerX, wp.second - playerZ)
        val hitRad = if (activeVehicle != null) 7.5f else 4.5f
        if (dist < hitRad) {
            activeWaypointIndex++
            audio.playChime()
            spawnBurst(wp.first, 1.8f, wp.second, 14, 1.0f, 0.85f, 0.25f, 8f)
            if (activeWaypointIndex >= m.waypoints.size) completeActiveMission()
        }
    }

    private fun completeActiveMission() {
        val m = activeMission ?: return
        completedMissions++
        addCash(m.reward)
        activeMission = null
        applyWantedStars(0)
        vehicles.forEach { it.isPoliceActive = false }
        audio.playFanfare()
        showBanner("MISSION PASSED", "${m.title} • +$${m.reward}", 3.6f)
    }

    private fun updateParticles(dt: Float) {
        val it = particles.iterator()
        while (it.hasNext()) {
            val p = it.next()
            p.life -= dt
            if (p.life <= 0f) { it.remove(); continue }
            p.vy -= p.gravity * dt
            p.x += p.vx * dt; p.y += p.vy * dt; p.z += p.vz * dt
            p.alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
            p.size *= (1f + dt * 0.45f)
        }
    }

    private fun updateTracers(dt: Float) {
        val it = tracers.iterator()
        while (it.hasNext()) {
            val t = it.next()
            t.life -= dt
            if (t.life <= 0f) it.remove()
        }
    }

    private fun updateTitleCamera() {
        // Dramatic unobstructed low-angle GTA-6 trailer view sweeping Ocean Drive, Sunset GT, Ferris Wheel, Yachts & Art Deco neon!
        val t = realTime * 0.16f
        camX = 86f + sin(t) * 24f
        camZ = -22f + cos(t * 0.8f) * 14f
        camY = 10.5f + sin(t * 1.1f) * 2.5f
        camLookX = 64f
        camLookY = 4.5f
        camLookZ = 8f
    }

    private fun updateCamera(dt: Float) {
        val veh = activeVehicle
        if (veh != null) {
            val desiredYaw = veh.yaw + camOrbitOffset
            camYaw = lerpAngle(camYaw, desiredYaw, 1f - kotlin.math.exp(-8.5f * dt))
        }

        val dist: Float; val height: Float; val lookAhead: Float; val lookH: Float
        when (cameraMode) {
            CameraMode.CHASE_FAR -> {
                dist = if (veh != null) 9.8f + (abs(veh.speed) / 40f) * 2.2f else (6.0f + (playerSpeed / 16f) * 1.1f)
                height = if (veh != null) 3.6f else 2.4f
                lookAhead = if (veh != null) 4.4f else 2.2f
                lookH = if (veh != null) 1.4f else 1.55f
            }
            CameraMode.CHASE_CLOSE -> {
                dist = if (veh != null) 6.6f else 4.0f
                height = if (veh != null) 2.5f else 1.95f
                lookAhead = 3.5f
                lookH = 1.4f
            }
            CameraMode.HOOD -> {
                dist = if (veh != null) -0.9f else 0.2f
                height = if (veh != null) 1.55f else 1.72f
                lookAhead = 14f
                lookH = if (veh != null) 1.35f else 1.62f
            }
            CameraMode.AERIAL -> {
                dist = 18f; height = 24f; lookAhead = 2f; lookH = 1f
            }
        }

        val fx = sin(camYaw); val fz = cos(camYaw)
        var targetCamX = playerX - fx * dist
        var targetCamZ = playerZ - fz * dist
        // Keep camera cleanly outside buildings (anti-clip)
        if (cameraMode != CameraMode.AERIAL && cameraMode != CameraMode.HOOD) {
            val safe = CityWorld.resolveCircleBuildingCollision(targetCamX, targetCamZ, 0.85f)
            targetCamX = safe[0]
            targetCamZ = safe[1]
        }
        val pitchAdd = if (cameraMode == CameraMode.AERIAL || cameraMode == CameraMode.HOOD) 0f else (camPitch - 0.22f) * 6f
        val targetCamY = (playerY + height + pitchAdd).coerceAtLeast(CityWorld.getGroundHeight(targetCamX, targetCamZ) + 0.85f)

        val smooth = 1f - kotlin.math.exp(-(if (veh != null) 12f else 14f) * dt)
        camX += (targetCamX - camX) * smooth
        camY += (targetCamY - camY) * smooth
        camZ += (targetCamZ - camZ) * smooth

        val shakeX = if (camShake > 0f) (rnd.nextFloat() - 0.5f) * camShake else 0f
        val shakeY = if (camShake > 0f) (rnd.nextFloat() - 0.5f) * camShake else 0f
        camX += shakeX; camY += shakeY

        camLookX = playerX + fx * lookAhead
        camLookY = playerY + lookH
        camLookZ = playerZ + fz * lookAhead
    }

    private fun applyPlayerDamage(amount: Float) {
        if (playerArmor > 0f) {
            val absorbed = min(playerArmor, amount)
            playerArmor -= absorbed
            playerHealth -= (amount - absorbed) * 0.6f
        } else {
            playerHealth -= amount
        }
        camShake = 0.22f
        if (playerHealth <= 0f) {
            playerHealth = 0f
            slowMoActive = false
            phase = GamePhase.WASTED
            activeVehicle = null
            showBanner("WASTED", "Tap RESPAWN to jump back in", 4.0f)
        }
    }

    private fun addWantedHeat(starsAdd: Int, onlyIfZero: Boolean = false) {
        if (onlyIfZero && wantedStars > 0) return
        applyWantedStars((wantedStars + starsAdd).coerceAtMost(5))
    }

    private fun applyWantedStars(stars: Int) {
        wantedStars = stars.coerceIn(0, 5)
        wantedDecayTimer = 0f
    }

    private fun addCash(delta: Int) {
        cash = (cash + delta).coerceAtLeast(0)
        cashDeltaPopup = delta
        cashPopupSeq++
        onStatsChanged(cash, completedMissions, totalDriftBonus)
    }

    private fun showBanner(title: String, subtitle: String, duration: Float) {
        bannerTitle = title; bannerSubtitle = subtitle; bannerTimer = duration; bannerSeq++
    }

    private fun spawnParticle(
        x: Float, y: Float, z: Float,
        vx: Float, vy: Float, vz: Float,
        size: Float, r: Float, g: Float, b: Float,
        maxLife: Float, gravity: Float = 0f,
    ) {
        if (particles.size > 190) particles.removeAt(0)
        particles.add(Particle(x, y, z, vx, vy, vz, size, r, g, b, 1f, maxLife, maxLife, gravity))
    }

    private fun spawnBurst(x: Float, y: Float, z: Float, count: Int, r: Float, g: Float, b: Float, speed: Float) {
        repeat(count) {
            spawnParticle(x, y, z, (rnd.nextFloat() - 0.5f) * speed * 2f, rnd.nextFloat() * speed + 1.2f, (rnd.nextFloat() - 0.5f) * speed * 2f, 0.22f + rnd.nextFloat() * 0.2f, r, g, b, 0.35f + rnd.nextFloat() * 0.25f, gravity = 12f)
        }
    }

    private fun publishSnapshot(dt: Float) {
        snapshotTimer += dt
        if (snapshotTimer < 0.05f) return
        snapshotTimer = 0f

        val veh = activeVehicle
        val nearVeh = if (veh == null) findNearestVehicle(7.2f)?.model?.displayName else null
        val spdMs = if (veh != null) abs(veh.speed) else playerSpeed
        val mph = (spdMs * 2.45f).toInt()
        val gear = (mph / 22 + 1).coerceIn(1, 6)
        val rpmNorm = ((mph % 22) / 22f * 0.72f + 0.22f).coerceIn(0.18f, 1f)

        val blips = ArrayList<MinimapBlip>(46)
        // Iconic landmarks (Ferris Wheel + Yachts)
        blips.add(MinimapBlip(CityWorld.FERRIS_X, CityWorld.FERRIS_Z, 6))
        for (y in CityWorld.yachts) blips.add(MinimapBlip(y.x, y.z, 6))
        for (v in vehicles) {
            if (v.id == veh?.id) continue
            blips.add(MinimapBlip(v.x, v.z, if (v.isPoliceActive) 1 else 0))
        }
        for (m in CityWorld.missions) {
            if (activeMission?.id != m.id) blips.add(MinimapBlip(m.startX, m.startZ, 2))
        }
        activeMission?.let { m ->
            if (m.kind == MissionKind.SYNDICATE_TAKEDOWN) {
                pedestrians.filter { it.alive && it.isHostile }.forEach { blips.add(MinimapBlip(it.x, it.z, 4)) }
            } else {
                m.waypoints.getOrNull(activeWaypointIndex)?.let { wp -> blips.add(MinimapBlip(wp.first, wp.second, 5)) }
            }
        }
        for (pk in pickups) {
            if (pk.active && hypot(pk.x - playerX, pk.z - playerZ) < 120f) blips.add(MinimapBlip(pk.x, pk.z, 3))
        }

        val missionObj = activeMission?.let { m ->
            if (m.kind == MissionKind.SYNDICATE_TAKEDOWN) "Targets remaining: ${pedestrians.count { it.alive && it.isHostile }}"
            else "Checkpoint ${activeWaypointIndex + 1}/${m.waypoints.size}"
        }

        snapshot = HudSnapshot(
            phase = phase,
            timeOfDay = timeOfDay,
            weather = weather,
            rainWetness = rainWetness,
            lightningFlash = lightningFlash,
            cameraMode = cameraMode,
            inVehicle = veh != null,
            vehicleName = veh?.model?.displayName ?: "",
            vehicleHealth = if (veh != null) (veh.health / veh.model.maxHealth).coerceIn(0f, 1f) else 1f,
            speedMph = mph,
            gear = gear,
            rpmNorm = rpmNorm,
            nosLevel = nosLevel,
            drifting = veh?.drifting == true,
            nearVehicleName = nearVeh,
            playerHealth = playerHealth,
            playerArmor = playerArmor,
            focusEnergy = focusEnergy,
            slowMoActive = slowMoActive,
            dashCooldownNorm = (1f - dashCooldown / 3.2f).coerceIn(0f, 1f),
            weapon = currentWeapon,
            cash = cash,
            cashDeltaPopup = cashDeltaPopup,
            cashPopupSeq = cashPopupSeq,
            ammo = ammo,
            maxAmmo = currentWeapon.magSize,
            wantedStars = wantedStars,
            policeAlertFlash = policeAlertFlash,
            evadeTimerNorm = (wantedDecayTimer / 10f).coerceIn(0f, 1f),
            activeMissionTitle = activeMission?.title,
            activeMissionObjective = missionObj,
            missionTimeRemaining = missionTimeRemaining.coerceAtLeast(0f),
            nearMissionTitle = nearMission?.title,
            nearMissionReward = nearMission?.reward ?: 0,
            bannerTitle = bannerTitle,
            bannerSubtitle = bannerSubtitle,
            bannerSeq = bannerSeq,
            districtName = CityWorld.getDistrictName(playerX, playerZ),
            surfaceName = CityWorld.getSurfaceType(playerX, playerZ).name,
            playerX = playerX,
            playerZ = playerZ,
            playerYaw = playerYaw,
            camYaw = camYaw,
            blips = blips,
            radioOn = audio.radioEnabled,
            muted = audio.muted,
            fps = currentFps,
            totalDriftBonus = totalDriftBonus,
            completedMissions = completedMissions,
        )
    }

    private fun wrapAngle(a: Float): Float {
        var r = a
        while (r > PI) r -= (2f * PI.toFloat())
        while (r < -PI) r += (2f * PI.toFloat())
        return r
    }

    private fun lerpAngle(a: Float, b: Float, t: Float): Float {
        val diff = wrapAngle(b - a)
        return a + diff * t.coerceIn(0f, 1f)
    }
}
