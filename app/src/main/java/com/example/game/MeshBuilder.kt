package com.example.game

import android.opengl.GLES20
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class Mesh(
    vertices: FloatArray, // interleaved: x, y, z, nx, ny, nz, u, v (8 floats per vertex)
    val mode: Int = GLES20.GL_TRIANGLES,
) {
    val vertexCount: Int = vertices.size / 8
    val buffer: FloatBuffer = ByteBuffer.allocateDirect(vertices.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
            put(vertices)
            position(0)
        }
}

class MeshBuilder {
    private val data = ArrayList<Float>(2048)

    fun addVertex(x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float, u: Float, v: Float) {
        data.add(x); data.add(y); data.add(z)
        data.add(nx); data.add(ny); data.add(nz)
        data.add(u); data.add(v)
    }

    fun addTriSmooth(
        x1: Float, y1: Float, z1: Float, nx1: Float, ny1: Float, nz1: Float, u1: Float, v1: Float,
        x2: Float, y2: Float, z2: Float, nx2: Float, ny2: Float, nz2: Float, u2: Float, v2: Float,
        x3: Float, y3: Float, z3: Float, nx3: Float, ny3: Float, nz3: Float, u3: Float, v3: Float,
    ) {
        addVertex(x1, y1, z1, nx1, ny1, nz1, u1, v1)
        addVertex(x2, y2, z2, nx2, ny2, nz2, u2, v2)
        addVertex(x3, y3, z3, nx3, ny3, nz3, u3, v3)
    }

    fun addTri(
        x1: Float, y1: Float, z1: Float, u1: Float, v1: Float,
        x2: Float, y2: Float, z2: Float, u2: Float, v2: Float,
        x3: Float, y3: Float, z3: Float, u3: Float, v3: Float,
        nx: Float, ny: Float, nz: Float,
    ) {
        addVertex(x1, y1, z1, nx, ny, nz, u1, v1)
        addVertex(x2, y2, z2, nx, ny, nz, u2, v2)
        addVertex(x3, y3, z3, nx, ny, nz, u3, v3)
    }

    fun addQuad(
        x1: Float, y1: Float, z1: Float, u1: Float, v1: Float,
        x2: Float, y2: Float, z2: Float, u2: Float, v2: Float,
        x3: Float, y3: Float, z3: Float, u3: Float, v3: Float,
        x4: Float, y4: Float, z4: Float, u4: Float, v4: Float,
    ) {
        val ux = x2 - x1; val uy = y2 - y1; val uz = z2 - z1
        val vx = x3 - x1; val vy = y3 - y1; val vz = z3 - z1
        var nx = uy * vz - uz * vy
        var ny = uz * vx - ux * vz
        var nz = ux * vy - uy * vx
        val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
        nx /= len; ny /= len; nz /= len
        addTri(x1, y1, z1, u1, v1, x2, y2, z2, u2, v2, x3, y3, z3, u3, v3, nx, ny, nz)
        addTri(x1, y1, z1, u1, v1, x3, y3, z3, u3, v3, x4, y4, z4, u4, v4, nx, ny, nz)
    }

    fun addBox(cx: Float, cy: Float, cz: Float, sx: Float, sy: Float, sz: Float, uvTile: Float = 1f) {
        val x0 = cx - sx * 0.5f; val x1 = cx + sx * 0.5f
        val y0 = cy - sy * 0.5f; val y1 = cy + sy * 0.5f
        val z0 = cz - sz * 0.5f; val z1 = cz + sz * 0.5f
        addQuad(x0, y0, z1, 0f, uvTile, x1, y0, z1, uvTile, uvTile, x1, y1, z1, uvTile, 0f, x0, y1, z1, 0f, 0f)
        addQuad(x1, y0, z0, 0f, uvTile, x0, y0, z0, uvTile, uvTile, x0, y1, z0, uvTile, 0f, x1, y1, z0, 0f, 0f)
        addQuad(x1, y0, z1, 0f, uvTile, x1, y0, z0, uvTile, uvTile, x1, y1, z0, uvTile, 0f, x1, y1, z1, 0f, 0f)
        addQuad(x0, y0, z0, 0f, uvTile, x0, y0, z1, uvTile, uvTile, x0, y1, z1, uvTile, 0f, x0, y1, z0, 0f, 0f)
        addQuad(x0, y1, z1, 0f, uvTile, x1, y1, z1, uvTile, uvTile, x1, y1, z0, uvTile, 0f, x0, y1, z0, 0f, 0f)
        addQuad(x0, y0, z0, 0f, uvTile, x1, y0, z0, uvTile, uvTile, x1, y0, z1, uvTile, 0f, x0, y0, z1, 0f, 0f)
    }

