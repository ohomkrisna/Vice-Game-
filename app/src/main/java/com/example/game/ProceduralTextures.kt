package com.example.game

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.opengl.GLES20
import android.opengl.GLUtils
import kotlin.random.Random

class TexturePack {
    var asphaltRoad: Int = 0
    var asphaltPlain: Int = 0
    var sidewalk: Int = 0
    var sand: Int = 0
    var grass: Int = 0
    var ocean: Int = 0
    var woodPlank: Int = 0
    var palmBark: Int = 0
    var glassTowerBlue: Int = 0
    var glassTowerWarm: Int = 0
    var artDecoFacade: Int = 0
    var concreteWall: Int = 0
    var hazardRamp: Int = 0
    var carBodyNoise: Int = 0
    var crosswalk: Int = 0
    var billboardVice: Int = 0
    var bankSign: Int = 0
    var shopSign: Int = 0
    var hotelSign: Int = 0
    var terracottaRoof: Int = 0
    var houseFacade: Int = 0
    var marbleWall: Int = 0

    fun initAll() {
        asphaltRoad = upload(makeAsphaltRoad(512), wrapRepeat = true)
        asphaltPlain = upload(makeAsphaltPlain(256), wrapRepeat = true)
        sidewalk = upload(makeSidewalk(256), wrapRepeat = true)
        sand = upload(makeSand(256), wrapRepeat = true)
        grass = upload(makeGrass(256), wrapRepeat = true)
        ocean = upload(makeOcean(256), wrapRepeat = true)
        woodPlank = upload(makeWoodPlank(256), wrapRepeat = true)
        palmBark = upload(makePalmBark(128), wrapRepeat = true)
        glassTowerBlue = upload(makeGlassTower(256, isWarm = false), wrapRepeat = true)
        glassTowerWarm = upload(makeGlassTower(256, isWarm = true), wrapRepeat = true)
        artDecoFacade = upload(makeArtDecoFacade(256), wrapRepeat = true)
        concreteWall = upload(makeConcrete(256), wrapRepeat = true)
        hazardRamp = upload(makeHazardRamp(256), wrapRepeat = false)
        carBodyNoise = upload(makeSoftGradientCar(128), wrapRepeat = false)
        crosswalk = upload(makeCrosswalk(256), wrapRepeat = false)
        billboardVice = upload(makeViceBillboard(512, 256), wrapRepeat = false)
        bankSign = upload(makeSignboard(512, 128, "VICE BANK", Color.rgb(18, 28, 48), Color.rgb(248, 206, 84)), wrapRepeat = false)
        shopSign = upload(makeSignboard(512, 128, "SUNSET MART", Color.rgb(24, 52, 68), Color.rgb(66, 240, 224)), wrapRepeat = false)
        hotelSign = upload(makeSignboard(512, 128, "OCEAN HOTEL", Color.rgb(68, 20, 58), Color.rgb(255, 118, 178)), wrapRepeat = false)
        terracottaRoof = upload(makeTerracottaRoof(256), wrapRepeat = true)
        houseFacade = upload(makeHouseFacade(256), wrapRepeat = true)
        marbleWall = upload(makeMarbleWall(256), wrapRepeat = true)
    }

