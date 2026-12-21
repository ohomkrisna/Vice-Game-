package com.example.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.game.AudioEngine
import com.example.game.GameEngine
import com.example.game.HudSnapshot
import com.example.game.PaintSwatch
import com.example.game.TimeOfDay
import com.example.game.VehicleModel
import com.example.game.WeatherType
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = application.getSharedPreferences("vice_horizon_stats", Context.MODE_PRIVATE)
    val audio = AudioEngine()
    val engine = GameEngine(
        audio = audio,
        onStatsChanged = { cash, completed, drift ->
            prefs.edit()
                .putInt("cash", cash)
                .putInt("completed", completed)
                .putInt("drift", drift)
                .apply()
        }
    )

    private val _hudState = MutableStateFlow(HudSnapshot())
    val hudState: StateFlow<HudSnapshot> = _hudState.asStateFlow()

    init {
        engine.loadPersistedStats(
            savedCash = prefs.getInt("cash", 2500),
            savedCompleted = prefs.getInt("completed", 0),
            savedDrift = prefs.getInt("drift", 0),
        )
        audio.start()
        viewModelScope.launch {
            while (isActive) {
                _hudState.value = engine.snapshot
                delay(33L)
            }
        }
    }

    fun startGame() {
        engine.startGame()
        _hudState.value = engine.snapshot
    }

    fun pauseGame() {
        engine.pauseGame()
        _hudState.value = engine.snapshot
    }

    fun respawn() {
        engine.respawnAfterWasted()
        _hudState.value = engine.snapshot
    }

    fun restart() {
        engine.restartFull()
        _hudState.value = engine.snapshot
    }

    fun setTimeOfDay(tod: TimeOfDay) {
        engine.timeOfDay = tod
        _hudState.value = engine.snapshot.copy(timeOfDay = tod)
    }

    fun cycleTimeOfDay() {
        engine.cycleTimeOfDay()
        _hudState.value = engine.snapshot.copy(timeOfDay = engine.timeOfDay)
    }

    fun setWeather(wx: WeatherType) {
        engine.weather = wx
        _hudState.value = engine.snapshot.copy(weather = wx)
    }

    fun cycleWeather() {
        engine.cycleWeather()
        _hudState.value = engine.snapshot.copy(weather = engine.weather)
    }

    fun cycleWeapon() {
        engine.cycleWeapon()
        _hudState.value = engine.snapshot.copy(weapon = engine.currentWeapon, ammo = engine.ammo, maxAmmo = engine.currentWeapon.magSize)
    }

    fun toggleSlowMo() {
        engine.toggleSlowMo()
        _hudState.value = engine.snapshot.copy(slowMoActive = engine.slowMoActive)
    }

    fun cycleCameraMode() {
        engine.cycleCameraMode()
        _hudState.value = engine.snapshot.copy(cameraMode = engine.cameraMode)
    }

    fun toggleRadio() {
        audio.radioEnabled = !audio.radioEnabled
        _hudState.value = engine.snapshot.copy(radioOn = audio.radioEnabled)
    }

    fun toggleMute() {
        audio.muted = !audio.muted
        _hudState.value = engine.snapshot.copy(muted = audio.muted)
    }

    fun applyPaint(swatch: PaintSwatch): Boolean = engine.applyGaragePaint(swatch)
    fun spawnVehicle(model: VehicleModel) = engine.spawnGarageVehicle(model)
    fun launchMission(id: String) = engine.startMissionById(id)

    override fun onCleared() {
        audio.stop()
        super.onCleared()
    }
}
