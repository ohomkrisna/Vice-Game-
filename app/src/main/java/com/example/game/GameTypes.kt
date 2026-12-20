package com.example.game

import androidx.compose.runtime.Immutable

enum class GamePhase {
    TITLE,
    PLAYING,
    PAUSED,
    WASTED,
}

enum class WeatherType(
    val displayName: String,
    val targetWetness: Float,
    val rainIntensity: Float,
    val fogMultiplier: Float,
    val ambientDim: Float,
    val hasLightning: Boolean = false,
) {
    CLEAR("Clear", 0.0f, 0.0f, 1.0f, 1.0f),
    COASTAL_FOG("Mist", 0.25f, 0.0f, 2.15f, 0.88f),
    TROPICAL_RAIN("Rain", 0.85f, 0.72f, 1.48f, 0.72f),
    THUNDERSTORM("Storm", 1.0f, 1.0f, 1.78f, 0.56f, hasLightning = true),
}

enum class WeaponType(
    val displayName: String,
    val shortName: String,
    val magSize: Int,
    val fireInterval: Float,
    val damage: Float,
    val range: Float,
    val pellets: Int,
    val spread: Float,
    val tracerR: Float,
    val tracerG: Float,
    val tracerB: Float,
) {
    PISTOL("9mm Tactical", "PISTOL", 18, 0.22f, 34f, 52f, 1, 0.015f, 1.0f, 0.88f, 0.35f),
    CARBINE("V-Spec SMG", "SMG", 32, 0.095f, 24f, 58f, 1, 0.045f, 0.24f, 0.94f, 1.0f),
    SHOTGUN("EMP Breacher", "SHOTGUN", 8, 0.58f, 26f, 30f, 5, 0.14f, 1.0f, 0.48f, 0.20f),
}

enum class SurfaceType {
    ASPHALT,
    SIDEWALK,
    SAND,
    GRASS,
    WOOD,
    WATER,
}

enum class TimeOfDay(
    val displayName: String,
    val skyZenith: FloatArray,
    val skyHorizon: FloatArray,
    val fogColor: FloatArray,
    val sunColor: FloatArray,
    val sunDir: FloatArray,
    val ambientSky: FloatArray,
    val ambientGround: FloatArray,
    val fogDensity: Float,
    val nightFactor: Float,
    val sunDiscColor: FloatArray,
    val oceanDeep: FloatArray,
    val oceanShallow: FloatArray,
) {
    GOLDEN_HOUR(
        displayName = "Golden Hour",
        skyZenith = floatArrayOf(0.14f, 0.16f, 0.44f),
        skyHorizon = floatArrayOf(1.00f, 0.54f, 0.34f),
        fogColor = floatArrayOf(0.95f, 0.56f, 0.40f),
        sunColor = floatArrayOf(1.00f, 0.76f, 0.46f),
        sunDir = floatArrayOf(0.84f, 0.22f, -0.48f),
        ambientSky = floatArrayOf(0.56f, 0.50f, 0.66f),
        ambientGround = floatArrayOf(0.42f, 0.30f, 0.24f),
        fogDensity = 0.0018f,
        nightFactor = 0.36f,
        sunDiscColor = floatArrayOf(1.0f, 0.88f, 0.52f),
        oceanDeep = floatArrayOf(0.03f, 0.22f, 0.38f),
        oceanShallow = floatArrayOf(0.10f, 0.65f, 0.72f),
    ),
    MIAMI_DAY(
        displayName = "Miami Day",
        skyZenith = floatArrayOf(0.12f, 0.46f, 0.92f),
        skyHorizon = floatArrayOf(0.68f, 0.90f, 0.99f),
        fogColor = floatArrayOf(0.70f, 0.88f, 0.96f),
        sunColor = floatArrayOf(1.00f, 0.98f, 0.90f),
        sunDir = floatArrayOf(0.55f, 0.74f, 0.38f),
        ambientSky = floatArrayOf(0.54f, 0.66f, 0.78f),
        ambientGround = floatArrayOf(0.38f, 0.35f, 0.28f),
        fogDensity = 0.0016f,
        nightFactor = 0.0f,
        sunDiscColor = floatArrayOf(1.0f, 0.98f, 0.85f),
        oceanDeep = floatArrayOf(0.02f, 0.36f, 0.60f),
        oceanShallow = floatArrayOf(0.08f, 0.80f, 0.86f),
    ),
    NEON_SUNSET(
        displayName = "Neon Dusk",
        skyZenith = floatArrayOf(0.10f, 0.06f, 0.28f),
        skyHorizon = floatArrayOf(0.96f, 0.26f, 0.58f),
        fogColor = floatArrayOf(0.56f, 0.18f, 0.44f),
        sunColor = floatArrayOf(1.00f, 0.44f, 0.68f),
        sunDir = floatArrayOf(0.92f, 0.14f, -0.36f),
        ambientSky = floatArrayOf(0.34f, 0.18f, 0.44f),
        ambientGround = floatArrayOf(0.20f, 0.10f, 0.24f),
        fogDensity = 0.0029f,
        nightFactor = 0.84f,
        sunDiscColor = floatArrayOf(1.0f, 0.45f, 0.62f),
        oceanDeep = floatArrayOf(0.04f, 0.10f, 0.28f),
        oceanShallow = floatArrayOf(0.40f, 0.24f, 0.58f),
    ),
    MIDNIGHT_VICE(
        displayName = "Midnight",
        skyZenith = floatArrayOf(0.02f, 0.03f, 0.10f),
        skyHorizon = floatArrayOf(0.10f, 0.13f, 0.30f),
        fogColor = floatArrayOf(0.06f, 0.08f, 0.22f),
        sunColor = floatArrayOf(0.46f, 0.62f, 0.92f),
        sunDir = floatArrayOf(-0.45f, 0.68f, -0.58f),
        ambientSky = floatArrayOf(0.18f, 0.22f, 0.38f),
        ambientGround = floatArrayOf(0.10f, 0.09f, 0.18f),
        fogDensity = 0.0033f,
        nightFactor = 1.0f,
        sunDiscColor = floatArrayOf(0.84f, 0.90f, 1.0f),
        oceanDeep = floatArrayOf(0.01f, 0.04f, 0.14f),
        oceanShallow = floatArrayOf(0.06f, 0.24f, 0.38f),
    );
}