    /**
     * Smooth UV ellipsoid with proper smooth vertex normals for realistic organic heads, joints, shoulders, torso.
     */
    fun addEllipsoid(cx: Float, cy: Float, cz: Float, rx: Float, ry: Float, rz: Float, rings: Int = 10, sectors: Int = 14) {
        for (r in 0 until rings) {
            val v0 = r.toFloat() / rings
            val v1 = (r + 1).toFloat() / rings
            val phi0 = (v0 - 0.5f) * PI.toFloat()
            val phi1 = (v1 - 0.5f) * PI.toFloat()
            val y0 = sin(phi0); val cr0 = cos(phi0)
            val y1 = sin(phi1); val cr1 = cos(phi1)
            for (s in 0 until sectors) {
                val u0 = s.toFloat() / sectors
                val u1 = (s + 1).toFloat() / sectors
                val t0 = u0 * 2f * PI.toFloat()
                val t1 = u1 * 2f * PI.toFloat()
                val x00 = cos(t0) * cr0; val z00 = sin(t0) * cr0
                val x01 = cos(t1) * cr0; val z01 = sin(t1) * cr0
                val x10 = cos(t0) * cr1; val z10 = sin(t0) * cr1
                val x11 = cos(t1) * cr1; val z11 = sin(t1) * cr1
                addTriSmooth(
                    cx + x00 * rx, cy + y0 * ry, cz + z00 * rz, x00, y0, z00, u0, v0,
                    cx + x11 * rx, cy + y1 * ry, cz + z11 * rz, x11, y1, z11, u1, v1,
                    cx + x01 * rx, cy + y0 * ry, cz + z01 * rz, x01, y0, z01, u1, v0,
                )
                addTriSmooth(
                    cx + x00 * rx, cy + y0 * ry, cz + z00 * rz, x00, y0, z00, u0, v0,
                    cx + x10 * rx, cy + y1 * ry, cz + z10 * rz, x10, y1, z10, u0, v1,
                    cx + x11 * rx, cy + y1 * ry, cz + z11 * rz, x11, y1, z11, u1, v1,
                )
            }
        }
    }

    /**
     * Smooth tapered capsule-like limb segment along Y with smooth radial normals.
     */
    fun addSmoothCylinderY(
        cx: Float, y0: Float, y1: Float, cz: Float,
        rBottom: Float, rTop: Float, segs: Int = 12,
        scaleZ: Float = 1f, caps: Boolean = true,
    ) {
        for (i in 0 until segs) {
            val a0 = (i.toFloat() / segs) * 2f * PI.toFloat()
            val a1 = ((i + 1).toFloat() / segs) * 2f * PI.toFloat()
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            val u0 = i.toFloat() / segs; val u1 = (i + 1).toFloat() / segs
            addTriSmooth(
                cx + c0 * rBottom, y0, cz + s0 * rBottom * scaleZ, c0, 0f, s0, u0, 1f,
                cx + c1 * rTop, y1, cz + s1 * rTop * scaleZ, c1, 0f, s1, u1, 0f,
                cx + c1 * rBottom, y0, cz + s1 * rBottom * scaleZ, c1, 0f, s1, u1, 1f,
            )
            addTriSmooth(
                cx + c0 * rBottom, y0, cz + s0 * rBottom * scaleZ, c0, 0f, s0, u0, 1f,
                cx + c0 * rTop, y1, cz + s0 * rTop * scaleZ, c0, 0f, s0, u0, 0f,
                cx + c1 * rTop, y1, cz + s1 * rTop * scaleZ, c1, 0f, s1, u1, 0f,
            )
            if (caps) {
                addTri(cx, y1, cz, 0.5f, 0.5f, cx + c1 * rTop, y1, cz + s1 * rTop * scaleZ, 0.5f, 0.5f, cx + c0 * rTop, y1, cz + s0 * rTop * scaleZ, 0.5f, 0.5f, 0f, 1f, 0f)
                addTri(cx, y0, cz, 0.5f, 0.5f, cx + c0 * rBottom, y0, cz + s0 * rBottom * scaleZ, 0.5f, 0.5f, cx + c1 * rBottom, y0, cz + s1 * rBottom * scaleZ, 0.5f, 0.5f, 0f, -1f, 0f)
            }
        }
    }

