package com.example.game

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

data class Building(
    val x: Float,
    val z: Float,
    val w: Float,
    val d: Float,
    val h: Float,
    val r: Float,
    val g: Float,
    val b: Float,
    val style: Int, // 0=glassBlue, 1=glassWarm, 2=artDeco/hotel, 3=concrete, 4=bank, 5=shop, 6=house
    val neonColor: FloatArray? = null,
    val hasCrown: Boolean = false,
    val hasBillboard: Boolean = false,
    val hasSign: Int = 0, // 0=none, 1=BANK, 2=SHOP, 3=HOTEL
)

data class PalmTree(
    val x: Float,
    val z: Float,
    val scale: Float,
    val yaw: Float,
    val swayPhase: Float,
)

data class StreetLamp(
    val x: Float,
    val z: Float,
    val yaw: Float,
)

data class TrafficSignal(
    val x: Float,
    val z: Float,
    val yaw: Float,
    val axisX: Boolean,
)

data class BeachUmbrella(
    val x: Float,
    val z: Float,
    val r: Float,
    val g: Float,
    val b: Float,
)

data class LifeguardTower(
    val x: Float,
    val z: Float,
    val r: Float,
    val g: Float,
    val b: Float,
)

data class StuntRamp(
    val x: Float,
    val z: Float,
    val yaw: Float, // direction of ramp launch (+Z local goes UP)
    val width: Float = 6.4f,
    val length: Float = 9.0f,
    val height: Float = 2.4f,
)

data class AabbCollider(
    val minX: Float,
    val maxX: Float,
    val minZ: Float,
    val maxZ: Float,
    val height: Float,
)

data class YachtLandmark(
    val x: Float,
    val z: Float,
    val yaw: Float,
    val scale: Float,
    val bobPhase: Float,
)

object CityWorld {
    const val WORLD_HALF = 220f
    const val ROAD_HALF = 8.0f
    const val ROAD_WIDTH = 16.0f
    const val BEACH_START_X = 96f
    const val OCEAN_START_X = 148f

    // Iconic Landmarks
    const val FERRIS_X = 91f
    const val FERRIS_Z = -48f
    const val FERRIS_RADIUS = 17.5f

    const val SKYBRIDGE_X = -36f
    const val SKYBRIDGE_Z = 72f
    const val SKYBRIDGE_Y = 22f

    val roadXs = floatArrayOf(-144f, -72f, 0f, 72f)
    val roadZs = floatArrayOf(-144f, -72f, 0f, 72f, 144f)

    val buildings = ArrayList<Building>()
    val palms = ArrayList<PalmTree>()
    val lamps = ArrayList<StreetLamp>()
    val signals = ArrayList<TrafficSignal>()
    val umbrellas = ArrayList<BeachUmbrella>()
    val lifeguardTowers = ArrayList<LifeguardTower>()
    val yachts = ArrayList<YachtLandmark>()
    val ramps = ArrayList<StuntRamp>()
    val colliders = ArrayList<AabbCollider>()
    val missions = ArrayList<MissionDef>()

    init {
        buildCity()
        buildMissions()
    }

