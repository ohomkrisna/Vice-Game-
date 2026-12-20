package com.example.game

import android.opengl.GLES20
import android.util.Log

class ShaderProgram(
    vertexSource: String,
    fragmentSource: String,
    private val tag: String,
) {
    val programId: Int
    val isValid: Boolean

    init {
        val vert = compileShader(GLES20.GL_VERTEX_SHADER, vertexSource)
        val frag = compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentSource)
        val prog = GLES20.glCreateProgram()
        GLES20.glAttachShader(prog, vert)
        GLES20.glAttachShader(prog, frag)
        GLES20.glLinkProgram(prog)
        val status = IntArray(1)
        GLES20.glGetProgramiv(prog, GLES20.GL_LINK_STATUS, status, 0)
        if (status[0] == 0) {
            Log.e(tag, "Program link failed: ${GLES20.glGetProgramInfoLog(prog)}")
            isValid = false
        } else {
            isValid = vert != 0 && frag != 0
        }
        if (vert != 0) GLES20.glDeleteShader(vert)
        if (frag != 0) GLES20.glDeleteShader(frag)
        programId = prog
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES20.glCreateShader(type)
        if (shader == 0) return 0
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        val status = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            Log.e(tag, "Shader compile failed: ${GLES20.glGetShaderInfoLog(shader)}")
            GLES20.glDeleteShader(shader)
            return 0
        }
        return shader
    }

    fun use() {
        GLES20.glUseProgram(programId)
    }

    fun attr(name: String): Int = GLES20.glGetAttribLocation(programId, name)
    fun uni(name: String): Int = GLES20.glGetUniformLocation(programId, name)
}

object Shaders {
    /**
     * Bulletproof GLES 2.0 PBR-inspired shader:
     * - highp float where supported to avoid coordinate precision loss across ±600m city
     * - safe pow(max(x, 0.0001), y) & safe normalize() to eliminate NaN/black pixels on all GPUs
     * - Hemisphere sky/ground lighting, Blinn-Phong specular, Fresnel rim, rain puddles & lightning
     */
    const val WORLD_VERT = """
        attribute vec3 aPos;
        attribute vec3 aNormal;
        attribute vec2 aTexCoord;

        uniform mat4 uMVP;
        uniform mat4 uModel;
        uniform vec2 uUvScale;
        uniform vec2 uUvOffset;
        uniform float uWaveAmp;
        uniform float uTime;

        varying vec3 vWorldPos;
        varying vec3 vNormal;
        varying vec2 vUv;

        void main() {
            vec3 pos = aPos;
            if (uWaveAmp > 0.001) {
                pos.y += sin(pos.x * 0.14 + uTime * 2.2) * cos(pos.z * 0.11 + uTime * 1.7) * uWaveAmp;
                pos.y += sin((pos.x - pos.z) * 0.08 + uTime * 1.4) * (uWaveAmp * 0.65);
            }
            vec4 worldPos = uModel * vec4(pos, 1.0);
            vWorldPos = worldPos.xyz;
            vec3 nWorld = uModel[0].xyz * aNormal.x + uModel[1].xyz * aNormal.y + uModel[2].xyz * aNormal.z;
            float nLen = max(length(nWorld), 0.0001);
            vNormal = nWorld / nLen;
            vUv = aTexCoord * uUvScale + uUvOffset;
            gl_Position = uMVP * vec4(pos, 1.0);
        }
    """