    /**
     * Smooth torus ring around X axis (for realistic glowing Ferris Wheel rim!).
     */
    fun addTorusX(majorR: Float, minorR: Float, majorSegs: Int = 36, minorSegs: Int = 10) {
        for (i in 0 until majorSegs) {
            val a0 = (i.toFloat() / majorSegs) * 2f * PI.toFloat()
            val a1 = ((i + 1).toFloat() / majorSegs) * 2f * PI.toFloat()
            val ca0 = cos(a0); val sa0 = sin(a0)
            val ca1 = cos(a1); val sa1 = sin(a1)
            for (j in 0 until minorSegs) {
                val b0 = (j.toFloat() / minorSegs) * 2f * PI.toFloat()
                val b1 = ((j + 1).toFloat() / minorSegs) * 2f * PI.toFloat()
                val cb0 = cos(b0); val sb0 = sin(b0)
                val cb1 = cos(b1); val sb1 = sin(b1)

                fun pt(ca: Float, sa: Float, cb: Float, sb: Float): FloatArray {
                    val rr = majorR + minorR * cb
                    return floatArrayOf(minorR * sb, rr * sa, rr * ca, sb, sa * cb, ca * cb)
                }
                val p00 = pt(ca0, sa0, cb0, sb0)
                val p10 = pt(ca1, sa1, cb0, sb0)
                val p11 = pt(ca1, sa1, cb1, sb1)
                val p01 = pt(ca0, sa0, cb1, sb1)
                addTriSmooth(p00[0], p00[1], p00[2], p00[3], p00[4], p00[5], 0f, 0f, p11[0], p11[1], p11[2], p11[3], p11[4], p11[5], 1f, 1f, p10[0], p10[1], p10[2], p10[3], p10[4], p10[5], 1f, 0f)
                addTriSmooth(p00[0], p00[1], p00[2], p00[3], p00[4], p00[5], 0f, 0f, p01[0], p01[1], p01[2], p01[3], p01[4], p01[5], 0f, 1f, p11[0], p11[1], p11[2], p11[3], p11[4], p11[5], 1f, 1f)
            }
        }
    }

    /**
     * Sloped lofted prism segment for sleek aerodynamic vehicle hoods, windshields, roofs, and yacht bows!
     */
    fun addTrapezoidZ(
        z0: Float, w0: Float, y0Bot: Float, y0Top: Float,
        z1: Float, w1: Float, y1Bot: Float, y1Top: Float,
    ) {
        val x0L = -w0 * 0.5f; val x0R = w0 * 0.5f
        val x1L = -w1 * 0.5f; val x1R = w1 * 0.5f
        // Top slope (+Y)
        addQuad(x0L, y0Top, z0, 0f, 1f, x1L, y1Top, z1, 0f, 0f, x1R, y1Top, z1, 1f, 0f, x0R, y0Top, z0, 1f, 1f)
        // Bottom (-Y)
        addQuad(x0L, y0Bot, z0, 0f, 1f, x0R, y0Bot, z0, 1f, 1f, x1R, y1Bot, z1, 1f, 0f, x1L, y1Bot, z1, 0f, 0f)
        // Right side (+X)
        addQuad(x1R, y1Bot, z1, 0f, 1f, x0R, y0Bot, z0, 1f, 1f, x0R, y0Top, z0, 1f, 0f, x1R, y1Top, z1, 0f, 0f)
        // Left side (-X)
        addQuad(x0L, y0Bot, z0, 0f, 1f, x1L, y1Bot, z1, 1f, 1f, x1L, y1Top, z1, 1f, 0f, x0L, y0Top, z0, 0f, 0f)
        // Front cap (+Z)
        addQuad(x1L, y1Bot, z1, 0f, 1f, x1R, y1Bot, z1, 1f, 1f, x1R, y1Top, z1, 1f, 0f, x1L, y1Top, z1, 0f, 0f)
        // Back cap (-Z)
        addQuad(x0R, y0Bot, z0, 0f, 1f, x0L, y0Bot, z0, 1f, 1f, x0L, y0Top, z0, 1f, 0f, x0R, y0Top, z0, 0f, 0f)
    }