    private fun buildCity() {
        val rnd = Random(2026)

        val decoPastels = arrayOf(
            floatArrayOf(0.98f, 0.72f, 0.74f),
            floatArrayOf(0.70f, 0.94f, 0.92f),
            floatArrayOf(0.98f, 0.93f, 0.80f),
            floatArrayOf(0.96f, 0.82f, 0.66f),
            floatArrayOf(0.84f, 0.96f, 0.86f),
            floatArrayOf(0.92f, 0.80f, 0.96f),
        )
        val neonPalette = arrayOf(
            floatArrayOf(1.00f, 0.28f, 0.56f),
            floatArrayOf(0.14f, 0.95f, 0.92f),
            floatArrayOf(1.00f, 0.72f, 0.18f),
            floatArrayOf(0.78f, 0.28f, 1.00f),
        )
        val umbrellaColors = arrayOf(
            floatArrayOf(0.98f, 0.34f, 0.42f),
            floatArrayOf(0.16f, 0.84f, 0.88f),
            floatArrayOf(0.98f, 0.80f, 0.22f),
            floatArrayOf(0.96f, 0.96f, 0.98f),
        )

        val blockXCenters = floatArrayOf(-108f, -36f, 36f)
        val blockZCenters = floatArrayOf(-108f, -36f, 36f, 108f)

        for (bxIdx in blockXCenters.indices) {
            for (bzIdx in blockZCenters.indices) {
                val cx = blockXCenters[bxIdx]
                val cz = blockZCenters[bzIdx]

                // Central Park Plaza block
                if (bxIdx == 1 && bzIdx == 1) {
                    for (px in -1..1) {
                        for (pz in -1..1) {
                            if (px == 0 && pz == 0) continue
                            palms.add(
                                PalmTree(
                                    x = cx + px * 17f,
                                    z = cz + pz * 17f,
                                    scale = 1.0f + rnd.nextFloat() * 0.38f,
                                    yaw = rnd.nextFloat() * 6.28f,
                                    swayPhase = rnd.nextFloat() * 6.28f,
                                )
                            )
                        }
                    }
                    continue
                }

                // Oceanfront Art Deco district (Hotels & Cafes)
                if (bxIdx == 2) {
                    val subOffsets = floatArrayOf(-13f, 13f)
                    for ((si, dz) in subOffsets.withIndex()) {
                        val pastel = decoPastels[(bzIdx * 2 + si) % decoPastels.size]
                        val neon = neonPalette[(bzIdx + si) % neonPalette.size]
                        val signKind = when {
                            bzIdx == 1 && si == 1 -> 3 // OCEAN HOTEL right on Title view!
                            bzIdx == 2 && si == 0 -> 2 // SUNSET MART shop right on Ocean Drive!
                            else -> 0
                        }
                        addBuilding(
                            Building(
                                x = cx + 2f,
                                z = cz + dz,
                                w = 36f,
                                d = 20f,
                                h = 18f + rnd.nextFloat() * 18f,
                                r = pastel[0], g = pastel[1], b = pastel[2],
                                style = if (signKind == 2) 5 else 2,
                                neonColor = neon,
                                hasCrown = true,
                                hasBillboard = (bzIdx == 1 && si == 0),
                                hasSign = signKind,
                            )
                        )
                    }
                } else if (bxIdx == 0 && (bzIdx == 2 || bzIdx == 3)) {
                    // Dedicated Residential Neighborhood — PALM VILLAS (2-story houses with terracotta roofs & yards!)
                    val houseSpots = arrayOf(Pair(-13f, -13f), Pair(13f, -13f), Pair(-13f, 13f), Pair(13f, 13f))
                    val houseColors = arrayOf(
                        floatArrayOf(0.98f, 0.92f, 0.80f),
                        floatArrayOf(0.96f, 0.82f, 0.78f),
                        floatArrayOf(0.84f, 0.94f, 0.90f),
                        floatArrayOf(0.98f, 0.88f, 0.72f),
                    )
                    for ((hi, off) in houseSpots.withIndex()) {
                        val hc = houseColors[(hi + bzIdx) % houseColors.size]
                        addBuilding(
                            Building(
                                x = cx + off.first,
                                z = cz + off.second,
                                w = 13.5f,
                                d = 12.0f,
                                h = 6.8f + (hi % 2) * 1.4f,
                                r = hc[0], g = hc[1], b = hc[2],
                                style = 6,
                                neonColor = null,
                                hasCrown = false,
                            )
                        )
                        palms.add(PalmTree(cx + off.first + 8.5f, cz + off.second + 5.5f, 0.72f, rnd.nextFloat() * 6.28f, rnd.nextFloat() * 6.28f))
                    }
                } else if (bxIdx == 1 && bzIdx == 2) {
                    // Grand Financial Plaza: VICE BANK (South side facing Z=0/Park) + Glass Skyscraper!
                    addBuilding(
                        Building(
                            x = cx,
                            z = cz - 14f,
                            w = 34f, d = 18f, h = 22f,
                            r = 0.96f, g = 0.94f, b = 0.88f,
                            style = 4, // Grand Neoclassical Bank
                            neonColor = floatArrayOf(1.0f, 0.82f, 0.28f),
                            hasCrown = false,
                            hasSign = 1, // VICE BANK sign!
                        )
                    )
                    addBuilding(
                        Building(
                            x = cx,
                            z = cz + 14f,
                            w = 38f, d = 20f, h = 66f,
                            r = 0.80f, g = 0.90f, b = 0.98f,
                            style = 0,
                            neonColor = floatArrayOf(0.14f, 0.95f, 0.92f),
                            hasCrown = true,
                            hasBillboard = true,
                        )
                    )
                } else {
                    val isCoreSkyline = bxIdx == 1 && bzIdx == 0
                    if (isCoreSkyline) {
                        for (si in 0..1) {
                            val dz = if (si == 0) -14f else 14f
                            val w = 36f + rnd.nextFloat() * 6f
                            val d = 20f + rnd.nextFloat() * 3f
                            val h = 52f + rnd.nextFloat() * 48f
                            val warm = rnd.nextBoolean()
                            val neon = if (rnd.nextFloat() > 0.25f) neonPalette[rnd.nextInt(neonPalette.size)] else null
                            addBuilding(
                                Building(
                                    x = cx,
                                    z = cz + dz,
                                    w = w, d = d, h = h,
                                    r = if (warm) 0.94f else 0.78f,
                                    g = if (warm) 0.90f else 0.89f,
                                    b = if (warm) 0.88f else 0.98f,
                                    style = if (warm) 1 else 0,
                                    neonColor = neon,
                                    hasCrown = true,
                                    hasSign = if (si == 1) 2 else 0, // Downtown shopping mart
                                )
                            )
                        }
                    } else {
                        val positions = arrayOf(Pair(-13f, -13f), Pair(13f, -12f), Pair(0f, 14f))
                        for ((idx, off) in positions.withIndex()) {
                            val w = if (idx == 2) 42f else 20f
                            val d = 19f
                            val h = if (idx == 2 && bxIdx == 0) 14f else (26f + rnd.nextFloat() * 40f)
                            val style = if (idx == 2 && bxIdx == 0) 5 else rnd.nextInt(3)
                            val tint = when (style) {
                                2 -> decoPastels[rnd.nextInt(decoPastels.size)]
                                5 -> floatArrayOf(0.95f, 0.92f, 0.88f)
                                else -> floatArrayOf(0.86f, 0.90f, 0.96f)
                            }
                            val neon = if (style == 5) floatArrayOf(0.16f, 0.94f, 0.88f) else if (rnd.nextFloat() > 0.45f) neonPalette[rnd.nextInt(neonPalette.size)] else null
                            addBuilding(
                                Building(
                                    x = cx + off.first,
                                    z = cz + off.second,
                                    w = w, d = d, h = h,
                                    r = tint[0], g = tint[1], b = tint[2],
                                    style = style,
                                    neonColor = neon,
                                    hasCrown = h > 34f,
                                    hasSign = if (style == 5) 2 else 0,
                                )
                            )
                        }
                    }
                }
            }
        }

        // West Harbor Industrial Warehouses
        for (bz in roadZs) {
            if (bz > 110f || bz < -110f) continue
            addBuilding(
                Building(
                    x = -180f, z = bz, w = 28f, d = 38f, h = 12f + rnd.nextFloat() * 8f,
                    r = 0.72f, g = 0.70f, b = 0.68f, style = 3,
                    neonColor = floatArrayOf(1.0f, 0.65f, 0.2f),
                )
            )
        }

        // Traffic Signals at major downtown & Ocean Drive intersections
        for (rx in floatArrayOf(-72f, 0f, 72f)) {
            for (rz in floatArrayOf(-72f, 0f, 72f)) {
                signals.add(TrafficSignal(rx + 8.8f, rz + 8.8f, 0f, axisX = false))
                signals.add(TrafficSignal(rx - 8.8f, rz - 8.8f, Math.PI.toFloat(), axisX = true))
            }
        }

        // Palm trees lining Ocean Drive & Boardwalk
        var pz = -148f
        while (pz <= 148f) {
            val nearIntersection = roadZs.any { abs(pz - it) < 11f }
            val nearFerris = abs(pz - FERRIS_Z) < 16f
            if (!nearIntersection && !nearFerris) {
                palms.add(PalmTree(83f, pz, 1.05f + rnd.nextFloat() * 0.42f, rnd.nextFloat() * 6.28f, rnd.nextFloat() * 6.28f))
                lamps.add(StreetLamp(81.5f, pz + 7f, -1.57f))
                if (rnd.nextFloat() > 0.28f) {
                    palms.add(PalmTree(96.5f, pz + 4f, 0.94f + rnd.nextFloat() * 0.36f, rnd.nextFloat() * 6.28f, rnd.nextFloat() * 6.28f))
                }
            }
            pz += 22f
        }

        // Streetlamps along Downtown avenues
        for (rx in floatArrayOf(-72f, 0f)) {
            var lz = -132f
            while (lz <= 132f) {
                if (roadZs.none { abs(lz - it) < 12f }) {
                    lamps.add(StreetLamp(rx + 9.2f, lz, -1.57f))
                    lamps.add(StreetLamp(rx - 9.2f, lz + 14f, 1.57f))
                }
                lz += 36f
            }
        }

        // Iconic Miami Beach pastel Lifeguard Towers
        lifeguardTowers.add(LifeguardTower(128f, -66f, 0.98f, 0.46f, 0.56f)) // Coral
        lifeguardTowers.add(LifeguardTower(128f, 44f, 0.22f, 0.88f, 0.84f))  // Aqua
        lifeguardTowers.add(LifeguardTower(128f, 112f, 0.98f, 0.84f, 0.28f)) // Sun Gold

        // Ocean Marina Luxury Yachts bobbing off the coast!
        yachts.add(YachtLandmark(x = 186f, z = -34f, yaw = 0.22f, scale = 1.25f, bobPhase = 0.0f))
        yachts.add(YachtLandmark(x = 198f, z = 42f, yaw = -0.35f, scale = 0.92f, bobPhase = 1.8f))
        yachts.add(YachtLandmark(x = 224f, z = -88f, yaw = 0.55f, scale = 1.45f, bobPhase = 3.2f))

        // Beach umbrellas
        var uz = -135f
        while (uz <= 135f) {
            if (abs(uz) > 15f) {
                val c = umbrellaColors[rnd.nextInt(umbrellaColors.size)]
                umbrellas.add(BeachUmbrella(114f + rnd.nextFloat() * 11f, uz, c[0], c[1], c[2]))
                val c2 = umbrellaColors[rnd.nextInt(umbrellaColors.size)]
                umbrellas.add(BeachUmbrella(134f + rnd.nextFloat() * 6f, uz + 10f, c2[0], c2[1], c2[2]))
            }
            uz += 26f
        }

        // Stunt Ramps
        ramps.add(StuntRamp(x = 72f, z = 44f, yaw = 0f))
        ramps.add(StuntRamp(x = 72f, z = -34f, yaw = Math.PI.toFloat()))
        ramps.add(StuntRamp(x = 186f, z = 0f, yaw = Math.PI.toFloat() * 0.5f))
        ramps.add(StuntRamp(x = 0f, z = 104f, yaw = Math.PI.toFloat()))
        ramps.add(StuntRamp(x = -72f, z = -104f, yaw = 0f))
        ramps.add(StuntRamp(x = -144f, z = 36f, yaw = 0f))
    }