    const val WORLD_FRAG = """
        #ifdef GL_FRAGMENT_PRECISION_HIGH
        precision highp float;
        #else
        precision mediump float;
        #endif

        varying vec3 vWorldPos;
        varying vec3 vNormal;
        varying vec2 vUv;

        uniform sampler2D uTex;
        uniform float uUseTex;
        uniform vec4 uBaseColor;
        uniform vec3 uEmission;
        uniform float uSpecular;
        uniform float uShininess;
        uniform float uNightFactor;
        uniform float uWindowGlow;
        uniform float uRimPower;
        uniform float uWetness;
        uniform float uWetReflective;
        uniform float uLightning;
        uniform float uTime;

        uniform vec3 uCameraPos;
        uniform vec3 uSunDir;
        uniform vec3 uSunColor;
        uniform vec3 uAmbientSky;
        uniform vec3 uAmbientGround;
        uniform vec3 uFogColor;
        uniform float uFogDensity;

        float puddleMask(vec2 p) {
            float n1 = sin(p.x * 0.11 + p.y * 0.07) * cos(p.y * 0.13 - p.x * 0.05);
            float n2 = sin(p.x * 0.27 - p.y * 0.21);
            return smoothstep(0.15, 0.72, n1 * 0.65 + n2 * 0.35);
        }

        void main() {
            vec3 texRgb = vec3(1.0);
            float texA = 1.0;
            if (uUseTex > 0.5) {
                vec4 t = texture2D(uTex, vUv);
                texRgb = t.rgb;
                texA = t.a;
            }
            vec3 albedo = texRgb * uBaseColor.rgb;
            vec3 N = vNormal / max(length(vNormal), 0.0001);
            vec3 vVec = uCameraPos - vWorldPos;
            float dist = length(vVec);
            vec3 V = vVec / max(dist, 0.0001);
            vec3 L = uSunDir / max(length(uSunDir), 0.0001);

            float effSpec = uSpecular;
            float effShine = max(uShininess, 1.0);
            float effRim = uRimPower;
            vec3 puddleBounce = vec3(0.0);
            if (uWetReflective > 0.5 && uWetness > 0.02) {
                float pMask = puddleMask(vWorldPos.xz);
                float wet = uWetness * (0.45 + 0.55 * pMask);
                albedo *= (1.0 - wet * 0.34);
                effSpec += wet * 1.45;
                effShine = mix(effShine, 82.0, wet);
                effRim += wet * 0.52;
                float ripple = sin(length(fract(vWorldPos.xz * 0.45) - 0.5) * 28.0 - uTime * 9.0) * 0.08 * pMask * uWetness;
                vec3 skyBounce = mix(uFogColor, uAmbientSky * 1.6 + vec3(0.22, 0.12, 0.28) * uNightFactor, 0.55);
                puddleBounce = skyBounce * (wet * 0.26 * pMask + max(ripple, 0.0));
            }

            float hemi = N.y * 0.5 + 0.5;
            vec3 lightFlash = vec3(0.75, 0.86, 1.0) * uLightning * 1.1;
            vec3 ambient = (mix(uAmbientGround, uAmbientSky, hemi) + lightFlash * 0.65) * albedo;

            float ndl = max(dot(N, L), 0.0);
            vec3 diffuse = (uSunColor + lightFlash) * albedo * ndl * 0.96;

            vec3 hVec = L + V;
            vec3 H = hVec / max(length(hVec), 0.0001);
            float specAngle = max(dot(N, H), 0.0001);
            float spec = pow(specAngle, effShine) * effSpec * max(ndl, 0.32 + uWetness * 0.45);
            vec3 specColor = (uSunColor + lightFlash) * spec;

            float rimBase = max(1.0 - max(dot(N, V), 0.0), 0.0001);
            float fresnel = pow(rimBase, 2.8) * effRim;
            vec3 rimColor = mix(uSunColor, uFogColor, 0.45) * fresnel;

            vec3 emissive = uEmission;
            if (uWindowGlow > 0.01 && uUseTex > 0.5) {
                float lum = dot(texRgb, vec3(0.299, 0.587, 0.114));
                float windowMask = smoothstep(0.60, 0.90, lum);
                vec3 warmGlow = texRgb * windowMask * (0.20 + uNightFactor * 0.95) * uWindowGlow * vec3(1.18, 0.96, 0.72);
                emissive += warmGlow;
            }

            vec3 color = ambient + diffuse + specColor + rimColor + puddleBounce + emissive;

            float dFog = max(dist * uFogDensity, 0.0001);
            float fogFactor = clamp(1.0 - exp(-pow(dFog, 1.65)), 0.0, 1.0);
            vec3 finalFog = uFogColor + vec3(0.55, 0.65, 0.82) * uLightning * 0.75;
            color = mix(color, finalFog, fogFactor);

            gl_FragColor = vec4(clamp(color, 0.0, 1.0), uBaseColor.a * texA);
        }
    """

    const val SKY_VERT = """
        attribute vec3 aPos;
        uniform mat4 uMVP;
        varying vec3 vDir;
        void main() {
            vDir = aPos;
            gl_Position = uMVP * vec4(aPos, 1.0);
        }
    """

