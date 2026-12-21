package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.GameEngine
import com.example.game.HudSnapshot
import com.example.ui.theme.ViceAqua
import com.example.ui.theme.ViceBorder
import com.example.ui.theme.ViceCoral
import com.example.ui.theme.ViceGlass
import com.example.ui.theme.ViceGold
import com.example.ui.theme.ViceObsidian
import com.example.ui.theme.ViceSunsetOrange
import com.example.ui.theme.ViceWhite
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
fun TouchControlsOverlay(
    hud: HudSnapshot,
    engine: GameEngine,
    onToggleSlowMo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        // Free-orbit camera drag layer behind interactive controls
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        engine.addCameraDrag(dragAmount.x, dragAmount.y)
                    }
                }
        )

        // LEFT CLUSTER: Ergonomic Drive Steering or Zero-Latency Auto-Sprint Joystick
        if (hud.inVehicle) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 132.dp, bottom = 14.dp),
            ) {
                HoldButton(
                    modifier = Modifier.size(74.dp),
                    tag = "btn_steer_left",
                    description = "Steer left",
                    onStateChange = { engine.steerLeft = it },
                ) { pressed ->
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = null,
                        tint = if (pressed) ViceObsidian else ViceWhite,
                        modifier = Modifier.size(42.dp),
                    )
                }
                HoldButton(
                    modifier = Modifier.size(74.dp),
                    tag = "btn_steer_right",
                    description = "Steer right",
                    onStateChange = { engine.steerRight = it },
                ) { pressed ->
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = if (pressed) ViceObsidian else ViceWhite,
                        modifier = Modifier.size(42.dp),
                    )
                }
            }
        } else {
            VirtualJoystick(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 128.dp, bottom = 8.dp),
                onMove = { x, y ->
                    engine.joyX = x
                    engine.joyY = y
                },
            )
        }

        // RIGHT CLUSTER
        if (hud.inVehicle) {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 14.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = if (hud.slowMoActive) ViceAqua else ViceGlass,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, if (hud.slowMoActive) ViceWhite else ViceAqua.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .height(48.dp)
                            .clickable { onToggleSlowMo() }
                            .testTag("btn_slowmo_veh"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(Icons.Filled.SlowMotionVideo, contentDescription = "Bullet time slow motion", tint = if (hud.slowMoActive) ViceObsidian else ViceAqua, modifier = Modifier.size(18.dp))
                            Text("${(hud.focusEnergy * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = if (hud.slowMoActive) ViceObsidian else ViceAqua)
                        }
                    }

                    Surface(
                        color = if (hud.dashCooldownNorm >= 0.99f) ViceGold else ViceGlass,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ViceGold.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .height(48.dp)
                            .clickable { engine.dashQueued = true }
                            .testTag("btn_emp_surge"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Icon(Icons.Filled.FlashOn, contentDescription = "EMP shockwave surge", tint = if (hud.dashCooldownNorm >= 0.99f) ViceObsidian else ViceGold, modifier = Modifier.size(18.dp))
                            Text("EMP", style = MaterialTheme.typography.labelLarge, color = if (hud.dashCooldownNorm >= 0.99f) ViceObsidian else ViceWhite)
                        }
                    }

                    Surface(
                        color = ViceGlass,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ViceCoral.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .height(48.dp)
                            .clickable { engine.enterExitQueued = true }
                            .testTag("btn_exit_vehicle"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Filled.DirectionsCar, contentDescription = null, tint = ViceCoral, modifier = Modifier.size(18.dp))
                            Text("EXIT", style = MaterialTheme.typography.labelLarge, color = ViceWhite)
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Bottom) {
                    HoldButton(
                        modifier = Modifier.height(62.dp).width(68.dp),
                        activeColor = ViceGold,
                        tag = "btn_drift",
                        description = "Handbrake drift",
                        onStateChange = { engine.driftPressed = it },
                    ) { pressed ->
                        Text("DRIFT", style = MaterialTheme.typography.labelLarge, color = if (pressed) ViceObsidian else ViceGold)
                    }

                    HoldButton(
                        modifier = Modifier.height(70.dp).width(64.dp),
                        activeColor = ViceAqua,
                        tag = "btn_nos",
                        description = "Nitrous boost",
                        onStateChange = { engine.nosPressed = it },
                    ) { pressed ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Filled.Bolt, contentDescription = null, tint = if (pressed) ViceObsidian else ViceAqua, modifier = Modifier.size(20.dp))
                            Text("NOS", style = MaterialTheme.typography.labelSmall, color = if (pressed) ViceObsidian else ViceAqua)
                        }
                    }

                    HoldButton(
                        modifier = Modifier.height(76.dp).width(62.dp),
                        activeColor = ViceCoral,
                        tag = "btn_brake",
                        description = "Brake and reverse",
                        onStateChange = { engine.brakePressed = it },
                    ) { pressed ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = if (pressed) ViceObsidian else ViceCoral)
                            Text("BRK", style = MaterialTheme.typography.labelSmall, color = if (pressed) ViceObsidian else ViceWhite)
                        }
                    }

                    HoldButton(
                        modifier = Modifier.height(102.dp).width(74.dp),
                        activeColor = ViceAqua,
                        tag = "btn_gas",
                        description = "Accelerate gas pedal",
                        onStateChange = { engine.gasPressed = it },
                    ) { pressed ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Filled.KeyboardArrowUp, contentDescription = null, tint = if (pressed) ViceObsidian else ViceAqua, modifier = Modifier.size(30.dp))
                            Text("GAS", style = MaterialTheme.typography.labelLarge, color = if (pressed) ViceObsidian else ViceWhite)
                        }
                    }
                }
            }
        } else {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 14.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (hud.nearVehicleName != null) {
                        Surface(
                            color = ViceSunsetOrange,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.5.dp, ViceGold),
                            modifier = Modifier
                                .height(48.dp)
                                .clickable { engine.enterExitQueued = true }
                                .testTag("btn_enter_vehicle"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Filled.DirectionsCar, contentDescription = null, tint = ViceObsidian, modifier = Modifier.size(20.dp))
                                Text("ENTER ${hud.nearVehicleName.uppercase()}", style = MaterialTheme.typography.labelLarge, color = ViceObsidian)
                            }
                        }
                    }
                    Surface(
                        color = if (hud.slowMoActive) ViceAqua else ViceGlass,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ViceAqua.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .height(48.dp)
                            .clickable { onToggleSlowMo() }
                            .testTag("btn_slowmo_foot"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(Icons.Filled.SlowMotionVideo, contentDescription = "Toggle Bullet-Time", tint = if (hud.slowMoActive) ViceObsidian else ViceAqua, modifier = Modifier.size(18.dp))
                            Text("FOCUS", style = MaterialTheme.typography.labelSmall, color = if (hud.slowMoActive) ViceObsidian else ViceAqua)
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Bottom) {
                    HoldButton(
                        modifier = Modifier.size(56.dp),
                        activeColor = ViceGold,
                        tag = "btn_dash",
                        description = "Power dash surge",
                        onStateChange = { if (it) engine.dashQueued = true },
                    ) { pressed ->
                        val ready = hud.dashCooldownNorm >= 0.99f
                        Text("DASH", style = MaterialTheme.typography.labelSmall, color = if (pressed || ready) ViceObsidian else ViceGold)
                    }

                    HoldButton(
                        modifier = Modifier.size(56.dp),
                        activeColor = ViceGold,
                        tag = "btn_sprint",
                        description = "Sprint lock boost",
                        onStateChange = { engine.sprintPressed = it },
                    ) { pressed ->
                        Text("RUN", style = MaterialTheme.typography.labelSmall, color = if (pressed) ViceObsidian else ViceWhite)
                    }

                    HoldButton(
                        modifier = Modifier.size(58.dp),
                        activeColor = ViceAqua,
                        tag = "btn_jump",
                        description = "Jump",
                        onStateChange = { if (it) engine.jumpQueued = true },
                    ) { pressed ->
                        Text("JUMP", style = MaterialTheme.typography.labelSmall, color = if (pressed) ViceObsidian else ViceWhite)
                    }

                    HoldButton(
                        modifier = Modifier.size(76.dp),
                        activeColor = ViceCoral,
                        tag = "btn_fire",
                        description = "Fire weapon",
                        onStateChange = { engine.firePressed = it },
                    ) { pressed ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Filled.GpsFixed, contentDescription = null, tint = if (pressed) ViceObsidian else ViceCoral, modifier = Modifier.size(26.dp))
                            Text("FIRE", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = if (pressed) ViceObsidian else ViceWhite)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HoldButton(
    modifier: Modifier,
    tag: String,
    description: String,
    activeColor: Color = ViceAqua,
    onStateChange: (Boolean) -> Unit,
    content: @Composable (pressed: Boolean) -> Unit,
) {
    var pressed by remember { mutableStateOf(false) }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(if (pressed) activeColor else ViceGlass)
            .border(1.5.dp, if (pressed) ViceWhite else ViceBorder, RoundedCornerShape(18.dp))
            .semantics { contentDescription = description }
            .testTag(tag)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    pressed = true
                    onStateChange(true)
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val tracked = event.changes.firstOrNull { it.id == down.id }
                            if (tracked == null || !tracked.pressed) break
                            tracked.consume()
                        }
                    } finally {
                        pressed = false
                        onStateChange(false)
                    }
                }
            },
    ) {
        content(pressed)
    }
}

