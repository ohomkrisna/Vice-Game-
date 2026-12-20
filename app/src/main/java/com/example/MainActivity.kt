package com.example

import android.opengl.GLSurfaceView
import android.os.Bundle
import javax.microedition.khronos.egl.EGL10
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.egl.EGLDisplay
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.GamePhase
import com.example.game.GameRenderer
import com.example.ui.GameViewModel
import com.example.ui.components.GameHudOverlay
import com.example.ui.components.PauseGarageSheet
import com.example.ui.components.TitleOverlay
import com.example.ui.theme.ViceHorizonTheme

class MainActivity : ComponentActivity() {
    private val viewModel: GameViewModel by viewModels()
    private var glView: GLSurfaceView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        hideSystemBars()

        setContent {
            ViceHorizonTheme {
                ViceHorizonApp(
                    viewModel = viewModel,
                    onGlViewReady = { glView = it },
                )
            }
        }
    }

    private fun hideSystemBars() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }

    override fun onResume() {
        super.onResume()
        glView?.onResume()
        hideSystemBars()
    }

    override fun onPause() {
        glView?.onPause()
        super.onPause()
    }
}

@Composable
private fun ViceHorizonApp(
    viewModel: GameViewModel,
    onGlViewReady: (GLSurfaceView) -> Unit,
) {
    val hud by viewModel.hudState.collectAsStateWithLifecycle()
    val renderer = remember { GameRenderer(viewModel.engine) }

    BackHandler(enabled = hud.phase == GamePhase.PLAYING || hud.phase == GamePhase.PAUSED) {
        if (hud.phase == GamePhase.PAUSED) {
            viewModel.startGame()
        } else {
            viewModel.pauseGame()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Live 3D OpenGL World Surface running continuously behind UI!
        AndroidView(
            factory = { ctx ->
                GLSurfaceView(ctx).apply {
                    setEGLContextClientVersion(2)
                    setEGLConfigChooser(SafeDepthConfigChooser())
                    preserveEGLContextOnPause = true
                    setRenderer(renderer)
                    renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                    onGlViewReady(this)
                }
            },
            modifier = Modifier.fillMaxSize(),
        )

        when (hud.phase) {
            GamePhase.TITLE -> {
                TitleOverlay(
                    currentTime = hud.timeOfDay,
                    currentWeather = hud.weather,
                    radioOn = hud.radioOn,
                    cash = hud.cash,
                    onPlay = { viewModel.startGame() },
                    onSelectTime = { viewModel.setTimeOfDay(it) },
                    onCycleWeather = { viewModel.cycleWeather() },
                    onToggleRadio = { viewModel.toggleRadio() },
                )
            }
            GamePhase.PLAYING, GamePhase.WASTED -> {
                GameHudOverlay(
                    hud = hud,
                    engine = viewModel.engine,
                    onOpenPause = { viewModel.pauseGame() },
                    onCycleCamera = { viewModel.cycleCameraMode() },
                    onCycleTime = { viewModel.cycleTimeOfDay() },
                    onCycleWeather = { viewModel.cycleWeather() },
                    onCycleWeapon = { viewModel.cycleWeapon() },
                    onToggleSlowMo = { viewModel.toggleSlowMo() },
                    onToggleRadio = { viewModel.toggleRadio() },
                    onRespawn = { viewModel.respawn() },
                )
            }
            GamePhase.PAUSED -> {
                PauseGarageSheet(
                    hud = hud,
                    onResume = { viewModel.startGame() },
                    onRestart = { viewModel.restart() },
                    onSelectTime = { viewModel.setTimeOfDay(it) },
                    onSelectWeather = { viewModel.setWeather(it) },
                    onToggleMute = { viewModel.toggleMute() },
                    onSpawnVehicle = { viewModel.spawnVehicle(it) },
                    onApplyPaint = { viewModel.applyPaint(it) },
                    onLaunchMission = { viewModel.launchMission(it) },
                )
            }
        }
    }
}

private class SafeDepthConfigChooser : GLSurfaceView.EGLConfigChooser {
    override fun chooseConfig(egl: EGL10, display: EGLDisplay): EGLConfig {
        val candidates = arrayOf(
            intArrayOf(
                EGL10.EGL_RENDERABLE_TYPE, 4,
                EGL10.EGL_RED_SIZE, 8, EGL10.EGL_GREEN_SIZE, 8, EGL10.EGL_BLUE_SIZE, 8, EGL10.EGL_ALPHA_SIZE, 8,
                EGL10.EGL_DEPTH_SIZE, 24, EGL10.EGL_NONE,
            ),
            intArrayOf(
                EGL10.EGL_RENDERABLE_TYPE, 4,
                EGL10.EGL_RED_SIZE, 8, EGL10.EGL_GREEN_SIZE, 8, EGL10.EGL_BLUE_SIZE, 8, EGL10.EGL_ALPHA_SIZE, 8,
                EGL10.EGL_DEPTH_SIZE, 16, EGL10.EGL_NONE,
            ),
            intArrayOf(
                EGL10.EGL_RENDERABLE_TYPE, 4,
                EGL10.EGL_RED_SIZE, 8, EGL10.EGL_GREEN_SIZE, 8, EGL10.EGL_BLUE_SIZE, 8,
                EGL10.EGL_DEPTH_SIZE, 16, EGL10.EGL_NONE,
            ),
            intArrayOf(
                EGL10.EGL_RENDERABLE_TYPE, 4,
                EGL10.EGL_RED_SIZE, 5, EGL10.EGL_GREEN_SIZE, 6, EGL10.EGL_BLUE_SIZE, 5,
                EGL10.EGL_DEPTH_SIZE, 16, EGL10.EGL_NONE,
            ),
            intArrayOf(
                EGL10.EGL_RENDERABLE_TYPE, 4,
                EGL10.EGL_DEPTH_SIZE, 16, EGL10.EGL_NONE,
            ),
            intArrayOf(EGL10.EGL_RENDERABLE_TYPE, 4, EGL10.EGL_NONE),
        )
        val numConfig = IntArray(1)
        val configs = arrayOfNulls<EGLConfig>(1)
        for (spec in candidates) {
            if (egl.eglChooseConfig(display, spec, configs, 1, numConfig) && numConfig[0] > 0 && configs[0] != null) {
                return configs[0]!!
            }
        }
        error("No compatible OpenGL ES 2.0 EGL config found")
    }
}
