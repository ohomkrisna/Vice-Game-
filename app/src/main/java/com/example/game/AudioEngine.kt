package com.example.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * Real-time low-latency procedural audio synthesizer for:
 * - Dynamic car engine RPM harmonic drone (slows down pitch in Bullet-Time!)
 * - Tire drift screech & wet-road splash noise
 * - Tropical rain patter ambiance & rolling thunderstorm booms
 * - Alternating police siren wail
 * - Subtle ambient synthwave Vice radio pulse
 * - One-shot SFX: Pistol, SMG burst, EMP Shotgun boom, Power Dash whoosh, collisions, chimes, fanfare
 */
class AudioEngine {
    private val sampleRate = 22050
    private var audioTrack: AudioTrack? = null
    private var audioThread: Thread? = null

    @Volatile private var running = false
    @Volatile var muted = false
    @Volatile var radioEnabled = true

    @Volatile private var inVehicle = false
    @Volatile private var speedNorm = 0f
    @Volatile private var drifting = false
    @Volatile private var nosActive = false
    @Volatile private var policeNearby = false
    @Volatile private var isPlaying = false
    @Volatile private var rainIntensity = 0f
    @Volatile private var timeScale = 1f

    // One-shot trigger counters
    @Volatile private var shotTimer = 0f
    @Volatile private var shotPitch = 1f
    @Volatile private var crashTimer = 0f
    @Volatile private var crashStrength = 0f
    @Volatile private var thunderTimer = 0f
    @Volatile private var dashTimer = 0f
    @Volatile private var chimeTimer = 0f
    @Volatile private var fanfareTimer = 0f

    fun start() {
        if (running) return
        running = true
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        ).coerceAtLeast(2048)