enum class CameraMode(val label: String) {
    CHASE_FAR("CHASE"),
    CHASE_CLOSE("CLOSE"),
    HOOD("HOOD"),
    AERIAL("DRONE"),
}

enum class VehicleModel(
    val displayName: String,
    val length: Float,
    val width: Float,
    val height: Float,
    val maxSpeed: Float,
    val accel: Float,
    val brake: Float,
    val turnRate: Float,
    val grip: Float,
    val mass: Float,
    val maxHealth: Float,
    val isPolice: Boolean = false,
) {
    SUNSET_GT("Sunset GT", 4.6f, 2.05f, 1.24f, 47f, 25f, 32f, 2.65f, 7.8f, 1.25f, 130f),
    V8_STALLION("V8 Stallion", 4.8f, 2.10f, 1.38f, 42f, 22f, 28f, 2.4f, 6.5f, 1.5f, 155f),
    PALM_SPYDER("Palm Spyder", 4.4f, 2.02f, 1.15f, 44f, 23f, 30f, 2.8f, 7.6f, 1.15f, 120f),
    COASTAL_TITAN("Coastal SUV", 5.0f, 2.24f, 1.88f, 36f, 18f, 25f, 2.1f, 7.0f, 2.2f, 220f),
    VPD_CRUISER("VPD Cruiser", 4.75f, 2.08f, 1.46f, 43f, 23f, 29f, 2.55f, 7.4f, 1.6f, 170f, isPolice = true),
    METRO_VAN("Metro Van", 5.4f, 2.26f, 2.28f, 30f, 13f, 21f, 1.85f, 6.4f, 2.6f, 240f),
}

enum class PickupType { CASH, HEALTH, ARMOR, REPAIR }

enum class MissionKind {
    CHECKPOINT_RACE,
    STUNT_RUN,
    GETAWAY_ESCAPE,
    SYNDICATE_TAKEDOWN,
}

data class MissionDef(
    val id: String,
    val title: String,
    val subtitle: String,
    val kind: MissionKind,
    val reward: Int,
    val startX: Float,
    val startZ: Float,
    val waypoints: List<Pair<Float, Float>>,
    val timeLimitSec: Float,
)

data class Vehicle(
    val id: Int,
    val model: VehicleModel,
    var x: Float,
    var y: Float,
    var z: Float,
    var yaw: Float,
    var speed: Float = 0f,
    var vx: Float = 0f,
    var vz: Float = 0f,
    var vy: Float = 0f,
    var steerAngle: Float = 0f,
    var wheelSpin: Float = 0f,
    var pitchTilt: Float = 0f,
    var rollTilt: Float = 0f,
    var colorR: Float,
    var colorG: Float,
    var colorB: Float,
    var health: Float = model.maxHealth,
    var braking: Boolean = false,
    var drifting: Boolean = false,
    var nosActive: Boolean = false,
    var isAiTraffic: Boolean = false,
    var isPoliceActive: Boolean = false,
    var targetAxisX: Boolean = true,
    var dirSign: Float = 1f,
    var aiCruiseSpeed: Float = 13f,
    var sirenPhase: Float = 0f,
    var grounded: Boolean = true,
    var hornCooldown: Float = 0f,
)

