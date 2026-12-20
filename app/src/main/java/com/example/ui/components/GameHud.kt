package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.GameEngine
import com.example.game.GamePhase
import com.example.game.HudSnapshot
import com.example.game.WeatherType
import com.example.ui.theme.PoliceBlue
import com.example.ui.theme.PoliceRed
import com.example.ui.theme.ViceAqua
import com.example.ui.theme.ViceBorder
import com.example.ui.theme.ViceCoral
import com.example.ui.theme.ViceEmerald
import com.example.ui.theme.ViceGlass
import com.example.ui.theme.ViceGold
import com.example.ui.theme.ViceObsidian
import com.example.ui.theme.ViceWhite
import java.util.Locale

@Composable
fun GameHudOverlay(
    hud: HudSnapshot,
    engine: GameEngine,
    onOpenPause: () -> Unit,
    onCycleCamera: () -> Unit,
    onCycleTime: () -> Unit,
    onCycleWeather: () -> Unit,
    onCycleWeapon: () -> Unit,
    onToggleSlowMo: () -> Unit,
    onToggleRadio: () -> Unit,
    onRespawn: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        // Bullet-Time cyan atmospheric vignette overlay
        if (hud.slowMoActive) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color.Transparent, Color(0x442CE6E0))
                        )
                    )
            )
        }
        // Subtle Thunderstorm lightning flash screen tint
        if (hud.lightningFlash > 0.05f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x55DCEBFF).copy(alpha = (hud.lightningFlash * 0.25f).coerceIn(0f, 0.28f)))
            )
        }

        if (hud.phase == GamePhase.PLAYING) {
            TouchControlsOverlay(hud = hud, engine = engine, onToggleSlowMo = onToggleSlowMo)
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            // Top-Left compact utility buttons (Pause, Camera, Time, Weather, Radio)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.align(Alignment.TopStart),
            ) {
                IconButton(
                    onClick = onOpenPause,
                    modifier = Modifier.background(ViceGlass, RoundedCornerShape(12.dp)).testTag("hud_pause_button"),
                ) {
                    Icon(Icons.Filled.Menu, contentDescription = "Pause menu", tint = ViceWhite)
                }
                IconButton(
                    onClick = onCycleCamera,
                    modifier = Modifier.background(ViceGlass, RoundedCornerShape(12.dp)).testTag("hud_camera_button"),
                ) {
                    Icon(Icons.Filled.Videocam, contentDescription = "Switch camera view", tint = ViceAqua)
                }
                IconButton(
                    onClick = onCycleTime,
                    modifier = Modifier.background(ViceGlass, RoundedCornerShape(12.dp)).testTag("hud_time_button"),
                ) {
                    Icon(Icons.Filled.WbTwilight, contentDescription = "Switch time of day", tint = ViceGold)
                }
                IconButton(
                    onClick = onCycleWeather,
                    modifier = Modifier.background(ViceGlass, RoundedCornerShape(12.dp)).testTag("hud_weather_button"),
                ) {
                    Icon(
                        imageVector = when (hud.weather) {
                            WeatherType.CLEAR -> Icons.Filled.WbSunny
                            WeatherType.COASTAL_FOG -> Icons.Filled.Cloud
                            WeatherType.TROPICAL_RAIN -> Icons.Filled.WaterDrop
                            WeatherType.THUNDERSTORM -> Icons.Filled.Thunderstorm
                        },
                        contentDescription = "Cycle weather",
                        tint = ViceAqua,
                    )
                }
                IconButton(
                    onClick = onToggleRadio,
                    modifier = Modifier.background(ViceGlass, RoundedCornerShape(12.dp)).testTag("hud_radio_button"),
                ) {
                    Icon(
                        imageVector = if (hud.radioOn) Icons.Filled.MusicNote else Icons.Filled.MusicOff,
                        contentDescription = "Toggle radio audio",
                        tint = if (hud.radioOn) ViceCoral else ViceWhite.copy(alpha = 0.55f),
                    )
                }
            }

            // Top-Center Active Mission Objective Pill
            if (hud.activeMissionTitle != null) {
                Surface(
                    color = ViceGlass,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ViceGold.copy(alpha = 0.8f)),
                    modifier = Modifier.align(Alignment.TopCenter),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column {
                            Text(hud.activeMissionTitle, style = MaterialTheme.typography.labelLarge, color = ViceGold)
                            hud.activeMissionObjective?.let {
                                Text(it, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = ViceWhite)
                            }
                        }
                        Text(
                            text = String.format(Locale.US, "%02d:%02d", (hud.missionTimeRemaining.toInt() / 60), (hud.missionTimeRemaining.toInt() % 60)),
                            style = MaterialTheme.typography.headlineSmall,
                            color = if (hud.missionTimeRemaining < 12f) ViceCoral else ViceAqua,
                        )
                    }
                }
            }

            // Top-Right Cash, Tappable Weapon Switcher & Wanted Stars
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.align(Alignment.TopEnd),
            ) {
                Surface(
                    color = ViceGlass,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, ViceBorder),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "$${String.format(Locale.US, "%,d", hud.cash)}",
                            style = MaterialTheme.typography.headlineSmall,
                            color = ViceEmerald,
                        )
                    }
                }

                if (!hud.inVehicle) {
                    Surface(
                        color = ViceGlass,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, ViceGold.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .clickable { onCycleWeapon() }
                            .testTag("hud_weapon_switch"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(hud.weapon.shortName, style = MaterialTheme.typography.labelSmall, color = ViceAqua)
                            Text("${hud.ammo}/${hud.maxAmmo}", style = MaterialTheme.typography.labelSmall, color = ViceGold)
                        }
                    }
                }

                if (hud.wantedStars > 0) {
                    val flashCol = if (hud.policeAlertFlash > 0.5f) PoliceRed else PoliceBlue
                    Surface(
                        color = Color(0xAA0B0A16),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, flashCol.copy(alpha = 0.7f)),
                    ) {
                        Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                repeat(5) { idx ->
                                    Icon(
                                        imageVector = Icons.Filled.Star,
                                        contentDescription = null,
                                        tint = if (idx < hud.wantedStars) flashCol else Color(0x33FFFFFF),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            if (hud.evadeTimerNorm > 0.02f) {
                                Spacer(modifier = Modifier.height(2.dp))
                                LinearProgressIndicator(
                                    progress = { hud.evadeTimerNorm },
                                    color = ViceAqua,
                                    trackColor = Color(0x33FFFFFF),
                                    modifier = Modifier.width(88.dp).height(3.dp).clip(RoundedCornerShape(2.dp)),
                                )
                            }
                        }
                    }
                }
            }

            // Bottom-Left Circular GPS Radar Minimap
            MinimapRadar(hud = hud, modifier = Modifier.align(Alignment.BottomStart))

            // Bottom-Center Vehicle Speedometer, Surface Telemetry & NOS Gauge
            if (hud.inVehicle) {
                Surface(
                    color = ViceGlass,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, if (hud.drifting) ViceGold else ViceBorder),
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp),
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "${hud.speedMph}",
                                style = MaterialTheme.typography.displaySmall.copy(fontSize = 32.sp, lineHeight = 32.sp),
                                color = if (hud.drifting) ViceGold else ViceWhite,
                            )
                            Column {
                                Text("MPH", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = ViceAqua)
                                Text("G${hud.gear}", style = MaterialTheme.typography.labelSmall, color = ViceCoral)
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(modifier = Modifier.width(92.dp).height(5.dp).clip(RoundedCornerShape(3.dp)).background(Color(0x33FFFFFF))) {
                            Box(modifier = Modifier.fillMaxWidth(hud.nosLevel.coerceIn(0f, 1f)).height(5.dp).background(Brush.horizontalGradient(listOf(ViceAqua, ViceCoral))))
                        }
                        val surfLabel = if (hud.rainWetness > 0.35f && hud.surfaceName == "ASPHALT") "WET ASPHALT" else hud.surfaceName
                        Text(
                            text = if (hud.drifting) "DRIFT • $surfLabel" else surfLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = if (hud.drifting) ViceGold else ViceWhite.copy(alpha = 0.65f),
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }
            }

            // Center Dynamic Event Banner
            AnimatedVisibility(
                visible = hud.bannerTitle != null && hud.phase == GamePhase.PLAYING,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 64.dp),
            ) {
                Surface(
                    color = Color(0xCC0B0A16),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.5.dp, ViceCoral.copy(alpha = 0.8f)),
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp)) {
                        Text(hud.bannerTitle.orEmpty(), style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = ViceGold)
                        hud.bannerSubtitle?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = ViceWhite) }
                    }
                }
            }
        }

        if (hud.phase == GamePhase.WASTED) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().background(Color(0xAA240610))) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("WASTED", style = MaterialTheme.typography.displayLarge.copy(fontSize = 64.sp), color = ViceCoral)
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = onRespawn,
                        colors = ButtonDefaults.buttonColors(containerColor = ViceAqua, contentColor = ViceObsidian),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.height(52.dp).testTag("respawn_button"),
                    ) {
                        Text("RESPAWN AT OCEAN DRIVE", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