        audioTrack = try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(sampleRate)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        } catch (_: Throwable) {
            null
        }
        audioTrack?.play()

        audioThread = Thread {
            val chunk = ShortArray(512)
            val rnd = Random(123)
            var engPhase = 0.0
            var sirenPhase = 0.0
            var sirenMod = 0.0
            var musicTime = 0.0
            var padPhase1 = 0.0
            var padPhase2 = 0.0
            var bassPhase = 0.0
            var rainLP = 0.0

            val bassRoots = doubleArrayOf(55.0, 43.65, 65.41, 49.0)
            val padNotes = arrayOf(
                doubleArrayOf(220.0, 261.63),
                doubleArrayOf(174.61, 220.0),
                doubleArrayOf(261.63, 329.63),
                doubleArrayOf(196.0, 246.94),
            )

            val dt = 1.0 / sampleRate
            while (running) {
                val track = audioTrack ?: break
                val isMute = muted
                val veh = inVehicle
                val spd = speedNorm
                val drf = drifting
                val nos = nosActive
                val pol = policeNearby
                val active = isPlaying
                val radio = radioEnabled
                val rain = rainIntensity
                val tScale = timeScale.toDouble().coerceIn(0.32, 1.0)

                for (i in chunk.indices) {
                    if (isMute) {
                        chunk[i] = 0
                        continue
                    }
                    var sample = 0.0

                    // 1. Dynamic Engine RPM synthesizer (shifts pitch during Bullet-Time!)
                    if (active && veh) {
                        val freq = (52.0 + spd * 122.0 + (if (nos) 42.0 else 0.0)) * (0.55 + tScale * 0.45)
                        engPhase += 2.0 * PI * freq * dt
                        val saw = ((engPhase / (2.0 * PI)) % 1.0) * 2.0 - 1.0
                        val sub = sin(engPhase * 0.5)
                        val mid = sin(engPhase * 2.0) * 0.48
                        sample += (saw * 0.14 + sub * 0.15 + mid * 0.08) * (0.55 + spd * 0.45)

                        if (nos) {
                            sample += (rnd.nextDouble() * 2.0 - 1.0) * 0.12
                        }
                        if (drf && spd > 0.16f) {
                            val screech = sin(engPhase * 14.0) * 0.055 + (rnd.nextDouble() * 2.0 - 1.0) * (0.065 + rain * 0.04)
                            sample += screech * 0.65
                        }
                    }

                    // 2. Ambient Tropical Rain Patter (low-pass filtered soft hiss)
                    if (rain > 0.05f) {
                        val rawNoise = rnd.nextDouble() * 2.0 - 1.0
                        rainLP += 0.18 * (rawNoise - rainLP)
                        sample += rainLP * rain * 0.16
                    }

                    // 3. Rolling Thunderstorm Boom
                    if (thunderTimer > 0f) {
                        val env = (thunderTimer / 1.45f).coerceIn(0f, 1f)
                        val rumble = sin(thunderTimer * 95.0) * 0.35 + sin(thunderTimer * 48.0) * 0.40 + (rnd.nextDouble() * 2.0 - 1.0) * 0.35
                        sample += rumble * env * env * 0.42
                        thunderTimer = (thunderTimer - dt.toFloat()).coerceAtLeast(0f)
                    }

                    // 4. Police Siren Wail
                    if (active && pol) {
                        sirenMod += 1.45 * tScale * dt
                        val f = (680.0 + sin(sirenMod * 2.0 * PI) * 260.0) * (0.65 + tScale * 0.35)
                        sirenPhase += 2.0 * PI * f * dt
                        sample += sin(sirenPhase) * 0.08
                    }

                    // 5. Soft Vice Synthwave Radio Bed
                    if (radio) {
                        musicTime += dt * (0.7 + tScale * 0.3)
                        val bar = ((musicTime / 2.666).toInt()) % 4
                        val beatPos = (musicTime % 0.333) / 0.333
                        val root = bassRoots[bar] * (0.85 + tScale * 0.15)
                        bassPhase += 2.0 * PI * root * dt
                        val bassEnv = (1.0 - beatPos * 0.72).coerceIn(0.0, 1.0)
                        sample += (sin(bassPhase) + 0.35 * sin(bassPhase * 2.0)) * bassEnv * (if (active) 0.052 else 0.075)

                        val chord = padNotes[bar]
                        padPhase1 += 2.0 * PI * chord[0] * dt
                        padPhase2 += 2.0 * PI * chord[1] * dt
                        sample += (sin(padPhase1) + sin(padPhase2)) * (if (active) 0.017 else 0.026)
                    }

                    // 6. One-shot Weapon Fire (Pistol / SMG / EMP Shotgun)
                    if (shotTimer > 0f) {
                        val dur = if (shotPitch < 0.7f) 0.24f else 0.13f
                        val env = (shotTimer / dur).coerceIn(0f, 1f)
                        sample += ((rnd.nextDouble() * 2.0 - 1.0) * 0.56 + sin(shotTimer * 420.0 * shotPitch) * 0.28) * env * env
                        shotTimer = (shotTimer - dt.toFloat()).coerceAtLeast(0f)
                    }

                    // 7. One-shot Power Dash / Shockwave Whoosh
                    if (dashTimer > 0f) {
                        val env = (dashTimer / 0.32f).coerceIn(0f, 1f)
                        sample += (sin(dashTimer * 260.0) * 0.22 + (rnd.nextDouble() * 2.0 - 1.0) * 0.26) * env
                        dashTimer = (dashTimer - dt.toFloat()).coerceAtLeast(0f)
                    }

                    // 8. One-shot Crash Crunch
                    if (crashTimer > 0f) {
                        val env = (crashTimer / 0.24f).coerceIn(0f, 1f) * crashStrength
                        sample += (rnd.nextDouble() * 2.0 - 1.0) * 0.44 * env
                        crashTimer = (crashTimer - dt.toFloat()).coerceAtLeast(0f)
                    }

                    // 9. Pickup Chime
                    if (chimeTimer > 0f) {
                        val f = if (chimeTimer > 0.11f) 880.0 else 1320.0
                        sample += sin(chimeTimer * 2.0 * PI * f) * 0.16 * (chimeTimer / 0.22f)
                        chimeTimer = (chimeTimer - dt.toFloat()).coerceAtLeast(0f)
                    }

                    // 10. Mission Complete Fanfare
                    if (fanfareTimer > 0f) {
                        val f = when {
                            fanfareTimer > 0.45f -> 523.25
                            fanfareTimer > 0.30f -> 659.25
                            fanfareTimer > 0.15f -> 783.99
                            else -> 1046.50
                        }
                        sample += sin(fanfareTimer * 2.0 * PI * f) * 0.18 * (fanfareTimer / 0.6f).coerceIn(0f, 1f)
                        fanfareTimer = (fanfareTimer - dt.toFloat()).coerceAtLeast(0f)
                    }

                    val clamped = (sample * 19500.0).coerceIn(-32000.0, 32000.0).toInt().toShort()
                    chunk[i] = clamped
                }

                try {
                    track.write(chunk, 0, chunk.size)
                } catch (_: Throwable) {
                    break
                }
            }
        }.apply {
            isDaemon = true
            name = "ViceAudioEngine"
            start()
        }
    }

    fun updateLoopState(
        playing: Boolean,
        driving: Boolean,
        speedNorm: Float,
        drifting: Boolean,
        nos: Boolean,
        policeActive: Boolean,
        rainIntensity: Float = 0f,
        timeScale: Float = 1f,
    ) {
        this.isPlaying = playing
        this.inVehicle = driving
        this.speedNorm = speedNorm.coerceIn(0f, 1.35f)
        this.drifting = drifting
        this.nosActive = nos
        this.policeNearby = policeActive
        this.rainIntensity = rainIntensity.coerceIn(0f, 1f)
        this.timeScale = timeScale.coerceIn(0.32f, 1f)
    }

    fun playShot(pitch: Float = 1.0f) {
        shotPitch = pitch
        shotTimer = if (pitch < 0.7f) 0.24f else 0.13f
    }
    fun playDash() { dashTimer = 0.32f }
    fun playThunder() { thunderTimer = 1.45f }
    fun playCrash(strength: Float = 0.8f) {
        crashStrength = strength.coerceIn(0.25f, 1.0f)
        crashTimer = 0.24f
    }
    fun playChime() { chimeTimer = 0.22f }
    fun playFanfare() { fanfareTimer = 0.62f }

    fun stop() {
        running = false
        try {
            audioThread?.join(250)
        } catch (_: Throwable) { }
        try {
            audioTrack?.stop()
            audioTrack?.release()
        } catch (_: Throwable) { }
        audioTrack = null
    }
}