    private fun upload(bitmap: Bitmap, wrapRepeat: Boolean): Int {
        val ids = IntArray(1)
        GLES20.glGenTextures(1, ids, 0)
        val id = ids[0]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, id)
        val wrap = if (wrapRepeat) GLES20.GL_REPEAT else GLES20.GL_CLAMP_TO_EDGE
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, wrap)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, wrap)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bitmap, 0)
        GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
        bitmap.recycle()
        return id
    }

    private fun makeAsphaltPlain(size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(44, 46, 52))
        val p = Paint()
        val rnd = Random(11)
        repeat(4500) {
            val v = rnd.nextInt(32, 68)
            p.color = Color.argb(95, v, v + 1, v + 4)
            val x = rnd.nextFloat() * size
            val y = rnd.nextFloat() * size
            c.drawRect(x, y, x + 2.2f, y + 2.2f, p)
        }
        return bmp
    }

    private fun makeAsphaltRoad(size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(40, 42, 48))
        val p = Paint()
        val rnd = Random(42)
        repeat(9000) {
            val v = rnd.nextInt(28, 66)
            p.color = Color.argb(90, v, v + 1, v + 5)
            val x = rnd.nextFloat() * size
            val y = rnd.nextFloat() * size
            c.drawRect(x, y, x + 2.4f, y + 2.4f, p)
        }
        // Subtle tire wear lanes
        p.color = Color.argb(40, 20, 20, 25)
        c.drawRect(size * 0.14f, 0f, size * 0.36f, size.toFloat(), p)
        c.drawRect(size * 0.64f, 0f, size * 0.86f, size.toFloat(), p)

        // Crisp double yellow center line
        p.color = Color.rgb(245, 198, 56)
        c.drawRect(size * 0.478f, 0f, size * 0.493f, size.toFloat(), p)
        c.drawRect(size * 0.507f, 0f, size * 0.522f, size.toFloat(), p)

        // Edge solid white shoulder stripes
        p.color = Color.rgb(225, 228, 232)
        c.drawRect(size * 0.03f, 0f, size * 0.052f, size.toFloat(), p)
        c.drawRect(size * 0.948f, 0f, size * 0.97f, size.toFloat(), p)

        // Subtle dashed inner lane markers
        p.color = Color.argb(190, 230, 235, 240)
        for (y in 0 until size step (size / 4)) {
            c.drawRect(size * 0.25f, y.toFloat(), size * 0.264f, y + size * 0.12f, p)
            c.drawRect(size * 0.736f, y.toFloat(), size * 0.75f, y + size * 0.12f, p)
        }
        return bmp
    }

    private fun makeSidewalk(size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(184, 180, 174))
        val p = Paint()
        val rnd = Random(77)
        repeat(3500) {
            val v = rnd.nextInt(160, 208)
            p.color = Color.argb(60, v, v - 3, v - 6)
            val x = rnd.nextFloat() * size
            val y = rnd.nextFloat() * size
            c.drawRect(x, y, x + 2f, y + 2f, p)
        }
        p.color = Color.rgb(122, 118, 114)
        p.strokeWidth = 3f
        val step = size / 4
        for (i in 0..4) {
            val pos = (i * step).toFloat()
            c.drawLine(pos, 0f, pos, size.toFloat(), p)
            c.drawLine(0f, pos, size.toFloat(), pos, p)
        }
        return bmp
    }

    private fun makeSand(size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(228, 202, 152))
        val p = Paint()
        val rnd = Random(99)
        // Soft wind ripples
        for (y in 0 until size step 12) {
            p.color = Color.argb(26, 198, 168, 115)
            c.drawRect(0f, y.toFloat(), size.toFloat(), y + 5f, p)
        }
        repeat(6000) {
            val x = rnd.nextFloat() * size
            val y = rnd.nextFloat() * size
            val v = rnd.nextInt(195, 248)
            p.color = Color.argb(85, v, v - 22, v - 64)
            c.drawRect(x, y, x + 2.2f, y + 2.2f, p)
        }
        return bmp
    }

    private fun makeGrass(size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(46, 118, 60))
        val p = Paint()
        val rnd = Random(31)
        repeat(6000) {
            val x = rnd.nextFloat() * size
            val y = rnd.nextFloat() * size
            p.color = Color.argb(100, rnd.nextInt(32, 78), rnd.nextInt(98, 156), rnd.nextInt(40, 74))
            c.drawRect(x, y, x + 2.5f, y + 3.5f, p)
        }
        return bmp
    }

    private fun makeOcean(size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(24, 150, 178))
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val rnd = Random(55)
        repeat(240) {
            val x = rnd.nextFloat() * size
            val y = rnd.nextFloat() * size
            val w = rnd.nextFloat() * 44f + 16f
            val bright = rnd.nextBoolean()
            p.color = if (bright) Color.argb(55, 165, 245, 255) else Color.argb(50, 8, 72, 112)
            c.drawOval(x, y, x + w, y + rnd.nextFloat() * 10f + 5f, p)
        }
        return bmp
    }

    private fun makeWoodPlank(size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(142, 108, 78))
        val p = Paint()
        val rnd = Random(64)
        val planks = 8
        val h = size / planks
        for (i in 0 until planks) {
            val tone = rnd.nextInt(-18, 20)
            p.color = Color.rgb(142 + tone, 108 + tone, 78 + tone / 2)
            c.drawRect(0f, (i * h).toFloat(), size.toFloat(), ((i + 1) * h - 3).toFloat(), p)
            p.color = Color.rgb(66, 48, 34)
            c.drawRect(0f, ((i + 1) * h - 3).toFloat(), size.toFloat(), ((i + 1) * h).toFloat(), p)
        }
        return bmp
    }

    private fun makePalmBark(size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(122, 92, 68))
        val p = Paint()
        for (y in 0 until size step 12) {
            p.color = Color.rgb(86, 64, 46)
            c.drawRect(0f, y.toFloat(), size.toFloat(), y + 4f, p)
            p.color = Color.rgb(146, 114, 84)
            c.drawRect(0f, y + 4f, size.toFloat(), y + 8f, p)
        }
        return bmp
    }

    private fun makeGlassTower(size: Int, isWarm: Boolean): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        // Mullion frame base
        c.drawColor(if (isWarm) Color.rgb(58, 56, 66) else Color.rgb(32, 46, 64))
        val p = Paint()
        val rnd = Random(if (isWarm) 202 else 101)
        val cols = 6
        val rows = 10
        val cw = size / cols.toFloat()
        val rh = size / rows.toFloat()
        for (r in 0 until rows) {
            for (col in 0 until cols) {
                val lit = rnd.nextFloat()
                if (lit > 0.72f) {
                    // Warm lit interior window (triggers window glow shader!)
                    p.color = if (rnd.nextFloat() > 0.25f) {
                        Color.rgb(245, 224, 178)
                    } else {
                        Color.rgb(185, 235, 250)
                    }
                } else {
                    val baseR = if (isWarm) 108 else 56
                    val baseG = if (isWarm) 118 else 96
                    val baseB = if (isWarm) 136 else 138
                    val d = rnd.nextInt(-14, 22)
                    p.color = Color.rgb(baseR + d, baseG + d, baseB + d)
                }
                c.drawRect(col * cw + 3.5f, r * rh + 3.5f, (col + 1) * cw - 3.5f, (r + 1) * rh - 3.5f, p)
            }
        }
        return bmp
    }

    private fun makeArtDecoFacade(size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(232, 226, 218))
        val p = Paint()
        val rnd = Random(303)
        // Architectural horizontal cornices
        val rows = 5
        val rh = size / rows.toFloat()
        for (r in 0 until rows) {
            p.color = Color.argb(65, 255, 255, 255)
            c.drawRect(0f, r * rh, size.toFloat(), r * rh + 5f, p)
            p.color = Color.argb(55, 60, 50, 56)
            c.drawRect(0f, (r + 1) * rh - 5f, size.toFloat(), (r + 1) * rh, p)
            // Windows per floor
            for (col in 0 until 4) {
                val wx = col * (size / 4f) + 10f
                val wy = r * rh + 12f
                val ww = (size / 4f) - 20f
                val wh = rh - 22f
                p.color = if (rnd.nextFloat() > 0.55f) Color.rgb(252, 224, 165) else Color.rgb(66, 86, 112)
                c.drawRect(wx, wy, wx + ww, wy + wh, p)
                // Window balcony bar
                p.color = Color.rgb(200, 194, 186)
                c.drawRect(wx - 2f, wy + wh - 6f, wx + ww + 2f, wy + wh, p)
            }
        }
        return bmp
    }

    private fun makeConcrete(size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(168, 166, 162))
        val p = Paint()
        val rnd = Random(88)
        repeat(2400) {
            val v = rnd.nextInt(142, 192)
            p.color = Color.argb(70, v, v, v - 2)
            c.drawRect(rnd.nextFloat() * size, rnd.nextFloat() * size, rnd.nextFloat() * size + 4f, rnd.nextFloat() * size + 4f, p)
        }
        return bmp
    }

    private fun makeHazardRamp(size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(245, 190, 42))
        val p = Paint()
        p.color = Color.rgb(34, 34, 40)
        p.strokeWidth = 24f
        var x = -size
        while (x < size * 2) {
            c.drawLine(x.toFloat(), 0f, (x + size).toFloat(), size.toFloat(), p)
            x += 58
        }
        return bmp
    }

    private fun makeSoftGradientCar(size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint()
        p.shader = LinearGradient(
            0f, 0f, 0f, size.toFloat(),
            Color.rgb(255, 255, 255), Color.rgb(218, 222, 230),
            Shader.TileMode.CLAMP,
        )
        c.drawRect(0f, 0f, size.toFloat(), size.toFloat(), p)
        return bmp
    }

    private fun makeCrosswalk(size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(42, 44, 52))
        val p = Paint()
        p.color = Color.rgb(236, 238, 242)
        val stripes = 7
        val step = size / (stripes * 2f)
        for (i in 0 until stripes) {
            val sx = step * (i * 2 + 0.5f)
            c.drawRect(sx, size * 0.14f, sx + step, size * 0.86f, p)
        }
        return bmp
    }

    private fun makeViceBillboard(w: Int, h: Int): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val bg = Paint()
        bg.shader = LinearGradient(
            0f, 0f, w.toFloat(), h.toFloat(),
            Color.rgb(22, 16, 56), Color.rgb(255, 66, 132),
            Shader.TileMode.CLAMP,
        )
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bg)
        val sun = Paint(Paint.ANTI_ALIAS_FLAG)
        sun.color = Color.rgb(255, 206, 86)
        c.drawCircle(w * 0.78f, h * 0.54f, h * 0.34f, sun)
        val border = Paint()
        border.color = Color.rgb(44, 230, 224)
        border.style = Paint.Style.STROKE
        border.strokeWidth = 10f
        c.drawRect(6f, 6f, w - 6f, h - 6f, border)
        val txt = Paint(Paint.ANTI_ALIAS_FLAG)
        txt.color = Color.WHITE
        txt.textSize = 68f
        txt.isFakeBoldText = true
        c.drawText("VICE", 34f, 118f, txt)
        txt.color = Color.rgb(44, 230, 224)
        txt.textSize = 46f
        c.drawText("HORIZON", 34f, 178f, txt)
        return bmp
    }

    private fun makeSignboard(w: Int, h: Int, label: String, bgColor: Int, fgColor: Int): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(bgColor)
        val border = Paint()
        border.color = fgColor
        border.style = Paint.Style.STROKE
        border.strokeWidth = 8f
        c.drawRect(5f, 5f, w - 5f, h - 5f, border)
        val txt = Paint(Paint.ANTI_ALIAS_FLAG)
        txt.color = fgColor
        txt.textSize = 58f
        txt.isFakeBoldText = true
        txt.textAlign = Paint.Align.CENTER
        val fm = txt.fontMetrics
        val baseline = h * 0.5f - (fm.ascent + fm.descent) * 0.5f
        c.drawText(label, w * 0.5f, baseline, txt)
        return bmp
    }

    private fun makeTerracottaRoof(size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(192, 92, 60))
        val p = Paint()
        val rows = 8
        val cols = 8
        val rh = size / rows.toFloat()
        val cw = size / cols.toFloat()
        val rnd = Random(515)
        for (r in 0 until rows) {
            for (col in 0 until cols) {
                val d = rnd.nextInt(-18, 22)
                p.color = Color.rgb((196 + d).coerceIn(0, 255), (94 + d / 2).coerceIn(0, 255), (62 + d / 3).coerceIn(0, 255))
                val x0 = col * cw + (if (r % 2 == 0) 0f else cw * 0.25f)
                c.drawRect(x0 % size, r * rh, (x0 % size) + cw - 2f, (r + 1) * rh - 3f, p)
            }
            p.color = Color.argb(90, 92, 34, 18)
            c.drawRect(0f, (r + 1) * rh - 4f, size.toFloat(), (r + 1) * rh, p)
        }
        return bmp
    }

    private fun makeHouseFacade(size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(242, 232, 214))
        val p = Paint()
        val rnd = Random(616)
        repeat(1400) {
            val v = rnd.nextInt(222, 250)
            p.color = Color.argb(42, v, v - 10, v - 22)
            val x = rnd.nextFloat() * size
            val y = rnd.nextFloat() * size
            c.drawRect(x, y, x + 3f, y + 3f, p)
        }
        // Two warm framed windows with shutters
        for (cx in floatArrayOf(size * 0.26f, size * 0.74f)) {
            p.color = Color.rgb(168, 128, 92)
            c.drawRect(cx - 34f, size * 0.28f, cx + 34f, size * 0.62f, p)
            p.color = Color.rgb(252, 224, 168)
            c.drawRect(cx - 26f, size * 0.31f, cx + 26f, size * 0.59f, p)
            p.color = Color.rgb(242, 236, 226)
            c.drawRect(cx - 2f, size * 0.31f, cx + 2f, size * 0.59f, p)
            c.drawRect(cx - 26f, size * 0.44f, cx + 26f, size * 0.46f, p)
        }
        return bmp
    }

    private fun makeMarbleWall(size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(232, 228, 218))
        val p = Paint()
        val rnd = Random(717)
        repeat(4) {
            val step = size / 4f
            p.color = Color.argb(45, 140, 134, 122)
            c.drawRect(0f, it * step, size.toFloat(), it * step + 3f, p)
            c.drawRect(it * step, 0f, it * step + 3f, size.toFloat(), p)
        }
        p.color = Color.argb(38, 175, 168, 152)
        p.strokeWidth = 2f
        repeat(16) {
            val sx = rnd.nextFloat() * size
            val sy = rnd.nextFloat() * size
            c.drawLine(sx, sy, sx + rnd.nextFloat() * 64f - 32f, sy + rnd.nextFloat() * 48f, p)
        }
        return bmp
    }
}