    private fun addBuilding(b: Building) {
        buildings.add(b)
        colliders.add(
            AabbCollider(
                minX = b.x - b.w * 0.5f,
                maxX = b.x + b.w * 0.5f,
                minZ = b.z - b.d * 0.5f,
                maxZ = b.z + b.d * 0.5f,
                height = b.h,
            )
        )
    }

    private fun buildMissions() {
        missions.add(
            MissionDef(
                id = "ocean_sprint",
                title = "OCEAN DRIVE SPRINT",
                subtitle = "Blast through the coastal neon checkpoints!",
                kind = MissionKind.CHECKPOINT_RACE,
                reward = 1800,
                startX = 72f,
                startZ = 14f,
                waypoints = listOf(
                    Pair(72f, 72f), Pair(72f, 144f), Pair(0f, 144f),
                    Pair(0f, 72f), Pair(0f, 0f), Pair(72f, 0f),
                ),
                timeLimitSec = 58f,
            )
        )
        missions.add(
            MissionDef(
                id = "pier_getaway",
                title = "SUNSET GETAWAY",
                subtitle = "Lose the VPD heat & reach the Harbor Drop!",
                kind = MissionKind.GETAWAY_ESCAPE,
                reward = 3000,
                startX = 122f,
                startZ = 0f,
                waypoints = listOf(
                    Pair(72f, -72f), Pair(-72f, -72f), Pair(-144f, 0f), Pair(-144f, 72f),
                ),
                timeLimitSec = 75f,
            )
        )
        missions.add(
            MissionDef(
                id = "skyline_stunt",
                title = "HORIZON STUNT RUN",
                subtitle = "Hit the highway rings & skyline ramps fast!",
                kind = MissionKind.STUNT_RUN,
                reward = 2200,
                startX = 0f,
                startZ = 72f,
                waypoints = listOf(
                    Pair(72f, 72f), Pair(72f, -72f), Pair(-72f, -144f), Pair(-72f, 0f),
                ),
                timeLimitSec = 65f,
            )
        )
        missions.add(
            MissionDef(
                id = "park_syndicate",
                title = "PLAZA TAKEDOWN",
                subtitle = "Clear rogue syndicate targets in Central Park!",
                kind = MissionKind.SYNDICATE_TAKEDOWN,
                reward = 2600,
                startX = -12f,
                startZ = -36f,
                waypoints = listOf(Pair(-36f, -36f)),
                timeLimitSec = 90f,
            )
        )
    }

