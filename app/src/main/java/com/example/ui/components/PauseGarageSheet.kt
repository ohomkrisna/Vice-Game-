package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.CityWorld
import com.example.game.GARAGE_SWATCHES
import com.example.game.HudSnapshot
import com.example.game.PaintSwatch
import com.example.game.TimeOfDay
import com.example.game.VehicleModel
import com.example.game.WeatherType
import com.example.ui.theme.ViceAqua
import com.example.ui.theme.ViceBorder
import com.example.ui.theme.ViceCoral
import com.example.ui.theme.ViceEmerald
import com.example.ui.theme.ViceGlassStrong
import com.example.ui.theme.ViceGold
import com.example.ui.theme.ViceObsidian
import com.example.ui.theme.ViceWhite

@Composable
fun PauseGarageSheet(
    hud: HudSnapshot,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onSelectTime: (TimeOfDay) -> Unit,
    onSelectWeather: (WeatherType) -> Unit,
    onToggleMute: () -> Unit,
    onSpawnVehicle: (VehicleModel) -> Unit,
    onApplyPaint: (PaintSwatch) -> Unit,
    onLaunchMission: (String) -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xBB080712))
            .safeDrawingPadding()
            .padding(14.dp),
    ) {
        Surface(
            color = ViceGlassStrong,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, ViceBorder),
            modifier = Modifier.fillMaxSize().align(Alignment.Center),
        ) {
            Row(modifier = Modifier.fillMaxSize()) {
                // LEFT: Sunset Banner + Live Tactical City Map + Time & Weather + Controls
                Column(
                    modifier = Modifier
                        .weight(0.44f)
                        .fillMaxHeight()
                        .padding(14.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(86.dp)
                            .clip(RoundedCornerShape(14.dp))
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_vice_banner_1797767014158),
                            contentDescription = "Vice Horizon coastal skyline sunset",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC0B0A16)))))
                        Column(modifier = Modifier.align(Alignment.BottomStart).padding(10.dp)) {
                            Text("VICE HORIZON", style = MaterialTheme.typography.headlineSmall, color = ViceWhite)
                            Text("${hud.districtName} • ${hud.fps} FPS", style = MaterialTheme.typography.labelSmall, color = ViceAqua)
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        StatChip("CASH", "$${hud.cash}", ViceEmerald)
                        StatChip("MISSIONS", "${hud.completedMissions}", ViceGold)
                        StatChip("DRIFT", "$${hud.totalDriftBonus}", ViceCoral)
                    }

                    // Live Tactical City Map
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Map, contentDescription = null, tint = ViceAqua, modifier = Modifier.size(16.dp))
                        Text("VICE HORIZON MAP", style = MaterialTheme.typography.labelSmall, color = ViceWhite.copy(alpha = 0.85f))
                    }
                    FullCityMapCard(hud = hud, modifier = Modifier.fillMaxWidth().height(124.dp))

                    Text("TIME OF DAY", style = MaterialTheme.typography.labelSmall, color = ViceWhite.copy(alpha = 0.7f))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TimeOfDay.entries.forEach { tod ->
                            val active = tod == hud.timeOfDay
                            Surface(
                                color = if (active) ViceCoral else Color(0x22FFFFFF),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).clickable { onSelectTime(tod) },
                            ) {
                                Text(
                                    text = tod.displayName.split(" ").first().uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) ViceObsidian else ViceWhite,
                                    modifier = Modifier.padding(vertical = 9.dp, horizontal = 4.dp),
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    Text("WEATHER", style = MaterialTheme.typography.labelSmall, color = ViceWhite.copy(alpha = 0.7f))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        WeatherType.entries.forEach { wx ->
                            val active = wx == hud.weather
                            Surface(
                                color = if (active) ViceAqua else Color(0x22FFFFFF),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).clickable { onSelectWeather(wx) },
                            ) {
                                Text(
                                    text = wx.displayName.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) ViceObsidian else ViceWhite,
                                    modifier = Modifier.padding(vertical = 9.dp, horizontal = 4.dp),
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Button(
                            onClick = onResume,
                            colors = ButtonDefaults.buttonColors(containerColor = ViceAqua, contentColor = ViceObsidian),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("pause_resume_button"),
                        ) {
                            Text("RESUME", style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(onClick = onRestart, shape = RoundedCornerShape(12.dp), modifier = Modifier.height(48.dp)) {
                            Icon(Icons.Filled.Refresh, contentDescription = "Restart session", tint = ViceWhite)
                        }
                        IconButton(
                            onClick = onToggleMute,
                            modifier = Modifier.size(48.dp).background(Color(0x22FFFFFF), RoundedCornerShape(12.dp)),
                        ) {
                            Icon(
                                imageVector = if (hud.muted) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp,
                                contentDescription = "Mute audio",
                                tint = if (hud.muted) ViceCoral else ViceWhite,
                            )
                        }
                    }
                }

                // RIGHT: Garage Delivery + Respray Paint Shop + Quick Missions
                Column(
                    modifier = Modifier
                        .weight(0.56f)
                        .fillMaxHeight()
                        .padding(top = 12.dp, end = 16.dp, bottom = 12.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.DirectionsCar, contentDescription = null, tint = ViceAqua)
                            Text("GARAGE DELIVERY", style = MaterialTheme.typography.titleMedium, color = ViceWhite)
                        }
                        IconButton(onClick = onResume) {
                            Icon(Icons.Filled.Close, contentDescription = "Close pause menu", tint = ViceWhite)
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VehicleModel.entries.take(3).forEach { m -> GarageCarCard(m, modifier = Modifier.weight(1f)) { onSpawnVehicle(m) } }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VehicleModel.entries.drop(3).forEach { m -> GarageCarCard(m, modifier = Modifier.weight(1f)) { onSpawnVehicle(m) } }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Palette, contentDescription = null, tint = ViceGold)
                        Text("RESPRAY PAINT SHOP", style = MaterialTheme.typography.titleMedium, color = ViceWhite)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GARAGE_SWATCHES.forEach { sw ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.weight(1f).clickable { onApplyPaint(sw) },
                            ) {
                                Box(modifier = Modifier.size(36.dp).clip(CircleShape).background(Color(sw.hex)).border(2.dp, ViceWhite.copy(alpha = 0.7f), CircleShape))
                                Text(if (sw.cost == 0) "FREE" else "$${sw.cost}", style = MaterialTheme.typography.labelSmall, color = ViceGold, modifier = Modifier.padding(top = 3.dp))
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Flag, contentDescription = null, tint = ViceCoral)
                        Text("MISSIONS", style = MaterialTheme.typography.titleMedium, color = ViceWhite)
                    }
                    CityWorld.missions.forEach { m ->
                        Surface(
                            color = Color(0x1EFFFFFF),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, ViceBorder),
                            modifier = Modifier.fillMaxWidth().clickable { onLaunchMission(m.id) },
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(m.title, style = MaterialTheme.typography.labelLarge, color = ViceWhite)
                                    Text(m.subtitle, style = MaterialTheme.typography.bodyMedium, color = ViceWhite.copy(alpha = 0.7f))
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("+\$${m.reward}", style = MaterialTheme.typography.labelLarge, color = ViceEmerald)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FullCityMapCard(hud: HudSnapshot, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF0E3D52))
            .border(1.dp, ViceBorder, RoundedCornerShape(12.dp)),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            fun toMap(wx: Float, wz: Float): Offset {
                val u = ((wx + 210f) / 440f).coerceIn(0f, 1f)
                val v = ((wz + 190f) / 380f).coerceIn(0f, 1f)
                return Offset(u * w, v * h)
            }
            // City land slab
            val landR = toMap(96f, 0f).x
            drawRect(Color(0xFF1F2436), topLeft = Offset.Zero, size = Size(landR, h))
            // Golden beach strip
            val beachR = toMap(148f, 0f).x
            drawRect(Color(0xFFCBB178), topLeft = Offset(landR, 0f), size = Size(beachR - landR, h))
            // Central Park
            val p0 = toMap(-64f, -64f)
            val p1 = toMap(-8f, -8f)
            drawRect(Color(0xFF287446), topLeft = p0, size = Size(p1.x - p0.x, p1.y - p0.y))
            // Sunset Pier
            val pr0 = toMap(92f, -7.5f)
            val pr1 = toMap(200f, 7.5f)
            drawRect(Color(0xFF9A7B56), topLeft = pr0, size = Size(pr1.x - pr0.x, pr1.y - pr0.y))
            // Roads
            for (rx in CityWorld.roadXs) {
                val x = toMap(rx, 0f).x
                drawLine(Color(0xFF555E7A), Offset(x, 0f), Offset(x, h), strokeWidth = 5f)
            }
            for (rz in CityWorld.roadZs) {
                val y = toMap(0f, rz).y
                drawLine(Color(0xFF555E7A), Offset(0f, y), Offset(landR, y), strokeWidth = 5f)
            }
            // Landmarks (Ferris Wheel + Yachts)
            drawCircle(ViceAqua, radius = 4.2f, center = toMap(CityWorld.FERRIS_X, CityWorld.FERRIS_Z))
            for (yt in CityWorld.yachts) {
                drawCircle(Color.White, radius = 3.2f, center = toMap(yt.x, yt.z))
            }
            // Mission start markers
            for (m in CityWorld.missions) {
                drawCircle(ViceCoral, radius = 3.5f, center = toMap(m.startX, m.startZ))
            }
            // Player marker
            drawCircle(ViceGold, radius = 5.5f, center = toMap(hud.playerX, hud.playerZ))
        }
    }
}

@Composable
private fun StatChip(label: String, value: String, color: Color) {
    Surface(color = Color(0x1FFFFFFF), shape = RoundedCornerShape(10.dp)) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = ViceWhite.copy(alpha = 0.65f))
            Text(value, style = MaterialTheme.typography.labelLarge, color = color)
        }
    }
}

@Composable
private fun GarageCarCard(model: VehicleModel, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        color = Color(0x22FFFFFF),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, ViceBorder),
        modifier = modifier.height(54.dp).clickable { onClick() },
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(6.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Text(model.displayName, style = MaterialTheme.typography.labelLarge, color = ViceWhite, maxLines = 1)
            Text("${(model.maxSpeed * 2.45f).toInt()} MPH", style = MaterialTheme.typography.labelSmall, color = ViceAqua)
        }
    }
}