    const val SKY_FRAG = """
        #ifdef GL_FRAGMENT_PRECISION_HIGH
        precision highp float;
        #else
        precision mediump float;
        #endif

        varying vec3 vDir;

        uniform vec3 uZenithColor;
        uniform vec3 uHorizonColor;
        uniform vec3 uSunDir;
        uniform vec3 uSunDiscColor;
        uniform float uTime;
        uniform float uNightFactor;
        uniform float uStormFactor;
        uniform float uLightning;

        float hash21(vec2 p) {
            p = fract(p * vec2(123.34, 456.21));
            p += dot(p, p + 45.32);
            return fract(p.x * p.y);
        }

        float noise(vec2 p) {
            vec2 i = floor(p);
            vec2 f = fract(p);
            f = f * f * (3.0 - 2.0 * f);
            float a = hash21(i);
            float b = hash21(i + vec2(1.0, 0.0));
            float c = hash21(i + vec2(0.0, 1.0));
            float d = hash21(i + vec2(1.0, 1.0));
            return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
        }

        void main() {
            vec3 d = vDir / max(length(vDir), 0.0001);
            float h = clamp(d.y, 0.0001, 1.0);
            vec3 zenith = mix(uZenithColor, vec3(0.08, 0.11, 0.18), uStormFactor * 0.72);
            vec3 horizon = mix(uHorizonColor, vec3(0.24, 0.28, 0.36), uStormFactor * 0.65);
            vec3 sky = mix(horizon, zenith, pow(h, 0.52));

            vec3 sDir = uSunDir / max(length(uSunDir), 0.0001);
            float sunAmt = max(dot(d, sDir), 0.0001);
            float sunVis = 1.0 - uStormFactor * 0.78;
            sky += uSunDiscColor * pow(sunAmt, 5.5) * 0.48 * sunVis;
            sky += uSunDiscColor * smoothstep(0.9960, 0.9990, sunAmt) * 1.6 * sunVis;

            if (d.y > 0.025) {
                vec2 cloudUv = d.xz / (d.y + 0.16) * 2.2 + vec2(uTime * 0.016, uTime * 0.009);
                float c1 = noise(cloudUv);
                float c2 = noise(cloudUv * 2.2 + vec2(4.1, 2.3));
                float thresh = mix(0.46, 0.22, uStormFactor);
                float cloud = smoothstep(thresh, 0.80, c1 * 0.65 + c2 * 0.35);
                float fade = smoothstep(0.025, 0.26, d.y);
                vec3 cloudLit = mix(horizon * 1.12, uSunDiscColor, (0.28 + 0.46 * pow(sunAmt, 3.0)) * sunVis);
                cloudLit = mix(cloudLit, vec3(0.16, 0.20, 0.28), uStormFactor * 0.62);
                cloudLit += vec3(0.65, 0.78, 1.0) * uLightning * 1.25;
                float cAlpha = mix(0.52 - uNightFactor * 0.24, 0.84, uStormFactor);
                sky = mix(sky, cloudLit, cloud * fade * cAlpha);
            }

            sky += vec3(0.55, 0.70, 0.98) * uLightning * 0.75;

            if (uNightFactor > 0.35 && uStormFactor < 0.35 && d.y > 0.08) {
                vec2 starUv = floor(d.xz / (d.y + 0.1) * 95.0);
                float s = hash21(starUv);
                if (s > 0.993) {
                    float twinkle = 0.6 + 0.4 * sin(uTime * 3.5 + s * 200.0);
                    sky += vec3(0.85, 0.92, 1.0) * twinkle * smoothstep(0.35, 0.95, uNightFactor) * smoothstep(0.08, 0.38, d.y) * (1.0 - uStormFactor * 2.0);
                }
            }

            gl_FragColor = vec4(clamp(sky, 0.0, 1.0), 1.0);
        }
    """

    const val FLAT_VERT = """
        attribute vec3 aPos;
        uniform mat4 uMVP;
        void main() {
            gl_Position = uMVP * vec4(aPos, 1.0);
        }
    """

    const val FLAT_FRAG = """
        precision mediump float;
        uniform vec4 uColor;
        void main() {
            gl_FragColor = uColor;
        }
    """
}