    fun getSurfaceType(x: Float, z: Float): SurfaceType {
        if (abs(z) <= 7.5f && x in 90f..200f) return SurfaceType.WOOD
        if (x in 80f..98f && abs(z) <= 165f) return SurfaceType.WOOD
        if (x > OCEAN_START_X) return SurfaceType.WATER
        if (x > BEACH_START_X) return SurfaceType.SAND
        if (x in -64f..-8f && z in -64f..-8f) return SurfaceType.GRASS
        val onRoadX = roadXs.any { abs(x - it) <= ROAD_HALF }
        val onRoadZ = roadZs.any { abs(z - it) <= ROAD_HALF }
        return if (onRoadX || onRoadZ) SurfaceType.ASPHALT else SurfaceType.SIDEWALK
    }

    fun getGroundHeight(x: Float, z: Float): Float {
        if (abs(z) <= 7.5f && x in 90f..200f) {
            var h = 0.65f
            for (r in ramps) {
                h = max(h, sampleRampHeight(x, z, r, baseY = 0.65f))
            }
            return h
        }
        var base = 0.0f
        if (x in 80f..98f && abs(z) <= 165f) {
            base = 0.22f
        } else if (x > BEACH_START_X && x <= OCEAN_START_X) {
            val t = ((x - BEACH_START_X) / (OCEAN_START_X - BEACH_START_X)).coerceIn(0f, 1f)
            base = 0.14f - t * 0.72f
        } else if (x > OCEAN_START_X) {
            return -0.75f
        } else {
            val onRoadX = roadXs.any { abs(x - it) <= ROAD_HALF }
            val onRoadZ = roadZs.any { abs(z - it) <= ROAD_HALF }
            base = if (onRoadX || onRoadZ) 0.0f else 0.16f
        }
        for (r in ramps) {
            val rh = sampleRampHeight(x, z, r, baseY = base)
            if (rh > base) base = rh
        }
        return base
    }

