package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.CityWorld
import com.example.game.HudSnapshot
import com.example.ui.theme.PoliceBlue
import com.example.ui.theme.PoliceRed
import com.example.ui.theme.ViceAqua
import com.example.ui.theme.ViceCoral
import com.example.ui.theme.ViceEmerald
import com.example.ui.theme.ViceGold
import com.example.ui.theme.ViceMagenta
import com.example.ui.theme.ViceWhite
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun MinimapRadar(
    hud: HudSnapshot,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .semantics { contentDescription = "City GPS radar minimap" }
            .testTag("minimap_radar"),
    ) {
        Box(
            modifier = Modifier
                .size(116.dp)
                .clip(CircleShape)
                .background(Color(0xDD101324))
                .border(2.dp, Color(0x55FFFFFF), CircleShape),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width * 0.5f
                val cy = size.height * 0.5f
                val scale = 0.48f // pixels per meter approx
                val radius = size.minDimension * 0.5f - 6f
                val camDeg = Math.toDegrees(hud.camYaw.toDouble()).toFloat()

                // Map rotated around camera heading so UP = forward!
                rotate(degrees = camDeg, pivot = Offset(cx, cy)) {
                    fun worldToMap(wx: Float, wz: Float): Offset {
                        val dx = wx - hud.playerX
                        val dz = wz - hud.playerZ
                        // In our world +Z is forward when yaw=0; mirror so map matches view
                        return Offset(cx - dx * scale, cy - dz * scale)
                    }

                    // Ocean eastern backdrop
                    val oceanLeft = worldToMap(CityWorld.OCEAN_START_X, 0f).x
                    drawRect(
                        color = Color(0xFF0E6884),
                        topLeft = Offset(oceanLeft - 300f, cy - 300f),
                        size = Size(300f, 600f),
                    )
                    // Sandy beach band
                    val beachLeft = worldToMap(CityWorld.BEACH_START_X, 0f).x
                    val beachRight = worldToMap(CityWorld.OCEAN_START_X, 0f).x
                    drawRect(
                        color = Color(0xFFCBB178),
                        topLeft = Offset(beachRight, cy - 300f),
                        size = Size((beachLeft - beachRight).coerceAtLeast(1f), 600f),
                    )

                    // Central Park green square
                    val pkTop = worldToMap(-64f, -64f)
                    val pkBot = worldToMap(-8f, -8f)
                    drawRect(
                        color = Color(0xFF287446),
                        topLeft = Offset(minOf(pkTop.x, pkBot.x), minOf(pkTop.y, pkBot.y)),
                        size = Size(kotlin.math.abs(pkBot.x - pkTop.x), kotlin.math.abs(pkBot.y - pkTop.y)),
                    )

                    // Asphalt roads grid
                    val roadColor = Color(0xFF3E445A)
                    val rw = CityWorld.ROAD_WIDTH * scale
                    for (rx in CityWorld.roadXs) {
                        val p = worldToMap(rx, 0f)
                        drawRect(
                            color = roadColor,
                            topLeft = Offset(p.x - rw * 0.5f, cy - 220f),
                            size = Size(rw, 440f),
                        )
                    }
                    for (rz in CityWorld.roadZs) {
                        val p = worldToMap(0f, rz)
                        drawRect(
                            color = roadColor,
                            topLeft = Offset(cx - 220f, p.y - rw * 0.5f),
                            size = Size(440f, rw),
                        )
                    }

                    // Blips: vehicles, police, missions, pickups, hostiles, active target
                    for (blip in hud.blips) {
                        val pos = worldToMap(blip.x, blip.z)
                        val dx = pos.x - cx
                        val dy = pos.y - cy
                        if (dx * dx + dy * dy > radius * radius) {
                            // Clamp important targets (mission/active/police) to edge rim
                            if (blip.kind == 5 || blip.kind == 2 || blip.kind == 1) {
                                val dist = kotlin.math.hypot(dx, dy).coerceAtLeast(1f)
                                val edge = Offset(cx + dx / dist * (radius - 6f), cy + dy / dist * (radius - 6f))
                                val col = when (blip.kind) {
                                    5 -> ViceGold
                                    2 -> ViceMagenta
                                    else -> if (hud.policeAlertFlash > 0.5f) PoliceRed else PoliceBlue
                                }
                                drawCircle(col, radius = 4.2f, center = edge)
                            }
                            continue
                        }
                        when (blip.kind) {
                            0 -> drawCircle(Color(0x99CBD5E1), radius = 2.6f, center = pos)
                            1 -> drawCircle(if (hud.policeAlertFlash > 0.5f) PoliceRed else PoliceBlue, radius = 4.4f, center = pos)
                            2 -> drawCircle(ViceMagenta, radius = 4.8f, center = pos)
                            3 -> drawCircle(ViceEmerald, radius = 3.0f, center = pos)
                            4 -> drawCircle(ViceCoral, radius = 4.2f, center = pos)
                            5 -> {
                                drawCircle(ViceGold, radius = 6.2f, center = pos, style = Stroke(width = 2.2f))
                                drawCircle(ViceGold, radius = 3.0f, center = pos)
                            }
                            6 -> drawCircle(ViceAqua, radius = 3.8f, center = pos)
                        }
                    }
                }

                // Health (left arc) & Armor (right arc) hugging the radar rim!
                val arcInset = 4f
                val arcSize = Size(size.width - arcInset * 2f, size.height - arcInset * 2f)
                val hpFrac = (hud.playerHealth / 100f).coerceIn(0f, 1f)
                val arFrac = (hud.playerArmor / 100f).coerceIn(0f, 1f)
                // Background arcs
                drawArc(
                    color = Color(0x44FFFFFF),
                    startAngle = 110f, sweepAngle = 135f, useCenter = false,
                    topLeft = Offset(arcInset, arcInset), size = arcSize,
                    style = Stroke(width = 5f, cap = StrokeCap.Round),
                )
                drawArc(
                    color = if (hpFrac > 0.35f) ViceEmerald else ViceCoral,
                    startAngle = 245f - hpFrac * 135f, sweepAngle = hpFrac * 135f, useCenter = false,
                    topLeft = Offset(arcInset, arcInset), size = arcSize,
                    style = Stroke(width = 5f, cap = StrokeCap.Round),
                )
                drawArc(
                    color = Color(0x44FFFFFF),
                    startAngle = -65f, sweepAngle = 135f, useCenter = false,
                    topLeft = Offset(arcInset, arcInset), size = arcSize,
                    style = Stroke(width = 5f, cap = StrokeCap.Round),
                )
                drawArc(
                    color = ViceAqua,
                    startAngle = 70f - arFrac * 135f, sweepAngle = arFrac * 135f, useCenter = false,
                    topLeft = Offset(arcInset, arcInset), size = arcSize,
                    style = Stroke(width = 5f, cap = StrokeCap.Round),
                )

                // Player center directional chevron (always pointing UP toward look dir)
                val arrow = Path().apply {
                    moveTo(cx, cy - 8f)
                    lineTo(cx + 6f, cy + 6f)
                    lineTo(cx, cy + 3f)
                    lineTo(cx - 6f, cy + 6f)
                    close()
                }
                drawPath(arrow, color = ViceWhite)

                // Little N compass tick rotating on rim
                val nAng = Math.toRadians((camDeg - 90f).toDouble())
                val nx = cx + cos(nAng).toFloat() * (radius - 2f)
                val ny = cy + sin(nAng).toFloat() * (radius - 2f)
                drawCircle(ViceCoral, radius = 3.2f, center = Offset(nx, ny))
            }
        }
        Text(
            text = hud.districtName,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 1.sp),
            color = ViceWhite.copy(alpha = 0.9f),
            modifier = Modifier
                .padding(top = 3.dp)
                .background(Color(0xAA0B0A16), CircleShape)
                .padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
}