data class Pedestrian(
    val id: Int,
    var x: Float,
    var y: Float = 0.16f,
    var z: Float,
    var yaw: Float,
    var speed: Float,
    var walkPhase: Float,
    val shirtR: Float,
    val shirtG: Float,
    val shirtB: Float,
    val pantsR: Float,
    val pantsG: Float,
    val pantsB: Float,
    val skinR: Float = 0.88f,
    val skinG: Float = 0.70f,
    val skinB: Float = 0.56f,
    val hairR: Float = 0.14f,
    val hairG: Float = 0.10f,
    val hairB: Float = 0.08f,
    val hairStyle: Int = 0, // 0=short, 1=ponytail/long, 2=cap/helmet, 3=aviator+slick
    val hasGlasses: Boolean = false,
    val isPoliceOfficer: Boolean = false,
    var isHostile: Boolean = false,
    var health: Float = 55f,
    var alive: Boolean = true,
    var fleeing: Boolean = false,
    var fireCooldown: Float = 1.4f,
    var patrolAxisX: Boolean = true,
    var patrolDir: Float = 1f,
    var patrolMin: Float = -60f,
    var patrolMax: Float = 60f,
)

data class WorldPickup(
    val id: Int,
    val type: PickupType,
    val x: Float,
    val z: Float,
    var active: Boolean = true,
    var respawnTimer: Float = 0f,
    val value: Int = 250,
)

data class Particle(
    var x: Float,
    var y: Float,
    var z: Float,
    var vx: Float,
    var vy: Float,
    var vz: Float,
    var size: Float,
    var r: Float,
    var g: Float,
    var b: Float,
    var alpha: Float,
    var life: Float,
    var maxLife: Float,
    var gravity: Float = 0f,
)

data class BulletTracer(
    var x1: Float,
    var y1: Float,
    var z1: Float,
    var x2: Float,
    var y2: Float,
    var z2: Float,
    var life: Float,
    var r: Float,
    var g: Float,
    var b: Float,
)

data class PaintSwatch(
    val name: String,
    val r: Float,
    val g: Float,
    val b: Float,
    val cost: Int,
    val hex: Long,
)

val GARAGE_SWATCHES = listOf(
    PaintSwatch("Sunset Coral", 0.98f, 0.36f, 0.32f, 0, 0xFFFA5C52),
    PaintSwatch("Miami Aqua", 0.14f, 0.86f, 0.84f, 200, 0xFF24DBD6),
    PaintSwatch("Electric Gold", 0.98f, 0.78f, 0.18f, 300, 0xFFFAC72E),
    PaintSwatch("Obsidian", 0.10f, 0.11f, 0.15f, 250, 0xFF1A1C26),
    PaintSwatch("Candy Magenta", 0.92f, 0.20f, 0.62f, 350, 0xFFEB339E),
    PaintSwatch("Pearl White", 0.94f, 0.94f, 0.96f, 200, 0xFFF0F0F5),
)

@Immutable
data class MinimapBlip(
    val x: Float,
    val z: Float,
    val kind: Int, // 0=car, 1=police, 2=mission, 3=pickup, 4=hostile, 5=active_target, 6=landmark
)

@Immutable
data class HudSnapshot(
    val phase: GamePhase = GamePhase.TITLE,
    val timeOfDay: TimeOfDay = TimeOfDay.GOLDEN_HOUR,
    val weather: WeatherType = WeatherType.CLEAR,
    val rainWetness: Float = 0f,
    val lightningFlash: Float = 0f,
    val cameraMode: CameraMode = CameraMode.CHASE_FAR,
    val inVehicle: Boolean = false,
    val vehicleName: String = "",
    val vehicleHealth: Float = 1f,
    val speedMph: Int = 0,
    val gear: Int = 1,
    val rpmNorm: Float = 0f,
    val nosLevel: Float = 1f,
    val drifting: Boolean = false,
    val nearVehicleName: String? = null,
    val playerHealth: Float = 100f,
    val playerArmor: Float = 100f,
    val focusEnergy: Float = 1f,
    val slowMoActive: Boolean = false,
    val dashCooldownNorm: Float = 1f,
    val weapon: WeaponType = WeaponType.PISTOL,
    val cash: Int = 2500,
    val cashDeltaPopup: Int = 0,
    val cashPopupSeq: Int = 0,
    val ammo: Int = 18,
    val maxAmmo: Int = 18,
    val wantedStars: Int = 0,
    val policeAlertFlash: Float = 0f,
    val evadeTimerNorm: Float = 0f,
    val activeMissionTitle: String? = null,
    val activeMissionObjective: String? = null,
    val missionTimeRemaining: Float = 0f,
    val nearMissionTitle: String? = null,
    val nearMissionReward: Int = 0,
    val bannerTitle: String? = null,
    val bannerSubtitle: String? = null,
    val bannerSeq: Int = 0,
    val districtName: String = "OCEAN DRIVE",
    val surfaceName: String = "ASPHALT",
    val playerX: Float = 0f,
    val playerZ: Float = 0f,
    val playerYaw: Float = 0f,
    val camYaw: Float = 0f,
    val blips: List<MinimapBlip> = emptyList(),
    val radioOn: Boolean = true,
    val muted: Boolean = false,
    val fps: Int = 60,
    val totalDriftBonus: Int = 0,
    val completedMissions: Int = 0,
)