    private fun sampleRampHeight(x: Float, z: Float, r: StuntRamp, baseY: Float): Float {
        val dx = x - r.x
        val dz = z - r.z
        val c = cos(-r.yaw)
        val s = sin(-r.yaw)
        val localX = dx * c - dz * s
        val localZ = dx * s + dz * c
        val halfW = r.width * 0.5f
        val halfL = r.length * 0.5f
        if (abs(localX) <= halfW && abs(localZ) <= halfL) {
            val t = ((localZ + halfL) / r.length).coerceIn(0f, 1f)
            return baseY + t * r.height
        }
        return baseY
    }

    fun getDistrictName(x: Float, z: Float): String {
        return when {
            x > 140f && abs(z) < 12f -> "SUNSET PIER"
            x > 96f -> "VICE BEACH"
            abs(x - FERRIS_X) < 20f && abs(z - FERRIS_Z) < 20f -> "VICE EYE PLAZA"
            x in 52f..96f -> "OCEAN DRIVE"
            x in -66f..-6f && z in -66f..-6f -> "CENTRAL PARK"
            x in -66f..-6f && z in 4f..50f -> "FINANCIAL BANK PLAZA"
            x in -142f..-76f && z in 6f..140f -> "PALM VILLAS (RESIDENTIAL)"
            x < -148f -> "WEST HARBOR"
            z > 90f -> "SOUTH MARINA"
            z < -90f -> "NORTH BAYVIEW"
            else -> "DOWNTOWN SKYLINE"
        }
    }