    fun addCylinderX(cx: Float, cy: Float, cz: Float, radius: Float, width: Float, segs: Int = 16) {
        val x0 = cx - width * 0.5f
        val x1 = cx + width * 0.5f
        for (i in 0 until segs) {
            val a0 = (i.toFloat() / segs) * (2f * PI.toFloat())
            val a1 = ((i + 1).toFloat() / segs) * (2f * PI.toFloat())
            val y0 = cy + cos(a0) * radius; val z0 = cz + sin(a0) * radius
            val y1 = cy + cos(a1) * radius; val z1 = cz + sin(a1) * radius
            val ny0 = cos(a0); val nz0 = sin(a0)
            val ny1 = cos(a1); val nz1 = sin(a1)
            addTriSmooth(x0, y0, z0, 0f, ny0, nz0, 0f, i.toFloat() / segs, x1, y1, z1, 0f, ny1, nz1, 1f, (i + 1f) / segs, x1, y0, z0, 0f, ny0, nz0, 1f, i.toFloat() / segs)
            addTriSmooth(x0, y0, z0, 0f, ny0, nz0, 0f, i.toFloat() / segs, x0, y1, z1, 0f, ny1, nz1, 0f, (i + 1f) / segs, x1, y1, z1, 0f, ny1, nz1, 1f, (i + 1f) / segs)
            addTri(x1, cy, cz, 0.5f, 0.5f, x1, y0, z0, 0.5f + 0.5f * nz0, 0.5f + 0.5f * ny0, x1, y1, z1, 0.5f + 0.5f * nz1, 0.5f + 0.5f * ny1, 1f, 0f, 0f)
            addTri(x0, cy, cz, 0.5f, 0.5f, x0, y1, z1, 0.5f + 0.5f * nz1, 0.5f + 0.5f * ny1, x0, y0, z0, 0.5f + 0.5f * nz0, 0.5f + 0.5f * ny0, -1f, 0f, 0f)
        }
    }

    fun build(mode: Int = GLES20.GL_TRIANGLES): Mesh = Mesh(data.toFloatArray(), mode)