/**
 * AAA Pro-Level Zero-Latency Virtual Joystick:
 * - Tracks absolute thumb position from the very first millisecond (NO drag touch-slop lag!)
 * - Proper density-scaled radius (40.dp) so it feels identical on every phone screen
 * - Dedicated pointerId lock so multi-touch (shoot/jump/camera while running) NEVER breaks
 * - Outer glow ring indicates Auto-Sprint zone (> 72% pull)
 */
@Composable
private fun VirtualJoystick(
    modifier: Modifier = Modifier,
    onMove: (x: Float, y: Float) -> Unit,
) {
    val density = LocalDensity.current
    val baseSizeDp = 128.dp
    val maxRadiusPx = with(density) { 40.dp.toPx() }
    var knob by remember { mutableStateOf(Offset.Zero) }
    var sprinting by remember { mutableStateOf(false) }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(baseSizeDp)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0x5516122E), Color(0x880B091A))
                )
            )
            .border(
                width = if (sprinting) 2.5.dp else 1.5.dp,
                color = if (sprinting) ViceGold else Color(0x55FFFFFF),
                shape = CircleShape,
            )
            .semantics { contentDescription = "Movement joystick" }
            .testTag("virtual_joystick")
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val center = Offset(size.width * 0.5f, size.height * 0.5f)

                    fun applyPos(pos: Offset) {
                        val delta = pos - center
                        val dist = hypot(delta.x, delta.y)
                        val clamped = if (dist > maxRadiusPx && dist > 0.001f) {
                            delta * (maxRadiusPx / dist)
                        } else {
                            delta
                        }
                        knob = clamped
                        val nx = (clamped.x / maxRadiusPx).coerceIn(-1f, 1f)
                        val ny = (clamped.y / maxRadiusPx).coerceIn(-1f, 1f)
                        sprinting = hypot(nx, ny) > 0.72f
                        onMove(nx, ny)
                    }

                    down.consume()
                    applyPos(down.position)
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                change.consume()
                                break
                            }
                            if (change.positionChange() != Offset.Zero) {
                                change.consume()
                                applyPos(change.position)
                            }
                        }
                    } finally {
                        knob = Offset.Zero
                        sprinting = false
                        onMove(0f, 0f)
                    }
                }
            },
    ) {
        // Subtle inner guide ring
        Box(
            modifier = Modifier
                .size(72.dp)
                .border(1.dp, Color(0x28FFFFFF), CircleShape)
        )
        Box(
            modifier = Modifier
                .offset { IntOffset(knob.x.roundToInt(), knob.y.roundToInt()) }
                .size(50.dp)
                .clip(CircleShape)
                .background(if (sprinting) ViceGold.copy(alpha = 0.90f) else ViceAqua.copy(alpha = 0.85f))
                .border(2.dp, ViceWhite, CircleShape)
        )
    }
}