    fun resolveCircleBuildingCollision(
        cx: Float,
        cz: Float,
        radius: Float,
    ): FloatArray {
        var x = cx
        var z = cz
        var collided = 0f
        var nx = 0f
        var nz = 0f
        for (col in colliders) {
            val closestX = max(col.minX, min(x, col.maxX))
            val closestZ = max(col.minZ, min(z, col.maxZ))
            val dx = x - closestX
            val dz = z - closestZ
            val distSq = dx * dx + dz * dz
            if (distSq < radius * radius) {
                collided = 1f
                if (distSq > 1e-6f) {
                    val dist = kotlin.math.sqrt(distSq)
                    val push = radius - dist
                    val lnx = dx / dist
                    val lnz = dz / dist
                    x += lnx * push
                    z += lnz * push
                    nx = lnx
                    nz = lnz
                } else {
                    val dLeft = abs(x - col.minX)
                    val dRight = abs(col.maxX - x)
                    val dTop = abs(z - col.minZ)
                    val dBot = abs(col.maxZ - z)
                    val m = minOf(dLeft, dRight, dTop, dBot)
                    when (m) {
                        dLeft -> { x = col.minX - radius; nx = -1f; nz = 0f }
                        dRight -> { x = col.maxX + radius; nx = 1f; nz = 0f }
                        dTop -> { z = col.minZ - radius; nx = 0f; nz = -1f }
                        else -> { z = col.maxZ + radius; nx = 0f; nz = 1f }
                    }
                }
            }
        }
        if (x < -202f) { x = -202f; nx = 1f; nz = 0f; collided = 1f }
        if (z < -196f) { z = -196f; nx = 0f; nz = 1f; collided = 1f }
        if (z > 196f) { z = 196f; nx = 0f; nz = -1f; collided = 1f }
        val maxOceanX = if (abs(z) <= 6.5f) 198f else 144f
        if (x > maxOceanX) { x = maxOceanX; nx = -1f; nz = 0f; collided = 1f }

        return floatArrayOf(x, z, collided, nx, nz)
    }
}