    companion object {
        fun unitCube(): Mesh = MeshBuilder().apply { addBox(0f, 0f, 0f, 1f, 1f, 1f) }.build()

        fun unitGroundQuad(): Mesh = MeshBuilder().apply {
            addQuad(-0.5f, 0f, 0.5f, 0f, 1f, 0.5f, 0f, 0.5f, 1f, 1f, 0.5f, 0f, -0.5f, 1f, 0f, -0.5f, 0f, -0.5f, 0f, 0f)
        }.build()

        fun smoothSphere(): Mesh = MeshBuilder().apply { addEllipsoid(0f, 0f, 0f, 0.5f, 0.5f, 0.5f, rings = 10, sectors = 14) }.build()

        // Smooth realistic human body parts (ZERO Minecraft cubes!)
        fun humanHead(): Mesh = MeshBuilder().apply {
            addEllipsoid(0f, 0.02f, 0f, 0.125f, 0.155f, 0.135f, rings = 12, sectors = 16)
            // Subtle jaw / nose ridge
            addEllipsoid(0f, -0.02f, 0.12f, 0.028f, 0.036f, 0.032f, rings = 6, sectors = 8)
            // Ears
            addEllipsoid(-0.126f, 0.0f, -0.01f, 0.022f, 0.036f, 0.024f, rings = 6, sectors = 8)
            addEllipsoid(0.126f, 0.0f, -0.01f, 0.022f, 0.036f, 0.024f, rings = 6, sectors = 8)
        }.build()

        fun humanTorso(): Mesh = MeshBuilder().apply {
            // Broad athletic shoulders tapering cleanly to waist/hips!
            addSmoothCylinderY(0f, -0.26f, 0.28f, 0f, rBottom = 0.17f, rTop = 0.23f, segs = 14, scaleZ = 0.62f)
            // Rounded shoulder deltoids
            addEllipsoid(-0.22f, 0.22f, 0f, 0.088f, 0.088f, 0.085f, rings = 8, sectors = 10)
            addEllipsoid(0.22f, 0.22f, 0f, 0.088f, 0.088f, 0.085f, rings = 8, sectors = 10)
            // Smooth chest rounding
            addEllipsoid(0f, 0.12f, 0.04f, 0.20f, 0.14f, 0.12f, rings = 8, sectors = 12)
        }.build()

        fun humanLimb(length: Float, rTop: Float, rBottom: Float): Mesh = MeshBuilder().apply {
            addSmoothCylinderY(0f, -length, 0f, 0f, rBottom = rBottom, rTop = rTop, segs = 12)
            addEllipsoid(0f, 0f, 0f, rTop * 1.04f, rTop * 1.04f, rTop * 1.04f, rings = 6, sectors = 10)
            addEllipsoid(0f, -length, 0f, rBottom * 1.04f, rBottom * 1.04f, rBottom * 1.04f, rings = 6, sectors = 10)
        }.build()

        fun humanShoe(): Mesh = MeshBuilder().apply {
            addEllipsoid(0f, 0.04f, 0.06f, 0.068f, 0.056f, 0.145f, rings = 8, sectors = 10)
        }.build()

        fun humanHairCap(style: Int): Mesh = MeshBuilder().apply {
            when (style) {
                1 -> { // Long / flowing ponytail
                    addEllipsoid(0f, 0.07f, -0.02f, 0.138f, 0.12f, 0.148f, rings = 10, sectors = 14)
                    addEllipsoid(0f, -0.07f, -0.14f, 0.075f, 0.15f, 0.065f, rings = 8, sectors = 10)
                }
                2 -> { // Tactical helmet / cap
                    addEllipsoid(0f, 0.08f, -0.005f, 0.145f, 0.115f, 0.155f, rings = 10, sectors = 14)
                    addTrapezoidZ(0.06f, 0.22f, 0.03f, 0.055f, 0.21f, 0.18f, 0.02f, 0.035f)
                }
                else -> { // Slick modern styled hair
                    addEllipsoid(0f, 0.09f, -0.015f, 0.135f, 0.105f, 0.145f, rings = 10, sectors = 14)
                    addEllipsoid(0f, 0.13f, 0.065f, 0.10f, 0.065f, 0.09f, rings = 8, sectors = 10)
                }
            }
        }.build()

        fun weaponMesh(): Mesh = MeshBuilder().apply {
            // Grip + receiver + horizontal barrel along +Z
            addTrapezoidZ(-0.08f, 0.045f, -0.12f, 0.02f, -0.02f, 0.045f, -0.10f, 0.02f)
            addBox(0f, 0.035f, 0.08f, 0.052f, 0.075f, 0.26f)
            addBox(0f, 0.042f, 0.25f, 0.026f, 0.026f, 0.14f)
        }.build()

        fun ferrisRimMesh(radius: Float): Mesh = MeshBuilder().apply {
            addTorusX(radius, 0.55f, majorSegs = 36, minorSegs = 10)
        }.build()

        fun yachtHullMesh(): Mesh = MeshBuilder().apply {
            // Wide stern tapering to razor-sharp pointed bow (+Z)!
            addTrapezoidZ(-10.5f, 6.2f, -0.4f, 1.8f, 4.5f, 6.4f, -0.4f, 2.0f)
            addTrapezoidZ(4.5f, 6.4f, -0.4f, 2.0f, 11.8f, 0.6f, 0.2f, 2.4f)
        }.build()

        fun subdividedOcean(size: Float, segs: Int = 38): Mesh {
            val b = MeshBuilder()
            val step = size / segs
            val half = size * 0.5f
            for (iz in 0 until segs) {
                for (ix in 0 until segs) {
                    val x0 = -half + ix * step; val z0 = -half + iz * step
                    val x1 = x0 + step; val z1 = z0 + step
                    val u0 = ix * 0.5f; val v0 = iz * 0.5f
                    b.addQuad(x0, 0f, z1, u0, v0 + 0.5f, x1, 0f, z1, u0 + 0.5f, v0 + 0.5f, x1, 0f, z0, u0 + 0.5f, v0, x0, 0f, z0, u0, v0)
                }
            }
            return b.build()
        }

        fun skyDome(radius: Float = 820f, rings: Int = 12, sectors: Int = 24): Mesh {
            val b = MeshBuilder()
            for (r in 0 until rings) {
                val phi0 = (r.toFloat() / rings) * (PI.toFloat() * 0.54f) - 0.08f
                val phi1 = ((r + 1).toFloat() / rings) * (PI.toFloat() * 0.54f) - 0.08f
                val y0 = sin(phi0) * radius; val rr0 = cos(phi0) * radius
                val y1 = sin(phi1) * radius; val rr1 = cos(phi1) * radius
                for (s in 0 until sectors) {
                    val t0 = (s.toFloat() / sectors) * (2f * PI.toFloat())
                    val t1 = ((s + 1).toFloat() / sectors) * (2f * PI.toFloat())
                    val x00 = cos(t0) * rr0; val z00 = sin(t0) * rr0
                    val x01 = cos(t1) * rr0; val z01 = sin(t1) * rr0
                    val x10 = cos(t0) * rr1; val z10 = sin(t0) * rr1
                    val x11 = cos(t1) * rr1; val z11 = sin(t1) * rr1
                    b.addTri(x00, y0, z00, 0f, 0f, x01, y0, z01, 1f, 0f, x10, y1, z10, 0f, 1f, 0f, -1f, 0f)
                    b.addTri(x01, y0, z01, 1f, 0f, x11, y1, z11, 1f, 1f, x10, y1, z10, 0f, 1f, 0f, -1f, 0f)
                }
            }
            return b.build()
        }

        fun wheelMesh(): Mesh = MeshBuilder().apply { addCylinderX(0f, 0f, 0f, 0.39f, 0.30f, segs = 16) }.build()
        fun rimMesh(): Mesh = MeshBuilder().apply { addCylinderX(0f, 0f, 0f, 0.25f, 0.32f, segs = 12) }.build()

        fun palmTrunkMesh(): Mesh {
            val b = MeshBuilder()
            val segs = 7; val hSeg = 1.42f
            var curX = 0f; var curY = 0f; var prevR = 0.36f
            for (i in 0 until segs) {
                val nextR = (0.34f - i * 0.032f).coerceAtLeast(0.14f)
                val lean = (i + 1) * 0.20f
                val ny = curY + hSeg
                val aStep = 2f * PI.toFloat() / 10f
                for (s in 0 until 10) {
                    val a0 = s * aStep; val a1 = (s + 1) * aStep
                    b.addQuad(
                        curX + cos(a0) * prevR, curY, sin(a0) * prevR, s / 10f, i.toFloat(),
                        lean + cos(a0) * nextR, ny, sin(a0) * nextR, s / 10f, (i + 1).toFloat(),
                        lean + cos(a1) * nextR, ny, sin(a1) * nextR, (s + 1) / 10f, (i + 1).toFloat(),
                        curX + cos(a1) * prevR, curY, sin(a1) * prevR, (s + 1) / 10f, i.toFloat(),
                    )
                }
                curX = lean; curY = ny; prevR = nextR
            }
            return b.build()
        }

        fun palmLeavesMesh(): Mesh {
            val b = MeshBuilder()
            val topX = 7 * 0.20f; val topY = 7 * 1.42f
            val frondCount = 11
            for (i in 0 until frondCount) {
                val angle = (i.toFloat() / frondCount) * (2f * PI.toFloat())
                val dx = cos(angle); val dz = sin(angle)
                val px = -dz; val pz = dx
                val midDist = 2.0f; val endDist = 4.0f
                val midY = topY + 0.9f; val endY = topY - 0.72f
                val halfW = 0.60f
                b.addQuad(topX, topY, 0f, 0f, 0f, topX + dx * midDist + px * halfW, midY, dz * midDist + pz * halfW, 0.5f, 1f, topX + dx * endDist, endY, dz * endDist, 1f, 0f, topX + dx * midDist - px * halfW, midY, dz * midDist - pz * halfW, 0.5f, 0f)
                b.addQuad(topX, topY, 0f, 0f, 0f, topX + dx * midDist - px * halfW, midY, dz * midDist - pz * halfW, 0.5f, 0f, topX + dx * endDist, endY, dz * endDist, 1f, 0f, topX + dx * midDist + px * halfW, midY, dz * midDist + pz * halfW, 0.5f, 1f)
            }
            return b.build()
        }

        fun umbrellaMesh(): Mesh {
            val b = MeshBuilder()
            val segs = 10; val r = 2.1f; val h = 2.6f
            for (i in 0 until segs) {
                val a0 = (i.toFloat() / segs) * 2f * PI.toFloat()
                val a1 = ((i + 1).toFloat() / segs) * 2f * PI.toFloat()
                b.addTri(0f, h + 0.75f, 0f, 0.5f, 0f, cos(a1) * r, h, sin(a1) * r, 1f, 1f, cos(a0) * r, h, sin(a0) * r, 0f, 1f, cos((a0 + a1) * 0.5f) * 0.5f, 0.85f, sin((a0 + a1) * 0.5f) * 0.5f)
            }
            return b.build()
        }

        fun wedgeRampMesh(): Mesh {
            val b = MeshBuilder()
            val w = 3.2f; val len = 9.0f; val h = 2.4f
            b.addQuad(-w, 0f, -len * 0.5f, 0f, 1f, -w, h, len * 0.5f, 0f, 0f, w, h, len * 0.5f, 1f, 0f, w, 0f, -len * 0.5f, 1f, 1f)
            b.addQuad(-w, 0f, len * 0.5f, 0f, 1f, w, 0f, len * 0.5f, 1f, 1f, w, h, len * 0.5f, 1f, 0f, -w, h, len * 0.5f, 0f, 0f)
            b.addTri(w, 0f, len * 0.5f, 1f, 0f, w, 0f, -len * 0.5f, 0f, 0f, w, h, len * 0.5f, 1f, 1f, 1f, 0f, 0f)
            b.addTri(-w, 0f, -len * 0.5f, 1f, 0f, -w, 0f, len * 0.5f, 0f, 0f, -w, h, len * 0.5f, 0f, 1f, -1f, 0f, 0f)
            return b.build()
        }

        fun beaconColumnMesh(): Mesh = MeshBuilder().apply {
            addSmoothCylinderY(0f, 0f, 28f, 0f, rBottom = 2.3f, rTop = 1.2f, segs = 20, caps = false)
        }.build()

        fun flatShadowDisc(segs: Int = 20): Mesh {
            val b = MeshBuilder()
            for (i in 0 until segs) {
                val a0 = (i.toFloat() / segs) * 2f * PI.toFloat()
                val a1 = ((i + 1).toFloat() / segs) * 2f * PI.toFloat()
                b.addTri(0f, 0f, 0f, 0.5f, 0.5f, cos(a1), 0f, sin(a1), 0.5f + 0.5f * cos(a1), 0.5f + 0.5f * sin(a1), cos(a0), 0f, sin(a0), 0.5f + 0.5f * cos(a0), 0.5f + 0.5f * sin(a0), 0f, 1f, 0f)
            }
            return b.build()
        }

        /**
         * Sleek sloped aerodynamic vehicle bodies using lofted trapezoids — zero boxy shapes!
         */
        fun carChassisMesh(model: VehicleModel): Mesh {
            val b = MeshBuilder()
            val w = model.width
            val l = model.length
            val hl = l * 0.5f
            when (model) {
                VehicleModel.SUNSET_GT, VehicleModel.PALM_SPYDER -> {
                    // Rear muscular deck tapering to sculpted waist to sweeping low nose!
                    b.addTrapezoidZ(-hl, w * 0.94f, 0.24f, 0.80f, -hl * 0.2f, w, 0.22f, 0.78f)
                    b.addTrapezoidZ(-hl * 0.2f, w, 0.22f, 0.78f, hl * 0.45f, w * 0.96f, 0.22f, 0.72f)
                    b.addTrapezoidZ(hl * 0.45f, w * 0.96f, 0.22f, 0.72f, hl, w * 0.86f, 0.22f, 0.52f)
                    // Front aero splitter
                    b.addBox(0f, 0.24f, hl - 0.08f, w * 0.96f, 0.07f, 0.24f)
                }
                VehicleModel.V8_STALLION, VehicleModel.VPD_CRUISER -> {
                    b.addTrapezoidZ(-hl, w * 0.95f, 0.26f, 0.86f, hl * 0.35f, w, 0.26f, 0.88f)
                    b.addTrapezoidZ(hl * 0.35f, w, 0.26f, 0.88f, hl, w * 0.92f, 0.26f, 0.72f)
                    // Hood power dome
                    b.addTrapezoidZ(hl * 0.08f, w * 0.46f, 0.86f, 0.95f, hl * 0.72f, w * 0.34f, 0.78f, 0.86f)
                }
                VehicleModel.COASTAL_TITAN -> {
                    b.addTrapezoidZ(-hl, w * 0.96f, 0.32f, 1.08f, hl * 0.42f, w, 0.32f, 1.08f)
                    b.addTrapezoidZ(hl * 0.42f, w, 0.32f, 1.08f, hl, w * 0.93f, 0.32f, 0.92f)
                }
                VehicleModel.METRO_VAN -> {
                    b.addTrapezoidZ(-hl, w * 0.98f, 0.32f, 1.88f, hl * 0.42f, w * 0.98f, 0.32f, 1.84f)
                    b.addTrapezoidZ(hl * 0.42f, w * 0.96f, 0.32f, 1.15f, hl, w * 0.92f, 0.32f, 0.96f)
                }
            }
            return b.build()
        }

        fun carCabinMesh(model: VehicleModel): Mesh {
            val b = MeshBuilder()
            val w = model.width
            val l = model.length
            val hl = l * 0.5f
            when (model) {
                VehicleModel.SUNSET_GT -> {
                    // Sleek fastback glass canopy
                    b.addTrapezoidZ(-hl * 0.72f, w * 0.82f, 0.78f, 0.92f, -hl * 0.25f, w * 0.76f, 0.78f, 1.24f)
                    b.addTrapezoidZ(-hl * 0.25f, w * 0.76f, 0.78f, 1.24f, hl * 0.16f, w * 0.74f, 0.76f, 1.22f)
                    b.addTrapezoidZ(hl * 0.16f, w * 0.74f, 0.76f, 1.22f, hl * 0.48f, w * 0.82f, 0.70f, 0.74f)
                }
                VehicleModel.PALM_SPYDER -> {
                    // Raked convertible windshield
                    b.addTrapezoidZ(hl * 0.20f, w * 0.76f, 0.72f, 1.12f, hl * 0.46f, w * 0.80f, 0.68f, 0.74f)
                }
                VehicleModel.V8_STALLION, VehicleModel.VPD_CRUISER -> {
                    b.addTrapezoidZ(-hl * 0.68f, w * 0.86f, 0.86f, 0.98f, -hl * 0.28f, w * 0.80f, 0.86f, 1.38f)
                    b.addTrapezoidZ(-hl * 0.28f, w * 0.80f, 0.86f, 1.38f, hl * 0.18f, w * 0.78f, 0.86f, 1.36f)
                    b.addTrapezoidZ(hl * 0.18f, w * 0.78f, 0.86f, 1.36f, hl * 0.48f, w * 0.86f, 0.84f, 0.88f)
                }
                VehicleModel.COASTAL_TITAN -> {
                    b.addTrapezoidZ(-hl * 0.86f, w * 0.88f, 1.06f, 1.80f, hl * 0.20f, w * 0.84f, 1.06f, 1.82f)
                    b.addTrapezoidZ(hl * 0.20f, w * 0.84f, 1.06f, 1.82f, hl * 0.56f, w * 0.88f, 1.04f, 1.10f)
                }
                VehicleModel.METRO_VAN -> {
                    b.addTrapezoidZ(hl * 0.34f, w * 0.88f, 1.12f, 1.78f, hl * 0.68f, w * 0.88f, 1.10f, 1.24f)
                }
            }
            return b.build()
        }

        /**
         * Sloped hip/gable terracotta roof mesh with outward CCW normals for residential houses.
         */
        fun pitchedRoofMesh(): Mesh {
            val b = MeshBuilder()
            val w = 0.56f
            val d = 0.56f
            val h = 0.52f
            val r = 0.20f
            // Four sloped faces converging to a central ridge along Z
            b.addQuad(-w, 0f, d, 0f, 1f, 0f, h, r, 1f, 0f, 0f, h, -r, 0f, 0f, -w, 0f, -d, 1f, 1f)
            b.addQuad(w, 0f, -d, 0f, 1f, 0f, h, -r, 1f, 0f, 0f, h, r, 0f, 0f, w, 0f, d, 1f, 1f)
            b.addTri(-w, 0f, d, 0f, 1f, w, 0f, d, 1f, 1f, 0f, h, r, 0.5f, 0f, 0f, 0.55f, 0.83f)
            b.addTri(w, 0f, -d, 0f, 1f, -w, 0f, -d, 1f, 1f, 0f, h, -r, 0.5f, 0f, 0f, 0.55f, -0.83f)
            return b.build()
        }

        /**
         * V-shaped gliding wing silhouette for coastal seagulls circling the pier.
         */
        fun seagullWingMesh(): Mesh {
            val b = MeshBuilder()
            b.addTri(0f, 0f, 0.18f, 0f, 0f, 1.1f, 0.22f, -0.10f, 1f, 0f, 0f, 0f, -0.20f, 0f, 1f, 0f, 1f, 0f)
            b.addTri(0f, 0f, -0.20f, 0f, 1f, 1.1f, 0.22f, -0.10f, 1f, 0f, 0f, 0f, 0.18f, 0f, 0f, 0f, -1f, 0f)
            b.addTri(0f, 0f, -0.20f, 0f, 1f, -1.1f, 0.22f, -0.10f, 1f, 0f, 0f, 0f, 0.18f, 0f, 0f, 0f, 1f, 0f)
            b.addTri(0f, 0f, 0.18f, 0f, 0f, -1.1f, 0.22f, -0.10f, 1f, 0f, 0f, 0f, -0.20f, 0f, 1f, 0f, -1f, 0f)
            return b.build()
        }
    }
}
